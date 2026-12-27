---
title: Playlist Migration Tests
spec_version: 0.2.0
created_at: 2026-12-26
last_updated: 2026-12-27
status: Implemented
---

# SPEC: Playlist Migration Tests (`spec.md`)

## Context & Goal

The database `playlists` holds what cannot be made again: Favorites, the user's playlists, the last queue, the
history and every time a song was heard. The library can be scanned again; this cannot. It has reached version 5
in two days, through four migrations that Room writes by comparing the exported schemas, and none has a test.
Each plan left it to a check on the phone. The one trace of an upgrade there is from 1 to 2: a copy of the phone's database showed two
favorites and two playlists with their songs in order.

The four steps are simple. Comparing the five schemas in `app/schemas/` on 2026-12-26 shows that each one only
adds tables and leaves the columns of the earlier ones as they were, so no loss is known or suspected:

| Version | Spec | Adds |
| :-- | :-- | :-- |
| 1 | `015` | `favorite` |
| 2 | `008` | `playlist`, `playlist_song` |
| 3 | `018` | `queue_song`, `queue_state` |
| 4 | `019` | `heard` |
| 5 | `016` | `listen` |

The risk is in the next step, the first that renames, changes or removes something. It would reach the only copy
of the data with nothing to warn of a mistake. Once this ships, `bin/test` upgrades a database with data from every
earlier version and fails if anything is lost, and a new version cannot be added without its own test. Nothing
changes for the user.

It has a spec because it is expected to add test dependencies (Article VII). It is not in the "Scope" of
`docs/discovery.md`, which lists features: it protects those of `008`, `015`, `016`, `018` and `019`.

## Requirements

### Functional Requirements

- [x] **REQ-1 (Each step)**: Must test each upgrade from a version to the next: 1 to 2, 2 to 3, 3 to 4 and 4 to 5.
      Each starts from a database made from the exported schema of its version, with data in every table, and
      ends with the tables the next version expects.
- [x] **REQ-2 (Several at once)**: Must test the upgrade from every earlier version straight to the current one,
      opened as the app opens it. A phone that skipped some APKs does this.
- [x] **REQ-3 (Favorites)**: Every favorite must be there after the upgrade, once, in the same order, and a
      song added afterwards must come first (`015`, REQ-8).
- [x] **REQ-4 (Playlists)**: From version 2 on, every playlist must keep its name and its songs in their order,
      an empty one included. Afterwards, a name that differs only in capitals must still be refused, and
      deleting a playlist must still delete its songs and no others (`008`, REQ-2, REQ-11 and REQ-12).
- [x] **REQ-5 (Last queue)**: From version 3 on, the last queue must keep its songs, their place and turn, the
      current song, its position, whether it is shuffled, its kind and its origin, also when it has none
      (`018`, REQ-3 and NFR-1).
- [x] **REQ-6 (History)**: From version 4 on, each heard song must keep the moment it was last heard (`019`,
      NFR-4).
- [x] **REQ-7 (Times heard)**: Every entry of `listen` must survive an upgrade from version 5, once there is one
      (`016`, NFR-1). Until then there is no step that can lose it.
- [x] **REQ-8 (New tables work)**: After each upgrade, the tables it added must be empty and usable.
- [x] **REQ-9 (No version without a test)**: When the version of the database is raised without its exported
      schema, its migration or its test, `bin/test` must fail and say which is missing.
- [x] **REQ-10 (Never wiped)**: Must test that a database with no way to the current version gives an error and
      stays as it was, instead of being emptied.
- [x] **REQ-11 (Awkward data)**: The data must include paths and names with accents, Japanese, quotes and
      emoji, and a playlist of 1,000 songs, the size `008` checks by hand.

### Non-Functional & Operational Requirements

- [ ] **NFR-1 (Where they run)**: The tests must run with `bin/test`, in the container and in CI, with no phone
      and no emulator, with the SQLite version of Android 11. No second set runs on the phone.
      Seen in the container; CI has not run it yet, since nothing was pushed.
- [x] **NFR-2 (Old schemas are frozen)**: The exported schemas of versions already installed must not change.
      A test that needs them changed is wrong.
- [x] **NFR-3 (Made-up data)**: The data must be invented. No copy of the user's database, nor their song
      titles or paths, goes into the repository, and none is taken from the phone to test with.
- [x] **NFR-4 (Offline)**: Test dependencies must not reach the APK, and the merged release manifest must gain
      no permission (Article III). Once everything has been downloaded, `bin/test` must work without a
      connection, including anything a test library downloads when it runs.
- [x] **NFR-5 (Quick)**: `bin/test` must take at most 30 more seconds on the user's computer. It took 26 on
      2026-12-26, with every test run again.
- [x] **NFR-6 (The rule, written down)**: The constitution must say that `playlists` is outside the hold of
      Article VIII: it is never wiped, and each of its versions ships a migration with its test. The library's
      database stays on hold.

## Android Surface Delta

| Kind | Change | Article |
| :-- | :-- | :-- |
| Permission | None | III, IV |
| Component | None | VII |
| Dependency | Only for tests. Candidates, for the plan to confirm: `androidx.room:room-testing`, at the version of Room already used, whose `MigrationTestHelper` Article VIII names; and, to run it without a phone, Robolectric, which `026` may bring too. Each needs its row in `VENDORED.md` | IV, X, XIII |
| Minimum API | None. The tests must run as Android 11, API 30, the phone of record | IV |

The user accepted these test dependencies on 2026-12-26. The plans of `006`, `008`, `015`, `016` and `019` had left
them out on purpose.

## User-Facing Text

None.

## Data Model Changes

None. The database stays at version 5, and its five exported schemas stay as they are.

## Acceptance Criteria

- [x] **AC-1**: `bin/test` passes a test of each step, 1 to 2, 2 to 3, 3 to 4 and 4 to 5, that compares the data
      before and after (REQ-1, REQ-3 to REQ-6, REQ-8).
- [x] **AC-2**: `bin/test` passes a test that takes versions 1, 2, 3 and 4 straight to the current one (REQ-2).
- [x] **AC-3**: `bin/test` passes a test that, after upgrading, refuses a playlist name that differs only in
      capitals, puts a new favorite first and deletes one playlist without touching another (REQ-3, REQ-4).
- [x] **AC-4 (failure)**: Given one of the four migrations taken out on purpose and put back afterwards, when
      `bin/test` runs, then it fails and names the step.
- [x] **AC-5 (failure)**: Given the version raised to 6 on purpose, with no migration or test, and undone
      afterwards, when `bin/test` runs, then it fails and says what is missing (REQ-9).
- [x] **AC-6 (failure)**: `bin/test` passes a test that opens a database with no way to the current version,
      gets an error and finds its data still there (REQ-10).
- [x] **AC-7**: `git diff` shows no change in the five exported schemas of `PlaylistDatabase`.
- [x] **AC-8**: Given a computer with no connection and everything already downloaded, when `bin/test` runs,
      then it exits 0.
- [x] **AC-9**: `bin/build` and `bin/lint` exit 0, and the merged release manifest gains no permission.
- [x] **AC-10**: Article VIII of the constitution leaves `playlists` out of its hold, and `CLAUDE.md` and the
      templates agree with it (NFR-6).

## Out of Scope

- **The library's database.** It may be wiped on an upgrade while Article VIII is on hold, and a scan fills it
  again.
- **Going back to an older APK.** Not supported: `CLAUDE.md` says not to install one over a newer database.
- **A backup.** Uninstalling the app or losing the debug keystore loses this data whatever the migrations do.
  Spec `024` exports Favorites and the playlists; a backup of the whole database has no spec.
- **Files that moved.** Songs are kept by path; one that changes place is not found again. That is how `015`
  and `008` work, not a fault of an upgrade.
- **The queries of the database in general.** Only what proves that an upgraded database still works.
- **Closing a check on the phone.** A test here ticks no criterion of another spec: that is still seen on the phone.
- **The tests of playback.** Spec `026`, built after this one, which brings it Robolectric.
