---
title: Loudness Measurement — Tasks
last_updated: 2026-12-29
status: In Progress
---

# TASKS: Loudness Measurement (`tasks.md`)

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

`docs/roadmap.md` keeps this feature for after publishing. The first installation with T004 wipes the library once and scans it again
(6 to 8 minutes with the whole library).

## Tasks

The code is in `app/src/main/java/com/dientuki/blaster/`, the tests in `app/src/test/java/com/dientuki/blaster/`. The dependency does not come first: nothing needs it
until T010.

### Group 1 — try before building

- [x] **T001** `[phone]` On Soundwave, by USB, with a throwaway decoder that is never committed: open with `MediaExtractor` and `MediaCodec` the fixtures and about ten songs of `music dev`, of the four
      formats, M4A with AAC, MP3, Opus and FLAC included. Log the time per song, the kind of numbers the decoder gives and the length decoded against the one declared.
      *Done when:* every format decodes to its end; the time per song and the number of nights for 5,941 songs are written in step 1 of `plan.md`; the test files are gone from `music dev`, and
      `git status` shows no code. If a format does not open, it goes to "Blocked" before T004.

### Group 2 — the rules, in pure Kotlin

- [x] **T002** `[app] [P]` Write `Loudness.kt`: the K filter for any sample rate, the blocks and both gates, the histogram and its bytes, the gain of a song and that of an album (REQ-5, REQ-9). With it, `LoudnessTest.kt`.
      *Done when:* `bin/test` passes `LoudnessTest` with every case that "Tests" of `plan.md` lists for it, among them the signals of EBU Tech 3341 at 48 and 44.1 kHz within 0.1 (AC-1).
- [x] **T003** `[app] [P]` In `tags/SongFormat.kt`, `tags/OpusDuration.kt` and `tags/MpegFrames.kt`, add `isCut`: whether a file holds less sound than it declares (NFR-5). With it, `tags/CutFileTest.kt`.
      *Done when:* `bin/test` passes `CutFileTest`: `compilation` and `second_disc` in `.opus`, `.mp3`, `.flac` and `.m4a`, and `real_end.opus`, are whole, and their cut copies are not.

### Group 3 — keeping and using the gains

- [x] **T004** `[app]` In `LibraryDatabase.kt`, add the tables `loudness` and `album_loudness`, their queries and version 4, and make `save` discard what was measured. Write `LoudnessStore.kt`: the gains in memory, what is
      pending, saving a result and the albums; and build it in `BlasterApplication.kt` (REQ-1, REQ-6, REQ-9, NFR-4 to NFR-6, NFR-9). With it, `LoudnessStoreTest.kt`. → T001, T002, T003
      *Done when:* `bin/test` passes `LoudnessStoreTest` with every case that "Tests" of `plan.md` lists for it, among them an album with `r128.opus`, and `app/schemas/com.dientuki.blaster.LibraryDatabase/4.json` exists.
- [x] **T005** `[app]` In `TrackGain.kt` and `TrackGainProcessor.kt`, choose the measured gain after that of the file, read as each song starts, and say in the log which one was used. In `PlaybackService.kt`, bringing the
      last queue back waits for the gains to be read (REQ-10). → T004
      *Done when:* `bin/test` passes `TrackGainTest` with its new cases, and the playback tests of spec `026` unchanged.

### Group 4 — learning while listening

- [x] **T006** `[app]` Write `LoudnessProcessor.kt` and put it first in `renderers()` of `PlaybackService.kt`: it measures from position 0 to the end, only songs that are pending, discards on a jump, lets the sound through
      untouched if it fails, and hands the result to `LoudnessStore` (REQ-8, NFR-3, NFR-8). With it, `LoudnessProcessorTest.kt`. → T005
      *Done when:* `bin/test` passes `LoudnessProcessorTest` with every case that "Tests" of `plan.md` lists for it, and `bin/build` and `bin/lint` exit 0.
- [x] **T007** `[phone]` On Soundwave, over `adb`, with files in `music dev`: step 4 of "Verification" in `plan.md`, with a song of each format (AC-10, AC-12, AC-13). → T006
      *Done when:* the log shows each song heard whole measured within 0.5 dB of `ffmpeg`, with the crossfade on and off; the one skipped is not; and the second time each plays with its measured gain, also in a queue loaded
      before.

### Group 5 — measuring in the background

- [x] **T008** `[build] [P]` Declare `androidx.work:work-runtime-ktx` 2.7.1 in `gradle/libs.versions.toml` and `app/build.gradle.kts`.
      *Done when:* `bin/build` exits 0 and the merged release manifest has the same permissions and components as before.
- [x] **T009** `[docs] [P]` Add the row of WorkManager to `.claude/skills/VENDORED.md`, as "Skills" of `plan.md` says (Article XIII).
      *Done when:* the row says that Google publishes none of its own and why 2.12.0 is not followed. It lands with T008.
- [ ] **T010** `[app]` Write `LoudnessWorker.kt`: the decoding of a file on a thread with background priority, the questions about lock and power once a second, the stop after 9 minutes with a retry, the errors that leave a song pending
      and those that mark it, and the log. Schedule it from `BlasterApplication.kt`, in an `open` function that `PlaybackBench.kt` turns off (REQ-1 to REQ-4, REQ-7, NFR-1 to NFR-8). → T006, T008
      *Done when:* `bin/build`, `bin/test` and `bin/lint` exit 0, and on Soundwave one run forced with Android's `cmd jobscheduler` writes its start and its end in the log.
- [x] **T011** `[build]` In `check_release_code` of `bin/lib.sh`, look also for the constructor of `LoudnessWorker`, which has parameters. → T010
      *Done when:* `bin/build --release` exits 0, and it fails if the name of the class it looks for is changed, for the test, to one that R8 does remove.

### Group 6 — the checks

One installation for all of them.

- [ ] **T012** `[phone]` On Soundwave, by USB, with the test files in `music dev`: steps 1, 2, 3, 5 and 6 of "Verification" (AC-2, AC-6 in the log, AC-7, AC-8, AC-14, and the permissions of AC-11). The user unlocks the phone when asked. → T007, T011
      *Done when:* each is seen in `bin/logcat`, also with Blaster's lock screen; the gains are within 0.5 dB of `ffmpeg`; and the test files are gone from `music dev`.
- [x] **T013** `[phone]` On the emulator with Android 11: the start with the app closed, timed, and again after a restart; the stop on unlocking and on unplugging, and going on; and 30 minutes in each of the two states where nothing is
      measured (AC-3, AC-4, AC-5). With 37, that it starts and stops. Then `bin/emulator stop`. → T011
      *Done when:* the first line comes within 20 minutes, the stop within 5 seconds, no song is measured twice, and the 30 minutes leave no measurement in the log. If the 20 minutes do not hold, the plan's Risks say what to change first.
- [ ] **T014** `[phone]` By the user, in one or two nights: leave the phone locked and charging, with music for a while; restart it and leave it again without opening Blaster; unplug the real cable; and take the SD card out while it measures and put it
      back (AC-3, AC-4, AC-6, AC-9). → T012
      *Done when:* the user reports that no music cut, and the log shows the start, the stop, the songs of the card pending and later measured, and how many songs a night gives. What is not done does not hold up T015: it stays in `docs/pending.md`.

### Group 7 — closing

- [x] **T015** `[docs]` In `CLAUDE.md`, add WorkManager to the stack, the new files to the layout and this spec to the current state. In `docs/pending.md`, take it out of "Features not built" and leave what is open, a phone with no screen lock
      included. In `docs/roadmap.md`, tick its line and no longer call it a draft. → T012, T013
      *Done when:* the three agree with the code.
- [x] **T016** `[docs]` Walk the acceptance criteria in `spec.md` and tick each box seen holding, AC-1 and AC-11 by a last run of `bin/build`, `bin/test` and `bin/lint`. Set `status: Implemented` on `spec.md` and `plan.md` and
      `status: Done` here. → T015
      *Done when:* every box is ticked, or the open ones are in `docs/pending.md` and the spec stays `Approved`.

## Blocked

Anything stopped on rather than worked around. Empty is the normal state; a non-empty entry is a
decision waiting for the user.

| Task | What blocked it | Needs |
| :-- | :-- | :-- |

A permission, dependency, component or string that the spec does not list always lands here
(the plan's Surface Freeze): it is never added from inside a task.
