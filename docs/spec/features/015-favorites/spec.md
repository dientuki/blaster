---
title: Favorites
spec_version: 0.2.0
created_at: 2026-12-24
last_updated: 2026-12-24
status: Approved
---

# SPEC: Favorites (`spec.md`)

## Context & Goal

The options sheets of a song and of an album (002, REQ-51 and REQ-53) already have a heart, but
tapping it does nothing. The user has no way to mark the music they like, nor a place to find it
together.

Once this ships, Blaster comes with one playlist of its own, Favorites. The heart puts a song, or
all the songs of an album, in it, and takes them out again. Favorites is always in Playlists, where
it opens and plays like any list of songs. Adding and taking out is all that can be done to it: it
cannot be deleted, renamed or reordered.

It delivers part of the "Playlists" item of the scope in `docs/discovery.md`. It has no entry of its
own in `docs/spec/roadmap.md`; `008` left it for this spec. It is built before `008`, by the user's decision
on 2026-12-24: it brings the first screen that shows the songs of a playlist, which `008` then reuses.

## Requirements

### Functional Requirements

**Adding and taking out**

- [x] **REQ-1 (A song)**: The heart in a song's options must add the song to Favorites, or take it out
      if it is there, and always show which of the two is the case.
- [x] **REQ-2 (An album)**: The heart in an album's options must show as marked only when all the
      album's songs are in Favorites. Tapping it unmarked must add the ones missing; tapping it marked
      must take them all out, also those that were added one by one. It covers every song of the album,
      the unavailable ones included.
- [ ] **REQ-3 (Songs, not albums)**: Favorites must hold songs only. Adding an album adds the songs it
      has at that moment; a song that joins the album later is not added by itself.
- [x] **REQ-4 (Once each)**: Favorites must hold a song at most once. A song already there keeps its
      place when its album is added.
- [x] **REQ-5 (Same everywhere)**: A change must be seen at once wherever the song, its album or
      Favorites is shown.

**The playlist**

- [x] **REQ-6 (Always there)**: Favorites must exist from the first opening, also when empty, and be the
      first entry in Playlists, with its song count. The user must not be able to delete it, rename it
      or change its order.
- [x] **REQ-7 (Contents)**: Opening it must show its songs, and say how to add some when it has none.
- [ ] **REQ-8 (Order)**: Its songs must be shown and played last added first. The songs of an album added
      together must stay together, in the album's order. A song taken out and added again counts as new.
      Decided by the user on 2026-12-24.
- [x] **REQ-9 (Play)**: Tapping a song must play Favorites from it, and Play from its first song that
      can be played. The queue is Favorites in its order, without its unavailable songs.
- [ ] **REQ-10 (Shuffle)**: Favorites must be playable shuffled. While the queue comes from it, Shuffle
      and "Random album" must be enabled (002, REQ-29 and REQ-30), whatever albums its songs belong to,
      also after Play next or Add to queue.
- [x] **REQ-11 (Queue apart)**: Adding or taking out songs must not change a queue already made from
      Favorites, nor stop what sounds.

**Missing songs**

- [x] **REQ-12 (Greyed)**: An unavailable song (007, REQ-7), or one whose folder the user removed from
      the list, must stay in Favorites in its place, greyed, and count as one of its songs. It must do
      nothing when tapped, and recover by itself when its file or folder is back.
- [x] **REQ-13 (Taking out a missing song)**: The user must be able to take an unavailable song out of
      Favorites.

### Non-Functional & Operational Requirements

- [ ] **NFR-1 (Kept)**: Favorites must survive closing the app, its process being killed and restarting
      the phone. A change must be saved as soon as it is made, and an album added or taken out whole or
      not at all.
- [x] **NFR-2 (Failure)**: A change that could not be saved must be explained in a notice, and the heart
      must go back to showing what is really saved.
- [x] **NFR-3 (Scans)**: No scan, whatever it finds or misses, may take a song out of Favorites. A song
      whose file changed, such as with corrected tags, stays in it.
- [x] **NFR-4 (Upgrades)**: Favorites must survive every upgrade of the app, also one that wipes the
      library while Article VIII is on hold. Each song must come back, in its place, once the scan finds
      the same file in the same folder. Until then, Favorites must not lose it. Decided by the user on
      2026-12-24.
- [x] **NFR-5 (Read-only)**: Favorites must live only in Blaster's own storage. Nothing is written in a
      library folder nor in a file's tags (Article II).
- [ ] **NFR-6 (Fluid)**: Favorites with 1,000 songs must open and scroll without stutter.

## Interface

Spec `002` is the only source for the interface (Article XIV): REQ-56 (the heart), REQ-57 (the
Favorites screen), REQ-18 (its row in Playlists), REQ-21, REQ-51 and REQ-53, and its text table. The
mockup draws it.

## Android Surface Delta

None. No permission, component or dependency is added, and no call above API 30 is needed.

## User-Facing Text

Also in the table of spec `002`.

| Resource name | Text | Shown when |
| :-- | :-- | :-- |
| `playlist_favorites` | `Favorites` | Entry in Playlists and heading of its screen |
| `favorites_empty` | `No favorites yet. Tap the heart in the options of a song or album.` | Favorites with no songs |
| `option_remove_from_favorites` | `Remove from favorites` | Spoken: the heart when marked |
| `favorites_save_failed` | `Favorites could not be changed.` | Failure: the phone could not store it, such as with no space left (NFR-2) |

`option_add_to_favorites` (spoken: the heart when unmarked), `song_count`, `song_unavailable`,
`action_play` and `action_shuffle` already exist.

## Data Model Changes

| Entity | Change | Nullable / default | Survives an upgrade? |
| :-- | :-- | :-- | :-- |
| Favorite | New: which song, and its place in the order in which songs were added | Not null; each song once | Yes, also when the library is wiped (NFR-4) |

If the tables of the library change, they are wiped once when this version is installed, and
the next opening scans everything again, some 8 minutes. Favorites is not wiped with them, from this
version on.

## Acceptance Criteria

- [x] **AC-1**: Given the app just installed, when Playlists opens, then Favorites is first with 0 songs;
      opening it shows how to add some, with Play and shuffle dimmed, and nothing offers to delete,
      rename or reorder it.
- [x] **AC-2**: When the heart of a song is tapped in Tracks, then it fills; the options of the same song
      in its album show it filled too, and Favorites holds the song. When it is tapped again, then
      Favorites no longer holds it.
- [x] **AC-3**: Given an album with one song in Favorites, then the album's heart is unmarked; when it is
      tapped, then it is marked and Favorites holds each of the album's songs once; when it is tapped
      again, then Favorites holds none of them.
- [x] **AC-4**: Given an album whose songs are all in Favorites, when one is taken out, then the album's
      heart is unmarked.
- [x] **AC-5**: Given Favorites with songs of several albums, when its third song is tapped, then it
      sounds, the queue follows the order of Favorites, and Shuffle and Random album are enabled; when the
      song that sounds is taken out, then it goes on and the queue does not change.
- [x] **AC-6**: Given songs in Favorites, when the app is closed from recents and opened, and when the
      phone is restarted, then the same songs are there in the same order.
      *Seen on the emulator with Android 11, 2026-12-30.*
- [x] **AC-7 (failure)**: Given Favorites with songs on the SD card and in internal storage, when the card
      is ejected, then its songs are greyed in their place and do nothing when tapped, Play sounds the
      others, and the count does not change; with the card back, they recover by themselves.
      *Seen on the emulator with Android 11, 2026-12-30.*
- [x] **AC-8 (failure)**: Given a test song in Favorites, when its file is taken away and a scan ends, then
      it is still there, greyed, and its options let it be taken out. Given it was not taken out, when the
      file is put back and scanned, then it can be played.
- [x] **AC-9**: When a folder with songs in Favorites is removed from Folders, then they are greyed there;
      when it is added again and scanned, then they recover.
- [x] **AC-10**: `bin/test` passes tests of REQ-2, REQ-4, REQ-9 and REQ-12: the album's heart is marked only
      with all its songs in, no song is added twice, and an unavailable song keeps its place but is left
      out of the queue.
- [x] **AC-11 (failure)**: `bin/test` passes a test in which saving fails: the notice is raised and the
      heart shows what is saved.
- [x] **AC-12**: `bin/build`, `bin/test` and `bin/lint` exit 0, the merged release manifest gains no
      permission, and the Check of Article II holds.
- [x] **AC-13**: Given Favorites with songs, when another song is added and then an album of several, then
      the album's songs are at the top in the album's order, followed by that song and the ones before.
- [x] **AC-14**: Given Favorites with songs, when a version of the app that wipes the library is installed
      over this one and its scan ends, then Favorites holds the same songs in the same order, and they play.

The test song of AC-8 goes in a folder made for the test, and only it is removed afterwards
(Article II).

## Out of Scope

- **Playlists of the user's own.** 008. Until it is built the made-up playlists stay under Favorites and
  do nothing, and so does "Add to playlist". 008 must then refuse "Favorites" as a name.
- **Marking an artist or a genre.** The user asked for songs and albums, and an artist's sheet has no
  heart by 002, REQ-55.
- **A list of favorite albums.** An album only brings its songs (REQ-3).
- **A heart anywhere else**, such as Now playing, the notification, the lock screen or the widget. The
  user asked to give an action to the menus that exist; another place needs its own change to 002.
- **Reordering or sorting Favorites.** Songs are only added and taken out, by the user's decision on
  2026-12-24.
- **Following a file that was renamed or moved.** For the scan it is a new song (006), so Favorites keeps
  the old one, greyed.
- **Sharing favorites with Perceptor.** There is no network (Article III) and the files are read-only
  (Article II).
