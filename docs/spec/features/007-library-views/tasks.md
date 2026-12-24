---
title: Library Views — Tasks
last_updated: 2026-12-24
status: In Progress
---

# TASKS: Library Views (`tasks.md`)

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

The code is in `app/src/main/java/com/dientuki/blaster/`. The plan's step 3 changes the music model, and
the compiler asks for all its users at once; everything that can be built beside it without
breaking anything comes first (T002 to T005), so that T006 is only the change itself.

**Nothing is installed on the phone from T003 to T009**: the first install wipes the database, and T010
watches the scan that follows. The checks of 002 and 010 still pending need the version before
T006, which has the made-up music.

### Group 1 — build

- [x] **T001** `[build]` Add `io.coil-kt.coil3:coil-compose` 3.7.0 to `gradle/libs.versions.toml` and
      `app/build.gradle.kts`, with none of its network modules.
      *Done when:* `bin/build` exits 0, the `uses-permission` lines of the merged release manifest are the
      same as before, and `grep -n "coil-network" gradle/libs.versions.toml` returns nothing.

### Group 2 — covers and pieces nothing uses yet

- [x] **T002** `[app]` In `SongRows.kt`, give `SongRow` the SHA-256 of its cover's bytes, or `null` (REQ-13,
      REQ-17).
      *Done when:* `bin/test` passes `SongRowsTest` (AC-14): `compilation.opus` gives
      `53f9fba44211c2c5f745ee0681a805a6b85c0ee4938d895c1d3a3bfc5dd74a31`, another song with the same
      picture gives the same hash, and `r128.opus` gives `null`.
- [x] **T003** `[app]` Write `CoverFiles` in `Covers.kt` (save by hash through a temporary name, give the file,
      delete the unused ones); add the cover column to `track`, version 2 of the database; make
      `LibraryScanner.kt` save each cover before its row, delete the unused ones when a scan ends and log
      how many are kept and deleted. A copy that cannot be written fails the scan (REQ-14, REQ-15,
      REQ-17, NFR-8, NFR-10). → T002
      *Done when:* `bin/build`, `bin/test` and `bin/lint` exit 0, `app/schemas/` holds `2.json` with the new
      column, and the Check of Article II returns nothing. What it keeps is checked in T010 and T015.
- [x] **T004** `[app]` In `LibraryDatabase.kt`, add the transaction that reads every `ScannedSong` (row, file,
      album id, whether it was found). In `FolderFiles.kt`, give the address of a file; in
      `LibraryFolders.kt`, say whether a folder is listed and connected. → T003
      *Done when:* `bin/build` exits 0, which includes Room checking the queries, and
      `git diff --stat app/schemas` shows no change after T003.
- [x] **T005** `[app] [P]` Gather in `byInitial` (`Library.kt`) the names that do not start with a letter
      under "#", before the letters (002, REQ-46). → T001
      *Done when:* `bin/test` passes a case of `LibraryTest` with a name in digits, one starting with a
      sign and one with an accent.

### Group 3 — the real library

- [x] **T006** `[app]` Change to the real library in one go: the new `Song`, `Album` and `Library` (ids, genres
      by song, cover file, optional duration and year); `LibraryBuilder.kt`; `LibraryStore.kt`; and every
      user of the old model, that is the application, navigation, screens, service, lock screen and widget. Covers
      through Coil, with `cover_missing.xml`, and small bitmaps through `coverBitmap`; Media3 gets the
      address of the cover, not its bytes. `MockMusic.kt` keeps only the playlists. History starts empty
      (REQ-1 to REQ-9, REQ-13, NFR-1, NFR-4, NFR-9). **Starts only when T005 and T009 of 010 and the checks
      of 002 that use made-up music are done, and that work is committed.** → T004, T005
      *Done when:* `bin/build` and `bin/lint` exit 0, and `bin/test` passes `LibraryBuilderTest`, which
      takes `compilation.opus` and `second_disc.opus` from the file to the built library (AC-2) and
      covers with hand-made rows the cases of AC-3, the year and genres of an album, and a song with no
      title or artist; and `LibraryTest` over the new model.
- [x] **T007** `[app] [P]` Give every entry of the lists a key and a content type, and take the `indexOf`
      calls out of them, in `LibraryScreen.kt`, `AlbumScreen.kt`, `HistoryScreen.kt` and
      `QueueScreen.kt` (NFR-2, NFR-5). → T006
      *Done when:* `bin/build` and `bin/lint` exit 0, and no `items(` over music lacks a `key`. That the
      list stays put is checked in T010.
- [x] **T008** `[app] [P]` In `PlaybackService.kt`, `TrackGainProcessor.kt` and `MediaConnection.kt`: the `Song`
      in the item's tag, unavailable songs left out of a new queue, and the queue published only when it
      or its order changes (REQ-9, REQ-10, NFR-3). → T006
      *Done when:* `bin/build`, `bin/test` and `bin/lint` exit 0, and `grep -n "setArtworkData"
      app/src/main -r` returns nothing.
- [x] **T009** `[app]` When the current song fails and its folder is not listed or not connected, pause,
      keep queue and position, log the song and the folder, and show `play_folder_unavailable`;
      otherwise skip as in 010. Do the same when the system announces that its card is being ejected.
      The answer is ignored if the current song has changed (REQ-11, REQ-12, NFR-6, NFR-8; 002,
      REQ-41). → T008
      *Done when:* `bin/build`, `bin/test` and `bin/lint` exit 0, and the manifest has no new receiver.
- [ ] **T010** `[phone]` The real library and the card, on the first install and with `bin/logcat` running.
      Installing wipes the database: the scan takes some 6 minutes, and the folders stay. → T007, T009
      1. **AC-11**, first part: open the app. The songs appear while the scan runs. Scroll down and wait:
         the list does not jump.
      2. **NFR-10 and AC-14**, count: when it ends, the log gives less than 10 minutes and far fewer covers
         than songs.
      3. **NFR-1**: close the app and open it: the music is there within 2 seconds, and nothing flashes grey.
      4. **AC-6**: scroll Tracks from end to end, then tap a song in the middle: it scrolls smoothly and the
         song sounds within 2 seconds.
      5. **AC-7**: play a song from the SD card and eject the card from the system's settings. It pauses with
         a notice, and Player keeps song, queue and position. Tap play: the notice comes back. Put the card
         in: nothing sounds. Tap play: the song goes on from where it was.
      6. The same, pulling the card out by hand, and once more ejecting it with the phone locked.
      7. 010's AC-5 with real files: lock the phone and let a song end: the next one starts.

      *Done when:* the user confirms the seven checks. If the song of check 4 is slow, the plan's way out
      (`QueuePlayer` withdraws `COMMAND_GET_TIMELINE`) is applied and checked before going on.

### Group 4 — what the screens say

- [x] **T011** `[app]` Grey the songs that cannot be played, and the albums, artists and genres that only have
      such songs, cover included, with `song_unavailable` spoken; their rows, and Play and shuffle in
      such an album, do nothing. Leave out a missing year, genre or duration with its separator (REQ-7;
      002, REQ-43 and REQ-45). → T010
      *Done when:* `bin/build`, `bin/test` and `bin/lint` exit 0. How it looks is checked in T015.
- [x] **T012** `[app]` The empty states: Library with no folders, with Add folder sharing the picker and
      notices of `FoldersScreen.kt`; Library with folders and no songs, during a scan and after it; and
      History (`folders_empty`, `folder_add`, `scan_searching`, `library_no_songs`, `history_empty`;
      002, REQ-32 and REQ-44). → T011
      *Done when:* `bin/build` and `bin/lint` exit 0, and pulling down still starts a scan with the list
      empty.
- [x] **T013** `[app]` Delete the demo: the six drawn covers, `res/raw/`, every `mock_` string but the
      playlists', and any resource left unused by it (REQ-16). → T012
      *Done when:* `bin/build`, `bin/test` and `bin/lint` exit 0, `git ls-files -c -o --exclude-standard
      app/src/main/res/raw` lists no file that still exists, and `git grep -n mock_ app` returns only the
      playlists (AC-13).
- [x] **T014** `[build]` Remove from `app/build.gradle.kts` the `noCompress` line for `.opus`, which only the
      clip needed. → T013
      *Done when:* `bin/build` exits 0, the merged release manifest has the same `uses-permission` lines as
      before the feature, and the Checks of Articles II, III and V hold (AC-13).

### Group 5 — verification and docs

- [ ] **T015** `[phone]` The rest, on one install and with `bin/logcat` running. Claude prepares the test songs
      from the fixtures and copies them with `bin/adb` to a folder made for the test in the internal
      storage, which the user adds in Folders. → T014
      1. **AC-1**: Artists, Albums, Genres and Tracks show the user's music and nothing made up, and the
         numbers agree with the log.
      2. **AC-4**: tap a song in an album: it sounds, and the app, the notification and Blaster's lock
         screen show its title and cover. The widget is looked at when 011 is built.
      3. **AC-5**: play an album with two discs and let a song end: the next one follows, and the log shows
         the gain of each.
      4. **AC-8**: eject the card: its music is greyed with its covers, and tapping a grey song does nothing.
         Put it back: the colour returns by itself.
      5. **AC-12**: the test song without tags is under "Unknown artist" and "Unknown album" by its file name,
         with the drawn cover, and it plays.
      6. **AC-14**: Claude replaces a test song by the same one with another cover. Rescan: the new cover is
         seen, and the log counts one deleted.
      7. **AC-9**: with the app on screen, Claude removes one test song it copied. Tap it before any scan: the
         notice appears and the next song sounds. Rescan: it is grey.
      8. **AC-10**: remove the test folder in Folders: its music disappears. Add it again: it is back.
      9. **AC-11**, second part: remove every folder: Library invites to add one, and its button works. Add
         the user's folder again: the music is back, and the log shows no unchanged file read again.

      Afterwards the user removes the test folder from Blaster, and Claude deletes only the files it put
      there (Article II).

      *Done when:* the user confirms the nine checks.
- [x] **T016** `[docs]` Update `CLAUDE.md` (Coil in the build, the source table, `MockMusic.kt` and the fixtures,
      current state), and `docs/pending.md`, with the widget's cover left for 011. → T015
      *Done when:* `CLAUDE.md` names `LibraryBuilder.kt`, `LibraryStore.kt` and `Covers.kt`, no longer says that
      Library shows made-up music or that the clip sounds, and `docs/pending.md` lists only what is left.
- [x] **T017** `[docs]` Walk the acceptance criteria in `spec.md`, tick those seen holding, and set
      `status: Implemented` on `spec.md` and `plan.md` and `status: Done` here. → T016
      *Done when:* AC-1 to AC-14 are ticked, or the ones that are not are named in `docs/pending.md` and the
      feature stays open.

## Blocked

Anything stopped on rather than worked around. Empty is the normal state; a non-empty entry is a
decision waiting for the user.

| Task | What blocked it | Needs |
| :-- | :-- | :-- |
| T015 | Checks 1 to 3 held on the phone (AC-1 but for the counts, AC-4, AC-5). Checks 4 to 9 were not tried. | The test songs, and the user to try them |
| T010 | Checks 1 to 4 and 7 held on the phone (scan: 454.692 s, 5941 songs, 434 covers). Checks 5 and 6, the SD card (AC-7), were not tried. | The user to try 5 and 6 |

A permission, dependency, component or string that the spec does not list always lands here
(the plan's Surface Freeze): it is never added from inside a task.
