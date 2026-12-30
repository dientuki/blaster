---
title: Library Folders
spec_version: 0.2.0
created_at: 2026-12-24
last_updated: 2026-12-24
status: Approved
---

# SPEC: Library Folders (`spec.md`)

## Context & Goal

Blaster cannot reach any music on the phone. Its Folders screen, built by 002, shows three made-up
folders, and its add and remove buttons do nothing. Android gives an app no access to a folder until
the user picks it in the system's own folder picker.

This spec makes that screen real. The user adds a folder through the picker, typically the one
Syncthing-Fork fills on the SD card, sees whether Blaster can reach each one, and removes those no
longer wanted. Blaster remembers them and may only read them. It does not look at what they hold:
the library keeps showing 002's made-up music until 006 scans these folders.

It delivers the "Library folders chosen by the user" item of the scope in `docs/discovery.md`, and
item 3a of its "Proposed spec order".

## Requirements

What the Folders screen shows and how it behaves is in spec `002`, REQ-19, REQ-35, REQ-36,
REQ-37 and REQ-39, updated for this feature (Article XIV). The requirements here are what lies behind it.

### Functional Requirements

- [x] **REQ-1 (Adding)**: Add folder must open the system's folder picker. The chosen folder must
      join the list, with access to it and to everything inside it. Leaving the picker without
      choosing changes nothing.
- [ ] **REQ-2 (Where)**: Folders on internal storage and on removable storage must be accepted, as
      many as the user wants. A folder offered by another app, such as a cloud or network drive,
      must be refused.
- [ ] **REQ-3 (No overlap)**: A folder that is inside one already in the list, or that contains one,
      must be refused, whatever the state of the one in the list. No file may belong to two folders.
      Folders whose names merely start alike, such as `Music` and `Music 2`, do not overlap.
- [ ] **REQ-4 (Same folder)**: Choosing a folder already in the list must never list it twice. If
      its access was lost, this must restore it.
- [ ] **REQ-5 (Remembering)**: The list must survive closing the app, restarting the phone and
      updating the app.
- [ ] **REQ-6 (State)**: Each folder must be in one of three states: connected, when it can be read;
      unavailable, when its card is out or the folder no longer exists; access lost, when Android no
      longer lets Blaster read it.
- [ ] **REQ-7 (Coming back)**: An unavailable folder must become connected by itself when the same
      card, or the folder, is back. A folder on another card is another folder.
- [ ] **REQ-8 (Removing)**: Removing a folder must take it off the list and give its access back to
      Android. It must work in any of the three states.

### Non-Functional & Operational Requirements

- [x] **NFR-1 (Read-only)**: Only read access may be requested and kept, and nothing in a folder is
      ever changed, removing it from the list included (Article II).
- [ ] **NFR-2 (Not looking inside)**: No folder's contents may be listed, counted or opened. Finding
      out the state must take the same time for an empty folder as for one with thousands of files.
- [ ] **NFR-3 (Fresh state)**: The states must be checked whenever Folders is opened or the app
      returns to it. With the screen open, taking a card out or putting it in must show within 5
      seconds of Android reporting it.
- [ ] **NFR-4 (Never silent)**: A folder must leave the list only when the user removes it. Losing
      the card, the folder or the access changes its state and nothing else.
- [x] **NFR-5 (Database wipes)**: The list must not depend on the database that 006 creates, which
      may be wiped on any upgrade while Article VIII is on hold.

Android 11's picker does not allow choosing the root of internal storage or of a card, `Download`, or
anything in `Android/data/`. It says so itself; Blaster adds nothing.

## Android Surface Delta

None. The picker needs no permission and no manifest entry, and works the same on Android 11.
`androidx.datastore:datastore-preferences` (002) is already there to keep the list.

## User-Facing Text

The texts are in the table of spec `002` (Article XIV). This feature brings these:

| Resource name | Shown when |
| :-- | :-- |
| `folders_empty` | The list has no folders |
| `folder_access_lost` | State of a folder whose access was lost (REQ-6) |
| `location_internal`, `location_sd_card` | Where each folder is |
| `song_count_unknown` | Spoken: the animation in place of the song count |
| `folder_remove_title`, `folder_remove_text` | Confirmation before removing |
| `folder_remove_confirm`, `folder_remove_cancel` | Its buttons |
| `folder_overlaps` | Failure: the folder overlaps another (REQ-3) |
| `folder_already_added` | Failure: the folder is already in the list, with its access (REQ-4) |
| `folder_not_local` | Failure: the folder belongs to another app (REQ-2) |
| `folder_add_failed` | Failure: Android did not grant lasting access |

The `mock_folder_` and `mock_location_` strings are deleted.

## Data Model Changes

None. Room arrives with 006.

## Acceptance Criteria

- [x] **AC-1**: Given the app just installed, when Folders is opened, then it lists no folder and
      invites the user to add one.
- [x] **AC-2**: When the user adds the folder Syncthing-Fork fills on the SD card, and another on
      internal storage, then both are listed with their path, where they are, the animation in place
      of the song count, and "Connected".
- [x] **AC-3**: Given those two folders, when the app is swiped away and the phone restarted, then
      both are still listed and connected.
      *Seen on the emulator with Android 11, 2026-12-30.*
- [x] **AC-4**: When the user opens the picker and goes back without choosing, then the list is
      unchanged.
- [x] **AC-5 (failure)**: Given `Music/Perceptor` in the list, when the user chooses `Music` on the
      same storage, or a folder inside `Music/Perceptor`, then it is not added and a notice names
      `Music/Perceptor`. When the user chooses `Music/Perceptor` itself, then it is listed once and
      a notice says it is already there.
- [x] **AC-6 (failure)**: Given Folders open, when the SD card is ejected, then its folder changes to
      "Unavailable" within 5 seconds without disappearing; with the card back, it returns to
      "Connected" by itself.
      *Seen on the emulator with Android 11, 2026-12-30.*
- [x] **AC-7 (failure)**: Given a folder in the list, when its access is cleared in Android's settings
      for Blaster, then it is still listed, saying that access was lost; when the user adds it
      again, then it is listed once, as "Connected".
      *Seen on the emulator with Android 11, 2026-12-30.*
- [x] **AC-12**: Given a folder whose access was lost, when the user taps it, then the picker opens
      at that folder; when they use it, then it is "Connected", with no notice.
      *Seen on the emulator with Android 11, 2026-12-30.*
- [x] **AC-8 (failure)**: Given a folder in the list, when it is renamed with `bin/adb shell mv`, then it
      shows as "Unavailable"; with its name back, as "Connected". When it is renamed with Android's
      own Files app, which also withdraws every app's access to it, then it shows that access was
      lost.
      *Seen on the emulator with Android 11, 2026-12-30.*
- [x] **AC-9**: When the user taps remove and cancels, then nothing changes. When they confirm, then
      the folder leaves the list, stays off it after reopening the app, and its files are still on
      the phone.
- [x] **AC-10**: `bin/test` passes tests of the overlap rule: same folder, parent, child, siblings,
      `Music` against `Music 2`, and the same path on two different storages.
- [x] **AC-11**: `bin/build`, `bin/test` and `bin/lint` exit 0, the merged release manifest gains no
      permission, and the Check of Article II returns nothing.

## Out of Scope

- **Looking inside the folders.** Finding songs, reading tags and counting are 006. Until then the
  animation of 002's REQ-35 stays in place of the count.
- **Real music in the library.** Library, playback and playlists stay made up until 006 and 007
  replace them. Adding a folder changes nothing outside the Folders screen.
- **Rescan.** The row in Settings stays inert until 006.
- **What removing a folder does to its songs.** There are none yet; 006 decides it.
- **Asking for a folder on first launch.** The app still opens on Library (002, REQ-2).
- **Following a renamed or moved folder.** It shows as unavailable; the user adds it again.
