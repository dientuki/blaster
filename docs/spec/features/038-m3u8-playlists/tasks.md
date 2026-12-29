---
title: Playlists as .m3u8 Files — Tasks
last_updated: 2026-12-28
status: In Progress
---

# TASKS: Playlists as .m3u8 Files (`tasks.md`)

## Legend

| Marker | Meaning |
| :-- | :-- |
| `[build]` | The build itself: `bin/`, the Docker image, Gradle files, `gradle/libs.versions.toml`. |
| `[app]` | Kotlin and resources under `app/`, with the tests that prove them. |
| `[phone]` | A check on a running app: on the user's phone within Article XV, or on the emulator where the task says so. What only the user can do goes to `docs/pending.md`. |
| `[docs]` | Prose only: `CLAUDE.md`, `docs/`, the feature's own files. |
| `[P]` | Independent of the other `[P]` tasks in the same group: may be done in any order. |
| `→ Tnnn` | Blocked by that task. |

Exactly one tag per task. A task is one coherent change that can be finished **and verified** on
its own; a task that cannot be checked off without also doing another is scoped wrong. An `[app]`
task owed a test under Article IX includes that test: the code and the test that proves it land
together.

## Before starting

Spec `002` (REQ-18, REQ-57, REQ-60, REQ-77 and its texts), the mockup, `docs/discovery.md` and `docs/roadmap.md` already say what this feature changes. "Details
that a step must not get wrong" in `plan.md` is part of each task of its step. No task changes a table, a dependency or a permission.

## Tasks

The code is in `app/src/main/java/com/dientuki/blaster/`, the tests in `app/src/test/java/com/dientuki/blaster/`.

### Group 1 — the rules, pure Kotlin

- [x] **T001** `[app]` Write in `PlaylistFile.kt` the text of a `.m3u8` from a playlist, and the name of its file (REQ-13, REQ-14, NFR-1).
      *Done when:* `bin/test` passes `PlaylistFileTest`: the exact text of a playlist with a song of several artists, one with no known artist, a greyed one and
      one the library does not know; a line break and an emoji in a name; a path that starts with `#`; and file names with forbidden characters, too long
      and with nothing usable.
- [x] **T002** `[app]` In `PlaylistFile.kt`, read the bytes of a file into its entries, or refuse it (REQ-17, NFR-2, NFR-9). → T001
      *Done when:* `bin/test` passes `PlaylistFileTest`: what T001 writes is read back; with and without `#EXTM3U`, `#EXTINF`, byte order mark, blank lines, other
      `#` lines and Windows line endings; and are refused `compilation.opus`, an empty file, the text of `copyText`, a streaming list, one with only web
      addresses, text that is not UTF-8, and a file over each limit.
- [x] **T003** `[app]` Write in `PlaylistFinder.kt` which song each entry is: by its path, or by artist and title, and which one among several (REQ-6 to
      REQ-8). → T002
      *Done when:* `bin/test` passes `PlaylistFinderTest`: each way of writing a path, `file://` with `%20` and a plain `100% Hits` among them; another extension;
      accents in both Unicode forms; the same path in two storages; a path that two songs end in; a folder out of reach and a file gone; a " - " in the
      artist and in the title; one artist of several; two recordings, with the closest length first; and always the same one.
- [x] **T004** `[app]` In `PlaylistFinder.kt`, the greyed songs, the joining through `joined()`, the web addresses, the count and the names (REQ-2 to REQ-5, REQ-9 to
      REQ-11, NFR-3). → T003
      *Done when:* `bin/test` passes `PlaylistFinderTest`: a greyed song expected in the storage of the most, and in that of the first folder with none; one that
      gives its place to the song found, and one that goes out because the song is there; there and back, also with a file in two storages, changes
      nothing; joining twice is the same; repeated entries go in once; "Road (2)" and then "Road (3)"; "Favorites (2)"; a file with no name.

### Group 2 — the import

- [x] **T005** `[app]` Add the texts of the spec in `values/` and `values-es/`, with the `many` form of the Spanish plural, and the icons `ic_import.xml` and
      `ic_share.xml`.
      *Done when:* `bin/test` passes `TranslationTest` and `bin/build` exits 0.
- [x] **T006** `[app]` Write `PlaylistImport.kt` without its dialogs: the reading, the question as a state, the answer and the saving in one transaction; with
      `playlistImport` and the notices in `BlasterApplication.kt` and their text in `BlasterApp.kt` (REQ-4, REQ-16 to REQ-18, NFR-4, NFR-5). → T004, T005
      *Done when:* `bin/test` passes `PlaylistImportTest` on a real `PlaylistDatabase`: a free name from the picker is saved with no question; a taken one asks, and so
      does any from another app; each answer; the playlist deleted while it asks; a second file; a source that throws; an address that is not `content://` or is
      Blaster's own; and, with a trigger that refuses a song halfway, nothing saved and the failure told (AC-12). `app/schemas/` has no change.
- [x] **T007** `[app]` Put the import button in `PlaylistsScreen.kt`, with Android's file picker, and the two dialogs over Playlists (REQ-1, REQ-4). → T006
      *Done when:* `bin/build`, `bin/test` and `bin/lint` exit 0.

### Group 3 — the export and the options

- [x] **T008** `[app]` In `ExportShare.kt` and `ExportCopy.kt`, share a playlist from `cache/export/playlists/`, where only files older than a day are deleted, and take
      Blaster out of the share sheet; in `PlaylistScreen.kt`, the button of a playlist and of Favorites, dimmed as REQ-15 says (REQ-12, REQ-15, REQ-18, NFR-6).
      → T001, T005
      *Done when:* `bin/build` and `bin/lint` exit 0, and `bin/test` passes `ExportCopyTest`, with a case where a recent file stays and an old one goes. The JSON
      copy still keeps only the last one.
- [x] **T009** `[app]` Give each row of Playlists its options, by the button and by holding it: Play, Shuffle, Play next, Add to queue, Export and, but for Favorites,
      Delete with its dialog; dimmed as spec `002`, REQ-18, says (REQ-20). → T007, T008
      *Done when:* `bin/build`, `bin/test` and `bin/lint` exit 0, and the sheets of an album, an artist, a genre and a mix have the options they had.

### Group 4 — from another app

- [x] **T010** `[app]` Add to `MainActivity` the two filters and `singleTask`, and take the file in `onCreate` and `onNewIntent`, once each, without the lines of `029`
      that are no longer needed (REQ-19, NFR-9). → T007
      *Done when:* `bin/build`, `bin/test` and `bin/lint` exit 0; the merged manifest differs from that of `master` only in the filters and `singleTask`; and the
      Check of Article II returns nothing (AC-13).

### Group 5 — the checks

One install for the three, on Soundwave, with the songs and the files in `music dev`. The steps are those of "Verification" in `plan.md`.

- [x] **T011** `[phone]` Steps 1 to 4: the import by path, with another extension and after moving the songs; a song that is nowhere and its return; the three answers of
      the dialog, turning the phone; and the files refused (AC-1 to AC-7). → T009, T010
      *Done when:* each was seen.
- [x] **T012** `[phone]` Steps 5 to 7: the export from both places, the six options with a normal playlist, a greyed one and Favorites, and the music that goes on
      (AC-8, AC-10, AC-16 to AC-18). → T011
      *Done when:* each was seen, and the exported text is that of the playlist.
- [ ] **T013** `[phone]` Steps 8 to 12: opening from Files with Soundwave open, closed and stopped; an address that cannot be read and one with `file://`; what
      `singleTask` touches; and 2,000 entries in under 3 seconds (AC-14, AC-15, NFR-10). At the end, take out of `music dev` every file put there by T011 to
      T013. → T012
      *Done when:* each was seen, and `music dev` is as it was.
      All was seen on 2026-12-28 but opening Soundwave from the widget: none was on the home screen. It is in `docs/pending.md`.

### Group 6 — closing

- [x] **T014** `[docs]` In `CLAUDE.md`, add the three new files to the table and the state of `038`; in `docs/roadmap.md`, say that it is built. In `docs/pending.md`, leave for the
      user: AC-9, with VLC; a playlist sent through WhatsApp and mail, and one received there and opened; NFR-10 with the whole library; and the three
      playlists of VLC in Blaster. → T013
      *Done when:* the three agree with the code.
- [x] **T015** `[docs]` Walk the acceptance criteria in `spec.md`, tick each box seen holding (AC-11 with T001 to T004), set `status: Implemented` on `spec.md` and
      `plan.md` and `status: Done` here. → T014
      *Done when:* every box is ticked, or the open ones are in `docs/pending.md` and the spec stays `Approved`.

## Blocked

Anything stopped on rather than worked around. Empty is the normal state; a non-empty entry is a
decision waiting for the user.

| Task | What blocked it | Needs |
| :-- | :-- | :-- |

A permission, dependency, component or string that the spec does not list always lands here
(the plan's Surface Freeze): it is never added from inside a task.
