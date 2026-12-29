---
title: Home Refresh
spec_version: 0.1.0
created_at: 2026-12-29
last_updated: 2026-12-29
status: Approved
---

# SPEC: Home Refresh (`spec.md`)

## Context & Goal

Pulling down in Library looks for new songs; in Home, the screen the app opens on, it does nothing. To see an album that Syncthing has just
brought, the user has to go to Library or Settings, or leave the app and come back. For you and Random cannot be changed at will either: they
stay the same until the app is closed from recents and opened again, or, for the mixes, until 12 hours pass.

Once this ships, pulling down in Home does the three things at once: it looks for new songs, which reach Recently added as they are found, and it
makes For you and Random again. Those two do not wait for the songs: they are made at once from the library as it is.

The "Scope" of `docs/discovery.md` has the Home screen and its mixes, but not a way to refresh them. The user asked for it on 2026-12-29. It
changes `016`, REQ-2 and REQ-7 (when the mixes and the artist of the day change), `019`, REQ-9 (when Random does) and `006`, REQ-1 (what
starts a scan).

## Requirements

What the screen shows is in spec `002`, REQ-78, as Article XIV asks. This spec says how it behaves. "Refresh" is what that gesture does.

### Functional Requirements

- [ ] **REQ-1 (New songs)**: A refresh must start a scan, as "Rescan library" does. With one already running it must not start another (`006`, REQ-2),
      but must do all the rest.
- [ ] **REQ-2 (Recently added)**: Must show the new albums once the scan finds them, without another gesture (`019`, REQ-7).
- [ ] **REQ-3 (For you)**: A refresh must make every mix again, by the rules of `016`, also with Home on screen and before 12 hours have passed. It
      counts as a renewal: the 12 hours start again from it. A mix whose rule leaves nothing to chance, as On repeat, may come out the same.
- [ ] **REQ-4 (Artist of the day)**: A refresh must choose another artist, when there is another. That one must stay until the next refresh or
      midnight, also after closing the app. Any other renewal keeps the artist, as today. Decided by the user on 2026-12-29.
- [ ] **REQ-5 (Random)**: A refresh must pick the albums of Random again, at random among those that can be played and were not in the row just before it:
      none may be repeated. With fewer than 5 others, the row must hold those there are, and not be filled up with the ones it had. Only when there is no other
      must it stay as it was. They must then stay as `019`, REQ-9 says, and only albums that were not in the row before may fill a free place.
      Decided by the user on 2026-12-29: rather few than repeated.
- [ ] **REQ-6 (No waiting)**: For you and Random must not wait for the scan: they are made from the songs the library holds at that moment. They must
      not be made a second time when the scan ends, so a new song may not be in them until the next renewal. A mix that was not there may still
      appear (`016`, REQ-2). Decided by the user on 2026-12-29.
- [ ] **REQ-7 (What plays goes on)**: A refresh must change neither the queue nor what sounds, also when it came from a mix that is no longer there.
- [ ] **REQ-8 (Progress)**: The bar of 002, REQ-78, must follow any scan that reads files, not only one started by a refresh. Decided by the user on
      2026-12-29.

### Non-Functional & Operational Requirements

- [ ] **NFR-1 (Quick)**: With the user's library, about 6,000 songs, the new For you and Random must be in sight within 2 seconds of the gesture,
      also while a scan reads files, and Home must not stutter. Until they are ready the old ones must stay, never an empty row.
- [ ] **NFR-2 (Rows in place)**: A refresh must not move the rows that did not change. For you and Random must be shown from their first card. New
      albums that arrive later must not move the scroll of Home (`019`, NFR-3).
- [ ] **NFR-3 (Missing music)**: With a folder out of reach, the refresh must work with what can be played: its songs go neither into For you nor into
      Random, and its albums stay greyed in Recently added (`019`, NFR-1).
- [ ] **NFR-4 (Failed scan)**: A scan that fails must not undo or stop the refresh of For you and Random. Settings says that it failed, as with any
      other scan; Home, like Library, says nothing.

## Android Surface Delta

None.

## User-Facing Text

No new text. `scan_progress`, which exists, is also spoken for the bar in Home. A failed scan uses `scan_failed`, under Rescan library in Settings.

## Data Model Changes

None. The artist of the day is already kept, with its day, among the preferences.

## Acceptance Criteria

- [ ] **AC-1**: Given Home, when the user pulls down at the top, then the refresh animation shows and goes away by itself, and `bin/logcat` shows that a
      scan started.
- [ ] **AC-2**: Given an album newer than the rest just copied to `music dev`, when the user refreshes Home and touches nothing else, then it becomes the
      first of Recently added.
- [ ] **AC-3**: Given a library with many albums and genres, when the user refreshes, then Random holds five albums that were not in it and For you other mixes within 2
      seconds, both rows from their first card, and tapping a mix plays what its card says.
- [ ] **AC-4**: Given enough new files for the scan to take a while, when the user refreshes, then For you and Random change while the bar is still in
      sight, and do not change again when it goes away.
- [ ] **AC-5**: Given Artist of the day, when the user refreshes, then its songs are mostly those of another artist; after closing the app from recents
      and opening it the same day, it is still that one.
- [ ] **AC-6**: Given a mix playing, when the user refreshes, then the music does not cut and the queue is the same.
- [ ] **AC-7**: Given files to read, when the app is opened on Home with no gesture, then the bar shows under the title and goes away when the scan ends.
- [ ] **AC-8**: Given a refreshed Home, when the user visits Library, turns the phone and goes back, then For you and Random are those of the refresh.
- [ ] **AC-9**: Given Home with every section turned off in Settings, or with folders and no songs, when the user pulls down, then a scan starts and
      nothing crashes.
- [ ] **AC-10 (failure)**: Given a folder of the library out of reach, when the user refreshes, then nothing crashes, no album or song of it is in
      Random or For you, and its albums in Recently added are greyed.
- [ ] **AC-11 (failure)**: Given no folders, when the user pulls down in Home, then it still says so and offers Add folder, and nothing crashes.
- [ ] **AC-12**: `bin/test` passes tests of the renewal by a refresh: every mix is made again before 12 hours and with Home on screen, the 12 hours start
      again, and the artist is another when there is another, the same when there is only one, and is kept by the other renewals of that day.
      Also of Random: with a refresh it repeats none, holds fewer when there are few others, also after the library changes, and stays the same when there is no other.
- [ ] **AC-13**: `bin/build`, `bin/test` and `bin/lint` exit 0.

This feature reads no new tag, so it owes no new fixture (Article IX).

## Out of Scope

- **Refreshing Recently played.** It already changes by itself when a song is heard (`019`, REQ-2).
- **Refreshing one row alone, or a button for it.** The user asked for one gesture for all, the one Library has.
- **Pulling down in Library making For you and Random again.** There it only looks for songs, as today.
- **Saying how many songs were found.** Nobody has asked for it.
- **Reading again files that have not changed.** `006`, REQ-8.
