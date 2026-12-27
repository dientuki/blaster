---
title: Visualizer — Tasks
last_updated: 2026-12-26
status: In Progress
---

# TASKS: Visualizer (`tasks.md`)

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

### Group 1 — the step that reads the sound, on the JVM

- [x] **T001** `[app]` Move the visualizer's tests out of `PlayerScreenTest.kt` into a new `SpectrumTest.kt`, and
      give each file the header that fits it. In `SpectrumProcessor.kt`, copy the block to the output first and analyse a read-only view of it
      after; catch a failure of the analysis, log it once and leave the analysis off until the next flush. The
      analysis is a parameter, `spectrumOf` by default (NFR-1).
      *Done when:* `bin/test` passes `SpectrumTest` for an empty block followed by a full one, which comes out with the
      same bytes (AC-4), and for an analysis that throws: that block and the next one come out with the same bytes,
      and it is called again only after a flush (AC-5).
- [x] **T002** `[app]` In `Spectrum.kt`, write `SpectrumWatch`, the count of visualizers in sight, which goes down in a
      `finally`; make `SpectrumProcessor.kt` only copy the sound while nobody watches. Until T004 the service passes
      it a watch that is always on (NFR-3). → T001
      *Done when:* `bin/test` passes `SpectrumTest` with nobody watching, where the bytes are the same and the analysis is
      never called, and with somebody, where it is (AC-7).
- [x] **T003** `[app]` In `Spectrum.kt`, make `SpectrumFeed` keep each block of bands with its song and position, and find
      the one at a position; `SpectrumProcessor.kt` takes both from `StreamMetadata`. The old way of reading the feed
      stays until T004, so the app builds (REQ-1). → T002
      *Done when:* `bin/test` passes `SpectrumTest` for: the block at a position; none for another song, before the first
      block or past the last; the new block after a seek back; and a position that follows the sample rate.

### Group 2 — joined to the player and the screen

- [x] **T004** `[app]` Make the bars ask by position: `Deck` in `Crossfader.kt` carries the function that gives the bands
      being heard, built in `PlaybackService.kt` from the feed and the player's song and position, and held by
      `spectrum` in `BlasterApplication.kt`, which is emptied when the service ends. `Visualizer.kt` uses it, takes
      `playing` from the container, and stops asking for frames once paused and fallen. `next`, `clear` and
      `HEARD_AFTER` go away (REQ-1, REQ-2, NFR-4, NFR-5). → T003
      *Done when:* `bin/build`, `bin/test` and `bin/lint` exit 0, and `grep -rn "HEARD_AFTER" app/src` returns nothing.
- [x] **T005** `[app]` Count a visualizer only while its screen is started and part of it is inside the window, in
      `Visualizer.kt`; hold the one `SpectrumWatch` in `BlasterApplication.kt`, with a log line when the analysis
      starts and one when it stops, and pass it to the processor of both players (NFR-3). → T004
      *Done when:* `bin/build`, `bin/test` and `bin/lint` exit 0.

### Group 3 — the bars that look slow (BUG-1 and BUG-2)

Added on 2026-12-26, after `v0.2.0-beta.2`. The measure before the fixes is done: its figures are in the spec, under
"Bugs found".

- [x] **T013** `[app]` In `Spectrum.kt`, write `HeardClock`, pure Kotlin: the last position of a song, plus the time gone by since
      it arrived. It adds nothing while nothing sounds, never more than 500 ms, and starts again at a new position,
      at another song and after 100 ms with nobody asking. In `PlaybackService.kt`, `heardBy` asks the feed through
      one clock per player (BUG-1, REQ-1). → T005
      *Done when:* `bin/test` passes `SpectrumTest` for each of those rules, with a new position forwards and backwards;
      and `bin/build` and `bin/lint` exit 0.
- [x] **T014** `[app]` In `SpectrumProcessor.kt`, keep the last samples in a window that slides and analyse it 60 times per
      second; the window is 1,024 samples, doubled until it covers the step, and starts empty after a flush and when
      somebody looks again. In `Spectrum.kt`, work out the sines, the cosines and the window shape once per size, and
      keep 256 blocks in `SpectrumFeed` (BUG-2, REQ-1, NFR-1, NFR-3). → T013
      *Done when:* `bin/test` passes `SpectrumTest` for: a short beat that raises the bars wherever it falls, at 44,100,
      48,000 and 96,000 Hz; 60 blocks in one second, each beginning where the one before ends; nothing of the sound
      before a flush analysed after it; and the tables, which give the bands of the direct calculation for 1,024 and
      2,048 samples. The tests of T001 to T003 still pass, with only the figures that depend on the rate of
      analysis changed, and `bin/build` and `bin/lint` exit 0.
- [ ] **T015** `[phone]` Measure again in Soundwave as before: one song on Now playing for 20 seconds, with a temporary line
      in the log, never committed, and `dumpsys gfxinfo`. Claude measures over `adb`; then the user looks at the bars in
      Soundwave, installed again without that line, beside Blaster. → T014
      *Done when:* there are at least 50 different blocks per second (6 before), no more late frames than before (2 of
      1,203) and no audio underrun; the figures are in the spec, under "Bugs found"; and the user says that the bars
      move smoothly. That last part, and tuning `FALL_PER_SECOND` if the fall looks wrong, are for the user's eye: under
      `/implement-batch` they go to `docs/pending.md`, both bugs stay Open until then, and T006 goes on.

### Group 4 — first install, and the stop point

- [ ] **T006** `[phone]` Install with `bin/install` and check, with `bin/logcat` running, that the base holds. → T015
      1. Play a song: it is heard, and the bars move on Now playing. Lock the phone and turn the screen on: they
         move on Blaster's lock screen (AC-1).
      2. Pause: bars and caps fall to nothing. Play, and move the position: they move again (AC-2).
      3. A song with clear beats, on the phone's speaker and then on Bluetooth: the bars neither lead nor lag
         (AC-6).
      4. Crossfade on, two songs of different albums: the music does not stop, and the bars follow the second one
         from when its title appears (AC-3).
      5. Screen off for a minute and on again: the music never stops and the bars come back by themselves, within
         about a second (AC-8). The same going to Settings and to another app, and back.

      *Done when:* the user confirms each check, and Claude finds in the log that the analysis stops and starts each
      time in 5, with no audio underrun. **If 3 fails, stop and record it under Blocked**: it goes back to the
      plan, and it is not patched with a fixed delay.

### Group 5 — the other lists

- [x] **T007** `[app]` In `Components.kt`, add `LocalCurrentSong`, and `sounding` to `ListRow`, which draws the bars behind
      itself in a `Box` that is always there and takes the row's modifier. `BlasterApp.kt` provides the song, looked up
      again by its path. `AlbumScreen.kt` uses both and loses its own `Box` and two parameters (REQ-2). → T006
      *Done when:* `bin/build`, `bin/test` and `bin/lint` exit 0, and `Visualizer(` is called only from `PlayerLayout.kt`
      and `Components.kt`.
- [x] **T008** `[app] [P]` In `LibraryScreen.kt`, say which row sounds: the song in Tracks, its album in every list of
      albums and each of its artists in every list of artists, also in a genre and in the albums of an artist.
      `CoverEntry` passes it on only as a list; its title keeps its colour (REQ-2). → T007
      *Done when:* `bin/build`, `bin/test` and `bin/lint` exit 0, and `HistoryScreen.kt`, `QueueScreen.kt`,
      `HomeScreen.kt` and `MixCards.kt` have no change.
- [x] **T009** `[app] [P]` In `PlaylistScreen.kt`, say which row sounds, by its path, for playlists and Favorites
      (REQ-2). → T007
      *Done when:* `bin/build`, `bin/test` and `bin/lint` exit 0.
- [ ] **T010** `[phone]` Install once and check the lists. → T008, T009
      1. With a song by two artists playing, the bars move behind its row in Tracks, its album, a playlist and
         Favorites; behind its album in Albums and in the albums of an artist, as lists; behind both artists in
         Artists as a list; and in the three tabs of a genre (AC-9).
      2. The text reads in the dark and the light theme, and the title is yellow only in the album (AC-9).
      3. No bars in a grid, Genres, the queue, History or Home (AC-9).
      4. Scroll the playing row out of Tracks and back: the bars come back.
      5. With the sheet of the playing song open in Tracks, let the song change: the sheet stays. In a playlist,
         drag the playing row: it moves as before.
      6. Repeat 1 and 2 of T006, quickly.

      *Done when:* the user confirms each check, and Claude finds in the log that the analysis stops and starts in 4.

### Group 6 — closing

- [x] **T011** `[docs]` Update `CLAUDE.md`: `Spectrum.kt`, `SpectrumProcessor.kt` and `Visualizer.kt`, missing from the table
      of files, and the current state. Add to `docs/pending.md` what is left open here. → T010
      *Done when:* both describe the code as it is.
- [ ] **T012** `[docs]` Walk the acceptance criteria in `spec.md`, tick each box seen holding, set `status: Implemented` on
      `spec.md` and `plan.md` and `status: Done` here. Tick REQ-63 in spec `002`. Mark BUG-1 and
      BUG-2 as Fixed, with the date, in `docs/bugs.md` and in the spec. → T006, T010, T011
      *Done when:* every box is ticked, with a last run of `bin/build`, `bin/test` and `bin/lint` for AC-4, AC-5 and
      AC-7, and `git status` shows no change in the manifest, `gradle/libs.versions.toml`, `strings.xml` or
      `app/schemas/`.

## Check of 2026-12-26

On Soundwave, over Wi-Fi. T006, T010, T012 and T015 stay open for what is in `docs/pending.md`.

- T015: the figures are in the spec, under "Bugs found". What is left is the user's eye.
- T006: steps 2 and 4 hold, step 1 on Now playing and step 5 for Settings and another app. Left: the lock screen,
  Bluetooth and the screen off.
- T010: holds in the light theme, the dark one is left. A song by two artists showed bars behind both; dragging the
  playing row and the sheet kept across a change of song hold.
- Scrolling the playing row out of Tracks stopped the analysis in 12 of 12 measured tries. Twice before, the log showed no
  stop, once after closing the song's sheet; it could not be reproduced.

## Blocked

Anything stopped on rather than worked around. Empty is the normal state; a non-empty entry is a
decision waiting for the user.

| Task | What blocked it | Needs |
| :-- | :-- | :-- |

A permission, dependency, component or string that the spec does not list always lands here
(the plan's Surface Freeze): it is never added from inside a task.
