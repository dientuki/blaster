---
title: Home Screen
spec_version: 0.1.3
created_at: 2026-12-25
last_updated: 2026-12-31
status: Approved
---

# SPEC: Home Screen (`spec.md`)

## Context & Goal

The app opens on Home, and nothing there is the user's: the songs and albums are made up, tapping one does
nothing, and the options of its sheet do nothing either (spec `002`, REQ-58). To hear anything, the user has
to leave for Library.

Once this ships, three of the four rows hold the user's own music. **Recently played** offers what was
heard last, **Recently added** the albums that came last to the library, and **Random** a few albums to
stumble upon. A tap plays the song or opens the album, and the options buttons do what they do in the rest
of the app.

"For you", the row of mixes, is left as it is, by the user's decision on 2026-12-25: it belongs to spec
`016`. `docs/discovery.md` did not list Home in its scope; its "Scope" now does. How Home looks is in spec
`002`, REQ-58 (Article XIV); this spec says what fills it.

## Requirements

### Functional Requirements

**Recently played**

- [ ] **REQ-1 (Its songs)**: Must hold the last 10 songs of History (002, REQ-32), newest first, each once.
      A song enters History, and with it this row, once it has been heard and is left: when it ends, another
      song takes its place or playback is stopped. Heard is what spec `016`, REQ-9 says: half of it has
      sounded. A skipped song does not enter, and the one playing is not there for this play. Changed by the
      user on 2026-12-26; it entered as soon as it became the current one.
- [ ] **REQ-2 (Up to date)**: Must change by itself when a song enters History, also with Home on screen.
- [x] **REQ-3 (Play)**: Tapping a song must do what tapping it in History does: play the songs of the row, in
      its order, from that one, and stay on Home (002, REQ-66).
- [ ] **REQ-4 (History is kept)**: History, and this row with it, must be the same after closing the app,
      ending its process or restarting the phone. Each song is kept once, with the last time it was heard,
      with no limit on how far back. A song that is no longer in the library is not shown, and comes back to
      its place if its file does. Decided by the user on 2026-12-25.

**Recently added**

- [x] **REQ-5 (Its albums)**: Must hold the 7 albums added last, newest first. An album is as new as its
      newest song, so a song added to an old album brings the album back to the front.
- [ ] **REQ-6 (Date added)**: Each song must have a date added, set once, when a scan first finds it, and kept
      with it. In the first scan of the library it is the date of the song's file; in every later one, that of
      the scan, the same for all the songs it finds. A first scan that is cut and goes on later is still the
      first; so is the one after the library was wiped. Reading a file again because it changed, was tagged
      again or was uploaded again with the same name in the same place must not change the date, nor must a file
      that goes missing and returns, or a folder removed and added back. A file renamed or moved counts as a new
      one. Songs with the same date are ordered by the date their file had when a scan first found them, newest first;
      that date is stored once and never changes. Decided by the user on 2026-12-25, and on 2026-12-31 for the order
      within one date (BUG-1): until then it was the date of the file as it was.
- [x] **REQ-7 (After a scan)**: Must show new albums once a scan finds them, without opening the app again.

**Random**

- [x] **REQ-8 (Its albums)**: Must hold 5 different albums picked at random among those that can be played.
- [x] **REQ-9 (Same ones for a while)**: Must keep the same albums, in the same order, while the user moves
      through the app, turns the phone, or leaves for another app and comes back. Closing the app from
      recents and opening it must pick again, also when music went on playing meanwhile. An album that
      leaves the library leaves the row; the others stay. Refreshing Home picks again too, without repeating
      those of the row even if fewer than 5 are left (spec `039`, added on 2026-12-29).

**Every row**

- [x] **REQ-10 (Albums act)**: Tapping an album in Recently added or Random must open its detail. Its options
      must be those of an album in Albums (002, REQ-53), all working.
- [x] **REQ-11 (Songs act)**: The options of a song in Recently played must be those of a song in Tracks
      (002, REQ-51), all working, with Play as in REQ-3.
- [x] **REQ-12 (Fewer than the limit)**: A row must show what there is when it is less than its limit, and
      not be there, title included, when it holds nothing.
- [x] **REQ-13 (No music)**: With no songs in the library, Home must show, in place of all its rows, what
      Library shows then (002, REQ-44).
- [ ] **REQ-14 (For you untouched)**: The row must go on showing its made-up mixes, which do nothing, until
      spec `016`. The made-up songs and albums of the other rows must be deleted.

### Non-Functional & Operational Requirements

- [ ] **NFR-1 (Missing music)**: Music on a folder that is not connected, or whose file is gone, must be greyed
      in Recently played and Recently added and behave as 002, REQ-43 says; it must recover by itself when
      the folder is back. Music of a removed folder must not be shown.
- [ ] **NFR-2 (Quick)**: With the user's 5,941 songs, Home must open and scroll without a visible stall.
      While the library is being read, neither made-up music nor the message of REQ-13 may show.
- [ ] **NFR-3 (Updates in place)**: A scan that changes the rows must not move the user's scroll position back
      to the start.
- [x] **NFR-4 (Outlives the library)**: What was heard must survive a wiped library and an upgrade, and
      Favorites, the playlists and the last queue must come through this upgrade untouched. A failure to save
      or read it must not stop the music nor show an error; it is written to the log.

## Android Surface Delta

None.

## User-Facing Text

No new text. Every string is already in spec `002`:

| Resource name | Text | Shown when |
| :-- | :-- | :-- |
| `home_recently_played` | `Recently played` | Title of the row, when it holds songs |
| `home_recently_added` | `Recently added` | Title of the row, when it holds albums |
| `home_random` | `Random` | Title of the row, when it holds albums |
| `folders_empty` | `No folders yet. Add the one that holds your music.` | Home with no folders |
| `folder_add` | `Add folder` | Button of Home with no folders |
| `scan_searching` | `Looking for songs…` | Home with folders and no songs, during a scan |
| `library_no_songs` | `No songs in your folders.` | Home with folders and no songs, with no scan |

The `mock_` strings that "For you" does not use are deleted.

## Data Model Changes

| Entity | Change | Nullable / default | Survives an upgrade? |
| :-- | :-- | :-- | :-- |
| Heard songs, in the `playlists` database | New: which song, by the path of its file, and when it was last heard | Not null | Yes: ships a migration, checked on the phone (AC-13) |
| `track`, in the library database | New: the date added | Not null | Wiped (Article VIII on hold), by the user's decision: installing this reads all the music again |
| `track`, in the library database | New, for BUG-1: `firstModified`, the date of the file when first found; version 5 | Not null; for existing rows, the date of their file at the upgrade | Yes: ships a migration from 4, by the user's decision of 2026-12-31 |

A wipe loses the dates added: the scan after it is a first one, and takes the dates of the files as they are
then (REQ-6).

Once this is installed, no older APK may be installed over it: the `playlists` database changes version.

## Acceptance Criteria

- [x] **AC-1**: Given three songs heard one after another, when Home opens, then Recently played shows them
      newest first; hearing the oldest again moves it to the front, with no song twice.
- [x] **AC-2**: Given Recently played with several songs, when one is tapped, then it plays, Home stays in view
      and the queue holds the songs of the row in order.
- [x] **AC-3**: Given an album newer than the rest copied to a library folder, when a scan ends with Home on
      screen, then it is the first of Recently added.
- [x] **AC-4**: Given Random, when the user opens one of its albums, goes back, turns the phone and visits
      Library, then the row has the same 5 albums; after closing the app from recents and opening it, it
      has been picked again.
- [x] **AC-5**: Given an album of Recently added or Random, when it is tapped, then its detail opens; when Play
      next is chosen in its options, then its songs follow the current one in the queue.
- [x] **AC-6**: Given a song of Recently played, when its options open, then they are those of Tracks, and Go to
      album opens its album.
- [x] **AC-7 (failure)**: Given a song and an album of the SD card in the rows, when the card is taken out, then
      both are greyed, tapping the song does nothing and nothing crashes; with the card back, both recover.
      *Seen on the emulator with Android 11, 2026-12-30.*
- [x] **AC-8 (failure)**: Given no folders, when Home opens, then it says so and offers Add folder, with no
      rows and no empty titles.
- [x] **AC-9**: Given nothing heard yet, when Home opens, then Recently played is not there and the rest is.
      *Not checked: by the time Home was read there was something heard.*
- [ ] **AC-10**: Given Home with music, then the only made-up entries are those of For you, which do nothing.
      *Out of date since spec `016`: the cards of For you are real mixes, and nothing made up is left.*
- [x] **AC-11**: Given songs heard, when the app is closed from recents, its process ended and the phone
      restarted, then Recently played and History show the same songs in the same order.
      *Seen on the emulator with Android 11, 2026-12-30.*
- [x] **AC-12**: Given an old album in the library, when its files are replaced by newly tagged ones with the same
      names and a scan reads them again, then the album does not move in Recently added.
      *Failed on 2026-12-25 (BUG-1); seen holding on the phone over `adb` on 2026-12-31.*
- [x] **AC-13**: Given Favorites, playlists and a last queue, when this version is installed over the previous
      one, then all three are as before.
      *Not checked: the three were there after the upgrade, but nobody compared them with those noted before.*
- [x] **AC-14**: `bin/build`, `bin/test` and `bin/lint` exit 0, with tests of which albums Recently added holds
      and in what order, ties included, of the date each song is given, and of Random never repeating an album nor taking one that cannot be played.

## Out of Scope

- **For you and its mixes.** Spec `016`.
- **Counting how often a song was heard, or keeping each time.** Only the mixes need it: spec `016`.
- **Clearing History.** Nobody has asked for it.
- **A "see all" for the rows, choosing their order or hiding them.** Nobody has asked for it.
- **Sorting the Albums tab by date added.** The sort control is still inert (002, REQ-21).
- **More rows.** 002, REQ-58 leaves room for them; each needs its spec.

## Bugs found

- **BUG-1** — **2026-12-25, AC-12 (REQ-6): an album tagged again moves among those that arrived with it.** Found on the phone.
  **Fixed, 2026-12-31.**
  - Steps: with two albums found by the same scan, the first and second of Recently added, replace the files of the
    second by the same ones with other titles, and rescan.
  - Expected by AC-12: it does not move. Seen: it became the first. It did not pass an album found by a later scan.
  - Cause: the date added did not change. Both have the same one, so REQ-6 orders them by the date of their files, and
    the replaced files are newer. REQ-6 and AC-12 disagree in this case: decide which one holds.
  - Decided by the user, 2026-12-31: the date of the file that settles those ties is the one it had when the song was
    first found, kept in a new column that a migration adds, so that the dates added and the measured loudness stay.
    The scan after that upgrade is not a first one (REQ-6). The same date settles the ties of "Last added first" in a
    smart playlist and of the albums of one year that give a decade its cover.
  - Checked on the phone over `adb`, 2026-12-31: two albums found by one scan, installed over version 4 (no file read
    again, the row as before), then the files of the second written again and read by a scan: neither moved.
