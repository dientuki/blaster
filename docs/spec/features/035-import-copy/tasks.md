---
title: Import a Copy of Favorites and Playlists — Tasks
last_updated: 2026-12-28
status: In Progress
---

# TASKS: Import a Copy of Favorites and Playlists (`tasks.md`)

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

Spec `002` (REQ-20 and its texts), the mockup and `docs/discovery.md` already say what this feature changes. "Details that a step must not get wrong" in
`plan.md` is part of each task of its step. No task changes a table: `PlaylistDatabase` keeps the version it has, `034` built or not.

## Tasks

The code is in `app/src/main/java/com/dientuki/blaster/`, the tests in `app/src/test/java/com/dientuki/blaster/`.

### Group 1 — the rules, pure Kotlin

- [x] **T001** `[app]` Write `ImportCopy.kt` with `BlasterCopy` and how each song is found: by its path, by its data, or not found (REQ-8, REQ-9, NFR-9).
      *Done when:* `bin/test` passes `ImportCopyTest`: a path that is there; the same song in another folder; the same title in two albums; several equal,
      the one with the same file name first and always the same; a folder out of reach, a file gone and a folder removed; no album; and "Unknown
      artist" against "Artista desconocido".
- [x] **T002** `[app]` In `ImportCopy.kt`, join the lists and name the playlists, with the comparison of names taken out of `checkName` in `Playlists.kt`,
      and count the songs not found (REQ-4 to REQ-7, REQ-10 to REQ-12, NFR-2, NFR-3). → T001
      *Done when:* `bin/test` passes `ImportCopyTest`: a new playlist, an empty one and one with the same name in another case and with accents; two of the
      copy with one name; one called as Favorites; a greyed song that gives its place, and one that goes out because the song found is there; joining
      twice gives the same; each song not found counted once and none out of reach. `PlaylistsTest` still passes.

### Group 2 — the file and the saving

- [x] **T003** `[app]` Write in `ImportFile.kt` the reading of a source, up to 16 MiB, and of its JSON into a `BlasterCopy`, with its refusals (REQ-13 to
      REQ-15, NFR-8). → T001
      *Done when:* `bin/test` passes `ImportFileTest`: what `copyText` writes is read back equal, with quotes, line breaks and emoji; unknown fields are
      skipped; `compilation.opus`, another JSON, an empty file, a cut copy, text after the end, a blank name, a file over the limit and 100,000
      nested lists are not a copy; format 2 is newer; a source that throws is a failure of its own.
- [x] **T004** `[app]` Add to `PlaylistDatabase.kt` the queries of the plan, and to `ImportFile.kt` the class `CopyImport`, which saves everything in one
      transaction, says while it is `running` and logs songs, not found and milliseconds, with no names (REQ-6, REQ-15, NFR-1, NFR-3). → T002, T003
      *Done when:* `bin/test` passes `ImportFileTest` on a real `PlaylistDatabase`: Favorites in the order of the copy when there were none, and after those
      there were; a second import changes nothing; with a trigger that refuses a song of the last playlist, nothing has changed and the failure is
      told (AC-11). `PlaylistMigrationTest` passes and `app/schemas/` has no change.

### Group 3 — the screen

- [x] **T005** `[app]` Add the eight texts in `values/` and `values-es/`, with the `many` form of the Spanish plural; the two notices and `copyImport` in
      `BlasterApplication.kt`, and their text in `BlasterApp.kt` (REQ-12 to REQ-15). → T004
      *Done when:* `bin/build` and `bin/lint` exit 0, and `bin/test` passes `TranslationTest`.
- [x] **T006** `[app]` In `SettingsPages.kt`, give `ExportScreen` the title Backup, the text and the Import button with Android's file picker, dimmed as REQ-3
      says; in `SettingsScreen.kt`, the title of the row (REQ-1 to REQ-3, NFR-4). → T005
      *Done when:* `bin/build`, `bin/test` and `bin/lint` exit 0, the merged manifest is that of `master`, and the Check of Article II returns nothing
      (AC-13).

### Group 4 — the checks

One install for both, on Soundwave, with the songs and the copies in `music dev`. The steps are those of "Verification" in `plan.md`.

- [ ] **T007** `[phone]` Steps 1 to 5: the copy there and back, "Road" joined, the songs moved, the import before the scan and a song that is nowhere
      (AC-1 to AC-5). → T006
      *Done when:* each was seen.
- [ ] **T008** `[phone]` Steps 6 to 11: the files refused, format 2, the music that goes on, the picker closed, `copy.txt`, 2,000 songs in under 3 seconds and
      the process ended with the picker open (AC-6 to AC-9, NFR-7). At the end, take out of `music dev` every file put there by T007 and T008. → T007
      *Done when:* each was seen, and `music dev` is as it was.

### Group 5 — closing

- [ ] **T009** `[docs]` In `CLAUDE.md`, add `ImportCopy.kt` and `ImportFile.kt` to the table of files, and the state of `035`; tick the line of
      `docs/roadmap.md`. In `docs/pending.md`, leave for the user: AC-10, with the SD card out; and an import in Blaster with the whole library, from Drive
      or WhatsApp, looking at how long it takes (NFR-7). → T008
      *Done when:* the three agree with the code.
- [ ] **T010** `[docs]` Walk the acceptance criteria in `spec.md`, tick each box seen holding (AC-12 with T001 to T004), set `status: Implemented` on
      `spec.md` and `plan.md` and `status: Done` here. → T009
      *Done when:* every box is ticked, or the open ones are in `docs/pending.md` and the spec stays `Approved`.

## Blocked

Anything stopped on rather than worked around. Empty is the normal state; a non-empty entry is a
decision waiting for the user.

| Task | What blocked it | Needs |
| :-- | :-- | :-- |

A permission, dependency, component or string that the spec does not list always lands here
(the plan's Surface Freeze): it is never added from inside a task.
