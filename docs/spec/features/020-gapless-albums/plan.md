---
title: Gapless Albums — Implementation Plan
spec_version: 0.2.0
last_updated: 2026-12-26
status: Approved
---

# PLAN: Gapless Albums (`plan.md`)

## Approach

Two independent halves. Either can be built, or dropped, without the other.

**The end of an Opus song.** Media3 already removes filler: its audio output drops the last samples of a song
when the song's `Format` carries `encoderPadding`, which its MP3 and M4A readers fill in. Its Ogg reader does
not. So Blaster gives it the missing number, and Media3 does the rest:

1. A pure function reads the last two pages of the file. The filler is where the last page would end by adding
   up its packets, less the end the page declares. It answers `null`, and nothing is removed, when the last page
   is not marked as the end of the stream, or the filler is negative or as long as the whole page (REQ-3).
2. Media3's `OggExtractor` is wrapped by one of ours, which first asks to jump to the last 128 KB, computes the
   filler, goes back to the start and lets the original work. When that one announces an Opus `Format`, the
   wrapper adds the number. 128 KB hold two pages of the largest size, and `readOpusDurationMs` reads as much.

The start needs nothing: Android's decoder drops the samples the Opus header asks to skip, and Media3 opens a
new decoder for each Opus song.

**The volume of an album.** The gain is chosen where it is today, as `TrackGainProcessor` starts a song. It gains
one question: is this song's album being played in order? The mark of spec `017` in `playlistMetadata` and
the shuffle state answer it, as they do for `Crossfader`. Whether *every* song of an album carries an album gain
is settled when the library is built: `Song` gets `albumGainDb` only then, so REQ-5 needs no check on playing.

**Reused**: `lastPosition` and its helpers in `tags/OpusDuration.kt`; `sources()`, `renderers()` and `deck()` of
`PlaybackService.kt`; `albumPlayed` in `MediaConnection.kt`; `volumeFor` in `TrackGain.kt`; the `album_gain` data
the scan already keeps.

**Rejected**:

- *Keep the filler in the database at the scan.* It adds a column and a full rescan for a number that costs
  one short read when the song loads.
- *End the song with Media3's clipping.* It counts in milliseconds or by packets, not samples.
- *Cut the end in `TrackGainProcessor`.* It would write again what Media3's trimming step does.
- *A copy of Media3's Ogg reader.* Hundreds of lines to maintain for one number.

## New Concepts

- **`Extractor`**: the Media3 piece that turns a file into packets of audio. Like a streaming parser that emits
  events.
- **`ForwardingExtractor`, `ForwardingExtractorOutput`, `ForwardingTrackOutput`**: wrappers that pass every call to
  the original; only what is overridden changes. Like `{ ...original, format: (f) => original.format(change(f)) }`.
- **`RESULT_SEEK`**: how an extractor asks to go on reading from another position; it does not jump by itself.
  Like returning `{ type: 'seek', position }` to whoever drives the loop.
- **`Format.encoderPadding`**: how many samples of filler a song has at its end.
- **`@Volatile`**: a field written by one thread and read by another, always seeing the last value. JavaScript
  has no equivalent in ordinary code; the nearest is `Atomics` over a `SharedArrayBuffer`. The screen's thread
  writes which album is playing, and the audio thread reads it.
- **`periodUid`**: the identity Media3 gives to each entry of a queue. Like React's `key`.

## Files

In `app/src/main/java/com/dientuki/blaster/` unless a path is given.

| File | New / Modified | What changes |
| :-- | :-- | :-- |
| `tags/OpusDuration.kt` | Modified | `readOpusFiller(tail)`: samples of filler, or `null`; it shares the search of pages with the length |
| `OpusEndExtractor.kt` | New | The wrapper of `OggExtractor`, and its line in the log |
| `Library.kt`, `LibraryBuilder.kt` | Modified | `Song.albumGainDb`, filled only when every song of the album has one |
| `TrackGain.kt` | Modified | `gainOf(song, albumInOrder)`: the album's or the track's |
| `TrackGainProcessor.kt` | Modified | Asks which album is in order; keeps its choice while the same entry sounds; says in the log which gain it used |
| `MediaConnection.kt`, `Crossfader.kt` | Modified | `albumInOrder`, taken out of `Crossfader.look` and shared |
| `PlaybackService.kt` | Modified | `sources()` wraps the Ogg reader; `deck()` tells its processor which album is in order |
| `app/src/test/java/com/dientuki/blaster/tags/OpusDurationTest.kt` | Modified | The filler |
| `app/src/test/java/com/dientuki/blaster/TrackGainTest.kt`, `LibraryBuilderTest.kt` | Modified | Which gain, and all or none |
| `app/src/test/resources/real_end.opus` | New | The end of a song with declared filler |
| `docs/spec/features/010-player/spec.md`, `017-crossfade/spec.md` | Modified | REQ-9 |
| `CLAUDE.md`, `docs/pending.md` | Modified | The new file, the fixture and the state of the feature |

## Steps

1. **Measure before building. Phone, read-only.** With `bin/adb exec-out`, read the last 128 KB
   of a random sample of about 300 `.opus` songs, spread over albums, and count how many declare filler and how
   much. Nothing is written on the phone. **The number decides, with no question to the
   user**: if at least 5% of the sample declare filler, both halves are built. If fewer do, the Opus half (steps 3 to 5)
   is left for when the library has such files, and only the album gain is built; that is not a block, and the
   feature is merged with that half open and the numbers written in `docs/pending.md`.
2. Amend specs `010` and `017` (REQ-9). Docs only.
3. Make `real_end.opus`: the header pages of the chosen song and its last seconds, page by page and byte for byte,
   so its end is the original. The music file is only read (Article II).
4. `readOpusFiller` and its tests. **`bin/test`**
5. `OpusEndExtractor.kt` and `sources()`. **Phone**: AC-4, AC-7, AC-8, and an MP3, a FLAC and an M4A still play
6. `Song.albumGainDb`, `gainOf`, `albumInOrder` in `Crossfader`, and their tests. **`bin/test`**
7. `TrackGainProcessor` and `deck()`. **Phone**: AC-5, AC-6
8. `CLAUDE.md` and `docs/pending.md`; `bin/test`, `bin/lint`, `bin/build`; the full pass. **Phone**

Specs `016` and `028` have changed `PlaybackService.kt` since this was written; both are on `master`.

## Skills

**None.** The feature adds no dependency, and Media3 already has its row in `.claude/skills/VENDORED.md`.

## Surface Freeze

- **Permissions, components, dependencies, strings**: none. Not `media3-decoder-opus` either: it needs a native
  build, and the platform's decoder is enough.
- **A column for the filler**, or a new version of either database.
- **A switch in Settings**, or a mark in Information of which gain is used: the log says it.
- **Guessing filler from silence.** A file that declares none is played whole (REQ-2).
- **Using the album gain in the radio, the mixes or a shuffled album.** REQ-4 names where it applies.

## Data Model

**None.** The scan already saves the album gain of each song; only the in-memory `Song` gains a field. No
version is raised and `app/schemas/` does not change because of this feature.

## Risks

| Risk | How it fails | Mitigation |
| :-- | :-- | :-- |
| The user's files declare no filler | Silent: the Opus half works and nobody hears a difference | Step 1 measures it before any code |
| No file of the library carries an album gain | Silent: that half does nothing until spec `004` | Said in the spec; AC-5 and AC-6 use files made for the test |
| The filler is overestimated | Silent: the last milliseconds of music are lost | Only a page marked as the end counts, and never the whole page; AC-1 compares with another tool |
| A packet of the last page began on the page before | Its length is read from the wrong byte | Its first byte is looked for on the page before; a test splits one. Unresolved, the answer is `null` |
| The jump to the end breaks the reading of the file | Loud: the song fails, is skipped with a notice | The wrapper goes back to the start before the original reads anything; with no known length it does not jump |
| Moving the position in a song after shuffle changed | Silent: Media3 restarts the audio steps, and the volume changes in the middle of a song | The processor keeps its choice while the `periodUid` is the same |
| Shuffle changed in the last moments of a song | The next song, already prepared, keeps the earlier rule | Accepted: a fraction of a second, and the volume still does not change inside a song |
| Each of the two players needs its own answer | Silent: the incoming song takes the gain of the other queue | One holder per `deck`, filled by its own player; the copy of the queue carries mark and shuffle before it loads |
| Songs with no album are grouped under "Unknown album" | Unrelated songs share a level | That group gets no `albumGainDb` |
| Going back to the start of an Opus song that sounds | Android's decoder drops about 80 ms instead of the 6.5 ms due | It happens today and is not part of this feature; reported here, not fixed |
| A Media3 update fills in the number itself | The wrapper is dead code | Kept in one file, easy to delete |

A process killed in the background, rotation and a call change nothing here. An SD card taken out while the end is
being read fails as any other read, by the path of specs `007` and `010`.

## Tests

- `OpusDurationTest.kt`, extended: defends against music cut or filler left with no error anywhere. `real_end.opus`
  gives the count obtained with `ffmpeg`; `compilation.opus`, `second_disc.opus` and `r128.opus` give 0; a copy
  cut short, one with no end mark, one whose end removes a whole page and one with a packet split between pages.
- `TrackGainTest.kt`, extended: defends against the wrong gain with no error. `r128.opus` gives volume 1 in its album
  in order and about 0.30 elsewhere; a song of another album added; an album without album gain.
- `LibraryBuilderTest.kt`, extended: one song without album gain, even unavailable, leaves the whole album without;
  songs with no album never get it.

`OpusEndExtractor` and the processor need Media3 running and are checked on the phone.

## Verification

```bash
bin/test
bin/lint
bin/build
bin/install
bin/logcat
```

`bin/test` covers AC-1 to AC-3, and the four commands AC-10. On the phone, with test files in a folder made for them:

1. An Opus album that runs on and declares filler, crossfade off: listen to three joins and read each filler in the
   log (AC-4). Again with the crossfade on and "Off for albums" on; then two songs of a playlist (AC-9).
2. Move an Opus song to its last second: it ends, the next one starts, and the position stays within the length
   (AC-7). Then an MP3, a FLAC and an M4A in one queue, to see they still join and play (NFR-3).
3. A queue with an Opus cut short in the middle, phone locked (AC-8).
4. An album whose files all carry an album gain: the log says "album" for each; shuffle on halfway through a song,
   and move its position: the volume stays, and the next song says "track" (AC-5).
5. The same album with one file without album gain, after a scan: the log says "track" for all (AC-6).
6. The same album with the crossfade on for albums too: each song keeps its gain while both sound (NFR-2).
