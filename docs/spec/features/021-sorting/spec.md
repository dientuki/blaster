---
title: Sorting
spec_version: 0.7.0
created_at: 2026-12-25
last_updated: 2026-12-26
status: Approved
---

# SPEC: Sorting (`spec.md`)

## Context & Goal

Library and the screen of a genre have a sort button whose menu reorders nothing (spec `002`, REQ-21). Every list is
by name: with 5,941 songs, there is no way to see the albums by year, or what came last beyond the 7 albums
of Recently added.

Once this ships, that button orders the current tab and the choice is remembered. In Artists and Genres it
reverses the order by name; in Albums and Tracks it opens a short menu. The albums of an artist gain the button
too, and go by year. What depends on the order follows it:
the headings, the bubble of the fast scroll, and the queue that a song tapped in Tracks makes. The orders are
few on purpose, by the user's decision on 2026-12-26.

It delivers "sorting of the views", in the "Scope" of `docs/discovery.md`, of which spec `002` drew only the
button. The data is already there: the year comes from the tags, and spec `019` (REQ-6) gave each song the
date it was added.

The interface is in spec `002` (Article XIV): REQ-64 above all, and what changed for this in REQ-5, REQ-10, REQ-21,
REQ-25, REQ-46 and REQ-50. The mockup draws it.

## Requirements

### Functional Requirements

**Choosing**

- [ ] **REQ-1 (Interface)**: The sort button, its icons, its menu, the headings and the bubble of the fast scroll must
      work as spec `002` says (REQ-10, REQ-25, REQ-46, REQ-50 and REQ-64).
- [ ] **REQ-2 (Where)**: Artists, Albums, Genres and Tracks of Library, and Artists, Albums and Tracks of a
      genre, must sort, each as its kind does in Library; so must the albums of an artist.

**The orders**

- [ ] **REQ-3 (Artists and Genres)**: Must be ordered by name only. Number of songs was left out by the user, as
      adding nothing.
- [ ] **REQ-4 (Albums)**: Must offer: name, year, date added. An album is as new as its newest song (spec
      `019`, REQ-5).
- [ ] **REQ-5 (Tracks)**: Must offer: name, date added.
- [ ] **REQ-6 (Albums of an artist)**: Must be ordered by year only, newest first at the start; today they are by
      title. Decided by the user on 2026-12-26.
- [ ] **REQ-7 (Ties)**: Entries that tie must follow each other by name, always in the same order. By date
      added, the date the file had when first found decides first (`019`, REQ-6), so Albums agrees with Recently added.
      Only the year of an album is known, not its month or day.
- [ ] **REQ-8 (Missing data)**: Entries without the value of the order, such as an album with no year, must go
      last, in both directions.
- [ ] **REQ-9 (Articles)**: Must order a name as it is written: "The Beatles" goes under T, as today. Decided
      by the user on 2026-12-26.

**What follows the order**

- [ ] **REQ-10 (The queue)**: Tapping a song in Tracks must make a queue in the order shown. Changing the order
      afterwards must not change the queue that is playing.
- [ ] **REQ-13 (Playing an artist)**: The options of an artist (`002`, REQ-55) must take their songs album by album in
      the order their screen has at that moment: by year, newest or oldest first. Decided by the user on
      2026-12-26.
- [ ] **REQ-14 (Home does not follow)**: Recently added on Home must always be the 7 albums added last, newest first,
      whatever order is chosen in Library. Decided by the user on 2026-12-26.
- [ ] **REQ-11 (Scroll position)**: Choosing another order, or reversing it, must take the list to its start.
      Opening an entry and going back must keep the order and the position.

**Remembering**

- [ ] **REQ-12 (Kept)**: The choice must survive closing the app and restarting the phone. Each tab has its own.
      The tabs of a genre have theirs, apart from Library's and the same for every genre; the albums of an artist,
      one for every artist. Decided by the user on 2026-12-26.

### Non-Functional & Operational Requirements

- [ ] **NFR-1 (Quick)**: With the user's 5,941 songs, changing the order must not stall the screen.
- [ ] **NFR-2 (Scans)**: A scan that adds music must put it in its place, without changing the chosen order or
      sending the list back to its start.
- [ ] **NFR-3 (Missing music)**: Greyed music (`002`, REQ-43) must keep its place in every order.

## Android Surface Delta

None.

## User-Facing Text

In the table of spec `002`: `action_sort`, `sort_name`, `sort_year` and `sort_added`, which exist already, and
`sort_no_year`, `sort_a_to_z`, `sort_z_to_a`, `sort_newest_first` and `sort_oldest_first`, which are new.

No failure reaches the user: if the choice cannot be saved, the order holds until the app closes.

## Data Model Changes

None. The choice is a preference, like that of grid or list.

## Acceptance Criteria

- [x] **AC-1**: Given Albums, when the user chooses Year, then the albums reorder by year, newest first, under a
      heading per year, those with no year are last, under `No year`, and dragging the scroll handle shows years;
      when Year is chosen again, then the oldest come first and those with no year are still last.
- [x] **AC-2**: Given Albums by Date added, newest first, then its first 7 albums are those of Recently added on
      Home, in the same order, with no headings; when Albums is put by name, or oldest first, then Home shows the
      same 7 as before.
- [x] **AC-3**: Given Tracks by Date added, when a song is tapped, then the queue goes on with the song shown
      below it; when the order is changed, then the queue stays as it was.
- [x] **AC-4**: Given an order chosen, when the app is closed from recents and opened, then it is still chosen.
- [x] **AC-5**: Given an order other than the first, when an album is opened and the user goes back, then the
      list is at the same place.
- [x] **AC-6 (failure)**: Given Albums by Year, when the SD card is taken out, then its albums are greyed in the
      same places and nothing crashes; with the card back, they recover.
      *Seen on the emulator with Android 11, 2026-12-30.*
- [x] **AC-7**: `bin/build`, `bin/test` and `bin/lint` exit 0, with tests of each order in both directions, ties,
      and missing values.
- [x] **AC-8**: Given Artists, when sort is tapped, then no menu opens and the list goes from Z to A, with
      the arrow of the icon up; tapped again, from A to Z. The same in Genres.
- [x] **AC-9**: Given an artist with albums of several years, when their screen is opened, then the newest is first
      and those with no year are last; when sort is tapped, then no menu opens, the oldest is first, those with no
      year are still last, and another artist's albums follow the same order.
- [x] **AC-10**: Given Albums of Library by year, when a genre is opened for the first time, then its Albums are by
      name; when they are put by date added, then another genre's are too, and Library's are still by year.
- [x] **AC-11**: Given an artist whose screen is newest first, when Play is chosen in their options, then the queue goes
      from the newest album to the oldest, each in its own order; with the screen oldest first, the reverse.

## Out of Scope

- **Sorting Favorites and the user's playlists.** Favorites goes last added first, by the user's decision (spec
  `015`), and a playlist has the order the user gives it (spec `008`, REQ-11).
- **Other orders in the albums of an artist.** Only by year, by the user's decision on 2026-12-26.
- **Filtering**, such as only FLAC or only a decade. Finding something by its name is spec `022`.
- **Sorting History, the queue, Folders and the list of playlists.** Their order is their meaning, or the
  lists are short.
- **Sorting the songs of an album.** They follow disc and track (spec `007`, REQ-3).
- **Orders by artist, album, duration or number of songs.** Left out on 2026-12-26: the lists stay short.
- **Orders by what was heard**, such as most played. That record belongs to spec `016`.
