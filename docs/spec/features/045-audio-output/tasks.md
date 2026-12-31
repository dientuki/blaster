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

**Groups 7 to 10 are not built.** The branch `feature/045-audio-output` that was merged on 2026-12-30 holds only Groups 1 to 5, and that of BUG-1 only T013: this feature is not "already merged". The open tasks are T015 to T027. T004, T007, T009, T010
and T014 are not done again: what they left is in `docs/pending.md`.

**No task waits for the user.** On 2026-12-31 the user asked for these documents to be ready for `/implement-batch`, which runs without them, so T015 and T016 are no longer gates. The receiver is built as if Android woke a closed Blaster, which was not checked, and the two icons
as they are drawn. What needs the user's headphones or eye goes to `docs/pending.md`, to be done before a version is published. If the receiver is not woken, or an icon is not liked, that is a later change.

**Before Group 7**, `master` is merged into the branch. A task runs only what proves it; the whole of `bin/test`, `bin/lint` and `bin/build` runs once when each of the Groups 8 to 10 ends, and before the merge.

## Tasks

The code is in `app/src/main/java/com/dientuki/blaster/`, the tests in `app/src/test/java/com/dientuki/blaster/`. No fixture is needed: the feature reads no tag. There is no `[build]` task: nothing of the build changes. `AndroidManifest.xml` is under `app/`, so its changes are `[app]`.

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

### Group 7 — before the code of REQ-9 and REQ-11

- [x] **T015** `[docs]` `[P]` Write in `docs/pending.md`, under `045`, marked "before publishing": the check of the receiver, step 10 of "Steps" in `plan.md`, for the user to do with their Bluetooth headphones on the build that has it (REQ-11, AC-23).
      *Done when:* the entry says how the process is ended, what to look at in the log, and what changes if Blaster is not woken: a Bluetooth output is treated on the widget as a wired one.
- [x] **T016** `[docs]` `[P]` Draw the loudspeaker and the car in `docs/mockup/now-playing.html`, in one more drawing of the sheet, and take out of `docs/mockup/README.md` that they are not drawn (REQ-9; `002`, REQ-86). The loudspeaker is an upright box with two round cones, one small above
      one large, and the car is seen from the front, with its windscreen and two lights; both in the strokes of the other icons.
      *Done when:* a picture of the drawing in both themes shows them, and neither can be taken for the phone's speaker, a cone with waves. That the user has not seen them goes to `docs/pending.md`.

### Group 8 — the icon of each device

- [x] **T017** `[app]` In `Outputs.kt`, write the pure rules: the `BluetoothLook` of each class and type, when the permission is asked for, and what the widget shows by kind, permission and music (REQ-9, REQ-10, REQ-11). With them, their cases in `OutputsTest.kt`.
      *Done when:* `bin/test --tests '*OutputsTest'` passes each class of REQ-9, no class, only "hands-free" and a number unknown (AC-16, AC-17); Android 11 and 12, granted, asked and with nothing over Bluetooth; and a wired, a USB and a Bluetooth output without the permission,
      on the widget only while the music sounds (AC-24).
- [x] **T018** `[app]` Take `ConnectedOutputs.kt` out of `OutputWatch.kt`, with nothing else changed, and leave the state right when the service ends. → T017
      *Done when:* `bin/test --tests '*PlaybackOutputTest'` passes its cases of before unchanged, and a new one of the state after the service ends.
- [x] **T019** `[app]` Show the device: `BLUETOOTH` up to API 30 and the feature not required in `AndroidManifest.xml`; the looks read in `ConnectedOutputs.kt` and kept in `OutputState`, out of `SoundOutput`; the class in the log; `ic_output_loudspeaker.xml` and `ic_output_car.xml`;
      and the icon by look in `AudioOutput.kt`, on both screens (REQ-1, REQ-9, NFR-5, NFR-6). → T016, T018
      *Done when:* `bin/build` exits 0, and `bin/test --tests '*PlaybackOutputTest'` passes that an address not valid and a permission missing give the logo and can be chosen (AC-17), and that a look that changes with the headphones chosen keeps the choice, with no pause.
- [x] **T020** `[app]` Ask for `BLUETOOTH_CONNECT` on Android 12 or later: the permission in `AndroidManifest.xml`; the dialog from the button of Now playing in `AudioOutput.kt`, never from that of the lock screen; that it was asked, kept in DataStore and taken out in `BackupCopy.kt` on a restore; and the looks
      read again when it is granted (REQ-10). → T019
      *Done when:* `bin/build` exits 0, and `bin/test --tests '*BackupCopyTest'` passes that a restore forgets that it was asked.

### Group 9 — the widget

- [x] **T021** `[app]` Draw the icon: its place in `WidgetLayout.kt`, `widget_output.xml` and `PlayerWidget.kt`, and in `BlasterApplication.kt` the outputs read at the start and the widget redrawn when its icon changes (REQ-11; `002`, REQ-24). → T019
      *Done when:* `bin/build` exits 0, and `bin/test --tests '*WidgetLayoutTest'` passes where it goes in each shape, that it never lies over a button, and the width left for the title.
- [x] **T022** `[app]` Write `BluetoothOutputReceiver.kt` and declare it in `AndroidManifest.xml`: it waits up to 5 seconds for the list of outputs to agree, redraws the widget and ends, with no service and no music; its time is logged (REQ-11, NFR-4). → T021
      *Done when:* `bin/build` exits 0, the merged manifest has the receiver, exported, with the action of `plan.md`, and `bin/test --tests '*PlaybackOutputTest'` passes that, called with that message and no service running, it redraws once the list agrees, ends after 5 seconds if it never does, and starts no service.

### Group 10 — the checks and closing

One installation on Soundwave for T023. Nobody connects headphones during the queue: T024 is the user's, and goes to `docs/pending.md`. The rotation, the volume and the widget's size are left as they were.

- [ ] **T023** `[phone]` On Soundwave, over `adb`, with nothing connected: step 11 of "Verification" in `plan.md` (AC-18), and that the widget and the button are as before, with no icon on the widget. On the emulator with Android 11, with a throwaway build that makes up a Bluetooth output,
      as on 2026-12-30: the widget in each size beside the mockup, with a tap on the icon (AC-22). → T020, T022
      *Done when:* the merged manifest gains only the two permissions of the spec; on the widget the icon is where `002`, REQ-24, says, over no button, and a tap on it opens Blaster.
      *Left open:* on 2026-12-31 the emulator with Android 11 showed the icon in its place at 4x1, 3x1, 2x1, 2x2 and larger, over no button or title, and a tap on it opened Blaster at 4x1 and 3x1; on Soundwave the button was dimmed as before. The widget was not added to Soundwave's home screen, which needs the user's yes: `docs/pending.md`.
- [ ] **T024** `[phone]` By the user, after the queue, with their Bluetooth headphones: steps 10, 13 and 14 of "Verification" in `plan.md` (AC-15, AC-21, AC-23), also on Blaster's lock screen with the phone locked by hand. During the queue it is only written in `docs/pending.md`, with T015. → T022
      *Done when:* the icon of headphones is seen on the button, in the sheet and on the widget within 2 seconds, with 1048 in the log and no dialog; with the process ended, it appears and leaves within 10 seconds, no music starts and no service is left running.
- [x] **T025** `[phone]` On the emulator with Android 17, with a throwaway build that makes up a Bluetooth output: step 12 of "Verification" in `plan.md` (AC-19, AC-20). Then `bin/emulator stop`. → T020
      *Done when:* the dialog comes over the sheet the first time only, granted, refused, closed and turned; the sheet works after each; and the lock screen never asks.
- [x] **T026** `[docs]` In `CLAUDE.md`, update the state of this spec, the new files, and in the layout what the widget and the outputs hold. In `docs/roadmap.md`, what changed. In `docs/pending.md`, what is left: the look of a loudspeaker, a car and a USB output, and everything over Bluetooth on Android 12 or later, beside what T015, T016 and T024 left there. → T023, T025
      *Done when:* the three agree with the code.
- [x] **T027** `[docs]` Walk AC-15 to AC-24, and those of before that T023 showed, and tick each box seen holding in `spec.md`; REQ-24 and REQ-86 in spec `002`. After a last run of `bin/build`, `bin/test` and `bin/lint`, set `status: Implemented` on `spec.md` and `plan.md` and `status: Done` here. → T026
      *Done when:* every box is ticked, or the open ones are in `docs/pending.md` and the spec stays `Approved`.

## Blocked

Anything stopped on rather than worked around. Empty is the normal state; a non-empty entry is a
decision waiting for the user.

| Task | What blocked it | Needs |
| :-- | :-- | :-- |

A permission, dependency, component or string that the spec does not list always lands here
(the plan's Surface Freeze): it is never added from inside a task.
