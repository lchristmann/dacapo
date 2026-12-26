# Testing <!-- omit in toc -->

Tests here exist to notice when something a musician relies on breaks. They run on the JVM, without an emulator.

- [What is tested how](#what-is-tested-how)
- [By hand](#by-hand)
- [Pitfalls](#pitfalls)

## What is tested how

| Subject | Kind | Examples |
|---------|------|----------|
| `domain` | Plain unit tests | Which piece is suggested; what counts as a chord. Every guitar grip is checked to sound like its chord |
| `data` | Repository on a real in-memory Room database | Order after moving, cascading deletes, a backup's round trip, a failing restore that changes nothing |
| `ui` logic | Unit tests | Form validation, durations, reading and writing files |
| The app | `AppJourneyTest`: Compose UI on the real repository | From the empty app to the first piece; practising; sharing a link; building a setlist |

There are no mocks. The only stand-ins are a fixed clock and an in-memory database.

Coverage must stay above 80 % of lines. `domain` and `data` are close to 100 %; what is missing is mostly drawing code that
Robolectric does not execute.

## By hand

Before a release, on a device or emulator, with the signed and minified APK:

1. Restore a backup through the file picker, save it again, compare.
2. Drag a piece into another collection.
3. Share a link from a browser and attach it to a piece.
4. Start practising, rotate, open a link, come back: the clock has kept running.
5. Look at every world in light and dark, in German, and with the largest font.

## Pitfalls

- **Waiting in Compose tests:** `waitUntil` does not move Robolectric's main looper, but answers from the database arrive
  through it. And a change in the database is not yet a change on the screen. `waitFor` in `AppJourneyTest` takes care of
  both; without it, tests fail now and then, preferably on slow machines.
- **Android version:** Robolectric is pinned to API 36 in `robolectric.properties`, as it does not support the target API yet.
