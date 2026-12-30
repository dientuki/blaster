---
title: Crossfade
spec_version: 0.1.0
created_at: 2026-12-25
last_updated: 2026-12-26
status: Approved
---

# SPEC: Crossfade (`spec.md`)

## Context & Goal

Today each song ends before the next one starts. Between two songs there is whatever silence the files
carry at their edges, which breaks a mix, a radio or a shuffled queue.

Once this ships, the user can have the end of a song and the start of the next one sound at the same
time, one fading out while the other fades in, for a number of seconds they choose. Records made to be
heard as one piece are spoiled by this, so a separate choice leaves albums without it.

Crossfade was out of the first scope of `docs/discovery.md` for being the hardest part. The user widened
the scope on purpose on 2026-12-25, and its "Scope" now lists it. In `docs/spec/roadmap.md` it follows
`009` and `010`.

## Requirements

"Crossfade" is the overlap of the outgoing song and the incoming one. "The duration" is the number of
seconds chosen in Settings.

### Functional Requirements

**Settings** (where and how they are drawn: spec `002`, REQ-59)

- [x] **REQ-1 (On and off)**: The user must be able to turn the crossfade on and off. It is off at first.
- [x] **REQ-2 (Duration)**: The user must be able to choose a duration from 1 to 12 seconds, one by one. It
      is 6 at first, so turning the crossfade on needs no other choice. Turning it off keeps the duration.
- [x] **REQ-3 (Off for albums)**: The user must be able to leave albums without crossfade (REQ-6) while
      the rest has it. Albums are left without it at first.
- [ ] **REQ-4 (Remembered)**: The three choices must survive closing the app and restarting the phone. A
      change applies from the next transition, without touching what sounds.

**Playing**

- [x] **REQ-5 (Overlap)**: With the crossfade on, when the current song is the duration away from its end,
      the next one in the queue must start from its beginning while the current one still sounds. The
      outgoing song fades to silence, reached at its end, and the incoming one rises to its own level,
      without an audible dip or jump in loudness halfway. If the user moves the position to a point nearer
      to the end than that, the crossfade lasts what is left of the song.
- [ ] **REQ-6 (Albums)**: With albums left out (REQ-3), there must be no crossfade between two songs of an
      album that is being played as an album, in its order. It is played as an album when the queue was
      made from the album itself: with Play or shuffle in its detail, Play in its options, or a song
      chosen in its detail. Only how the queue was made counts:
      - two songs of one album that follow each other in a queue made from a playlist, Favorites, Tracks,
        a genre's tracks, History or a radio do crossfade;
      - with shuffle on, an album crossfades too, and stops doing so when shuffle is turned off;
      - songs of other albums added to an album's queue crossfade into it, out of it and between
        themselves;
      - a remembered queue (spec `018`, REQ-6) made from an album is still one after closing the app or
        restarting the phone.
- [ ] **REQ-7 (Changes by hand)**: Next, previous and choosing a song or a list must cut at once, as
      today, also in the middle of a crossfade: both songs stop, and the chosen one starts at its own
      level. Next and previous count from the incoming song, which is the current one (REQ-8). The
      crossfade happens only when a song reaches its end by itself.
- [ ] **REQ-8 (What is shown)**: From the moment the incoming song starts, it must be the current song
      everywhere: Now playing, the mini player, the queue, the media notification, the lock screen and
      the widget, with its own position and length. It enters History then, and it is the one the
      remembered queue keeps.
- [x] **REQ-9 (Each song keeps its gain)**: Both songs must be levelled by their own track gain (spec
      `010`, REQ-1 to REQ-3), during the crossfade and after it. Spec `020` (REQ-4, NFR-2) gives the songs of an
      album played as an album their album gain instead.
- [x] **REQ-10 (Short songs)**: A crossfade must never last more than half of either of the two songs. When
      the length of one of them is not known, there is no crossfade between them.
- [ ] **REQ-11 (Last song)**: The last song of a queue must play to its end at its own level. A queue that
      goes on, as a radio does (spec `009`), crossfades into the songs added.

### Non-Functional & Operational Requirements

- [x] **NFR-1 (Off is as before)**: With the crossfade off, and at the transitions left out by REQ-6,
      REQ-10 and REQ-11, playback must behave as it does today.
- [x] **NFR-2 (Locked phone)**: Crossfades must happen the same with the app closed from recents, the
      screen off and the phone locked, for a long queue.
- [ ] **NFR-3 (Interruptions)**: Pausing, a call, headphones unplugged or another app taking the sound
      during a crossfade must silence both songs at once, except a pause with the fade out of spec `040` on, which fades
      both as one. When playback goes on, only the incoming song
      sounds, at its own level. Moving the position during a crossfade moves the incoming song, and the
      outgoing one stops.
- [ ] **NFR-4 (The next song cannot be played)**: The current song must be heard whole, at its own level,
      before anything else happens. Then a missing or damaged song is skipped with its notice (spec
      `010`, REQ-5), and one whose folder is out of reach pauses playback (spec `007`, REQ-11).
- [ ] **NFR-5 (SD card out)**: Taking out the SD card during a crossfade must not crash the app. If only the
      outgoing song was on it, the incoming one goes on; if the incoming one was, playback pauses on it.
- [ ] **NFR-6 (Every format)**: Any two songs the library plays must crossfade into each other,
      whatever their formats, sample rates or channel counts.
- [ ] **NFR-7 (One player)**: The buttons of the notification, the lock screen, the widget, headphones and
      a watch must keep working during and after a crossfade, and Bluetooth and the system must see one
      player. The media notification must not flicker or disappear.
- [x] **NFR-8 (Followable)**: `bin/logcat` must show each crossfade, with both songs and how long it lasts,
      and, with the crossfade on, each transition without one and why.

## Android Surface Delta

| Kind | Change | Article |
| :-- | :-- | :-- |
| Permission | None | III, IV |
| Component | None in the manifest; the playback service changes how it plays | VII |
| Dependency | None expected: Media3, already used | IV, X, XIII |
| Minimum API | Nothing above API 30 | IV |

## User-Facing Text

The strings of the three Settings controls are in spec `002`, which is the only source of the interface
(Article XIV): `settings_crossfade`, `settings_crossfade_duration`, `crossfade_seconds` and
`settings_crossfade_albums`. A next song that fails uses the notices that exist (NFR-4). No other text.

## Data Model Changes

**No schema change.** The three choices are preferences, not Room data. The remembered queue (spec `018`)
already stores what kind of queue it is, as text; "made from an album" is one more value of it. The
tables, the version of `PlaylistDatabase` (3) and its migrations stay as they are, and a queue saved
before this feature is read as before.

## Acceptance Criteria

- [x] **AC-1**: Given the app without these choices ever touched, when the user opens Settings, then
      Crossfade is off, its duration is 6 s and "Off for albums" is on; and when a song ends, the next one
      starts after it, as before.
- [ ] **AC-2**: Given the crossfade on at 8 seconds and two songs of different albums in the queue, when the
      first is 8 seconds from its end, then the second starts, both are heard, the first fades out, and
      Now playing, the notification and the widget show the second.
- [x] **AC-3**: Given the crossfade on and "Off for albums" on, when the user taps Play on an album, then
      its songs follow each other with no overlap; with shuffle turned on, or with "Off for albums" off,
      they overlap.
- [x] **AC-4**: Given an album playing as in AC-3, when the app is closed, the phone restarted and playback
      resumed, then its songs still follow each other with no overlap.
      *Seen on the emulator with Android 11, 2026-12-30.*
- [x] **AC-5**: Given "Off for albums" on and two songs of one album next to each other in Favorites,
      when the first ends, then they crossfade.
- [x] **AC-6**: Given the crossfade on, when the user taps next in the middle of a song, and again during a
      crossfade, then what sounds stops at once and the next one starts at its own level.
- [x] **AC-7**: Given the three choices changed, when the phone is restarted, then Settings shows them as
      they were left; and turning the crossfade off and on keeps the duration.
      *Seen on the emulator with Android 11, 2026-12-30.*
- [x] **AC-8**: Given a crossfade sounding, when the user pauses, or a call comes in, then both songs stop;
      when playback goes on, only the incoming one sounds, at its own level.
      *Seen on the emulator with Android 11, 2026-12-30.*
- [x] **AC-9**: Given a damaged file as the next song, when the current one reaches its end, then it is
      heard whole, the notice appears and the song after the damaged one plays.
- [x] **AC-10**: Given a crossfade sounding between a song on the SD card and one on internal storage, when
      the card is ejected, then the app does not crash and does what NFR-5 says.
      *Seen on the emulator with Android 11, 2026-12-30.*
- [x] **AC-11**: Given the crossfade on and the last song of a queue, when it ends, then it is heard to the
      end at its level and playback stops.
- [x] **AC-12**: Given the crossfade on, the phone locked and a mixed queue of Opus, MP3, FLAC and M4A
      songs, when it plays for 20 minutes, then the music never stops and `bin/logcat` shows a crossfade at
      every transition, with the gain of each song.
- [x] **AC-13**: `bin/test` passes tests of when a transition crossfades and for how long: the crossfade
      off, a mixed queue, an album in order, an album shuffled, two songs of one album in a playlist, a
      song of another album added to an album's queue, a song shorter than twice the duration, one with no
      known length, a position moved near the end and the last song of the queue; and that a remembered
      album queue comes back as one.

## Out of Scope

- **Fade on pause, play or stop.** Not part of the crossfade; spec `040` brings the one on pause and play.
- **Fade in of the first song or fade out of the last.** There is nothing to cross with.
- **Gapless playback.** Joining two songs with no silence and no fade is another feature; with the
  crossfade off, transitions are as they are today. Spec `020` brings the end of Opus songs.
- **Trimming silence or finding the beat.** The overlap starts by time alone.
- **Choosing the shape of the fade, or a duration per album or playlist.** One duration for all.
