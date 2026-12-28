---
title: External Controls — Tasks
last_updated: 2026-12-27
status: In Progress
---

# TASKS: External Controls (`tasks.md`)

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

## Before starting

The code of T001 to T020 is on `master`. **The feature is not finished**: T021 to T024, in Group 8, fix BUG-3, and are the only
work left. The old branch `feature/018-external-controls` is already merged: start a new one from `master`.

Of the older `[phone]` tasks, whatever Article XV or `adb` does not allow is already in `docs/pending.md` for the user, and
does not hold the merge.

## Tasks

The code is in `app/src/main/java/com/dientuki/blaster/`, the tests in
`app/src/test/java/com/dientuki/blaster/`. No fixture is needed: the feature reads no tag. No string is added.

### Group 1 — the documents, before any code (Article XIV)

- [x] **T001** `[docs]` In spec `002`, change REQ-17 (the app opens with the remembered queue, paused, and the
      widget shows its current song) and REQ-4 (the mini player is there when a queue is restored, for one
      minute), and REQ-24 and REQ-40 only where they repeat REQ-17. In spec `010`, change REQ-6, AC-7 and the
      "Remembering the song" line, pointing to 018. Add 018 to the scope in `docs/discovery.md` and to
      `docs/spec/roadmap.md`, table and entry.
      *Done when:* neither `002` nor `010` says that the player is empty after closing the app or once the
      service has stopped, the version of both is raised, and the mockup needs no change because no drawn
      screen does.

### Group 2 — the watch

- [x] **T002** `[app]` In `AndroidManifest.xml`, add a `<queries>` element with the intent action
      `android.service.notification.NotificationListenerService` (REQ-1, REQ-2). → T001
      *Done when:* `bin/build` and `bin/lint` exit 0, the merged release manifest has the element, and its
      `uses-permission` lines are the same as before.
- [ ] **T003** `[phone]` Install with `bin/install` and check the watch (AC-1, AC-2, AC-3), with `bin/logcat`
      running. → T002
      1. Play an album. On the watch tap pause, play, next and previous: each does the same as in the app, and
         the app, the notification and the widget agree.
      2. In Android's settings, take the access to notifications away from Xiaomi's app, force-stop Blaster, play
         and tap the watch: Blaster does not obey. Give the access back, force-stop Blaster and play: it obeys.

      *Done when:* the user confirms both, and the log of the first has no
      `Package com.xiaomi.wearable doesn't exist`. If the first fails, stop and record it under Blocked: the
      cause would not be the one the spec names.

### Group 3 — the last queue: rules and storage

- [x] **T004** `[app]` In a new `LastQueue.kt`, write the saved queue and the rules as pure functions: which songs
      come back, which one is current and from where, and in which order they play (REQ-3, REQ-6, REQ-7,
      REQ-8). → T001
      *Done when:* `bin/test` passes `LastQueueTest` (AC-10) for: everything found, plain and shuffled; songs gone,
      with the order of the rest closed up; the current one gone, followed by the next in the order it plays or,
      if none follows, by the first, from its beginning; a song out of reach that stays, and one gone from a
      connected folder that does not; the same song twice; none left, and nothing saved.
- [x] **T005** `[app]` In `LastQueue.kt`, turn the origin of a radio into a path or an artist's name, and back
      (REQ-6, NFR-1). → T004
      *Done when:* `bin/test` passes `LastQueueTest` for the three kinds of radio through a library whose ids have
      changed, and for an origin no longer found, which gives an ordinary queue.
- [x] **T006** `[app]` In `PlaylistDatabase.kt`, add the tables `queue_song` and `queue_state` and `QueueDao`, which
      replaces both in one transaction and writes the position alone. Raise the version to 3 with
      `@AutoMigration(from = 2, to = 3)` (NFR-1). → T004
      *Done when:* `bin/build` exits 0 and exports `3.json`, where `favorite`, `playlist` and `playlist_song` are
      as in `2.json`, and `1.json` and `2.json` have not changed.
- [x] **T007** `[app]` Write the `LastQueue` class, held by `BlasterApplication`: it saves and reads in turns, in the
      application's scope, and does not save a restored queue with songs missing until it plays or changes
      (REQ-3, REQ-7). → T005, T006
      *Done when:* `bin/test` passes `LastQueueTest` with a fake DAO for a save followed by a read, and for a
      restored queue with songs missing that leaves what was saved untouched.

### Group 4 — the last queue: player and screens

- [x] **T008** `[app]` In `PlaybackService.kt`, save the queue when its songs, order or kind change, and the position
      on every pause, seek and change of song, every 5 seconds while playing, and before the player is released.
      A finished song is saved at its beginning (REQ-3, NFR-2). → T007
      *Done when:* `bin/build` and `bin/lint` exit 0, and nothing is written from the main thread.
- [x] **T009** `[app]` Restore it: `QueuePlayer.setMediaItems` puts the saved shuffle order back; `PlaybackService`
      loads the queue on creation, without preparing it and only into an empty player, waiting for a scan that
      is running if songs are missing; `onPlaybackResumption` hands over the same queue; one log line has the
      songs, those left out and the time (REQ-4, REQ-5, REQ-6, REQ-8, NFR-3, NFR-4, NFR-6). → T008
      *Done when:* `bin/build`, `bin/test` and `bin/lint` exit 0.
- [x] **T010** `[app]` In `BlasterApplication.kt`, fill `nowPlaying` with the remembered queue when the process
      starts, and show the mini player for its minute when a queue is restored; in `PlaybackService.kt`, leave
      `nowPlaying` paused, not `null`, on destruction (REQ-5; 002, REQ-4 and REQ-17). → T009
      *Done when:* `bin/build`, `bin/test` and `bin/lint` exit 0.
- [x] **T011** `[app]` In `PositionBar`, use the song's own length while the player does not know it, from Now playing
      and the lock screen; in `PlayerWidget.kt`, make a button wait for the queue to be loaded, 5 seconds at
      most (REQ-5; 002, REQ-24). → T010
      *Done when:* `bin/build` and `bin/lint` exit 0.

### Group 5 — the phone

- [ ] **T012** `[phone]` Note the favorites and playlists there are, install once with `bin/install`, and check, with
      `bin/logcat` running (AC-4, AC-5, AC-6, AC-9). → T003, T011
      1. Favorites and the playlists are the same as before.
      2. **Before playing anything**, close the app and press play on the headphones: nothing sounds, the log has no
         crash and no notification stays.
      3. Pause an album halfway through its third song, swipe the app away, wait until the log shows the service
         gone, and press play on the headphones: the song goes on from there within 5 seconds, and next goes to
         the fourth. Note the songs and the time in the log.
      4. The same, with play on the watch, if it still offers it.
      5. The same, opening the app: the mini player, Now playing and the widget show the song, Now playing its
         position, and nothing sounds. Close the app: the widget still shows it, and its next works.

      *Done when:* the user confirms each check. If the time in 3 is over 5 seconds, stop and record it under Blocked.
- [ ] **T013** `[phone]` Check that it is kept, and that it stays quiet (AC-7; NFR-2, NFR-5). → T012
      1. Play a shuffled album, note the next five songs, restart the phone and open the app: they are the same,
         and shuffle can be turned off. Restart again and press play on the headphones without opening the app.
      2. The same with a radio, going on until it adds songs.
      3. Play for a minute, then Claude ends the process with `bin/adb shell am crash com.dientuki.blaster`:
         on opening, the song is at most 10 seconds behind.
      4. With a song playing, disconnect the headphones and connect them again: nothing sounds.

      *Done when:* the user confirms each check. Headphones that send play by themselves on connecting are
      noted, not fixed.
- [ ] **T014** `[phone]` Check a song out of reach (AC-8). → T012
      With a queue whose current song is on the SD card, paused and the app closed, eject the card from Android's
      settings and press play on the headphones: nothing sounds and the app does not crash. Put the card back and
      press play: that song goes on.
      *Done when:* the user confirms both.
- [x] **T015** `[phone]` Check that the queue survives a wiped library, with a throwaway build that raises the version
      of `LibraryDatabase` by one and is not committed (NFR-1). It takes two scans of some 8 minutes. If 008's
      T013, the same check for playlists, is still open, do both together. → T013, T014
      1. With a queue paused, install it, open the app and let the scan end; close the app and open it again: the
         same queue, song and position are there.
      2. Install the real build again: the same, once more.

      *Done when:* the user confirms the two, and `git status` shows neither the extra schema nor the changed
      version.

### Group 6 — play with Blaster closed (BUG-1)

- [x] **T018** `[app]` Write `PlayButtonReceiver.kt` and declare it in `AndroidManifest.xml` for
      `android.intent.action.MEDIA_BUTTON`, with `exported="false"`, as "The play button with Blaster closed" in `plan.md`
      says: it waits for the last queue, 8 seconds at most, and starts the service only if there is one; otherwise it logs
      why under `BlasterPlayback` (REQ-4, REQ-8, NFR-4, NFR-6). → T009
      *Done when:* `bin/build`, `bin/test` and `bin/lint` exit 0, and the merged release manifest has the same
      `uses-permission` lines as before and one receiver for that action, not exported (AC-11).
- [x] **T019** `[phone]` On Soundwave, after `bin/install`, with the screen on, unlocked and at the home screen (AC-4, AC-9;
      NFR-3). The play is `bin/adb shell input keyevent MEDIA_PLAY`. → T018
      1. Clear its data, open it, close it from recents without playing, wait until `dumpsys media_session` shows no session
         of Blaster, and send play: nothing sounds, the log says that the play was dropped, and a minute later there is no
         crash and no notification.
      2. Add the folder again and let the scan end. Pause an album halfway through its third song, close the app from recents
         and wait for its service to stop. `Last MediaButtonReceiver` in `dumpsys media_session` names
         `PlayButtonReceiver`, not `null`.
      3. Send play: that song goes on from its position within 5 seconds, with its notification, and the app does not open.
         `MEDIA_NEXT` then goes to the fourth. Note the times in the log.
      4. Repeat 3 with a shuffled playlist: the order is the one it had.

      *Done when:* each was seen, in `bin/logcat` and `dumpsys`. If 3 takes over 5 seconds, apply what "Risks" says.
- [x] **T020** `[docs]` Close BUG-1 in `spec.md` and `docs/bugs.md`, with the date. In `docs/pending.md`, leave for the user: AC-4
      and AC-5 with real headphones and the watch; AC-7, play after a restart without opening the app; and NFR-5, connecting
      the headphones with Blaster **closed**, which now could make it play. Update `CLAUDE.md`: `PlayButtonReceiver.kt` in the
      table of files, and the current state. Correct the line of the README that says that play does not bring Blaster
      back. → T019
      *Done when:* they agree with the code, and nothing says that the bug is open.

### Group 7 — closing

- [x] **T016** `[docs]` Update `CLAUDE.md`: `LastQueue.kt` in the table of files, version 3 of the `playlists`
      database and that no older APK can open it, and the current state. Add to `docs/pending.md` what is left
      open here. → T011
      *Done when:* both describe the code as it is.
- [x] **T017** `[docs]` Walk the acceptance criteria in `spec.md`, tick each box seen holding, and set
      `status: Implemented` on `spec.md` and `plan.md` and `status: Done` here. → T003, T012, T013, T014, T015, T016, T020
      *Done when:* every box is ticked, or the open ones are in `docs/pending.md` and the spec stays `Approved`; including AC-11 by a last run of `bin/build`, `bin/test` and `bin/lint` and
      a look at the merged release manifest.

### Group 8 — a key that starts the service (BUG-3)

- [x] **T021** `[app]` Move the wait for the last queue, 8 seconds at most, and its two log lines from `PlayButtonReceiver.kt` to one function in
      `LastQueue.kt` (NFR-6).
      *Done when:* `bin/build`, `bin/test` and `bin/lint` exit 0, and `PlayButtonReceiver` does what it did.
- [x] **T022** `[app]` Override `onStartCommand` in `PlaybackService.kt` as "A key that starts the service (BUG-3)" in `plan.md` says, all six
      points, and let `PlaybackBench.kt` start the service with a key (NFR-4, NFR-7). → T021
      *Done when:* `bin/test` passes `PlaybackKeysTest` for every case that "Tests" of `plan.md` lists for it (AC-13), the other
      playback tests still pass, and `bin/build` and `bin/lint` exit 0.
- [ ] **T023** `[phone]` On Soundwave, step 11 of "Verification" in `plan.md` (AC-12, NFR-3). Then, with music playing, pause, next and play from
      the media notification still work. → T022
      *Done when:* each key was sent and waited for a minute, with no "isn't responding", no notification left, no
      `startForegroundService() did not then call` in the log, and play sounding within 5 seconds.
- [ ] **T024** `[docs]` Close BUG-3 in `spec.md` and `docs/bugs.md`, with the date; update the current state in `CLAUDE.md`; tick NFR-4, NFR-7, AC-12
      and AC-13 if seen holding. The spec stays `Approved` while the checks of T003, T012, T013 and T014 are open in `docs/pending.md`. → T023
      *Done when:* nothing says that the bug is open.

## Blocked

Anything stopped on rather than worked around. Empty is the normal state; a non-empty entry is a
decision waiting for the user.

| Task | What blocked it | Needs |
| :-- | :-- | :-- |

A permission, dependency, component or string that the spec does not list always lands here
(the plan's Surface Freeze): it is never added from inside a task.
