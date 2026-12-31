---
title: Library Decades
spec_version: 0.1.0
created_at: 2026-12-30
last_updated: 2026-12-30
status: Approved
---

# SPEC: Library Decades (`spec.md`)

## Context & Goal

Library is browsed by artist, album, genre and song, but not by time. "Something from the nineties" has two answers today: putting Albums by year (`021`) and scrolling to those years, which gives albums under years and nothing to play as a whole; or waiting
for the decade mix of Home (`016`), which picks the decade by itself and holds only some of its songs. A smart playlist (`042`) can hold a decade, but the user has to make one for each.

Once this ships, Library offers the decades of the music it holds. A decade is opened like a genre, to see its artists, albums and songs, or played, shuffled, queued or sent to a playlist without opening it.

The user asked for this draft on 2026-12-30, after comparing Blaster with other players. It is not in the "Scope" of `docs/discovery.md`, so it **widens it**; that list gains "Browsing Library by decade". It also takes back part of what `021` left out (filtering by a
decade).

### What Blaster knows today

Read in the code on 2026-12-30:

- Each **song** keeps one year: the first four characters of its first `DATE`, if all are digits (`003`, REQ-5; `TYER` and `TDRC` in MP3, `©day` in M4A). Month and day are not kept.
- An **album** has the year of its first song, by disc and track, that has one (`007`, REQ-4). The decade mix, the radios, smart playlists and the order by year all use the album's year, never the song's.
- **Which year it is depends on who tagged the file.** Perceptor writes in `DATE` the year the album first came out, not that of the edition, so a 2011 reissue of a 1973 album is of 1973. Other programs often write the year of the edition. Blaster reads no tag that says the
  original one apart (`ORIGINALDATE`, `ORIGINALYEAR`, `TDOR`, `TORY`).
- **Missing or malformed.** With no `DATE`, or one such as `199`, `93-05-01` or `05/2003`, there is no year. `0000` is taken as the year 0, which would make a decade of its own.

## Requirements

The user chose design A of `mockups.html`, beside this file, on 2026-12-30: a tab. The other two, chips that filter and a timeline, were left out. Before the plan, what the screens show is written in spec `002` and drawn in `docs/mockup/`, as Article XIV asks, and this spec keeps how it
behaves.

The tab goes between Genres and Tracks: Artists, Albums, Genres, Decades, Tracks. The user settled this and every other question of the draft on 2026-12-30.

### Functional Requirements

**The decades**

- [ ] **REQ-1 (Which decades)**: Library must offer each decade that holds at least one album, from the year that ends in 0 to the one that ends in 9: 1990 to 1999 is one, and 2000 is of the next. A decade with nothing must not be there.
- [ ] **REQ-2 (Whose year)**: An album must be in the decade of its year as Blaster shows it (`007`, REQ-4), and all its songs with it, so that it is never split in two. An album must be in one decade only. A reissue is of the year in its `DATE`: in the music Perceptor files, that is when the album first came out.
- [ ] **REQ-3 (No year)**: Albums with no year must be together in an entry of their own, "No year", after all the decades in either order, and absent when there are none.
- [ ] **REQ-4 (Not a year)**: A `DATE` of `0000` must count as no year, here and wherever a year is shown or compared.
- [ ] **REQ-5 (Name)**: A decade must be named by its last two digits, as in "90s", "00s" and "20s", like the decade mix of Home, if it is the current decade or one of the nine before it. An older one must show its four digits, so that no two share a name: in 2026, the 1930s are "30s" and the 1920s "1920s"; from 2030 on, the 1930s are "1930s". A single year must keep its four digits, as in 1999 and 1968, wherever it shows. Chosen by the user on 2026-12-30.
- [ ] **REQ-6 (Entry)**: Each decade must show what a genre shows: a cover, its name, its album and song counts and an options button, in grid or list, following the choice of Library's tabs (`002`, REQ-49). The cover must be that of its newest album that has one.
- [ ] **REQ-7 (Order)**: The decades must go from the newest to the oldest at first, and the sort button must reverse them at once, with no menu, as in the albums of an artist (`002`, REQ-64). The choice must be kept like the others (`021`, REQ-12). There are no headings.

**Inside a decade**

- [ ] **REQ-8 (What opens)**: Tapping a decade must open a screen like that of a genre (`002`, REQ-27), headed by its name, with the tabs Artists, Albums and Tracks holding only what is of that decade. It must open on Albums, where a genre opens on Artists. A year does not open by itself.
- [ ] **REQ-9 (Years)**: Its Albums must be by year at first, newest first, with a heading per year that stays at the top while its albums scroll under it, and must offer the same orders as Library's. The orders of its tabs must be kept apart from those of Library and of a genre, and be the same for every decade. "No year" must have no headings
      while it is by year.
- [ ] **REQ-10 (An artist from a decade)**: Opening an artist from a decade must show all their albums, as from a genre, not only those of the decade.

**Acting on a decade**

- [ ] **REQ-11 (Options)**: A decade's options must be those of a genre, in the same order (`002`, REQ-71): Play, Shuffle, Play decade radio, Play next, Add to queue, Add to playlist and New smart playlist. They must take the available songs of the decade. "No year" has no New smart playlist, since no rule asks for a missing year.
- [ ] **REQ-12 (Which order)**: Those options must take the songs album by album, in the order the Albums of a decade have at that moment, as an artist's do (`021`, REQ-13).
- [ ] **REQ-13 (Decade radio)**: It **must never add a song of another decade**. Its origin must be the three genres with most songs in the decade and the three songs of the decade heard most times (`016`, REQ-9), together: it goes on with the songs of the decade similar to them, as `009`, REQ-8 and
      REQ-9, measure it. Both chosen by the user on 2026-12-30.
      - It must start with a random available song of the decade that has one of those genres, or with any other if none has.
      - With fewer than three songs heard, it must use those there are; with none, the genres alone. With fewer than three genres, those there are. Songs heard the same number of times are settled by the one heard last, and genres with as many songs, by name.
      - The origin must be taken when the radio starts, and what is heard meanwhile must not change it. When the radio comes back with the last queue, it may be taken again.
      - When no similar song is left in the decade, it must go on with its other songs, and end when there are no more.
      - Everything else must be as in the other radios: groups of up to 50, no repeats, at most 5 songs of an artist in each group, only what can be played, and coming back with the last queue (`009`, `018`). If the decade has no other song, their notice must say so and the queue must not change.
      - "No year" must work the same, among the songs of its albums.
- [ ] **REQ-14 (Smart playlist)**: New smart playlist must open the rules (`042`) already holding those that keep to the decade: for the 90s, year after 1989 and year before 2000. The user can add to them and change them as in any other.
- [ ] **REQ-15 (Selecting)**: Holding a decade must select it, and several can be selected and acted on at once, as `046` says for genres.
- [ ] **REQ-16 (Search)**: The search of Library must work in this tab as in the others (`022`), finding decades by their name: "90" finds the 90s, and "No year" is found by its text. Inside a decade it must search only that decade.
- [ ] **REQ-17 (Name of the queue)**: A queue played from a decade must be called by the decade's name (`044`, REQ-9), in the language of the phone, also after closing the app.

### Non-Functional & Operational Requirements

- [ ] **NFR-1 (Up to date)**: The decades must follow a scan by themselves: a new album goes into its decade, and one whose year was corrected moves to the other, without reopening the app. If the decade that is open loses its last album, the screen must do what that of a genre does then.
- [ ] **NFR-2 (Missing music)**: A decade whose songs are all unavailable must be greyed but still open, with no options, and its counts must include greyed songs (`002`, REQ-43). The music of a folder the user removed must not count.
- [ ] **NFR-3 (Quick)**: With the user's 5,941 songs, opening the tab, and a decade, must not stall the screen, and neither may slow the opening of the app in a way that is noticed.
- [ ] **NFR-4 (Place)**: Going back from a decade must return to the same place in the tab, and Library must remember this tab and an open decade as it does the rest (`029`).
- [ ] **NFR-5 (Larger text)**: Every tab of Library must stay readable and reachable, in English and Spanish, also with the largest text of Android.

## Android Surface Delta

None.

## User-Facing Text

These already exist: `sort_no_year` for "No year" / "Sin año"; `album_count` and `song_count`; `sort_newest_first` and `sort_oldest_first`; `action_collection_options`; `search_nothing`; `option_…`, `action_shuffle` and `smart_new` for the options; the notice of a radio with nothing to add; and the notices of a change that cannot be saved.

| Resource name | English | Spanish | Shown when |
| :-- | :-- | :-- | :-- |
| `tab_decades` | `Decades` | `Décadas` | The tab |
| `decade_name` | `%02ds` | `Años %02d` | The name of a decade: "90s", "Años 90" |
| `decade_name_old` | `%ds` | `Años %d` | The name of a decade that would share its two digits with a newer one: "1920s", "Años 1920" |
| `option_play_decade_radio` | `Play decade radio` | `Reproducir radio de la década` | A decade's options |
| `search_decades` | `Search decades` | `Buscar décadas` | The empty search field in this tab |
| `decade_count` | `%,d decade` / `%,d decades` | `%,d década` / `%,d décadas` | Decades selected (plural) |

In Spanish, the plural also needs the form for millions, as the others have (`030`).

No new failure reaches the user. With no folders or no songs, the tab says what the others say (`002`, REQ-44).

## Data Model Changes

None. The year of each song is already kept, and the decades follow from it. The orders are preferences, like those of the other tabs. The kind of the last queue is saved by its name and gains one more, as in `033`.

## Acceptance Criteria

On the phone, everything is done on Soundwave (Article XV), with test files in `music dev`.

- [x] **AC-1**: Given albums of 1989, 1990, 1999 and 2000, when Decades is opened, then 1989 is in the 80s, 1990 and 1999 in the 90s and 2000 in the 00s, newest first, and no empty decade shows.
- [x] **AC-2**: Given Decades, when sort is tapped, then no menu opens and the oldest decade is first, with "No year" still last; when the app is closed and opened, then it is still so.
- [x] **AC-3**: Given a decade, when it is tapped, then its Albums show under a heading per year, and Artists and Tracks hold only what is of that decade; when the user goes back, then the list is at the same place.
- [x] **AC-4**: Given a decade's options, when Play, Shuffle, Play next, Add to queue and Add to playlist are each chosen, then it takes the available songs of the decade in the order of REQ-12, and the queue is called by the decade's name.
- [x] **AC-5**: Given a compilation whose first song says 1994 and another 2003, then the whole album is in the 90s, once.
- [x] **AC-6 (failure)**: Given songs with no `DATE`, and with `199`, `05/2003` and `0000`, when they are scanned, then their albums are in "No year", nothing crashes and there is no decade for the year 0; when "No year" is opened, then they can be played.
- [x] **AC-7 (failure)**: Given a decade with music only on the SD card, when the card is taken out, then it is greyed, still opens and has no options; with the card back, it recovers. *By the user, or on the emulator.* Seen on the emulator with Android 11, with the folder moved away and back.
- [x] **AC-8**: Given a decade open, when a scan finds the year of its only album corrected to another decade, then the album is in the new one and the old one is gone, without reopening the app.
- [x] **AC-9**: Given Library's search on this tab, when "90" is typed, then only the 90s show; when "zzz" is typed, then it says that nothing was found.
- [x] **AC-10**: Given an album of 1968 and one of 1999, when their decades are seen, then they are called "60s" and "90s", and the headings inside say 1968 and 1999; and one of 1925 is in "1920s".
- [x] **AC-11**: Given a decade's radio, when it goes on for several groups, then every song in the queue is of that decade, also after the similar ones run out.
- [x] **AC-12**: Given a decade where Rock, Pop and Metal have most songs and three songs have been heard most, when its radio is chosen, then it starts with a song of one of those genres and its first group is of songs similar to them or to those three; given a decade with nothing heard, then it goes by the genres alone. *The most heard songs and a decade with nothing heard were seen in `bin/test` alone.*
- [x] **AC-13 (failure)**: Given a decade with one song, when its radio is chosen, then a notice says there is nothing to add and the queue does not change.
- [x] **AC-14**: Given the options of the 90s, when New smart playlist is chosen, then its rules say after 1989 and before 2000, and the songs it finds are those of the decade.
- [x] **AC-15**: Given the phone in Spanish with the largest text, when Library is opened, then the five tabs can be read and reached.
- [x] **AC-16**: `bin/test` passes tests of the decades: the years at both ends of one, albums with no year last in both orders, a year of 0, the names in 2026 and in 2031, a radio that never leaves its decade, its origin with three, one and no songs heard and with ties, an album whose songs have different years, and `compilation.opus` (2006) in the 00s and `second_disc.opus` (2016) in the 10s, read from the real files.
- [x] **AC-17**: `bin/build`, `bin/test` and `bin/lint` exit 0.

## Out of Scope

- **Reading the original year from other tags.** `ORIGINALDATE` and its equivalents would help with files from elsewhere, but they change the year on every screen and need the whole library read again: it would be a spec of its own.
- **Correcting a year.** The music is read-only (Article II).
- **A song's own year.** An album is of one decade, as everywhere in Blaster; a compilation of old songs is of the year it came out.
- **Decades in Statistics, on Home or inside a genre.** Home has the decade mix (`016`); the rest can come later, over the same rule.
- **Ranges chosen by the user**, such as 1985 to 1995. A smart playlist does it (`042`).
