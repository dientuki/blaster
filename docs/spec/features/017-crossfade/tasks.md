---
title: Crossfade — Tasks
last_updated: 2026-12-25
status: In Progress
---

# TASKS: Crossfade (`tasks.md`)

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

The code is in `app/src/main/java/com/dientuki/blaster/`, the tests in
`app/src/test/java/com/dientuki/blaster/`. No fixture is needed: the feature reads no tag. No task is `[build]`:
neither the image, nor Gradle, nor a dependency changes.

### Group 1 — the rules, in pure Kotlin

- [x] **T001** `[app]` In a new `Crossfade.kt`, write the choices, the rule (how long a crossfade lasts, or why there
      is none) and the two volumes at a point of it (REQ-5, REQ-6, REQ-10, REQ-11).
      *Done when:* `bin/test` passes `CrossfadeTest` (AC-13) for: off; a mixed queue; an album in order; an album
      shuffled; two songs of an album in a playlist; a song of another album added to an album's queue, into it,
      out of it and between two of them; a song shorter than twice the duration and one of unknown length, each
      as the outgoing and as the incoming one; a position moved near the end; the last song; and the volumes at
      both ends and in the middle, where the power adds up to 1.
- [x] **T002** `[app] [P]` In `LastQueue.kt`, add `QueueKind.Album`, with its origin saved and brought back as that of an
      album radio, and the album in `RestoredQueue` (REQ-6).
      *Done when:* `bin/test` passes `LastQueueTest` (AC-13) for an album queue that comes back as that album, plain
      and shuffled, through a library whose ids have changed; one whose origin is gone, which comes back as
      ordinary; and ordinary, playlist and radio queues, as before. `git status` shows no change in
      `app/schemas/` after `bin/build`.

### Group 2 — the choices and the album mark

- [x] **T003** `[app]` Write `CrossfadeSetting.kt` over `Context.settings`: off, 6 seconds and albums left out at first; and
      hold it in `BlasterApplication` (REQ-1 to REQ-4). → T001
      *Done when:* `bin/build` and `bin/lint` exit 0.
- [x] **T004** `[app]` In `SettingsScreen.kt`, draw the three controls of 002, REQ-59, with its four strings in
      `strings.xml` and `ic_crossfade.xml` from the mockup. → T003
      *Done when:* `bin/build` and `bin/lint` exit 0, and `strings.xml` gains only those four strings.
- [x] **T005** `[app]` Mark the queue of an album: in `MediaConnection.kt`, `playQueue` takes a `QueueKind` instead of
      `fromPlaylist`; `BlasterApp.kt`, `LibraryScreen.kt` and `CollectionOptions.kt` tell playing an album (Play,
      shuffle and a song in its detail, Play in its options) from playing other songs; `QueuePlayer.kt` and
      `PlaybackService.kt` put the mark back and save it (REQ-6). → T002
      *Done when:* `bin/build`, `bin/test` and `bin/lint` exit 0, and Play in the options of an artist, whose songs
      may be of several albums, still makes an ordinary queue.

### Group 3 — the two players

- [x] **T006** `[app]` In `PlaybackService.kt`, build a player and its listeners in one function; make the listeners act
      only for the active player and ignore events that only change the volume; turn refreshing the state and
      going on with a radio into functions that a swap can call. Still one player: nothing changes for the
      user (REQ-8). → T005
      *Done when:* `bin/build`, `bin/test` and `bin/lint` exit 0.
- [x] **T007** `[app]` Write `Crossfader.kt` and join it to the service: load the next song in the resting player, throw
      that copy away when the queue, its order, its mark or the choices change, start it, hand over the audio
      focus, swap with `MediaSession.setPlayer`, cross the volumes and rest. One log line per crossfade, with both
      songs and how long it lasts, and one per transition without it, with the reason (REQ-5, REQ-8, REQ-9,
      NFR-1, NFR-7, NFR-8). → T001, T003, T006
      *Done when:* `bin/build`, `bin/test` and `bin/lint` exit 0; with the crossfade off no second player is created;
      and the merged release manifest has the same `uses-permission` lines as before.
- [x] **T008** `[app]` End a crossfade by one single rule when anything disturbs the active player: pause, loss of the
      sound, headphones, next, previous, a moved position, another queue or a failure. A next song that does not
      load leaves the current one alone, and failures of the outgoing player are only logged (REQ-7, NFR-3,
      NFR-4). → T007
      *Done when:* `bin/build`, `bin/test` and `bin/lint` exit 0.

### Group 4 — first install, and the stop point

- [x] **T009** `[phone]` Install with `bin/install` and check, with `bin/logcat` running, that the base holds. → T004, T008
      1. **Before touching anything**, open Settings: Crossfade off, 6 s dimmed, "Off for albums" on and dimmed. Play
         two songs: they follow each other as always (AC-1).
      2. Still off: next, shuffle, a radio and the widget work as before.
      3. Set 8 s and turn it on. Put two songs of different albums in the queue, one with a strong gain, and move the
         first near 15 seconds from its end. The second starts, both are heard, and the first fades out, with no
         stumble, dip or jump. As it starts, Now playing, the mini player, the queue, the notification, the lock
         screen, the widget and History show the second (AC-2).
      4. The notification neither flickers nor disappears, and the music does not pause.
      5. The same from Tracks, with the whole library as the queue: no stutter.

      Checked by the user on 2026-12-25; the notification was not observed (the screen stays dark when locked) and
      the user accepted it. It is looked at again in T012.

      *Done when:* the user confirms each check, and the log has the crossfade and the gain of both songs. **If 3, 4
      or 5 fails, stop and record it under Blocked**: it goes back to the plan, and it is not patched.

### Group 5 — what can go wrong

- [x] **T010** `[app]` In `PlaybackService.kt`, make an ejected card release the files of both players, also of the one that
      has only loaded its song: with only the outgoing song on it, the incoming one goes on; with the incoming
      one, playback pauses on it (NFR-5). → T009
      *Done when:* `bin/build`, `bin/test` and `bin/lint` exit 0.
- [ ] **T011** `[phone]` Install once and check the choices and the albums. → T010
      1. Play on an album, from its detail and from its options: no overlap. With shuffle on, overlap; off again,
         none. With "Off for albums" off, overlap (AC-3).
      2. With the album playing and "Off for albums" on, close the app, restart the phone and go on: no overlap (AC-4).
      3. In Settings, the three choices are as they were left. Turn the crossfade off and on: the seconds stay (AC-7).
      4. Two songs of one album together in Favorites: they overlap (AC-5).
      5. Add a song of another album to an album's queue: it overlaps on both sides.

      *Done when:* the user confirms each check.
- [ ] **T012** `[phone]` Check the interruptions, in the same install. → T010
      1. Next in the middle of a song, and next, previous and choosing another song during a crossfade: what sounds
         stops at once and the new one starts at its level (AC-6).
      2. During a crossfade, pause and play; then a call; then unplug the headphones; then music from another app:
         both songs stop, and only the incoming one goes on (AC-8). Moving the position stops the outgoing one.
      3. During a crossfade, the buttons of the notification, the lock screen, the widget, the headphones and the
         watch work.
      4. The last song of a queue is heard to its end, at its level, and playback stops (AC-11).

      *Done when:* the user confirms each check.
- [ ] **T013** `[phone]` Check the failures, in the same install. The user chooses the folder for a damaged file made for this
      test; only that file is deleted afterwards (Article II). → T010
      1. With the damaged file as the next song, the current one is heard whole, the notice appears and the song after
         it plays (AC-9).
      2. With one song on the SD card and the next on internal storage, eject the card from Android's settings during
         the crossfade; then the other way round; then a few seconds before a crossfade is due. The app does not
         crash, and it goes on or pauses as NFR-5 says (AC-10).
      3. With the next song on the ejected card, the current one is heard whole and playback pauses with its notice.

      Left for later at the user's wish. On 2026-12-25 a damaged next song was skipped, but the two songs counted
      as one album, so the crossfade path was not reached: repeat check 1 after a song of another album, and see
      that the current one is heard whole and the notice appears.

      *Done when:* the user confirms each check.
- [ ] **T014** `[phone]` Check a long queue, in the same install. → T010
      1. A queue that mixes Opus, MP3, FLAC and M4A, with several songs of each, with Blaster closed from recents
         and the phone locked for 20 minutes: the music never stops (AC-12).
      2. A radio that goes beyond its first group: it goes on adding songs.

      *Done when:* the user confirms both, and Claude finds in the log a crossfade at every transition, with the
      gain of each song, and the songs the radio added.

### Group 6 — closing

- [x] **T015** `[docs]` Update `CLAUDE.md`: the three new files in the table, that no APK older than this feature may be
      installed over it, and the current state. Add to `docs/pending.md` what is left open here. → T010
      *Done when:* both describe the code as it is.
- [ ] **T016** `[docs]` Walk the acceptance criteria in `spec.md`, tick each box seen holding, set `status: Implemented` on
      `spec.md` and `plan.md` and `status: Done` here. → T009, T011, T012, T013,
      T014, T015
      *Done when:* every box is ticked, including AC-13 by a last run of `bin/build`, `bin/test` and `bin/lint`.

## Blocked

Anything stopped on rather than worked around. Empty is the normal state; a non-empty entry is a
decision waiting for the user.

| Task | What blocked it | Needs |
| :-- | :-- | :-- |

A permission, dependency, component or string that the spec does not list always lands here
(the plan's Surface Freeze): it is never added from inside a task.
