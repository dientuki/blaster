---
title: Visualizer
spec_version: 0.2.1
created_at: 2026-12-26
last_updated: 2026-12-27
status: Approved
---

# SPEC: Visualizer (`spec.md`)

## Context & Goal

The player has a row of bars above the position bar that follows the sound, each with a cap that
stays at its highest point for a moment before falling, as Muliber does. Spec `002` (REQ-63) and the
mockup say where the bars are and what they look like. This spec says where their data comes from, how
they must behave, and what they must never do to playback or to the battery.

It widens the scope of `docs/discovery.md`, by the user's decision on 2026-12-26.

A first version was written before this spec, with the new player, and is committed. It shows the bars
on Now playing, on Blaster's lock screen and behind the playing song of an album. It once stopped every
song from playing, because the step that reads the audio failed on an empty block of sound; that was
fixed, with a test. This spec asks for what that
version lacks: the other lists (REQ-2), any other
failure kept away from playback (NFR-1), and no work while nobody sees the bars (NFR-3).

## Requirements

### Functional Requirements

- [ ] **REQ-1 (Follows the sound)**: The bars must move with what is heard, neither visibly before
      nor after it.
- [ ] **REQ-2 (Where, and paused)**: The bars must be where REQ-63 of spec `002` puts them, and fall
      to nothing in pause as it says. Every visualizer in sight must follow the same sound.

### Non-Functional & Operational Requirements

- [ ] **NFR-1 (Never breaks playback)**: No failure of the visualizer may stop, delay or change
      what sounds. If it fails, the bars stay still and the music goes on.
- [ ] **NFR-2 (No permission)**: It must read only what the app itself plays, without asking to
      record audio.
- [ ] **NFR-3 (Only while seen)**: While no visualizer is in sight, the sound must be neither analysed
      nor drawn: with the screen off, the phone locked without Blaster's lock screen in view, another
      app in front, a screen of Blaster's without bars, or the playing row scrolled out of its list.
      When one comes back into sight, the bars must follow the sound again by themselves, and the
      music must not notice either change.
- [ ] **NFR-4 (Crossfade)**: During a crossfade the bars must follow the incoming song only.
- [ ] **NFR-5 (Gain)**: The bars must reflect the sound after the track gain of spec `010`.

## Android Surface Delta

None: no permission, component, dependency or call above API 30.

## User-Facing Text

None.

## Data Model Changes

None.

## Acceptance Criteria

- [x] **AC-1**: Given a song, when it is played, then it is heard and the bars move on Now playing and
      on Blaster's lock screen.
      *Seen on the emulator with Android 11, 2026-12-30.*
- [x] **AC-2**: Given a song playing, when it is paused, then the bars and their caps fall to nothing;
      when it goes on, they move again.
- [x] **AC-3**: Given a crossfade between two songs, when the change happens, then the music does not
      stop and the bars follow the incoming song.
- [x] **AC-4 (failure)**: `bin/test` passes a test that gives the step that reads the audio an empty
      block of sound and then a full one, and gets the full one back with the same bytes.
- [x] **AC-5 (failure)**: `bin/test` passes a test where the analysis fails on a block of sound, and
      that block still comes out with the same bytes.
- [ ] **AC-6**: Given Now playing, when a song is heard, then the bars do not visibly lead or lag it,
      on the phone's speaker and on Bluetooth.
- [x] **AC-7**: `bin/test` passes a test where no visualizer is in sight: the sound comes out with the
      same bytes and nothing is analysed; once one is in sight, the analysis starts.
- [x] **AC-8**: Given a song playing with the bars in sight, when the user turns the screen off for a
      minute and on again, then the music never stops and the bars move again by themselves.
      *Seen on the emulator with Android 11, 2026-12-30.*
- [x] **AC-9**: Given a song playing, when the user opens Tracks, its album, a playlist with it,
      Favorites with it, and Albums and Artists as lists, then the bars move behind its row, or that of
      its album or artists, and the text reads in both themes, with the colour of the title as REQ-63
      says. In a grid, in the queue and in History there are none.
      *Seen on the emulator with Android 11, 2026-12-30.*

## Out of Scope

- **A switch to turn it off.** Not for now, by the user's decision on 2026-12-26.
- **Following both songs of a crossfade.** Only the incoming one (NFR-4).
- **Other styles of visualizer, or choosing colours.** One design, the one of the mockup.
- **The widget and the notification.** Android gives them no way to animate at this rate.

## Bugs found

Both were found on 2026-12-26, when the user reported that the bars look slow on the phone, the same in Blaster
(`v0.2.0-beta.2`) and in Soundwave. The causes come from reading the code and the bytecode of Media3 1.11.2, and were
then measured on the phone (60 Hz) that day: Soundwave with a temporary log, one song on Now playing, 20 seconds.

| Measured | Per second |
| :-- | :-- |
| Frames drawn | 60 |
| Different positions given by the player | 8, with a wait of up to 0.25 to 0.28 s in every 2 seconds |
| Different blocks of bands shown | 6, of the 20 analysed |

The drawing is not the cause: of 1,203 frames, 2 missed their deadline. The audio buffer was 500 ms, with no underrun.

- **BUG-1** — **Fixed on 2026-12-27. 2026-12-26, REQ-1: the bars move in jumps, because the position they ask for does.** The main cause.
  - Steps: play a song and look at the bars on Now playing.
  - Expected: they move smoothly with the sound. Seen by the user: they look slow.
  - Cause: `heardBy` in `PlaybackService.kt` asks for `currentPosition` on every frame, and gets the same bands until it
    changes. Media3 1.11.2 has dynamic scheduling on by default (`ExoPlayer.Builder`): once the sound is under way, the
    player sleeps for half of the audio already queued, up to half of the buffer, and refreshes the position only when it wakes.
    With the buffer of 500 ms measured, that is a wait of up to about 250 ms. The blocks in between are never shown.
  - Fix, not written yet (point 5 of `plan.md`, T013): between two positions, add the time gone by since the last one changed,
    only while the song sounds and never more than 500 ms, starting again at a seek, a pause or a change of song.
  - Rejected: `setDynamicSchedulingEnabled(false)`. It is one line, but the player would wake about 100 times per second,
    also with the screen off.
- **BUG-2** — **Fixed on 2026-12-27. 2026-12-26, REQ-1: the sound is analysed only 20 times per second, and less than half of it.** With BUG-1 fixed, the
  bars would still rise in steps on a 60 Hz screen.
  - Cause: `SPECTRUM_FRAMES_PER_SECOND` is 20, so a block is about 2,200 samples at 44.1 kHz, and `SpectrumProcessor.kt`
    looks only at the first 1,024. A short beat in the rest never reaches the bars.
  - Fix, not written yet (point 6 of `plan.md`, T014): 60 analyses per second over windows that overlap, so no sound is skipped.
    `SpectrumFeed` keeps 64 blocks, 3.2 seconds today and about one at that rate: it goes to 256, over 4 seconds, to cover
    the audio buffer with room to spare. `spectrumOf` works out every sine and cosine again each time: keep them in a table, to make up for part of the
    extra work on the audio thread. NFR-1 and NFR-3 hold as they are.

They are fixed when the same measure gives at least 50 different blocks per second, with no more late frames than above and no
audio underrun, the user sees the bars move smoothly in Soundwave, and AC-6 holds. How fast the bars fall
(`FALL_PER_SECOND`) is tuned by the user's eye, only after both.

Both fixes are written (2026-12-26) and measured on the phone, in Soundwave, one song on Now playing for 20 seconds:

| Measured | Before the fixes | After |
| :-- | :-- | :-- |
| Different blocks of bands shown per second | 6 | 50 to 58 |
| Audio underruns of the app | 0 | 0 |
| Frames past their deadline, of about 1,260 | 2 to 17, median 10 (11 runs) | 6 to 30, median 13 (11 runs) |

The first figure of late frames, 2 of 1,203, was one run: the build without the fixes, measured again the same day,
gave from 2 to 17. The two ranges overlap; the fixes may add a few late frames, within that noise. The user saw the
bars move well on 2026-12-27, which closes both bugs. AC-6, whether they lead or lag the sound, is still to be checked.
