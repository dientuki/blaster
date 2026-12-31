---
title: Home Screen — Tasks
last_updated: 2026-12-25
status: In Progress
---

# TASKS: Home Screen (`tasks.md`)

## Legend

| Marker | Meaning |
| :-- | :-- |
| `[build]` | The build itself: `bin/`, the Docker image, Gradle files, `gradle/libs.versions.toml`. |
| `[app]` | Kotlin and resources under `app/`, with the tests that prove them. |
| `[phone]` | A check only the user can do on the phone: install, tap, look, listen. Claude prepares it (`bin/build`, `bin/install`) and states exactly what to check; the user reports the result. |
| `[docs]` | Prose only: `CLAUDE.md`, `docs/`, the feature's own files. |
| `[P]` | Independent of the other `[P]` tasks in the same group: may be done in any order. |
| `→ Tnnn` | Blocked by that task. |

Exactly one tag per task. A task is one coherent change that can be finished **and verified** on
its own; a task that cannot be checked off without also doing another is scoped wrong. An `[app]`
task owed a test under Article IX includes that test: the code and the test that proves it land
together.

## Tasks

The code is in `app/src/main/java/com/dientuki/blaster/`, the tests in
`app/src/test/java/com/dientuki/blaster/`. No fixture is needed: the feature reads no tag. No task is `[build]`:
neither the image, nor Gradle, nor a dependency changes.

`bin/install` installs the debug build, `com.dientuki.blaster.dev`, which shares no data with
`com.dientuki.blaster`. Every phone check is about the debug build.

### Group 1 — the starting point on the phone

- [x] **T001** `[phone]` Before any code changes, build and install the app as it is, so that there is an earlier version with
      data to upgrade (AC-13). Skip the install if the debug build with spec `017` is already there.
      1. It has the library folders, two favorites, a playlist with songs in a known order, and a last queue.
      2. The user writes the three down, or takes screenshots.

      *Done when:* the user confirms both.

### Group 2 — what was heard

- [x] **T002** `[app]` In `PlaylistDatabase.kt`, add `HeardEntity`, `HistoryDao` and version 4 with its automatic migration; in
      a new `History.kt`, write the class that holds the paths heard, newest first, skips the song it added last,
      and only logs a failure (REQ-4, NFR-4). → T001
      *Done when:* `bin/test` passes `HistoryTest`, over a fake DAO, for: three songs, newest first; the oldest heard
      again, at the front and once; the same song reported many times, written once; and a DAO that fails to save
      and to read. `bin/build` exports `PlaylistDatabase/4.json`, which differs from `3.json` only in the table
      `heard`, and there is no destructive migration on that database.
- [x] **T003** `[app]` Make `history` of `BlasterApplication` a `History`, add to it from `PlaybackService.remember`, and read it
      in `HistoryScreen`, which shows nothing until the paths are read (REQ-1, REQ-4). → T002
      *Done when:* `bin/build`, `bin/test` and `bin/lint` exit 0, and no list of heard songs is left in memory
      outside `History`.

### Group 3 — the date added

- [x] **T004** `[app]` In `ScanPlan.kt`, write the rule of the date added (REQ-6).
      *Done when:* `bin/test` passes `ScanPlanTest` for a new song in a first scan, with the date of its file; a new
      one in a later scan, with that of the scan; and a known one, which keeps its own in both.
- [x] **T005** `[app]` Add `track.added` in `LibraryDatabase.kt`, version 3 and with no migration, where `save` keeps the date
      of a known row; in `LibraryScanner.kt`, tell a first scan by the database version kept in DataStore when a
      scan ends, and give each song its date (REQ-6). → T004
      *Done when:* `bin/build`, `bin/test` and `bin/lint` exit 0; `LibraryDatabase/3.json` differs from `2.json`
      only in the column `added`, not null; and the version is kept only by a scan that reached its end.

### Group 4 — the rules of the rows

- [x] **T006** `[app]` Give `ScannedSong` its date and `Album` those of its newest song, in `LibraryBuilder.kt` and `Library.kt`
      (REQ-5). → T005
      *Done when:* `bin/test` passes `LibraryBuilderTest` for an album as new as its newest song, by date added first
      and by the date of the file on a tie.
- [x] **T007** `[app]` Write `HomeRows.kt`: the songs of Recently played, the albums of Recently added and those of Random
      (REQ-1, REQ-5, REQ-8, REQ-9, REQ-12). → T006
      *Done when:* `bin/test` passes `HomeRowsTest` (AC-14) for every case the plan lists: 10 songs in order, without
      those unknown or of a removed folder and with those unavailable; 7 albums, newest first, ties included; and 5
      random albums, none repeated or unplayable, that are kept, dropped and filled up.

### Group 5 — the screen

- [x] **T008** `[app]` In `HomeScreen.kt`, fill Recently played and Recently added with real music, with their taps and options,
      no keys in the rows, no empty row, and `EmptyLibrary` when there are no songs; hand it its callbacks from
      `BlasterApp.kt`; open `EmptyLibrary` in `LibraryScreen.kt` and give `SongOptions` its button size (REQ-1 to
      REQ-3, REQ-5, REQ-7, REQ-10 to REQ-13, NFR-1 to NFR-3). → T003, T007
      *Done when:* `bin/build`, `bin/test` and `bin/lint` exit 0, and until `app.library` has a value Home draws only its
      title.
- [x] **T009** `[app]` Fill Random, with its albums held in `BlasterApp.kt` by `rememberSaveable`, and delete the made-up songs and
      albums from `MockHome.kt` and `strings.xml` (REQ-8 to REQ-10, REQ-14). → T008
      *Done when:* `bin/build`, `bin/test` and `bin/lint` exit 0 (AC-14); `git grep -n mock_ app/src/main` finds only the
      three strings of the mixes; and `strings.xml` gains none.

### Group 6 — the phone

- [ ] **T010** `[phone]` With the SD card in, install over T001 with `bin/install` and check the upgrade. → T009
      1. The library is empty and is scanned again, about 8 minutes. Leave the app halfway and open it later: the
         scan goes on. During it, Home shows no made-up music.
      2. Favorites, the playlist and the last queue are those written down in T001 (AC-13).
      3. When the scan ends, Recently added has the albums with the newest files, not those read last (REQ-6).
      4. Before playing anything, Home has no Recently played and has the rest; the cards of For you do nothing, and
         nothing else is made up (AC-9, AC-10).

      *Done when:* the user confirms each check.

      *Left unchecked (2026-12-25):* the order of Recently added (check 3), which the user could not judge and
      asked to leave unreviewed. The other checks have no report yet. The phone's log and databases showed the
      first scan reading 5,941 songs, each dated by its file, and a second one reading none. T011 goes ahead.
- [ ] **T011** `[phone]` Check the rows, in the same install. → T010
      1. Play three songs, then the first one again: Recently played has them newest first, none twice, and changes
         with Home on screen (AC-1).
      2. Tap a song of the row: it plays, Now playing opens, and the queue is the row in order (AC-2).
      3. The options of a song of the row are those of Tracks, and Go to album opens its album (AC-6).
      4. In Random, open an album, go back, turn the phone, visit Library and another app: the same 5 albums. Close
         the app from recents with music playing and open it: they were picked again (AC-4).
      5. Tap an album in Recently added and in Random: its detail opens. Play next in its options puts its songs
         after the current one (AC-5).
      6. Close the app from recents, force-stop it and open it; then restart the phone. Recently played and History
         are the same, in the same order (AC-11).
      7. Scroll Home up, down and sideways: no stall (NFR-2).

      *Done when:* the user confirms each check.

      *Driven by Claude over `adb`, with the user's yes (2026-12-25), and nothing failed.* Seen holding: check 1
      (AC-1, also changing with Home on screen), check 2 (AC-2), check 3 (AC-6; an open sheet keeps its song
      when the row moves) and check 5 (AC-5). Check 4: the same 5 albums after an album, Library and another
      app, and 5 others after closing from recents with music playing. Check 6: the row and History the same
      after closing from recents and after a force-stop. Also the cards of For you did nothing, and Play in one
      of their sheets did nothing (AC-10), and Recently added was in the order of the files' dates (T010, check
      3).

      *Left for the user:* turning the phone (check 4), restarting it (check 6) and how it scrolls (check 7).
- [ ] **T012** `[phone]` Check new and changed music, in the same install, in a folder made for the test. Only the files put there
      are deleted afterwards (Article II). → T010
      1. Copy a new album and scan with Home on screen, scrolled a little: the album is the first of Recently added,
         and Home does not go back to its start (AC-3, NFR-3).
      2. Copy a second album and scan; then replace the files of the first by others with the same names and another
         tag, and scan: the new tag shows and the first album stays behind the second (AC-12).

      *Done when:* the user confirms both.
- [ ] **T013** `[phone]` Check the failures, in the same install. → T011
      1. With a song and an album of the SD card in the rows, eject it from Android's settings: both are greyed,
         tapping the song does nothing, nothing crashes. Put it back: both recover (AC-7).
      2. Take the folders out of Blaster, which deletes no file, and open Home: it says there are no folders and
         offers Add folder, with no rows or titles (AC-8). Add them again: the rows come back as they were (REQ-6).

      *Done when:* the user confirms both.
- [ ] **T014** `[phone]` Check that what was heard outlives a wiped library (NFR-4). Claude installs a throwaway build with the version of
      `LibraryDatabase` raised by one, then undoes that change with its exported schema and installs the real build
      again. Each install scans everything again. → T011, T012, T013
      1. When the scan ends, Recently played, History, Favorites, the playlist and the last queue are as before. This
         also closes the checks of a wiped library that `008`, `015` and `018` owe.

      *Done when:* the user confirms it, and `git status` shows nothing left of the throwaway build.

### Group 7 — closing

- [x] **T015** `[docs]` Update `CLAUDE.md`: `History.kt` and `HomeRows.kt` in the table, what `MockHome.kt` still holds, version 4 of
      `PlaylistDatabase` and that no older APK may be installed over it, and the current state. Add to
      `docs/pending.md` what is left open here, and take out what T014 closed. → T009
      *Done when:* both describe the code as it is.
- [ ] **T016** `[docs]` Walk the acceptance criteria in `spec.md`, tick each box seen holding, set `status: Implemented` on
      `spec.md` and `plan.md` and `status: Done` here. → T010, T011, T012, T013, T014, T015
      *Done when:* every box is ticked, including AC-14 by a last run of `bin/build`, `bin/test` and `bin/lint`.

## Closed here

On 2026-12-25 the user left the feature at this point and asked to record what Claude had validated. Ticked in
`spec.md`: AC-1, AC-2, AC-5, AC-6, AC-10 (seen on the phone, driven over `adb`) and AC-14 (`bin/`). The other
criteria are not ticked, each with its reason, so T010 to T014 and T016 stay open and `spec.md` and `plan.md`
stay `Approved`. What is left is in `docs/pending.md`.

## Bug fixes

- [x] **BUG-1** `[app]` Keep the date each file had when first found, and order songs added together by it (2026-12-31).
      *Done when:* `bin/test`, `bin/lint` and `bin/build` pass and AC-12 is seen holding on the phone. Seen.

## Blocked

Anything stopped on rather than worked around. Empty is the normal state; a non-empty entry is a
decision waiting for the user.

| Task | What blocked it | Needs |
| :-- | :-- | :-- |

A permission, dependency, component or string that the spec does not list always lands here
(the plan's Surface Freeze): it is never added from inside a task.
