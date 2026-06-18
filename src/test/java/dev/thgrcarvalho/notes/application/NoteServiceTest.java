package dev.thgrcarvalho.notes.application;

import dev.thgrcarvalho.notes.domain.NoteId;
import dev.thgrcarvalho.notes.domain.UnknownNoteException;
import dev.thgrcarvalho.notes.infrastructure.InMemoryNoteRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.Supplier;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class NoteServiceTest {

    private NoteService service;

    @BeforeEach
    void setUp() {
        service = new NoteService(new InMemoryNoteRepository(), sequentialIds());
    }

    @Test
    void addCreatesARetrievableNote() {
        NoteId id = service.add("hello");

        assertEquals("hello", service.get(id).content().value());
    }

    @Test
    void editChangesContent() {
        NoteId id = service.add("v1");
        service.edit(id, "v2");

        assertEquals("v2", service.get(id).content().value());
    }

    @Test
    void editingAnUnknownNoteThrows() {
        UnknownNoteException ex = assertThrows(UnknownNoteException.class, () -> service.edit(NoteId.of("ghost"), "x"));
        assertEquals(NoteId.of("ghost"), ex.id());
    }

    @Test
    void deleteHidesTheNoteFromListingAndGet() {
        NoteId id = service.add("bye");
        service.delete(id);

        assertTrue(service.listAll().isEmpty());
        assertThrows(UnknownNoteException.class, () -> service.get(id));
    }

    @Test
    void editingADeletedNoteThrows() {
        NoteId id = service.add("x");
        service.delete(id);

        assertThrows(UnknownNoteException.class, () -> service.edit(id, "y"));
    }

    @Test
    void deletingAnUnknownNoteThrows() {
        assertThrows(UnknownNoteException.class, () -> service.delete(NoteId.of("ghost")));
    }

    @Test
    void listAllReturnsOnlyLiveNotes() {
        NoteId a = service.add("a");
        service.add("b");
        service.delete(a);

        List<String> contents = service.listAll().stream().map(note -> note.content().value()).toList();
        assertEquals(List.of("b"), contents);
    }

    private static Supplier<NoteId> sequentialIds() {
        AtomicInteger counter = new AtomicInteger();
        return () -> NoteId.of("n" + counter.incrementAndGet());
    }
}
