---
title: Loudness Measurement — Implementation Plan
spec_version: 0.5.0
last_updated: 2026-12-29
status: Approved
---

# PLAN: Loudness Measurement (`plan.md`)

## Approach

One meter, two sources of sound, one place where results are saved, and one place where they are read.

**The meter** (`Loudness.kt`) is pure Kotlin: samples go in, and out come the loudness by EBU R128 (the K filter, blocks of
400 ms every 100 ms, the gates at -70 LUFS and at -10 LU) and a histogram of its blocks in steps of 0.1 LU. The gain is
`-23 - loudness`. The loudness of an album is not the average of its songs: the gates run again over the blocks of all
of them. Adding up the histograms does that without decoding anything twice.

**In the background**, a `CoroutineWorker` that WorkManager runs every 15 minutes while the phone charges, the shortest interval
there is. It looks whether the phone is locked and plugged in; if not, it ends until the next turn. If so, it decodes one song
after another with Android's `MediaExtractor` and `MediaCodec`, those of one album together, asking both questions again once a
second (NFR-2). Android 11 ends any such work after 10 minutes, so it stops by itself after 9 and asks WorkManager to
retry, which starts it again some seconds or minutes later.

**While listening**, a new audio step, `LoudnessProcessor`, goes first in the chain of each player, before `TrackGainProcessor`. There the sound
is still that of the file: the levelling comes after it, the crossfade and the fades are the volume of the player, applied
after every step, and each player of a crossfade has its own chain. Any jump discards what it had; when Media3 tells it that the song's sound
has ended, it hands over what it counted, and the store keeps it only if it lasts as long as the song, less at most one second. The position
Media3 announces is not used: seen on the phone, a song that follows one of another sample rate is announced as starting at the length of the one
before, not at 0.

**Saving** (`LoudnessStore.kt`): both sources end in the same `save`, which first checks that the file is not cut short, then writes the row
only if the song's file is still the one that was measured, and computes the album gain if that was its last song.

**Using it**: `gainOf` stays the one place that chooses a gain. It gets the measured gains as a second source, after those of the file. They are
kept in memory, by song and by album, and read as each song starts. They are not put in `Song`: a queue holds copies of its
songs, so a long queue would keep playing the old level (REQ-10), and each song measured would rebuild the whole `Library`.

**Reused**: `FolderFiles.open`, `LibraryFolders.connected` and `isConnected`; `gainOf`, `volumeFor` and `TrackGainProcessor`; `AlbumInOrder`, `renderers()` and
`deck()` of `PlaybackService.kt`; the shape of `SpectrumProcessor` (it copies the sound and a failure of its own never stops the music);
the duration readers and the page search in `tags/`; `LibraryDao.save` for discarding; `check_release_code` in `bin/lib.sh`.

**Rejected**:

- *A silent `ExoPlayer` for the background.* It would share the player's readers, but it renders in turns of 10 ms, needs a whole `AudioSink` of
  our own, and its speed would decide how many nights the library takes.
- *Media3's `MediaExtractorCompat`.* It is no longer in `media3-exoplayer` 1.11.2, which the app has; it would be one more dependency.
- *WorkManager's "device idle" condition for "locked".* Android calls a phone idle long after it is locked, which breaks NFR-1, and
  playing music may delay it further (REQ-4).
- *A foreground service.* It needs a notification (REQ-7).
- *Columns in `track`*, as the spec first said. See "Data Model".

## New Concepts

- **WorkManager, `CoroutineWorker`**: work that Android runs by itself, with the app closed and after a restart. Like a cron job
  whose handler is an `async` function that returns `success` or `retry`.
- **`Constraints`**: conditions Android itself checks before running it, here "charging". Like an `if:` in a GitHub Actions job.
- **`PeriodicWorkRequest` with a unique name and `KEEP`**: registering the same job on each start does not duplicate it. Like
  `INSERT … ON CONFLICT DO NOTHING`.
- **`MediaExtractor`**: opens a music file and hands over its compressed packets one by one. Like an async iterator over a file.
- **`MediaCodec`**: Android's decoder. It lends numbered buffers: one is filled with a packet, another comes back with sound, and each must be
  returned. Like a `TransformStream` whose chunks are borrowed.
- **PCM**: sound already decoded, 48,000 (or 44,100) numbers per second and channel.
- **Biquad filter**: a formula that turns each sample into another using the two before it. Like a `reduce` that carries four numbers.
- **`ByteArray` column (a BLOB)**: raw bytes in Room. Like `Bytes` in Prisma.
- **`KeyguardManager.isKeyguardLocked`**: whether the lock screen is on. `LockScreenActivity.kt` already asks it.
- **A thread with background priority**: Android gives it the processor only when the others leave room. Like
  `requestIdleCallback`, for a whole thread.

## Files

In `app/src/main/java/com/dientuki/blaster/` unless a path is given.

| File | New / Modified | What changes |
| :-- | :-- | :-- |
| `Loudness.kt` | New | The meter, the histogram and its bytes, the gain of a song and of an album. Pure Kotlin |
| `LoudnessStore.kt` | New | `MeasuredGains` in memory, what is pending, `save`, and the albums |
| `LoudnessProcessor.kt` | New | The audio step that measures what is heard whole |
| `LoudnessWorker.kt` | New | The worker, its schedule, and the decoding of a file |
| `LibraryDatabase.kt` | Modified | Two tables and their queries; `save` discards what was measured; version 4 |
| `tags/SongFormat.kt`, `tags/OpusDuration.kt`, `tags/MpegFrames.kt` | Modified | `isCut`: whether a file holds less sound than it declares |
| `TrackGain.kt`, `TrackGainProcessor.kt` | Modified | `gainOf` also looks at the measured gains; the log says which one was used |
| `PlaybackService.kt` | Modified | `renderers()` adds the new step; bringing the last queue back waits for the gains to be read |
| `BlasterApplication.kt` | Modified | Builds `LoudnessStore` and schedules the work, in an `open` function that `BenchApplication` replaces |
| `gradle/libs.versions.toml`, `app/build.gradle.kts` | Modified | `androidx.work:work-runtime-ktx` 2.7.1 |
| `bin/lib.sh` | Modified | `check_release_code` also looks for the worker, whose constructor has parameters |
| `app/schemas/…LibraryDatabase/4.json` | New | Exported by Room |
| `app/src/test/java/com/dientuki/blaster/` | New / Modified | See "Tests"; `PlaybackBench.kt` turns the schedule off |
| `.claude/skills/VENDORED.md` | Modified | The row of WorkManager |
| `CLAUDE.md`, `docs/pending.md`, `docs/roadmap.md` | Modified | The new files, the state and what is left |

Specs `010` and `020` need no change: their rules stay as they are.

## Steps

1. **Try before building. Phone (Soundwave).** Done on 2026-12-29, over Wi-Fi: decoding does not need USB or a locked phone. A throwaway
   decoder, never committed, opened from private storage the fixtures and songs converted to each format. All of them decoded to their end: Opus,
   MP3, AAC, FLAC (16 and 24 bits, 44.1 and 48 kHz) and M4A with AAC, MP3, Opus or FLAC inside. The decoder gives 16-bit numbers in every case
   (`MediaExtractor` itself decodes FLAC and hands over raw sound), and the length decoded matches the declared one within 50 ms. On a thread
   with background priority a song of 3 to 4.5 minutes took 24 to 71 seconds, about 5 times faster than it sounds (FLAC the slowest). At
   about 45 seconds per song, 5,941 songs are some 75 hours of decoding, and about 85 with the stops of Android: **around 11 nights of 8 hours**.
2. `Loudness.kt` and its tests. **`bin/test`**
3. `isCut` in `tags/` and its tests. **`bin/test`**
4. The two tables, their queries and version 4; `LoudnessStore.kt`; tests with Robolectric. **`bin/test`**
5. `gainOf`, `TrackGainProcessor` and the wait for the gains on bringing the last queue back, with their tests. **`bin/test`**
6. `LoudnessProcessor.kt` and `renderers()`, with its tests. **`bin/test`**, then **phone**: AC-10, AC-12, AC-13
7. The dependency, `VENDORED.md`, `LoudnessWorker.kt`, the schedule and `bin/lib.sh`. **`bin/build --release`**, then **phone**: AC-2, AC-6, AC-7, AC-8, AC-14
8. **Emulator** with Android 11: AC-3, AC-4 and AC-5. With 37, that the work starts and stops.
9. `CLAUDE.md`, `docs/pending.md` and `docs/roadmap.md`; AC-11 and the full pass.

## Skills

| Piece | Official skill | Decision |
| :-- | :-- | :-- |
| `androidx.work:work-runtime-ktx` | None of its own in `github.com/android/skills` (all its `SKILL.md` paths listed on 2026-12-29). The vendored `glance-appwidget-updates-and-memory` mentions it for widgets | Nothing to vendor; a row in `VENDORED.md`. That skill asks for 2.12.0: not followed, see "Surface Freeze" |

## Surface Freeze

- **A newer WorkManager.** Glance already puts 2.7.1 in the APK. Raising it would change the piece under the widget, whose fix in the release
  build has not been seen working yet (`011`, BUG-5 and BUG-6).
- **`media3-inspector`, `media3-transformer` or any library to decode or measure.** Android and `Loudness.kt` are enough.
- **`FOREGROUND_SERVICE_DATA_SYNC`, a notification, or asking to be left out of battery optimisation**, if Android delays the work. NFR-1
  is measured first; if it does not hold, stop and tell the user.
- **A `BOOT_COMPLETED` receiver of our own.** WorkManager has one.
- **Any text, switch or mark in Information.** REQ-7; the log says it all.
- **The measured gains in `Song`, `SongRow` or `Library`.** See "Approach".

## Data Model

`LibraryDatabase` goes from version 3 to 4: database wiped on upgrade (Article VIII on hold). The first opening scans everything again, and from
then on each later wipe also loses what was measured (NFR-9). `PlaylistDatabase` does not change.

| Table | Columns | Meaning |
| :-- | :-- | :-- |
| `loudness` | `trackId` (key), `gainDb` nullable, `blocks` nullable | No row: pending. `gainDb` null: not measurable. `blocks`: the histogram, only its steps that are not empty, about 1 KB per song |
| `album_loudness` | `albumId` (key), `gainDb` | Exists only for an album whose songs are all measured and whose files carry no gain |

They are tables of their own, not columns of `track` as the spec first said, for two reasons: `LibraryStore` reads the whole of `track`
and rebuilds the library when it changes, which would happen after every song measured, all night; and the histograms would be
read with it. The spec's table is updated with this plan.

- `LibraryDao.save` runs only for a new or changed file. In the same transaction it deletes the song's `loudness` row and the
  `album_loudness` of the album it was in and of the one it is in now (REQ-6). Marking a song as gone or found again touches neither (NFR-6).
- Writing a result reads the song's size and date in the same transaction: if they are no longer those measured, nothing is written.
- Pending: the track is found, its folder is connected, `trackGainDb` is null and it has no `loudness` row.
- Each run begins by computing the albums that are complete and have no row, such as one that a retagged song has just left.

## Risks

| Risk | How it fails | Mitigation |
| :-- | :-- | :-- |
| The filter is wrong at 44.1 kHz | Silent: every gain slightly off | Its numbers are computed for each sample rate; AC-1 runs at 48 and 44.1 kHz; AC-2 compares with `ffmpeg` |
| A cut file decodes with no error | Silent: a gain from half a song | `isCut`: FLAC, M4A and MP3 with a frame count declare their length, and more than 1 second missing is a cut; in Opus, a last page that goes past the end of the file |
| A file cut exactly between two Opus pages, or an MP3 that does not declare its frames | Measured with what it has | Accepted: nothing in the file tells it apart |
| The sound that ends a song is not told to the audio step, or its position does not start at exactly 0 | Silent: nothing is ever learned while listening | Step 6 checks it on the phone with a song of each format, crossfade on and off |
| A measurement breaks the sound | Loud: a cut in the music | The step copies the sound first, and a failure turns it off until the next song, as in `SpectrumProcessor`; a test makes it fail |
| The background takes the processor, or the decoder it shares with playback | Loud: a stutter with the phone locked | One song at a time, on a thread with background priority; AC-6 |
| The gains are not read yet when the first song starts | Silent: that song at its original level | Bringing the last queue back waits for them; from the screens, the library takes longer to load than they do |
| A song starts just before its gain is saved | It plays once more at its original level | Accepted: REQ-10 says from the next time it starts |
| Android counts "charging" some minutes after the cable is connected | The work starts late | NFR-1 is timed; its 20 minutes leave a margin of about 5. If it fails, the condition moves from WorkManager to our own question |
| Each retry waits 10 seconds longer than the last | The end of a long night does less | The count goes back to zero on the first turn that ends well; the log of one night tells |
| Blaster's lock screen covers the system's | The phone looks unlocked and nothing is measured | Checked with Blaster's lock screen chosen, playing (REQ-4) |
| A phone with no screen lock at all | It is never locked: only listening measures | Accepted and written in `docs/pending.md`; the phone of record has one |
| R8 removes the worker's constructor | Silent: never runs in the release build | WorkManager's own rules keep it; `bin/build --release` now checks it |
| A song whose file is gone was never measured | Its album never gets an album gain | As in `020`, REQ-5, which also counts unavailable songs |
| A folder is taken out, or the SD card, in the middle of a song | The song marked as bad | After an error, `isConnected` is asked: not connected, or the file does not open, leaves it pending |
| The process ends at any moment | At most one song is lost | Each result is saved on its own |

Rotation, the theme and a call do not touch any of this: nothing is on screen, and a call pauses the player, which does not spoil the measurement.

## Tests

- `LoudnessTest.kt`, new: defends against every song levelled wrong with no error. The signals of EBU Tech 3341 (AC-1), mono and stereo, at 48 and 44.1 kHz; silence; sound handed over in
  pieces of any size; the histogram to bytes and back; an album of a loud and a quiet song, which is not their average.
- `CutFileTest.kt` in `tags/`, new: defends against a gain taken from half a song. Whole and cut copies of `compilation` and `second_disc` in the four
  formats, and `real_end.opus`.
- `LoudnessStoreTest.kt`, new, with Robolectric: defends against a gain that outlives its file. A changed file, a song that moves to another album, a result that arrives late, an album
  with a file that carries a gain (`r128.opus`), one with a song that cannot be measured, a folder out of reach.
- `LoudnessProcessorTest.kt`, new, as `SpectrumTest.kt`: defends against measuring what was not heard whole. From the start to the end; a jump; a skip; a pause; a failure that lets the
  sound through untouched.
- `TrackGainTest.kt`, extended: the file's gain before the measured one, the measured album gain only in its album in order, and none for a song that cannot be measured.

The decoding of a file and the worker need Android's decoders and its clock, which Robolectric does not have: phone and emulator. No tag is read
that was not read before.

## Verification

```bash
bin/test
bin/lint
bin/build
bin/build --release
bin/install
```

The expected gains come from `ffmpeg` on the computer, `-23` less the integrated loudness of its `ebur128` filter; for an album, over its songs joined.

**On Soundwave, by USB**, which also charges it, with `music dev` as its folder and `bin/logcat` open. Locking by USB is allowed; unlocking is
for the user (Article XV).

1. Five songs with no gain, of the four formats; the phone locked: a gain for each, within 0.5 dB (AC-2).
2. In the same run: a song of each format that carries a gain never appears (AC-7); a cut Opus and a cut FLAC are marked as not measurable, the
   next song is measured, and a second run does not try them (AC-8).
3. An album with no gains, played in order: the same measured album gain in each song; another with one tagged file: none (AC-14).
4. Unlocked, a new song heard to its end, another skipped halfway; the same with the crossfade on (AC-10, AC-12). The first says no gain
   and volume 1 the first time, and its measured gain the second (AC-13). A long queue already loaded takes the new gain too.
5. Music playing with the phone locked while others are measured: no underrun in the log (AC-6), also with Blaster's lock screen.
6. The merged release manifest has the same permissions as before (AC-11).

Every file put in `music dev` is removed at the end.

**On the emulator with Android 11**: the app closed, the emulator locked and set to charging, timed until the first line (AC-3), and again
after a restart; unlocked, and then unplugged, in the middle of a song: it stops within 5 seconds, and goes on later without repeating
(AC-4); 30 minutes unlocked and charging, and 30 locked on battery: nothing (AC-5).

**By the user**, in `docs/pending.md`: AC-3 with a real restart and AC-4 with the real cable; the SD card taken out while it measures
(AC-9); by ear, that no music cuts (AC-6); and after the first nights, how many songs each one measured.

AC-1 is `bin/test`.
