package dev.thgrcarvalho.notes.application;

import dev.thgrcarvalho.notes.domain.NoteId;

import java.util.Objects;

public record Conflict(NoteId noteId, NoteId conflictedCopyId) {

    public Conflict {
        Objects.requireNonNull(noteId, "noteId");
        Objects.requireNonNull(conflictedCopyId, "conflictedCopyId");
    }
}
