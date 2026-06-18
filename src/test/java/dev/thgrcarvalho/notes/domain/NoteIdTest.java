package dev.thgrcarvalho.notes.domain;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class NoteIdTest {

    @Test
    void rejectsBlank() {
        assertThrows(IllegalArgumentException.class, () -> NoteId.of("  "));
    }

    @Test
    void rejectsNull() {
        assertThrows(NullPointerException.class, () -> NoteId.of(null));
    }

    @Test
    void stripsSurroundingWhitespace() {
        assertEquals("n1", NoteId.of("  n1  ").value());
    }

    @Test
    void toStringIsTheValue() {
        assertEquals("n1", NoteId.of("n1").toString());
    }
}
