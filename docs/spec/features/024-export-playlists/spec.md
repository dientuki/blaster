---
title: Export Favorites and Playlists
spec_version: 0.2.0
created_at: 2026-12-26
last_updated: 2026-12-26
status: Approved
---

# SPEC: Export Favorites and Playlists (`spec.md`)

## Context & Goal

Favorites and the playlists exist only inside the app. Uninstalling it, or losing the key it is signed with,
loses them, and there is no way to take them out.

The Export row of Settings and its screen are already drawn (spec `002`, REQ-20), with a button that does nothing.
Once this ships, that button makes one file and opens Android's share sheet, so the user sends it wherever they
like: WhatsApp, Drive, mail. The app does not choose a destination.

Only exporting is delivered, by the user's decision on 2026-12-26. Bringing a copy back is left for later, so
until then a copy cannot be restored from inside the app. The copy was not in the "Scope" of `docs/discovery.md`; it now is.

## Requirements

### Functional Requirements

- [ ] **REQ-1 (The file)**: The "Export" button must make one JSON file with Favorites and every playlist, each
      playlist with its name, and the songs of each in the order the app shows them. A playlist with no songs is included.
- [ ] **REQ-2 (Each song)**: Each song must carry the path by which the app remembers it and, when the library knows
      them, its title, all its artists, one by one, and its album, so that a person can read the copy and a later
      import can find the song elsewhere.
- [ ] **REQ-3 (Songs out of reach)**: Songs that are not available at that moment (a folder not connected or removed, a
      file gone) must be included too. One the library no longer knows carries only its path.
- [ ] **REQ-4 (Name)**: The file must be named `blaster-backup-` and the date of the phone, as in
      `blaster-backup-2026-12-26.json`. Two copies of one day have the same name.
- [ ] **REQ-5 (Share)**: Once made, Android's share sheet must open with the file. Closing it without
      choosing must leave the user on the Export screen, with no notice.
- [ ] **REQ-6 (Nothing to export)**: With no favorites and no playlists, the button must be dimmed and do nothing. It
      must be so too while they, or the library, are not loaded yet.
- [ ] **REQ-7 (Failure)**: If the file cannot be made, a notice must say so, and the share sheet must not open.
- [ ] **REQ-8 (The counts)**: The screen must say how many songs Favorites has, as "86 songs", and how many playlists there are.

### Non-Functional & Operational Requirements

- [ ] **NFR-1 (Music untouched)**: Must write nothing in a library folder, and nothing outside the app's own
      private storage (Article II). Only the last copy is kept there.
- [ ] **NFR-2 (No network)**: The app must send nothing itself: what leaves the phone leaves through the app
      the user chooses (Article III).
- [ ] **NFR-3 (Only that file)**: The app that receives the copy must be able to read that file and nothing
      else of Blaster's, and not to change it.
- [ ] **NFR-4 (Nothing changes)**: Exporting must not change Favorites, the playlists or what is playing.
- [ ] **NFR-5 (Read back later)**: The file must say that it is Blaster's and which version of its format it is, 1, so that a later
      import can read the copies made before it.
- [ ] **NFR-6 (Whole or none)**: A copy cut short must never be shared.
- [ ] **NFR-7 (Any name)**: Names with quotes, backslashes, line breaks, accents, emoji or any script must come out as they are,
      in a file that any JSON reader accepts.

## Android Surface Delta

| Kind | Change | Article |
| :-- | :-- | :-- |
| Permission | None | III |
| Component | `androidx.core.content.FileProvider` added, not exported, to hand the one file to the chosen app with a read-only grant | VII |
| Dependency | None: `FileProvider` is in `androidx.core`, which the app already uses through its other libraries | X, XIII |
| Minimum API | Nothing above API 30 | IV |

The Check of Article II forbids `openOutputStream` in the app. Writing the copy to private storage and sharing
it needs no amendment, as long as the code does not use it.

## User-Facing Text

The other strings of the screen exist and are listed in spec `002`. The count of songs uses `song_count`, which exists.

| Resource name | Text | Shown when |
| :-- | :-- | :-- |
| `export_failed` | `The copy could not be made.` | Failure of REQ-7 |

## Data Model Changes

None.

## Acceptance Criteria

- [x] **AC-1**: Given Favorites and two playlists, when the user taps Export in the Export screen, then the
      share sheet opens with one file, named as in REQ-4.
- [ ] **AC-2**: Given that file sent to another app and opened, then it holds Favorites and both playlists,
      with their names and songs in order. (Waiting: sending it to an app, `docs/pending.md`. The file itself was seen
      holding this.)
- [x] **AC-3**: Given the share sheet open, when the user closes it without choosing, then the Export screen is
      there and nothing changed: Favorites, the playlists and what plays are as before.
- [x] **AC-4 (failure)**: Given the SD card out and a playlist with songs on it, when it is exported, then the
      copy still holds those songs and nothing crashes.
      *Seen on the emulator with Android 11, 2026-12-30.*
- [x] **AC-5 (failure)**: `bin/test` passes a test where the copy cannot be written: no file is left with the name of a copy, and the
      caller is told.
- [x] **AC-6 (failure)**: Given no favorites and no playlists, then the button is dimmed and does nothing.
- [x] **AC-7**: `bin/test` passes tests of what the file holds: the order, a playlist with no songs, names as in NFR-7,
      a song that is not available and one the library does not know.
- [x] **AC-8**: `bin/build`, `bin/test` and `bin/lint` exit 0, the merged manifest gains the provider and no permission, and the
      Check of Article II returns nothing.

## Out of Scope

- **Importing a copy.** Left for later by the user's decision. It will have to say what happens with playlists
  already there.
- **History, what was heard and the choices of Settings.** By the user's decision on 2026-12-26.
- **Saving straight to a folder of the phone** ("Save as"). The app would write outside its own storage,
  which needs Article II amended. The share sheet may not offer a way to save on the phone.
- **Automatic or scheduled copies.** A copy is made only when the user asks.
- **Copying the music or the covers.**
- **Reading or writing Perceptor's `.m3u8` playlists.** An entry of its own in the roadmap.
