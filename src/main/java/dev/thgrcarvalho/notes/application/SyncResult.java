package dev.thgrcarvalho.notes.application;

import dev.thgrcarvalho.notes.domain.NoteId;

import java.util.List;
import java.util.Objects;

public record SyncResult(List<NoteId> pushed, List<NoteId> pulled, List<Conflict> conflicts) {

    public SyncResult {
        Objects.requireNonNull(pushed, "pushed");
        Objects.requireNonNull(pulled, "pulled");
        Objects.requireNonNull(conflicts, "conflicts");
        pushed = List.copyOf(pushed);
        pulled = List.copyOf(pulled);
        conflicts = List.copyOf(conflicts);
    }

    public boolean isClean() {
        return pushed.isEmpty() && pulled.isEmpty() && conflicts.isEmpty();
    }
}
