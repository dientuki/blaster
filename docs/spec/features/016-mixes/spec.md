---
title: Mixes
spec_version: 0.6.0
created_at: 2026-12-25
last_updated: 2026-12-31
status: Approved
---

# SPEC: Mixes (`spec.md`)

## Context & Goal

Spec `002` draws Home with a "For you" row of eight mixes (REQ-58). Since spec `019` it is the only made-up
row left: tapping a mix does nothing. The app does not know what a mix holds, and it keeps only the last time
each song started (019, REQ-4), so it cannot tell what is heard often from what was skipped once.

Once this ships, the user opens Home, opens a mix and hears a queue built from their own library, from
its tags and from what they have listened to. Nothing leaves the phone.

This spec delivers only that row and the record of what was heard that it needs, decided by the user on
2026-12-25. How the row, its cards and their sheet look is in spec `002` (Article XIV).

**Extended on 2026-12-31**, by the user: tapping a mix opens its songs in place of playing it, as the other covers of Home do (REQ-17).

`docs/discovery.md` lists neither mixes nor a record of each time a song was heard: approving this spec
widens the scope on purpose.

## Requirements

"Heard" always means what REQ-9 says. History takes a heard song once it is left (019, REQ-1). "Similar" is what spec `009` says
(REQ-8 and REQ-9). "Renewal" is what REQ-2 says. The rules of each mix were chosen by the user on 2026-12-25.

### Functional Requirements

**Every mix**

- [x] **REQ-1 (A queue)**: Play in the sheet of a mix or on its screen (REQ-17) must replace the queue with its songs, play
      the first and stay on the screen in view (002, REQ-66). No song is there twice, and only songs that can be played at that moment
      go in (007, REQ-7). It ends with its last song, and "Similar songs" can carry it on. Nothing is
      saved: it is not a playlist. Shuffle can be turned on, as 002, REQ-29 says for any queue
      but a radio (changed on 2026-12-28 for spec `034`). Until 2026-12-31 tapping the card did this too.
- [x] **REQ-2 (Renewal)**: The mixes must be made again each time the app is opened, in the sense of
      019, REQ-9 (closed from recents and opened, also when music went on playing meanwhile), and every 12 hours
      after that while the app goes on, for whoever listens all day without closing it. Between renewals a mix
      must keep its name, its picture and its songs in their order, and what its card says must be what
      plays. A renewal must change neither the queue nor what sounds, and one that falls due with Home on
      screen must wait until the user leaves it. A mix that is not there may appear between renewals, once it
      reaches its minimum. Refreshing Home makes them again too, at once and with Home on screen (spec `039`, added on
      2026-12-29).
- [x] **REQ-3 (Size)**: A mix must hold as many songs as its rule gives, up to 50. With fewer than 10 it must
      not be shown, and nothing is said about it. With none to show, the whole row must not be there, title
      included.
- [x] **REQ-4 (Picture)**: Each card must show a cover made of those of the songs in the mix, as spec `036` says
      (REQ-8). Until 2026-12-28 it was that of one album.
- [x] **REQ-15 (Options)**: Play next, Add to queue and Add to playlist in the sheet of a mix must do with
      its songs, in the mix's order, what they do with those of an album (002, REQ-53; 008, REQ-4 and REQ-5).
- [x] **REQ-17 (Seeing its songs)**: Tapping a mix must open its songs, as with the albums and playlists of Home, and play nothing. What the screen has is in
      spec `002` (REQ-92). It must hold the same songs, in the same order, as playing it from its sheet, and must not
      change while it is open, except as NFR-3 says. Added by the user on 2026-12-31.
- [x] **REQ-16 (No made-up mixes)**: No made-up mix may remain in the app, nor any `mock_` string.

**From the tags**

- [x] **REQ-5 (Genre)**: Must hold songs of one genre, picked at random and named in the card as the library
      writes it. Only a genre on the ID3 list the app already uses to name the numbered genres of an MP3 (012,
      REQ-6) can be picked, for songs of any format, so that rarities such as "Electro Indie Rock" never name
      a mix. Capitals, spaces and hyphens do not matter: "Hip Hop" is on the list as "Hip-Hop". It is picked
      among those that reach 10 songs, all with the same chance. A song counts if the genre is any of its own.
- [x] **REQ-6 (Decade)**: Must hold songs of one decade, by their album's year, picked at random and named in
      the card. The decade is any of those that reach 10 songs, all with the same chance. Songs with no year
      stay out.
- [x] **REQ-7 (Artist of the day)**: Must hold songs of one artist and songs similar to them, in the
      proportions of an artist radio (009, REQ-2 and REQ-10) but ending at 50. The artist must be the same from
      midnight to midnight, also after a renewal or closing the app, while the songs are renewed with the
      other mixes. Only refreshing Home changes the artist before midnight (spec `039`, by the user's decision on
      2026-12-29). The next day it must be another one, when there is another. It is picked at random among
      those with 5 songs or more that can be played, and is never "Unknown artist" or "Various artists".
- [x] **REQ-8 (Together)**: Must hold songs credited to two artists or more, picked at random. A song in a
      compilation counts only if it names several artists itself.

**From what was heard**

- [x] **REQ-9 (What counts as heard)**: A song must count as heard once half of its length has sounded.
      What is skipped by seeking has not sounded; pauses do not matter. It counts once each time it is
      played, so a song that is repeated counts again. A song whose length is not known counts when it
      reaches its end. The app must keep each time, with its moment, between runs, starting when this ships.
- [x] **REQ-10 (Because you played)**: Must open with a song heard lately, named in the card, followed by
      songs similar to it, as a song radio (009, REQ-1 and REQ-10) but ending at 50 in all. The song is picked at
      random among those heard in the 12 hours before the renewal; with none, among the last 30 different
      songs heard. A song that cannot be played, or with too few similar ones to reach 10, is not picked.
- [x] **REQ-11 (Never played)**: Must hold loose songs, picked at random, of albums of which nothing has been
      heard, at most 5 of each album. On a new install that is the whole library, and the mix is shown all
      the same.
- [x] **REQ-12 (Not heard in a while)**: Must hold songs, picked at random, heard at least twice and not in
      the last 90 days. It follows that the mix cannot appear until 90 days after this is installed.
- [x] **REQ-13 (On repeat)**: Must hold the songs heard at least 3 times in the last 30 days, most heard
      first; between two heard as often, the one heard last goes first.
- [ ] **REQ-14 (How long it is kept)**: What was heard must be kept forever, with no way to clear it.

### Non-Functional & Operational Requirements

- [ ] **NFR-1 (Outlives the library)**: What was heard must survive a wiped or rescanned library, an
      upgrade, the phone restarting, and a song taken away and brought back to the same place. Favorites, the
      playlists, the last queue and History must come through this upgrade untouched.
- [ ] **NFR-2 (Home stays quick)**: With the user's library, about 6,000 songs, making the mixes must not
      delay Home nor make it stutter; a mix not ready yet is shown when it is. That must hold too with
      years of songs heard.
- [ ] **NFR-3 (Missing music)**: With the SD card out or a folder removed, a mix must hold only what can be
      played, and one left with fewer than 10 songs must go away. With the card back, its songs return to it.
- [x] **NFR-4 (Offline)**: Everything comes from the library and the record of what was heard, with no
      network (Article III).
- [ ] **NFR-5 (Heard anywhere)**: A song must count as heard also with the app closed from recents and the
      phone locked, however it was started, and also when it ends or begins in a crossfade (spec `017`).
- [x] **NFR-6 (Playback first)**: Failing to save or read what was heard must neither stop the music nor
      show an error; it is written to the log. The mixes that need it are then not shown.

## Android Surface Delta

None.

## User-Facing Text

None new. The row's title and the names of the mixes are in spec `002` (`home_for_you` and `mix_*`), and so
are the options of the sheet. A mix that cannot be filled is not shown, so there is no message for it; a
song that fails and a folder out of reach use the notices of specs `010` and `007`.

`mix_decade` keeps its text but takes the number of the decade in place of a word: `%02ds mix`, as in "90s mix".
The strings `mock_album_dark_lighthouse`, `mock_genre_indie` and `mock_decade_nineties` are deleted (REQ-16).

## Data Model Changes

| Entity | Change | Nullable / default | Survives an upgrade? |
| :-- | :-- | :-- | :-- |
| Times heard, in the `playlists` database | New: one entry per time a song was heard, with the path of its file, as Favorites keeps it (015), and the moment | Not null | Yes: it raises that database's version, now 4, and ships a migration |

Each time is kept, and not a count, because REQ-12 and REQ-13 ask about periods. The table of History (019,
REQ-4) stays as it is: it holds what started, once per song, and this one what was heard. Once this is
installed, no older APK may be installed over it.

## Acceptance Criteria

- [x] **AC-1**: Given a library with several genres, when the user plays the genre mix, then between 10 and 50
      songs play, all of the genre in the card's name, with no song twice, and playback stops after the last.
- [x] **AC-2**: Given a song played past its half, when the app is closed from recents, its process ends and it
      is opened again, then "Because you played" is there, names a song heard before, and opens with it.
- [x] **AC-3**: Given nothing heard yet, when Home opens, then Because you played, Not heard in a while and
      On repeat are not shown, and Never played is.
- [x] **AC-4 (failure)**: Given songs on the SD card in a mix, when the card is taken out, then the mix
      holds none of them, and playing it shows no error.
      *Seen on the emulator with Android 11, 2026-12-30.*
- [x] **AC-5 (failure)**: Given songs with no year, when the decade mix is played, then none of them is
      in the queue.
- [x] **AC-6 (failure)**: Given no library folder, when Home opens, then the For you row is not there and
      the app does not crash.
- [x] **AC-7**: Given a mix, when Play next, Add to queue and Add to playlist are chosen in its sheet, then
      its songs go where each says, in the mix's order.
- [x] **AC-8**: Given a mix on screen, when it is played, then the queue matches the card, and going back to
      Home, turning the phone or coming back from another app shows the same cards.
- [x] **AC-9**: Given a mix playing, when the app is closed from recents and opened again, then the mixes are
      others, Artist of the day still holds mostly the same artist, and the queue and the song that sounds have
      not changed.
- [x] **AC-10**: Given Favorites, playlists, a last queue and History, when this version is installed over the
      previous one, then all four are intact.
- [ ] **AC-11**: Given the user's library, when the app opens, then Home shows and scrolls at once, with the
      mixes there or arriving after.
- [x] **AC-12**: `bin/test` passes tests of what each of the eight mixes holds: its rule, the limit of 50,
      the minimum of 10, no song twice and no unavailable song; for the genre, that one off the list is never
      picked and that "Hip Hop" can be; and, for those that use what was heard, songs just inside and just
      outside each period and count, and the last 30 songs when nothing was heard in 12 hours.
- [x] **AC-13**: `bin/test` passes tests of when a song counts as heard: just under and just over its half,
      with a seek past the half, played twice in a row, and with no known length.
- [x] **AC-14**: `bin/test` passes tests of when the mixes are renewed: not before 12 hours, once after them,
      and not while Home is on screen; and of the artist, the same through a day and another the next.
- [x] **AC-16**: Given a mix on Home, when its card is tapped, then its songs show under its cover and name, and what sounded goes on; tapping one of them
      plays the mix from it, and back returns to Home with the same cards.
      *Seen on the emulator with Android 11, 2026-12-31.*
- [x] **AC-15**: `bin/build`, `bin/test` and `bin/lint` exit 0, `grep -rn "mock_" app/src/main` returns
      nothing, and the merged release manifest gains no permission.

This feature reads no new tag, so it owes no new fixture (Article IX).

## Out of Scope

- **The other rows of Home and the History screen.** Spec `019`. They show what History holds: since 2026-12-26,
  what was heard past its half and then left (019, REQ-1).
- **Counting what History already holds.** It has neither how many times nor whether a song was skipped, so
  the mixes start from nothing: an album in History can still be in Never played.
- **How Home looks.** Spec `002`.
- **A mix that goes on by itself.** By the user's decision on 2026-12-25: "Similar songs" does that.
- **Clearing or limiting what was heard.** By the user's decision on 2026-12-25.
- **Favorites as a source.** Left out by the user on 2026-12-25.
- **Learning from skips.** Only what was heard counts.
