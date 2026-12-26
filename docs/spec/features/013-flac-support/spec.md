---
title: FLAC Support
spec_version: 0.2.0
created_at: 2026-12-24
last_updated: 2026-12-26
status: Implemented
---

# SPEC: FLAC Support (`spec.md`)

## Context & Goal

A FLAC in a library folder is invisible in Blaster, with no notice. On 2026-12-24 the user said
Perceptor works with FLAC, MP3 and Opus, so Blaster should see all three. After this ships, a FLAC is
scanned, shown and played like any other song, with every value of its tags.

This is **outside the scope** first written in `docs/discovery.md`, which said Opus. The user decided
to widen it, with one spec per format: 012 (MP3), this one and 014 (M4A). Approving it adds FLAC to
that scope. It is built after 012, which prepares the app for more than one format.

A FLAC carries the same kind of tags as an Opus file, Vorbis comments, so the rules of 003 apply. Three
things differ: the cover is a block of its own instead of a tag, the gain is ReplayGain instead of
R128, and the length is written at the start of the file.

As read on 2026-12-24, the user's library (`Music`) holds no FLAC, but Perceptor's development library
(`Music-dev`) holds 16 it filed: four by Daft Punk (44.1 kHz) and twelve by Avantasia (48 kHz), all of
24 bits, with several `GENRE`, a front cover and `PERCEPTOR_*` tags. None has several artists or a
gain. How Perceptor writes those was read in its code (`services/worker/python/music_tag.py`) and its
specs `154` and `178`.

## Decisions

Answered by the user on 2026-12-24:

- **24-bit files play, reduced to 16 bits**, which is what the volume levelling of 010 works with. Up
  to 48 kHz is guaranteed. Above that, the file plays if the phone can decode it, and is skipped with
  the existing notice if not. No decoder is added to the app.
- **ReplayGain is read as in 012**: 5 dB are taken off, so a song sounds equally loud in any format.
- **The fixtures are made** from the Opus ones with Perceptor's own tagging code. No other song enters
  the repository.

## Requirements

### Functional Requirements

**Files and tags**

- [x] **REQ-1 (Files)**: Every `.flac` file in the connected folders and their subfolders, whatever
      the case of the extension, must be scanned under the same rules as `.opus` (006).
- [x] **REQ-2 (Tags read)**: The app must read, from the Vorbis comments of the file, the same fields
      it reads from Opus: title, artists, album artists, album, track, disc, year, genres and
      compilation. Every value of a repeated tag is kept, and the rules of 003 (REQ-2 to REQ-7) apply.
- [x] **REQ-3 (Cover)**: The cover must be the image in the file's picture blocks, byte for byte, with
      its type. Among several pictures the front cover wins, and the first one if none is marked as
      front. A picture that is only a link counts as no cover.
- [ ] **REQ-4 (Duration)**: The song's length must be the one the file states at its start. A file that
      leaves it unstated joins the library with no length (006, REQ-6).
- [ ] **REQ-5 (No tags)**: A FLAC with no Vorbis comments must still join the library and play, with
      every tag missing.
- [x] **REQ-6 (ID3 in front)**: Some programs put an ID3 tag before the FLAC data. Such a file must be
      read by its own Vorbis comments, and the ID3 tag ignored.

**Playback**

- [x] **REQ-7 (Playback)**: A FLAC of 16 or 24 bits, up to 48 kHz, must play, seek and join the queue
      like an Opus song, mixed with other formats in the same album or queue.
- [ ] **REQ-8 (Beyond the phone)**: A FLAC the phone cannot decode, such as one of a higher sample
      rate, must be skipped with the notice of 010 (REQ-5). It is still listed in Library.
- [ ] **REQ-9 (Gain)**: The track and album gain must be read from `REPLAYGAIN_TRACK_GAIN` and
      `REPLAYGAIN_ALBUM_GAIN`, matched to R128 by the rule of 012 (REQ-10), and the song levelled by
      the rules of 010, whatever its bit depth.

**Interface**

- [x] **REQ-10 (Interface)**: Before any code, spec `002` must gain `info_format_flac` in its table of
      texts, and the app must then follow it (Article XIV). Its REQ-52 and REQ-54, as 012 leaves
      them, already say the rest: the format is the song's own, and an album of mixed formats lists
      each once. A FLAC's tags appear under their names as written, as those of Opus do.

### Non-Functional & Operational Requirements

- [x] **NFR-1 (Pure Kotlin)**: The reader must run on the JVM with nothing from Android (Article V).
- [x] **NFR-2 (Only the start)**: Tags, cover and length must be read without reaching the audio.
- [x] **NFR-3 (Bad files)**: A file that is empty, is not FLAC, or is cut short before its audio must
      count as unreadable (006): never a crash, an endless wait or partial tags passed off as
      complete. A length written in the file must never make the reader reserve more memory than the
      file holds.
- [x] **NFR-4 (One bad tag)**: A broken cover, or one tag with invalid text, must not lose the other
      tags of the file.
- [x] **NFR-5 (Other formats unchanged)**: Songs already scanned must keep their data, with no rescan
      from scratch.

## Fixtures

Made from two fixtures of 003: their audio converted to 16-bit FLAC, then tagged by Perceptor's
`music_tag.py` with the same song data and cover.

| Fixture | Source | Proves |
| :-- | :-- | :-- |
| `compilation.flac` | `compilation.opus` | Several `ARTISTS`, compilation, cover, no gains |
| `second_disc.flac` | `second_disc.opus`, given a track gain of `-6.52 dB` and an album gain of `-7.10 dB` | Several genres, disc 2, a typographic apostrophe, ReplayGain, length |

Article IX asks for files filed by Perceptor. These carry the tags its code writes but never went
through its filing: the exception the user accepted in 012, chosen again here. They are not put on
the phone, where the check uses real FLACs Perceptor filed. Malformed cases use damaged copies or
synthetic bytes.

## Android Surface Delta

None. Android 11 decodes FLAC itself, and no permission or component is added. If the plan finds that a
dependency is needed, this section is amended first.

## User-Facing Text

| Resource name | Text | Shown when |
| :-- | :-- | :-- |
| `info_format_flac` (new) | `FLAC` | Information of a FLAC, or of an album with one |
| `library_no_songs` (existing) | `No songs in your folders.` | The folders hold no playable song; the text comes from 012 |
| `scan_unreadable` (existing) | `%d file could not be read` / `%d files could not be read` | A FLAC is damaged |
| `play_song_failed` (existing) | `A song could not be played.` | A FLAC fails during playback, or the phone cannot decode it |

## Data Model Changes

None. The gains are kept already matched to R128 (REQ-9), in the columns that exist.

## Acceptance Criteria

Those on the phone use a test folder with FLACs Perceptor filed, such as the four by Daft Punk in
`Music-dev`, which are of 24 bits.

- [x] **AC-1**: `bin/test` passes a test that loads `compilation.flac` and reads title "Prelude"; the
      artists "Hagi" and "Furukawa Nobuo", apart, in that order and once each; album artist "Various
      Artists"; album "Hagi plays J.S.Bach"; track 1; disc 1; year 2006; genre "Classical";
      compilation yes; both gains missing; and a cover identical, byte for byte, to that of
      `compilation.opus`.
- [x] **AC-2**: `bin/test` passes a test that loads `second_disc.flac` and reads title
      "2285 Entr’acte"; artist "Dream Theater"; track 1; disc 2; year 2016; genres "Progressive
      metal", "Progressive rock", "Rock", "Rock opera", in that order; compilation no; a track gain of
      -11.52 dB and an album gain of -12.10 dB.
- [x] **AC-3**: `bin/test` passes a test that reads the length of `second_disc.flac` within 0.1 s of
      what `ffprobe` gives, and one showing that neither tags nor length take a byte of its audio.
- [x] **AC-4**: Given a folder with 24-bit FLAC and Opus songs, when it is scanned, then both appear in
      Library with cover and length, a FLAC plays and seeks, and a queue goes from one format to the
      other.
- [x] **AC-5**: Given a FLAC with a `REPLAYGAIN_TRACK_GAIN`, when it plays, then `bin/logcat` shows that
      gain less 5 dB.
- [x] **AC-6**: Given a FLAC, when its information is opened, then the format says "FLAC" and its other
      tags are listed under their own names; the information of an album with both formats says "FLAC,
      Opus".
- [x] **AC-7**: Given a library already scanned, when the new version is installed over it and scans,
      then the log counts the unchanged files as skipped, not read.
- [x] **AC-8 (failure)**: Given a copy of a FLAC cut inside its tags in a test folder, when it is
      scanned, then it counts as unreadable and the rest of the scan finishes.
- [x] **AC-9 (failure)**: Given a 96 kHz FLAC between two other songs of a queue, when its turn comes,
      then it either plays or is skipped with "A song could not be played.", and the queue goes on.
- [x] **AC-10 (failure)**: `bin/test` passes tests where an empty file, a text file, a copy of
      `compilation.flac` cut inside its tags, and a block that declares a length larger than the file
      each give "unreadable"; where a broken cover loses only the cover; where a FLAC with no Vorbis
      comments is read with every tag missing; and where one with an ID3 tag in front gives its
      Vorbis comments.
- [x] **AC-11**: `bin/test`, `bin/build` and `bin/lint` exit 0, and the reader's package has no
      `import android.`.

## Out of Scope

- **MP3 and M4A.** Specs 012 and 014.
- **Output in more than 16 bits, and a decoder of our own for high sample rates.** The user's decision
  above.
- **FLAC inside Ogg (`.oga`, `.ogg`).** Only `.flac` files.
- **Cue sheets.** A file is one song; Perceptor already cuts the disc images it files.
- **R128 gains, or a cover written as a tag, inside a FLAC.** Perceptor writes neither there.
- **Bit depth and sample rate in Information.** Perceptor's `PERCEPTOR_SOURCE_QUALITY` is already
  listed among the tags, though it describes the source, not the file.
- **Measuring the loudness of songs with no gain.** 004; whether it covers FLAC is decided there.
