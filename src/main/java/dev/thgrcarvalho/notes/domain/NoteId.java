package dev.thgrcarvalho.notes.domain;

import java.util.Objects;

public record NoteId(String value) {

    public NoteId {
        Objects.requireNonNull(value, "value");
        value = value.strip();
        if (value.isEmpty()) {
            throw new IllegalArgumentException("note id must not be blank");
        }
    }

    public static NoteId of(String value) {
        return new NoteId(value);
    }

    @Override
    public String toString() {
        return value;
    }
}
