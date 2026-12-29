---
title: Home Refresh — Tasks
last_updated: 2026-12-29
status: Draft
---

# TASKS: Home Refresh (`tasks.md`)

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

Specs `002` (REQ-58, REQ-78), `006`, `016` and `019`, and the mockup ("Home while a scan reads files"), already say what this feature changes. Work starts from a
`master` that has the commit of this spec.

## Tasks

The code is in `app/src/main/java/com/dientuki/blaster/`, the tests in `app/src/test/java/com/dientuki/blaster/`. No fixture is needed: the feature reads
no tag. There is no `[build]` task: nothing of the build changes.

### Group 1 — the rules

- [ ] **T001** `[app] [P]` In `Mixes.kt`, write the renewal by a refresh: `stillGood` keeps nothing, `MixSources` says that another artist of the day is wanted, and the joining of kept and made mixes comes
      from `MixCards.kt` with its moment (REQ-3, REQ-4). `MixCards.kt` calls them as today, with no refresh yet. With them, their tests in `MixesTest.kt`.
      *Done when:* `bin/test` passes `MixesTest` with every case that "Tests" of `plan.md` lists for it, and its earlier tests change only in the new argument (AC-12).
- [ ] **T002** `[app] [P]` In `HomeRows.kt`, make `randomAlbums` leave out the albums it is told not to take, and write what a refresh does with the row: others only, few if there are few, and the same row when
      there is no other (REQ-5). With them, their tests in `HomeRowsTest.kt`.
      *Done when:* `bin/test` passes `HomeRowsTest` with every case that "Tests" of `plan.md` lists for it, and its earlier tests pass unchanged (AC-12).

### Group 2 — the screens

- [ ] **T003** `[app]` In `LibraryScreen.kt`, take `RefreshBox` out of the screen, with its indicator and the second it lasts, use it there, and make `ScanBar` no longer private.
      *Done when:* `bin/build`, `bin/test` and `bin/lint` exit 0, and `PullToRefreshBox` is written once in `app/src/main`.
- [ ] **T004** `[app]` In `MixCards.kt`, have `RenewMixes` take the request of a refresh: served also while a scan reads, with the old mixes in place until the new ones are ready, and dropped only then;
      `conflate` and `collect` in place of `collectLatest`. In `BlasterApp.kt`, write what a refresh does (the scan, Random with the albums it may not repeat, the request) and save both with the mixes
      (REQ-1, REQ-3 to REQ-7, NFR-1, NFR-4). → T001, T002
      *Done when:* `bin/build`, `bin/test` and `bin/lint` exit 0, and the albums Random may not repeat are also passed when the library changes.
- [ ] **T005** `[app]` In `HomeScreen.kt`, wrap everything in `RefreshBox`, also with no songs; draw `ScanBar` over the rows, under the title and stopping at the top; and start Random and For you from their
      first card after a refresh (`002`, REQ-78; REQ-2, REQ-8, NFR-2). → T003, T004
      *Done when:* `bin/build`, `bin/test` and `bin/lint` exit 0, and the bar takes no room among the rows.

### Group 3 — the check on the phone

All on Soundwave, installed once with `bin/install`, over `adb`. The steps are those of "Verification" in `plan.md`. Only the files that these checks put in `music dev` are
changed or removed, and they are removed at the end.

- [ ] **T006** `[phone]` Step 1: Library as before, pulling in each tab and in a genre. → T005
      *Done when:* the animation and the bar are seen as before, and the log says `Scan started` each time.
- [ ] **T007** `[phone]` Steps 2, 3, 6, 7 and 8: the pull from the title, from each row and from between two; Random with no repeated album and other mixes, from their first card; the artist, another one and the
      same after closing the app; a mix that goes on playing with its queue; and the rows kept after Library and turning the phone (AC-1, AC-3, AC-5, AC-6, AC-8). → T006
      *Done when:* screenshots before and after show each, and the `Mixes: made` line of the log gives a time under 2 seconds with the user's library (NFR-1).
- [ ] **T008** `[phone]` Steps 4 and 5: a new album, and some hundreds of copies of a test song, with a refresh and with the app just opened (AC-2, AC-4, AC-7). Remove the files after. → T007
      *Done when:* the album is first in Recently added with nothing touched; For you and Random change once, with the bar in sight; the bar stays at the top while scrolling, moves no row, and
      goes away at the end; and none of the files is left in `music dev`.
- [ ] **T009** `[phone]` Step 9: every section off in Settings, and pull (AC-9). Put the sections back as they were. → T007
      *Done when:* the log says `Scan started`, nothing crashes and the sections are as before.

### Group 4 — the check on the emulator

- [ ] **T010** `[phone]` On the emulator with Android 11 (`bin/emulator start 30`): pull with no folders, with a folder that has no songs, and with two folders of songs, one renamed over `bin/emulator adb shell`
      so that it is out of reach (AC-9, AC-10, AC-11; NFR-3). Then `bin/emulator stop`. → T005
      *Done when:* screenshots show Add folder still offered with no folders, and with one out of reach its albums greyed in Recently added and none of it in Random or For you; and the log has no crash.

### Group 5 — closing

- [ ] **T011** `[docs]` In `CLAUDE.md`, add this spec to the current state, and bring the lines of `HomeRows.kt` and `Mixes.kt` up to date if they no longer hold. In `docs/pending.md`, leave for the user: that
      the gesture feels like Library's, that the music does not cut, by ear, and the SD card. In `docs/discovery.md`, name the refresh in the scope of Home. In `docs/roadmap.md`, name this spec among those the goal
      does not need. → T008, T009, T010
      *Done when:* the four agree with the code.
- [ ] **T012** `[docs]` Walk the acceptance criteria in `spec.md`, tick each box seen holding, including AC-13 by a last run of `bin/build`, `bin/test` and `bin/lint`; tick REQ-78 in spec `002`. Set
      `status: Implemented` on `spec.md` and `plan.md` and `status: Done` here. → T011
      *Done when:* every box is ticked, or the open ones are in `docs/pending.md` and the spec stays `Approved`.

## Blocked

Anything stopped on rather than worked around. Empty is the normal state; a non-empty entry is a
decision waiting for the user.

| Task | What blocked it | Needs |
| :-- | :-- | :-- |

A permission, dependency, component or string that the spec does not list always lands here
(the plan's Surface Freeze): it is never added from inside a task.
