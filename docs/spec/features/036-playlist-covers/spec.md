---
title: Playlist Covers
spec_version: 0.3.0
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

**Extended on 2026-12-28**, by the user, once the first part was built and merged. Each mix of For you gets a cover made in the same way, in place of
that of its first song with one. And a cover made of several is made once, as one picture, and saved: until now the phone put it together again each time
it was drawn. That part is REQ-8 to REQ-14, NFR-4 to NFR-6 and AC-11 to AC-20. The boxes of the first part that are open again are those the new way of drawing
has to prove once more.

**Changed on 2026-12-28**, by the user, after seeing the mix "Never played" show one cover twice: it held the same artwork at two sizes, and the two
counted as different. A cover must not be repeated as it looks, whatever its file (REQ-2, AC-21). That day too, by the user: an album gives one
cover, also when its files carry different pictures (REQ-2, AC-22).

## Requirements

What the screens show is in spec `002`: REQ-73 (how the covers are arranged), REQ-18, REQ-57, REQ-58, REQ-60 and REQ-74, as Article XIV asks. The mockup draws
every case under "Playlist covers". This spec says which covers are taken and when they change. The rule of the covers, the heart, the
arrangement and the fade between covers were decided by the user on 2026-12-28.

### Functional Requirements

- [x] **REQ-1 (Which covers)**: The cover of a playlist must be made of the first covers found going through its songs in the playlist's order,
      up to 4. Those of Favorites must be taken in the order Favorites is shown, last added first (`015`, REQ-8).
- [x] **REQ-2 (None repeated)**: The same picture must not appear twice, whether its songs are of one album or of several. Two covers that look the same
      are the same picture, also when their files differ, as with one saved at another size or compressed again. And an album gives one cover: a song
      of an album already taken, by its title and its album artist (`007`), is passed over whatever its picture. Songs with no album are not
      one album. A song whose picture or album is
      already taken is passed over and the next one is looked at, down to the end of the playlist.
- [x] **REQ-3 (Songs with no cover)**: A song with no cover must be passed over; the drawn cover never takes one of the places. Only a playlist
      where no song has a cover shows the drawn cover, whole, and Favorites its heart on a plain square, as today.
- [x] **REQ-4 (Songs that cannot be played)**: A song that is unavailable must give its cover like any other, in colour, as long as its row shows
      one. Taking the SD card out must not change the cover of a playlist.
      *Seen on the emulator with Android 11, 2026-12-30.*
- [x] **REQ-5 (Always up to date)**: When songs are added, taken out or moved, or a scan changes their covers, the cover must follow by itself, in
      Playlists and on the playlist's screen.
- [x] **REQ-6 (Same in both places)**: A playlist must show the same covers, in the same places, in Playlists and on its own screen.

- [x] **REQ-7 (Hearts in one column)**: The hearts of a list of songs must be in one column, as `002`, REQ-74, says: in Tracks and the tracks of a
      genre, an album, a playlist, Favorites and the queue.

**The mixes**

- [x] **REQ-8 (Cover of a mix)**: The cover of a mix must be made as REQ-1 to REQ-3 say, from the songs it holds at that moment, in the mix's order. It has no
      heart. With songs that cannot be played left out of the mix (`016`, NFR-3), their covers are left out too.
      *Seen on the emulator with Android 11, 2026-12-30.*
- [x] **REQ-9 (Same in its sheet)**: The sheet of a mix must show the cover of its card.

**The saved picture**

- [x] **REQ-10 (Made once)**: A cover made of 2, 3 or 4 covers must be made once, as one picture, and saved; once it is there, that picture is what is drawn,
      also after closing the app. A cover of a single one is that cover, and nothing is made or saved.
- [x] **REQ-11 (One for every place)**: The picture must be made at the largest size any screen shows it, so that it is sharp in all of them, and the smaller
      places use the same one. The same covers in the same order must share one picture, whether they are of a playlist, Favorites or a mix. The heart of
      Favorites is not part of it: it is drawn on top.
- [x] **REQ-12 (Never an old one)**: The picture must be known by the covers it is made of and their order, not by the playlist. When a song is
      added to a playlist or to Favorites, taken out or moved, the covers must be looked at again: if they or their order change, another picture is made; if not,
      nothing is made and what is seen stays as it is.
- [ ] **REQ-13 (Until it is ready)**: While there is no saved picture, the place must show the covers put together on the spot, as the first part does, and the picture must be
      made meanwhile in the background. Changing one for the other must not be seen: no blink, no shift, no other colours or edges. It is the usual case of For you, whose
      mixes are others each time the app is opened (`016`, REQ-2). Decided by the user on 2026-12-28.
- [ ] **REQ-14 (In which order)**: In For you and in Playlists, the covers in sight that have no saved picture must be put together on the spot first; then the pictures of those
      out of sight must be made, in the order of the row or list; and last those of the ones in sight, each changed for its picture once it is there. How many are in
      sight must follow the screen, its size and its turning. One that comes into sight before its picture is ready must be put together on the spot, with no wait. Decided
      by the user on 2026-12-28.

### Non-Functional & Operational Requirements

- [ ] **NFR-1 (Fluid)**: Playlists must open and scroll without stutter with 50 playlists, and so must a playlist of 1,000 songs that all share one
      cover, the case where every song is looked at (`008`, NFR-5; `015`, NFR-6), and Home with its eight mixes.
- [x] **NFR-2 (Nothing moves)**: While the pictures load, the cover must keep its size and move nothing around it (`002`, REQ-47).
- [x] **NFR-3 (Failure)**: A picture that cannot be read must leave the drawn cover in its own place, and the others must be seen.
- [ ] **NFR-4 (Playback and screens first)**: Making and saving pictures must neither cut the music nor hold up a screen: Home, Playlists and a playlist open
      without waiting for them.
- [x] **NFR-5 (Not a loss)**: The saved pictures must be only a copy that can be made again. They must stay out of Android's backup (`031`) and of Export (`024`), and if
      Android or the user clears them, they must come back by themselves. When one cannot be saved, as with the storage full, the cover must go on being put together on the spot.
      One made with a picture that could not be read (NFR-3) must not be saved, so that the gap does not stay.
- [x] **NFR-6 (They do not pile up)**: Pictures that no playlist, Favorites or mix uses any more must be deleted without the user doing anything, at the latest the
      next time the app is opened. The mixes, which change each time the app is opened and every 12 hours (`016`, REQ-2), leave up to eight each time.

## Android Surface Delta

None.

## User-Facing Text

None. The covers are decoration, as today: TalkBack goes on reading the name of the playlist or of the mix.

## Data Model Changes

None in either database. Which covers are taken is worked out from the songs each time; the pictures made of them are files in private storage that can be made
again (NFR-5).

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
- [x] **AC-11**: Given mixes whose songs have 4 or more different covers, when Home is looked at, then each card shows the first 4 of its mix, arranged as in a playlist
      and with no heart, and its sheet shows the same.
- [x] **AC-12**: Given a playlist with 4 different covers already seen, when the app is ended and opened again, then its cover is there and no picture is made again.
- [x] **AC-13**: Given two playlists whose first 4 different covers are the same, in the same order, then one picture is saved for both; when a song that does not change them is added to
      one, or taken out, then none is made; when one that changes them is, then one is made. The same in Favorites.
- [x] **AC-14**: Given Playlists and Home with covers made of several, when a playlist loses all but one of its covers and is deleted afterwards, and the mixes are renewed, then after
      the next opening only the pictures in use are left.
- [x] **AC-15 (failure)**: Given saved pictures, when they are deleted with the app closed, then on opening it every cover comes back, and nothing crashes.
- [x] **AC-16 (failure)**: Given a playlist of 4 covers, one of which cannot be read, then the other three are seen with the drawn cover in the fourth place, and no picture is
      saved; when that cover can be read again, then after opening the app the four are seen.
- [ ] **AC-17**: Given 50 playlists, and Home with the mixes, when each is scrolled as in the check of 2026-12-28 (`tasks.md`, "Checked"), then Playlists has no larger share of late
      frames than it had then, and Home no larger than before this part. While pictures are made for the first time, the music does not cut.
- [x] **AC-18**: `bin/test` passes tests of how a picture is known: the same covers in the same order, in another order, one changed, and one, none and four of them; and of
      which saved ones are deleted: never one in use.
- [ ] **AC-19**: Given the app closed from recents, when it is opened on Home, then the cards of For you show their covers put together as soon as the row is there, with no wait for the
      saved pictures; and in a screen recording, frame by frame, the change to the saved picture is not seen, in a card, in Playlists and in the header of a playlist.
- [x] **AC-20**: Given the app closed from recents and more mixes than fit on the screen, when it is opened on Home and the row is not touched, then the log shows the pictures of the cards out of
      sight made first, in order, and those in sight after them; when the row is moved to its end as soon as it is there, then no card waits for its picture.
- [x] **AC-21**: Given a mix and a playlist whose songs carry the same artwork in two files of different sizes, and one other cover, then each shows two
      covers, the repeated artwork once; `bin/test` passes tests of which covers look the same.
- [x] **AC-22**: Given a playlist with songs of one album that carry two different pictures, and songs of another album, then it shows two covers,
      one of each album.

## Out of Scope

- **Choosing the cover of a playlist by hand**, or a picture from the phone. The user asked for one that makes itself.
- **Covers that are only similar**, such as two editions with a different title or colour, or the same artwork cropped in another way. They count
  as different. In the library, albums and songs keep the cover of their own file.
- **Artists and genres.** They keep the covers they have.
- **The sheet of Add to playlist.** It lists names, with no covers.
- **A cover for the playlist or the mix in the queue, the widget, the lock screen or the notification.** They show the cover of the song.
- **Hiding the time on Blaster's lock screen when the phone hides it.** Taken out by the user on 2026-12-28: each maker does it its own way, and no
  setting that Blaster can read in every phone was found. The 12 or 24 hour format goes on following the phone (`002`, REQ-22).
