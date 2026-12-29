---
title: Eye Candy — Tasks
last_updated: 2026-12-29
status: Done
---

# TASKS: Eye Candy (`tasks.md`)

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

Specs `002` (REQ-20, REQ-69, REQ-75, REQ-76) and `032`, the mockup and `docs/discovery.md` already say what this feature changes.
`docs/mockup/shooting-star.html` shows the comet moving and holds the values it was approved with.

This feature is not built at the same time as `034` or `035`: they touch some of the same files. No fixture is needed: the feature reads no tag.

T001 to T012 built version 0.1.0 of the spec. T013 to T017 are the way of version 0.2.0, decided by the colours. In `shooting-star.html`, "Next song" goes through the test covers of
four colours and of one, and "Show its way" draws it.

## Tasks

The code is in `app/src/main/java/com/dientuki/blaster/`, the tests in `app/src/test/java/com/dientuki/blaster/`.

### Group 1 — what may move

- [x] **T001** `[app]` Write `EyeCandy.kt`: `EyeCandyChoices`, `Effects` and `effectsOf`, pure Kotlin, and `EyeCandySetting`, kept in the `settings` DataStore
      (REQ-7, REQ-8, REQ-9, REQ-11). Hold `eyeCandy` and `effects` in `BlasterApplication`, with everything still until the choices are read.
      *Done when:* `bin/test` passes `EyeCandyTest`: every combination of the four switches and the battery saver; choices saved and read again; the ones at first
      with nothing saved, and when reading fails.
- [x] **T002** `[app]` Make `SpectrumWatch` in `Spectrum.kt` take whether the visualizer is on, from `effects`, and make the bars of `Visualizer.kt` fall as in pause when it is
      off, and rise when it is on again (REQ-8, REQ-10, NFR-3, NFR-4). → T001
      *Done when:* `bin/test` passes `SpectrumTest` with a visualizer in sight: off, nothing is analysed, the bytes come out the same, and the bars reach nothing and ask for
      no more frames; on again, the analysis starts by itself.
- [x] **T003** `[app]` Make `fadeMs` in `CoverFade.kt` and the title in `PlayerWidget.kt` follow `effects`, and turn `followBatterySaver` into `followEffects` (REQ-7, REQ-9). → T001
      *Done when:* `bin/test` passes `CoverFadeTest` with the new argument, and `bin/build` and `bin/lint` exit 0.
- [x] **T004** `[app]` Add the page: `EyeCandyScreen` and the row with its summary in `SettingsScreen.kt`, `DurationRow` turned into `SecondsRow` for both pages,
      `Route.EyeCandySettings`, `ic_comet.xml`, and the eleven resources in English and Spanish (`002`, REQ-20 and REQ-76). → T001
      *Done when:* `bin/build`, `bin/test` and `bin/lint` exit 0, and the page has the order of the mockup: Use eye candy, Battery saver, Visualizer, Comet and its slider.

### Group 2 — the rules of the comet

- [x] **T005** `[app] [P]` In a new `Comet.kt`, pure Kotlin, write `CometColors` and `cometWay` (REQ-2, REQ-3, REQ-4).
      *Done when:* `bin/test` passes `CometTest` for the way (from side to side, never above its limit in portrait, near the top and the bottom in landscape, curved, different twice in a
      row, and all of it with one colour and with black) and for the colour (each cover at the ends of a fade, and the mix half way).
- [x] **T006** `[app]` In `Comet.kt`, write `CometPilot`: when a comet enters, how far it has gone and how long to wait (REQ-1, REQ-4, REQ-5, REQ-6, REQ-10, NFR-1). → T005
      *Done when:* `bin/test` passes `CometTest` for the pilot: 2 s and 8 s between two; pause and turning off let it finish and no other enters; going on, turning on and a change
      of song make one enter at once, but not over one that crosses; with nothing crossing it asks for no frames.

### Group 3 — the comet on the screen

- [x] **T007** `[app]` Write `CometDrawing.kt` and draw the comet in `Ambilight.kt`, for Now playing (`BlasterApp.kt`) and Blaster's lock screen (`LockScreenActivity.kt`), and not for the
      preview in Settings (REQ-1 to REQ-6, NFR-1, NFR-2, NFR-4). → T002, T003, T006
      *Done when:* `bin/build`, `bin/test` and `bin/lint` exit 0, the position is read only while drawing, and `grep -rn "batterySaver" app/src/main` names only
      `BatterySaver.kt` and `BlasterApplication.kt`.
- [x] **T008** `[app]` In `PlayerLayout.kt`, tell the comet where the cover is and whether it is in landscape, and draw the glow of its tip over the cover, clipped to it, at 30% in
      the dark theme and 75% in the light one (`002`, REQ-75). → T007
      *Done when:* `bin/build`, `bin/test` and `bin/lint` exit 0, and no comet enters until the place of the cover is known.

### Group 4 — the checks

- [x] **T009** `[phone]` On the emulator with 30, the four steps of "On the emulator" in "Verification" of `plan.md` (AC-6, AC-7, AC-10, AC-12, and Blaster's lock
      screen of AC-13), and AC-1 in the theme the phone does not have. → T004, T008
      *Done when:* each was seen, in recordings, screenshots or the log.
- [x] **T010** `[phone]` On Soundwave, on the phone, the six steps of "On the phone" in "Verification" of `plan.md` (AC-1 to AC-5, AC-8, AC-9, AC-11, and Now playing of AC-13; NFR-1,
      NFR-2). The phone is locked only over USB. Take away the files added to `music dev` and leave the rotation as it was. → T004, T008
      *Done when:* each was seen, and what could not be is in `docs/pending.md` with its reason.

### Group 5 — closing

- [x] **T011** `[docs]` In `CLAUDE.md`, add `EyeCandy.kt`, `Comet.kt` and `CometDrawing.kt` to the table of files, correct the row of `BatterySaver.kt`, and add the current state. In
      `docs/pending.md`, leave for the user: that the comet looks as in the sketch and the text reads over it, that bars and scroll do not suffer, Blaster's lock
      screen in landscape with auto-rotate on, and the phone's own battery saver. → T009, T010
      *Done when:* both agree with the code.
- [x] **T012** `[docs]` Run `bin/build`, `bin/test` and `bin/lint` once more (AC-14, AC-15), walk the acceptance criteria in `spec.md`, tick each box seen holding, set `status: Implemented`
      on `spec.md` and `plan.md` and `status: Done` here. → T011
      *Done when:* every box is ticked, or the open ones are in `docs/pending.md` and the spec stays `Approved`.

### Group 6 — the way that the colours decide (spec 0.2.0)

- [x] **T013** `[app]` In `Comet.kt`, work out once for each cover how its colours change over the screen: in which direction, how much and how clear it is; and
      whether the cover is orderly, plain or neither (REQ-2).
      *Done when:* `bin/test` passes `CometTest` for it: across at the border of two halves side by side, down at that of two halves one over the other, orderly with four squares, plain
      with one colour, with black and with one colour and a little noise, and neither with colours in many directions.
- [x] **T014** `[app]` In `Comet.kt`, write the new `cometWay`, with `CometRoom` and `CometWay` as the plan says, take the old road by columns away, and replace its three tests
      (REQ-2, REQ-3). Until T015, `CometDrawing.kt` changes only what it needs to build. → T013
      *Done when:* `bin/test` passes `CometTest` for the way, in portrait and in landscape: straight, across or down, with four squares; curved with many colours; straight with a plain cover; from
      inside to an edge and then the other way round, lit from nothing at the end that is inside; never above its limit in portrait; most of the width in landscape, unless the colours
      only change down; never along an edge; different twice in a row; and never none (AC-14).
- [x] **T015** `[app]` In `CometDrawing.kt`, give the room the place of the cover, dim the tail and the tip at the ends that are inside, over the cover too, treat no way as a comet
      refused, and log how long each way takes to work out (REQ-2, REQ-6, NFR-2, NFR-4). → T014
      *Done when:* `bin/build`, `bin/test` and `bin/lint` exit 0 (AC-15), and the position is still read only while drawing.
- [x] **T016** `[phone]` "For the new way" in "Verification" of `plan.md`: Now playing on Soundwave, on the phone, and Blaster's lock screen on the emulator with 30, in both themes and both
      orientations (AC-1, AC-2, AC-13, AC-16, NFR-2). Songs with the three test covers go in `music dev` and are taken away when done. → T015
      *Done when:* each was seen in recordings, no way took more than 100 ms on the phone, and what could not be seen is in `docs/pending.md` with its reason.
- [x] **T017** `[docs]` In `CLAUDE.md`, correct the current state of `037`, which says that the app has the old way. In `docs/pending.md`, leave for the user the comet by eye over
      their own covers. Walk AC-1, AC-2, AC-13, AC-14, AC-15 and AC-16 in `spec.md`, tick those seen holding, and set `status: Done` here; `Implemented` on `spec.md` and `plan.md`
      only if no box is open. → T016
      *Done when:* they agree with the code, and each open box is in `docs/pending.md`.

## All over the screen (2026-12-29)

The user tried it on the phone and kept it. It replaces what T008 and T014 say of the limit in portrait and of 30% and 75%.

- [x] **T018** `[app]` In `Comet.kt` and `CometDrawing.kt`, take away the limit in portrait and the margins, so that the comet goes all over the screen in both
      orientations, and let the glow of its tip through the cover at 40% in the dark theme and 80% in the light one (REQ-2; `002`, REQ-75). → T015
      *Done when:* `bin/build`, `bin/test` and `bin/lint` exit 0, and `CometTest` asks for ways near the top, near the bottom and behind the upper half of the cover, with covers of one colour and of many.
- [x] **T019** `[phone]` Now playing on Soundwave in both orientations (AC-2, AC-13). → T018
      *Done when:* each was seen in recordings, and what could not be seen is in `docs/pending.md`.

## Blocked

Anything stopped on rather than worked around. Empty is the normal state; a non-empty entry is a
decision waiting for the user.

| Task | What blocked it | Needs |
| :-- | :-- | :-- |

A permission, dependency, component or string that the spec does not list always lands here
(the plan's Surface Freeze): it is never added from inside a task.
