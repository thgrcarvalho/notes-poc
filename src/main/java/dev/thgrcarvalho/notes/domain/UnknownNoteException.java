package dev.thgrcarvalho.notes.domain;

public final class UnknownNoteException extends NoteException {

    private final NoteId id;

    public UnknownNoteException(NoteId id) {
        super("no note found with id " + id);
        this.id = id;
    }

    public NoteId id() {
        return id;
    }
}
