---
title: Audio Output — Tasks
last_updated: 2026-12-31
status: In Progress
---

# TASKS: Audio Output (`tasks.md`)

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

Spec `002` (REQ-13, REQ-22, REQ-86), the mockup and the scope of `docs/discovery.md` already say what this feature changes.

**T004 is a gate.** T005 to T007 are not started until its results are in the table of `plan.md`. If the output cannot be moved for Blaster alone, or the volume keys do not follow it, stop: the user decides between taking the choice out and Android's
own panel, and the spec, the plan and these tasks are changed first. T001 to T003 do not wait for it, but no version is published with them alone: the button would be active and do nothing.

**The user lifted the gate on 2026-12-30**: "que la 45 llegue a master sola, que quede en pending el checqueo manual". No headphones were connected, so T005 to T007 were built as if the check of REQ-5 passed, and the feature is merged with
the check still to be done: T004, T009 and T010 are in `docs/pending.md`. What the gate protected still holds: if the check fails, the user chooses between taking the choice out and Android's own panel, before a version is published.

## Tasks

The code is in `app/src/main/java/com/dientuki/blaster/`, the tests in `app/src/test/java/com/dientuki/blaster/`. No fixture is needed: the feature reads no tag. There is no `[build]` task: nothing of the build changes.

### Group 1 — the output in use

- [x] **T001** `[app]` Write `Outputs.kt`: which devices count, the kind and name of each, the output shown, what a disconnection does and whether a choice was obeyed (REQ-1, REQ-2, REQ-4, NFR-5). With it, `OutputsTest.kt`.
      *Done when:* `bin/test` passes `OutputsTest` with every case that "Tests" of `plan.md` lists for it, among them that the model of the phone and an address are never shown as a name (AC-11).
- [x] **T002** `[app]` Write `TrackRoute.kt` and `OutputWatch.kt`, built by `PlaybackService.kt`, which publish `output` in `BlasterApplication.kt` and write the log; share with `PhoneSound.kt` which devices count (REQ-1, REQ-3, NFR-1, NFR-4, NFR-6). With it,
      `PlaybackOutputTest.kt` and what it needs of `PlaybackBench.kt`. → T001
      *Done when:* `bin/test` passes in `PlaybackOutputTest` connecting and disconnecting, playing and paused, and that the route of the player that left is ignored; the other `Playback…Test` files pass unchanged.
- [x] **T003** `[app]` Add the texts of `spec.md` to `strings.xml` in both languages, the icons, and in `AudioOutput.kt` the button, left of the sleep timer in `NowPlayingScreen.kt` and before what is left of it in `LockScreenActivity.kt`, dimmed with one
      output (REQ-1, REQ-2, REQ-7; `002`, REQ-13, REQ-22, REQ-86). → T002
      *Done when:* `bin/build`, `bin/test` (with `TranslationTest`) and `bin/lint` exit 0.

### Group 2 — the check

- [ ] **T004** `[phone]` With the user, their Bluetooth headphones connected, and by day, since it sounds on the speaker: the check of REQ-5, with a throwaway copy of the app outside the repository, installed as Soundwave, as "The check" of `plan.md` says
      (AC-4, AC-8). The build of the branch is installed again afterwards.
      *Done when:* the five results are in the table of `plan.md`, and the user has said whether the choice goes on.

### Group 3 — choosing it

- [x] **T005** `[app]` Make the choice act: `outputChoice` in `BlasterApplication.kt`; `OutputWatch.kt` gives it to both players, undoes it when Android does not obey or the output goes, and decides who handles unplugging; the pause with no fade in
      `SoundGate.kt` (REQ-4, REQ-6, NFR-1, NFR-3, NFR-6). → T003, T004
      *Done when:* `bin/test` passes the cases of the choice in `PlaybackOutputTest`: a crossfade, not obeyed playing and paused, the three cases of unplugging with the notices in either order, and the choice after the service ends.
- [x] **T006** `[app]` Make the fade on output change and the wait for sound follow a chosen output, in `SoundGate.kt` and `PhoneSound.kt`, by what T004 found of the volume that is read (NFR-2). → T005
      *Done when:* `bin/test` passes both cases in `PlaybackOutputTest`, and `PlaybackSoundTest` unchanged.
      *As built:* T004 did not run, so nothing was found about the volume that is read. The wait still reads `getStreamVolume`, the one the volume keys change, and reads it again after a choice. NFR-2 is not changed; it is checked with T004.
- [ ] **T007** `[app]` Write the sheet in `AudioOutput.kt`, opened by the button on both screens, and the notice in `BlasterApp.kt` (REQ-4, REQ-7; `002`, REQ-86). → T005
      *Done when:* `bin/build`, `bin/test` and `bin/lint` exit 0; the sheet closes when one output is left, and outlives a rotation.
      *Left open:* the commands pass and the sheet outlives a rotation on the emulator. It closing with one output left is written and has not been seen.

### Group 4 — the checks

One installation for all. The volume, the fades, the crossfade and the theme are left as they were.

- [x] **T008** `[phone]` On the emulator with Android 11: Blaster's lock screen with the phone locked, in both themes, and that the button and, if it has a second output, the sheet work over the lock. Then `bin/emulator stop` (AC-2, AC-10). → T007
      *Done when:* screenshots match the mockup and the log has no crash. If the emulator has a single output, that is said, and the sheet is left to T010.
- [ ] **T009** `[phone]` On Soundwave, over `adb`, with the user connecting and disconnecting the headphones: steps 1, 2, 4 and 8 of "Verification" in `plan.md` (AC-1, AC-3, AC-6, AC-9, AC-10). → T006, T007
      *Done when:* each is seen, with its lines in `bin/logcat` and the icon right within 1 second, and screenshots match the mockup, also in Spanish and with the sleep timer running.
- [ ] **T010** `[phone]` By the user: Blaster on the speaker and back with a video in another app, the volume keys, the change with the phone locked, the crossfade, an album without gaps and a song of each format (AC-2, AC-4, AC-5, AC-8). → T009
      *Done when:* the user reports that only Blaster moves, that nothing cuts, and that the phone stays locked.

### Group 5 — closing

- [x] **T011** `[docs]` In `CLAUDE.md`, add this spec to the current state and the new files to the layout. Tick it in `docs/roadmap.md`. In `docs/pending.md`, leave what is still open, among it the name of a Bluetooth output on Android 17. → T008, T010
      *Done when:* the three agree with the code.
- [x] **T012** `[docs]` Walk the acceptance criteria in `spec.md` and tick each box seen holding: AC-7 by the test of T005 and, only if Android ever refuses, on the phone; AC-11 and AC-12 by a last run of `bin/build`, `bin/test` and `bin/lint`, with the permissions of the
      merged manifest against those of `master`. Tick REQ-86 in spec `002`. Set `status: Implemented` on `spec.md` and `plan.md` and `status: Done` here. → T011
      *Done when:* every box is ticked, or the open ones are in `docs/pending.md` and the spec stays `Approved`.

### Group 6 — BUG-1

- [x] **T013** `[app]` In `OutputWatch.kt` and `SoundGate.kt`, wait for Android up to 4 seconds and with Fade in on output change on, fade out before the change and in after it, also when Android makes it (REQ-4, REQ-8). With it, the cases of BUG-1 in `PlaybackOutputTest.kt`. → T005, T006
      *Done when:* `bin/test`, `bin/lint` and `bin/build` exit 0, with the cases that "Tests" of `plan.md` lists for BUG-1 (AC-7, AC-14).
- [ ] **T014** `[phone]` On Soundwave, with the user and their Bluetooth headphones: several changes to the speaker and back, playing and paused, and connecting them with music on the speaker, with Fade in on output change on and off (AC-13). → T013
      *Done when:* no change that Android obeys gives the notice, the log says how long each took, and the user hears no cut. Then BUG-1 is marked as fixed in `spec.md` and `docs/bugs.md`.
      *Left open:* on 2026-12-31 the user reported that the headphones work well, and BUG-1 was closed by their decision. The cases that they did not detail are in `docs/pending.md`.

## Blocked

Anything stopped on rather than worked around. Empty is the normal state; a non-empty entry is a
decision waiting for the user.

| Task | What blocked it | Needs |
| :-- | :-- | :-- |

A permission, dependency, component or string that the spec does not list always lands here
(the plan's Surface Freeze): it is never added from inside a task.
