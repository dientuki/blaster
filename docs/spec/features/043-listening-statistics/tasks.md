---
title: Listening Statistics — Tasks
last_updated: 2026-12-29
status: In Progress
---

# TASKS: Listening Statistics (`tasks.md`)

## Legend

| Marker | Meaning |
| :-- | :-- |
| `[build]` | The build itself: `bin/`, the Docker image, Gradle files, `gradle/libs.versions.toml`. |
| `[app]` | Kotlin and resources under `app/`, with the tests that prove them. |
| `[phone]` | A check on a running app: on the user's phone within Article XV, on the emulator where the task says so, or by the user where only the user can do it. |
| `[docs]` | Prose only: `CLAUDE.md`, `docs/`, the feature's own files. |
| `[P]` | Independent of the other `[P]` tasks in the same group: may be done in any order. |
| `→ Tnnn` | Blocked by that task. |

Exactly one tag per task. A task is one coherent change that can be finished **and verified** on
its own; a task that cannot be checked off without also doing another is scoped wrong. An `[app]`
task owed a test under Article IX includes that test: the code and the test that proves it land
together.

## Before starting

Spec `002` (REQ-20, REQ-84), the mockup (`docs/mockup/settings.html`, with `statistics.js` and `statistics.css`) and `docs/discovery.md` already say what this feature changes. "Details that a step must not get wrong" in `plan.md` is part
of each task of its step. If `042` is being built, wait until it is merged.

## Tasks

The code is in `app/src/main/java/com/dientuki/blaster/`, the tests in `app/src/test/java/com/dientuki/blaster/`. There is no `[build]` task: nothing of the build changes. The fixtures are `second_disc.opus` and `compilation.opus`, which
exist.

### Group 1 — the numbers, pure Kotlin

- [x] **T001** `[app] [P]` Write in `Statistics.kt` the period: month, year and all time, its first and last moment, its steps back and forth, their limits, and the columns of the chart (REQ-1, NFR-5). With it, `StatisticsTest.kt`.
      *Done when:* `bin/test` passes `StatisticsTest`: the first and last moment of a month and a year in Buenos Aires, Madrid (with its change of hour) and Tokyo; a moment just outside each; the limits with nothing heard and with a time after
      now; from a year to a month; and columns that add up to the total (AC-10).
- [x] **T002** `[app]` In `Statistics.kt`, the four rankings and the total, from the times of each path and the `Library` (REQ-2 to REQ-4, REQ-13). → T001
      *Done when:* `bin/test` passes `StatisticsTest`: the four genres of `second_disc.opus` and the two artists of `compilation.opus`, one time each with a total of one per song; a repeated artist counted once; ties; the limit of 50 taken
      after ordering; a song greyed in Library; one of a removed folder, only among the songs; and an unknown path, by its file name (AC-10).

### Group 2 — what was heard

- [x] **T003** `[app] [P]` In `ListenDao` of `PlaylistDatabase.kt`, the times by path between two moments, their count, all the moments and the distinct paths; and in `Listening.kt`, `Listens` offers them, `null` when they fail, with the
      milliseconds in the log (REQ-2, REQ-8, NFR-1, NFR-4).
      *Done when:* `bin/test` passes `ListeningTest`: on a real `PlaylistDatabase`, a time at the first moment of a period is in and one at its end is out; and with a DAO that throws, each read gives `null`, never an empty list, and reports it
      (AC-9). The version of the database and `app/schemas/` have not changed.
- [x] **T004** `[app]` Write `FollowedListens.kt`: which paths move and where, with `SongFinder`; and the class that saves them, with the move of paths in one transaction of `ListenDao` (REQ-9 to REQ-13, NFR-4, NFR-6). With it,
      `FollowedListensTest.kt`. → T003
      *Done when:* `bin/test` passes `FollowedListensTest`: a path lost and found by its data; two that match, always the same one; one with another album; a folder out of reach; a removed folder; an album or a song not known, left as it is; a
      song with times of its own; the same total in each period; nothing written with nothing to move; and a save that fails halfway and leaves everything as it was (AC-9, AC-11).
- [x] **T005** `[app]` Call it when a scan ends well: the callback of `LibraryScanner.kt` and `followedListens` in `BlasterApplication.kt`, without the scan waiting (REQ-9, REQ-12, NFR-3). → T004
      *Done when:* `bin/build`, `bin/test` and `bin/lint` exit 0; a scan that fails calls nothing; and the log line has how many paths and the milliseconds, with no name.

### Group 3 — the screen

- [x] **T006** `[app] [P]` Add the texts of `spec.md` to `values/` and `values-es/`, with the `many` form of the Spanish plurals, and `ic_statistics.xml`, from `docs/mockup/statistics.js`. If `smart_heard_failed` exists, use it and add no
      `stats_failed`.
      *Done when:* `bin/build`, `bin/test` (with `TranslationTest`) and `bin/lint` exit 0.
- [x] **T007** `[app]` Write `StatisticsScreen.kt` with its top as a list: the period and its arrows, the total, the tabs of `LibraryScreen.kt`, the rows with their bars, and what it says with nothing heard and with a failed read; with
      `Route.Statistics` in `Navigation.kt` and `BlasterApp.kt` (REQ-1 to REQ-5, REQ-7, REQ-8, REQ-13, NFR-4; `002`, REQ-84). → T002, T003, T006
      *Done when:* `bin/test` passes `PlacesTest` with the new route in Settings, and `bin/build` and `bin/lint` exit 0.
- [x] **T008** `[app]` Add the row under History in `SettingsScreen.kt`, with the times of this month, and no text with zero or with a failure (`002`, REQ-20). → T007
      *Done when:* `bin/build`, `bin/test` and `bin/lint` exit 0.
- [x] **T009** `[app]` In `StatisticsScreen.kt`, the top as a chart, with its months and its years; and the button that changes it, remembered through `GridView.Statistics` in `GridChoice.kt` (REQ-6; `002`, REQ-84). → T007
      *Done when:* `bin/build`, `bin/test` and `bin/lint` exit 0, and each column is spoken with its month or year and its times.

### Group 4 — the checks

One installation for all, on Soundwave, with test songs only in `music dev` (Article XV).

- [ ] **T010** `[phone]` Over `adb`, the screen: steps 1, 2, 3, 6 and 7 of "Verification" in `plan.md` (AC-1, AC-2, AC-3, AC-6, AC-7, AC-8, AC-12). → T005, T008, T009
      *Done when:* each is seen, and the screenshots match the mockup, in both themes and in Spanish. The phone's own language and theme are not changed for it: what Soundwave cannot change by itself is seen on the emulator.
- [ ] **T011** `[phone]` Over `adb`, the files that move and go: steps 4 and 5 of "Verification" (AC-4, AC-5). → T010
      *Done when:* each is seen, the log says one path moved, Favorites and History are as they were (REQ-12), and the test files are removed from `music dev`.
- [ ] **T012** `[phone]` Over `adb`, the speed: step 8 of "Verification", with 100,000 made-up times in Soundwave's own database, while music plays (NFR-1, NFR-3). → T011
      *Done when:* the log gives each change of period under 500 ms and shows no underrun, and Soundwave's data is cleared. If the whole library cannot be read by Soundwave, what was measured is said and the rest goes to `docs/pending.md`.
      Over 500 ms, it goes to Blocked: an index needs the spec amended.
- [ ] **T013** `[phone]` By the user: the card taken out, a scan and the card put back, with the same numbers (REQ-10); and by ear, that no music cuts when a scan with the whole library ends (NFR-3). → T012
      *Done when:* the user reports each, or it is left in `docs/pending.md`.

### Group 5 — closing

- [ ] **T014** `[docs]` In `CLAUDE.md`, add the new files to the layout and this spec to the current state. Tick it in `docs/roadmap.md`. In `docs/pending.md`, leave what is still open. → T013
      *Done when:* the three agree with the code.
- [ ] **T015** `[docs]` Walk the acceptance criteria in `spec.md` and tick each box seen holding, including AC-9 to AC-11 and AC-13 by a last run of `bin/build`, `bin/test` and `bin/lint`, with the permissions of the merged manifest equal to
      those of `master`; tick REQ-84 in spec `002`. Set `status: Implemented` on `spec.md` and `plan.md` and `status: Done` here. → T014
      *Done when:* every box is ticked, or the open ones are in `docs/pending.md` and the spec stays `Approved`.

## Blocked

Anything stopped on rather than worked around. Empty is the normal state; a non-empty entry is a
decision waiting for the user.

| Task | What blocked it | Needs |
| :-- | :-- | :-- |

A permission, dependency, component or string that the spec does not list always lands here
(the plan's Surface Freeze): it is never added from inside a task.
