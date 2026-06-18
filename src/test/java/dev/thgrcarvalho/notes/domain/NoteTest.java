package dev.thgrcarvalho.notes.domain;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class NoteTest {

    private static final NoteId ID = NoteId.of("n1");

    @Test
    void createMakesALiveNote() {
        Note note = Note.create(ID, NoteContent.of("hi"));

        assertTrue(note.isLive());
        assertFalse(note.deleted());
    }

    @Test
    void withContentReplacesContentAndStaysLive() {
        Note note = Note.create(ID, NoteContent.of("a")).withContent(NoteContent.of("b"));

        assertEquals(NoteContent.of("b"), note.content());
        assertTrue(note.isLive());
    }

    @Test
    void asDeletedTombstonesButKeepsIdentityAndContent() {
        Note note = Note.create(ID, NoteContent.of("a")).asDeleted();

        assertTrue(note.deleted());
        assertEquals(ID, note.id());
        assertEquals(NoteContent.of("a"), note.content());
    }

    @Test
    void equalityCoversIdContentAndDeletedFlag() {
        assertEquals(Note.create(ID, NoteContent.of("a")), Note.create(ID, NoteContent.of("a")));
        assertNotEquals(Note.create(ID, NoteContent.of("a")), Note.create(ID, NoteContent.of("a")).asDeleted());
    }

    @Test
    void rejectsNulls() {
        assertThrows(NullPointerException.class, () -> Note.create(null, NoteContent.of("a")));
    }
}
