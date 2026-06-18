package dev.thgrcarvalho.notes.application;

import dev.thgrcarvalho.notes.domain.Note;
import dev.thgrcarvalho.notes.domain.NoteContent;
import dev.thgrcarvalho.notes.domain.NoteId;
import dev.thgrcarvalho.notes.domain.NoteRepository;
import dev.thgrcarvalho.notes.domain.UnknownNoteException;

import java.util.List;
import java.util.Objects;
import java.util.function.Supplier;

public final class NoteService {

    private final NoteRepository repository;
    private final Supplier<NoteId> ids;

    public NoteService(NoteRepository repository, Supplier<NoteId> ids) {
        this.repository = Objects.requireNonNull(repository, "repository");
        this.ids = Objects.requireNonNull(ids, "ids");
    }

    public NoteId add(String content) {
        NoteId id = ids.get();
        repository.save(Note.create(id, NoteContent.of(content)));
        return id;
    }

    public void edit(NoteId id, String content) {
        Note note = require(id);
        repository.save(note.withContent(NoteContent.of(content)));
    }

    public void delete(NoteId id) {
        Note note = require(id);
        repository.save(note.asDeleted());
    }

    public Note get(NoteId id) {
        return require(id);
    }

    public List<Note> listAll() {
        return repository.findAll().stream().filter(Note::isLive).toList();
    }

    private Note require(NoteId id) {
        Objects.requireNonNull(id, "id");
        return repository.findById(id)
                .filter(Note::isLive)
                .orElseThrow(() -> new UnknownNoteException(id));
    }
}
