package dev.thgrcarvalho.notes.domain;

public abstract sealed class NoteException extends RuntimeException
        permits UnknownNoteException {

    protected NoteException(String message) {
        super(message);
    }
}
