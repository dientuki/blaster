---
title: Settings Screen
spec_version: 0.2.0
created_at: 2026-12-25
last_updated: 2026-12-26
status: Approved
---

# SPEC: Settings Screen (`spec.md`)

## Context & Goal

Settings grew one row at a time, each brought by another spec, until the user found it incomplete on 2026-12-25. On
2026-12-26 the user redrew it in spec `002` (REQ-20), and most of it was built that day: the groups, the Errors
list, Export, About, and a Home screen page. Two things are left. The Home screen page is only drawn: its switches
and handles move, but Home does not change, and leaving the page forgets them. And Errors lists the unread files of every
folder, while the count beside its row is only of the connected ones.

Once this ships, the user chooses which sections Home shows and in which order, and that lasts. Errors lists
exactly the files that are counted.

Choosing the sections of Home was not in the "Scope" of `docs/discovery.md`; it now is. The copy of the playlists
that this spec once proposed is spec `024`. How everything looks is in spec `002`, REQ-20 and REQ-58.

## Requirements

### Functional Requirements

**The sections of Home**

- [x] **REQ-1 (Switches)**: A section turned off in Home screen must not be shown on Home, and must come back when it is
      turned on, in its place. All of them may be off: Home then shows only its title bar.
- [x] **REQ-2 (Order)**: Home must show its sections in the order given with the handles. A section turned off keeps its
      place in that order.
- [x] **REQ-3 (At once and for good)**: A change must be there the next time Home is seen, with nothing to confirm, and
      hold after the app is closed, updated or its process ends. At first all are on, in the order of 002, REQ-58.
- [x] **REQ-4 (Under the row)**: The Home screen row of Settings must say how many sections are on.
- [x] **REQ-5 (Only what is seen)**: Turning a section off must change only what Home shows: History and what was heard
      go on being recorded, and nothing is lost when it is turned on again.

**Errors**

- [ ] **REQ-6 (The same files)**: Errors must list the unread files of the connected folders only, those its row counts. A
      file that a later scan reads, or no longer finds, leaves the list. *Waiting on AC-7.*

### Non-Functional & Operational Requirements

- [x] **NFR-1 (Upgrade)**: Installing this must keep the folders, the choices of Settings, Favorites, the playlists and
      what was heard.
- [x] **NFR-2 (No flash)**: Home must never show, even for a moment, a section that is off or the order at first when
      another was chosen.
- [x] **NFR-3 (Another version's choice)**: A saved choice that names a section this version does not have, or lacks one
      that it has, must still be read: the unknown one is ignored, and the new one is on, after the rest. A choice that
      cannot be read at all counts as none.

## Android Surface Delta

None.

## User-Facing Text

None new. The strings of the page exist and are listed in spec `002`.

## Data Model Changes

None. The choice goes with the others in DataStore, not in Room.

## Acceptance Criteria

- [x] **AC-1**: Given Home screen, when Random is turned off and Home is opened, then Random is not there and the row of
      Settings says "3 sections shown"; when it is turned on again, then it is back in its place.
- [x] **AC-2**: Given Home screen, when Recently added is dragged to the top, then Home shows it first.
- [x] **AC-3**: Given both changes, when the app is closed from recents and opened, then Home opens with them, and no
      other section or order is seen while it loads.
- [x] **AC-4**: Given the four sections off, when Home is opened, then it shows its title bar and nothing else, with no crash.
- [x] **AC-5**: Given Recently played off, when a song is heard and the section is turned on, then that song is in it.
- [x] **AC-6 (failure)**: Given `broken.mp3`, a text file, in a library folder, when a scan ends, then Errors lists it with
      its folder; when it is deleted and a scan ends, then it is gone and the row is dimmed.
- [x] **AC-7 (failure)**: Given an unread file in a folder that is not connected, then neither the count nor Errors
      includes it.
      *Seen on the emulator with Android 11, 2026-12-30.*
- [x] **AC-8 (failure)**: `bin/test` passes tests of a saved choice with an unknown section, with one missing, repeated,
      empty and of nonsense, each read as NFR-3 says.
- [x] **AC-9**: Given Folders, Lock screen and Crossfade changed in the version before, when this one is installed over it, then
      they hold.
- [x] **AC-10**: `bin/build`, `bin/test` and `bin/lint` exit 0.

## Out of Scope

- **Choosing the theme.** The app follows the system, by the user's decision on 2026-12-26.
- **Saying why a file could not be read.** The reason is not kept today, and the mockup shows the name and the folder.
- **Exporting and importing.** Exporting is spec `024`; importing is left for later there.
- **Choosing the UI language.** It follows the phone, in English or Spanish (spec `030`, Article VI).
- **What Crossfade and Lock screen do.** Specs `017` and `002`.
- **How many entries each section holds**, or new sections. Spec `019`.
- **Equalizer, sleep timer, playback speed.** Features of their own, each with its spec.
