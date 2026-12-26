---
title: MP3 Support — Implementation Plan
spec_version: 0.2.0
last_updated: 2026-12-26
status: Implemented
---

# PLAN: MP3 Support (`plan.md`)

## Approach

**Playback needs no code.** Media3 already carries its MP3 extractor and Android 11 the decoder. The
sound reaches `TrackGainProcessor` as the same 16-bit samples as Opus, and the processor takes the
gain from `Song`. The work is in reading the files and in the four places that assume Opus.

**ID3 becomes the names Opus uses, once.** The new reader turns each ID3 frame into a `TagField` with
its Vorbis name: `TIT2` is `TITLE`, `TRCK` `3/13` is `TRACKNUMBER` 3 and `TRACKTOTAL` 13. From there
the rules of 003 that turn names into `SongTags` are the ones already written, and `infoRows` lists
the tags in Information unchanged. The alternative, a second set of rules from frames to `SongTags`,
would let the two formats drift apart, and Information would still need the translation.

**One list of formats.** `SongFormat`, an enum in `tags`, holds for each format its extension and its
three readers: tags, comments and length. `FolderFiles`, `LibraryScanner`, `SongInfoScreen` and
`AlbumInfoScreen` ask it instead of naming Opus. The constraint behind this addition (Article X):
four places need the same choice, and 013 and 014 add one entry each. The format comes from the
file's extension, so it needs no column in the database.

**An MP3 must have audio to be one.** ID3 is optional, so its absence says nothing about the file.
After the tag, or from the start when there is none, the reader looks for two MPEG Layer III frames in
a row within 64 KB. Finding none makes the file unreadable. This is what tells a text file from a song
with no tags.

**The length comes from the first frame.** Files with a variable bit rate state their number of frames
there, in a `Xing` or `VBRI` header, and LAME, which Perceptor uses, writes it. Without one, the
length is the size of the audio over the bit rate of the first frame: right for a constant rate,
approximate otherwise (REQ-8).

**`null` and exceptions mean what they do in 003**: `null` is an unreadable file, and an `IOException`
passes through, so a removed card is not taken for a broken file.

**Reused**: `toSongTags`, `TagField`, `SongTags` and `Cover`; the front-cover rule of `PictureBlock.kt`;
`infoRows`, `averageKbps` and `albumFiles`; `songRow`, `planScan`, the scan and the playback service,
all unchanged. A tagging library was left out, as in 003.

## New Concepts

| Concept | What it is | Closest equivalent |
| :-- | :-- | :-- |
| `enum class` with constructor values | A closed list whose entries carry data | A `const` object of objects with a union type of its keys |
| Function reference, `::readMp3Tags`, kept in a property | A function stored as a value | `{ read: readMp3Tags }` |
| `Enum.entries` | Every entry of the enum, to search in it | `Object.values(formats)` |
| `Charset` decoding of UTF-16 with a byte order mark | Text whose first two bytes say the order of the rest | `new TextDecoder('utf-16le')`, chosen by hand |
| Bit operations: `shl`, `shr`, `and`, `or` | Kotlin spells them as words | `<<`, `>>`, `&`, `\|` |

## Files

Kotlin sources are in `app/src/main/java/com/dientuki/blaster/`, tests in
`app/src/test/java/com/dientuki/blaster/`.

| File | New / Modified | What changes |
| :-- | :-- | :-- |
| `tags/SongFormat.kt` | New | The enum: extension, three readers, `songFormatOf(name)` |
| `tags/Id3Tag.kt` | New | The ID3v2.3 and v2.4 container: frames, text encodings, pictures. Links to id3.org |
| `tags/Id3Genres.kt` | New | The standard list of numbered genres, and how one is read (REQ-6) |
| `tags/Mp3TagReader.kt` | New | `readMp3Tags`, `readMp3Comments`, the frame names, ReplayGain to R128 |
| `tags/MpegFrames.kt` | New | The search for audio, and `readMp3DurationMs` |
| `tags/Bytes.kt` | New | Holds the byte helpers now private in `OggPackets.kt` and `OpusDuration.kt`, shared |
| `tags/SongTags.kt` | Modified | Receives `toSongTags`, given the cover and the gains; `OpusComments` becomes `FileComments` |
| `tags/OpusTagReader.kt`, `OggPackets.kt`, `OpusDuration.kt`, `PictureBlock.kt` | Modified | Give up what is now shared; same behaviour |
| `FolderFiles.kt` | Modified | Lists a file when `songFormatOf` knows it |
| `LibraryScanner.kt` | Modified | `open` uses the readers of the file's format |
| `SongInfoScreen.kt`, `AlbumInfoScreen.kt` | Modified | The format's readers and name; the album lists each format once |
| `InfoRows.kt` | Modified | `SongFile` and `AlbumFiles` carry the formats |
| `app/src/main/res/values/strings.xml` | Modified | `library_no_songs`, `info_format_mp3` |
| `tags/Mp3TagReaderTest.kt`, `tags/Mp3DurationTest.kt` | New | See Tests |
| `InfoRowsTest.kt`, `TrackGainTest.kt` | Modified | One MP3 case each |
| `app/src/test/resources/compilation.mp3`, `second_disc.mp3`, `id3v24.mp3` | New | The spec's fixtures, under 1 MB together |
| `docs/spec/features/002-navigable-interface/spec.md` | Modified | REQ-52, REQ-54 and the table of texts (REQ-11) |
| `docs/discovery.md`, `docs/spec/roadmap.md`, `CLAUDE.md`, `docs/pending.md` | Modified | The wider scope, the entry of 012, the new files and state |

`docs/mockup/index.html` is not touched: it draws an Opus song and an Opus album, which look the same
as before.

## Steps

Spec 015 is being built in this same working copy and also changes `strings.xml`, spec `002`,
`CLAUDE.md` and `docs/pending.md`. Its work is committed before step 1.

1. Change spec `002`, `docs/discovery.md` and `docs/spec/roadmap.md`. Documents only, before any code
   (Article XIV).
2. Make the three fixtures, outside the library: five seconds of the two `.opus` ones converted with
   `libmp3lame -q:a 0`, then tagged by Perceptor's `music_tag.py` with `mutagen`, both in its worker
   image, already on this computer. For `second_disc.mp3` the loudness given is -11.48 LUFS, which
   makes `-6.52 dB`. `id3v24.mp3` is edited with `mutagen`. Proven with `ffprobe`, and by the cover's
   checksum.
3. Move the shared pieces: `Bytes.kt`, `toSongTags`, `FileComments`. Nothing behaves differently.
   **`bin/test` alone**: the tests of 003 pass, untouched.
4. Write `MpegFrames.kt` with its length test (AC-4). **`bin/test` alone.**
5. Write `Id3Tag.kt`, `Mp3TagReader.kt` and `Id3Genres.kt` with the tests of AC-1, AC-2, AC-3, AC-5 and
   AC-11. **`bin/test` alone.**
6. Write `SongFormat.kt` and use it in `FolderFiles.kt` and `LibraryScanner.kt`; change
   `library_no_songs`. Provable with `bin/test` and `bin/build`.
7. Use it in both Information screens and `InfoRows.kt`, with `info_format_mp3`. The rows and the
   album's formats with `bin/test`, the screens with `bin/build` and `bin/lint`.
8. **Phone**: scan, playback, gain, Information and the broken file (AC-6 to AC-10).
9. Update `CLAUDE.md` and `docs/pending.md`, and tick the criteria seen holding.

## Skills

None. No dependency, plugin or base image is added.

## Surface Freeze

- **A tagging library, or Media3's own ID3 metadata** — the first is a dependency; the second needs
  Android, and the reader must run on the JVM (Article V).
- **`InputStream.readNBytes`** — it exists only from Android 13. The JVM tests would pass and lint's
  `NewApi` stops it.
- **A format column in `track`** — the extension already says it.
- **Splitting `/` in artists** — the user's decision, also for the artist tag, where the ID3v2.3
  standard would allow it.
- **ID3v2.2, ID3v1, APEv2, lyrics** — out of scope.
- **`FLAC` and `M4A` entries in `SongFormat`** — 013 and 014.
- **Raising quiet songs or using the peak** — 010 keeps songs at their own level at most, so nothing
  can distort.

## Data Model

None. The schema and its version stay as they are, so an upgrade keeps every scanned song (NFR-5). MP3
files already in the folders are new to the database and are read at the next scan.

## Risks

| Risk | How it fails | Mitigation |
| :-- | :-- | :-- |
| Gain matched the wrong way, or not at all | Silent: MP3s 5 or 10 dB louder or quieter than Opus | `second_disc.mp3` states the expected -11.52 dB; AC-7 |
| Frame sizes: plain in v2.3, seven bits per byte in v2.4 | Silent on small frames, broken past 127 bytes | `compilation.mp3` holds a large cover; a synthetic v2.4 tag holds a frame over 127 bytes |
| Old iTunes wrote v2.4 with v2.3 sizes | Good songs called unreadable, or tags lost | When a size does not lead to another frame or to the end of the tag, the plain reading is tried; synthetic test |
| UTF-16 with either byte order, and one mark per value | Silent: garbled names, or a stray character that makes a second artist | Perceptor's v2.3 text is UTF-16, so both v2.3 fixtures cover it; synthetic tests for the other encodings |
| Unsynchronisation, extended headers | Silent: a corrupt cover, or no tags | Undone as the standard says; synthetic tests |
| Two frames that give the same name, such as a `TXXX:DATE` beside `TYER` | Silent: a second value that nobody wrote | The standard frame wins; only a repeated frame of the same kind adds values |
| `ARTISTS` and the artist tag both read | Silent: an artist twice | The rule of 003 takes one or the other; `compilation.mp3` has both, and they differ |
| Refactoring the Opus reader | Silent: Opus tags change for files read from then on | Step 3 is apart, and the 003 tests are not edited in it |
| A folder of old MP3s with no tags | Many songs under "Unknown artist" | Accepted by the user: only v2.3 and v2.4 are read |
| MP3 with variable rate and no stated length | Wrong length, and seeking lands off | Accepted (REQ-8). Perceptor's files state it |
| The card removed during a scan | Good songs marked unreadable | `IOException` passes through; a test with a stream that fails |
| Commercial music in the repository | Published with it if the repository ever is | The same five seconds already accepted in 003 |

The process being killed, rotation and calls are unchanged from 006, 007 and 010.

## Tests

- `tags/Mp3TagReaderTest.kt` — defends against tags read wrong with no error anywhere: a joined artist
  cut in two, a separate one lost, garbled text, a gain with the wrong reference, a text file taken as
  a song.
- `tags/Mp3DurationTest.kt` — defends against a wrong length shown with no error: a variable rate
  measured as constant, or the cover counted as music.
- `InfoRowsTest.kt` — an MP3's numbers under the names of Opus, and the formats of a mixed album.
- `TrackGainTest.kt` — the volume of `second_disc.mp3`, about 0.27 of the original.

| Loads | Proves |
| :-- | :-- |
| `compilation.mp3` | AC-1: the cover has the SHA-256 003 records for `compilation.opus`. AC-8, the names |
| `second_disc.mp3` | AC-2, AC-4 |
| `id3v24.mp3` | AC-3 |
| Damaged copies of `compilation.mp3` | AC-11: cut inside the tag, a broken cover |
| Synthetic bytes | AC-5, the rest of AC-11, and what no fixture has: encodings, old iTunes sizes, unsynchronisation, constant rate, `VBRI` |

Every tag key the reader handles appears in a test that loads one of the three files (Article IX).
They carry what Perceptor's code writes, though Perceptor never filed them: the exception the spec
records.

## Verification

```bash
bin/test
bin/lint
bin/build
bin/install
```

| Criterion | How |
| :-- | :-- |
| AC-1 to AC-5, AC-11 | `bin/test`, with the tests above |
| AC-6 | **Phone**: the user puts MP3 and Opus songs in a test folder and adds it. After the scan both are in Library with cover and length. Play an MP3, drag the position bar, and let an Opus and an MP3 follow each other in the queue |
| AC-7 | **Phone**: play an MP3 with `REPLAYGAIN_TRACK_GAIN`; Information shows the value in the file, and the `BlasterPlayback` line in `bin/logcat` that value less 5 dB |
| AC-8 | `InfoRowsTest`, and the **phone**: information of an MP3 song and of an album with both formats |
| AC-9 | **Phone**: `bin/install` over the installed app, open it, and `bin/logcat` counts the Opus songs as unchanged |
| AC-10 | **Phone**: `broken.mp3`, a text file, in the same folder: Folders counts one unreadable file and the log names it |
| AC-12 | The commands above exit 0; `grep -rn "import android" app/src/main/java/com/dientuki/blaster/tags` returns nothing |
