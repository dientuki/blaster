---
title: M4A Support
spec_version: 0.4.0
created_at: 2026-12-24
last_updated: 2026-12-24
status: Approved
---

# SPEC: M4A Support (`spec.md`)

## Context & Goal

An M4A in a library folder is invisible in Blaster, with no notice. The user asked for M4A on
2026-12-24, for the audio saved by programs that take it out of YouTube videos. After this ships, an
M4A with AAC, MP3, Opus or FLAC audio is scanned, shown and played like any other song, with every
separate value its tags hold.

This is **outside the scope** first written in `docs/discovery.md`, which said Opus. The user decided
to widen it, with one spec per format: 012 (MP3), 013 (FLAC) and this one. Approving it adds M4A to
that scope. It is built after 012, which prepares the app for more than one format.

M4A is an MP4 container. It usually holds AAC, and can also hold MP3, Opus or FLAC: Android 11 plays
all four itself. It can hold ALAC (lossless) too, for which the phone of record showed no decoder on
2026-12-24; ALAC is left out.

Files from those programs may carry few tags or none, no gain, and may be written in fragments, as
YouTube serves them. Perceptor can file M4A too: as read on 2026-12-24 in its
`services/worker/python/music_tag.py`, it writes several artists and several genres as separate
values, and `replaygain_*` gains.

## Decisions

Answered by the user on 2026-12-24:

- **ALAC is not listed.** The scan ignores it. No decoder is added to the app.
- **MP3, Opus and FLAC inside an `.m4a` are listed**, as AAC is (amendment of the same day).
- **The fixtures are made** as in 012 and 013, from the Opus ones with Perceptor's own tagging code.

## Requirements

### Functional Requirements

**Files and tags**

- [ ] **REQ-1 (Files)**: Every `.m4a` file with AAC, MP3, Opus or FLAC audio in the connected folders
      and their subfolders, whatever the case of the extension, must be scanned under the same rules
      as `.opus` (006).
- [ ] **REQ-2 (Other audio)**: An `.m4a` with any other audio, such as ALAC or a copy-protected one,
      must not join the library. It is not counted as unreadable and no notice is shown; the log says
      it was ignored.
- [ ] **REQ-3 (Tags read)**: The app must read, from the file itself, the same fields it reads from
      Opus (003, REQ-1): title, artists, album artists, album, track, disc, year, genres,
      compilation, cover, and track and album gain.
- [ ] **REQ-4 (Every value)**: A tag that holds several separate values must return every one, in file
      order. A value is never split on a separator, nor joined with another.
- [ ] **REQ-5 (Artists)**: The artists must be the values of the `ARTISTS` tag when it is there, and
      those of the standard artist tag otherwise.
- [ ] **REQ-6 (Same rules)**: Names, numbers, year, compilation, missing tags and the choice of cover
      must behave as in 003 (REQ-4 to REQ-8). Among several covers the first one is used.
- [ ] **REQ-7 (Numbered genres)**: A genre that the file stores as a number of the standard list must
      become its name, as in 012 (REQ-6).
- [ ] **REQ-8 (No tags)**: An M4A with no tags must still join the library and play, with every tag
      missing (006, REQ-6).
- [ ] **REQ-9 (Duration)**: The song's length must be the real one, also for a file written in
      fragments.

**Playback**

- [ ] **REQ-10 (Playback)**: A listed M4A, whole or in fragments, must play, seek and join the queue
      like an Opus song, mixed with other formats in the same album or queue. One exception: a file in
      fragments that carries no index of them plays, but moving its position bar may not work.
- [ ] **REQ-11 (Gain)**: The track and album gain must be read from `replaygain_track_gain` and
      `replaygain_album_gain`, whatever the case of the name, matched to R128 by the rule of 012
      (REQ-10), and the song levelled by the rules of 010. A file with no gain plays at its own level.

**Interface**

- [ ] **REQ-12 (Interface)**: Before any code, spec `002` must be changed as follows, and the app must
      then follow it (Article XIV):
      - Its table of texts gains `info_format_m4a`. REQ-52 and REQ-54, as 012 leaves them, already
        say that the format is the song's own and that an album of mixed formats lists each once.
      - REQ-52: an M4A's tags appear under the names Opus uses, so the track number and its total
        share a row as `TRACKNUMBER` and `TRACKTOTAL`. A tag that carries a name of its own, such as
        `PERCEPTOR_SOURCE`, keeps it; one with no equivalent appears under its MP4 code; one that is
        not text is not listed.

### Non-Functional & Operational Requirements

- [ ] **NFR-1 (Pure Kotlin)**: The reader must run on the JVM with nothing from Android (Article V).
- [ ] **NFR-2 (No audio read)**: The scan must not read the audio data to get the codec, tags or
      length, wherever in the file they are: an M4A may keep them after the audio.
- [ ] **NFR-3 (Bad files)**: A file that is empty, is not MP4, or lacks the part that describes its
      audio (such as an unfinished download) must count as unreadable (006): never a crash, an
      endless wait or partial tags passed off as complete. A length written in the file must never
      make the reader reserve more memory than the file holds.
- [ ] **NFR-4 (One bad tag)**: A broken cover, or one tag with invalid text, must not lose the other
      tags of the file.
- [ ] **NFR-5 (Other formats unchanged)**: Songs already scanned must keep their data, with no rescan
      from scratch.

## Fixtures

Made from two fixtures of 003: their audio converted to AAC.

| Fixture | Source | Proves |
| :-- | :-- | :-- |
| `compilation.m4a` | `compilation.opus`, tagged by Perceptor's `music_tag.py` | Several `ARTISTS`, compilation, cover, no gains |
| `second_disc.m4a` | `second_disc.opus`, tagged the same way, given a track gain of `-6.52 dB` and an album gain of `-7.10 dB` | Several genres, disc 2, a typographic apostrophe, ReplayGain |
| `fragmented.m4a` | The audio of `compilation.opus`, written in fragments with only a title and an artist | A downloaded file: length in fragments, few tags, no cover |
| `lossless.m4a` | The audio of `compilation.opus` as ALAC | A file that is ignored |

Article IX asks for files filed by Perceptor. These never went through its filing: the exception the
user accepted in 012 and 013, chosen again here. Only a copy of `lossless.m4a` is put on the phone,
for AC-8. Numbered genres and malformed cases use synthetic bytes or damaged copies.

## Android Surface Delta

None. Android 11 decodes AAC, MP3, Opus and FLAC itself, and no permission or component is added. If the plan finds that a
dependency is needed, this section is amended first.

## User-Facing Text

| Resource name | Text | Shown when |
| :-- | :-- | :-- |
| `info_format_m4a` (new) | `M4A` | Information of an M4A, or of an album with one |
| `library_no_songs` (existing) | `No songs in your folders.` | The folders hold no playable song, also when they hold only ignored M4A files; the text comes from 012 |
| `scan_unreadable` (existing) | `%d file could not be read` / `%d files could not be read` | An M4A is damaged |
| `play_song_failed` (existing) | `A song could not be played.` | An M4A fails during playback |

## Data Model Changes

None. The gains are kept already matched to R128 (REQ-11), in the columns that exist.

## Acceptance Criteria

Those on the phone use a test folder with M4A files the user downloaded from YouTube videos.

- [ ] **AC-1**: `bin/test` passes a test that loads `compilation.m4a` and reads title "Prelude"; the
      artists "Hagi" and "Furukawa Nobuo", apart, in that order and once each; album artist "Various
      Artists"; album "Hagi plays J.S.Bach"; track 1; disc 1; year 2006; genre "Classical";
      compilation yes; both gains missing; and a cover identical, byte for byte, to that of
      `compilation.opus`.
- [ ] **AC-2**: `bin/test` passes a test that loads `second_disc.m4a` and reads title
      "2285 Entr’acte"; artist "Dream Theater"; track 1; disc 2; year 2016; genres "Progressive
      metal", "Progressive rock", "Rock", "Rock opera", in that order; compilation no; a track gain of
      -11.52 dB and an album gain of -12.10 dB.
- [ ] **AC-3**: `bin/test` passes a test that loads `fragmented.m4a` and reads its title and artist,
      no cover, and a length within 0.1 s of what `ffprobe` gives.
- [ ] **AC-4**: `bin/test` passes a test showing that codec, tags and length take no byte of the audio
      data.
- [ ] **AC-5**: Given a folder with downloaded M4A and Opus songs, when it is scanned, then both appear
      in Library with length, an M4A plays and seeks, and a queue goes from one format to the other.
- [ ] **AC-6**: Given an M4A, when its information is opened, then the format says "M4A" and its tags
      are listed under the names of REQ-12.
- [ ] **AC-7**: Given a library already scanned, when the new version is installed over it and scans,
      then the log counts the unchanged files as skipped, not read.
- [ ] **AC-8 (failure)**: Given a copy of `lossless.m4a` in a test folder, when it is scanned, then it is not in
      Library, no unreadable file is counted, `bin/logcat` says it was ignored, and the rest of the
      scan finishes.
- [ ] **AC-9 (failure)**: Given a text file renamed to `broken.m4a` in a test folder, when it is
      scanned, then it counts as unreadable and the rest of the scan finishes.
- [ ] **AC-10 (failure)**: `bin/test` passes tests where an empty file, a text file, a copy of
      `compilation.m4a` cut inside its description of the audio, and a box that declares a length
      larger than the file each give "unreadable"; where a broken cover loses only the cover; and
      where an M4A with no tags is read with every tag missing.
- [ ] **AC-11**: `bin/test`, `bin/build` and `bin/lint` exit 0, and the reader's package has no
      `import android.`.
- [ ] **AC-12**: Given `.m4a` files that hold MP3, Opus and FLAC, when they are scanned, then they
      appear in Library with length, and each plays and seeks.

## Out of Scope

- **`.mp3` and `.flac` files.** Specs 012 and 013.
- **ALAC.** The user's decision above; playing it would take a decoder added to the app.
- **Other extensions (`.m4b`, `.m4p`, `.mp4`, `.aac`, `.webm`).** Only `.m4a` files, even when a
  program saves audio under another extension.
- **Downloading from YouTube.** Blaster has no network (Article III); it plays what is already on the
  phone.
- **Apple's Sound Check (`iTunNORM`).** Only ReplayGain is read.
- **Chapters and lyrics.** Nothing uses them.
- **Measuring the loudness of songs with no gain.** 004; whether it covers M4A is decided there.
