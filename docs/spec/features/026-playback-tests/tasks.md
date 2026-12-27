---
title: Playback Tests — Tasks
last_updated: 2026-12-27
status: Done
---

# TASKS: Playback Tests (`tasks.md`)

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

The code is in `app/src/main/java/com/dientuki/blaster/`, the tests in `app/src/test/java/com/dientuki/blaster/`. Spec `027`
must be merged first: Robolectric and its options come from it. Read "The test bench" in `plan.md` before T004: it says
what makes these tests hang, count the time twice or take two seconds each.

A fault that a test finds follows REQ-17: fixed in its own commit if the fix stays inside `PlaybackService.kt`,
`Crossfader.kt` or `QueuePlayer.kt` and changes no requirement; if not, written in "Bugs found" of its spec and in
`docs/bugs.md`, and the test is left out and named there.

### Group 1 — before the code

- [x] **T001** `[docs]` Write the rule of REQ-18 in spec `002`, REQ-14, and in spec `010`, REQ-5: previous over a song that
      cannot be played goes on backwards, with a notice for each, and with none good before it stops there.
      *Done when:* both say it, with their version raised and `last_updated` of that day. The mockup does not change: no
      drawn screen does.
- [x] **T002** `[build]` Add `androidx.media3:media3-test-utils-robolectric`, at Media3's version, to
      `gradle/libs.versions.toml` and, as `testImplementation`, to `app/build.gradle.kts`.
      *Done when:* `bin/test` and `bin/build` exit 0, and the time of `bin/test --rerun` before the change is written here,
      for NFR-3. **Before: 52 s.**
- [x] **T003** `[docs]` Add its row to "Searched" in `.claude/skills/VENDORED.md`. → T002
      *Done when:* the row is there (Article XIII).

### Group 2 — the bench and the crossfade

- [x] **T004** `[app]` Make the two openings of the plan, in `BlasterApplication.kt` and `PlaybackService.kt`, and write
      `PlaybackBench.kt` and `PlaybackCrossfadeTest.kt` with its first test: a whole crossfade (REQ-1). → T002
      *Done when:* `bin/test` passes it: at the chosen distance from the end both players sound, `nowPlaying` changes once,
      and at the end the incoming one is at volume 1 and the outgoing one is stopped with no songs. `bin/lint` exits 0.
- [x] **T005** `[app]` In `PlaybackCrossfadeTest.kt`, test when there is none, changes by hand, interruptions and what stays
      the same (REQ-2, REQ-3, REQ-4, REQ-7). → T004
      *Done when:* `bin/test` passes: crossfade off, last song, album in order and unknown length, none with a second player
      sounding; next, previous, a new position and another queue, before and during a crossfade, leaving one song at
      volume 1; a pause and a loss of audio focus during it, with only the incoming song going on; and the queue, its
      shuffled order and its mark as playlist, album and radio, equal after it.
- [x] **T006** `[app]` In the same file, test a next song that fails before and during the crossfade, and a queue or a choice
      changed once the next song is loaded (REQ-5, REQ-6). → T005
      *Done when:* `bin/test` passes: the current song is heard whole at volume 1 and one notice comes; and after adding,
      removing, shuffling or changing each choice of the crossfade, the song that sounds next is the one the queue says
      (AC-1).

### Group 3 — failures and previous

- [x] **T007** `[app]` Write `PlaybackFailureTest.kt`: bad songs, a folder out of reach and the card ejected (REQ-8, REQ-9,
      REQ-10). → T004
      *Done when:* `bin/test` passes: a song skipped with one notice; a queue where all fail, each tried once, and playback
      ended; the last one failing; a folder out of reach, paused with the same song and queue; and the card ejected with the
      current song on it, with only the next one on it, and during a crossfade with either on it (AC-2, with T006).
- [x] **T008** `[app]` Fix previous in `QueuePlayer.kt` and in `skipFailed` of `PlaybackService.kt`, as the plan says, with
      its tests in `PlaybackFailureTest.kt` (REQ-18). → T001, T007
      *Done when:* the tests were seen failing before the fix, and `bin/test` passes them: previous over a bad song with a
      good one before it, over several bad ones, and with none good before it, where it stops; play again over that last one,
      which skips forward; next over a bad song after having gone back; and a queue where all fail, in both directions
      (AC-10).

### Group 4 — the queue and the shared state

- [x] **T009** `[app] [P]` Write `PlaybackQueueTest.kt`: the queue brought back, saved, the radio and the songs added (REQ-11 to
      REQ-14). → T004
      *Done when:* `bin/test` passes: the last queue brought back paused, with its order, song, position and mark, and silent
      until play; one chosen meanwhile, kept; play with nothing to remember, with no crash; what is in `queue_song` and
      `queue_state`, always whole, with the position moving while it plays and the incoming song after a crossfade; a radio
      that adds with 5 left or fewer, also after a crossfade, and throws away the group of a queue that changed; and "play
      next" and "add to queue", shuffled and not (AC-3).
- [x] **T010** `[app] [P]` Write `PlaybackStateTest.kt`: one truth, and what is heard (REQ-15, REQ-16). → T004
      *Done when:* `bin/test` passes: while the next song loads and while the outgoing one fades, `nowPlaying` holds what the
      active player says; and a song that begins or ends in a crossfade has one row in `listen`, and the resting player adds
      none (AC-4).

### Group 5 — proof and close

- [x] **T011** `[app]` Break the app on purpose, one change at a time, undoing each: the outgoing player is not stopped after a
      crossfade; the events of the resting player are not ignored; a loaded next song is not thrown away when the queue
      changes; a folder out of reach is treated as a bad file. → T006, T008, T009, T010
      *Done when:* `bin/test` failed in the four, with the test that failed written here (AC-5), and `git diff` shows none of
      them. A change that no test notices needs a better test. **Seen on 2026-12-27**, among the tests that failed: `a crossfade hands over once and leaves the outgoing player stopped and empty`; `a next song that does not load leaves the current one whole and is skipped with one notice`; `a next song taken out once loaded never sounds`; `a folder out of reach pauses and keeps the song and the queue`.
- [x] **T012** `[app]` Check the whole. → T011
      *Done when:* `bin/test --rerun` gives the same result ten times in a row (AC-6), and exits 0 with no network, as
      "Verification" of `plan.md` says (AC-7); it takes at most one minute more than in T002 (NFR-3), with the time written
      here; and `bin/lint` and `bin/build` exit 0 (AC-8). **Seen on 2026-12-27**: ten runs of 399 tests with no failure, and one with no network. The computer was loaded by another program, so both times were taken in those conditions: 176 s without the new tests, 221 s with them (+45 s).
- [x] **T013** `[phone]` On Soundwave, after `bin/install`, over `adb` where Article XV allows it. → T012
      1. An album, a shuffled playlist with the crossfade on and a radio play, change song and go on as before (AC-9).
      2. Three short songs made for this go in a new folder inside `Music` on the SD card, and are scanned. The second is then
         overwritten with text, with no new scan. The three play as a queue: the second is skipped with its notice. With the
         third sounding, previous is tapped: the notice appears and the first one sounds (AC-11).
      3. The folder and its three songs are deleted.

      *Done when:* each was seen, in the screen and in `bin/logcat`. How it sounds goes to `docs/pending.md`. **Seen on 2026-12-27**
      on Soundwave over Wi-Fi: an album, Favorites shuffled with a crossfade of 6 s and an album radio that added 50 songs; previous
      from the third made-up song gave the notice and the first one sounded. The files, the favorites and the crossfade were
      put back.
- [x] **T014** `[docs]` Close BUG-1 of spec `010`, there and in `docs/bugs.md`, with the date. Update `CLAUDE.md`: Media3's test
      utilities in the stack, the four test files and the bench, why two classes are `open`, and the current state. → T013
      *Done when:* they agree with the code.
- [x] **T015** `[docs]` Walk the acceptance criteria in `spec.md`, tick each box, set `status: Implemented` on `spec.md` and
      `plan.md` and `status: Done` here. → T014
      *Done when:* every criterion is ticked, or the open ones are in `docs/pending.md`.

## Blocked

Anything stopped on rather than worked around. Empty is the normal state; a non-empty entry is a
decision waiting for the user.

| Task | What blocked it | Needs |
| :-- | :-- | :-- |

A permission, dependency, component or string that the spec does not list always lands here
(the plan's Surface Freeze): it is never added from inside a task.
