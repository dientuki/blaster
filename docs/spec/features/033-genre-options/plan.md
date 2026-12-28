---
title: Genre Options and Titles — Implementation Plan
spec_version: 0.1.0
last_updated: 2026-12-28
status: Approved
---

# PLAN: Genre Options and Titles (`plan.md`)

## Approach

**Titles.** Home, in its two places, and Library pass `nav_home` and `nav_library` to the `TitleBar` they already use.

**The sheet** is `rememberGenreOptions`, beside `rememberArtistOptions` and made of the same pieces. Its songs are `genre.songs` in the order of
`rememberSort(SortPlace.GenreTracks)`, read as the genre's Tracks tab reads it. The Genres tab gives `CoverEntry` its `onOptions`, which draws the button and answers
to holding, in grid and in list. Shuffle uses `ShuffleOption`, which spec `032` makes; if it is not there, it is written here.

**The radio** is a fourth origin, `RadioOrigin.OfGenre(name)`, in the machinery of spec `009`. What is particular to it, all in `Radio.kt`:

- `isOwn`: the song has that genre. A group takes 20 to 25 of its own, as an artist's does.
- **The seed.** `seedOf` gives an origin the genres of all its songs, and likeness is how much of them a song has. For a genre that would fail: the genre itself
  weighs most, and by definition no song outside has it, so nearly nothing would reach the threshold. Its seed leaves the genre out and keeps the five that weigh
  most of the rest. Five, because a genre as wide as Rock goes with hundreds, and against all of them no song would have enough. With none left,
  `likenessOf` already falls back to the artists.
- **Variety.** The limit of 5 per artist covers its own songs too: its own are taken first and the others after, on the same count. In `placed`, its songs do not get `OWN_MARK`: that mark keeps an album's
  or an artist's songs apart, and here it would win over keeping two songs of an artist apart. Own and others mix by chance.

**Its saving.** `QueueKind` gains `GenreRadio`, at the end, with the genre's name as origin, as `ArtistRadio` has the artist's. Room saves the kind by its name, so no table
changes.

**Reused**: `OptionsSheet`, `PlayOption`, `QueueOptions`, `albumAndSongCounts`, `songsIn`, `withinArtistLimit`, `rememberRadio`, the notice of nothing similar.

**Rejected**: one sheet for artists and genres with parameters for what differs, since order, radio and text all do.

## New Concepts

None.

## Files

Kotlin files are in `app/src/main/java/com/dientuki/blaster/`, tests in `app/src/test/java/com/dientuki/blaster/`.

| File | New / Modified | What changes |
| :-- | :-- | :-- |
| `HomeScreen.kt` | Modified | Its title, twice |
| `LibraryScreen.kt` | Modified | Its title; the options of each genre |
| `CollectionOptions.kt` | Modified | `rememberGenreOptions` |
| `Radio.kt` | Modified | `OfGenre`: its text, seed, own songs and variety |
| `LastQueue.kt` | Modified | `GenreRadio`, saved and brought back |
| `values/strings.xml`, `values-es/strings.xml` | Modified | `option_play_genre_radio` |
| `RadioTest.kt`, `LastQueueTest.kt` | Modified | See Tests |
| `CLAUDE.md`, `docs/pending.md` | Modified | The current state, and what is left to check |

Spec `002`, spec `009` and the mockup already have the change.

## Steps

1. The radio of a genre. **Provable with `bin/test`.**
2. Its saving and coming back. **Provable with `bin/test`.**
3. The sheet, its button and the string. Provable with `bin/build` and `bin/lint`.
4. The titles. Provable with `bin/build` and `bin/lint`.
5. The phone.
6. The documents.

2 and 3 need 1. 4 needs nothing.

## Skills

None: no dependency is added.

## Surface Freeze

- **Changing the constants or the likeness of the other radios** (NFR-2).
- **An options button in the screen of a genre, or a heart in its sheet.**
- **A new version of `PlaylistDatabase`**: nothing in its tables changes.
- **Removing `app_name` from Now playing, the lock screen, About or the widget.**

## Data Model

None.

## Risks

| Risk | How it fails | Mitigation |
| :-- | :-- | :-- |
| Too few songs outside the genre are alike | Silent: the radio is only the genre, in groups of 20 to 25 | The five heaviest genres and not all; a test with a wide genre. On the user's library it cannot be measured: the user is told to listen |
| The limit per artist leaves few songs of the genre | Short groups in a genre with one artist | Accepted: 5 per group, and the next group comes at once |
| `GenreRadio` read by an older APK | It cannot read the saved queue | Nothing to do: an older APK is not installed over a newer one |
| A genre's name with a colon | The origin is read wrong | `radioOriginOf` cuts at the first colon only; a test |
| A genre of thousands of songs sent to the queue | The tap stalls | Tracks already plays the whole library; looked at on the phone with the largest genre there is |

A removed SD card, a revoked folder and a scan during the radio are handled where the other radios are: `canSound` and `goOnWithRadio`.

## Tests

- `RadioTest.kt`, in the header it has. For a genre: 20 to 25 of its own, and all when fewer are left; the others share the genres that go with it, and one that shares none is
  out; a genre with a hundred companions still finds others; no more than 5 of an artist, own included; no two together when it can be avoided; no repeats until it ends; a genre
  that goes with no other takes the songs of its artists; one song and nothing similar starts nothing; the text of its origin reads back with a colon in the name. The tests there are pass
  unchanged (NFR-2).
- `LastQueueTest.kt`: a genre radio comes back as one through a library read again, and as an ordinary queue when the genre is gone.

No fixture is loaded: the feature reads no tag.

## Verification

```bash
bin/test
bin/lint
bin/build
bin/install
```

On Soundwave, over `adb`, with the songs of `music dev`:

1. Home and Library, and Now playing (AC-1).
2. Genres as a grid and as a list: the button and holding (AC-2).
3. Each entry, with the queue looked at after it; Play again after changing the order of the genre's Tracks (AC-3).
4. Play genre radio: the queue, the menu for when it ends, and the line `Radio genre:` of the log with its time (AC-4, NFR-1).
5. Paused, end the process with `bin/adb shell am crash com.dientuki.blaster.dev`, and open: the queue is there; go near its end and it grows, if songs are left (AC-5).
6. A genre with one song that shares nothing, if `music dev` has none, with a file put there for this and removed after: the notice (AC-6). A genre with
   nothing available, by taking the folder off: no sheet.

By the user: whether the radio of a genre of their own brings music that goes with it.
