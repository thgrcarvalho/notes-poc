package dev.thgrcarvalho.notes.infrastructure;

import dev.thgrcarvalho.notes.domain.Note;
import dev.thgrcarvalho.notes.domain.NoteId;
import dev.thgrcarvalho.notes.domain.NoteRepository;

import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

public final class InMemoryNoteRepository implements NoteRepository {

    private final Map<NoteId, Note> notes = new ConcurrentHashMap<>();

    @Override
    public void save(Note note) {
        Objects.requireNonNull(note, "note");
        notes.put(note.id(), note);
    }

    @Override
    public Optional<Note> findById(NoteId id) {
        Objects.requireNonNull(id, "id");
        return Optional.ofNullable(notes.get(id));
    }

    @Override
    public List<Note> findAll() {
        return List.copyOf(notes.values());
    }
}
