---
title: Sleep Timer — Tasks
last_updated: 2026-12-30
status: In Progress
---

# TASKS: Sleep Timer (`tasks.md`)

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

Spec `002` (REQ-13, REQ-22, REQ-81), the mockup and the scope of `docs/discovery.md` already say what this feature changes. The system's card was checked with a throwaway copy of the app: "Approach" of `plan.md`
has the result, so no task waits for it.

## Tasks

The code is in `app/src/main/java/com/dientuki/blaster/`, the tests in `app/src/test/java/com/dientuki/blaster/`. No fixture is needed: the feature reads
no tag. There is no `[build]` task: nothing of the build changes.

### Group 1 — the timer, with no screen

- [x] **T001** `[app]` Write `Sleep.kt`: the choice (until a moment, the end of the song, the end of the queue), what is left and when that next changes (REQ-1, REQ-6). With it, `SleepTest.kt`.
      *Done when:* `bin/test` passes `SleepTest` with every case that "Tests" of `plan.md` lists for it, among them that the minutes never say 0 and that the last song is "This song" (AC-12).
- [x] **T002** `[app]` Make a time act: `sleep` in `BlasterApplication.kt`; `SleepWatch.kt`, built by `PlaybackService.kt`, which pauses through the gate, ends the timer with the music or with an empty queue, and writes the log; and in
      `SoundGate.kt`, the question before a play and before a wait goes on (REQ-2, REQ-7 to REQ-10, NFR-1, NFR-3 to NFR-5). With it, `PlaybackSleepTest.kt`. → T001
      *Done when:* `bin/test` passes in `PlaybackSleepTest` the cases of a time that "Tests" of `plan.md` lists, among them a time that ended while the phone slept: play sounds and is not paused afterwards. `PlaybackSoundTest` passes unchanged (AC-12).
- [x] **T003** `[app]` Make "End of the song" act: `stopsAtEnd` in `Crossfader.kt`, set and taken off by `SleepWatch.kt` (REQ-3, REQ-7, REQ-10). → T002
      *Done when:* `bin/test` passes the cases of the end of the song, crossfade on and off, among them that after acting two more songs play through, and `PlaybackCrossfadeTest` unchanged (AC-12).
- [x] **T004** `[app]` Make "End of the queue" act: `QueueEnd.kt` as with Stop while it runs, without changing the choice; the radio of `PlaybackService.kt` adds nothing; the player is paused when the last song ends, and the timer ends if that song
      fails (REQ-4, REQ-5, REQ-9). → T003
      *Done when:* `bin/test` passes the cases of the end of the queue, among them that nothing starts when Repeat or an album at random rules again, and `PlaybackEndTest` and `QueueEndTest` unchanged (AC-12).

### Group 2 — what is seen

- [x] **T005** `[app]` Add the texts of `spec.md` to `strings.xml` in both languages, and `ic_sleep.xml` from the mockup.
      *Done when:* `bin/build`, `bin/test` (with `TranslationTest`) and `bin/lint` exit 0.
- [x] **T006** `[app]` Show what is left on the system's card: the text after the artist in `QueuePlayer.kt`, given by `SleepWatch.kt` on each minute, song, change of the queue, of the language and of player in a crossfade (REQ-6, NFR-2, NFR-6). → T004, T005
      *Done when:* `bin/test` passes the cases of the card, among them that it is told only when the text differs, that the artist is alone at the end, and that `nowPlaying` never carries the text.
- [x] **T007** `[app]` Write `SleepTimer.kt` with the button and the sheet, and put the button left of the queue in `NowPlayingScreen.kt` (REQ-1, REQ-6, REQ-7, NFR-2; `002`, REQ-13, REQ-81). → T004, T005
      *Done when:* `bin/build`, `bin/test` and `bin/lint` exit 0; the minutes are worked out only while the screen is seen; and the open sheet outlives a rotation.
- [x] **T008** `[app]` Show the moon and what is left before the clock in `LockScreenActivity.kt`, with nothing to tap (REQ-6; `002`, REQ-22, REQ-81). → T007
      *Done when:* `bin/build`, `bin/test` and `bin/lint` exit 0.

### Group 3 — the checks

One installation for all. The volume, Fade out, the crossfade and the theme of Blaster are left as they were.

- [ ] **T009** `[phone]` On Soundwave, over `adb`, in Now playing and the notification shade: steps 1 to 6 of "Verification" in `plan.md`, but for what is heard (AC-1 to AC-5, AC-8 to AC-11). → T006, T008
      *Done when:* each is seen, with its lines in `bin/logcat` and the pause within 5 seconds of its time, and screenshots of Now playing match the mockup, also in Spanish.
- [x] **T010** `[phone]` On the emulator: with Android 11, both lock screens in both themes, and the card with the artist alone at the end; with Android 17, the card, and a time that ends with the app closed and the screen off. Then `bin/emulator stop` (AC-6, AC-7). → T006, T008
      *Done when:* screenshots of Blaster's lock screen match the mockup, the music pauses within 5 seconds of its time on both, and the log has no crash. If the folder picker of Android 11 does not answer to taps, as on 2026-12-29, find another way in before giving it up.
- [ ] **T011** `[phone]` By the user, by ear: the fade at the end of a time; "End of the song" with the crossfade on; and choosing, changing and turning off the timer, also in the last seconds of a song (AC-1, AC-2, AC-5). → T009
      *Done when:* the user reports that nothing of the next song is heard and that nothing cuts.
- [ ] **T012** `[phone]` By the user, or over USB: 15 minutes with the app closed and the phone locked, lighting it meanwhile, with each of the two lock screens (AC-6, AC-7). → T009
      *Done when:* what is left is seen on both and the music pauses, with its line in the log.

### Group 4 — closing

- [x] **T013** `[docs]` In `CLAUDE.md`, add this spec to the current state and the new files to the layout. Tick it in `docs/roadmap.md`. In `docs/pending.md`, leave what is still open. → T010, T011, T012
      *Done when:* the three agree with the code.
- [ ] **T014** `[docs]` Walk the acceptance criteria in `spec.md`, tick each box seen holding, including AC-12 and AC-13 by a last run of `bin/build`, `bin/test` and `bin/lint` and the permissions of the merged manifest against those of `master`; tick REQ-81 in
      spec `002`. Set `status: Implemented` on `spec.md` and `plan.md` and `status: Done` here. → T013
      *Done when:* every box is ticked, or the open ones are in `docs/pending.md` and the spec stays `Approved`.

## Blocked

Anything stopped on rather than worked around. Empty is the normal state; a non-empty entry is a
decision waiting for the user.

| Task | What blocked it | Needs |
| :-- | :-- | :-- |

A permission, dependency, component or string that the spec does not list always lands here
(the plan's Surface Freeze): it is never added from inside a task.
