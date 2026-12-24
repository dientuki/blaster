---
title: Player — Implementation Plan
spec_version: 0.4.0
last_updated: 2026-12-24
status: Approved
---

# PLAN: Player (`plan.md`)

## Approach

**The volume is applied to the audio, not to the player.** `TrackGainProcessor` sits in ExoPlayer's
audio chain and multiplies each sample. The alternative, setting `player.volume` when the song
changes, is less code but arrives late: the player announces the change on the main thread while
the new song is already sounding, so a loud song would burst for an instant after a quiet one, or
the reverse (REQ-4). Media3 1.11.2 resets its audio processors at the exact boundary between two songs
and tells them which one starts, also when both have the same format. This was checked in its
compiled classes on 2026-12-24. Media3 has a `GainProcessor` of its own, but it is not told which song
it is processing.

**The gain travels with the song.** `Song` gets its track gain and the address of its audio. The
service puts the gain in the `MediaItem`'s tag, a free field that stays inside the process, and the
processor reads it there. How a gain becomes a volume is one pure function, the part owed a test.

**A failed song is skipped where the error arrives.** ExoPlayer stops at the song that failed, and only
once the one before has sounded to its end. The service moves to the next in play order and
prepares again; with no next one, it stays stopped. The queue only moves forward, so it always ends
(NFR-1). Loading is not retried: Media3 tries three more times over some three seconds, which helps a
network and not a local file.

**No song is `null`.** `app.nowPlaying` holds `NowPlaying?`, and `null` means nothing chosen. The compiler
then points at every place that assumed a song. The made-up opening album and the queue loaded in
advance are deleted. The alternative, an "empty" `NowPlaying`, would let a screen forget the case.

**The skeleton is the same screen without data.** Now playing keeps one layout; the
cover, the texts and the chips accept no value and draw a shape in the space they would take. A
second, separate skeleton screen would drift from the first and make things jump (REQ-40 of `002`).

**The mini player's absence is one state.** `miniPlayerVisible`, derived from `nowPlaying` in the
container, is false with no song and one minute after playback stops (REQ-4 of `002`). It lives
there, not in the screen, so changing screens or leaving the app does not restart the minute. The
minute is measured with the clock that keeps counting while the phone sleeps. Added on 2026-12-24, by
the user's decision after seeing the skeleton on the phone.

**The notice is an event, not a state.** The service offers it to a channel with no memory: if the app
is not on screen, or a notice is already showing, it is dropped. That gives REQ-41 of `002`
without counting or timing anything.

**Reused**: `PlaybackService.kt` with its publisher, `QueuePlayer.kt`, `IconAction`, `Cover`, `TwoLines`,
`PositionBar` and `TransportButtons` of `Components.kt`, `coverBitmap` and `roundedCover` for the
widget's icon, `res/raw/test_clip.opus`, `readOpusTags` in the test.

## New Concepts

| Concept | What it is | Closest equivalent |
| :-- | :-- | :-- |
| `AudioProcessor` | A step that receives the decoded samples and returns them changed | An `AudioWorkletProcessor` |
| `ByteBuffer` of samples | The audio itself: 16-bit numbers in a row | A `DataView` over an `ArrayBuffer` |
| `DefaultRenderersFactory`, overriding one method | Builds ExoPlayer's parts; overridden to add our step | Extending a class to override one factory method |
| `MediaItem` tag | A free value attached to a queue entry | A `data` field on a list item |
| `Player.Listener.onPlayerError` | Called when a song cannot be played | `audio.onerror` |
| `LoadErrorHandlingPolicy` | Says how often a failed load is retried | The `retry` option of a query library |
| `Channel` without capacity, `trySend` | Hands a value over only if someone is waiting for it | An event emitter with no replay |
| Nullable type in a flow, `?.`, `?:` | "No song" checked by the compiler | `NowPlaying \| null`, `?.`, `??` |

`SnackbarHost` and `repeatOnLifecycle` are already used by 005 and 006.

## Files

Kotlin files are in `app/src/main/java/com/dientuki/blaster/`, tests in
`app/src/test/java/com/dientuki/blaster/`.

| File | New / Modified | What changes |
| :-- | :-- | :-- |
| `TrackGain.kt` | New | `volumeFor(trackGainDb)`: gain to volume, never above 1. Pure Kotlin |
| `TrackGainProcessor.kt` | New | The audio step; logs the song, its gain and the volume applied |
| `Library.kt` | Modified | `Song` gains `source` and `trackGainDb`; `openingAlbum` deleted |
| `MockMusic.kt` | Modified | Every song's source, and the five exceptions of REQ-7 |
| `app/src/main/res/raw/not_audio.opus` | New | A few bytes of text, for "Fog". The build already leaves `.opus` uncompressed, which playback from resources needs |
| `PlaybackService.kt` | Modified | Audio step, no retries, skipping, notice, empty start and end, history |
| `BlasterApplication.kt` | Modified | `nowPlaying` starts at `null`; `initialNowPlaying` deleted; the notice channel; `miniPlayerVisible` |
| `Components.kt` | Modified | Shapes for missing data; dimmed, disabled buttons; the position bar taps and drags (REQ-42 of `002`) |
| `BlasterApp.kt` | Modified | The mini player only while `miniPlayerVisible`; the notice, in the `Scaffold`'s own slot |
| `NowPlayingScreen.kt`, `AfterQueue.kt` | Modified | Skeleton; every button can be disabled |
| `AlbumScreen.kt`, `QueueScreen.kt` | Modified | Accept that there is no current song |
| `LockScreenActivity.kt` | Modified | Closes when there is no song |
| `PlayerWidget.kt` | Modified | App icon and inert, dimmed buttons without a song |
| `app/src/main/res/values/strings.xml` | Modified | `player_empty`, `play_song_failed` |
| `TrackGainTest.kt` | New | See Tests |
| `LibraryTest.kt` | Modified | Its songs get a source |
| `CLAUDE.md`, `docs/pending.md` | Modified | New files, current state |

## Steps

1. Write `TrackGain.kt` and `TrackGainTest.kt`. **Provable with `bin/test` alone.**
2. Give `Song` its source and gain, fill them in `MockMusic.kt` with the exceptions of REQ-7, add
   `not_audio.opus`, and make the service play `song.source`. Provable with `bin/test` and
   `bin/build`.
3. Write `TrackGainProcessor.kt` and put it in the player. Provable with `bin/build`; its real check is
   the ear and the log.
4. Skip failed songs in `PlaybackService.kt`: no retries, the log with song and reason, the next one,
   and only songs that really sound entering History. Provable with `bin/build`.
5. **Phone**: volume and failures (AC-1, AC-5, and AC-3 and AC-4 without their notice), before touching
   the screens.
6. Make `nowPlaying` nullable and delete the opening album, in one step because the compiler asks for
   all of it: application, service, screens, lock screen and widget. The skeleton and the dimmed
   buttons are drawn here. Provable with `bin/build` and `bin/lint`.
7. Add the notice: channel, `Scaffold` slot and string. Provable with `bin/build` and `bin/lint`.
8. **Phone**: the remaining criteria.
9. Update `CLAUDE.md` and `docs/pending.md`, and tick the criteria seen holding.

Steps 1 to 4 share only `PlaybackService.kt` and `Library.kt` with the rest of the app. Step 6 edits
`BlasterApp.kt` and `BlasterApplication.kt`, which spec `006` is also changing: its work on them must be
committed first.

## Skills

None: no dependency, plugin or base image is added. The row of Media3 in `VENDORED.md` stands. Of the
vendored skills, `glance-appwidget-updates-and-memory` applies to the widget's update.

## Surface Freeze

- **`media3-effect`, `libopus`, `LoudnessEnhancer`** — nothing beyond lowering samples is needed.
- **`player.volume`** — it stays free for the system's ducking.
- **`play_no_songs`, `play_folder_unavailable` or any reading of the folders** — 007.
- **The album gain** — not read by the player, not added to `Song`.
- **Raising a quiet song, a limiter, a volume setting** — the spec keeps gains above 0 dB at the original
  level.
- **Saving the queue or the history** — out of scope.
- **An animation on the skeleton** — spec `002` asks for still shapes. The animated placeholder of the
  folders means that a count is on its way, and stays apart.
- **A "retry" button or a text naming the failed song** — the log names it.

## Data Model

None.

## Risks

| Risk | How it fails | Mitigation |
| :-- | :-- | :-- |
| Gain applied twice, to the wrong song or with the sign changed | Silent: songs too quiet or a jump at each change | `TrackGainTest` with `r128.opus`; the log line is written by the processor itself, with what it applied; AC-1 |
| The processor gets no song, for example right after a reset | Silent: a song sounds without its gain | It then leaves the level as it is, and the log has no line for that song, which step 5 looks for |
| A format other than 16-bit samples | The step would garble the audio | Media3 converts to 16 bits before our step; it refuses any other format |
| Song failing while the phone is locked | The player is stopped for an instant and Android may drop the service | The next song is prepared in the same call that reports the error; AC-5 |
| Failures that look like playing | Silent: songs nobody heard enter History, or the button blinks | Only a song that is really sounding is remembered; checked in AC-3 |
| Queue screen restored after Android killed the process | There is a screen with no song to draw | It shows its title and no rows |
| Lock screen open when the service stops | A screen over the lock with nothing in it | It closes itself |
| Widget left with working-looking buttons | Silent: taps that do nothing, or a stale song | The service publishes `null` on its way out; if Android kills the process, the next update corrects it, as today |
| Skeleton and data of different height | Things jump when a song starts | Shapes live inside the same text line they replace; AC-6 |
| Two sessions editing the same files (006) | Lost changes | Step 6 waits for 006's changes to be committed |

An incoming call and the headphones go through Media3's audio focus, which is not touched; AC-8
confirms the call. Rotation keeps the state, which lives in the application.

**Known behaviour**: "previous" onto a failed song also goes on with the next one, as REQ-5 says. From
"Last Ferry", previous therefore returns to "Last Ferry".

## Tests

- `app/src/test/java/com/dientuki/blaster/TrackGainTest.kt` — defends against a song played at the wrong
  level with no error anywhere: a sign changed, decibels taken as a factor, a missing gain taken
  as silence. It reads the gain of `r128.opus` through `readOpusTags` (-10.5 dB, about 0.30), and
  checks no gain, 0 dB and +2 dB, all 1.

The processor has no JVM test: its base class belongs to Media3 and which song it is told about depends
on the player. The skipping is the player's behaviour, the skeleton is drawing; all are checked on
the phone.

## Verification

```bash
bin/test
bin/lint
bin/build
bin/install
```

`bin/logcat` runs during every pass on the phone.

| Criterion | How |
| :-- | :-- |
| AC-1 | **Phone** (step 5): play "Dark Lighthouse", then next twice; listen, and read -10.5 dB and +2 dB with their volumes in the log |
| AC-2 | `bin/test` |
| AC-3 | **Phone**: from "Southeaster", next. Skipping and log in step 5, the single notice in step 8; History must not list the two failed songs |
| AC-4 | **Phone**: open "Summer of 98", play "Blue Bicycle" and let it end. Step 5, and the notice in step 8 |
| AC-5 | **Phone** (step 5): play "Southeaster", lock, wait for it to end |
| AC-6 | **Phone** (step 8): clear the app's data only if the folders of 005 can be added again; otherwise force-stop it, which leaves the player just as empty. Compare with the mockup, tap a song and watch that nothing moves; tap the widget's buttons |
| AC-7 | **Phone** (step 8): pause, swipe the app away, open it |
| AC-8 | **Phone** (step 8): receive a call while a song plays |
| AC-9 | The commands above, and the `uses-permission` lines of the merged release manifest |

In step 8, repeat with music playing: swipe the app away, use the widget and the lock screen, and
disconnect the headphones (NFR-2).
