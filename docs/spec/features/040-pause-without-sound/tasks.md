---
title: Pause Without Sound, and Fades — Tasks
last_updated: 2026-12-29
status: In Progress
---

# TASKS: Pause Without Sound, and Fades (`tasks.md`)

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

Spec `002` (REQ-20, REQ-79, REQ-80) and the mockup ("Fade on pause and play", and Now playing with the notice) already say what this feature changes. Work starts from a `master`
that has the commit of this spec and spec `039` merged: both change `BlasterApp.kt`.

## Tasks

The code is in `app/src/main/java/com/dientuki/blaster/`, the tests in `app/src/test/java/com/dientuki/blaster/`. No fixture is needed: the feature reads
no tag. There is no `[build]` task: nothing of the build changes.

### Group 1 — the rules

- [x] **T001** `[docs] [P]` Bring the other documents up to date, as "These change too" of `spec.md` says: `001`, REQ-11; `018`, NFR-5; `017`, NFR-3 and "Out of Scope"; and the "Scope" of `docs/discovery.md`.
      *Done when:* none of them contradicts `spec.md`, and `017` still says that the crossfade itself does not change.
- [x] **T002** `[app] [P]` Write `Fades.kt`: the three choices and how they start, the two lengths taken from `FALL_PER_SECOND` of `Spectrum.kt`, no longer private, and the level at each moment from any starting level (REQ-9, REQ-10,
      REQ-16). With it, `FadesTest.kt`.
      *Done when:* `bin/test` passes `FadesTest` with every case that "Tests" of `plan.md` lists for it, among them that the fade out lasts what a bar of `Peaks` takes to fall (AC-16).
- [x] **T003** `[app] [P]` Write `Waiting.kt`: from each event and the state, whether to hold, go on, stay paused or ask again (REQ-1 to REQ-7). With it, `WaitingTest.kt`.
      *Done when:* `bin/test` passes `WaitingTest` with every case that "Tests" of `plan.md` lists for it, among them that what the user paused never goes on (AC-16).

### Group 2 — the pieces of playback

- [x] **T004** `[app] [P]` In `Crossfader.kt`, add the `level` that multiplies every volume it sets, 1 with nobody moving it, and a way to keep a crossfade from starting (REQ-14, NFR-4).
      *Done when:* `bin/test` passes with the tests of specs `017` and `026` unchanged, and no other file sets the volume of a player.
- [x] **T005** `[app] [P]` In `QueuePlayer.kt`, keep the list of listeners and be able to report "waiting" and "leaving" in place of what ExoPlayer says, with nobody using it yet. In `PlaybackService.kt`, read `playing` from `QueuePlayer`
      (REQ-8, REQ-11).
      *Done when:* `bin/build` and `bin/test` exit 0, with no earlier test changed.
- [x] **T006** `[app] [P]` Write `PhoneSound.kt`: whether there is sound, the outputs, a call, another app sounding, and its receivers, with its lines of log (NFR-2, NFR-6). Make `PlaybackBench.kt` able to change the volume, mute, and
      connect and disconnect outputs.
      *Done when:* `bin/build`, `bin/test` and `bin/lint` exit 0, the manifest is unchanged, and a first test in `PlaybackSoundTest.kt` sees `PhoneSound` announce each of those changes.

### Group 3 — the pause without sound

- [x] **T007** `[app]` Write `SoundGate.kt` with the pause without sound, and join it: `QueuePlayer.kt` hands it `play`, `pause`, `setPlayWhenReady` and `stop`; `PlaybackService.kt` builds and releases it, stays alive in `onTaskRemoved` while waiting, and
      ends the wait when the card of the current song is ejected (REQ-1 to REQ-8, NFR-1, NFR-3, NFR-6). → T003, T005, T006
      *Done when:* `bin/test` passes in `PlaybackSoundTest` the first four groups of cases that "Tests" of `plan.md` lists for it, and `PlaybackKeysTest` unchanged (AC-16).
- [x] **T008** `[app]` Add the notice: `no_sound_waiting` in both languages, `Notice.NoSound` in `BlasterApplication.kt` and its text in `BlasterApp.kt`; and have the swipe of the mini player send a pause (REQ-5, REQ-7; `002`, REQ-80). → T007
      *Done when:* `bin/build`, `bin/test` and `bin/lint` exit 0, and a test sees the notice on each play without sound.
- [x] **T009** `[phone]` On Soundwave, over `adb`, before the fades: steps 1 to 4 of "Verification" in `plan.md` (AC-1, AC-2, AC-3, AC-10, and the first part of AC-9). Leave the volume as it was. → T008
      *Done when:* each is seen, with its lines in `bin/logcat`, and after 15 minutes waiting with the app closed, past the 10 of a paused service, the music goes on (one hour at
      first; shortened by the user on 2026-12-29, the two days of T017 cover the rest).
- [ ] **T010** `[phone]` By the user, with `bin/logcat` open and one installation: connect and disconnect headphones and Bluetooth, playing and waiting; change the output from Android's own picker; put the phone on vibrate and on silent while
      music plays (AC-4, AC-5, AC-6). → T009
      *Done when:* the user reports each, and the log shows what Android announced. If it does not announce the picker, that goes to "Blocked" before T011.

### Group 4 — the fades

- [x] **T011** `[app]` Write `FadesSetting.kt`, as `CrossfadeSetting.kt`, and `fades` in `BlasterApplication.kt`; and in `SoundGate.kt` the fade out, the fade in and the one on output change (REQ-9 to REQ-16, NFR-4 to NFR-6). → T002, T004, T010
      *Done when:* `bin/test` passes every case of `PlaybackSoundTest` in "Tests" of `plan.md`, each chain of orders ending with the level at 1 (AC-16).
- [x] **T012** `[app]` Add the page and its row: the texts of `spec.md` in both languages, `ic_fades.xml` from the mockup, the route in `Navigation.kt` and `BlasterApp.kt`, and the page in `SettingsScreen.kt` with `SwitchRow` (`002`, REQ-20, REQ-79). → T011
      *Done when:* `bin/build`, `bin/test` and `bin/lint` exit 0, and the page has the three switches in the order of the mockup.

### Group 5 — the checks

One installation for the first three.

- [x] **T013** `[phone]` On Soundwave, over `adb`: steps 5, 6 and 8 of "Verification" (AC-11, AC-13, AC-15, AC-17, AC-18), and steps 1 to 3 again with the fades on. → T012
      *Done when:* screenshots of Settings match the mockup, the log gives 400 and 800 ms only with their switches on, the crossfade is as before, and the permissions of the release manifest are the same.
- [x] **T014** `[phone]` On Soundwave, step 7: waiting, with another app playing a video, turn the volume up. Agree with the user which app before opening it (AC-7). → T013
      *Done when:* the video goes on, and Blaster is still paused after it ends.
- [ ] **T015** `[phone]` By the user, by ear: the fades on pause and play; headphones connected with music playing, with the third switch on and off; headphones pulled out with Fade out on; and a call while waiting, with the volume turned up during it
      (AC-8, AC-11, AC-12, AC-13, AC-14). → T013
      *Done when:* the user reports that each is smooth, that nothing jumps, and that nothing came out of the speaker or over the call.
- [ ] **T016** `[phone]` On the emulator: with Android 17, wait for more than 10 minutes with the app closed and go on; with Android 11, the page in both themes and in Spanish. Then `bin/emulator stop` (NFR-1). → T012
      *Done when:* the music goes on after the wait and the log has no crash, and screenshots show the page with no text cut.
- [ ] **T017** `[phone]` By the user: leave the music waiting for two days of normal use, and turn the volume up (AC-9). → T015
      *Done when:* the user reports that it went on. It does not hold up T018: until then it stays in `docs/pending.md`.

### Group 6 — closing

- [x] **T018** `[docs]` In `CLAUDE.md`, add this spec to the current state and the new files to the layout. In `docs/pending.md`, leave what is still open, and say that checks on the phone now need the volume above zero. In
      `docs/roadmap.md`, name this spec among those the goal does not need. → T001, T014, T015, T016
      *Done when:* the three agree with the code.
- [x] **T019** `[docs]` Walk the acceptance criteria in `spec.md`, tick each box seen holding, including AC-16 and AC-17 by a last run of `bin/build`, `bin/test` and `bin/lint`; tick REQ-79 and REQ-80 in spec `002`. Set
      `status: Implemented` on `spec.md` and `plan.md` and `status: Done` here. → T018
      *Done when:* every box is ticked, or the open ones are in `docs/pending.md` and the spec stays `Approved`.

## Blocked

Anything stopped on rather than worked around. Empty is the normal state; a non-empty entry is a
decision waiting for the user.

| Task | What blocked it | Needs |
| :-- | :-- | :-- |
| T010 | The user decided on 2026-12-29 not to test headphones, Bluetooth, the output picker, vibrate and silent. T011 goes on without it | AC-4, AC-5 and AC-6 stay unticked, in `docs/pending.md` |
| T016 | On the emulator with Android 17, with the app closed, the system takes the waiting service out of the foreground after 10 minutes, freezes the process and stops the service a minute later: the music does not go on by itself (NFR-1 does not hold there). Reopening brings the queue back paused, with no crash. Android 11 is not affected (15 minutes on the phone). The plan foresaw it under Risks; the user had already asked for no re-engineering | Recorded in `docs/pending.md`; T016 stays unticked |
| T013 | The widget part of AC-11 was not seen: the widget on the home screen is that of the release build (Article XV), and Soundwave has none there | AC-11 stays unticked; in `docs/pending.md` |

A permission, dependency, component or string that the spec does not list always lands here
(the plan's Surface Freeze): it is never added from inside a task.
