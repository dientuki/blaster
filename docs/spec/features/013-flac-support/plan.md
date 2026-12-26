---
title: FLAC Support — Implementation Plan
spec_version: 0.2.0
last_updated: 2026-12-26
status: Implemented
---

# PLAN: FLAC Support (`plan.md`)

## Approach

**One more entry in `SongFormat`.** 012 left a single list of formats, each with its extension and its
three readers. The folder listing, the scan and both Information screens already ask it. This feature
writes the three FLAC readers and adds `FLAC` to the list; none of those callers changes, except
`formatName`, which needs the new text.

**The file is a chain of blocks.** After the word `fLaC` come blocks, each with a type, a length and a
mark on the last one; the audio follows. The reader walks them once and keeps three: `STREAMINFO`
(length), `VORBIS_COMMENT` (tags) and `PICTURE` (covers). The others, such as a seek table, are read
and dropped rather than skipped: skipping past the end of a file raises no error, so a file cut there
would pass as complete.

**Nothing is parsed a second way.** The Vorbis comments are those of Opus, a `PICTURE` block holds the
same bytes Opus carries in base64, and the gain is the ReplayGain of MP3. Those three pieces are now
private to one reader each; they move to where both can use them:

| Reused | Today | Change |
| :-- | :-- | :-- |
| `parseComments`, `field` | `OpusTagReader.kt` | Move to `VorbisComments.kt`; the start position becomes a parameter |
| `readPicture` | `PictureBlock.kt` | The base64 step separates from the reading of the bytes |
| `toR128GainDb` | `Mp3TagReader.kt` | Moves to `ReplayGain.kt` |
| `toSongTags`, `frontCover`, `readExactly`, `bytesAt`, `id3Size` | `tags/` | None |

**Playback needs no code.** Read in the Media3 1.11.2 the app uses: it carries a FLAC extractor, which
skips an ID3 tag in front. It asks the decoder for more than 16 bits only when the audio sink has float
output on, and ours does not. If a decoder gave 24 bits anyway, the sink converts them to 16 before
`TrackGainProcessor`. So 24-bit files reach the gain as the 16-bit samples it expects (REQ-7, REQ-9). A
decoder that fails raises the error 010 already answers with the notice and the next song (REQ-8). The
phone's own decoder is the part only the phone can prove.

**`null` and exceptions mean what they do in 003**: `null` is an unreadable file, and an `IOException`
passes through, so a removed card is not taken for a broken file.

## New Concepts

None in Kotlin, Compose or Android: enum entries, function references and `ByteBuffer` came with 003
and 012. One of the format itself: `STREAMINFO` packs its numbers in bits instead of whole bytes (20
for the sample rate, 36 for the count of samples), so they are taken out of a `Long` with `shr` and
`and`, the `>>` and `&` of TypeScript. The length is samples divided by sample rate.

## Files

Kotlin sources are in `app/src/main/java/com/dientuki/blaster/`, tests in
`app/src/test/java/com/dientuki/blaster/`.

| File | New / Modified | What changes |
| :-- | :-- | :-- |
| `tags/FlacTagReader.kt` | New | The blocks, `readFlacTags`, `readFlacComments`, `readFlacDurationMs`. Links to RFC 9639 |
| `tags/VorbisComments.kt` | New | `parseComments` and `field`, moved |
| `tags/ReplayGain.kt` | New | ReplayGain to R128, moved |
| `tags/OpusTagReader.kt`, `tags/PictureBlock.kt`, `tags/Mp3TagReader.kt` | Modified | Give up what is now shared; same behaviour |
| `tags/SongFormat.kt` | Modified | The `FLAC` entry, first, so an album lists `FLAC, MP3, Opus` |
| `SongInfoScreen.kt` | Modified | `formatName` knows FLAC |
| `app/src/main/res/values/strings.xml` | Modified | `info_format_flac` |
| `tags/FlacTagReaderTest.kt` | New | See Tests |
| `tags/SongFormatTest.kt`, `InfoRowsTest.kt`, `TrackGainTest.kt` | Modified | One FLAC case each |
| `app/src/test/resources/compilation.flac`, `second_disc.flac` | New | The spec's fixtures |
| `docs/spec/features/002-navigable-interface/spec.md` | Modified | `info_format_flac` in the table of texts (REQ-10) |
| `docs/discovery.md`, `docs/spec/roadmap.md`, `CLAUDE.md`, `docs/pending.md` | Modified | The wider scope, the entry of 013, the new files and state |

`docs/mockup/index.html` is not touched: it draws an Opus song and an Opus album.

## Steps

The code of 012 is in this working copy, built but not committed, and its checks on the phone are
pending. 013 changes the same files, so 012 is committed before step 1. A fault the phone finds in 012
is fixed before step 4.

1. Change spec `002`, `docs/discovery.md` and `docs/spec/roadmap.md`. Documents only, before any code
   (Article XIV).
2. Make the two fixtures from the `.opus` ones: audio to 16-bit FLAC with `ffmpeg`, then tagged by
   Perceptor's `music_tag.py`, both in its worker image, already on this computer. For
   `second_disc.flac` the track loudness given is -11.48 LUFS, which makes `-6.52 dB`, and the album's
   -10.90 LUFS, which makes `-7.10 dB`. Proven with `metaflac` or `ffprobe`, and by the cover's
   checksum.
3. Move the shared pieces to `VorbisComments.kt` and `ReplayGain.kt`, and split `readPicture`. Nothing
   behaves differently. **`bin/test` alone**: the tests of 003 and 012 pass, untouched.
4. Write `FlacTagReader.kt` with `FlacTagReaderTest.kt` and the case in `TrackGainTest.kt` (AC-1, AC-2,
   AC-3, AC-10). **`bin/test` alone.**
5. Add `FLAC` to `SongFormat`, with `info_format_flac`, `formatName` and the cases in
   `SongFormatTest.kt` and `InfoRowsTest.kt`. From here the app scans FLAC. `bin/test`, `bin/build` and
   `bin/lint` (AC-11).
6. Prepare the test files for the phone, outside the repository, from **copies** of the four Daft Punk
   FLACs in `Music-dev`: the four as they are; `gain.flac`, one given `REPLAYGAIN_TRACK_GAIN=-6.52 dB`;
   `cut.flac`, one cut inside its tags; and `96khz.flac`, one resampled to 96 kHz. The originals are
   only read.
7. **Phone**: `bin/install`, then scan, playback, gain, Information and failures (AC-4 to AC-9).
8. Update `CLAUDE.md` and `docs/pending.md`, and tick the criteria seen holding.

## Skills

None. No dependency, plugin or base image is added.

## Surface Freeze

- **Media3's FLAC decoder extension** — it is not published ready to use and brings native code. The
  user chose the phone's decoder.
- **`setEnableFloatOutput(true)`** — it looks like the way to 24 bits, but Media3 then leaves our gain
  step out: every FLAC would silently play at its original level.
- **Media3's own FLAC metadata** — it needs Android, and the reader must run on the JVM (Article V).
- **A format, bit depth or sample rate column** — the extension says the format; the rest is out of
  scope.
- **A special text for a FLAC the phone cannot decode** — `play_song_failed` is the one (REQ-8).
- **Reading `R128_*` or `METADATA_BLOCK_PICTURE` tags from a FLAC** — out of scope.

## Data Model

None. The schema and its version stay as they are, so an upgrade keeps every scanned song (NFR-5).
FLACs already in the folders are new to the database and are read at the next scan.

## Risks

| Risk | How it fails | Mitigation |
| :-- | :-- | :-- |
| Gain matched the wrong way, or not at all | Silent: FLACs louder than the rest | `second_disc.flac` states -11.52 and -12.10 dB; AC-5 |
| The gain step not applied to 24-bit files | Silent: the level is wrong only for those | `gain.flac` is of 24 bits: the log shows its gain, and it must sound quieter than the same song without it |
| `ARTIST` and `ARTISTS` both hold the two names | Silent: an artist twice | The rule of 003 takes one or the other; `compilation.flac` has both |
| Byte order: FLAC's numbers are big-endian, its comments little-endian | Tags lost, or a good file called unreadable | Both fixtures |
| A file cut inside a block nobody uses | Silent: accepted as complete | Dropped blocks are read whole; tested |
| The seek table counted as audio | Silent: bitrate too high | `headerBytes` covers every block; tested |
| Refactoring the Opus and MP3 readers | Silent: their tags change for files read from then on | Step 3 is apart, and their tests are not edited in it |
| The phone's decoder refuses 24 bits, or plays noise | Heard only on the phone | AC-4 with real files. If it fails, the work stops and the spec is amended |
| A 96 kHz file neither plays nor fails | The queue stops, or runs on in silence | AC-9 on the phone, listening; the result is written in `docs/pending.md` or fixed |
| The card removed during a scan | Good songs marked unreadable | `IOException` passes through; a test with a stream that fails |
| Commercial music in the repository | Published with it if the repository ever is | The same five seconds already accepted in 003 |

A file that ends exactly where its audio should start is not told apart from a good one: finding out
would mean reading the audio (NFR-2). It is listed, and skipped with the notice when played.

The process being killed, rotation and calls are unchanged from 006, 007 and 010.

## Tests

- `tags/FlacTagReaderTest.kt` — defends against tags read wrong with no error anywhere: an artist lost
  or doubled, a gain with the wrong reference, a wrong length, a damaged file taken as complete.
- `tags/SongFormatTest.kt` — `.flac` and `.FLAC` are known.
- `InfoRowsTest.kt` — a FLAC's tags keep their names, and a mixed album lists `FLAC` before `Opus`.
- `TrackGainTest.kt` — the volume of `second_disc.flac`, about 0.27 of the original.

| Loads | Proves |
| :-- | :-- |
| `compilation.flac` | AC-1: the cover has the SHA-256 003 records for `compilation.opus`. AC-6, the names |
| `second_disc.flac` | AC-2. AC-3: reading the tags leaves the stream exactly where the audio starts, and a copy with its audio removed gives the same length |
| Damaged copies of `compilation.flac` | AC-10: cut inside the tags, cut inside a dropped block, a broken cover, a block longer than the file |
| Synthetic bytes | AC-10: an empty file, a text file, no Vorbis comments, an ID3 tag in front (for tags and for length). Also several pictures, a linked one, an unstated length and a failing stream |

Every tag key the reader handles appears in a test that loads one of the two files (Article IX). They
carry what Perceptor's code writes, though Perceptor never filed them: the exception the spec records.

## Verification

```bash
bin/test
bin/lint
bin/build
bin/install
```

The user copies the files of step 6 and a few Opus songs to a test folder on the phone.

| Criterion | How |
| :-- | :-- |
| AC-1, AC-2, AC-3, AC-10 | `bin/test`, with the tests above |
| AC-7 | **Phone**, before adding the test folder: open the updated app, and `bin/logcat` counts the known songs as unchanged |
| AC-4 | **Phone**: add the folder. After the scan, FLAC and Opus songs are in Library with cover and length. Play a Daft Punk FLAC, drag the position bar, and let an Opus and a FLAC follow each other in the queue |
| AC-5 | **Phone**: play `gain.flac`; the `BlasterPlayback` line in `bin/logcat` says -11.52 dB, and it sounds quieter than the same song without gain |
| AC-6 | `InfoRowsTest`, and the **phone**: information of a FLAC, and of an album with both formats. If the user has no such album, a copy of a Daft Punk song converted to Opus joins the folder |
| AC-8 | **Phone**: Folders counts one unreadable file, and the log names `cut.flac` |
| AC-9 | **Phone**: queue `96khz.flac` between two songs. It plays, or the notice shows; either way the next song sounds |
| AC-11 | The commands above exit 0; `grep -rn "import android" app/src/main/java/com/dientuki/blaster/tags` returns nothing |

Afterwards the user removes the test folder from Blaster and deletes from the phone the files put
there for this test, and no others (Article II).
