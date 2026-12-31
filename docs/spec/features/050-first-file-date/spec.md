---
title: First File Date
spec_version: 0.1.0
created_at: 2026-12-31
last_updated: 2026-12-31
status: Approved
---

# SPEC: First File Date (`spec.md`)

## Context & Goal

Songs found by the same scan share their date added, and the date of their file orders them (`019`, REQ-6). That date
is read from the file as it is now, so replacing the files of an album by newly tagged ones moves it ahead of the
others of its scan (`019`, BUG-1).

Once this ships, the date that settles those ties is the one the file had when the song was first found. It is stored
once and never changes. The user's decision, 2026-12-31.

## Requirements

### Functional Requirements

- [ ] **REQ-1 (First file date)**: Each song must keep the date its file had when a scan first found it. It never
      changes: not when the file is read again, replaced under the same name, lost and found again, or its folder
      removed and added back. A file renamed or moved is a new song.
- [ ] **REQ-2 (Ties)**: Wherever songs or albums are ordered by date added, those with the same date added must
      follow each other by that date, newest first (oldest first when the order is reversed): Recently added, Albums
      and Tracks by date added, "Last added first" of a smart playlist, and the albums of one year that give a decade
      its cover. The date added itself is unchanged.

### Non-Functional & Operational Requirements

- [ ] **NFR-1 (Upgrade)**: Installing this must keep the library: no date added and no measured loudness is lost, and
      no file is read again because of it. For the songs already there, the first file date is the one their file has
      at the upgrade, so no list changes its order by upgrading.
- [ ] **NFR-2 (Later scans)**: The first scan after the upgrade must not count as the first of the library: the songs
      it finds are dated by the scan (`019`, REQ-6).

## Android Surface Delta

None.

## User-Facing Text

None.

## Data Model Changes

| Entity | Change | Nullable / default | Survives an upgrade? |
| :-- | :-- | :-- | :-- |
| `track`, in the library database | New: `firstModified`; the database goes to version 5 | Not null; for existing rows, their `modified` | Yes: ships a migration from 4, by the user's decision, though Article VIII is on hold |

No APK built before this one may be installed over it.

## Acceptance Criteria

- [ ] **AC-1**: Given two albums found by the same scan, when the files of the one behind are replaced by newly tagged
      ones with the same names and a scan reads them, then it stays behind in Recently added and in Albums by date
      added.
- [ ] **AC-2**: Given a library of the previous version, when this one is installed over it, then Recently added and
      Tracks by date added show what they showed, and the scan reads no file again.
- [ ] **AC-3 (failure)**: `bin/test` passes a test that upgrades a database of version 4 keeping every row, the dates
      added and the measured loudness, with `firstModified` equal to `modified`.
- [ ] **AC-4**: `bin/build`, `bin/test` and `bin/lint` exit 0, with tests that a song saved again keeps its first file
      date and of the order among songs added together.

## Out of Scope

- **Changing what the date added is.** `019`, REQ-6 stays.
- **Migrations for later changes of the library database.** Article VIII stays on hold.
