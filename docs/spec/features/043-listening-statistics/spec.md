---
title: Listening Statistics
spec_version: 0.1.0
created_at: 2026-12-29
last_updated: 2026-12-29
status: Draft
---

# SPEC: Listening Statistics (`spec.md`)

## Context & Goal

Blaster has kept each time a song was heard since `016`, only to make mixes. History shows the last songs, once each. The user cannot see what they listened to most this month, which
artist, nor which genre, although the data is already on the phone.

Once this ships, a screen shows what was heard most in a period. Nothing leaves the phone: other services give this in exchange for knowing what one listens to.

It is not in the "Scope" of `docs/discovery.md`. The user decided on 2026-12-29 to widen it. `docs/roadmap.md` puts it after publishing.

## Requirements

"Heard" means what `016`, REQ-9, says: half of the song has sounded. A song repeated counts each time. All of this is proposed: only the feature itself was decided.

### Functional Requirements

- [ ] **REQ-1 (Period)**: The user must be able to choose the period.
      [NEEDS CLARIFICATION: which ones? Proposed: this month, this year and all time. Are past months wanted too, as in "November 2026"?]
- [ ] **REQ-2 (Totals)**: For the period, it must show how many times songs were heard and how much time that is.
      [NEEDS CLARIFICATION: what time is shown? Only the moment and the song are kept, not how long it sounded, so today it can only be worked out as the length of each song by the times it was heard,
      and must be called approximate. The real time would have to be kept from now on, and what was heard before has none. Is the approximate one enough, or is it better to show no time?]
- [ ] **REQ-3 (Most heard)**: It must list the songs, artists, albums and genres heard most in the period, most first. Between two heard as often, the one heard last goes first.
      [NEEDS CLARIFICATION: how many of each? Proposed: 5, and a way to see up to 50.]
- [ ] **REQ-4 (Several values)**: A song with several artists or genres must count once for each of them. So their counts add up to more than the total, and no percentage may be shown.
- [ ] **REQ-5 (Open and play)**: Tapping an artist, an album or a genre must open its screen, and tapping a song must play it, as History does.
- [ ] **REQ-6 (Songs that are gone)**: A song heard whose file is no longer in the library must count in the total of times. In the list of songs it must be greyed, with its file name.
      Its artist, album and genres are not known any more, so it does not count for them.
      [NEEDS CLARIFICATION: is that good enough? A file moved to another folder loses its past in the same way, since what was heard is kept by its path. Following it by its title, artists and album, as
      `035` does, would be a feature of its own.]
- [ ] **REQ-7 (With nothing)**: With nothing heard in the period, the screen must say so.
- [ ] **REQ-8 (Up to date)**: What is heard must show the next time the screen is opened, at the latest.

### Non-Functional & Operational Requirements

- [ ] **NFR-1 (Fast)**: With 100,000 times heard and 5,941 songs, changing the period must show its lists within 500 ms, without stutter.
- [ ] **NFR-2 (Private)**: Nothing may leave the phone (Article III), and it stays out of Android's backup, as what was heard does today (`031`).
- [ ] **NFR-3 (Playback first)**: Opening it must cut no music.
- [ ] **NFR-4 (Failure)**: If what was heard cannot be read, a notice must say so. It must not look like having heard nothing.
- [ ] **NFR-5 (Dates)**: Months and years must follow the phone's calendar and time zone.

## Interface

Spec `002` is the only source for the interface (Article XIV). Nothing is written there yet: it is chosen first, among sketches.

[NEEDS CLARIFICATION: where is it, and how does it look? To draw: (a) a button in the title bar of History, which is already where what was heard is seen; (b) a section of Home, which can be hidden in Settings as the
others; (c) a row in Settings. And the screen itself: plain lists, or bars behind each row.]

Once chosen, it is written in `002` and drawn in the mockup, in the same change.

## Android Surface Delta

None. No permission, component, dependency or call above API 30. A drawing of bars needs no library (Article X).

## User-Facing Text

Proposed; it closes with the interface. Artists, Albums, Genres and Tracks use the names of the tabs, which exist.

| Resource name | English | Spanish | Shown when |
| :-- | :-- | :-- | :-- |
| `stats_title` | `Statistics` | `Estadísticas` | Title, and spoken: its button |
| `stats_month` | `This month` | `Este mes` | Period |
| `stats_year` | `This year` | `Este año` | Period |
| `stats_all` | `All time` | `Siempre` | Period |
| `stats_heard` | `Heard %,d time` / `Heard %,d times` | `Escuchaste %,d vez` / `Escuchaste %,d veces` | Totals (plural) |
| `stats_time` | `About %s` | `Unas %s` | Totals, if REQ-2 keeps the time |
| `stats_empty` | `Nothing heard in this period.` | `No escuchaste nada en este período.` | REQ-7 |
| `stats_failed` | `What you have heard could not be read.` | `No se pudo leer lo que escuchaste.` | Failure of NFR-4 |

## Data Model Changes

None, unless REQ-2 asks for the real time: then what is kept of each time a song was heard gains how long it sounded, nullable for those from before, and the `playlists` database goes up one version with its
migration and test data (Article VIII).

## Acceptance Criteria

On the phone, everything is done on Soundwave, with test songs in `music dev` (Article XV).

- [ ] **AC-1**: Given a song heard three times and another once, when the statistics open, then the first is above the second, and the total is 4.
- [ ] **AC-2**: Given a song with two artists and three genres heard once, then each of the five has 1, and the total is 1.
- [ ] **AC-3**: When an artist, an album and a genre of the lists are tapped, then the screen of each opens; when a song is tapped, then it plays.
- [ ] **AC-4 (failure)**: Given a song heard and then taken out of `music dev`, when it is scanned, then the song is greyed with its file name, does nothing when tapped, and the total has not changed.
- [ ] **AC-5**: Given a new install, when the statistics open, then the screen says that nothing was heard.
- [ ] **AC-6 (failure)**: `bin/test` passes a test in which reading what was heard fails: the caller is told, and does not get an empty list.
- [ ] **AC-7**: `bin/test` passes tests of the edges of each period, in more than one time zone; of ties; and of songs with several artists and genres.
- [ ] **AC-8**: `bin/build`, `bin/test` and `bin/lint` exit 0.

## Out of Scope

- **Sending it to a service**, such as Last.fm. Article III: there is no network.
- **Clearing what was heard.** The user decided on 2026-12-25 that it is kept forever (`016`, REQ-14).
- **A yearly summary to share as a picture.** It can come later, over these same numbers.
- **What was heard in other players.** Blaster does not know it.
- **Bringing it to another phone.** It is out of the copies by decision (`024`, `031`).
