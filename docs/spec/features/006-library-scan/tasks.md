---
title: Library Scan — Tasks
last_updated: 2026-12-24
status: In Progress
---

# TASKS: Library Scan (`tasks.md`)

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
`app/src/test/java/com/dientuki/blaster/`. The phone is used twice: once to time the real scan before
any screen depends on it, and once for everything else.

### Group 1 — the build

- [x] **T001** `[build]` Add Room 2.8.5 (runtime, compiler, Gradle plugin) and KSP 2.3.16 to
      `gradle/libs.versions.toml`, `build.gradle.kts` and `app/build.gradle.kts`, with schemas going to
      `app/schemas/`, and KSP's row in `.claude/skills/VENDORED.md` (Article XIII).
      *Done when:* `bin/build`, `bin/test` and `bin/lint` exit 0, and the `uses-permission` lines of the
      merged release manifest are the same as before.

### Group 2 — the rules, in pure Kotlin

- [x] **T002** `[app] [P]` Write `tags/OpusDuration.kt`: a song's duration from its header and its last
      page.
      *Done when:* `bin/test` passes `OpusDurationTest`: about 5 seconds for `compilation.opus` and
      `second_disc.opus`, a shorter one for a copy cut short, and none for bytes that are not Opus.
- [x] **T003** `[app] [P]` Write `ScanPlan.kt`: from the listed files and the known ones, what to read,
      what came back and what is gone.
      *Done when:* `bin/test` passes `ScanPlanTest`: new, changed, unchanged, gone, back, unreadable and
      unchanged, unreadable and changed, a failed subfolder, `A` against `A 2`, and a whole card with no
      path. It loads no fixture: no tag is read.
- [x] **T004** `[app]` Write the tables, queries and database of the plan's Data Model in
      `LibraryDatabase.kt`. → T001
      *Done when:* `bin/build` exits 0, which means Room accepted every query, and version 1 of the
      schema is in `app/schemas/`.
- [x] **T005** `[app]` Write `SongRows.kt`: tags and duration turned into rows, and the album rule.
      → T002, T004
      *Done when:* `bin/test` passes `SongRowsTest` with `compilation.opus`, `second_disc.opus` and
      `r128.opus`: artists and genres apart and in order, durations, gains (AC-10); and two "Greatest
      Hits" by different album artists are two albums, while a compilation is one with and without
      album artists (AC-11).

### Group 3 — the scan

- [x] **T006** `[app]` Write `FolderFiles.kt`: list a folder with its subfolders through
      `DocumentsContract`, leaving out names that start with a dot and reporting the subfolders that
      failed, and open a file for reading. → T003
      *Done when:* `bin/build` and `bin/lint` exit 0, the `grep` of Articles II and V returns nothing,
      and `DocumentFile` appears nowhere in `app/src/main`.
- [x] **T007** `[app]` Write `LibraryScanner.kt`, with its requests, stages, status and log; share the
      stream of `LibraryFolders.kt`; hold the database and the scanner in `BlasterApplication.kt`; ask
      for a scan from `BlasterApp.kt` on opening, returning and a new connected folder. → T005, T006
      *Done when:* `bin/build`, `bin/test` and `bin/lint` exit 0. T008 proves it on the phone.
- [x] **T008** `[phone]` First real scan, followed in `bin/logcat`, with the screens still unchanged.
      Claude first clears the app's data with `bin/adb shell pm clear com.dientuki.blaster`, with the
      user's yes: it also forgets the folders and the lock screen choice. → T007
      *Done when:*
      - the user adds the Syncthing-Fork folder and the log shows the scan start by itself and finish
        within 10 minutes (NFR-1);
      - its albums, artists and genres match those Claude counts on the computer from the same files
        (AC-2);
      - after closing and opening, the log says 0 files read, in 30 seconds or less (AC-3, NFR-2);
      - the user confirms that the widget still shows the song and its buttons work.

      If a time is exceeded, stop: the plan gains a step before going on.

### Group 4 — the screens

- [x] **T009** `[app]` Make "Rescan library" work in `SettingsScreen.kt`, with the progress, the last
      scan, never, failed and the unreadable files; add the `scan_*` strings and delete
      `mock_last_scan`. → T008
      *Done when:* `bin/build` and `bin/lint` exit 0, and `grep -rn mock_last_scan app/src` returns
      nothing.
- [x] **T010** `[app] [P]` Show the real song counts in `FoldersScreen.kt`: rising during a scan, the last
      one known when the folder is not connected, and the animation only while unknown. → T008
      *Done when:* `bin/build` and `bin/lint` exit 0.
- [x] **T011** `[app]` In `LibraryScreen.kt`, make pulling down start a scan and show the progress bar
      under the tabs, only while files are read. → T009
      *Done when:* `bin/build`, `bin/test` and `bin/lint` exit 0; the `uses-permission` lines are the same
      as before this feature; and the `grep` of Articles II and V returns nothing (AC-13).

### Group 5 — on the phone

One install serves the three tasks, with `bin/logcat` open: it must show no crash. Files are only added,
changed, moved or removed on copies the user agrees to touch.

- [x] **T012** `[phone]` A first scan seen on the screens. Claude clears the app's data again, with the
      user's yes. → T010, T011
      *Done when:* the user confirms that:
      - after adding the folder, Settings counts the songs, Folders' count rises and Library shows the
        bar; at the end the bar is gone, Settings shows the time and Folders as many songs as `.opus`
        files Claude counts in it (AC-1; 002's AC-26);
      - with music playing during the scan, nothing cuts and the lists scroll smoothly (AC-12);
      - after leaving the app for a minute, the scan has advanced; after Claude force-stops it halfway
        and the user opens it, the log shows it carrying on without repeating songs (AC-5).
- [x] **T013** `[phone]` Changes in the music. → T012
      *Done when:* the user confirms the screens and Claude the log:
      - closing and opening reads 0 files and renews the time in Settings (AC-3);
      - one song added and another retagged, then "Rescan library", gives 2 files read; the same with
        another pair, pulling down in Library (AC-4);
      - a song moved out lowers the count by one, and moved back restores it without being read (AC-8);
      - the folder removed and added again gets its count back with 0 files read (AC-9).
- [ ] **T014** `[phone]` Failures. → T012
      *Done when:* the user confirms that:
      - with the card ejected during a scan by `bin/adb shell sm unmount <volume>`, the app stays open
        and the folder says "Unavailable" with its last count; after `sm mount <volume>`, the scan
        carries on by itself (AC-6). The same ejection, with Folders open, settles AC-6 of spec `005`;
      - with an empty `broken.opus` and a text file named `text.opus` in the folder, Settings says that 2
        files could not be read, the log names them, and the next scan does not open them (AC-7).
        Claude removes both afterwards.

### Group 6 — docs

- [x] **T015** `[docs]` Update `CLAUDE.md`: Room and KSP in the stack, `app/schemas/`, the new files and
      tests, and the current state. In spec `004`, correct the Data Model row that adds the gains read
      from the file: 006 already stores them. → T011
      *Done when:* every file and fact they name about this feature matches the code.
- [x] **T016** `[docs]` Walk the acceptance criteria in `spec.md`, tick those seen holding, set
      `status: Implemented` on `spec.md` and `plan.md` and `status: Done` here. → T013, T014, T015
      *Done when:* the thirteen boxes are ticked, or the ones that are not have a row under Blocked.

## Blocked

Anything stopped on rather than worked around. Empty is the normal state; a non-empty entry is a
decision waiting for the user.

| Task | What blocked it | Needs |
| :-- | :-- | :-- |
| T014 | AC-6 not tried: the user chose on 2026-12-24 not to eject the SD card. AC-7, its other check, held | Eject the card during a scan and mount it again, which also settles AC-6 of spec `005` |
| T008 | The widget showed "Problem loading widget". Not known whether this feature causes it | The user moved the widget to spec `011` on 2026-12-24; its other checks held |

A permission, dependency, component or string that the spec does not list always lands here
(the plan's Surface Freeze): it is never added from inside a task.
