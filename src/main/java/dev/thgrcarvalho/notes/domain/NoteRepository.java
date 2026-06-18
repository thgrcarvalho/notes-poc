package dev.thgrcarvalho.notes.domain;

import java.util.List;
import java.util.Optional;

public interface NoteRepository {

    void save(Note note);

    Optional<Note> findById(NoteId id);

    List<Note> findAll();
}
