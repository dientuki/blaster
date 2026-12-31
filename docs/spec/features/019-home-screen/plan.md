---
title: Home Screen — Implementation Plan
spec_version: 0.1.0
last_updated: 2026-12-25
status: Approved
---

# PLAN: Home Screen (`plan.md`)

## Approach

Home already has its layout. What changes is what feeds it: two facts the app does not keep today (what was
heard, and when a song was added), three small rules over the `Library`, and a `HomeScreen` that draws songs and
albums with the components of the rest of the app.

**History moves to the database that outlives the library.** `PlaylistDatabase` goes to version 4 with one table,
a song's path and when it was last heard. A `History` class, shaped like `Favorites`, holds it as a flow of paths
and replaces the list in memory of `BlasterApplication`. Songs are kept by path because their ids are row numbers
that a wiped library hands out again. The service goes on saying what sounds, from where it does today.
DataStore was the alternative: it rewrites its whole file at each song.

**The date added is a column of `track`**, set when a row is created and copied when it is written again. Rows
are never deleted, only marked as not found, so a file that comes back finds its date. The library is wiped on
installing this, by the user's decision, so every row is born with its date and there is no migration to write.

**Which scan is the first** cannot be told from the date of the last scan, kept in DataStore: it outlives a wiped
library. Nor from an empty database: Android may cut a first scan halfway. So the scan, on ending, keeps in
DataStore the version of the library's database it filled; while that is not the current version, the scan is a
first one. A wipe only comes with a new version, so it needs nothing else.

**The rules are pure functions** in a new `HomeRows.kt`, beside the other pure files: the songs of History that
the library still has, the albums added last, and the random ones. An `Album` learns how new it is when
`LibraryBuilder` makes it, the only place that sees both dates.

**The random albums live in `BlasterApp`, saved with the navigation** by `rememberSaveable`. Android keeps that
through a rotation, a visit to another app and even a process ended meanwhile, and throws it away when the app is
closed from recents: exactly REQ-9. In `BlasterApplication` they would outlive the closing while music plays, and in
`HomeScreen` they would change each time Home is tapped, since each visit is a new screen of the `BackStack`.

**Reused**: `CoverEntry`, `SongOptions`, `rememberAlbumOptions`, `Cover`, `TwoLines`, `greyedWhen` and
`spokenAsUnavailable`; `EmptyLibrary` and `rememberFolderPicker` for a Home with no music; `play` and `playAlbum` of
`BlasterApp`; `saving` of `Favorites.kt`; `Library.songAt`; `LocalLibrary`.

## New Concepts

| Concept | What it is | Closest equivalent |
| :-- | :-- | :-- |
| `Flow.catch` | What to do when the stream fails, without ending the app | `.catch()` of a promise, or `catchError` in RxJS |

`@AutoMigration`, `rememberSaveable` with a saver and `LaunchedEffect` are already in the app.

## Files

Kotlin files are in `app/src/main/java/com/dientuki/blaster/`, tests in `app/src/test/java/com/dientuki/blaster/`.

| File | New / Modified | What changes |
| :-- | :-- | :-- |
| `PlaylistDatabase.kt` | Modified | `HeardEntity`, `HistoryDao`, version 4 with its automatic migration |
| `app/schemas/com.dientuki.blaster.PlaylistDatabase/4.json` | New | The exported schema |
| `History.kt` | New | The `History` class: the paths heard, newest first, and adding one |
| `LibraryDatabase.kt` | Modified | `TrackEntity.added`; `save` takes a date for a new row and keeps that of a known one; version 3, with no migration |
| `app/schemas/com.dientuki.blaster.LibraryDatabase/3.json` | New | The exported schema |
| `ScanPlan.kt` | Modified | The rule of the date added, pure Kotlin |
| `LibraryScanner.kt` | Modified | Knows whether it is a first scan, and gives each song its date |
| `LibraryBuilder.kt`, `Library.kt` | Modified | `ScannedSong.added`; `Album.added` and `Album.modified`, those of its newest song |
| `HomeRows.kt` | New | The rules of the three rows, pure Kotlin |
| `BlasterApplication.kt` | Modified | `history` becomes a `History` |
| `PlaybackService.kt` | Modified | `remember` adds to `History` |
| `HistoryScreen.kt` | Modified | Reads the paths; shows nothing until they are read |
| `HomeScreen.kt` | Modified | The three rows with real music, the empty library; only "For you" keeps made-up cards |
| `BlasterApp.kt` | Modified | Hands Home its callbacks, and holds the random albums |
| `LibraryScreen.kt` | Modified | `EmptyLibrary` stops being private |
| `SongOptions.kt` | Modified | The size of its button, for the small tiles |
| `MockHome.kt`, `res/values/strings.xml` | Modified | Only the mixes and the three `mock_` strings they use stay |
| `HistoryTest.kt`, `HomeRowsTest.kt` | New | See Tests |
| `ScanPlanTest.kt`, `LibraryBuilderTest.kt` | Modified | See Tests |
| `CLAUDE.md`, `docs/pending.md` | Modified | The new files, the current state, what is left to check |

Specs `002` and `016`, the roadmap and `docs/discovery.md` were changed with the spec. The mockup already draws
these rows, and no drawn screen changes.

## Steps

**Before step 1**, spec `017` is committed: it is being built on `PlaybackService.kt`, `BlasterApplication.kt`,
`BlasterApp.kt`, `LibraryScreen.kt` and `strings.xml`. Spec `016` also wants a new version of `PlaylistDatabase`:
it comes after this one, over version 4.

1. `PlaylistDatabase.kt` version 4 and `History.kt`, with its tests over a fake DAO. **Provable with `bin/test`**;
   the migration's code with `bin/build`, which exports `4.json`.
2. Join it: `BlasterApplication`, `PlaybackService.remember` and `HistoryScreen`. A song that is already the last
   one added is not written again: the service calls at every event of the player. Provable with `bin/build`.
3. The rule of the date in `ScanPlan.kt`, with its tests, **provable with `bin/test`**; then `LibraryDatabase.kt`
   version 3 and `LibraryScanner`, provable with `bin/build`, which exports `3.json`.
4. The dates in `ScannedSong` and `Album`, and `HomeRows.kt`, with their tests. **Provable with `bin/test`.**
5. `HomeScreen`, the random albums in `BlasterApp`, `EmptyLibrary` and `SongOptions`; delete the made-up songs
   and albums with their strings. Provable with `bin/build` and `bin/lint`.
6. **Phone**: the pass under Verification.
7. Update `CLAUDE.md` and `docs/pending.md`, and tick the criteria seen holding.

Step 2 needs 1; 4 needs 3; 5 needs 2 and 4.

## Skills

None. The feature adds no dependency, plugin or base image. Of those vendored, `jetpack-compose-performance`
applies to step 5.

## Surface Freeze

- **`fallbackToDestructiveMigration` on `PlaylistDatabase`**: it would delete Favorites and the playlists.
- **`room-testing`, Robolectric or an `androidTest` directory** to test the migrations: they are dependencies.
  They are checked on the phone, as in `008`, `015` and `018`.
- **A migration for `LibraryDatabase`**: the user chose the wipe.
- **A count, a table with every listening, or a threshold of seconds**: spec `016`.
- **A limit or a button to clear History, a "see all", a date shown on an album, or any string**: the spec has none.
- **A notice when History cannot be saved**: NFR-4 wants only the log.
- **Making "For you" act**: spec `016`.
- **Joining `SongOptions` and `rememberAlbumOptions` into a sheet for Home**: each row uses the one there is.

## Data Model

| Database | Change | An upgrade |
| :-- | :-- | :-- |
| `PlaylistDatabase`, 3 to 4 | New table `heard`: `path`, primary key, and `at`, when it was last heard, in milliseconds | `@AutoMigration(from = 3, to = 4)`. The other tables are not touched. The hold of Article VIII does not cover it |
| `LibraryDatabase`, 2 to 3 | New column `track.added`, not null, in milliseconds | Database wiped on upgrade (Article VIII on hold). The first opening scans everything again, about 8 minutes for the user's 5,941 songs |
| `LibraryDatabase`, 4 to 5 (BUG-1, 2026-12-31) | New column `track.firstModified`, not null: the date of the file when first found | `Migration(4, 5)`, existing rows take their `modified`; `LibraryMigrationTest`. The scan after it is not a first one (`isFirstScan`) |

Hearing a song again replaces its row. The order is that of `at`.

## Risks

| Risk | How it fails | Mitigation |
| :-- | :-- | :-- |
| A file read again loses its date, as `save` writes the whole row | Silent: each album tagged again jumps to the front | `save` reads the row's date and writes it back; AC-12 |
| `LazyRow` with a key per album keeps the first one in view when another comes before it | Silent: the new album is there, hidden to the left | No keys in these rows: the position is kept by number, which also satisfies NFR-3. AC-3 |
| The service calls `remember` at every event | A write to the database many times per song | `History` skips the song it added last |
| Reading `heard` fails | The flow ends the whole app, with the music | `catch` in the flow, and the log |
| Ids saved for the random albums point at others after a wiped library | Another five albums; nothing worse | A wipe comes with an upgrade, and the saved state seldom survives one. No defence |
| The first pick is made with the library half scanned or empty | The row stays with one album, or none | While there are fewer than 5, each new library fills what is missing and keeps the ones there |
| A first scan taken for a later one, or the reverse | Silent: the whole library is dated today, or a new album with an old file never shows | The version kept on ending a scan; tests of the rule; steps 1 and 6 of the pass on the phone |
| A first scan ends with the SD card out | The card's songs, found later, are dated by that scan and fill the row | Accepted: to the app they are new. Have the card in on installing this |
| The phone's clock goes back | Silent: a song just heard is not the first | Accepted: Android sets it from the network |
| Home drawn before the library is read | It flashes "No songs", or only the made-up mixes | Nothing but the title until `app.library` holds a value |
| The mini player or a scan redraws Home at each change | It stutters while the user scrolls | Each row is computed only when its source changes; checked in the pass (NFR-2) |
| An older APK installed over this one | It closes on opening: it does not know version 4 | Never go back to an older build; `CLAUDE.md` says it |
| SD card out, folder removed, rotation, call | — | Greyed by what 007 already does; a removed folder's songs are filtered out of History; rotation is REQ-9; a call changes nothing here |

## Tests

- `HistoryTest.kt`: defends against songs heard that are lost, repeated or out of order. Over a fake DAO:
  - three songs heard come newest first; the oldest heard again goes to the front, once;
  - the same song reported many times in a row is written once;
  - a DAO that fails when saving or reading reports it and throws nothing.
- `HomeRowsTest.kt`: defends against a row that shows the wrong music, which nobody would notice:
  - the songs of History keep their order; one with an unknown path or of a removed folder is left out, one that
    is unavailable stays, and the row takes 10;
  - Recently added takes 7, newest first, with ties settled by the date of the file;
  - Random holds 5 different albums, never one that cannot be played; it keeps those it had, in order, drops one
    that left the library, fills up when there were fewer, and takes what there is in a small library.
- `ScanPlanTest.kt`: a new song takes the date of its file in a first scan and that of the scan in a later one; a
  known song keeps its own in both.
- `LibraryBuilderTest.kt`: an album is as new as its newest song, by date added first and then by file.

No fixture is loaded: the feature reads no tag. Not tested on the JVM, for needing Android: the migration, the
date read and written by `save`, and the saved state of the random albums. They are in the pass on the phone.

## Verification

```bash
bin/test
bin/lint
bin/build
bin/install
bin/logcat
```

`bin/test`, `bin/lint` and `bin/build` cover AC-14. `git grep -n mock_ app/src/main` finds only what the mixes use.

On the phone, having noted the favorites, the playlists and the last queue:

1. Install over the current version, with the SD card in. The library is empty and is scanned again; leave the
   app halfway and open it later. When it ends, favorites, playlists and the last queue are as before (AC-13), and
   Recently added has the albums with the newest files (REQ-6).
2. Before playing anything, Home has no Recently played, and has the rest; For you does nothing (AC-9, AC-10).
3. Play three songs, then the first again, looking at Home (AC-1, REQ-2). Tap one of the row and look at the
   queue; open its options and go to its album (AC-2, AC-6).
4. Close the app from recents, force-stop it, open it; then restart the phone. Recently played and History are the
   same (AC-11).
5. In Random, open an album, go back, turn the phone, visit Library and another app. Close the app from recents
   with music playing and open it: other albums (AC-4). Tap an album and use Play next (AC-5).
6. In a folder made for the test, copy a new album and scan with Home on screen: it comes first (AC-3). Copy
   it again with another tag, the same names, after a second album was added: it stays behind that one (AC-12).
   Then remove the test folder and delete only the files put there (Article II).
7. With songs and albums of the SD card in the rows, eject it and put it back (AC-7).
8. Remove the folders from Blaster and open Home, then add them again: the rows come back as they were (AC-8,
   REQ-6). This deletes no file.
9. Scroll Home up, down and sideways with the whole library, also during a scan (NFR-2, NFR-3).

The wipe of step 1 also closes the checks of a wiped library that `015`, `008` and `018` still owe (`docs/pending.md`).
For History (NFR-4) it comes too early, as there is none yet: that needs a throwaway build that raises the version of
`LibraryDatabase` once more; when its scan ends, History is the same.
