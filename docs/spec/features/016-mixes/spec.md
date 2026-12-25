---
title: Mixes
spec_version: 0.1.0
created_at: 2026-12-25
last_updated: 2026-12-25
status: Draft
---

# SPEC: Mixes (`spec.md`)

## Context & Goal

Spec `002` draws Home with a "For you" row of eight mixes (REQ-58). Nothing fills it: the app does not
know what a mix holds, and it forgets what was heard when its process ends, so half of them have
nothing to work from.

Once this ships, the user opens Home, taps a mix and hears a queue built from their own library, from
its tags and from what they have listened to. Nothing leaves the phone.

`docs/discovery.md` lists neither mixes nor a kept history: approving this spec widens the scope on
purpose. How the row, its cards and their sheet look is in spec `002` (Article XIV).

[NEEDS CLARIFICATION: does this spec also deliver the rest of Home (the bottom bar, Recently played,
Recently added and Random), or does that get a spec of its own that comes first?]

## Requirements

### Functional Requirements

**Every mix**

- [ ] **REQ-1 (A queue)**: Tapping a mix, or Play in its sheet, must replace the queue with its songs,
      up to 50, with no song twice. Only available songs go in. Nothing is saved: it is not a playlist.
      [NEEDS CLARIFICATION: does a mix end with its last song, or go on adding songs as a radio does
      (009, REQ-4)?]
- [ ] **REQ-2 (Same content for a while)**: A mix must hold the same songs while the user looks at it
      and plays it. [NEEDS CLARIFICATION: when does it change: each time the app is opened, once a
      day, or after it is played?]
- [ ] **REQ-3 (Empty)**: A mix with fewer songs than its minimum must not be shown.
      [NEEDS CLARIFICATION: how many songs is the minimum?]
- [ ] **REQ-4 (Picture)**: Each card must show the cover of an album with songs in the mix.
      [NEEDS CLARIFICATION: one cover as proposed, or a collage of four?]

**From the tags**

- [ ] **REQ-5 (Genre)**: Must hold songs of one genre, shown in the card's name.
      [NEEDS CLARIFICATION: which genre: the one most heard, the one with most songs, or a random one
      among the large ones?]
- [ ] **REQ-6 (Decade)**: Must hold songs of one decade, by their year. Songs with no year stay out.
      [NEEDS CLARIFICATION: how is the decade chosen?]
- [ ] **REQ-7 (Artist of the day)**: Must hold songs of one artist, mixed with songs similar to them,
      with the likeness of spec `009` (REQ-8, REQ-9). The artist must change from one day to the next.
      [NEEDS CLARIFICATION: is this the artist radio of 009, with its proportions, under another name?]
- [ ] **REQ-8 (Together)**: Must hold songs credited to more than one artist.
      [NEEDS CLARIFICATION: any song with two or more `ARTISTS`, or only those of artists the user
      listens to? Do compilations count differently?]

**From what was heard**

- [ ] **REQ-9 (What counts as heard)**: The app must keep, between runs, when each song was heard and
      how many times. [NEEDS CLARIFICATION: when does a song count: as soon as it starts, after 30
      seconds, or after half of it?]
- [ ] **REQ-10 (Because you played)**: Must hold songs similar to one heard lately, named in the card,
      with the likeness of spec `009`. [NEEDS CLARIFICATION: the last song heard, or one picked among
      the last few? Is that song part of the mix?]
- [ ] **REQ-11 (Never played)**: Must hold songs of albums of which nothing has been heard.
      [NEEDS CLARIFICATION: whole albums in order, or loose songs at random? At first nearly the whole
      library is unheard: is that all right?]
- [ ] **REQ-12 (Not heard in a while)**: Must hold songs heard before and not for some time.
      [NEEDS CLARIFICATION: how long: a month, three? Heard at least how many times?]
- [ ] **REQ-13 (On repeat)**: Must hold the songs heard most lately, most heard first.
      [NEEDS CLARIFICATION: over which period: a week, a month, ever?]
- [ ] **REQ-14 (History is kept)**: History (002, REQ-32) and Recently played (002, REQ-58) must show
      what was heard in earlier runs too. REQ-32 is changed in spec `002` to say so before this is
      planned. [NEEDS CLARIFICATION: how far back? Must the user be able to clear it?]

### Non-Functional & Operational Requirements

- [ ] **NFR-1 (Outlives the library)**: What was heard must survive a wiped or rescanned library, an
      upgrade, and a song moved away and back.
- [ ] **NFR-2 (Home stays quick)**: Building the mixes must not delay Home; a mix not ready yet is
      shown when it is.
- [ ] **NFR-3 (Missing music)**: With the SD card out, a mix must hold only what can be played.
- [ ] **NFR-4 (Offline)**: Everything comes from the library and the kept history, with no network.

## Android Surface Delta

None.

## User-Facing Text

The row's title and the names of the mixes are in spec `002` (`home_for_you` and `mix_*`).

[NEEDS CLARIFICATION: is anything said before there is any history, or do those mixes just not show?]

## Data Model Changes

| Entity | Change | Nullable / default | Survives an upgrade? |
| :-- | :-- | :-- | :-- |
| Heard songs, in the `playlists` database | New: which song, how many times, when last | Not null | Yes: a change to it ships a migration |

[NEEDS CLARIFICATION: do "a month" and similar periods need each listening with its date, rather than
a count and the last time? It depends on REQ-12 and REQ-13.]

## Acceptance Criteria

- [ ] **AC-1**: Given a library with several genres, when the user taps the genre mix, then a queue of
      songs of that genre plays, with no song twice.
- [ ] **AC-2**: Given a song heard, when the app is closed from recents and opened again, then it is
      still in Recently played and History.
- [ ] **AC-3**: Given the app just installed, when Home opens, then no mix that needs history is shown.
- [ ] **AC-4 (failure)**: Given songs on the SD card in a mix, when the card is taken out, then the mix
      holds none of them, and playing it shows no error.
- [ ] **AC-5 (failure)**: Given songs with no year, when the decade mix is played, then none of them is
      in the queue.
- [ ] **AC-6**: `bin/build`, `bin/test` and `bin/lint` exit 0, with tests of what each mix holds.

## Out of Scope

- **How Home looks.** Spec `002`.
- **Saving a mix as a playlist.** Add to playlist belongs to spec `008`.
- **Favorites as a source.** Left out by the user on 2026-12-25.
- **Learning from skips.** Only what was heard counts.
