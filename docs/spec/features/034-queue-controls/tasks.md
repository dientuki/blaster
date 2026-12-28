---
title: Queue Controls — Tasks
last_updated: 2026-12-28
status: Done
---

# TASKS: Queue Controls (`tasks.md`)

## Legend

| Marker | Meaning |
| :-- | :-- |
| `[build]` | The build itself: `bin/`, the Docker image, Gradle files, `gradle/libs.versions.toml`. |
| `[app]` | Kotlin and resources under `app/`, with the tests that prove them. |
| `[phone]` | A check on a running app, on the user's phone within Article XV. What only the user can do goes to `docs/pending.md`. |
| `[docs]` | Prose only: `CLAUDE.md`, `docs/`, the feature's own files. |
| `[P]` | Independent of the other `[P]` tasks in the same group: may be done in any order. |
| `→ Tnnn` | Blocked by that task. |

Exactly one tag per task. A task is one coherent change that can be finished **and verified** on
its own; a task that cannot be checked off without also doing another is scoped wrong. An `[app]`
task owed a test under Article IX includes that test: the code and the test that proves it land
together.

## Before starting

Spec `002` (REQ-5, REQ-14, REQ-15, REQ-29, REQ-30), spec `016`, the mockup and `docs/discovery.md` already say what this feature changes. The
build does not change, so there is no `[build]` task.

## Tasks

The code is in `app/src/main/java/com/dientuki/blaster/`, the tests in `app/src/test/java/com/dientuki/blaster/`. No fixture is needed: the
feature reads no tag. "Details that are easy to get wrong" in `plan.md` applies to T005 and T006.

### Group 1 — what can be proved alone

- [x] **T001** `[docs]` `[P]` In spec `010`, change the line "When the queue ends" of Out of Scope, which now belongs to `034`; in spec `018`, REQ-3,
      add the choice of "When the queue ends" to what is remembered.
      *Done when:* neither spec says that the choices do nothing, and both point to `034`.
- [x] **T002** `[app]` `[P]` Keep the choice with the last queue: the column `atEnd` and version 6 with its automatic migration in
      `PlaylistDatabase.kt`, the choice in `SavedQueue` and `RestoredQueue` (`LastQueue.kt`), and `savedQueue()` in `PlaybackBench.kt` (REQ-8, NFR-5).
      *Done when:* `app/schemas/com.dientuki.blaster.PlaylistDatabase/6.json` exists and a **second** `bin/test` passes `PlaylistMigrationTest`,
      where a last queue of versions 3, 4 and 5 keeps its songs and gets Stop and every choice is saved and read, and `LastQueueTest`,
      where the choice comes back and changing only it is saved (AC-12, the migration).
- [x] **T003** `[app]` `[P]` Write the rules of `QueueEnd.kt`: the album of the last song and the album at random. `canSound` in `Radio.kt` stops being
      private (REQ-3, REQ-4, NFR-3).
      *Done when:* `bin/test` passes `QueueEndTest` for every case that "Tests" of `plan.md` lists for it.
- [x] **T004** `[app]` `[P]` In `NowPlaying.kt`, allow shuffle for two songs or more with no radio, and take `fromPlaylist` out of `NowPlaying`
      (REQ-2).
      *Done when:* `bin/test` passes `NowPlayingTest` with the new rule, and `PlaybackCrossfadeTest` with its `shape()` changed.

### Group 2 — playback

- [x] **T005** `[app]` Repeat the queue: the class `QueueEnd` with `follow` and the repeat mode; `PlaybackService.kt` follows `afterQueue`, saves the choice
      and brings it back; loading a queue puts Stop, so `BlasterApp.kt` no longer writes it on starting a radio; `Crossfader.kt` copies the mode;
      in `QueuePlayer.kt`, previous on the first song, and the end when every song fails; `repeats` in `NowPlaying` (REQ-5, REQ-8, NFR-4). → T002, T003, T004
      *Done when:* `bin/test` passes `PlaybackEndTest` for: two rounds of a shuffled queue in the same order, with and without crossfade; one song;
      Repeat from a radio, with no more songs added; previous on the first song; all fail, also with a file that breaks once open; Stop
      on playing another queue; and the choice brought back.
- [x] **T006** `[app]` The two albums: `QueueEnd` brings them, takes them back and starts them; `QueuePlayer.kt` calls `takeBack` before each change;
      `PlaybackService.kt` saves the queue without them, and `skipFailed` waits for them (REQ-3, REQ-4, REQ-6, REQ-7, REQ-9). → T005
      *Done when:* `bin/test` passes `PlaybackEndTest` for: each album, with and without crossfade, and the menu's choice after it; the radio
      after the album at random, with none of its songs twice; a last song with no album; a change of choice, also with the next song loaded; a
      song added; shuffle on and off on the last song; Similar songs with an album brought; the last song failing; and a saved queue
      without the songs brought, which brings them again once restored.
- [x] **T007** `[app]` Order and jump: `order` in `NowPlaying`, `moveMediaItem` in `QueuePlayer.kt` over a generic `moved` (`Playlists.kt`), and `jumpTo` in
      `MediaConnection.kt` (REQ-10, REQ-11). → T006
      *Done when:* `bin/test` passes `PlaybackEndTest` for the move with shuffle off and on, without cutting the song and with the first order back
      when shuffle is turned off, and for the jump and the previous after it; `PlaylistsTest` passes unchanged.

### Group 3 — the screens

- [x] **T008** `[app]` `[P]` In `QueueScreen.kt`, with the player from `BlasterApp.kt`: rows keyed by their place, tap to jump unless greyed, drop to move, and
      the other songs from the first one when the queue repeats and its last song sounds (REQ-6, REQ-10, REQ-11). → T007
      *Done when:* `bin/build`, `bin/test` and `bin/lint` exit 0, with `NowPlayingTest` passing for what comes next when the queue repeats, and a
      drop whose song is gone does nothing.
- [x] **T009** `[app]` `[P]` In `AfterQueue.kt` and `NowPlayingScreen.kt`, let every entry be chosen always, without `canShuffle` (`002`, REQ-30). → T006
      *Done when:* `bin/build` and `bin/lint` exit 0, and no entry of the menu has a condition.
- [x] **T010** `[app]` `[P]` In `LibraryScreen.kt`, add the shuffle button to Tracks, over `sortedTracks`, dimmed with no available song, spoken as
      `action_shuffle` (REQ-1; `002`, REQ-5). → T004
      *Done when:* `bin/build` and `bin/lint` exit 0, it is in the place of list or grid, and a genre's Tracks tab does not have it.

### Group 4 — the check

- [x] **T011** `[phone]` On Soundwave, step 1 of "Verification" in `plan.md`, **before installing anything else of this feature**: with the version
      of `master` installed, a favorite, a playlist, a song heard and a queue halfway, then `bin/install` (NFR-5). → T008, T009, T010
      *Done when:* the four are there after the update, and the menu shows Stop.
- [x] **T012** `[phone]` Steps 2, 3 and 7: Tracks shuffled, with its time from the tap to the sound; shuffle in any queue; dragging and tapping in the
      queue (AC-1, AC-2, AC-8, AC-9, NFR-1). → T011
      *Done when:* each was seen, with screenshots, a recording or the log, and the whole library sounds in less than a second. If it takes
      more, it goes to Blocked.
- [x] **T013** `[phone]` Steps 4, 5, 6, 8 and 9, with the test music in `music dev` (AC-3 to AC-7, AC-10, AC-11, NFR-2). Delete only the files put there, and take
      them all away when done. → T011
      *Done when:* each was seen, with screenshots or the log. The phone is locked only if it is connected by USB; if not, that goes to
      `docs/pending.md`.

### Group 5 — closing

- [x] **T014** `[docs]` Update `CLAUDE.md`: `QueueEnd.kt` in its table and what changed in the other rows, `PlaybackEndTest` among the tests that use
      `PlaybackBench.kt`, version 6 of `PlaylistDatabase` and that no older APK may be installed over it, "Similar songs" no longer the only choice that acts,
      and the current state. In `docs/roadmap.md`, tick the two lines of stage 2 and move "Next" once this is merged. In
      `docs/pending.md`, leave for the user: a restart with Repeat chosen, by ear that nothing cuts on a drop or at a join, and what T013
      could not check. → T012, T013
      *Done when:* they agree with the code.
- [x] **T015** `[docs]` Walk the acceptance criteria in `spec.md`, tick each box seen holding, including AC-12 and AC-13 by a last run of `bin/build`, `bin/test` and
      `bin/lint`; tick REQ-5, REQ-15, REQ-29 and REQ-30 in spec `002` if all they say was seen. Set `status: Implemented` on `spec.md` and `plan.md`
      and `status: Done` here. → T014
      *Done when:* every box is ticked, or the open ones are in `docs/pending.md` and the spec stays `Approved`.

### Group 6 — the block of NFR-1 (decided on 2026-12-28)

- [x] **T016** `[app]` The table `load_speed`, version 7, and `QueueParts.kt`: the size of a part and where the first one starts (REQ-12).
      *Done when:* `bin/test` passes `QueuePartsTest` and `PlaylistMigrationTest` with version 7.
- [x] **T017** `[app]` Load in parts in `PlaybackService.kt` and `QueuePlayer.kt`, and measure each load (REQ-12, NFR-1). → T016
      *Done when:* `bin/test` passes `PlaybackEndTest` for a long queue: all of it in its order, shuffled or not, with a song added meanwhile.
- [x] **T018** `[phone]` Shuffle from Tracks with the whole library, twice: under a second the second time (AC-1, NFR-1). → T017
      *Done when:* the log shows it.

## Blocked

The row of T012 was answered on 2026-12-28: load in parts (T016 to T018). Measured on Soundwave with the debug build made not
debuggable, only for the measure, from the tap over `adb` to the song: 1.1 s the first time after opening the app, 0.75 s after that; the rest of
the 5,941 songs is there about 2.5 s later.

Anything stopped on rather than worked around. Empty is the normal state; a non-empty entry is a
decision waiting for the user.

| Task | What blocked it | Needs |
| :-- | :-- | :-- |
| T012 | NFR-1 does not hold: shuffling the 5,941 songs from Tracks takes more than a second from the tap to the sound. On Soundwave the debug build took 3.4 to 3.7 s (about 0.5 s resolving the items in `onAddMediaItems`, 1.5 s in `ExoPlayer.setMediaItems` and 1.3 s more until the audio starts); the same code built as not debuggable, only for the measure, took 2.7, 2.1 and 1.9 s. The release build was not measured. | The user's choice: accept the delay and relax NFR-1 and AC-1, or change the plan so that the queue is loaded in parts. |

Everything else in T012 was seen on the phone on 2026-12-28: AC-1 without its second, AC-2, AC-8 and AC-9. T013 saw
AC-3 to AC-7, AC-10, AC-11 and NFR-2 with the app closed from recents.

Still open, in `docs/pending.md`: REQ-8 after a restart, REQ-11 on a greyed song and NFR-2 with the phone locked. REQ-5, REQ-15,
REQ-29 and REQ-30 of spec `002` are left unticked: not everything they say was seen.

A permission, dependency, component or string that the spec does not list always lands here
(the plan's Surface Freeze): it is never added from inside a task.
