---
title: M4A Support — Implementation Plan
spec_version: 0.4.0
last_updated: 2026-12-24
status: Approved
---

# PLAN: M4A Support (`plan.md`)

## Approach

**One more entry in `SongFormat`**, as 012 left it. `FolderFiles` and both Information screens already
ask it. The work is an MP4 reader, one new answer a format can give (this file is not for the
library), and one setting of the player.

**An MP4 is a tree of boxes**, each with its size and a four-letter type. `moov` describes the audio and
holds the tags (`udta/meta/ilst`); `mdat` is the audio; a file in fragments adds pairs of `moof` and
`mdat`. One walker reads box headers, keeps the boxes it is asked for and skips the rest, so `mdat` is
never read, wherever it is (NFR-2). Both the tag reader and the audio reader use it.

**MP4 atoms become the names Opus uses**, as ID3 frames do in 012: `©nam` is `TITLE`, `trkn` is
`TRACKNUMBER` and `TRACKTOTAL`, a freeform `----` atom keeps its own name. From there `toSongTags` and
`infoRows` work unchanged. Media3's own metadata reading was left out: it needs Android (Article V).

**A third answer for the scan.** Today a reader says tags or unreadable. `SongFormat` gains `skips`,
false for the other formats, true for a sound MP4 whose audio is not AAC, MP3, Opus or FLAC. The scan
logs such a file,
saves nothing and, if it was a song before, marks that song as gone. It is not remembered, so each
scan reads its boxes again: cheap, and remembering it would change the schema.

**The codec** is the type of the sample entry in `stsd`: `Opus`, `fLaC`, `.mp3`, or `mp4a`, which
names its own inside `esds` (AAC or MP3). Media3 1.11.2 reads all of them from an MP4. Tags and length
come from the container, so they are read the same way whatever the codec.

**Seeking in fragments.** Read in the Media3 1.11.2 the app uses: a fragmented file with a `sidx` index,
as YouTube serves them, can be sought as it is. One with an `mfra` index, as `ffmpeg` writes them, only
with `FLAG_READ_MFRA_FOR_SEEK_MAP`, which `PlaybackService` turns on. One with neither cannot (REQ-10).

**The length of a fragmented file** is the one `mehd` states. Without it, the samples `moov` lists plus
those of every `moof`. The length written in `moov` alone is zero or partial there.

**`null` and exceptions mean what they do in 003**: `null` is an unreadable file, and an `IOException`
passes through, so a removed card is not taken for a broken file.

**Reused**: `toSongTags`, `TagField`, `SongTags`, `Cover`, `readExactly` and `bytesAt`; the list of
genres of `Id3Genres.kt`; `infoRows`, `averageKbps`, `albumFiles`; `planScan` and `loseTrack`.

| Shared piece | Today | Change |
| :-- | :-- | :-- |
| Fields grouped by name, the standard one winning over a user-defined one | `fieldsOf`, private in `Mp3TagReader.kt` | Moves to `TagFields.kt` |
| MusicBrainz names | Private in `Mp3TagReader.kt` | Moves with it |
| ReplayGain to R128 | Private in `Mp3TagReader.kt` | Moves to `ReplayGain.kt`; 013 plans the same move, so whichever is built second finds it done |

## New Concepts

| Concept | What it is | Closest equivalent |
| :-- | :-- | :-- |
| Subclass of `InputStream` | A small wrapper so the walker reads a `FileChannel` and skips by jumping | A class implementing a `Readable` |
| `FragmentedMp4Extractor` flag, through `DefaultExtractorsFactory` | An option of how Media3 opens one kind of file | An options object given to a library's constructor |
| `@OptIn(UnstableApi::class)` | Already used in `PlaybackService`; this option needs it too | Importing an `unstable_` API on purpose |

## Files

Kotlin sources are in `app/src/main/java/com/dientuki/blaster/`, tests in
`app/src/test/java/com/dientuki/blaster/`.

| File | New / Modified | What changes |
| :-- | :-- | :-- |
| `tags/Mp4Boxes.kt` | New | The walker. Links to the format's documentation |
| `tags/Mp4Audio.kt` | New | `skipsM4a` (the codec, from `stsd` and `esds`) and `readM4aDurationMs` |
| `tags/M4aTagReader.kt` | New | `readM4aTags`, `readM4aComments`, the atom names, the cover |
| `tags/TagFields.kt`, `tags/ReplayGain.kt` | New | Moved from `Mp3TagReader.kt` |
| `tags/Mp3TagReader.kt` | Modified | Gives up what is now shared; same behaviour |
| `tags/Id3Genres.kt` | Modified | A genre by its number, for `gnre`, which counts from 1 |
| `tags/SongFormat.kt` | Modified | The `M4A` entry, before `MP3`, and `skips` |
| `LibraryScanner.kt` | Modified | The ignored outcome: a log line and `loseTrack` |
| `PlaybackService.kt` | Modified | `sources()` turns on the `mfra` flag |
| `SongInfoScreen.kt` | Modified | `formatName` knows M4A |
| `app/src/main/res/values/strings.xml` | Modified | `info_format_m4a` |
| `tags/M4aTagReaderTest.kt`, `tags/Mp4AudioTest.kt` | New | See Tests |
| `tags/SongFormatTest.kt`, `InfoRowsTest.kt`, `TrackGainTest.kt` | Modified | One M4A case each |
| `app/src/test/resources/compilation.m4a`, `second_disc.m4a`, `fragmented.m4a`, `lossless.m4a` | New | The spec's fixtures |
| `docs/spec/features/002-navigable-interface/spec.md` | Modified | REQ-52 and the table of texts (REQ-12) |
| `docs/discovery.md`, `docs/spec/roadmap.md`, `CLAUDE.md`, `docs/pending.md` | Modified | The wider scope, the entry of 014, the new files and state |

`docs/mockup/index.html` is not touched: it draws an Opus song and an Opus album.

## Steps

The code of 012 is in this working copy, not committed, with checks on the phone pending. 014 changes
the same files, so 012 is committed before step 1, and a fault the phone finds in it is fixed before
step 6.

1. Change spec `002`, `docs/discovery.md` and `docs/spec/roadmap.md`. Documents only, before any code
   (Article XIV).
2. Make the four fixtures, outside the library, with `ffmpeg` and `mutagen` in Perceptor's worker image,
   already on this computer: audio to AAC, then tagged by `music_tag.py` as in 012. For
   `second_disc.m4a` the loudness is -11.48 LUFS (`-6.52 dB`) and the album's -10.90 LUFS
   (`-7.10 dB`). `fragmented.m4a` with `frag_keyframe+empty_moov`, a title and an artist;
   `lossless.m4a` as ALAC. Proven with `ffprobe` and the cover's checksum.
3. Move the shared pieces to `TagFields.kt` and `ReplayGain.kt`. Nothing behaves differently.
   **`bin/test` alone**: the tests of 012 pass, untouched.
4. Write `Mp4Boxes.kt` and `Mp4Audio.kt` with `Mp4AudioTest.kt`: codec, length, no audio read (AC-3,
   AC-4). **`bin/test` alone.**
5. Write `M4aTagReader.kt` with `M4aTagReaderTest.kt` and the case in `TrackGainTest.kt` (AC-1, AC-2,
   AC-10). **`bin/test` alone.**
6. Add `M4A` to `SongFormat` with `skips`, use it in `LibraryScanner.kt`, add `info_format_m4a` and
   `formatName`. From here the app scans M4A. `bin/test`, `bin/build`, `bin/lint`.
7. Turn on the flag in `PlaybackService.kt`. `bin/build`, `bin/lint` (AC-11).
8. Prepare the test files for the phone, outside the repository: M4A files the user downloaded; a
   fragmented copy of one of them; a copy of one with `replaygain_track_gain`; a copy of
   `lossless.m4a`; `broken.m4a`, a text file; and MP3, Opus and FLAC audio in `.m4a` files, made with
   `ffmpeg` from a copy of one download. The user's originals are only read.
9. **Phone**: `bin/install`, then scan, playback, Information and failures (AC-5 to AC-9, AC-12).
10. Update `CLAUDE.md` and `docs/pending.md`, and tick the criteria seen holding.

## Skills

None. No dependency, plugin or base image is added.

## Surface Freeze

- **An ALAC decoder** (Media3's FFmpeg extension) — the user's decision: ALAC is ignored.
- **A tagging library, `MediaExtractor` or `MediaMetadataRetriever`** to find the codec or length — the
  readers run on the JVM, and the last is forbidden (Article V).
- **A column or table for ignored files** — spec: no schema change.
- **A notice or a count of ignored files** — REQ-2: only the log.
- **`.m4b`, `.mp4`, `.webm` entries** — out of scope, though the reader could read some of them.
- **An index of our own for fragmented files without one** — REQ-10 accepts them as they are.

## Data Model

None. The schema and its version stay as they are, so an upgrade keeps every scanned song (NFR-5). M4A
files already in the folders are new to the database and are read at the next scan.

## Risks

| Risk | How it fails | Mitigation |
| :-- | :-- | :-- |
| Fragmented length taken from `moov` | Silent: a song of 0:00, or of its first seconds | `fragmented.m4a`; synthetic `mehd` case |
| `gnre` read without subtracting 1 | Silent: every numbered genre is the next one | Synthetic test with `gnre` 18, which is "Rock" |
| Only the first `data` box of an atom read | Silent: artists and genres lost | Both Perceptor fixtures hold several |
| `trkn` and `disk` are binary, unlike the rest | Silent: no track numbers, album out of order | `second_disc.m4a`, disc 2 |
| `mp4a` taken as playable when it wraps other audio | Listed and does not play | The object type in `esds` is checked against AAC and MP3; synthetic test |
| A playable file judged ignored | Silent: the song is just not there | The log names every ignored file; AC-5 |
| `skip` passes the end of a file without an error | A cut file taken as complete | A file is good only once `moov` is read whole; tested with a cut copy |
| A song replaced by an ALAC one of the same name | The old song stays listed with stale data | `loseTrack` |
| The phone or Media3 fails on Opus, FLAC or MP3 inside MP4 | Heard only on the phone | AC-12. If one fails, the work stops and the spec is amended |
| Downloads shaped unlike our fixtures | Seen only on the phone | AC-5 uses the user's own files |
| Gain matched the wrong way | Silent: M4A louder than the rest | `second_disc.m4a` states -11.52 and -12.10 dB |
| Refactoring the MP3 reader | Silent: MP3 tags change for files read from then on | Step 3 is apart, and its tests are not edited in it |
| The card removed during a scan | Good songs marked unreadable | `IOException` passes through; a test with a stream that fails |

A file cut inside its audio, with `moov` in front, is listed and stops early: finding out would mean
reading the audio. The process being killed, rotation and calls are unchanged.

## Tests

- `tags/M4aTagReaderTest.kt` — defends against tags read wrong with no error anywhere: an artist or genre
  lost, a wrong genre from its number, a gain with the wrong reference, a damaged file taken as good.
- `tags/Mp4AudioTest.kt` — defends against a wrong length, a playable song ignored, an ignored one
  listed, and a scan that reads the audio.
- `tags/SongFormatTest.kt` — `.m4a` and `.M4A` are known.
- `InfoRowsTest.kt` — an M4A's numbers under the names of Opus.
- `TrackGainTest.kt` — the volume of `second_disc.m4a`, about 0.27 of the original.

| Loads | Proves |
| :-- | :-- |
| `compilation.m4a` | AC-1: the cover has the SHA-256 003 records for `compilation.opus`. AC-6, the names |
| `second_disc.m4a` | AC-2; AC-4, with a stream that records what is read and what is skipped |
| `fragmented.m4a` | AC-3 |
| `lossless.m4a` | It is skipped |
| Damaged copies of `compilation.m4a` | AC-10: cut inside `moov`, a box longer than the file, a broken cover |
| Synthetic bytes | AC-10: an empty file, a text file, no tags. Also `gnre`, `mehd`, `moov` after `mdat`, 64-bit sizes, each accepted codec and a refused one, a failing stream |

Every tag key the reader handles appears in a test that loads a fixture or, for the few Perceptor never
writes (`gnre`), next to one (Article IX).

## Verification

```bash
bin/test
bin/lint
bin/build
bin/install
```

The user copies the files of step 8 and a few Opus songs to a test folder on the phone.

| Criterion | How |
| :-- | :-- |
| AC-1 to AC-4, AC-10 | `bin/test`, with the tests above |
| AC-7 | **Phone**, before adding the test folder: open the updated app, and `bin/logcat` counts the known songs as unchanged |
| AC-5 | **Phone**: add the folder. Downloaded M4A and Opus songs are in Library with length. Play one, drag the position bar, do the same with the fragmented copy, and let an Opus and an M4A follow each other |
| AC-6 | `InfoRowsTest`, and the **phone**: information of an M4A |
| REQ-11 | **Phone**: play the copy with a gain; the `BlasterPlayback` line in `bin/logcat` shows it less 5 dB |
| AC-8 | **Phone**: `lossless.m4a` is not in Library, Folders does not count it, and the log names it as ignored |
| AC-9 | **Phone**: Folders counts one unreadable file, and the log names `broken.m4a` |
| AC-12 | **Phone**: the three files of step 8 are in Library with length; play each and drag its position bar |
| AC-11 | The commands above exit 0; `grep -rn "import android" app/src/main/java/com/dientuki/blaster/tags` returns nothing |

Afterwards the user removes the test folder from Blaster and deletes from the phone the files put
there for this test, and no others (Article II).
