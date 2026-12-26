---
title: Visualizer — Implementation Plan
spec_version: 0.2.1
last_updated: 2026-12-26
status: Approved
---

# PLAN: Visualizer (`plan.md`)

## Approach

The visualizer exists. `SpectrumProcessor` reads the sound after the gain, `spectrumOf` turns it into 38
bands, `SpectrumFeed` hands them over and the `Visualizer` composable draws them. This plan keeps those four
pieces and changes how they are joined:

1. **The sound goes first (NFR-1).** `SpectrumProcessor` copies the block to its output before looking at it,
   and analyses a read-only view of it. An exception there is caught and logged once, and that player's
   analysis stays off until its next song or seek. The bars fall; the music does not notice.
2. **Bars by position, not by a guess (REQ-1).** Today the bars run a fixed 8 blocks (0.4 s) behind what was
   last written. The real distance depends on the phone's audio buffer and on Bluetooth. Media3 already tells
   the processor, at each flush, which song and position the next sound belongs to, so each block of bands
   is stored with its song and position, and the screen asks for the one at the position the player says is being heard.
   A seek, a song change and a pause then need no code of their own, and `clear`, `HEARD_AFTER` and the count
   of steps go away.
3. **Only while seen (NFR-3).** One count of the visualizers in sight, in the container. A visualizer counts
   while its screen is started and some part of it is inside the window. At zero, `SpectrumProcessor` only
   copies the sound.
4. **The other lists (REQ-2).** `ListRow` learns to draw the bars behind itself, which replaces the `Box` that
   `AlbumScreen` has for it. Each list only says whether a row is the one that sounds.

Points 1 to 3 are on `master` and were in `v0.2.0-beta.2`, where the bars looked slow. Two more fix the bugs that the spec
records under "Bugs found":

5. **The position goes on between two answers (BUG-1).** The player gives a new position only a few times per second. `HeardClock`, pure
   Kotlin, remembers the last one and when it arrived, and adds the time gone by since. It adds nothing while the player does
   not sound, and never more than 500 ms, a little over the longest sleep expected of the player (375 ms).
6. **All the sound, 60 times per second (BUG-2).** The processor keeps the last samples in a window that slides, and analyses it each 1/60 of a
   second. The window is 1,024 samples, doubled until it covers the step, so nothing is skipped at 96 or 192 kHz either. What
   the transform needs and never changes, its sines, cosines and window shape, is worked out once per size.

Both causes were measured on the phone on 2026-12-26: 60 frames drawn per second, but only 8 different positions and 6 different
blocks. The figures are in the spec. The same measure is made again after the fixes.

**Reused**: the four pieces above; `Deck` and `PlaybackService.show`, which already hand over the incoming
song's feed at the start of a crossfade (NFR-4); the order of the processors in `renderers()`, gain first
(NFR-5); `ListRow` and `CoverEntry`, used by every list; `Library.songAt`; the `Local…` values that `BlasterApp`
provides.

**Rejected**:

- *`android.media.audiofx.Visualizer`.* It needs permission to record audio, against NFR-2.
- *Analysing in the drawing code, off the audio thread.* It would still copy the sound all the time, and a
  failure there closes the app instead of being caught beside the music.
- *`Modifier.onVisibilityChanged`*, Compose's own piece for this. There are reports that it seldom says "no
  longer visible" in lazy lists, the very case needed here. `onGloballyPositioned` with `boundsInWindow` is
  older and enough.
- *Tuning the fixed delay by ear.* It would be right for one output and wrong for the other.
- *`setDynamicSchedulingEnabled(false)`* for BUG-1. One line, but the player would wake about 100 times per second, also with the
  screen off.
- *Smoothing the bars between two values* for BUG-1 or BUG-2. It hides the jumps by showing what does not sound.

## New Concepts

- **`StreamMetadata` of an audio processor**: what Media3 says at each flush: the song and the position where
  the next sound starts. Like a chunk of a stream that arrives with its timestamp. `TrackGainProcessor` already
  uses its song; the position is new.
- **`ByteBuffer.asReadOnlyBuffer`**: a view of the same bytes with its own cursor, which cannot write. Like a
  `DataView` over a shared `ArrayBuffer`, but read-only.
- **`AtomicInteger`**: a counter safe to change on one thread and read on another. JavaScript needs none: it
  has a single thread. Here the screen counts and the audio thread reads.
- **`try/finally` in a coroutine**: when the effect is cancelled, `finally` still runs, so the count goes down by
  itself. Like the cleanup function of a `useEffect`.
- **`onGloballyPositioned` and `boundsInWindow`**: tell where a piece ended up on screen, cut by its parents.
  Like `getBoundingClientRect` with what an `IntersectionObserver` knows.
- **Sliding window** (a ring of samples): an array of fixed size where the newest sample takes the place of the oldest. Like keeping the last
  N events in a circular buffer instead of calling `slice` each time.
- **`System.nanoTime`**: a clock that only goes forward, for measuring gaps. Like `performance.now()`.
- **`matchParentSize`** (already in `AlbumScreen`): `position: absolute; inset: 0`, without affecting the
  size of the row.

`repeatOnLifecycle(STARTED)` is already used in `BlasterApp`: an effect that runs only while the screen is shown.

## Files

All in `app/src/main/java/com/dientuki/blaster/` unless a path is given.

| File | New / Modified | What changes |
| :-- | :-- | :-- |
| `Spectrum.kt` | Modified | `HeardClock`; the tables of the transform, by size; 60 analyses per second, and a feed that keeps 256 blocks, over 4 seconds. `SpectrumFeed` stores each block with its song and position and finds the one at a position. `SpectrumWatch`: the count of visualizers in sight. `Peaks` says whether anything is still up |
| `SpectrumProcessor.kt` | Modified | A window that slides, with its size from the sample rate. Copies first, analyses after, inside a `try`; does nothing else with no one watching; takes the position from `StreamMetadata`. The analysis is a parameter, `spectrumOf` by default, so a test can make it fail |
| `Crossfader.kt` | Modified | `Deck` carries the function that gives the bands being heard, in place of the feed |
| `PlaybackService.kt` | Modified | Builds that function from the feed and the player's song and position, carried on by a `HeardClock` per player; passes the watch to the processor; empties `spectrum` when the service ends |
| `BlasterApplication.kt` | Modified | `spectrum` holds that function; `spectrumWatch`, which logs when the analysis starts and stops |
| `Visualizer.kt` | Modified | Counts itself while in sight; takes `playing` from the container; stops asking for frames once paused and fallen |
| `Components.kt` | Modified | `LocalCurrentSong`; `ListRow` gets `sounding` and draws the bars behind itself |
| `BlasterApp.kt` | Modified | Provides `LocalCurrentSong`; `AlbumScreen` loses two parameters |
| `AlbumScreen.kt` | Modified | Uses `sounding`; its `Box` goes away |
| `LibraryScreen.kt` | Modified | `CoverEntry` gets `sounding`, used only as a list; Tracks, Albums, Artists, a genre's tabs and the albums of an artist say it |
| `PlaylistScreen.kt` | Modified | Says it, for playlists and Favorites |
| `PlayerLayout.kt` | Modified | `Visualizer` without its `playing` parameter |
| `app/src/test/java/com/dientuki/blaster/SpectrumTest.kt` | New | The visualizer's tests, taken out of `PlayerScreenTest.kt`, and the new ones |
| `app/src/test/java/com/dientuki/blaster/PlayerScreenTest.kt` | Modified | Loses those tests, and their mention in its header |
| `CLAUDE.md`, `docs/pending.md` | Modified | The visualizer's files, missing from the table, and the state of the feature |

`HistoryScreen.kt`, `QueueScreen.kt`, `HomeScreen.kt`, `MixCards.kt` and the Genres tab are not touched:
`sounding` is `false` unless said.

## Steps

1. `SpectrumTest.kt` with the tests moved. `SpectrumProcessor.kt` copies first and catches the failure.
   **`bin/test`** (AC-4, AC-5)
2. `SpectrumWatch`, and the processor that does nothing with no one watching. **`bin/test`** (AC-7)
3. `SpectrumFeed` by song and position, and the processor that stores them. **`bin/test`**
4. `Crossfader.kt`, `PlaybackService.kt`, `BlasterApplication.kt` and `Visualizer.kt` joined to 2 and 3: the bars
   ask by position and are counted while in sight. **Phone, and a stop point**: the bars on time on the speaker
   and on Bluetooth (AC-6). If they are late or early, stop and come back to this plan
   - Before that check, the two bugs: 4a, measure on the phone as it is (done on 2026-12-26); 4b, `HeardClock`. **`bin/test`**; 4c, the
     window that slides, the tables and the longer feed. **`bin/test`**; 4d, measure again. **Phone**
5. `LocalCurrentSong`, `ListRow` and `AlbumScreen.kt`: the album as before, through the new path. **Phone**
6. `LibraryScreen.kt` and `PlaylistScreen.kt`: the other lists. **Phone** (AC-9)
7. `CLAUDE.md` and `docs/pending.md`; `bin/test`, `bin/lint`, `bin/build`; the full pass. **Phone**

Details that a step must not get wrong:

- **`HeardClock`.** Its zero moves when the position or the song changes, and also when nobody has asked for 100 ms: the bars stop asking in a
  pause, and after it the position is the same as before. It adds time only while `exo.isPlaying`. A new position a little behind the
  estimate is taken as it is. All visualizers of a player share one clock; they ask from the main thread.
- **Where a block sits.** Each analysis is kept for the 1/60 of a second that ends with it, though its window begins before. The
  blocks go on touching each other: `toUs` of one is `fromUs` of the next, also at 44,100 Hz, where the step is 735 samples.
- **The window starts empty** after a flush, and when somebody looks again after nobody did: old sound must not be analysed.
- **The measure is not committed.** Its lines in the log are taken out; the figures go to "Bugs found" in the spec.
- **`FALL_PER_SECOND` stays as it is.** It is tuned by the user's eye, after both.
- **Which row sounds.** `BlasterApp` looks the current song up again with `Library.songAt(path)`, so a song
  re-tagged after the queue was made still finds its album and artists; with no match, the queue's own song.
  Songs match by `path`, also in a playlist with greyed songs; albums by `albumId`; artists by any of `Song.artists`.
- **The row keeps its shape.** `ListRow` always has the outer `Box`, with or without bars. If the `Box` came and
  went, a sheet opened from that row would close when the song changes. The modifier that drags a row goes on
  the `Box`, so the bars are above its background.
- **`title` keeps its colour.** `highlighted` stays as it is: yellow only in the album and the queue.

## Skills

**None.** The feature adds no dependency.

## Surface Freeze

- **`RECORD_AUDIO`**: every Android example of a visualizer asks for it. Not needed: the app reads its own sound.
- **A dependency for the Fourier transform or the drawing**: `Spectrum.kt` and `Canvas` do both.
- **A switch in Settings**: out of scope, by the user's decision.
- **Strings**: none. A failure of the visualizer is told in the log, never on screen.
- **The yellow title in the other lists**: REQ-63 of spec `002` says no.
- **Bars in grids, Genres, the queue, History or Home**: REQ-63 says none.
- **Mixing both songs of a crossfade**: NFR-4 says the incoming one.

## Data Model

**None.**

## Risks

| Risk | How it fails | Mitigation |
| :-- | :-- | :-- |
| The count never goes back to zero | Silent: the sound is analysed for ever, with the screen off, and the battery pays | It goes down in a `finally`; the log says when the analysis starts and stops, and AC-8 reads it |
| The count stays at zero with bars in sight | Silent: still bars | The same log; AC-1 and AC-9 |
| A lazy list composes a row before it is in sight, or keeps it after | Silent: analysis with nothing in view | It counts by where the row is in the window, not by being composed; scrolling it out is part of the pass |
| The position given to a block does not match the player's | Silent: still bars, or out of time | In Media3 1.11.2 both are positions within the song (its bytecode was read). `SpectrumTest` covers the lookup, and step 4 is a stop point |
| Android does not tell the full delay of some Bluetooth device | The bars lead the sound | It is the clock Media3 itself uses. What is left, if anything, is seen in AC-6 and told to the user |
| The analysis reads the block and moves its cursor | Silence, as in the first version | The copy is made first, and the analysis has its own read-only view; AC-4 and AC-5 compare the bytes |
| The analysis takes too long and starves the audio | Clicks, or cuts | 60 short transforms per second, with their tables worked out once, only while in sight, against a buffer of a quarter of a second or more. The log is looked at for underruns |
| `HeardClock` runs ahead: after a pause, a stall or a seek | Silent: the bars lead the sound for a moment | The rules above, each with a test; the limit of 500 ms |
| The feed is shorter than the sound already queued | Silent: still bars, or bars that come and go, on Bluetooth above all | 256 blocks, over 4 seconds, against a buffer of 750 ms at most; AC-6 on Bluetooth |
| The screen asks a player that was released | Stale bars, or the service kept in memory | `spectrum` is emptied when the service ends |
| `BlasterApp` redraws every row at each change of state | Stutter with thousands of songs | `LocalCurrentSong` holds only the song, and only the rows in sight read it |

Rotation makes the screen again and the visualizer counts itself again; it starts from the floor. A removed SD
card or a call pauses, and the bars fall as in any pause. The process killed in the background has no visualizer in sight.

## Tests

`SpectrumTest.kt` defends against a visualizer that silences or alters the music, that works with nobody looking, or
that shows the bands of another moment, with no error anywhere:

- Moved: silence moves no band; a higher tone moves a band further right; a cap stays up after its bar falls.
- An empty block and then a full one: the full one comes out with the same bytes (AC-4). Today's test compares
  only the size.
- An analysis that throws: the block comes out with the same bytes, also the next one, and it is not tried again
  until a flush (AC-5).
- With no one watching: same bytes, and the analysis is never called; once someone watches, it is (AC-7).
- The clock: between two equal positions it goes on with the time; not past 500 ms; not while nothing sounds; it starts again at a new
  position, forwards or backwards, at another song, and after 100 ms with nobody asking.
- The window: a short beat raises the bars wherever it falls in the sound, at 44,100, 48,000 and 96,000 Hz; one second gives 60 blocks,
  each beginning where the one before ends; after a flush nothing of the sound before is analysed.
- The tables give the bands of the direct calculation, for 1,024 and 2,048 samples. The tests of tones stay as they are.
- The feed: gives the block at a position; none for another song, before the first block or past the last; after a
  seek back, the new one.

No fixture is loaded: the feature reads no tag. The count while in sight and the drawing need Android and are
checked on the phone.

## Verification

```bash
bin/test
bin/lint
bin/build
bin/install
bin/logcat
```

`bin/test` covers AC-4, AC-5 and AC-7. The manifest, `gradle/libs.versions.toml`, `strings.xml` and `app/schemas/`
must show no change.

On the phone:

0. After the two fixes, as it was done before them, with one song on Now playing for 20 seconds: how many different positions, and how many different blocks, are shown per second,
   with a line in the log that is not committed; and the late frames, with `bin/adb shell dumpsys gfxinfo com.dientuki.blaster.dev`. At
   least 50 blocks per second, against 6 before; no more late frames than the 2 of 1,203 before; and no underrun. That the bars look smooth is for the user's eye.
1. Play a song: it is heard, and the bars move on Now playing; lock the phone and turn the screen on: they move
   on Blaster's lock screen too (AC-1).
2. Pause: bars and caps fall to nothing. Play: they move again (AC-2). The same after moving the position.
3. A song with clear beats, on the speaker and then on Bluetooth: the bars neither lead nor lag (AC-6).
4. Crossfade on, two songs of different albums: the music does not stop, and the bars go to the incoming one as
   its title appears (AC-3).
5. Screen off for a minute and on again: the music never stops and the bars come back. In the log, the
   analysis stops and starts once each (AC-8). The same going to another app, to Settings, and scrolling the playing row
   out of Tracks and back.
6. The song in Tracks, its album, a playlist and Favorites; Albums and Artists as lists, with a song by two
   artists; a genre's three tabs; the albums of an artist. In both themes the text reads, and only the album has
   its title yellow. None in a grid, Genres, the queue, History and Home (AC-9).
7. With a song's sheet open from Tracks, let the song change: the sheet stays. Drag the playing row in a playlist.
