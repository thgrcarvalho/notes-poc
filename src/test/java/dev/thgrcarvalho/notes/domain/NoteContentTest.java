package dev.thgrcarvalho.notes.domain;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class NoteContentTest {

    @Test
    void allowsEmptyContent() {
        assertEquals("", NoteContent.of("").value());
    }

    @Test
    void preservesWhitespaceAndFormatting() {
        assertEquals("  line one\n  line two  ", NoteContent.of("  line one\n  line two  ").value());
    }

    @Test
    void rejectsNull() {
        assertThrows(NullPointerException.class, () -> NoteContent.of(null));
    }

    @Test
    void equalityIsByValue() {
        assertEquals(NoteContent.of("note"), NoteContent.of("note"));
    }
}
