---
title: Export Favorites and Playlists
spec_version: 0.1.0
created_at: 2026-12-26
last_updated: 2026-12-26
status: Draft
---

# SPEC: Export Favorites and Playlists (`spec.md`)

## Context & Goal

Favorites and the playlists exist only inside the app. Uninstalling it, or losing the key it is signed with,
loses them, and there is no way to take them out.

Once this ships, Settings has an "Export" row. Its screen says what a copy holds, and its button makes one
file and opens Android's share sheet, so the user sends it wherever they like: WhatsApp, Drive, mail. The
app does not choose a destination and keeps no copy the user can reach.

Only exporting is delivered, by the user's decision on 2026-12-26. Bringing a copy back is left for later, so
until then a copy cannot be restored from inside the app.

A copy of the playlists is not in the "Scope" of `docs/discovery.md`: this widens it. This spec takes over
the export of spec `023` (REQ-5 and REQ-7); its import (REQ-6) is out of scope here.

The interface belongs in spec `002` (Article XIV). What this spec says about it moves there, with the mockup
(`settings-export`, `settings-export-share`), before this is approved.

## Requirements

### Functional Requirements

- [ ] **REQ-1 (The row)**: Settings must have an "Export" row, in its Library group, that opens the Export
      screen.
- [ ] **REQ-2 (The screen)**: Must say that the copy holds Favorites and the playlists and not the music, and
      show how many songs Favorites has and how many playlists there are.
- [ ] **REQ-3 (The file)**: The "Export" button must make one file with Favorites and every playlist, with its
      name and its songs in their order. Songs that are not available at that moment (a folder not
      connected, a file gone) are included too.
      [NEEDS CLARIFICATION: which format? A file of Blaster's own (for example JSON) holds everything in one
      and can be read back later; `.m3u8` is read by other players, but takes one file per playlist.]
      [NEEDS CLARIFICATION: Favorites and the playlists remember each song by the path of its file, which only
      means something on this phone and with these folders. Must the copy also carry title, artist and album,
      so a song can be found again elsewhere, or be read by a person?]
      [NEEDS CLARIFICATION: only Favorites and playlists, or also History, what was heard and the choices of
      Settings?]
- [ ] **REQ-4 (Name)**: The file name must say it is Blaster's and the date, for example
      `blaster-backup-2026-12-26.json`.
      [NEEDS CLARIFICATION: is the date enough, or must two copies of the same day have different names?]
- [ ] **REQ-5 (Share)**: Once made, Android's share sheet must open with the file. Closing it without
      choosing must leave the user on the Export screen, with no notice.
- [ ] **REQ-6 (Nothing to export)**: [NEEDS CLARIFICATION: with no favorites and no playlists, is the button
      disabled, or does it export an empty copy?]
- [ ] **REQ-7 (Failure)**: If the file cannot be made, a notice must say so, and the share sheet must not open.

### Non-Functional & Operational Requirements

- [ ] **NFR-1 (Music untouched)**: Must write nothing in a library folder, and nothing outside the app's own
      private storage (Article II). No older copy need be kept.
- [ ] **NFR-2 (No network)**: The app must send nothing itself: what leaves the phone leaves through the app
      the user chooses (Article III).
- [ ] **NFR-3 (Only that file)**: The app that receives the copy must be able to read that file and nothing
      else of Blaster's, and not to change it.
- [ ] **NFR-4 (Nothing changes)**: Exporting must not change Favorites, the playlists or what is playing.
- [ ] **NFR-5 (Read back later)**: The file must say which version of its format it is, so that a later import
      can read the copies made before it.

## Android Surface Delta

| Kind | Change | Article |
| :-- | :-- | :-- |
| Permission | None | III |
| Component | `FileProvider` added, not exported, to hand the one file to the chosen app with a read-only grant | VII |
| Dependency | None declared today holds `FileProvider`: it comes from `androidx.core`, which the app already uses through other libraries. `/plan-feature` decides whether to declare it | X, XIII |
| Minimum API | Nothing above API 30 | IV |

The Check of Article II forbids `openOutputStream` in the app. Writing the copy to private storage and sharing
it needs no amendment, as long as the code does not use it.

## User-Facing Text

Proposed; it moves to spec `002` once decided.

| Resource name | Text | Shown when |
| :-- | :-- | :-- |
| `settings_export` | `Export` | Row of Settings and title of its screen |
| `settings_export_subtitle` | `Playlists and Favorites` | Under the row |
| `export_text` | `Save a copy of your Favorites and playlists outside Blaster. Your music is not included.` | Export screen |
| `export_favorites` | `Favorites` | Count of songs |
| `export_playlists` | `Playlists` | Count of playlists |
| `export_action` | `Export` | Button |
| `export_failed` | `The copy could not be made.` | Failure of REQ-7 |

The count of songs is a plural resource.

## Data Model Changes

None.

## Acceptance Criteria

- [ ] **AC-1**: Given Favorites and two playlists, when the user taps Export in the Export screen, then the
      share sheet opens with one file, named as in REQ-4.
- [ ] **AC-2**: Given that file sent to another app and opened, then it holds Favorites and both playlists,
      with their names and songs in order.
- [ ] **AC-3**: Given the share sheet open, when the user closes it without choosing, then the Export screen is
      there and nothing changed.
- [ ] **AC-4 (failure)**: Given the SD card out and a playlist with songs on it, when it is exported, then the
      copy still holds those songs and nothing crashes.
- [ ] **AC-5 (failure)**: Given no network, when the copy is shared to an app that needs it, then Blaster shows
      no error and does not crash.
- [ ] **AC-6**: `bin/build`, `bin/test` and `bin/lint` exit 0, with tests of what the file holds, including
      names with quotes, accents and line breaks, and songs that are not available.

## Out of Scope

- **Importing a copy.** Left for later by the user's decision. It will have to say what happens with playlists
  already there.
- **Saving straight to a folder of the phone** ("Save as"). The app would write outside its own storage,
  which needs Article II amended. The share sheet may not offer a way to save on the phone.
- **Automatic or scheduled copies.** A copy is made only when the user asks.
- **Copying the music or the covers.**
- **Reading or writing Perceptor's `.m3u8` playlists.** An entry of its own in the roadmap.
