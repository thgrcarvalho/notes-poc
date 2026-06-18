# notes-poc

OOAD exercise: a **note-taking system** with **two-store sync and conflict detection**. You add, edit, delete, and list notes against a store, and you **sync** two stores (a local one and a remote one) so changes flow both ways — and when the *same* note was edited differently on both sides since the last sync, it doesn't silently drop one: it **keeps both**.

Pure Java 21 + JUnit 5. No external dependencies.

## Caller API

```java
Supplier<NoteId> ids = () -> NoteId.of(UUID.randomUUID().toString());

NoteService phone  = new NoteService(local, ids);     // one store...
NoteService laptop = new NoteService(remote, ids);    // ...and another
NoteSyncService sync = new NoteSyncService(local, remote, ids);

NoteId n = phone.add("buy milk");   // add
phone.edit(n, "buy oat milk");      // edit
sync.sync();                        // laptop now has it too

// both devices edit the SAME note before the next sync:
phone.edit(n, "buy oat milk");
laptop.edit(n, "buy almond milk");

SyncResult result = sync.sync();
result.conflicts();                 // [Conflict(n, copyId)] — kept both
phone.get(n).content();             // "buy oat milk"      (original keeps the local edit)
phone.get(copyId).content();        // "buy almond milk"   (a conflicted copy carries the other)
```

`add` creates a new note (generated id), `edit` changes one, `delete` removes it (recoverably, as a tombstone), `listAll` returns the live notes. **save** is the persistence itself: every operation is written straight through the `NoteRepository` (load → mutate → save), so there is no unsaved buffer — a saved note is a persisted note.

## Design

DDD-lite hexagonal layering. Dependencies point inward: `infrastructure → application → domain`, and `domain` depends on nothing.

```
dev.thgrcarvalho.notes
├── domain/                          ← types, contracts, validation
│   ├── Note                         (AGGREGATE root: id + content + deleted/tombstone)
│   ├── NoteId / NoteContent         (value objects)
│   ├── NoteRepository               (port: save / findById / findAll)
│   └── NoteException                (sealed: UnknownNote)
├── application/
│   ├── NoteService                  (single-store use cases: add / edit / delete / get / listAll)
│   ├── NoteSyncService              (two-store reconciliation with a baseline)
│   └── SyncResult / Conflict        (what a sync did: pushed / pulled / conflicts)
└── infrastructure/
    └── InMemoryNoteRepository       (Map-backed adapter; one instance per store)
```

### The note is its own aggregate — there is no "notebook"

Unlike the file share (where a `Vault` owns its files to enforce *unique name within the vault*), notes have **no cross-note invariant** — each has a generated `NoteId` and stands alone. So `Note` is itself a small **aggregate root**, and `NoteRepository` is just a collection of them. This is what makes sync natural: it reconciles two repositories note-by-note, with no aggregate boundary to coordinate across.

`Note` is an **immutable record** (`withContent`, `asDeleted` return new instances), which matters for sync: notes are copied between two stores and a conflicted copy is spun off, and immutability means no aliasing surprises across the two repositories.

### Deletions are tombstones

`delete` doesn't drop a note; it flips it to a **deleted** tombstone that stays in the store. `listAll` and `get` hide tombstones (and editing/getting one throws `UnknownNoteException`), but sync needs them: a tombstone is how the system tells "deleted" apart from "never seen here", so a deletion can **propagate** to the other store instead of the note simply reappearing on the next sync.

### Sync: a baseline is what makes conflict detection possible

`NoteSyncService` holds a **baseline** — the agreed state of each note at the *last* successful sync. That third reference point is the whole trick: comparing each side against the baseline tells a one-sided change apart from a genuine concurrent edit. For every note id across both stores and the baseline:

| local vs base | remote vs base | outcome |
|---|---|---|
| unchanged | unchanged | nothing to do |
| changed | unchanged | **push** local → remote |
| unchanged | changed | **pull** remote → local |
| changed | changed, *to the same value* | converged — no conflict |
| changed | changed, *differently* | **conflict** (see below) |

When both sides changed a note **differently**, it resolves by **keeping both**: the original id keeps the local edit (propagated to remote), and a brand-new note — the **conflicted copy** — carries the remote edit, added to both stores. Nothing is lost, and `SyncResult.conflicts()` reports the `(original, copy)` pairing. The one asymmetric case is **delete vs edit**: rather than keep "both", it keeps the **edit** (a deletion has no content worth preserving), so an edit is never lost to a concurrent delete.

After any sync the two stores are **identical** (convergent), and a sync with nothing new to do is a **no-op** (`SyncResult.isClean()`) — running it twice changes nothing.

### Determinism

Ids come from an injected `Supplier<NoteId>` (production: random UUIDs; tests: a deterministic sequence), so both note creation and conflicted-copy creation are reproducible. There are no clocks or wall-times in the model — "changed since last sync" is decided by **content**, not timestamps, so editing a note back to its previous value correctly counts as *no change*.

### Errors as API

`UnknownNoteException` (carrying the `id()`) is the single domain-state failure, under a **sealed** `NoteException` base so a caller can switch it exhaustively. A blank id is rejected earlier at value-object construction (`IllegalArgumentException`), and a null payload at `Objects.requireNonNull` — argument errors kept separate from domain-state ones.

## Deferred (intentionally out of scope)

A real remote backend / network transport (the "remote" is a second in-memory repository), field-level 3-way merge (a concurrent edit conflicts on the whole note, not per-line), version vectors / causal ordering (the baseline is a simple last-synced snapshot), tombstone garbage collection (tombstones live forever here), an explicit "undelete" verb (sync resurrects via the delete-vs-edit rule, but the single-store API has no restore), note titles / timestamps / ordering of `listAll`, syncing more than two stores, and concurrent access (each repository is thread-safe, but a sync run assumes the two stores aren't being mutated underneath it).

## Build & test

```bash
./gradlew test
```

Requires JDK 21.

## Source

OOAD Challenges Round 2 — item 3, from [diegopacheco.github.io/tech-resources/java-resources.html](https://diegopacheco.github.io/tech-resources/java-resources.html).
