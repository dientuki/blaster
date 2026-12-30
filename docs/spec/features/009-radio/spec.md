---
title: Radio
spec_version: 0.5.0
created_at: 2026-12-25
last_updated: 2026-12-30
status: Approved
---

# SPEC: Radio (`spec.md`)

## Context & Goal

The options of a song, an album and an artist (002, REQ-51, REQ-53 and REQ-55) offer "Play song
radio", "Play album radio" and "Play artist radio", and the menu for when the queue ends (002, REQ-30)
offers "Similar songs". All four are drawn and do nothing. The user can play only what they pick by
hand, one album or list at a time.

Once this ships, the user picks a song, an album or an artist, and Blaster plays music from the library
that resembles it, and goes on adding more while there is any. "Similar songs" is the same thing, by the
user's decision on 2026-12-25: the radio of the song that is sounding (since 2026-12-30, that of the last song of the queue, once it ends). Everything comes from the tags
already in the library, with no network.

It delivers entry 009 of `docs/spec/roadmap.md`, "Playlist from a song", with changes the user decided on
2026-12-25: it makes a queue and not a saved playlist, so it no longer needs 008, and it also starts from
an album or an artist. `docs/discovery.md` lists only the choice of what happens when the queue ends;
playing a radio is not in its scope, so approving this spec widens it on purpose.

## Requirements

"The origin" is the song, album or artist a radio starts from. The origin of "Similar songs" is
the last song of the queue. A radio keeps its origin until it ends.

### Functional Requirements

**Playing**

- [x] **REQ-1 (Song radio)**: Must play the chosen song from its beginning, followed by songs similar to
      it.
- [x] **REQ-2 (Album and artist radio)**: Must start with a random available song of the album or the
      artist, followed by songs similar to the album or the artist as a whole. The origin's own
      songs must have more priority than the rest and be spread among them. The first song does not count
      in these figures, decided by the user on 2026-12-25, and is not repeated:
      - **Album**: each group of 50 must hold as many of the album's songs as half the album, rounded up,
        and never more than 25. From an album of 11 songs, 6.
      - **Artist**: each group of 50 must hold between 20 and 25 of the artist's songs (40% to 50%).

      When fewer are left than those figures, all of them must go in: from an artist with 5 songs, the
      other 4 in the first group.
- [x] **REQ-3 (A queue)**: A radio must replace the queue, as Play does: its first song, followed by up to
      50 similar ones. Nothing is saved: it is not a playlist.
- [x] **REQ-4 (Goes on)**: When 5 songs or fewer are left after the current one, up to 50 new songs must be
      added at the end, similar to the origin and not to the song that sounds then. What sounds and the
      order of the songs already in the queue must not change.
- [x] **REQ-5 (No repeats)**: A radio must never add a song it has already added, nor one that is in the
      queue. When no similar song is left, it adds nothing more and ends with its last song. A song the user takes out of a radio does
      not come back to it (spec `044`, REQ-5).
- [x] **REQ-6 (Similar songs)**: Choosing "Similar songs" must change nothing in the queue: every song that is left must sound
      first. While the last song sounds, up to 50 songs similar to it, none of them in the queue, must be listed after it, as spec
      `034`, REQ-6 and REQ-7, says of what the other entries bring. When the first of them starts, the queue must become the radio of
      that last song, which goes on as REQ-4 and REQ-5 say. Example: with an album playing, choosing it on the third song of six lets
      the fourth, fifth and sixth sound, and then the similar ones. Changed by the user on 2026-12-30 (BUG-1): until then it replaced
      the rest of the queue at once, as decided on 2026-12-25. "Play song radio" and the others, asked for in the options of a song,
      album, artist or genre, still replace the queue at once (REQ-3).
- [x] **REQ-7 (The menu during a radio)**: While a radio plays, however it was started, the menu of 002,
      REQ-30 must show "Similar songs" as chosen. Choosing another entry must make the radio stop adding
      songs, and keep those already in the queue. Playing anything else ends the radio, and the menu goes
      back to "Stop".

**What is similar**

- [x] **REQ-8 (Likeness)**: Likeness must come mainly from shared genres. A genre counts more the earlier
      it is in the file, where Perceptor writes the most voted first, and the rarer it is in the library.
      Shared artists and close years raise it; a missing year neither raises nor lowers it. An album or an
      artist counts with the genres of all its songs, the most repeated weighing more.
- [x] **REQ-9 (Enough likeness)**: A song that resembles the origin too little must be left out, even if
      the radio ends up short. Likeness is measured against what the origin has: from a song with several
      genres, sharing only a common one such as "Rock" is not enough; from a song whose only genre is
      "Rock", it is.
- [x] **REQ-10 (Variety)**: Each group of up to 50 must hold at most 5 songs that share an artist,
      and must not put two of them together when it can be avoided. In an album or artist radio, the
      origin's own songs follow REQ-2 instead and do not count towards the 5. Two radios from the same origin must
      not be the same list.
- [x] **REQ-11 (Nothing similar)**: With an origin that has no genre, similar songs must be the others by
      its artists; "Unknown artist" and "Various artists" do not count as an artist. When there is no
      similar song, a notice must say so, and what sounds and the queue must stay as they were,
      and so must the choice in the menu. "Similar songs" looks for them only when the last song sounds: with none, the music
      stops when it ends, with no notice, as Continue with the album does (`034`, AC-11).
- [x] **REQ-12 (Available only)**: A radio must take only songs that can be played at the moment they are
      added (007, REQ-7), from any connected folder and of any format.

### Non-Functional & Operational Requirements

- [ ] **NFR-1 (Fast)**: With the user's library, about 6,000 songs, a radio must sound within one second of
      the tap, and adding songs must not interrupt the sound or make the interface stutter.
- [x] **NFR-2 (In the background)**: Songs must be added also with the app closed from recents and the
      phone locked, while playback lasts.
- [ ] **NFR-3 (Changes meanwhile)**: A scan, a removed folder or an ejected card during a radio must not
      stop it from going on with the songs that remain available. If the current song's folder is out of
      reach, playback pauses as in 007, REQ-11.
- [x] **NFR-4 (Offline)**: Likeness must be worked out on the phone, from the library's own data
      (Articles III and V).

## Interface

Spec `002` is the only source for the interface (Article XIV): its REQ-29, REQ-30, REQ-41, REQ-51, REQ-53
and REQ-55 say what this feature shows and does on screen. No drawn screen changes.

## Android Surface Delta

None. No permission, component or dependency is added, and no call above API 30 is needed.

## User-Facing Text

In the table of spec `002`: `radio_nothing_similar`, the notice of REQ-11.

## Data Model Changes

None. Genres in their order, artists and years are already in the database.

## Acceptance Criteria

- [x] **AC-1**: Given a song with several genres, when Play song radio is tapped in its options, then that
      song plays from its beginning with the screen still in place (002, REQ-66), and the queue lists up to 50 songs more, with no
      song twice.
- [x] **AC-2**: Given an album of 11 songs with similar music in the library, when its radio is played, then
      the first song is one of its own and the 50 added hold 6 others of the album, spread. Given an artist
      with more than 26 songs, then 20 to 25 of the 50 are theirs; given one with 5 songs, then the other 4
      are in. Played again, the queue is a different one.
- [x] **AC-3**: Given a radio with more similar songs available, when the user taps next until 5 songs are
      left, then the queue grows by up to 50, the song that sounds goes on without a cut, and none of the
      new songs was in the radio before.
- [x] **AC-4**: Given the same radio with the phone locked and the app closed from recents, when 5 songs are
      left, then the music goes on beyond the first 50.
- [x] **AC-5**: Given an album playing on its third song of six, when "Similar songs" is chosen, then the queue does not change and
      the other three songs sound; while the last one does, then the queue lists up to 50 similar songs after it, and the first of
      them follows with the menu still showing "Similar songs"; the same with shuffle on. When another entry is chosen during the last
      song, then the similar ones leave the queue.
      *Seen on the phone, 2026-12-30.*
- [x] **AC-6 (failure)**: Given music playing and a test song with no genre whose artist has no other song,
      when its radio is asked for, then the notice shows, and the song that sounds and the queue do not
      change.
- [x] **AC-7 (failure)**: Given songs on the SD card and in internal storage, when the card is out and a
      radio is played, then no song of the card is in the queue and the radio sounds.
      *Seen on the emulator with Android 11, 2026-12-30.*
- [x] **AC-8**: `bin/test` passes tests of REQ-8 and REQ-9 with a library where "Rock" is common: from a song
      with "Rock en español", "Punk rock" and "Rock", one that shares only "Rock" is left out and one that
      shares "Rock en español" is in; from a song whose only genre is "Rock", the other "Rock" songs are in.
- [x] **AC-9**: `bin/test` passes tests of REQ-2, REQ-3, REQ-4, REQ-5, REQ-10, REQ-11 and REQ-12: never more than 50 at
      once, nothing added with 6 left, later groups similar to
      the origin, no repeats over several groups until the similar songs run out, the
      limit per artist, the figures of REQ-2 for
      albums of 1, 11 and 100 songs and artists of 5 and 120, an origin with no genre, and no unavailable song.
- [x] **AC-10**: Given a radio started from a song's options, then the menu shows "Similar songs", and Shuffle
      and Random album are disabled; when "Stop" is chosen with more than 5 songs left, then none is
      added and the music ends with the queue. When an album is played instead,
      then Shuffle is enabled, the menu shows "Stop" and the queue holds only that album.
- [x] **AC-11**: Given the user's library, when a radio is played from Tracks, then it sounds within one
      second.
- [x] **AC-12**: `bin/build`, `bin/test` and `bin/lint` exit 0, and the merged release manifest gains no
      permission.

This feature reads no new tag, so it owes no new fixture (Article IX). The test song of AC-6 goes in a
folder made for the test, and only it is removed afterwards (Article II).

## Out of Scope

- **Saving a radio as a playlist.** The user chose a queue on 2026-12-25; 008 decides what can be sent to a
  playlist.
- **The other choices for when the queue ends**: Continue with the album, Random album and Repeat the queue.
  They have nothing to do with likeness and need their own spec.
- **Radio of a playlist or Favorites.** Their screens have no such entry in 002. That of a genre is in spec `033`.
- **Likeness by how the music sounds.** Nothing analyses the audio. Perceptor gives genres per album or per
  artist, so a ballad on a metal album still counts as metal.
- **Learning from what the user hears, skips or marks as favorite.** It needs a history that is kept, which
  Blaster does not have.
- **Telling two recordings of a song apart.** The same song on an album and on a compilation is two files,
  so a radio may hold both.
- **Going on with a radio after the playback service stops.** The queue is forgotten then (002, REQ-17).

## Bugs found

- **BUG-1** — **"Similar songs" does not wait for the end of the queue (REQ-6, as changed).** Reported by the user on 2026-12-30, and
  seen that day on the emulator with Android 11: with an album of six on its third song, choosing it in "When the queue ends" left
  that song and 15 similar ones, and the rest of the album never sounded. It was what REQ-6 asked for, against the name of the
  menu, so the requirement changed. **Fixed on 2026-12-30** and
  seen on the same emulator, also with shuffle on and with Stop chosen on the last song, and then on the phone (T015).
