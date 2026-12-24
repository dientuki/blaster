---
title: Player — Tasks
last_updated: 2026-12-24
status: In Progress
---

# TASKS: Player (`tasks.md`)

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

The code is in `app/src/main/java/com/dientuki/blaster/`. The plan's step 6 is cut in two: first the
shared pieces learn to draw missing data, with nothing using it yet; then the player becomes able to
hold no song, which the compiler asks for everywhere at once. There is no `[build]` task: the build
does not change.

### Group 1 — volume and failures

- [x] **T001** `[app] [P]` Write `TrackGain.kt`, pure Kotlin: `volumeFor(trackGainDb)`, from a gain that
      may be missing to a volume never above 1.
      *Done when:* `bin/test` passes `TrackGainTest` (AC-2), which reads `r128.opus` through
      `readOpusTags` and gets about 0.30 from its -10.5 dB, and gets 1 from no gain, 0 dB and +2 dB.
- [x] **T002** `[app] [P]` Give `Song` its `source` and `trackGainDb` in `Library.kt`; fill them in
      `MockMusic.kt`, with the five exceptions of REQ-7; add `res/raw/not_audio.opus`; make
      `PlaybackService.kt` play `song.source`; adjust `LibraryTest.kt`.
      *Done when:* `bin/test` and `bin/build` exit 0, and only the five songs of REQ-7 differ from the
      demo clip with no gain.
- [x] **T003** `[app]` Write `TrackGainProcessor.kt` and put it in the player's audio chain, with the gain
      in the `MediaItem`'s tag and a log line for each song that starts: its gain and the volume
      applied (REQ-1 to REQ-4, NFR-3). → T001, T002
      *Done when:* `bin/build` and `bin/lint` exit 0, and `grep -rn "player.volume" app/src/main`
      returns nothing. What it sounds like is checked in T005.
- [x] **T004** `[app]` Skip failed songs in `PlaybackService.kt`: no load retries, a log line with the song
      and the reason, the next song in play order, a stop after the last one, and History keeping only
      songs that really sound (REQ-5, NFR-1, NFR-3). → T003
      *Done when:* `bin/build`, `bin/test` and `bin/lint` exit 0. The skipping is checked in T005.
- [ ] **T005** `[phone]` Volume and failures, on one install and with `bin/logcat` running. → T004
      1. **AC-1**: play "Dark Lighthouse" and tap next: "Pier 3" sounds clearly quieter from its first
         instant. Tap next again: "Southeaster" sounds as loud as "Dark Lighthouse". The log shows
         -10.5 dB and +2 dB with the volume applied to each.
      2. **AC-3**, without its notice: from "Southeaster", tap next. "Last Ferry" sounds, the log names
         "Letters to the Port" and "Fog" with their reasons, and History lists neither.
      3. **AC-4**, without its notice: open "Summer of 98", play "Blue Bicycle" and let it end. It is
         heard to its end, playback stops and the app stays open.
      4. **AC-5**: play "Southeaster", lock the phone and wait: "Last Ferry" starts by itself.

      *Done when:* the user confirms the four checks and the log shows a gain line for every song that
      sounded.

### Group 2 — the empty player and the notice

- [x] **T006** `[app]` In `Components.kt`, let the cover, the texts, the position bar and the transport
      buttons accept missing data: still shapes inside the space the data would take, and buttons
      dimmed and disabled (002, REQ-40). → T005
      *Done when:* `bin/build` and `bin/lint` exit 0 with the screens still passing real data.
- [x] **T007** `[app]` Make `nowPlaying` nullable, starting and ending at `null`, and delete `openingAlbum`,
      `initialNowPlaying` and the queue loaded in advance (REQ-6). Draw its absence in the mini player,
      Now playing, After queue, Album, Queue and the widget, with the text `player_empty`; the
      lock screen closes itself. **Starts only when spec 006's changes to `BlasterApp.kt` and
      `BlasterApplication.kt` are committed.** → T006
      *Done when:* `bin/build`, `bin/test` and `bin/lint` exit 0, and
      `grep -rnE "openingAlbum|initialNowPlaying" app/src` returns nothing.
- [x] **T008** `[app]` Show the notice of a failed song: the channel without memory in
      `BlasterApplication.kt`, offered by the service, shown in the `Scaffold` slot of `BlasterApp.kt`
      with the text `play_song_failed` (REQ-5; 002, REQ-41). → T007
      *Done when:* `bin/build`, `bin/test` and `bin/lint` exit 0, and the `uses-permission` lines of the
      merged release manifest are the same as before this feature (AC-9).

- [x] **T012** `[app]` Show the mini player only with music: `miniPlayerVisible` in
      `BlasterApplication.kt`, false with no song and after one minute without playing, and
      `BlasterApp.kt` drawing it only then (002, REQ-4). Asked by the user on 2026-12-24. → T007
      *Done when:* `bin/build`, `bin/test` and `bin/lint` exit 0. What it looks like is checked in T009.
- [x] **T013** `[app]` Let `PositionBar` in `Components.kt` be tapped and dragged to move the song, in
      Player and on the lock screen (002, REQ-42). Asked by the user on 2026-12-24. → T006
      *Done when:* `bin/build`, `bin/test` and `bin/lint` exit 0. What it does is checked in T009.

### Group 3 — verification and docs

- [ ] **T009** `[phone]` The empty player, the notice and what 001 already did, on one install and with
      `bin/logcat` running. The app starts empty by a force-stop; clearing its data would also forget
      the folders of 005, so that is done only if the user agrees to add them again. → T008, T012, T013
      1. **AC-6**: open the app. There is no mini player, and Player shows its skeleton as in the
         mockup; its buttons and the widget's are dimmed and do nothing. Tap a song: its data replaces
         the shapes and nothing else moves.
      2. **AC-3**: from "Southeaster", tap next. A single notice appears for the two failed songs and
         "Last Ferry" sounds.
      3. **AC-4**: play "Blue Bicycle" from its album and let it end. The notice appears, playback stops
         and the app stays open.
      4. **AC-7**: pause a song, swipe the app away and open it: the player is empty.
      5. **AC-8**: receive a call while a song plays: it pauses. Held on 2026-12-24 by the user's
         word that it was already tried (001, AC-12); 010 does not touch how the player yields the sound.
      6. **NFR-2**: with a song playing, swipe the app away: it goes on, and the widget and the lock screen
         control it. Disconnect the headphones: it pauses.
      7. **AC-10**: pause a song and stay in Library for a minute: the mini player goes away. Player
         still shows the song; tap play and go back to Library: the mini player is there. Do it again
         with the phone locked for that minute.
      8. **AC-11**: in Player, tap the position bar and then drag it: the song goes on from there. Pause and
         drag: it stays paused. Drag it on the lock screen, then swipe up: it unlocks.

      *Done when:* the user confirms the eight checks.
- [ ] **T010** `[docs]` Update `CLAUDE.md` (the new files in the layout, current state) and the 010 line of
      `docs/pending.md`. → T009
      *Done when:* `CLAUDE.md` names `TrackGain.kt` and `TrackGainProcessor.kt` and gives the state of
      010, and `docs/pending.md` lists only what is really left of it.
- [ ] **T011** `[docs]` Walk the acceptance criteria in `spec.md`, tick those seen holding, and set
      `status: Implemented` on `spec.md` and `plan.md` and `status: Done` here. → T010
      *Done when:* AC-1 to AC-11 are ticked, or the ones that are not are named in `docs/pending.md` and
      the feature stays open.

## Blocked

Anything stopped on rather than worked around. Empty is the normal state; a non-empty entry is a
decision waiting for the user.

| Task | What blocked it | Needs |
| :-- | :-- | :-- |
| T005 | The four checks held on 2026-12-24, and the crash on "previous" found then is fixed (`PositionBar` in `Components.kt` divided by a length of 0). The log no longer held the gain lines of the songs heard | Those lines, then tick T005; T009 still owes AC-10, AC-11 and NFR-2 |

A permission, dependency, component or string that the spec does not list always lands here
(the plan's Surface Freeze): it is never added from inside a task.
