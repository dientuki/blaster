---
title: Playlists
spec_version: 0.6.0
created_at: 2026-12-24
last_updated: 2026-12-30
status: Approved
---

# SPEC: Playlists (`spec.md`)

## Context & Goal

Playlists is the last section of the app that shows made-up data: five invented names that do
nothing when tapped. The user has no way to gather songs of their own choice, and the "Add to
playlist" entry of a song's options (002, REQ-51) is drawn but waits for this spec.

Once this ships, the user creates playlists on the phone, sends songs to one or several of them at
once, opens and plays them, changes their order, takes songs out and deletes them. The made-up
playlists are gone. A song whose file is missing stays in its playlist, greyed, until it comes back.

It delivers the "Playlists" item of the scope in `docs/discovery.md` and entry 008 of
`docs/spec/roadmap.md`, with a change the user decided on 2026-12-24: `docs/discovery.md` put
reading Perceptor's `.m3u8` files first and left the app's own playlists as optional. This spec does
only the app's own; reading Perceptor's becomes a separate roadmap entry.

Favorites (`015`) is built first, by the user's decision on 2026-12-24. It brings the first screen that
shows the songs of a playlist, which this spec reuses, and stays the first entry in Playlists.

## Requirements

### Functional Requirements

**Creating and filling**

- [x] **REQ-1 (Create)**: The user must be able to create a playlist by giving it a name, from
      Playlists, where it starts empty, and while sending songs, where it starts with them.
- [x] **REQ-2 (Name)**: A name must not be blank, nor equal to another playlist's or to "Favorites",
      ignoring case and the spaces around it. A refused name must be explained and what was typed kept.
- [x] **REQ-3 (Send a song)**: From a song's options, the user must be able to send it to one or
      several playlists in one go, and to a new one. It goes first in each, so that the playlist's cover
      (`036`), made of its first songs, changes with it. Changed by the user on 2026-12-30; until then it went last.
- [x] **REQ-4 (Send an album or an artist)**: From the options of an album or an artist (002, REQ-53 and
      REQ-55), the user must be able to send all their available songs in the same way. They go first
      in each playlist, before those it had, in the album's order, and an artist's album by album. Decided by the user on
      2026-12-24; that they go first and not last, on 2026-12-30.
- [x] **REQ-5 (Once each)**: A playlist must hold a song at most once. When choosing playlists, those
      that already hold the song, or all the songs being sent, must be told apart and not be offered
      again. One that holds only some of them must get the ones missing, and those it had keep their
      place.

**Seeing and playing**

- [x] **REQ-6 (List)**: Playlists must list the user's playlists by name, each with its cover and song
      count, under Favorites (015, REQ-6), and say so when there are none. No made-up playlist remains.
- [x] **REQ-7 (Contents)**: Opening a playlist must show its songs in the playlist's order. Its cover
      was that of its first song that has one until spec `036`, which says how it is made now.
- [x] **REQ-8 (Play)**: Tapping a song must play the playlist from it, and Play from its first song
      that can be played; the playlist, in its order and without its unavailable songs, becomes the
      queue.
- [x] **REQ-9 (Shuffle)**: A playlist must be playable shuffled. While the queue comes from a playlist,
      Shuffle and "Random album" must be enabled (002, REQ-29 and REQ-30), whatever albums its songs
      belong to, also after Play next or Add to queue. A queue from Tracks or History keeps them
      disabled. *The last sentence no longer applies: since spec `034` any queue can be shuffled.*

**Changing**

- [x] **REQ-10 (Take out)**: The user must be able to take a song out of a playlist, also an
      unavailable one.
- [x] **REQ-11 (Reorder)**: The user must be able to move a song to any place in the playlist by
      dragging it. Unavailable songs move too.
- [x] **REQ-12 (Delete)**: The user must be able to delete a playlist, after confirming in a dialog that
      names it and says that the music files are not touched.
- [x] **REQ-16 (Rename)**: The user must be able to rename one of their playlists from its options in Playlists, in a
      dialog that starts with its name. REQ-2 applies, but its own name is not a repeated one. Its songs and their
      order must not change. Favorites cannot be renamed. Added by the user on 2026-12-29.
- [x] **REQ-13 (Queue apart)**: Changing or deleting a playlist must not change a queue already made
      from it, nor stop what sounds.

**Missing songs**

- [x] **REQ-14 (Greyed)**: A song that is unavailable (007, REQ-7) must stay in its place in the
      playlist, greyed, with its title, artists and cover, count as one of its songs and do nothing when
      tapped. It must recover by itself. A song the library does not know yet, as after a wipe, shows its
      file name and "Unknown artist", as in Favorites (002, REQ-57). A playlist with no available song must still open, with Play
      and shuffle dimmed.
- [x] **REQ-15 (Removed folder)**: The songs of a folder the user removed must also stay greyed in
      playlists, although Library no longer shows them (007, REQ-8). Adding the folder again must bring
      them back.

### Non-Functional & Operational Requirements

- [x] **NFR-1 (Kept)**: A playlist and every change to it must survive closing the app, its process
      being killed and restarting the phone. A change must be saved as soon as it is made.
      *The restart was seen on the emulator with Android 11, 2026-12-30.*
- [x] **NFR-2 (Scans)**: No scan, whatever it finds or misses, may take a song out of a playlist or
      change its order.
- [x] **NFR-3 (Upgrades)**: Playlists must survive every upgrade of the app, also one that wipes the
      library while Article VIII is on hold. Each song must come back, in its place, once the scan finds
      the same file in the same folder. Until then, its playlist must not lose it. Decided by the user on
      2026-12-24, as for Favorites (015, NFR-4).
- [x] **NFR-4 (Read-only)**: No operation on a playlist may write in a library folder (Article II).
- [ ] **NFR-5 (Fluid)**: A playlist of 1,000 songs must open, scroll and reorder without stutter.
- [x] **NFR-6 (Failure)**: A change that could not be saved must be explained in a notice, and the screen
      must go on showing what is really saved, as for Favorites (015, NFR-2). Songs sent in one go must be
      saved in all the chosen playlists or in none.

## Interface

It is in spec `002`, the only source for the interface (Article XIV): REQ-18, REQ-21, REQ-29, REQ-43, REQ-51,
REQ-53, REQ-55, REQ-60 and REQ-61, and its text table.

## Android Surface Delta

None. No permission, component or dependency is added, and no call above API 30 is needed.

## User-Facing Text

In the table of spec `002`: `playlists_empty`, `playlist_*` and `playlist_added_several`. `song_count`,
`song_unavailable`, `option_add_to_playlist` and `action_shuffle` already exist. The `mock_playlist_` strings and
`playlist_made_here` are deleted: every playlist is made in Blaster.

## Data Model Changes

| Entity | Change | Nullable / default | Survives an upgrade? |
| :-- | :-- | :-- | :-- |
| Playlist | New: its name | Not null, unique ignoring case | Yes, also when the library is wiped (NFR-3) |
| Playlist song | New: which song, in which playlist and at which position | Not null; a song once per playlist | Yes, also when the library is wiped (NFR-3) |

If the tables of the library change, they are wiped once when this version is installed, and
the next opening scans everything again, some 8 minutes. Playlists and Favorites are not wiped with them.

Playlists are stored with Favorites, in the storage `015` made to outlive the library. It already holds
the user's favorites, so adding playlists to it must keep them: this upgrade brings a migration, although
Article VIII is on hold.

## Acceptance Criteria

- [x] **AC-1**: Given the app just upgraded, when Playlists opens, then it shows Favorites as it was, says
      there are no playlists yet, and no made-up name appears.
- [x] **AC-2**: When the user creates "Road" from Playlists and sends a song to it from Tracks, then
      "Road" shows 1 song, with that song's cover, and playing it sounds that song.
- [x] **AC-3**: Given two playlists with songs, when a song is sent to both in one go, then it is first in each and their covers show its own;
      when its options are opened again, then both appear as already holding it.
- [x] **AC-4**: When a song is sent to a new playlist, then the playlist exists with that song in it.
- [x] **AC-5 (failure)**: Given "Road", when the user tries to create " road ", then the app says the
      name is taken, keeps what was typed and creates nothing; with a blank name it cannot be confirmed.
      "favorites" is refused as a taken name too.
- [x] **AC-6**: Given a playlist with songs of several albums, when its third song is tapped, then it
      sounds, the queue follows the playlist's order, and Shuffle and Random album are enabled; given a
      queue from Tracks, then both are disabled.
- [x] **AC-7**: When a song is dragged from last to first and another is taken out, and the app is
      closed from recents and opened, then the playlist is as it was left.
- [x] **AC-8**: Given a playlist sounding, when it is deleted and confirmed, then it leaves the list,
      the music goes on with the same queue, and its songs are still in Library.
- [x] **AC-9 (failure)**: Given a playlist with songs on the SD card and in internal storage, when the
      card is ejected, then its songs are greyed in their place and do nothing when tapped, Play sounds
      the others, and the count does not change; with the card back, they recover by themselves.
      *Seen on the emulator with Android 11, 2026-12-30.*
- [x] **AC-10 (failure)**: Given a test song in a playlist, when its file is taken away and a scan ends,
      then it is still there, greyed, and can be taken out; when the file is put back unchanged and
      scanned, then it can be played.
- [x] **AC-11**: When a folder with songs in a playlist is removed from Folders, then they are greyed in
      the playlist; when it is added again and scanned, then they recover.
- [x] **AC-12**: `bin/test` passes tests of REQ-2, REQ-5, REQ-8, REQ-11 and REQ-14: repeated names and
      songs are refused, a song moved lands where it should with the rest in order, and an unavailable
      song keeps its place but is left out of the queue. Another passes in which saving fails: the notice
      is raised and the playlists stay as they were (NFR-6).
- [x] **AC-13**: `bin/build`, `bin/test` and `bin/lint` exit 0, the merged release manifest gains no
      permission, the Check of Article II holds, and `MockMusic.kt` and every `mock_playlist_` string are gone.
      Home's made-up data (002, REQ-58) stays. Amended by the user on 2026-12-25.
- [x] **AC-14**: Given a playlist with songs, when a version of the app that wipes the library is installed
      over this one and its scan ends, then the playlist holds the same songs in the same order, and they
      play.
- [x] **AC-15**: Given a playlist that holds one song of an album, when the album is sent to it, then the
      missing songs are last, in the album's order, and the one it had is there once, in its place; when
      the album's options are used again, then the playlist appears as already holding it. When an artist
      is sent to a new playlist, then it holds their available songs, album by album.
- [x] **AC-16**: When "Road" is renamed to "Autumn" from its options, then it appears as "Autumn", in its place by name,
      with the same songs in the same order; "road" is accepted for "Road", another playlist's name or "favorites" is
      refused as taken, and Cancel changes nothing. The options of Favorites have no Rename.

The test song of AC-10 goes in a folder made for the test, and only it is removed afterwards
(Article II).

## Bugs found

- **BUG-1** — **Fixed, 2026-12-30. AC-2: in landscape the keyboard hides the name field.** Seen on the emulator with
  Android 11, debug build.
  - Steps: turn the phone, open Playlists, tap +, tap Playlist, and type.
  - Expected: the field with what is typed, and Create. Seen: the title, Cancel and Create; the field has no room and
    what is typed cannot be read. Create is not hidden.
  - Fix: in landscape the dialog for a name, the one every place opens, has no title and puts the field and its buttons in
    one row. Seen on the emulator (new and renamed, with the text of a taken name) and on Soundwave (new).

## Out of Scope

- **Perceptor's playlists.** Reading the `.m3u8` files is a roadmap entry of its own, by the user's
  decision on 2026-12-24.
- **A playlist of songs similar to one.** 009, as the user confirmed on 2026-12-24.
- **Favorites.** `015`, built before this one. Songs are put in it with the heart, so Add to playlist does
  not list it.
- **Marking several songs at once in a list.** It needs a selection mode in every list; it can be added
  later without changing this.
- **Following a file that was renamed or moved.** For the scan it is a new song (006), so the playlist
  keeps the old one, greyed.
- **Exporting or sharing a playlist.** Blaster writes no files in the user's folders.
- **What happens when the queue ends.** Choosing "Random album" still changes nothing (002, REQ-30).
