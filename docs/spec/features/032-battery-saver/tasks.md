---
title: Battery Saver — Tasks
last_updated: 2026-12-27
status: In Progress
---

# TASKS: Battery Saver (`tasks.md`)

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

Spec `002` (REQ-53, REQ-69), the mockup and `docs/discovery.md` already say what this feature changes. T008 uses `bin/emulator`, from spec
`031`. **If it is not on `master`, that is not a block**: T008 goes to `docs/pending.md` for the user, and the rest goes on.

## Tasks

The code is in `app/src/main/java/com/dientuki/blaster/`, the tests in `app/src/test/java/com/dientuki/blaster/`.

### Group 1 — the battery saver

- [x] **T001** `[app]` Write `BatterySaver.kt`, the state from Android, and hold it in `BlasterApplication` as `batterySaver` (REQ-1).
      *Done when:* `bin/test` passes `BatterySaverTest`: it starts as Android says, on and off, and follows the notice both ways.
- [x] **T002** `[app]` In `Spectrum.kt`, make `SpectrumWatch` count nobody while the battery saver is on, and hand it the state from
      `BlasterApplication` (NFR-1, NFR-2). → T001
      *Done when:* `bin/test` passes `SpectrumTest` with a visualizer in sight: on, nothing is analysed and the bytes come out the same; turned
      off, the analysis starts by itself; the callback of the log fires once for each change (AC-9).
- [x] **T003** `[app]` In `Visualizer.kt`, with it on, draw an empty space with the same `modifier` and stop the loop of frames (REQ-2). → T002
      *Done when:* `bin/build` and `bin/lint` exit 0.
- [x] **T004** `[app]` In `CoverFade.kt`, make `fadeMs` answer 0 with it on, and read the state when a fade starts, so that one under way
      finishes (REQ-2). → T001
      *Done when:* `bin/test` passes `CoverFadeTest`: 0 with it on, also during a crossfade; with it off, what it takes today.
- [x] **T005** `[app]` In `WidgetText.kt` and `PlayerWidget.kt`, use the still layouts with it on, add `android:ellipsize="end"` to both, and update
      the widget from `BlasterApplication` when the state changes (REQ-3). → T001
      *Done when:* `bin/build`, `bin/test` and `bin/lint` exit 0.

### Group 2 — Shuffle

- [x] **T006** `[app]` In `CollectionOptions.kt`, add Shuffle under Play in an album's options, with one `ShuffleOption` shared with the artist's, and hand
      `shuffleAlbum` down from `BlasterApp.kt` to Home, Library, a genre and an artist's albums. The album's own screen passes neither (REQ-4).
      *Done when:* `bin/build`, `bin/test` and `bin/lint` exit 0, and none of those screens passes its ordinary `shuffle` to an album's options.

### Group 3 — the checks

- [ ] **T007** `[phone]` On Soundwave, on the phone: the two steps of "On the phone" in "Verification" of `plan.md` (AC-7, AC-8). Take away the
      files added to `music dev` when done. → T006
      *Done when:* each was seen.
- [ ] **T008** `[phone]` On the emulator with 30, the six steps of "On the emulator" in "Verification" of `plan.md` (AC-1 to AC-6). → T003, T004, T005
      *Done when:* each was seen, with screenshots or the log, or they are in `docs/pending.md` because there is no `bin/emulator`.

### Group 4 — closing

- [ ] **T009** `[docs]` In `CLAUDE.md`, add `BatterySaver.kt` to the table of files and the current state. In `docs/pending.md`, leave for the user the
      phone's own battery saver, on and off, on Now playing and with the widget, with `bin/adb shell settings get global low_power` saying 1 while it is
      on. → T007, T008
      *Done when:* both agree with the code.
- [ ] **T010** `[docs]` Walk the acceptance criteria in `spec.md`, tick each box seen holding, set `status: Implemented` on `spec.md` and
      `plan.md` and `status: Done` here. → T009
      *Done when:* every box is ticked, or the open ones are in `docs/pending.md` and the spec stays `Approved`.

## Blocked

Anything stopped on rather than worked around. Empty is the normal state; a non-empty entry is a
decision waiting for the user.

| Task | What blocked it | Needs |
| :-- | :-- | :-- |

A permission, dependency, component or string that the spec does not list always lands here
(the plan's Surface Freeze): it is never added from inside a task.
