package dev.thgrcarvalho.notes.application;

import dev.thgrcarvalho.notes.domain.Note;
import dev.thgrcarvalho.notes.domain.NoteId;
import dev.thgrcarvalho.notes.domain.UnknownNoteException;
import dev.thgrcarvalho.notes.infrastructure.InMemoryNoteRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Set;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.Supplier;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class NoteSyncServiceTest {

    private InMemoryNoteRepository local;
    private InMemoryNoteRepository remote;
    private NoteService localNotes;
    private NoteService remoteNotes;
    private NoteSyncService sync;

    @BeforeEach
    void setUp() {
        Supplier<NoteId> ids = sequentialIds();
        local = new InMemoryNoteRepository();
        remote = new InMemoryNoteRepository();
        localNotes = new NoteService(local, ids);
        remoteNotes = new NoteService(remote, ids);
        sync = new NoteSyncService(local, remote, ids);
    }

    @Test
    void addedNotePropagatesToTheOtherStore() {
        NoteId id = localNotes.add("hello");

        SyncResult result = sync.sync();

        assertEquals(List.of(id), result.pushed());
        assertEquals("hello", remoteNotes.get(id).content().value());
    }

    @Test
    void editPropagatesToTheOtherStore() {
        NoteId id = localNotes.add("v1");
        sync.sync();
        localNotes.edit(id, "v2");

        SyncResult result = sync.sync();

        assertEquals(List.of(id), result.pushed());
        assertEquals("v2", remoteNotes.get(id).content().value());
    }

    @Test
    void deletePropagatesAsATombstone() {
        NoteId id = localNotes.add("doomed");
        sync.sync();
        localNotes.delete(id);

        SyncResult result = sync.sync();

        assertEquals(List.of(id), result.pushed());
        assertTrue(remoteNotes.listAll().isEmpty());
        assertThrows(UnknownNoteException.class, () -> remoteNotes.get(id));
        Note tombstone = remote.findById(id).orElseThrow();
        assertTrue(tombstone.deleted());
    }

    @Test
    void theSameEditOnBothSidesIsNotAConflict() {
        NoteId id = localNotes.add("base");
        sync.sync();
        localNotes.edit(id, "same");
        remoteNotes.edit(id, "same");

        SyncResult result = sync.sync();

        assertTrue(result.conflicts().isEmpty());
        assertEquals("same", localNotes.get(id).content().value());
        assertEquals("same", remoteNotes.get(id).content().value());
    }

    @Test
    void concurrentDifferentEditsConflictAndKeepBoth() {
        NoteId id = localNotes.add("base");
        sync.sync();
        localNotes.edit(id, "local version");
        remoteNotes.edit(id, "remote version");

        SyncResult result = sync.sync();

        assertEquals(1, result.conflicts().size());
        Conflict conflict = result.conflicts().get(0);
        assertEquals(id, conflict.noteId());
        NoteId copyId = conflict.conflictedCopyId();

        assertEquals("local version", localNotes.get(id).content().value());
        assertEquals("local version", remoteNotes.get(id).content().value());
        assertEquals("remote version", localNotes.get(copyId).content().value());
        assertEquals("remote version", remoteNotes.get(copyId).content().value());

        assertEquals(2, localNotes.listAll().size());
        assertEquals(2, remoteNotes.listAll().size());
        assertTrue(result.pushed().isEmpty());
        assertTrue(result.pulled().isEmpty());
    }

    @Test
    void deleteVersusEditKeepsTheEdit() {
        NoteId id = localNotes.add("base");
        sync.sync();
        localNotes.delete(id);
        remoteNotes.edit(id, "edited");

        SyncResult result = sync.sync();

        assertTrue(result.conflicts().isEmpty());
        assertEquals(List.of(id), result.pulled());
        assertEquals("edited", localNotes.get(id).content().value());
        assertEquals("edited", remoteNotes.get(id).content().value());
    }

    @Test
    void editVersusDeleteKeepsTheEdit() {
        NoteId id = localNotes.add("base");
        sync.sync();
        localNotes.edit(id, "edited");
        remoteNotes.delete(id);

        SyncResult result = sync.sync();

        assertTrue(result.conflicts().isEmpty());
        assertEquals(List.of(id), result.pushed());
        assertEquals("edited", localNotes.get(id).content().value());
        assertEquals("edited", remoteNotes.get(id).content().value());
    }

    @Test
    void baselineAdvancesAcrossRoundsSoLaterOneSidedEditsDoNotConflict() {
        NoteId id = localNotes.add("v1");
        sync.sync();
        localNotes.edit(id, "v2");
        sync.sync();
        remoteNotes.edit(id, "v3");

        SyncResult result = sync.sync();

        assertTrue(result.conflicts().isEmpty());
        assertEquals(List.of(id), result.pulled());
        assertEquals("v3", localNotes.get(id).content().value());
        assertEquals("v3", remoteNotes.get(id).content().value());
    }

    @Test
    void syncIsIdempotentAfterResolvingAConflict() {
        NoteId id = localNotes.add("base");
        sync.sync();
        localNotes.edit(id, "local version");
        remoteNotes.edit(id, "remote version");
        sync.sync();

        SyncResult again = sync.sync();

        assertTrue(again.isClean());
    }

    @Test
    void syncConvergesBothStores() {
        NoteId a = localNotes.add("a");
        NoteId b = remoteNotes.add("b");

        SyncResult result = sync.sync();

        assertEquals(List.of(a), result.pushed());
        assertEquals(List.of(b), result.pulled());
        assertEquals(2, local.findAll().size());
        assertEquals(Set.copyOf(local.findAll()), Set.copyOf(remote.findAll()));
    }

    private static Supplier<NoteId> sequentialIds() {
        AtomicInteger counter = new AtomicInteger();
        return () -> NoteId.of("n" + counter.incrementAndGet());
    }
}
