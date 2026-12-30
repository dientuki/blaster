---
title: Collection Header
spec_version: 0.1.0
created_at: 2026-12-30
last_updated: 2026-12-30
status: Approved
---

# SPEC: Collection Header (`spec.md`)

## Context & Goal

An album and a playlist open under a header with their cover, what they are and the buttons that play them. A genre and an artist do not: their screens are only a name over tabs or albums, and to play or shuffle them the user has to go back to the list and open their options. A decade (`047`) is drawn like a genre, so it has the same gap.

Once this ships, an artist, a genre and a decade open under a header like that of an album. As the list goes down the header shrinks to one row that stays in sight, so Play, Shuffle and the options are always at hand; when it is small, three more covers come out from under the first. All three screens have it, so that none has a design of its own. The user asked
for it on 2026-12-30, after seeing the screen of a decade in Nori, and settled it over the moving mockup beside this file, `mockup.html`.

The same change gives albums a drawn cover of their own. Today whatever has no picture shows a note; the user wants the note for songs and, for albums, the disc that stands beside the number of albums in the small header.

Neither thing is in the "Scope" of `docs/discovery.md`: approving this spec widens it. It goes after `047`, whose screen of a decade it changes.

### What Blaster does today

Read in the code on 2026-12-30:

- In a genre, the title bar and the tabs slide away whole as the list goes down, and come back as soon as it goes up, wherever it is (`002`, REQ-26). Its title bar has sort, grid or list, and search. It has no options button (`002`, REQ-71).
- The screen of an artist has no tabs, only their albums, and its title bar stays. It has sort and grid or list, and neither search nor options.
- There is one drawn cover, a note on a dark square that is the same in both themes. It stands for songs, albums, artists, genres, playlists, what is playing and the widget, and also shows while a picture loads (`002`, REQ-47).

## Requirements

What the screens show is in spec `002`, as Article XIV asks: REQ-89 (the header) and REQ-47 (the two drawn covers), and what changes in REQ-10, REQ-26, REQ-27, REQ-55, REQ-69 and REQ-71. This spec keeps how it behaves. `docs/mockup/library.html` draws it, under "Header of an artist, a genre and a decade" and "With no cover"; `mockup.html`, beside this file, is the sketch the user settled it over.

### Functional Requirements

**The header**

- [ ] **REQ-1 (Where)**: The header of 002, REQ-89 must be in the screens of an artist, of a genre and of a decade, "No year" included, and work the same in all. The artist was added by the user on 2026-12-30. What is said here of tabs and of searching does not apply to an artist, whose screen has neither.
- [ ] **REQ-2 (Last line)**: The three genres of a decade must be those with most songs in it, or those there are, ties settled by name. The years of an artist or a genre must be those of its oldest and newest albums, or the one year if they are the same. With nothing to say, the line must be absent.
- [ ] **REQ-3 (Buttons)**: Play and Shuffle must do what the same entries of the options of that artist, genre or decade do, with the same songs, order and name of the queue, whichever tab is in view. The options button must open those same options.
- [ ] **REQ-4 (Shrinking)**: The header must shrink with the finger as the list goes down, not by itself.
- [ ] **REQ-5 (Growing back)**: It must grow only when the list is back at its top, with the finger too. Going up in the middle of the list must leave it small. Let go halfway, it must settle by itself into the nearer of the two sizes.
- [ ] **REQ-6 (Each tab)**: The size must follow the list in view: changing to a tab that is at its top must show it large, and to one further down, small. A screen that opens at a place kept from before (`002`, REQ-65) must show at once the size of that place, with nothing moving. A list too short to shrink it whole must keep it large, never halfway.

**The covers and the counts**

- [ ] **REQ-7 (Coming out)**: The three covers must come out once the header has finished shrinking, one just after another, in about 0.3 seconds. When it starts to grow they must go back under the first at once, in about 0.1 seconds, without holding back the growing.
- [ ] **REQ-8 (Which covers)**: They must be of albums of that artist, genre or decade, other than that of the large cover, and no two may look the same, as `036` tells it. For a decade, the newest albums go first; for an artist or a genre, those its cover would be taken from next, which for an artist is their own albums, newest first, before those where they only appear. With fewer, only those there are; with none, nothing comes out.
- [ ] **REQ-9 (Counts)**: The counts of the small header must appear and leave with those covers, also when no cover comes out.
- [ ] **REQ-10 (Play)**: Where Play becomes round, it must lose its word as the header shrinks and recover it as it grows. That Spanish has it round and English does not was chosen by the user on 2026-12-30: the Spanish word takes the room of the counts.

**When something else is going on**

- [ ] **REQ-11 (Search)**: Opening a search (`022`) must take the header away, and closing it must bring it back in the size of the list's place.
- [ ] **REQ-12 (Selecting)**: Starting a selection (`046`) must neither move nor resize the header, so that the entry being held stays under the finger. While it lasts its buttons must do nothing.
- [ ] **REQ-13 (Landscape)**: In landscape nothing must shrink or grow: the header is the small one from the start, in the title bar, with its covers already out, wherever the list is. The tabs must slide away little by little as the list goes down and come back as soon as it goes up. Turning the phone must keep the place of the list and show at once what belongs there. Chosen by the user on 2026-12-30, over a row of its own.

**Without a cover**

- [ ] **REQ-14 (Disc or note)**: The disc must stand for an album wherever its cover shows, and for an artist, a genre or a decade none of whose albums has a cover. The note must stay for songs, playlists, mixes, what is playing, both lock screens and the widget. Favorites keeps its heart.
- [ ] **REQ-15 (While it loads)**: What shows while a picture loads must be the same drawing that would show if there were none, so that a disc never turns into a note or the other way round.

### Non-Functional & Operational Requirements

- [ ] **NFR-1 (Smooth)**: Shrinking and growing must follow the finger without stutter in the user's largest artist, genre and decade, on a release build, and must cut no music.
- [ ] **NFR-2 (No moving effects)**: With Android's animations off, with Use eye candy off, or with the battery saver turning the effects off (`037`), the covers and counts of REQ-7 and REQ-9 must appear and leave at once. The size must still follow the finger, since that is scrolling.
- [ ] **NFR-3 (Missing music)**: With every song unavailable, the covers must be greyed and the three buttons dimmed, doing nothing (`002`, REQ-43). The counts must include greyed songs.
- [ ] **NFR-4 (Up to date)**: A scan that changes what is in view must change the counts, the last line and the covers without moving the list or changing the size of the header.
- [ ] **NFR-5 (Fits)**: The small header must not overlap or cut anything on the phone of record, in both languages, with a count of four digits, as the 2,196 songs of the user's 2000s. With the largest text of Android, if it does not all fit, covers must give way first.
- [ ] **NFR-6 (Spoken)**: TalkBack must read the counts in full, as "38 albums" and "421 songs", and Play by its word also when it is round. The covers say nothing.

## Android Surface Delta

None.

## User-Facing Text

These already exist: `action_play`, `action_shuffle` and `action_collection_options` for the buttons, and `album_count` and `song_count` for the counts, also when they are spoken.

| Resource name | English | Spanish | Shown when |
| :-- | :-- | :-- | :-- |
| `year_range` | `%1$d - %2$d` | `%1$d - %2$d` | The last line of an artist or a genre with albums of several years |

No new failure reaches the user: a cover that cannot be read shows the drawn one.

## Data Model Changes

None.

## Acceptance Criteria

On the phone, everything is done on Soundwave (Article XV), with test files in `music dev`.

- [ ] **AC-1**: Given an artist, a genre and a decade with several albums, when each is opened, then its header is large, with its cover, counts, last line and three buttons, and the title bar is as before.
- [ ] **AC-2**: Given each of them, when Play, then Shuffle, are tapped, on every tab if it has them, then the queue has the songs and the name that the same entry of its options gives, and the options button opens those options.
- [ ] **AC-3**: Given a long list, when it is dragged down slowly, then the cover shrinks with the finger and the text fades; when the row is small, then three covers and the counts come out, and only the list goes on moving.
- [ ] **AC-4**: Given the small header in the middle of the list, when the list is dragged up a little, then it stays small; when the list reaches its top, then the covers hide at once and it grows; when it is let go halfway, then it settles into one size.
- [ ] **AC-5**: Given Albums far down and Tracks at its top, when the tab is changed back and forth, then the header is small in the first and large in the second; when the user goes to Home and back to Library, then it is as it was left, with nothing moving.
- [ ] **AC-6**: Given a genre with one album and one with three, when their headers are small, then no cover comes out of the first and two out of the second, and both show the counts.
- [ ] **AC-7**: Given the phone in English, when the header is small, then Play has its word; given it in Spanish, then it is round, and says "Reproducir" again when large. Nothing overlaps in either, also with 2,196 songs. *Spanish, on the emulator or by the user.*
- [ ] **AC-8**: Given a genre open, when a search is opened, then the header goes away, and it is back on closing it; when an album is held, then the header is dimmed, its buttons do nothing and the album does not move.
- [ ] **AC-9**: Given an album whose songs have no cover, when it is seen in Library, in its own screen, its Information, its options and Statistics, then it shows the disc; its songs in Tracks and in the queue show the note, and so do Now playing and the widget.
- [ ] **AC-10**: Given an artist and a genre that have only that album, when they are seen in Library and opened, then they show the disc.
- [ ] **AC-11 (failure)**: Given an album whose saved cover can no longer be read, when it is seen, then the disc takes its place and nothing crashes.
- [ ] **AC-12 (failure)**: Given a genre with music only in a folder that is not connected, when it is opened, then its covers are greyed, its three buttons are dimmed and do nothing, and its counts are still there. *On the emulator, or by the user with the SD card.*
- [ ] **AC-13**: Given Use eye candy off, when the header shrinks, then the covers and counts appear at once, with no movement; the same with Android's animations off. *The second, on the emulator.*
- [ ] **AC-14**: Given an artist with an album of their own and a song in a compilation, when their screen is opened, then the counts are those Library shows for them, the large cover is that of their own album, and the one of the compilation comes out from under it.
- [ ] **AC-15**: Given a decade by year in the middle of its list, then the year in view stays right under the tabs until the next one takes its place; when the phone is turned to landscape, then the covers, counts and buttons are in the title bar, going down takes the tabs away and leaves the bar and the year, and going up a little brings the tabs back.
- [ ] **AC-16**: `bin/test` passes tests of the rules: the size for each place of a list, where it settles and that of a list barely longer than the screen, which covers come out with none, two and many albums and with two that look the same, the three genres of a decade with ties and with fewer, and the years of an artist and a genre with none, one and several.
- [ ] **AC-17**: `bin/build`, `bin/test` and `bin/lint` exit 0.

## Out of Scope

- **The headers of an album, a playlist and Favorites.** They stay fixed and large, as today; only the drawn cover of an album changes.
- **Search in the screen of an artist.** It has none today (`022`), and the header does not need it.
- **Library itself.** Its title bar and tabs go on sliding away (`002`, REQ-26), with no header: the whole library is shuffled from Tracks (`034`).
- **More than two columns in landscape.** The grids have two there too, as today.
- **A cover made of several in the large header.** It would repeat what comes out from under it, and the cover must be the one seen in Library.
- **A switch for the movement in Eye candy.** It follows Use eye candy, as the fade of the covers does.
- **The system's media card.** It goes on showing no picture when there is none (`002`, REQ-47).
