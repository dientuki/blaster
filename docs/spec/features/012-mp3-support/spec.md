---
title: MP3 Support
spec_version: 0.2.0
created_at: 2026-12-24
last_updated: 2026-12-26
status: Implemented
---

# SPEC: MP3 Support (`spec.md`)

## Context & Goal

Blaster lists only `.opus` files: an MP3 in a library folder is invisible, with no notice. On
2026-12-24 the user said Perceptor works with FLAC, MP3 and Opus, so Blaster should see all three.
After this ships, an MP3 is scanned, shown and played like any other song, with every separate value
its tags hold.

This is **outside the scope** written in `docs/discovery.md`, which says Opus. The user decided to
widen it, with one spec per format: this one, 013 (FLAC) and 014 (M4A). Approving it widens the
"Plays Opus" item of the scope.

As read on 2026-12-24, the Perceptor library holds 5,941 `.opus` files and no MP3. What Perceptor
would write in one was read in its code (`services/worker/python/music_tag.py`) and its specs `138`,
`154` and `178`: an ID3v2.3 tag with less in it than an Opus file. It joins the artists of a song in
one text, such as `Seal/Mikey Dread`, and keeps only the first genre, both on purpose, because
ID3v2.3 has no standard way to hold several.

## Decisions

Answered by the user on 2026-12-24:

- **Joined artists are never split.** `Seal/Mikey Dread` is one artist with that name, and the song is
  not under Seal nor under Mikey Dread. In exchange, `AC/DC` is never cut in two.
- **One genre is accepted** for the MP3s Perceptor files. Perceptor does not change.
- **ID3v2.3 and ID3v2.4** are read, and no older tag.
- **The fixtures are made** with Perceptor's own tagging code, and serve automated tests only.
- **Information** names an MP3's tags as it names those of Opus, and an album of mixed formats lists
  them all.
- **Genres written as a number** are shown by their name.

## Requirements

### Functional Requirements

**Files and tags**

- [x] **REQ-1 (Files)**: Every `.mp3` file in the connected folders and their subfolders, whatever
      the case of the extension, must be scanned under the same rules as `.opus` (006).
- [x] **REQ-2 (Tags read)**: The app must read, from the ID3v2.3 or ID3v2.4 tag at the start of the
      file, the same fields it reads from Opus (003, REQ-1): title, artists, album artists, album,
      track, disc, year, genres, compilation, cover, and track and album gain. Text must be right in
      every encoding ID3 allows.
- [x] **REQ-3 (Every value)**: A tag that holds several separate values must return every one, in file
      order. A value is never split on `/` or any other separator, nor joined with another.
- [x] **REQ-4 (Artists)**: The artists must be the value of the `ARTISTS` tag Perceptor adds when it is
      there, and those of the standard artist tag otherwise.
- [x] **REQ-5 (Same rules)**: Names, numbers, compilation, missing tags and the choice of cover must
      behave as in 003 (REQ-4 to REQ-8).
- [x] **REQ-6 (Numbered genres)**: A genre written as a number of the standard ID3 list, as `(17)` or
      `17`, must become its name, `Rock`. `(17)Rock` gives `Rock` once, and `(17)(20)` gives both
      genres in order. A number outside the list keeps its text as written.
- [ ] **REQ-7 (No tag)**: An MP3 with no tag, or with only an ID3v2.2 or ID3v1 one, must still join the
      library and play, with every tag missing (006, REQ-6).
- [x] **REQ-8 (Duration)**: The song's length must be the real one for constant bit rate files and for
      variable ones that state their length, as those Perceptor makes do. A variable one that does
      not state it may show an approximate length.

**Playback**

- [x] **REQ-9 (Playback)**: An MP3 must play, seek and join the queue like an Opus song, mixed with
      other formats in the same album or queue.
- [x] **REQ-10 (Gain)**: The track and album gain must be read from `REPLAYGAIN_TRACK_GAIN` and
      `REPLAYGAIN_ALBUM_GAIN`, and the song levelled by the rules of 010. ReplayGain aims at -18 LUFS
      and R128 at -23, so 5 dB are taken off: the same song must sound equally loud as MP3 and as
      Opus. A value that is not a number of decibels counts as missing.

**Interface**

- [x] **REQ-11 (Interface)**: Before any code, spec `002` must be changed as follows, and the app must
      then follow it (Article XIV):
      - REQ-52: the format shown is the song's own. An MP3's tags appear under the names Opus uses,
        so the track number and its total share a row as `TRACKNUMBER` and `TRACKTOTAL`. A tag that
        carries a name of its own, such as `PERCEPTOR_SOURCE`, keeps it, and one with no equivalent
        appears under its ID3 code.
      - REQ-54: an album whose songs have different formats lists each once, as `MP3, Opus`.
      - Its table of texts, with the rows below.

### Non-Functional & Operational Requirements

- [x] **NFR-1 (Pure Kotlin)**: The reader must run on the JVM with nothing from Android (Article V).
- [x] **NFR-2 (No full read)**: The scan must not read all the audio of a file to get its tags or
      length.
- [x] **NFR-3 (Bad files)**: An empty file, one that holds no MP3 audio, or one cut short inside its tag
      must count as unreadable (006): never a crash, an endless wait or partial tags passed off as
      complete. A length written in the file must never make the reader reserve more memory than the
      file holds.
- [ ] **NFR-4 (One bad tag)**: A broken cover, or one tag with invalid text, must not lose the other
      tags of the file.
- [x] **NFR-5 (Opus unchanged)**: Songs already scanned must keep their data, with no rescan from
      scratch.

## Fixtures

Made from two fixtures of 003: their audio converted to MP3 as Perceptor does (LAME `-V0`), then
tagged by Perceptor's `music_tag.py` with the same song data and cover.

| Fixture | Source | Proves |
| :-- | :-- | :-- |
| `compilation.mp3` | `compilation.opus` | Joined `ARTISTS` left whole, compilation, cover, no gains |
| `second_disc.mp3` | `second_disc.opus`, given a track gain of `-6.52 dB` | One genre, disc 2, a typographic apostrophe, ReplayGain, variable bit rate length |
| `id3v24.mp3` | A copy of `compilation.mp3` edited with a standard tagging tool: ID3v2.4, two artists and two genres as separate values, no `ARTISTS`, no cover, an album gain | Several values, ID3v2.4, no cover, album gain |

Article IX asks for files filed by Perceptor. These carry the tags its code writes but never went
through its filing; the user accepted that on 2026-12-24, and `r128.opus` (003) is a precedent. They
are not put on the phone. Numbered genres, old tags and malformed cases use synthetic bytes or
damaged copies.

`frame_names.mp3` (BUG-1) is different: it is tagged by `ffmpeg`, not by Perceptor. It is the first second of `id3v24.mp3`,
the audio not re-encoded, with its tags replaced by the frames that are renamed and that Perceptor does not write: `TIT1`,
`TIT3`, `TPE3`, `TPE4`, `TCOM`, `TEXT`, `TPUB`, `TSRC`, `TBPM`, `TCOP`, `TENC`, `TLAN`, `TMED`, `TSOT`, `TSOP`, `TSOA`
and `TSO2`. `ffmpeg` does not write `TSO2` as a frame of its own, so it was written as `TOPE` and the four letters of its
name changed afterwards.

## Android Surface Delta

None. Android 11 decodes MP3 itself and no permission or component is added. If the plan finds that
a dependency is needed, this section is amended first.

## User-Facing Text

| Resource name | Text | Shown when |
| :-- | :-- | :-- |
| `library_no_songs` (changed) | `No songs in your folders.` | The folders hold no playable song |
| `info_format_mp3` (new) | `MP3` | Information of an MP3, or of an album with one |
| `scan_unreadable` (existing) | `%d file could not be read` / `%d files could not be read` | An MP3 is damaged |
| `play_song_failed` (existing) | `A song could not be played.` | An MP3 fails during playback |

`library_no_songs` is changed by whichever of 012, 013 and 014 is built first.

## Data Model Changes

None. The gains are kept already matched to R128 (REQ-10), in the columns that exist.

## Acceptance Criteria

Those on the phone use MP3 files the user puts in a test folder.

- [x] **AC-1**: `bin/test` passes a test that loads `compilation.mp3` and reads title "Prelude"; one
      artist, "Hagi/Furukawa Nobuo"; album artist "Various Artists"; album "Hagi plays J.S.Bach";
      track 1; disc 1; year 2006; genre "Classical"; compilation yes; both gains missing; and a
      cover identical, byte for byte, to that of `compilation.opus`.
- [x] **AC-2**: `bin/test` passes a test that loads `second_disc.mp3` and reads title
      "2285 Entr’acte"; artist "Dream Theater"; track 1; disc 2; year 2016; the one genre
      "Progressive metal"; compilation no; and a track gain of -11.52 dB.
- [x] **AC-3**: `bin/test` passes a test that loads `id3v24.mp3` and reads its two artists and two
      genres apart and in order, its album gain less 5 dB, and no cover.
- [x] **AC-4**: `bin/test` passes a test that reads the length of `second_disc.mp3` within 0.1 s of what
      `ffprobe` gives, without reading the whole file.
- [x] **AC-5**: `bin/test` passes tests where the genres `(17)`, `17` and `(17)Rock` each give "Rock",
      `(17)(20)` gives "Rock" and "Alternative", and `(999)` stays as written.
- [x] **AC-6**: Given a folder with MP3 and Opus songs, when it is scanned, then both appear in Library
      with cover and length, an MP3 plays and seeks, and a queue goes from one format to the other. *(Pending: T012, on the phone.)*
- [x] **AC-7**: Given an MP3 with a `REPLAYGAIN_TRACK_GAIN`, when it plays, then `bin/logcat` shows that
      gain less 5 dB. *(Pending: T013, on the phone.)*
- [x] **AC-8**: Given an MP3, when its information is opened, then the format says "MP3" and its track
      number is under `TRACKNUMBER`; the information of an album with both formats says "MP3, Opus". *(Pending: T013, on the phone.)*
- [x] **AC-9**: Given a library already scanned, when the new version is installed over it and scans,
      then the log counts the unchanged Opus files as skipped, not read.
- [x] **AC-10 (failure)**: Given a text file renamed to `broken.mp3` in a test folder, when it is
      scanned, then it counts as unreadable and the rest of the scan finishes. *(Pending: T012, on the phone.)*
- [x] **AC-11 (failure)**: `bin/test` passes tests where an empty file, a copy of `compilation.mp3` cut
      inside its tag, and a tag that declares a length larger than the file each give "unreadable";
      where a broken cover loses only the cover; and where an MP3 with no tag, or only an ID3v1 one,
      is read with every tag missing.
- [x] **AC-12**: `bin/test`, `bin/build` and `bin/lint` exit 0, and the reader's package has no
      `import android.`.

## Out of Scope

- **FLAC and M4A.** Specs 013 and 014.
- **Splitting joined artists, and several genres in Perceptor's MP3s.** The user's decisions above.
  Having both would take a change in Perceptor.
- **ID3v2.2, ID3v1 and APEv2 tags.** Perceptor writes none; such a file plays with no tags (REQ-7).
- **Lyrics and chapters.** Nothing uses them.
- **Measuring the loudness of songs with no gain.** 004; whether it covers MP3 is decided there.
- **Gapless playback between tracks.** Not in the scope of `docs/discovery.md`.

## Bugs found

- **BUG-1** — **Tag names with no real file behind them (Article IX).** The reader renames some ID3 frames that no fixture holds,
  such as `TCOM` and `TPUB`, so no test with a real file covers them. Drop those names, so they show under their ID3
  code, or add a fixture that has them. Moved from `docs/pending.md` on 2026-12-26. Fixed on 2026-12-31: the user chose
  to keep the names and add the fixture, `frame_names.mp3` (see "Fixtures"), and a test loads it and reads every one.
