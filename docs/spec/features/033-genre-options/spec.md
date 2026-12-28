---
title: Genre Options and Titles
spec_version: 0.1.0
created_at: 2026-12-28
last_updated: 2026-12-28
status: Approved
---

# SPEC: Genre Options and Titles (`spec.md`)

## Context & Goal

Two things the user asked for on 2026-12-28, about spec `002`:

- Home and Library are headed "Blaster", while Playlists and Settings say their own name. The icon already says which app it is.
- An artist and an album have an options button in their lists, and a genre has none. Once this ships, a whole genre can be played,
  shuffled, queued, sent to a playlist or used to start a radio without opening it.

The mockup already drew the button and the sheet of a genre, with no radio; no requirement asked for them and they were never built.
The radio of a genre does not exist: spec `009` left it out.

## Requirements

What the screens show is in spec `002`, REQ-70 (titles) and REQ-71 (genre options), as Article XIV asks. This spec says how they behave.

### Functional Requirements

- [ ] **REQ-1 (The songs)**: Play must start with the first available song in the order chosen in a genre's Tracks, and go on in it. Shuffle must do
      what an artist's does. Play next and Add to queue must keep that order.
- [ ] **REQ-2 (Genre radio)**: Must start with a random available song of the genre, followed by groups of up to 50 where between 20 and 25
      songs are of the genre and the rest are similar to it. When fewer of the genre are left, all of them must go in. Decided by the
      user on 2026-12-28: like an artist's radio, so that it brings other music and is not another Shuffle.
- [ ] **REQ-3 (Similar to a genre)**: Similar songs must be those outside the genre that have the genres which most go with it: the five
      that weigh most among its songs, as `009`, REQ-8, weighs them, without the genre itself. What is enough likeness is what `009`, REQ-9, says. With a
      genre that goes with no other, they must be the other songs by its artists.
- [ ] **REQ-4 (Variety)**: A group must hold at most 5 songs that share an artist, those of the genre included, and must not put two of
      them together when it can be avoided.
- [ ] **REQ-5 (A radio like the others)**: Everything else must be as in `009`, REQ-3 to REQ-5, REQ-7, REQ-11 and REQ-12: it replaces the queue,
      goes on by itself, never repeats a song, shows "Similar songs" as chosen, says so when there is nothing to add to the first song, and takes only what can be played.
- [ ] **REQ-6 (Brought back)**: A genre radio must come back with the last queue (`018`) and go on. If the genre is no longer in the
      library, its songs must come back as an ordinary queue.

### Non-Functional & Operational Requirements

- [ ] **NFR-1 (Fast)**: The radio of the largest genre of a library of 6,000 songs must sound within one second of the tap.
- [ ] **NFR-2 (The other radios the same)**: The radios of a song, an album and an artist must not change.

## Android Surface Delta

None.

## User-Facing Text

| Resource name | Text | Spanish | Shown when |
| :-- | :-- | :-- | :-- |
| `option_play_genre_radio` | `Play genre radio` | `Reproducir radio del género` | A genre's options |

The titles use `nav_home` and `nav_library`, which exist.

## Data Model Changes

None. The kind of the last queue is saved by its name, and gains one more; no table changes.

## Acceptance Criteria

- [ ] **AC-1**: Given the app open, when Home and Library are looked at, also with no folders, then their titles are "Home" and "Library" beside the
      icon, and Now playing still says "Blaster".
- [ ] **AC-2**: Given Genres as a grid and as a list, when a genre's options button is tapped, or the genre is held, then the sheet of 002, REQ-71, rises with its six
      entries in order and no heart or information.
- [ ] **AC-3**: Given that sheet, when each of Play, Shuffle, Play next, Add to queue and Add to playlist is chosen, then it takes the genre's songs, and
      Play follows the order of the genre's Tracks tab, also after changing it.
- [ ] **AC-4**: Given that sheet, when Play genre radio is chosen, then a song of the genre sounds within a second, the queue holds songs of the genre
      and others, and "Similar songs" shows as chosen.
- [ ] **AC-5**: Given a genre radio paused and the app's process ended, when the app is opened, then the same queue is there and it goes on adding songs.
- [ ] **AC-6 (failure)**: Given a genre with one song and nothing similar to it, when its radio is chosen, then a notice says so and the queue does not
      change. Given a genre with no available song, its sheet does not open.
- [ ] **AC-7**: `bin/test` passes tests of the radio of a genre: how many of its own, which others, the limit per artist, no repeats, a genre that goes
      with no other, and its saving and coming back; and the tests of the other radios pass unchanged.
- [ ] **AC-8**: `bin/build`, `bin/test` and `bin/lint` exit 0.

## Out of Scope

- **An options button in the screen of a genre.** The user asked for it on each genre of the tab.
- **A heart for a genre.** An artist has none either.
- **The title of Now playing and of Blaster's lock screen.** They belong to no tab.
- **Likeness of the other radios.** NFR-2.
