---
title: Playlist Covers
spec_version: 0.1.0
created_at: 2026-12-28
last_updated: 2026-12-28
status: Approved
---

# SPEC: Playlist Covers (`spec.md`)

## Context & Goal

A playlist shows the cover of its first song that has one, so it looks like an album, and two playlists that start with the same album look the
same. Favorites shows a heart on a plain square and says nothing of the music in it.

Once this ships, the cover of a playlist is made of the first covers of its songs, up to four and none repeated. Favorites gets the same, with
its heart, unchanged, on top.

It is part of the "Playlists" item of the "Scope" of `docs/discovery.md`, which is not widened, and it is not a line of `docs/roadmap.md`. It
changes what spec `008`, REQ-7, says of the cover of a playlist.

By the user's decision on 2026-12-28 it also takes a small change that has nothing to do with covers: the heart of a favorite song with no known
duration, such as a greyed one the library does not know, no longer moves into the place of the duration (REQ-7).

## Requirements

What the screens show is in spec `002`: REQ-73 (how the covers are arranged), REQ-18, REQ-57, REQ-60 and REQ-74, as Article XIV asks. The mockup draws
every case under "Playlist covers". This spec says which covers are taken and when they change. The rule of the covers, the heart, the
arrangement and the fade between covers were decided by the user on 2026-12-28.

### Functional Requirements

- [x] **REQ-1 (Which covers)**: The cover of a playlist must be made of the first covers found going through its songs in the playlist's order,
      up to 4. Those of Favorites must be taken in the order Favorites is shown, last added first (`015`, REQ-8).
- [x] **REQ-2 (None repeated)**: The same picture must not appear twice, whether its songs are of one album or of several. A song whose picture is
      already taken is passed over and the next one is looked at, down to the end of the playlist.
- [x] **REQ-3 (Songs with no cover)**: A song with no cover must be passed over; the drawn cover never takes one of the places. Only a playlist
      where no song has a cover shows the drawn cover, whole, and Favorites its heart on a plain square, as today.
- [ ] **REQ-4 (Songs that cannot be played)**: A song that is unavailable must give its cover like any other, in colour, as long as its row shows
      one. Taking the SD card out must not change the cover of a playlist.
- [x] **REQ-5 (Always up to date)**: When songs are added, taken out or moved, or a scan changes their covers, the cover must follow by itself, in
      Playlists and on the playlist's screen.
- [x] **REQ-6 (Same in both places)**: A playlist must show the same covers, in the same places, in Playlists and on its own screen.

- [x] **REQ-7 (Hearts in one column)**: The hearts of a list of songs must be in one column, as `002`, REQ-74, says: in Tracks and the tracks of a
      genre, an album, a playlist, Favorites and the queue.

### Non-Functional & Operational Requirements

- [ ] **NFR-1 (Fluid)**: Playlists must open and scroll without stutter with 50 playlists, and so must a playlist of 1,000 songs that all share one
      cover, the case where every song is looked at (`008`, NFR-5; `015`, NFR-6).
- [ ] **NFR-2 (Nothing moves)**: While the pictures load, the cover must keep its size and move nothing around it (`002`, REQ-47).
- [ ] **NFR-3 (Failure)**: A picture that cannot be read must leave the drawn cover in its own place, and the others must be seen.

## Android Surface Delta

None.

## User-Facing Text

None. The covers are decoration, as today: TalkBack goes on reading the name of the playlist.

## Data Model Changes

None. The cover is worked out from the songs each time, not saved.

## Acceptance Criteria

On the phone, everything is done on Soundwave, with test songs in `music dev` (Article XV).

- [x] **AC-1**: Given a playlist whose songs have 5 or more different covers, when Playlists and the playlist are looked at, then both show the first
      4, whole, a quarter each: first and second on top, third and fourth under them.
- [x] **AC-2**: Given playlists with exactly 3, 2 and 1 different covers, then they look like those of the mockup: three parts cut from the centre,
      two halves, and the cover itself. Where two covers meet there is a short fade, not a hard edge.
- [x] **AC-3**: Given a playlist that starts with a whole album followed by songs of others, then the album's cover appears once.
- [x] **AC-4**: Given Favorites with songs of 4, 3, 2 and 1 different covers, then the heart is over them, as large and as red as before, in Playlists and on its screen;
      with all its songs taken out, then it is the heart on a plain square.
- [x] **AC-5**: Given a playlist open, when its first song is moved to the end, or taken out, then its cover changes without leaving the screen, and
      Playlists shows the same one on going back.
- [x] **AC-6 (failure)**: Given a playlist with songs in a test folder, when a song's file is taken away and a scan ends, then the song is greyed and
      the cover of the playlist does not change.
- [x] **AC-7 (failure)**: Given a playlist where no song has a cover, then it shows the drawn cover, whole; when one song with a cover is added,
      then that cover alone takes its place.
- [x] **AC-8 (failure)**: Given Favorites with songs that can be played and a greyed one with no duration, then its heart is right under the others
      and the place of its duration is empty; the same in a playlist that holds them. With songs of 3:47 and 12:05, the hearts are in line too.
- [x] **AC-9**: `bin/test` passes tests of REQ-1 to REQ-4: the order, the limit of 4, a picture repeated by the same album and by another, a repeated
      one before a new one far down the playlist, songs with no cover, unavailable songs, and a playlist with none.
- [x] **AC-10**: `bin/build`, `bin/test` and `bin/lint` exit 0.

## Out of Scope

- **Choosing the cover of a playlist by hand**, or a picture from the phone. The user asked for one that makes itself.
- **Covers that look alike but are not the same picture**, such as one saved at another size. They count as different: Blaster tells pictures apart
  by their content (`007`), not by how they look.
- **Artists, genres and mixes.** They keep the covers they have.
- **The sheet of Add to playlist.** It lists names, with no covers.
- **A cover for the playlist in the queue, the widget, the lock screen or the notification.** They show the cover of the song.
- **Hiding the time on Blaster's lock screen when the phone hides it.** Taken out by the user on 2026-12-28: each maker does it its own way, and no
  setting that Blaster can read in every phone was found. The 12 or 24 hour format goes on following the phone (`002`, REQ-22).
