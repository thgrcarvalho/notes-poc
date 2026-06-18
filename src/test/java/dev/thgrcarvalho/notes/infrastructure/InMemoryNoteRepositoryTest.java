package dev.thgrcarvalho.notes.infrastructure;

import dev.thgrcarvalho.notes.domain.Note;
import dev.thgrcarvalho.notes.domain.NoteContent;
import dev.thgrcarvalho.notes.domain.NoteId;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class InMemoryNoteRepositoryTest {

    private static final NoteId N1 = NoteId.of("n1");
    private static final NoteId N2 = NoteId.of("n2");

    @Test
    void savedNoteIsFoundById() {
        InMemoryNoteRepository repository = new InMemoryNoteRepository();
        repository.save(Note.create(N1, NoteContent.of("a")));

        assertEquals("a", repository.findById(N1).orElseThrow().content().value());
    }

    @Test
    void findByIdIsEmptyForUnknownId() {
        InMemoryNoteRepository repository = new InMemoryNoteRepository();
        assertTrue(repository.findById(NoteId.of("nope")).isEmpty());
    }

    @Test
    void findAllIncludesTombstones() {
        InMemoryNoteRepository repository = new InMemoryNoteRepository();
        repository.save(Note.create(N1, NoteContent.of("a")));
        repository.save(Note.create(N2, NoteContent.of("b")).asDeleted());

        assertEquals(2, repository.findAll().size());
    }

    @Test
    void saveOverwritesTheNoteWithTheSameId() {
        InMemoryNoteRepository repository = new InMemoryNoteRepository();
        repository.save(Note.create(N1, NoteContent.of("a")));
        repository.save(Note.create(N1, NoteContent.of("b")));

        assertEquals(1, repository.findAll().size());
        assertEquals("b", repository.findById(N1).orElseThrow().content().value());
    }
}
