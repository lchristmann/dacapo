# Decisions <!-- omit in toc -->

What was chosen, what was not, and what it costs.

- [Kotlin and Compose instead of NativePHP](#kotlin-and-compose-instead-of-nativephp)
- [On the device instead of on a server](#on-the-device-instead-of-on-a-server)
- [A file as the way in and out](#a-file-as-the-way-in-and-out)
- [One snapshot instead of a query per screen](#one-snapshot-instead-of-a-query-per-screen)
- [Dependency injection by hand](#dependency-injection-by-hand)
- [Room 2 instead of Room 3](#room-2-instead-of-room-3)
- [Robolectric instead of an emulator in CI](#robolectric-instead-of-an-emulator-in-ci)
- [A pre-release of detekt](#a-pre-release-of-detekt)
- [The name](#the-name)

## Kotlin and Compose instead of NativePHP

NativePHP would have reused Laravel knowledge and perhaps some code of the old app. It lost because of what this app is
about: rows drawn as keys and strings, a string that swings under the finger, dragging between collections, the share sheet.
In Compose these are ordinary code at the display's frame rate. In NativePHP they would live in a web view or behind plugins,
with a PHP runtime shipped along. Little could have been reused anyway, as the old app was mostly Filament forms.

**Price:** Android only. An iOS version would mean Compose Multiplatform; `domain` could move as it is, Room nearly so.

## On the device instead of on a server

One person uses this, mostly in front of an instrument and sometimes without reception. A server would add login, sync,
conflicts and hosting, and give nothing back. Without the internet permission, privacy does not have to be promised.

**Price:** no second device. Android's own backup (a Google account's, if switched on) and the backup file cover loss, not
simultaneous use.

## A file as the way in and out

Backup, migration from the old app and demo data are all the same documented JSON. The app contains no code for the old
system, and the migration is a query that prints a backup.

## One snapshot instead of a query per screen

Explained in [Architecture](architecture.md#one-snapshot).

**Price:** every change rebuilds the whole object. For hundreds of pieces that does not matter; for a hundred thousand it
would, and the seam to change would be `LibraryRepository`.

## Dependency injection by hand

`AppContainer` creates one database, one repository and one clock. Hilt or Koin would be more machinery than that. If the
graph grows branches, this is the first decision to revisit.

## Room 2 instead of Room 3

Room 3 is stable but recent, and its gains (Kotlin Multiplatform, other drivers) are not needed here. Room 2.8 is maintained.
Moving later changes imports and the builder, not the design.

## Robolectric instead of an emulator in CI

The journeys through the app run on the JVM against the real database, in seconds and in every pull request. An emulator
would take minutes and fail for its own reasons.

**Price:** Robolectric draws nothing worth looking at and knows no file picker or gesture navigation. These are checked by
hand before a release, see [Testing](testing.md#by-hand).

## A pre-release of detekt

detekt 1.23 predates the Kotlin version used here. Version 2 supports it but is still an alpha at the time of writing. It
runs only at build time, so the risk is a failed build, never a broken app.

## No practice tracking

Dacapo 1.0 logged when and how long a piece was practised, and derived its suggestions from that. Version 1.1 removed the
log, the clock and every date from the app and from its database. An app for playing music does not have to keep accounts of it.

**Price:** Today cannot know what has been neglected. It follows the order of the library, which is the user's own.

## The name

Earlier apps were called Flyleaf, Octoquotes or Nusszopf: one tangible word. *Dacapo* is the instruction to start again from
the top, which describes both practising and this rewrite.
