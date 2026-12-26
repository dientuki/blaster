---
title: Sorting
spec_version: 0.2.0
created_at: 2026-12-25
last_updated: 2026-12-26
status: Draft
---

# SPEC: Sorting (`spec.md`)

## Context & Goal

Library and the screen of a genre have a sort button that does nothing (spec `002`, REQ-21). Every list is
by name: with 5,941 songs, there is no way to see the albums by year, or what came last beyond the 7 albums
of Recently added.

Once this ships, that button orders the current tab and the choice is remembered. In Artists and Genres it
reverses the order by name; in Albums and Tracks it opens a short menu. What depends on the order follows it:
the headings, the bubble of the fast scroll, and the queue that a song tapped in Tracks makes. The orders are
few on purpose, by the user's decision on 2026-12-26.

It delivers "sorting of the views", in the "Scope" of `docs/discovery.md`, of which spec `002` drew only the
button. The data is already there: the year comes from the tags, and spec `019` (REQ-6) gave each song the
date it was added.

The interface belongs in spec `002` (Article XIV). While this is a draft, what is proposed for it is written
here; once decided, it moves there, with the mockup, before this is approved. It touches REQ-21, REQ-25,
REQ-46 and REQ-50 of `002`, and takes sorting out of the inert controls.

## Requirements

### Functional Requirements

**Choosing**

- [ ] **REQ-1 (Artists and Genres)**: Must be ordered by name only. The sort button must open no menu: each tap
      turns the list from A-Z to Z-A and back, at once.
- [ ] **REQ-2 (Albums and Tracks)**: The sort button must open a small menu under it, like that of "When the
      queue ends", with the orders of REQ-5 and REQ-6. The chosen one is highlighted, with an arrow for its
      direction. Choosing another reorders the list at once; choosing the same one again reverses it.
      [NEEDS CLARIFICATION: in which direction do Year and Date added start: newest first, as proposed?]
- [ ] **REQ-3 (Where)**: Artists, Albums, Genres and Tracks of Library, and Artists, Albums and Tracks of a
      genre, must sort, each as its kind does in Library.
      [NEEDS CLARIFICATION: also the albums of an artist, which have no sort button today? And Favorites and
      the user's playlists, which have an order of their own?]

**The orders**

- [ ] **REQ-4 (No other orders)**: Artists and Genres offer only name: number of songs was left out by the
      user, as adding nothing.
- [ ] **REQ-5 (Albums)**: Must offer: name, year, date added. An album is as new as its newest song (spec
      `019`, REQ-5).
- [ ] **REQ-6 (Tracks)**: Must offer: name, date added.
- [ ] **REQ-8 (Ties)**: Entries that tie must follow each other by name, always in the same order. By date
      added, the date of the file decides first (spec `019`, REQ-6), so Albums agrees with Recently added.
- [ ] **REQ-9 (Missing data)**: Entries without the value of the order, such as an album with no year, must go
      last, in both directions.
- [ ] **REQ-10 (Articles)**: [NEEDS CLARIFICATION: does "The Beatles" go under T, as today, or under B? If
      under B, also "Los", "Las", "El", "La"?]

**What follows the order**

- [ ] **REQ-11 (Headings)**: By name, headings must be the initial letters, as today, in the order of the list:
      from Z to A, Z comes first.
      [NEEDS CLARIFICATION: by year or date added, are there headings too (the year or decade; the month and
      year added), or none?]
- [ ] **REQ-12 (Fast scroll)**: The bubble must say the initial of the name, the year of release, or the month
      and year added, as `002`, REQ-50 already asks.
- [ ] **REQ-13 (The queue)**: Tapping a song in Tracks must make a queue in the order shown. Changing the order
      afterwards must not change the queue that is playing.
- [ ] **REQ-14 (Scroll position)**: Choosing another order must take the list to its start. Opening an entry
      and going back must keep the order and the position.

**Remembering**

- [ ] **REQ-15 (Kept)**: The choice must survive closing the app and restarting the phone.
      [NEEDS CLARIFICATION: one choice per tab, as proposed? Does a genre share Library's, or have its own,
      as its grid or list does?]
- [ ] **REQ-16 (At first)**: Every list must start by name, from A, as today.

### Non-Functional & Operational Requirements

- [ ] **NFR-1 (Quick)**: With the user's 5,941 songs, changing the order must not stall the screen.
- [ ] **NFR-2 (Scans)**: A scan that adds music must put it in its place, without changing the chosen order or
      sending the list back to its start.
- [ ] **NFR-3 (Missing music)**: Greyed music (`002`, REQ-43) must keep its place in every order.

## Android Surface Delta

None.

## User-Facing Text

Proposed; it moves to spec `002` once decided. `action_sort` (`Sort`) exists already.

| Resource name | Text | Shown when |
| :-- | :-- | :-- |
| `sort_name` | `Name` | Order of Albums and Tracks |
| `sort_year` | `Year` | Order of Albums |
| `sort_added` | `Date added` | Order of Albums and Tracks |

No failure reaches the user: if the choice cannot be saved, the order holds until the app closes.

## Data Model Changes

None. The choice is a preference, like that of grid or list.

## Acceptance Criteria

- [ ] **AC-1**: Given Albums, when the user chooses Year, then the albums reorder by year, those with no year
      are last, and dragging the scroll handle shows years.
- [ ] **AC-2**: Given Albums by Date added, newest first, then its first 7 albums are those of Recently added on
      Home, in the same order.
- [ ] **AC-3**: Given Tracks by Date added, when a song is tapped, then the queue goes on with the song shown
      below it; when the order is changed, then the queue stays as it was.
- [ ] **AC-4**: Given an order chosen, when the app is closed from recents and opened, then it is still chosen.
- [ ] **AC-5**: Given an order other than the first, when an album is opened and the user goes back, then the
      list is at the same place.
- [ ] **AC-6 (failure)**: Given Albums by Year, when the SD card is taken out, then its albums are greyed in the
      same places and nothing crashes; with the card back, they recover.
- [ ] **AC-7**: `bin/build`, `bin/test` and `bin/lint` exit 0, with tests of each order in both directions, ties,
      and missing values.
- [ ] **AC-8**: Given Artists, when sort is tapped, then no menu opens and the list goes from Z to A; tapped
      again, from A to Z. The same in Genres.

## Out of Scope

- **Filtering**, such as only FLAC or only a decade. Finding something by its name is spec `022`.
- **Sorting History, the queue, Folders and the list of playlists.** Their order is their meaning, or the
  lists are short.
- **Sorting the songs of an album.** They follow disc and track (spec `007`, REQ-3).
- **Orders by artist, album, duration or number of songs.** Left out on 2026-12-26: the lists stay short.
- **Orders by what was heard**, such as most played. That record belongs to spec `016`.
