---
title: Library Scan
spec_version: 0.1.1
created_at: 2026-12-24
last_updated: 2026-12-29
status: Approved
---

# SPEC: Library Scan (`spec.md`)

## Context & Goal

Blaster can read the tags of an Opus file (003) and knows which folders hold the user's music (005),
but nothing joins the two: no file in those folders has ever been opened. This spec walks the
folders, reads every song and keeps the result in a database on the phone, with every artist and
every genre each song carries.

The first scan reads the whole library, 5,941 songs in 436 albums on 2026-12-24. Later ones open only
new or changed files. Android does not say when Syncthing-Fork adds music, so Blaster looks again
each time it is opened and whenever the user asks. The user sees the progress, the real song count of
each folder and the time of the last scan. **Library keeps showing the made-up music, and the bundled
clip keeps sounding**: 007 shows the real files and plays them.

It delivers item 3b of the "Proposed spec order" in `docs/discovery.md`, and its notes on scanning
and on the library model.

## Requirements

What the screens show is in spec `002`, REQ-19, REQ-20, REQ-31, REQ-35 and REQ-38, updated for this
feature (Article XIV). The requirements here are what lies behind it.

### Functional Requirements

**When it scans**

- [ ] **REQ-1 (Start)**: A scan must start when the app is opened or returned to, when a folder is
      added, when an unavailable folder becomes connected with the app open, and when the user asks
      with "Rescan library" or by pulling down in Library or, since spec `039`, in Home.
- [ ] **REQ-2 (One at a time)**: Only one scan may run at once. Asking for another meanwhile changes
      nothing, except that a folder added or reconnected during a scan must be scanned too.
- [x] **REQ-3 (Leaving the app)**: A scan must go on while Android keeps the app alive, on screen or
      not. If Android ends it, the songs already read are kept and the next opening carries on with
      the rest.

**What it reads**

- [x] **REQ-4 (Files)**: Every `.opus` file in the connected folders and their subfolders must be
      found, whatever the case of its extension. Files and folders whose name starts with a dot must
      be ignored: Syncthing keeps unfinished downloads and old versions there.
- [x] **REQ-5 (Songs)**: Each song must keep its title, artists, album, album artists, track, disc,
      year, genres, compilation mark and R128 gains as the 003 reader returns them, and its duration.
      Every artist and genre is kept separately and in order.
- [ ] **REQ-6 (Missing tags)**: A song without some tag, or whose duration cannot be found, must
      still join the library with that piece missing. No value is invented.
- [x] **REQ-7 (Albums)**: Songs with the same album title and the same album artists must be one
      album, whatever subfolder they are in. Equal titles by different album artists are different
      albums. Without album artists, the first artist of the song takes their place, except in a
      compilation, where the title alone decides. A song without an album title belongs to none.
- [x] **REQ-8 (Only changes)**: A file whose size and modification date have not changed must not be
      opened again. A changed file must be read again and remain the same song.
- [x] **REQ-9 (Unreadable files)**: A file the reader cannot read must be left out, counted, and tried
      again only when it changes. It must not stop the scan.

**What disappears**

- [ ] **REQ-10 (Unavailable songs)**: A song whose file is gone, or whose folder is not connected, must
      become unavailable and never be deleted. It must become available again by itself, as the same
      song, when its file or folder is back.
- [ ] **REQ-11 (Removed folder)**: Removing a folder from the list must make its songs unavailable.
      Adding the same folder again must bring them back as the same songs. If it is being scanned,
      its scan stops.
- [ ] **REQ-12 (Folder count)**: A connected folder's count must be its available songs, and rise as
      they are read. A folder that is not connected keeps the last count it had.

### Non-Functional & Operational Requirements

- [x] **NFR-1 (First scan)**: The first scan of the user's library, from the SD card, must take no more
      than 10 minutes with the app on screen.
- [x] **NFR-2 (Later scans)**: With nothing changed, a scan of that library must take no more than 30
      seconds.
- [x] **NFR-3 (Out of the way)**: The app must stay fluid and the music must not cut while scanning.
- [ ] **NFR-4 (Interruptions)**: Taking the card out, losing access or closing the app during a scan must
      never crash it, lose songs already read, or leave a song half read.
- [x] **NFR-5 (Failed listing)**: Songs may be judged gone only in a subfolder that was listed
      completely. A listing that fails must not make songs of a connected folder unavailable.
- [x] **NFR-6 (Read-only)**: Nothing in the folders is ever changed (Article II).
- [x] **NFR-7 (Wiped database)**: If the database is wiped by an upgrade (Article VIII on hold), the
      next opening must rebuild it from the folders, which 005 keeps apart.
- [x] **NFR-8 (Followable)**: `bin/logcat` must show each scan's start and end, its duration, how many
      files were found, read, skipped as unchanged and unreadable, the name of each unreadable one,
      and the available songs, albums, artists and genres in the library.

## Android Surface Delta

| Kind | Change | Article |
| :-- | :-- | :-- |
| Permission | None | II, III |
| Component | None of our own. Room merges in a service that is not exported and that Blaster does not use | VII |
| Dependency | `androidx.room` (runtime, compiler and Gradle plugin) added: the stack's choice for the library, whose link tables and queries preferences cannot hold | IV, X, XIII |
| Dependency | `com.google.devtools.ksp` build plugin added: Room generates its code through it. Nothing of it reaches the APK | X, XIII |
| Minimum API | None above 30 | IV |

## User-Facing Text

The texts are in the table of spec `002` (Article XIV). This feature brings these:

| Resource name | Shown when |
| :-- | :-- |
| `scan_searching` | A scan is looking for files and does not know yet how many it must read |
| `scan_progress` | A scan is reading files |
| `scan_last` | Time of the last finished scan |
| `scan_never` | No scan has finished yet |
| `scan_unreadable` | Failure: files that could not be read (REQ-9) |
| `scan_failed` | Failure: the scan could not finish, for example with the phone's storage full |

`mock_last_scan` is deleted.

## Data Model Changes

The database is created here, with its schema exported.

| Entity | Change | Nullable / default | Survives an upgrade? |
| :-- | :-- | :-- | :-- |
| `track` | New: folder and path (unique together), size, modification date, title, track, disc, year, compilation, duration, track and album gains from the file, album, whether the file was found | Everything from the tags, the duration and the album are nullable | Wiped (Article VIII on hold) |
| `album` | New: title and album artists, unique together | Album artists may be empty | Wiped (Article VIII on hold) |
| `artist`, `genre` | New: name, unique | Not nullable | Wiped (Article VIII on hold) |
| `track` ↔ `artist`, `track` ↔ `genre`, `album` ↔ `artist` | New links, each with its position | Not nullable | Wiped (Article VIII on hold) |
| Unreadable file | New: folder, path, size and modification date | Not nullable | Wiped (Article VIII on hold) |

The time of the last scan is kept too; `/plan-feature` decides where.

## Acceptance Criteria

- [x] **AC-1**: Given a new install, when the Syncthing-Fork folder is added, then its scan starts by
      itself, Library, Settings and Folders show it advancing, and it ends within 10 minutes with
      Folders showing as many songs as `.opus` files the folder holds.
- [x] **AC-2**: When that scan ends, then the albums, artists and genres in `bin/logcat` match those
      counted from the same files on the computer.
- [x] **AC-3**: Given that library, when the app is closed and opened, then the log shows no file read
      again, the scan ends within 30 seconds and Settings shows its time.
- [x] **AC-4**: When one song is copied into the folder and another's tags are changed on the computer,
      and "Rescan library" is tapped, then the log shows exactly two files read. The same happens
      pulling down in Library.
- [x] **AC-5**: Given a first scan in progress, when the user leaves the app for a minute and returns,
      then it has advanced or finished; when the app is force-stopped halfway and opened, then it
      continues without reading again the songs already read.
- [x] **AC-6 (failure)**: Given a scan in progress, when the SD card is ejected, then the app does not
      crash and the folder shows as unavailable with its last count; with the card back and the app
      open, the scan carries on by itself.
      *Seen on the emulator with Android 11, 2026-12-30.*
- [x] **AC-7 (failure)**: Given an empty file named `broken.opus` and a text file with the same extension
      in the folder, when it is scanned, then the other songs are read, Settings says that 2 files
      could not be read, the log names them, and the next scan does not open them again.
- [x] **AC-8**: Given a song moved out of its folder, when it is scanned, then the count drops by one;
      with the song back in its place, the count recovers and the log shows it as the same song.
- [x] **AC-9**: When a scanned folder is removed and added again, then its count returns and the log
      shows no unchanged file read again.
- [x] **AC-10**: `bin/test` passes a test that takes `compilation.opus` and `second_disc.opus` through to
      what is stored: artists "Hagi" and "Furukawa Nobuo" apart and in order, every genre of the
      second apart and in order, and a duration of about 5 seconds for each.
- [x] **AC-11**: `bin/test` passes tests of the album rule: two "Greatest Hits" by different album
      artists are two albums; a compilation with a different artist per song is one, with and
      without album artists.
- [ ] **AC-12**: Given music playing, when a scan runs, then no cut is heard and the lists scroll
      smoothly.
- [x] **AC-13**: `bin/build`, `bin/test` and `bin/lint` exit 0, the merged release manifest gains no
      permission, and the Checks of Articles II and V return nothing.

## Out of Scope

- **Showing the real library.** 007 replaces the made-up music, and decides how a song with no title,
  artist or album is shown.
- **Playing the real files.** 007.
- **Covers.** 007 brings them to the screens and decides whether to keep reduced copies.
- **Playlists.** The `.m3u8` files are ignored until 008.
- **Measuring loudness.** Only the gains in the files are kept; 004 measures the rest.
- **Scanning with the app closed.** Nothing starts it in the background: no service or scheduled work.
- **Following a renamed or moved file.** It counts as a new song, and the old one becomes unavailable.
- **Forgetting unavailable songs.** They stay in the database; no spec cleans it yet.
- **A list of the unreadable files on screen.** The user chose the count alone; the names are in the log.
- **Other formats.** Blaster plays Opus only.

## Bugs found

- **BUG-1** — **2026-12-24: one scan of two folders found no file.** Not explained, and not seen again, nor in the pass of
  2026-12-25. Moved from `docs/pending.md` on 2026-12-26.
