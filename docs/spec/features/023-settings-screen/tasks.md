---
title: Settings Screen — Tasks
last_updated: 2026-12-26
status: In Progress
---

# TASKS: Settings Screen (`tasks.md`)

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

The code is in `app/src/main/java/com/dientuki/blaster/`, the tests in `app/src/test/java/com/dientuki/blaster/`. No
fixture is needed: the feature reads no tag. No task is `[build]`: neither the image, nor Gradle, nor a dependency
changes. Every phone check is on Soundwave, the debug build. What Article XV leaves to the user, and what `adb` cannot
observe, goes to `docs/pending.md`.

### Group 1 — the choice, on the JVM

- [x] **T001** `[app]` Write `HomeSections.kt`: `HomeSection`, moved from `SettingsPages.kt`, and `HomeSections`, with its rules:
      move, turn on or off, write itself as text and read itself back (REQ-1, REQ-2, NFR-3).
      *Done when:* `bin/test` passes `HomeSectionsTest`, with the header of Article IX and every case under "Tests" in
      `plan.md`: what is saved is read back the same, a section off keeps its place, and an unknown, repeated, missing, empty
      or nonsense text is read as NFR-3 says (AC-8).

### Group 2 — the screens

- [x] **T002** `[app]` Write `HomeChoice` in the same file, kept in the `settings` DataStore, `null` until read, with failures
      caught and logged; hold it in `BlasterApplication.kt` and read it from `onCreate`. `HomeSettingsScreen` in
      `SettingsPages.kt` shows and changes it, saving a drag only on drop, and `SettingsScreen.kt` counts the sections on
      (REQ-1 to REQ-4). → T001
      *Done when:* `bin/build`, `bin/test` and `bin/lint` exit 0.
- [x] **T003** `[app]` In `HomeScreen.kt`, draw the sections that are on, in their order, each with its `key`, and only the title
      bar until the choice is read. With no songs, `EmptyLibrary` as today (REQ-1, REQ-2, REQ-5, NFR-2). → T002
      *Done when:* `bin/build`, `bin/test` and `bin/lint` exit 0, and `MixCards.kt` and `Mixes.kt` have no change.
- [x] **T004** `[app]` List in `ErrorsScreen` only the files of connected folders, with one function in `SettingsScreen.kt` for the
      count and the list (REQ-6). → T002
      *Done when:* `bin/build`, `bin/test` and `bin/lint` exit 0, and `git diff` shows no change in `strings.xml`, the manifest,
      `gradle/` or `app/schemas/`.

### Group 3 — the phone, in one install

- [x] **T005** `[phone]` Note Folders, Lock screen and Crossfade, run `bin/install`, and check Home. → T003
      1. The three choices hold (AC-9, NFR-1).
      2. Random off: the row says 3 sections and Home has no Random; on again, it is back in its place (AC-1).
      3. Recently added dragged to the top is first on Home (AC-2). Close from recents, open, and take several screenshots in a row
         while it loads: no other section or order is seen (AC-3).
      4. The four off: only the title bar, and no crash (AC-4).
      5. Recently played off, a song heard past its half and left, the section on: the song is there (AC-5).

      *Done when:* each is seen as the criterion says, and the sections are left as they were.
- [ ] **T006** `[phone]` In the same install, `broken.mp3`, a text file, in a test folder inside `Music` on the SD card. → T004
      1. Rescan: Errors lists it with its folder. Delete it and rescan: it is gone, and the row is dimmed if it was the only one
         (AC-6).
      2. By the user: with the SD card out and an unread file on it, neither the count nor the list has it (AC-7).

      *Done when:* each is seen as the criterion says, and the test folder is deleted.

### Group 4 — closing

- [x] **T007** `[docs]` Update `CLAUDE.md`: `HomeSections.kt` in the table and the current state. Add to `docs/pending.md` what is left
      open. → T005, T006
      *Done when:* both describe the code as it is.
- [x] **T008** `[docs]` Run `bin/build`, `bin/test` and `bin/lint` (AC-10). Walk the acceptance criteria in `spec.md` and tick each box
      seen holding. With all of them ticked, set `status: Implemented` on `spec.md` and `plan.md` and `status: Done` here. → T007
      *Done when:* every box is ticked, or what is left is in `docs/pending.md` and the spec stays `Approved`.

## Blocked

Anything stopped on rather than worked around. Empty is the normal state; a non-empty entry is a
decision waiting for the user.

| Task | What blocked it | Needs |
| :-- | :-- | :-- |

A permission, dependency, component or string that the spec does not list always lands here
(the plan's Surface Freeze): it is never added from inside a task.
