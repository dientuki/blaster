---
title: Favorites — Tasks
last_updated: 2026-12-24
status: In Progress
---

# TASKS: Favorites (`tasks.md`)

## Legend

| Marker | Meaning |
| :-- | :-- |
| `[build]` | The build itself: `bin/`, the Docker image, Gradle files, `gradle/libs.versions.toml`. |
| `[app]` | Kotlin and resources under `app/`, with the tests that prove them. |
| `[phone]` | A check only the user can do on the phone: install, tap, look, listen. Claude prepares it (`bin/build`, `bin/install`) and states exactly what to check; the user reports the result. |
| `[docs]` | Prose only: `CLAUDE.md`, `docs/`, the feature's own files. |
| `[P]` | Independent of the other `[P]` tasks in the same group: may be done in any order. |
| `→ Tnnn` | Blocked by that task. |

Exactly one tag per task. A task is one coherent change that can be finished **and verified** on
its own; a task that cannot be checked off without also doing another is scoped wrong. An `[app]`
task owed a test under Article IX includes that test: the code and the test that proves it land
together.

## Tasks

The code is in `app/src/main/java/com/dientuki/blaster/`, the tests in
`app/src/test/java/com/dientuki/blaster/`. No `.opus` fixture is needed: the feature reads no tag.

`LibraryDatabase` is not touched, so installing T008 over the current version keeps the scanned library.
Only T011 wipes it, on purpose.

### Group 1 — the interface, before any code (Article XIV)

- [x] **T001** `[docs]` Move the "Interface" and "User-Facing Text" of `spec.md` into spec `002`: its REQ-18,
      REQ-21, REQ-29, REQ-51 and REQ-53, the requirement of the Favorites screen, the text table and the
      out of scope that calls the heart inert. Add that a save that fails closes the sheet and shows the
      notice, and that a song not yet known shows its file name. Leave the "Interface" section of
      `spec.md` as a pointer to them.
      *Done when:* spec `002` no longer says that favorite does nothing, its table holds the four new
      strings, and its version is raised.
- [x] **T002** `[docs]` Draw it in `docs/mockup/index.html`: the marked heart in a sheet, Favorites first in
      Playlists, and its screen; bring `docs/mockup/README.md` up to date. → T001
      *Done when:* the page, opened in a browser, shows the three as spec `002` describes them.

### Group 2 — rules, provable with `bin/test`

- [x] **T003** `[app]` In `LibraryBuilder.kt`, build the songs of removed folders too, as unavailable, and give
      them to `Library` apart from the rest; in `Library.kt`, add `songAt(path)`, where the song of a
      listed folder wins. Share `fileName`.
      *Done when:* `bin/test` passes `LibraryBuilderTest`: a removed folder's song is found by its path,
      unavailable and with its cover, while no view lists it; the same path in a listed folder wins; and
      `leaves nothing of a removed folder` still passes unchanged.
- [x] **T004** `[app]` Write the pure functions of `Favorites.kt`: `allIn`, `missingFrom` (the songs to insert,
      last one first) and `favoriteSongs` (REQ-2, REQ-4, REQ-8, REQ-12). → T003
      *Done when:* `bin/test` passes `FavoritesTest` (AC-10): an album is in only with all its songs, and
      an empty list never is; no song is added twice; an album keeps its order; and a missing song, one
      of a removed folder and one the library does not know keep their place, greyed.
- [x] **T005** `[app] [P]` In `NowPlaying.kt`, add `fromPlaylist`, `canShuffle` and the function that leaves
      unavailable songs out of a queue. `playQueue` uses that function and always sets Media3's
      `playlistMetadata`, marked or clear; `PlaybackService.kt` copies the mark; `NowPlayingScreen.kt` and
      `AfterQueue.kt` use `canShuffle` (REQ-9, REQ-10).
      *Done when:* `bin/test` passes `NowPlayingTest`: shuffle is allowed for a playlist of several albums,
      one of a single song and an album, and not for a queue from Tracks; an unavailable song in the
      middle is left out and the order stays (AC-10). `bin/build` exits 0.

### Group 3 — storage and screens

- [x] **T006** `[app]` Write `PlaylistDatabase.kt` (table `favorite`: growing `id`, unique `path`; no destructive
      fallback) and the `Favorites` class (the stream of saved paths and `toggle`, in the application's
      scope), both held by `BlasterApplication.kt`. Rename `PlaybackNotice` to `Notice` and give it the
      failed save, with its string. → T004
      *Done when:* `bin/test` passes the case of `FavoritesTest` where a fake DAO fails to save: the notice is
      raised and the saved paths do not change (AC-11). `bin/build` exits 0,
      `app/schemas/com.dientuki.blaster.PlaylistDatabase/1.json` exists, the schemas of `LibraryDatabase`
      are unchanged, and `git grep -n fallbackToDestructiveMigration app/src` finds only
      `LibraryDatabase.kt`.
- [x] **T007** `[app]` Make the heart work in `SongOptions.kt` and `CollectionOptions.kt`, with
      `ic_favorite_filled.xml` and its spoken text: filled and in the accent colour when marked, closing
      the sheet only when the save fails. Let the sheet of a greyed song open, when asked to, with its
      header and the heart alone (REQ-1, REQ-2, REQ-13). → T006
      *Done when:* `bin/build` and `bin/lint` exit 0, and the artist's sheet still has no heart.
- [x] **T008** `[app]` Write `FavoritesScreen.kt`, its route in `Navigation.kt` and `BlasterApp.kt`, playing as a
      playlist, and its row, first in `PlaylistsScreen.kt`. Move the Play and shuffle buttons of
      `AlbumScreen.kt` to `Components.kt` and use them in both (REQ-6, REQ-7, REQ-9, REQ-12). → T005, T007
      *Done when:* `bin/build`, `bin/test` and `bin/lint` exit 0; the `uses-permission` lines of the merged
      release manifest are the same as before T003; and the Check of Article II returns nothing (AC-12).

### Group 4 — phone

- [ ] **T009** `[phone]` Install once over the current version, without uninstalling, and check daily use.
      → T008
      1. Library is there without a scan from scratch. Playlists shows Favorites first with 0 songs; its
         screen says how to add some, Play and shuffle are dimmed, and nothing deletes, renames or
         reorders it (AC-1).
      2. The heart of a song in Tracks fills; it is filled in its album too; the song is in Favorites. Tap it
         again: it is gone (AC-2).
      3. With one song of an album in: the album's heart is empty. Tap it: all are in, once each. Take one
         song out: the heart is empty again. Add the album and take it out: none is left (AC-3, AC-4).
      4. Add a song, then an album: the album is on top, in its order, then the song (AC-13).
      5. Tap the third song: it sounds, the queue follows Favorites, and Shuffle and Random album are
         enabled, also after a Play next. Take out the song that sounds: it goes on, with the same
         queue. Play from Tracks: both are disabled (AC-5).

      *Done when:* the user confirms the five.
- [ ] **T010** `[phone]` Check what goes missing, with favorites on the SD card and in internal storage, and
      test songs in a folder made for this. → T009
      1. Close the app from recents and open it; restart the phone: same songs, same order (AC-6).
      2. Eject the card: its songs are greyed in their place, the count stays, and Play sounds the others.
         Put it back: they recover (AC-7).
      3. Take a favorite's test file away and scan: it is greyed. Put it back and scan: it plays. Take it away
         again and scan: its options let it be taken out (AC-8).
      4. Remove the test folder in Folders: its favorites are greyed. Add it again and scan: they recover
         (AC-9).

      *Done when:* the user confirms the four. Only the files put there for the test are deleted (Article
      II).
- [ ] **T011** `[phone]` Check that Favorites survives a wiped library, with a throwaway build that has
      `LibraryDatabase` at version 3 and is not committed. It takes two scans of some 8 minutes. → T010
      1. Fill Favorites with some 1,000 songs, album by album: it opens and scrolls without stutter
         (NFR-6).
      2. Install the throwaway build and open it: the library is scanned again, and meanwhile Favorites keeps
         its count and order. When the scan ends, its songs play (AC-14).
      3. Install the real build again: the same, once more.

      *Done when:* the user confirms the three, and `git status` shows neither `3.json` nor the changed
      version.

### Group 5 — docs

- [x] **T012** `[docs]` Update `CLAUDE.md`: the new files in its table, the two databases and that the one of
      playlists is never wiped, that uninstalling loses Favorites, and the current state. Add to
      `docs/pending.md` whatever is left open. → T008
      *Done when:* both describe the code as it is.
- [ ] **T013** `[docs]` Walk the acceptance criteria in `spec.md`, tick each box seen holding, set
      `status: Implemented` on `spec.md` and `plan.md` and `status: Done` here. → T002, T009, T010, T011,
      T012
      *Done when:* no box is left open, or the feature stays open with what is missing in
      `docs/pending.md`.

## Blocked

Anything stopped on rather than worked around. Empty is the normal state; a non-empty entry is a
decision waiting for the user.

| Task | What blocked it | Needs |
| :-- | :-- | :-- |

A permission, dependency, component or string that the spec does not list always lands here
(the plan's Surface Freeze): it is never added from inside a task.
