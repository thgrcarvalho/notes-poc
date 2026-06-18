package dev.thgrcarvalho.notes.application;

import dev.thgrcarvalho.notes.domain.Note;
import dev.thgrcarvalho.notes.domain.NoteId;
import dev.thgrcarvalho.notes.domain.NoteRepository;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.function.Supplier;

public final class NoteSyncService {

    private final NoteRepository local;
    private final NoteRepository remote;
    private final Supplier<NoteId> ids;
    private final Map<NoteId, Note> baseline = new HashMap<>();

    public NoteSyncService(NoteRepository local, NoteRepository remote, Supplier<NoteId> ids) {
        this.local = Objects.requireNonNull(local, "local");
        this.remote = Objects.requireNonNull(remote, "remote");
        this.ids = Objects.requireNonNull(ids, "ids");
    }

    public SyncResult sync() {
        List<NoteId> pushed = new ArrayList<>();
        List<NoteId> pulled = new ArrayList<>();
        List<Conflict> conflicts = new ArrayList<>();
        Map<NoteId, Note> nextBaseline = new HashMap<>(baseline);

        for (NoteId id : allIds()) {
            Note base = baseline.get(id);
            Note onLocal = local.findById(id).orElse(null);
            Note onRemote = remote.findById(id).orElse(null);

            boolean localChanged = !sameState(onLocal, base);
            boolean remoteChanged = !sameState(onRemote, base);

            if (!localChanged && !remoteChanged) {
                continue;
            }
            if (localChanged && !remoteChanged) {
                remote.save(onLocal);
                nextBaseline.put(id, onLocal);
                pushed.add(id);
                continue;
            }
            if (!localChanged && remoteChanged) {
                local.save(onRemote);
                nextBaseline.put(id, onRemote);
                pulled.add(id);
                continue;
            }
            if (sameState(onLocal, onRemote)) {
                if (onLocal == null) {
                    nextBaseline.remove(id);
                } else {
                    nextBaseline.put(id, onLocal);
                }
                continue;
            }
            resolve(id, onLocal, onRemote, pushed, pulled, conflicts, nextBaseline);
        }

        baseline.clear();
        baseline.putAll(nextBaseline);
        return new SyncResult(pushed, pulled, conflicts);
    }

    private void resolve(NoteId id, Note onLocal, Note onRemote, List<NoteId> pushed, List<NoteId> pulled,
                         List<Conflict> conflicts, Map<NoteId, Note> nextBaseline) {
        boolean localLive = onLocal != null && onLocal.isLive();
        boolean remoteLive = onRemote != null && onRemote.isLive();

        if (localLive && remoteLive) {
            remote.save(onLocal);
            NoteId copyId = ids.get();
            Note copy = Note.create(copyId, onRemote.content());
            local.save(copy);
            remote.save(copy);
            nextBaseline.put(id, onLocal);
            nextBaseline.put(copyId, copy);
            conflicts.add(new Conflict(id, copyId));
            return;
        }

        Note winner = localLive ? onLocal : onRemote;
        local.save(winner);
        remote.save(winner);
        nextBaseline.put(id, winner);
        if (winner.equals(onLocal)) {
            pushed.add(id);
        } else {
            pulled.add(id);
        }
    }

    private Set<NoteId> allIds() {
        Set<NoteId> all = new LinkedHashSet<>();
        local.findAll().forEach(note -> all.add(note.id()));
        remote.findAll().forEach(note -> all.add(note.id()));
        all.addAll(baseline.keySet());
        return all;
    }

    private static boolean sameState(Note a, Note b) {
        if (a == null || b == null) {
            return a == b;
        }
        return a.content().equals(b.content()) && a.deleted() == b.deleted();
    }
}
