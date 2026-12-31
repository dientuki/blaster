---
title: First File Date — Implementation Plan
spec_version: 0.1.0
last_updated: 2026-12-31
status: Approved
---

# PLAN: First File Date (`plan.md`)

## Approach

A column `firstModified` on `TrackEntity`, set in `LibraryDao.save` as `existing?.firstModified ?: file.modified`,
as `added` is kept there. It travels through `ScannedSong`, `Song` and `Album` (`Album.modified` becomes
`firstModified`), and every order by date added ties by it. `Song.modified` stays: the loudness measuring needs the
file's current date.

`openLibraryDatabase` gets one `Migration(4, 5)`: add the column and copy `modified` into it. The destructive fallback
stays for every other step (Article VIII on hold).

`LibraryScanner` takes a scan as the first one when the stored version differs from `LIBRARY_VERSION`, which was right
only while every new version wiped. It becomes "older than the last version that wiped", a constant at 4.

## New Concepts

- **Room `Migration`** for the library database (the playlists already use them): like a TypeORM or Prisma migration,
  SQL run once when the schema number goes up.

## Files

| File | New / Modified | What changes |
| :-- | :-- | :-- |
| `LibraryDatabase.kt` | Modified | Version 5, the column, `SavedTrack`, `save`, `scannedSongs`, the migration |
| `LibraryScanner.kt`, `ScanPlan.kt` | Modified | Which scan is the first one |
| `LibraryBuilder.kt`, `Library.kt`, `Sorting.kt`, `SmartRules.kt`, `Decades.kt` | Modified | Ties by `firstModified` |
| `app/schemas/…LibraryDatabase/5.json` | New | Exported by the build |
| `app/src/test/…/LibraryMigrationTest.kt` | New | The migration and the date kept |
| `ScanPlanTest.kt`, `SortingTest.kt`, `HomeRowsTest.kt`, `SmartRulesTest.kt`, `LibraryBuilderTest.kt` | Modified | The new name and cases |

## Steps

1. Database: column, migration, `save`; the first-scan rule. `bin/test`.
2. Orders: carry `firstModified` and tie by it. `bin/test`.
3. Phone: AC-1 and AC-2.

## Skills

None.

## Surface Freeze

- **A date of creation from the file or `MediaStore`**: SAF gives only the last modification, which is what is stored.

## Data Model

`track.firstModified INTEGER NOT NULL`. `MIGRATION_4_5`: `ALTER TABLE` with a default of 0, then
`UPDATE track SET firstModified = modified`. Tested with `MigrationTestHelper`.

## Risks

| Risk | How it fails | Mitigation |
| :-- | :-- | :-- |
| The migration is not registered | The fallback wipes, silently: dates and loudness gone | Test that opens a version 4 database as the app does |
| The scan after the upgrade counts as the first | New songs dated by their file, silently | The constant and its test in `ScanPlanTest` |
| `save` overwrites the date | BUG-1 again | Test that saves a song twice |

## Tests

- `LibraryMigrationTest.kt`: made-up rows, as `PlaylistMigrationTest` (no tag is read).
- `ScanPlanTest`, `SortingTest`, `HomeRowsTest`, `SmartRulesTest`, `LibraryBuilderTest`: the ties.

## Verification

`bin/test`, `bin/lint`, `bin/build`, `bin/install`. On the phone, with copies in `music dev`: note the order of
Recently added before installing and compare after (AC-2); with two albums found by one scan, replace the files of the
one behind, rescan, and see that neither moves (AC-1).
