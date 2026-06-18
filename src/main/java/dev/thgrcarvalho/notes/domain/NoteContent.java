package dev.thgrcarvalho.notes.domain;

import java.util.Objects;

public record NoteContent(String value) {

    public NoteContent {
        Objects.requireNonNull(value, "value");
    }

    public static NoteContent of(String value) {
        return new NoteContent(value);
    }

    @Override
    public String toString() {
        return value;
    }
}
