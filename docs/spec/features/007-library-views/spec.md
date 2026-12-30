---
title: Library Views
spec_version: 0.2.0
created_at: 2026-12-24
last_updated: 2026-12-24
status: Approved
---

# SPEC: Library Views (`spec.md`)

## Context & Goal

The scan (006) already keeps every song of the user's folders in the database, with all its artists
and genres, but nobody can see it: Library still shows eight made-up albums, and whatever song is
chosen, the clip shipped in the APK sounds.

This spec joins the two ends. Library shows the user's own artists, albums, genres and tracks,
tapping a song plays its file, and the covers inside the files reach every screen, the lock screen
and the widget. The made-up music and the demo clip are deleted; only the made-up playlists stay, by
the user's decision, until 008 brings the real ones. It is the first version usable as a daily player.

It delivers item 4 of the "Proposed spec order" in `docs/discovery.md` and entry 007 of
`docs/spec/roadmap.md`. The screens exist since 002 and the player since 010; both keep working as
they do, over real data.

## Requirements

What the screens show is in spec `002`, REQ-32 and REQ-43 to REQ-47, updated for this feature
(Article XIV). The requirements here are what lies behind it.

### Functional Requirements

**The library on screen**

- [x] **REQ-1 (Source)**: Every artist, album, genre and song shown must come from the scanned
      library. An artist or genre must list each album holding a song of theirs once, and a song with
      several artists or genres must count under each of them.
- [x] **REQ-2 (Same titles)**: Two albums with the same title and different album artists must be two
      entries, each opening its own songs.
- [x] **REQ-3 (Order in an album)**: Its songs must follow disc, then track number; songs with no track
      number go last in their disc, by title. A song with no disc number belongs to disc 1.
- [x] **REQ-4 (Album data)**: An album's year must be that of its first song that has one, and its
      genres those of all its songs, without repeats, in the order they appear.
- [x] **REQ-5 (No album)**: The songs with no album must be gathered into one album per artist, the first
      artist of each song. Songs with neither album nor artist make one more.
- [x] **REQ-6 (Up to date)**: Library must follow the scan by itself: songs appear as they are read,
      and changed ones are corrected, without reopening the app.

**What cannot be played**

- [ ] **REQ-7 (Unavailable)**: A song must count as unavailable when its file is missing or can no
      longer be read, or when its folder is in the list but is not connected. It stays in Library,
      marked as spec `002` describes, and becomes available by itself.
- [x] **REQ-8 (Removed folder)**: The songs of a folder the user removed from the list must disappear from
      Library, with the albums, artists and genres left empty. Adding the folder again must bring
      them back.

**Playing**

- [x] **REQ-9 (Real files)**: A chosen song must play its own file from the library folder, with the
      track gain kept by the scan (010, REQ-1 to REQ-4).
- [ ] **REQ-10 (Queue)**: Unavailable songs must be left out of a queue when it is made. A queue already
      made must not change with a scan or with a folder that comes or goes.
- [ ] **REQ-11 (Folder out of reach)**: When the current song cannot be played because its folder is not
      connected, or was removed from the list, playback must pause and keep the song, the queue and
      the position, instead of skipping. It must go on only when the user taps play. If the folder is
      still out of reach then, it stays paused and says so again; once it is back, the song goes on
      from where it was.
- [x] **REQ-12 (One bad file)**: When the file is missing or damaged but its folder is connected, the
      player must skip it (010, REQ-5).

**Covers**

- [x] **REQ-13 (Which cover)**: A song's cover must be the one embedded in its file, and an album's that of
      its first song that has one. A song with none shows its album's.
- [ ] **REQ-14 (Kept)**: The scan must keep a copy of every cover it finds in the app's private storage,
      never in the library folders, so covers are seen even when their folder is not connected.
- [x] **REQ-15 (Changed)**: When a song's file changes and brings another cover, the new one must
      replace the old one.
- [x] **REQ-17 (Once each)**: Songs with the same picture must share one copy, whatever their album. A copy that
      no song uses any more must be deleted when a scan ends. Asked for by the user on 2026-12-24.

**Leaving the demo behind**

- [x] **REQ-16 (Deleted)**: The made-up albums, songs and history, their drawn covers, the demo clip and
      the test songs of 010 must be gone from the app. Only the made-up playlists remain, until 008.

### Non-Functional & Operational Requirements

- [ ] **NFR-1 (Opening)**: With the user's 5,941 songs already scanned, Library must show them within 2
      seconds of the app being opened from scratch.
- [ ] **NFR-2 (Fluid)**: Lists must scroll without stutter with that library, covers included, also
      during a scan. A cover not ready yet must not stop or move the list.
- [x] **NFR-3 (Long queue)**: Choosing a song in Tracks must start it within 2 seconds, even though
      thousands of songs follow it.
- [ ] **NFR-4 (No false alarm)**: While the app is still finding out whether a folder is connected, its
      songs must not flash as unavailable.
- [x] **NFR-5 (Stay put)**: A scan that changes Library must not lose the user's place in a list.
- [ ] **NFR-6 (Interruptions)**: Taking the SD card out at any moment, on any screen, must never crash the
      app.
- [x] **NFR-7 (Read-only and offline)**: Nothing is written in the library folders (Article II) and no
      cover is looked up online (Article III).
- [ ] **NFR-8 (Followable)**: `bin/logcat` must show when playback pauses because a folder is out of
      reach, and which song and folder; and, when a scan ends, how many covers are kept and how many
      were deleted.
- [ ] **NFR-9 (Memory)**: Covers must reach the widget under the system's cap (002, NFR-3), whatever the
      size of the embedded picture.
- [ ] **NFR-10 (Scan still fits)**: Keeping the covers must not take the first scan over the 10 minutes of
      006 (NFR-1), nor leave a half-written copy if the app is closed.

## Android Surface Delta

| Kind | Change | Article |
| :-- | :-- | :-- |
| Permission | None. The files are read through the folder access of 005 | II, III |
| Component | None | VII |
| Dependency | `io.coil-kt.coil3:coil-compose` added: the stack's choice for covers. It loads them off the screen's thread, at the size drawn, and keeps them in memory, which Compose does not do. None of its network modules is added | III, IV, X, XIII |
| Minimum API | None above 30 | IV |

## User-Facing Text

The texts are in the table of spec `002` (Article XIV). This feature brings these:

| Resource name | Shown when |
| :-- | :-- |
| `unknown_artist` | A song with no artist, or an album of such songs |
| `unknown_album` | The songs with no album (REQ-5) |
| `various_artists` | A compilation with no album artist |
| `song_unavailable` | Spoken: an entry that cannot be played (REQ-7) |
| `library_no_songs` | The folders hold no Opus song |
| `history_empty` | History with nothing heard yet |
| `play_folder_unavailable` | Failure: playback paused because the folder is out of reach (REQ-11) |

`folders_empty`, `folder_add` and `scan_searching`, already there, are also shown in Library. Every
`mock_` string is deleted except those of the playlists.

## Data Model Changes

| Entity | Change | Nullable / default | Survives an upgrade? |
| :-- | :-- | :-- | :-- |
| `track` | New column: the hash of its cover's bytes, which is also the name of the copy | Null when the file has no cover | Wiped (Article VIII on hold) |

Changing the table wipes the database, so the next opening scans the whole library once more, some 6
minutes. The folders are kept apart (006, NFR-7) and stay.

## Acceptance Criteria

- [x] **AC-1**: Given the user's library scanned, when the app opens, then Artists, Albums, Genres and
      Tracks show that music and nothing made up, and the number of albums, artists and genres agrees
      with the totals in `bin/logcat`, plus the entries for songs without an album or artist.
- [x] **AC-2**: `bin/test` passes a test that takes `compilation.opus` and `second_disc.opus` through to
      what the views show: "Hagi plays J.S.Bach" by "Various Artists" is listed once under "Hagi" and
      once under "Furukawa Nobuo"; the album of "2285 Entr’acte" is listed under each of
      "Progressive metal", "Progressive rock", "Rock" and "Rock opera".
- [x] **AC-3**: `bin/test` passes tests of REQ-2, REQ-3, REQ-5, REQ-7 and REQ-8: two "Greatest Hits" stay
      apart, two discs come in order, songs with no album gather by artist, a missing file is
      unavailable, and a removed folder leaves nothing behind.
- [x] **AC-4**: When a song is tapped in an album, then that song sounds, and the app, the notification,
      the lock screen and, once `011` has fixed it, the widget show its title and real cover.
- [x] **AC-5**: When an album is played to the end of a song, then the next one follows in the order of
      the disc; the log shows the gain of each.
- [ ] **AC-6**: Given Tracks with the whole library, when it is scrolled end to end and a song in the
      middle is tapped, then it scrolls smoothly and the song sounds within 2 seconds.
- [x] **AC-7 (failure)**: Given a song of the SD card playing with the app on screen, when the card is
      ejected, then playback pauses with a notice, and Player keeps the song, the queue and the
      position. When play is tapped, then the notice comes back. With the card in again, nothing sounds
      until play is tapped, and then the song goes on from where it was.
      *Seen on the emulator with Android 11, 2026-12-30.*
- [x] **AC-8 (failure)**: Given the card ejected, then its songs, and the albums, artists and genres that
      only have songs there, are greyed with their covers, and tapping a grey song does nothing; with
      the card back, they recover by themselves.
      *Seen on the emulator with Android 11, 2026-12-30.*
- [x] **AC-9 (failure)**: Given a test song copied to a library folder and scanned, when it is chosen
      right after its file is taken away, and before another scan, then the notice says that it could
      not be played and the next song sounds; after a scan it is grey.
- [x] **AC-10**: When a folder is removed from Folders, then its music disappears from Library; when it is
      added again, then it is back.
- [x] **AC-11**: Given the first opening after this version is installed, then the user's songs appear while
      the scan is still running, scrolling meanwhile does not jump, and the scan ends within 10 minutes.
      Given no folder in the list, then Library invites the user to add one.
- [x] **AC-12**: Given a test song with no title, artist, album, genre or cover, then it is seen by its file
      name under "Unknown artist" and "Unknown album", with the drawn cover, and it plays.
- [x] **AC-13**: `bin/build`, `bin/test` and `bin/lint` exit 0, the merged release manifest gains no
      permission, the Checks of Articles II, III and V hold, and the APK holds neither the demo clip
      nor any `mock_` string beyond the playlists.
- [x] **AC-14**: `bin/test` passes a test that gives `compilation.opus` the hash of its cover, the same hash to
      another song with the same picture, and none to `r128.opus`. On the phone, the log of the scan
      counts far fewer covers than songs; when the cover of a test song is changed on the computer and
      scanned, then the new one is seen and the log counts one deleted.

The test songs of AC-9, AC-12 and AC-14 go in a folder made for the test, and only they are removed afterwards
(Article II).

## Out of Scope

- **Playlists.** 008 reads the real ones and deletes the made-up ones; until then they do nothing.
- **Fixing the widget.** 011. Here it only receives the real cover.
- **Measuring loudness.** 004. A song with no gain plays at its original level.
- **Forgetting songs whose file is gone.** They stay grey. A file renamed or moved is, for 006, a new
  song, so the old one stays grey beside it. A way to clean them needs its own spec.
- **Sorting, song options and what happens when the queue ends.** They keep doing nothing (002).
- **Search.** Not in the scope of `docs/discovery.md`.
- **Remembering the history, the queue or the position between runs.** The user chose an empty player
  (010).
- **A cover file beside the songs**, such as `cover.jpg`. Only the embedded one is read.
- **Starting again by itself when the card returns.** The user chose to tap play.
