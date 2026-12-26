# Architecture <!-- omit in toc -->

How the code is organised, and the few ideas that hold it together.

- [Three packages](#three-packages)
- [One snapshot](#one-snapshot)
- [How a change travels](#how-a-change-travels)
- [Navigation](#navigation)
- [Worlds](#worlds)
- [State that must survive](#state-that-must-survive)
- [Where do I change...](#where-do-i-change)

## Three packages

```
com.lchristmann.dacapo
├── domain/      What a library is and what can be concluded from it. Plain Kotlin, no Android, no I/O.
├── data/        Room entities and DAO, the repository, the backup format.
├── ui/          Compose screens by feature, plus components/ and theme/.
├── DacapoApp    The object graph (AppContainer), written by hand.
└── MainActivity The only activity. Launcher and share target.
```

`ui` and `data` both know `domain`; `domain` knows neither. Only the two view models touch `data`. It is one Gradle module:
the packages are small, and module boundaries would cost more than they protect.

## One snapshot

`LibraryRepository.library` is a `Flow<Library>` that joins all seven tables into one immutable object: instruments with
their collections, pieces, links and practice sessions, plus the setlists. There is no query per screen. Instead, screens
call plain functions on the snapshot:

| Function | Used by |
|----------|---------|
| `Today.plan(library, now, zone)` | Today: suggestions, rusty pieces, minutes per weekday |
| `library.search(filter)` | Search, attaching a shared link |
| `instrument.rows(collapsed)` and `rows.arrangement(collapsed)` | An instrument's page, and reading back the order after dragging |
| `NoteSheet.parse(notes)`, `GuitarShape.of(chord)` | Chord sheets |

This is only reasonable because the data is small: one person's repertoire, hundreds of pieces, not millions. In return
every rule is a pure function that a test can call without a database, and screens cannot show contradicting states.

## How a change travels

1. A screen calls one function on `LibraryViewModel`, such as `setStatus(id, PLAYABLE)`.
2. It launches the matching `suspend` function of the repository in the application's scope, not the screen's. Attaching a
   shared link closes the activity immediately, and the change must still be saved.
3. Room notices the changed table, the repository emits a new `Library`, Compose redraws what differs.

There is no optimistic state and nothing to invalidate. Changes that touch several rows run in one transaction. Restoring a
backup is one transaction too: a broken file changes nothing.

## Navigation

Destinations are `@Serializable` keys in `ui/DacapoNavigation.kt`, the back stack is a list of them. The three tabs are not
destinations but state of the home screen. When the app is opened through the share sheet, `ShareKey` is the first entry
instead of `HomeKey`, and finishing leads back to the app the link came from.

## Worlds

A `World` is a set of colours. `DacapoTheme(style)` provides the world of an instrument and maps it onto Material's colour
scheme, so that Material components fit in by themselves. It nests: Today is paper, the card on it is lacquer. The rows of an
instrument's page are drawn in `components/PieceRow.kt`, one composable per style. See [Design](design.md).

## State that must survive

| State | Kept in |
|-------|---------|
| The library | Room |
| Back stack, selected tab, collapsed collections, search text | Saved instance state |
| A half-filled form | `PieceDraft`, serialised into saved instance state |
| A running practice session | Only its start time. The clock is right after rotation, a detour to a video or a killed process |

## Where do I change...

| ...this | here |
|---------|------|
| What Today suggests | `domain/Today.kt` |
| Which sites are recognised | `domain/LinkKind.kt` (and the `CASE` in the migration's `export.sql`) |
| Chords and grips | `domain/Chord.kt`, `domain/GuitarShape.kt` |
| Colours of a world | `ui/theme/World.kt` |
| A new instrument style | `InstrumentStyle`, then follow the compiler through the `when`s |
| The database schema | `data/Entities.kt`, raise the version, add a `Migration`, commit the new file in `app/schemas` |
| The backup format | `data/Backup.kt` and [backup-format.md](backup-format.md); raise `VERSION` if old apps cannot read it |
