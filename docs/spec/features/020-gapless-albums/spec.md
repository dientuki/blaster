---
title: Gapless Albums
spec_version: 0.1.0
created_at: 2026-12-25
last_updated: 2026-12-26
status: Approved
---

# SPEC: Gapless Albums (`spec.md`)

## Context & Goal

Some records are one piece cut into songs: a live concert, a mix, a concept album. Played in order, the
cut should not be heard. Two things can give it away today. An Opus file is made of packets of fixed
length, so its last one is usually completed with filler, and the file says where the music really ends.
Media3 1.11.2, whose source was read on 2026-12-25, does not use that mark for `.opus` files, so the
filler is played: with the usual 20 ms packets, up to about 20 ms before the next song. And each song is
levelled by its own track gain, so two songs that were one passage can meet at different volumes.

Once this ships, an Opus song ends where its file says, and an album played in order is levelled as a
whole, keeping the differences in loudness its makers gave it. This matters with the crossfade on too:
albums are left without it at first (spec `017`, REQ-3).

It is outside the first scope of `docs/discovery.md`, and specs `012` and `017` left gapless playback
out. The user widened the scope on purpose on 2026-12-25. The album gain also reverses, for albums played
in order, the decision of spec `010` to use the track gain everywhere. **Its effect depends on the
files**: spec `004` found on 2026-12-24 that none of the 5,941 songs of the user's library carried R128
gains. Until `004` measures them, or files that carry an album gain arrive, that half changes nothing
heard in that library.

The end of Opus files depends on them too. Perceptor mostly copies YouTube's Opus audio without encoding it
again, and such files do not seem to declare their filler: on 2026-12-25 the 11 `.opus` songs of an album on
the user's computer, and the fixtures, declared none. Files encoded by `ffmpeg`, as Perceptor does from FLAC
or AAC, declared up to 13.5 ms in a test. Filler that a file does not declare cannot be told from music.

## Requirements

"Played as an album" means what spec `017`, REQ-6, says: the queue was made from the album itself, and
shuffle is off. A remembered queue made from an album (spec `018`) is still one.

### Functional Requirements

**The end of an Opus song**

- [ ] **REQ-1 (Real end)**: An `.opus` song must end at the point its file declares, with none of the
      filler after it heard before the next one, which must follow with no silence added between them. This
      holds in any queue, not only in an album. The last song of a queue may play its filler: nothing follows it.
- [x] **REQ-2 (Nothing lost)**: No music may be cut. Silence recorded as part of the song, at its start or
      its end, is music and stays.
- [x] **REQ-3 (End not credible)**: When the file declares no end, or one that would remove more than the
      filler of its last page, the song must be played whole, as today.

**The volume of an album**

- [x] **REQ-4 (Album gain)**: The songs of an album being played as an album must be levelled by their album
      gain instead of their track gain, whatever their format. Everything else keeps the track gain:
      an album with shuffle on, a playlist, Favorites, Tracks, a genre's tracks, History, a mix and a radio.
- [x] **REQ-5 (All or none)**: When any song the library holds of that album has no album gain, available
      or not, all its songs must be levelled by spec `010` as today: by their track gain, or at their
      original level without one. Chosen by the user on 2026-12-25, so two rules never meet inside a record.
- [x] **REQ-6 (Songs from elsewhere)**: A song of another album added to an album's queue must be levelled by
      its track gain, and must not change how the album's own songs are levelled.
- [x] **REQ-7 (When it changes)**: The gain must be chosen as each song starts and kept until it ends (spec
      `010`, REQ-4). Turning shuffle on or off applies from the next song.
- [x] **REQ-8 (Never louder)**: An album gain above 0 dB must leave the song at its original level, as spec
      `010`, REQ-3, says of the track gain.

**The specs it changes**

- [x] **REQ-9 (Specs in step)**: Before any code, spec `010` (REQ-1 and "Levelling by album" in its Out of
      Scope) and spec `017` (REQ-9 and "Gapless playback" in its Out of Scope) must point to this one.

### Non-Functional & Operational Requirements

- [x] **NFR-1 (Position and length)**: The length and position shown, moving the position, and the point where
      a crossfade starts must stay right with REQ-1, also after moving to the last second of a song.
- [x] **NFR-2 (Crossfade)**: A crossfade must behave as in spec `017`, each song keeping its own gain while
      both sound. With the crossfade on for albums too, REQ-4 still applies.
- [ ] **NFR-3 (Other formats)**: MP3, FLAC and M4A must join as they do today.
- [x] **NFR-4 (Damaged files)**: An Opus file cut short or damaged must not crash the app or stop the queue
      because of REQ-1; a song that cannot be played is skipped as in spec `010`, REQ-5.
- [ ] **NFR-5 (Locked phone)**: All of it must hold with the app closed and the phone locked.
- [x] **NFR-6 (Followable)**: For each song that starts, `bin/logcat` must show the gain, whether it is the
      album's or the track's, and the volume applied; and for each Opus file loaded, how much filler it
      declares, or that its end is not declared or not credible.

## Android Surface Delta

None. The manifest and `gradle/libs.versions.toml` are untouched, and nothing needs an API above 30.

## User-Facing Text

None. There is no setting, no notice and no change to any screen, so spec `002` and the mockup stay as they
are. A file whose end is not credible is not an error the user has to act on.

## Data Model Changes

None. The scan already keeps the album gain of every format, matched to R128, in the library database.

## Acceptance Criteria

The three `.opus` fixtures that exist are five-second cuts with no filler at their end, so they cannot prove
REQ-1 alone. This feature adds one: the last seconds of a song filed by Perceptor, with its original end.

- [x] **AC-1**: `bin/test` passes a test that reads the new fixture and finds the filler to remove, the same
      number of samples counted from the file by another tool; and none for `compilation.opus`,
      `second_disc.opus` and `r128.opus`.
- [x] **AC-2 (failure)**: `bin/test` passes tests of an Opus file with no declared end, one cut short, and one
      whose end would remove more than its last page's filler: in the three, nothing is removed.
- [x] **AC-3**: `bin/test` passes tests of which gain levels a song: `r128.opus`, with an album gain of +2 dB
      and a track gain of -10.5 dB, plays at volume 1 as an album and at about 0.30 in a playlist; and an
      album in order, shuffled, with one song lacking its album gain, and with a song of another album added.
- [ ] **AC-4**: Given an Opus album whose songs run into each other and whose files declare filler, with the crossfade off, when it plays in
      order through three joins, then no silence or click is heard that the original record does not have,
      and the log shows the filler of each song.
- [x] **AC-5**: Given an album whose files all carry an album gain, when it plays in order, then the log shows
      the album gain for each song; when shuffle is turned on in the middle of one, then its volume does not
      change and the next one uses its track gain.
- [x] **AC-6**: Given an album with one file without album gain, when it plays in order, then the log shows no
      album gain for any of its songs.
- [x] **AC-7**: Given an Opus song, when the position is moved to its last second, then it ends normally, the
      next one starts, and the position never passes the length shown.
- [x] **AC-8 (failure)**: Given a queue with an Opus file cut short between two good ones, when it plays with
      the phone locked, then the app does not crash and the third song is heard.
      *Seen on the emulator with Android 11, 2026-12-30.*
- [ ] **AC-9**: Given the crossfade on and "Off for albums" on, when an Opus album plays in order, then AC-4
      holds; and two songs of a playlist still crossfade.
- [x] **AC-10**: `bin/build`, `bin/test` and `bin/lint` exit 0, the merged release manifest gains no permission,
      and `app/schemas/` shows no change.

AC-5 and AC-6 need test files with album gains, put on the phone in a folder made for them.

Checked on 2026-12-26 on Soundwave, over `adb`, with such files. Still open: AC-4 and REQ-1, which only an ear can
tell (the log shows the filler of each song); AC-9, seen in the log (the album joins with no crossfade and two songs of a
playlist crossfade), which also asks for AC-4; AC-8 and NFR-5, with the phone locked (with it unlocked, the queue went
past the cut file and played the third song); and NFR-3, by ear (MP3, FLAC and M4A played one after another).

## Out of Scope

- **Measuring the album gain.** Spec `004`, REQ-5. Once built, its results go through REQ-4 and REQ-5.
- **MP3 and M4A files that do not say where their music starts and ends.** Media3 already uses that mark
  where the file carries it; guessing it could cut music.
- **Opus inside an M4A.** Only `.opus` files: the M4A container marks its end in another way.
- **Songs of different sample rates.** The phone may have to reopen its audio output between them. Songs of
  one album normally share theirs, and Opus always plays at 48 kHz.
- **Trimming recorded silence.** It is part of the song (REQ-2).
- **A setting for any of this.** Not asked for: the volume follows from how the queue was made.
