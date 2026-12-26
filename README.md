# Dacapo <!-- omit in toc -->

[![CI](https://github.com/lchristmann/dacapo/actions/workflows/ci.yml/badge.svg)](https://github.com/lchristmann/dacapo/actions/workflows/ci.yml)
[![Release](https://img.shields.io/github/v/release/lchristmann/dacapo)](https://github.com/lchristmann/dacapo/releases/latest)
[![License: MIT](https://img.shields.io/badge/License-MIT-blue.svg)](LICENSE)

![Android](https://img.shields.io/badge/Android-8.0+-34A853?logo=android&logoColor=white)
![Kotlin](https://img.shields.io/badge/Kotlin-2.5-7F52FF?logo=kotlin&logoColor=white)
![Jetpack Compose](https://img.shields.io/badge/Jetpack_Compose-Material_3-4285F4?logo=jetpackcompose&logoColor=white)
![Room](https://img.shields.io/badge/Room-SQLite-003B57?logo=sqlite&logoColor=white)
![Robolectric](https://img.shields.io/badge/Robolectric-Testing-34A853)
![detekt](https://img.shields.io/badge/detekt-Static_Analysis-7F52FF)
![ktlint](https://img.shields.io/badge/ktlint-Code_Style-7F52FF)
![Gradle](https://img.shields.io/badge/Gradle-9-02303A?logo=gradle&logoColor=white)
![GitHub Actions](https://img.shields.io/badge/GitHub_Actions-CI-2088FF?logo=githubactions&logoColor=white)

A native Android app for the pieces you play, are learning, and want to learn, on any instrument.

*Da capo* is what a score says when you should go back to the beginning and play it again. That is what practising is, and
it is what this app is: [Simple Music Manager](https://github.com/lchristmann/simple-music-manager), played again from the
top. That the word also contains the guitarist's *capo* is a happy accident.

| Today | Piano | Guitar | A piece | Voice |
|-------|-------|--------|---------|-------|
| ![Today](docs/screenshots/today.png) | ![Piano](docs/screenshots/piano.png) | ![Guitar](docs/screenshots/guitar.png) | ![A piece with chords](docs/screenshots/piece.png) | ![Voice](docs/screenshots/voice.png) |

## Table of Contents <!-- omit in toc -->

- [What it does](#what-it-does)
- [What changed from Simple Music Manager](#what-changed-from-simple-music-manager)
- [Tech stack](#tech-stack)
- [Architecture](#architecture)
- [Data model](#data-model)
- [Quality](#quality)
- [Getting started](#getting-started)
- [Documentation](#documentation)

## What it does

- **Today** answers "what should I play now?" with one piece: the one you are learning that has waited longest. Below it
  are the pieces you can play but have not touched for a month.
- **Instruments** each have a world of their own. Piano pieces are the keys of a keyboard, guitar pieces are strings with a
  finger that moves up the neck as you get better, songs are recordings that light up. Swipe from one to the next.
- **Notes become a chord sheet.** Write `capo: 4` and `verse: Em, D/F#, C` as you would on paper, and get a capo badge, the
  progression in large type and the grips: on six strings for a guitar, on keys for a piano.
- **Practice mode** shows the piece and a clock, keeps the display on, and writes down that you played.
- **Setlists** are programmes for an occasion that can be played through from first to last.
- **Share a link** from YouTube, MuseScore or a browser and it lands at the right piece. What kind of link it is, the app
  sees for itself.
- **Yours alone:** no account, no server, no internet permission. One readable [backup file](docs/backup-format.md) holds
  everything.

English and German, light and dark.

## What changed from Simple Music Manager

| Simple Music Manager | Dacapo |
|----------------------|--------|
| A frontend to look, a separate backend to edit | One place: what you see is what you change |
| Instrument → collection → piece, one page load each | All collections of an instrument on one page, search everywhere |
| Three fixed link fields; tabs ended up under "lyrics" | Any number of links, their kind recognised by address |
| Chords as plain text in the notes | The same text, drawn as chords |
| A status, but no memory of practising | A practice log, and suggestions that follow from it |
| Drag to sort within a collection, elsewhere to move | One gesture sorts and moves |
| A server to run and a login | An app |

Not carried over on purpose: several users, and with them accounts and roles. A phone has one owner.

## Tech stack

| Concern | Choice | Why |
|---------|--------|-----|
| Language | Kotlin | The platform's language |
| UI | Jetpack Compose, Material 3 | The instrument worlds are custom drawing, which Compose makes ordinary code |
| Navigation | Navigation 3 | The back stack is a plain list of typed keys |
| Persistence | Room on SQLite | Queries checked at compile time, schema versions checked in |
| State | ViewModel, Coroutines, Flow | One immutable snapshot flows from the database to the screen |
| Backup format | kotlinx.serialization | JSON without reflection, survives minification |
| Dragging | [Reorderable](https://github.com/Calvin-LL/Reorderable) | The one UI library; drag and drop in lazy lists is hard to get right |
| Tests | JUnit, Robolectric, Compose UI Test, Turbine | Real database and real UI on the JVM, without an emulator |
| Analysis | ktlint (via Spotless), detekt with Compose rules, Android Lint, Kover | See [Quality](#quality) |

The considered alternatives, NativePHP among them, are in [docs/decisions.md](docs/decisions.md).

## Architecture

```mermaid
flowchart LR
    subgraph ui [ui]
        Screens[Compose screens]
        VM[LibraryViewModel<br>BackupViewModel]
    end
    subgraph domain [domain: plain Kotlin]
        Library[(Library<br>snapshot)]
        Logic[Today, Search,<br>Chords, Arrangement]
    end
    subgraph data [data]
        Repo[LibraryRepository]
        Room[(Room / SQLite)]
        Backup[Backup file]
    end
    Room -- Flow --> Repo -- Library --> VM -- StateFlow --> Screens
    Screens -- "one function per action" --> VM --> Repo --> Room
    Repo <--> Backup
    Screens -. derive with .-> Logic
```

Data flows one way. The repository joins all tables into a single immutable `Library`; every screen is a function of that
snapshot. A change goes into the database and comes back as a new snapshot, so no two screens can ever disagree.
More in [docs/architecture.md](docs/architecture.md).

## Data model

```mermaid
erDiagram
    instruments {
        integer id PK
        text name
        text style "KEYS, STRINGS, VOICE, STAVE"
        integer position
    }
    collections {
        integer id PK
        integer instrumentId FK
        text name
        integer position
    }
    pieces {
        integer id PK
        integer collectionId FK
        text title
        text artist
        text arranger
        text status "WISHED, LEARNING, PLAYABLE"
        text difficulty "EASY, MEDIUM, HARD"
        text notes
        integer position
        integer addedAt "epoch milliseconds"
    }
    links {
        integer id PK
        integer pieceId FK
        text url
        text kind "SHEET, TABS, LYRICS, VIDEO, OTHER"
        integer position
    }
    practice_sessions {
        integer id PK
        integer pieceId FK
        integer at "epoch milliseconds"
        integer seconds
    }
    setlists {
        integer id PK
        text name
        integer position
    }
    setlist_pieces {
        integer setlistId PK, FK
        integer pieceId PK, FK
        integer position
    }
    instruments ||--o{ collections : "instrumentId"
    collections ||--o{ pieces : "collectionId"
    pieces ||--o{ links : "pieceId"
    pieces ||--o{ practice_sessions : "pieceId"
    setlists ||--o{ setlist_pieces : "setlistId"
    pieces ||--o{ setlist_pieces : "pieceId"
```

All foreign keys cascade on delete. The source of truth is `data/Entities.kt`; Room writes every version of the schema to
[app/schemas](app/schemas).

## Quality

Every push runs three independent jobs ([ci.yml](.github/workflows/ci.yml)):

| Job | What has to hold |
|-----|------------------|
| Lint and static analysis | ktlint formatting, detekt with Compose rules, Android Lint with warnings as errors |
| Tests and coverage | All tests, at least 80 % line coverage |
| Release build | The minified release builds |

What is tested how, and what is not: [docs/testing.md](docs/testing.md).

## Getting started

**To use the app**, download the APK from the [latest release](https://github.com/lchristmann/dacapo/releases/latest) on your
phone and open it. It needs Android 8.0 or newer.

**To build it yourself**, you need JDK 21 and the Android SDK; Android Studio brings both.

```shell
git clone https://github.com/lchristmann/dacapo.git && cd dacapo
./gradlew installDebug
```

To see the app filled, copy [docs/demo.dacapo.json](docs/demo.dacapo.json) to the device and choose *Restore a backup*.
Everyday commands and how to sign a release are in [docs/development.md](docs/development.md).

Coming from Simple Music Manager? [tools/migrate-from-smm](tools/migrate-from-smm/README.md) brings your data along.

## Documentation

- [Architecture](docs/architecture.md): layers, data flow, where to change what
- [Decisions](docs/decisions.md): technology choices, their alternatives and their price
- [Design](docs/design.md): the worlds, the signs, the rules behind them
- [Development](docs/development.md): commands, conventions, releasing
- [Testing](docs/testing.md): strategy and pitfalls
- [Backup format](docs/backup-format.md): the JSON file, field by field

The code is under the [MIT License](LICENSE). The typefaces Instrument Serif and Instrument Sans are under the SIL Open
Font License, see [licenses](licenses).
