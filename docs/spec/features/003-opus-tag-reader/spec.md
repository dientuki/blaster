---
title: Opus Tag Reader
spec_version: 0.1.0
created_at: 2026-12-24
last_updated: 2026-12-26
status: Implemented
---

# SPEC: Opus Tag Reader (`spec.md`)

## Context & Goal

Blaster exists because Android flattens tags. A song by Seal and Mikey Dread with four genres
reaches a stock player as one artist and one genre, so it is missing from Mikey Dread's albums and
from three of its genres. Nothing in Blaster reads a file yet: spec 002 shows made-up music.

This spec delivers the reader the library scan (006) will call on every file: given a `.opus`, it
returns the song's tags with every value kept, its cover and its R128 gains. Nothing changes on
screen. It is still specified because `docs/spec/roadmap.md` gives it an entry, and because a tag
read wrong here is silent everywhere after. It also settles a question left open by 001: whether the
phone respects the output gain in the Opus header.

It delivers the tag part of "Plays Opus, honouring the full Opus standard" in the scope of
`docs/discovery.md`, and item 2 of its "Proposed spec order". The requirements rest on the user's
library, read on 2026-12-24: 5,941 `.opus` files filed by Perceptor, 5,183 with several `GENRE`, 276
with several `ARTISTS`, 863 in compilations, 204 with no genre, 5 with no cover, none with an R128
gain, all with a header gain of 0. R128 is read anyway, by the user's decision, so the reader is
ready when the files carry it.

## Requirements

### Functional Requirements

- [x] **REQ-1 (Tags read)**: Given an Opus file, the reader must return its title, artists, album
      artists, album, track number, disc number, year, genres, whether it belongs to a compilation,
      its cover and its R128 gains.
- [x] **REQ-2 (Every value)**: A tag that appears several times must return every value, in file
      order. A value is never split on a separator (`,`, `;`, `/`, `&`) nor joined with another.
- [x] **REQ-3 (Artists)**: The artists must be the `ARTISTS` values when there is at least one, and
      the `ARTIST` values otherwise. Perceptor may write a credit such as "Hagi performed by
      Furukawa Nobuo" in `ARTIST` and the two names in `ARTISTS`.
- [x] **REQ-4 (Names)**: Tag names must match whatever their case, as the Vorbis comment standard
      says. Values must keep their text exactly, accents and typographic signs included.
- [x] **REQ-5 (Numbers)**: Track and disc must be read from `3` and from `3/13`. The year is the
      first four digits of `DATE`, so `2005` and `2005-03-01` give the same. A value that is not a
      number counts as missing.
- [x] **REQ-6 (Compilation)**: A song belongs to a compilation only when `COMPILATION` is `1`.
- [x] **REQ-7 (Missing tags)**: A missing or empty tag must be reported as missing. The reader never
      invents a value, such as a title taken from the file name.
- [x] **REQ-8 (Cover)**: The cover must be the image embedded in `METADATA_BLOCK_PICTURE`, byte for
      byte, with its type (JPEG, PNG…). Among several pictures the front cover wins, and the first
      one if none is marked as front. A picture that is only a link counts as no cover.
- [x] **REQ-9 (R128 gains)**: `R128_TRACK_GAIN` and `R128_ALBUM_GAIN` must each be returned in
      decibels, negative values and fractions included. A value outside what RFC 7845 allows counts
      as missing. Playback does not use them yet.
- [ ] **REQ-10 (Header gain)**: Playback must apply the output gain in the Opus header. If the phone
      does not do it by itself, making it do so is part of this spec.

### Non-Functional & Operational Requirements

- [x] **NFR-1 (Pure Kotlin)**: The reader must run on the JVM with nothing from Android (Article V).
- [x] **NFR-2 (Only the start)**: The reader must stop at the end of the tags, never reading the
      audio: files will come through SAF, thousands at a time.
- [x] **NFR-3 (Bad files)**: A file that is empty, is not Opus or is cut short inside its tags must
      give one explicit "unreadable" result: never a crash, an endless wait, or partial tags passed
      off as complete. A length written in the file must never make the reader reserve more memory
      than the file really holds.
- [x] **NFR-4 (One bad tag)**: A broken cover, or one tag with invalid text, must not lose the other
      tags of the file.
- [x] **NFR-5 (Real fixtures)**: Every tag read must be tested on a real file filed by Perceptor
      (Article IX), cut to five seconds of audio with its tags and cover left byte for byte as
      Perceptor wrote them. The library is only read; the copies are cut outside it.

## Fixtures

By the user's decision on 2026-12-24, the repository keeps two songs of their library
(`/mnt/perceptor/Music`), five seconds each, with their tags and cover.

| Fixture | Source | Proves |
| :-- | :-- | :-- |
| `compilation.opus` | `Recopilaciones/Hagi plays J.S.Bach/01 Prelude.opus` | Several `ARTISTS` that differ from `ARTIST`, compilation, cover, unused `PERCEPTOR_*` tags |
| `second_disc.opus` | `Dream Theater/The Astonishing/2-01 2285 Entr’acte.opus` | Several genres, disc 2, no `ARTISTS`, a typographic apostrophe, no gains |
| `r128.opus` | A copy of `compilation.opus` edited with a standard tagging tool: cover and genre removed, `R128_TRACK_GAIN=-2688` and `R128_ALBUM_GAIN=512` added | R128 gains, no cover, no genre |

Perceptor writes no R128 gain, so `r128.opus` is the one fixture whose tags are not all its own.
Malformed cases use synthetic bytes or a damaged copy.

## Android Surface Delta

None.

If REQ-10 turns out to need a dependency (Media3's `libopus` extension is the fallback named in
`docs/discovery.md`), this section is amended before it is added.

## User-Facing Text

None. The reader has no screen. How an unreadable file is shown belongs to the library scan (006).

## Data Model Changes

None. Room enters with the library scan (006).

## Acceptance Criteria

- [x] **AC-1**: `bin/test` passes a test that loads `compilation.opus` and reads title "Prelude";
      artists "Hagi", "Furukawa Nobuo", not "Hagi performed by Furukawa Nobuo"; album artist
      "Various Artists"; album "Hagi plays J.S.Bach"; track 1; disc 1; year 2006; genre
      "Classical"; compilation yes.
- [x] **AC-2**: `bin/test` passes a test that loads `second_disc.opus` and reads title
      "2285 Entr’acte"; artist "Dream Theater"; track 1; disc 2; year 2016; genres "Progressive
      metal", "Progressive rock", "Rock", "Rock opera", in that order; compilation no.
- [x] **AC-3**: `bin/test` passes a test that loads `second_disc.opus` and reports both gains as
      missing.
- [x] **AC-4**: `bin/test` passes a test that reads the cover of `compilation.opus` as a JPEG
      identical, byte for byte, to the one an independent tool extracts from the original file.
- [x] **AC-5**: `bin/test` passes a test that loads `r128.opus` and reads its title, with cover and
      genres reported as missing.
- [x] **AC-6**: `bin/test` passes a test that loads `r128.opus` and reads a track gain of -10.5 dB
      and an album gain of +2 dB.
- [x] **AC-7 (failure)**: `bin/test` passes tests where an empty file, a file that is not Opus, a
      copy of `compilation.opus` cut inside its tags, and a tag that declares a length larger than
      the file each give "unreadable", without a crash.
- [x] **AC-8 (failure)**: `bin/test` passes a test where a file with a broken cover still returns
      all its other tags, with the cover missing.
- [x] **AC-9**: `bin/test` passes a test showing that reading `compilation.opus` takes no bytes past
      the Ogg page where its tags end.
- [x] **AC-10**: Given two temporary builds whose bundled clips differ only in the header gain, 0 dB
      and -20 dB, when each is played on the phone at the same volume, then the second sounds
      clearly quieter. The temporary clip is not committed.
      *Checked on the phone on 2026-12-24. Not repeated in the pass of 2026-12-25: it is judged by ear.*
- [x] **AC-11**: `bin/build` and `bin/lint` exit 0, and the reader's package has no `import android.`.

## Out of Scope

- **Adjusting the volume with the R128 gains.** No file carries them yet; 010 uses them.
- **Measuring loudness.** The reader returns what the file says and calculates nothing; 004 measures.
- **Showing real tags in the app.** 006 fills the library and 007 puts it on screen.
- **Song duration.** It is not a tag: it comes from the end of the file, which NFR-2 leaves unread.
  006 decides how to get it.
- **MusicBrainz ids, track and disc totals, and `PERCEPTOR_*`.** Nothing uses them yet. If 006 needs
  an id to tell two albums apart, it adds it.
- **Other formats.** FLAC, MP3 and M4A tags are outside the scope of `docs/discovery.md`.
- **Resizing covers.** 007 brings covers to the screens, the lock screen and the widget.
