package dev.thgrcarvalho.notes.domain;

import java.util.Objects;

public record Note(NoteId id, NoteContent content, boolean deleted) {

    public Note {
        Objects.requireNonNull(id, "id");
        Objects.requireNonNull(content, "content");
    }

    public static Note create(NoteId id, NoteContent content) {
        return new Note(id, content, false);
    }

    public Note withContent(NoteContent newContent) {
        return new Note(id, newContent, deleted);
    }

    public Note asDeleted() {
        return new Note(id, content, true);
    }

    public boolean isLive() {
        return !deleted;
    }
}
