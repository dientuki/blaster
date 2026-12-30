---
title: Playlists — Tasks
last_updated: 2026-12-30
status: In Progress
---

# TASKS: Playlists (`tasks.md`)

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

## Before starting

Two features are under way in the same checkout, and this one builds on both.

- **009 (Radio)** is being built and is not committed. It changes `SongOptions.kt`, `CollectionOptions.kt`,
  `BlasterApp.kt`, `BlasterApplication.kt`, `NowPlaying.kt`, `strings.xml`, spec `002` and the mockup's README,
  all of which this feature changes too. **No task here starts until 009's T008 is ticked and the user has
  committed 009**, along with Home in spec `002` and the mockup. What is left of 009 after that is the phone,
  and at most the constants of `Radio.kt`, which nothing here touches.
- **015 (Favorites)** is built, with its T009, T010 and T011 on the phone still open. T009 and T010 are done
  **before T010 here**, on a build without playlists, so that a failure in Favorites is not taken for one of
  the migration. T011 is done together with T013 here: both need the same throwaway build.

From T004 on, any build that is installed takes the `playlists` database to version 2, and no older APK can
open it again. If 009 still needs the phone by then, its builds come from this same checkout.

## Tasks

The code is in `app/src/main/java/com/dientuki/blaster/`, the tests in
`app/src/test/java/com/dientuki/blaster/`. No `.opus` fixture is needed: the feature reads no tag. Each string
of the spec's table enters `strings.xml` with the task that first shows it.

### Group 1 — the interface, before any code (Article XIV)

- [x] **T001** `[docs]` Move the "Interface" and "User-Facing Text" of `spec.md` into spec `002`, over the text
      that 009 and Home left there: its REQ-18, REQ-21, REQ-29, REQ-43, REQ-51, REQ-53 and REQ-55, new
      requirements for the screen of a playlist and for sending songs (REQ-58 is Home's; take the next free
      numbers), the text table, the made-up data, AC-9 and the out of scope. Say that songs sent to a new
      playlist go to the ticked ones too, and that the sheet closes when saving fails. Leave the "Interface"
      section of `spec.md` as a pointer.
      *Done when:* spec `002` no longer says that Add to playlist does nothing nor lists made-up playlists, its
      table holds the 18 strings of `spec.md` and not `playlist_made_here`, its version is raised, and what it
      says of the radio and of Home has not changed.
- [x] **T002** `[docs]` Draw it in `docs/mockup/index.html`: Playlists with its button and with none, a playlist
      with a greyed song, the sheet of a song in it, the sheet to choose playlists, and the dialogs to create
      and to delete. Bring `docs/mockup/README.md` up to date. → T001
      *Done when:* the page, opened in a browser, shows them as spec `002` describes them.

### Group 2 — rules and storage

- [x] **T003** `[app]` In a new `Playlists.kt`, write the rules as pure functions: `withAdded`, `without`, `moved` and
      the check of a name (REQ-2, REQ-5, REQ-10, REQ-11). In `Favorites.kt`, rename `favoriteSongs` to
      `songsAt`, for both; in `Library.kt`, share the sorting by name (REQ-6, REQ-14). → T001
      *Done when:* `bin/test` passes `PlaylistsTest` (AC-12) for: blank names, repeated ones with other case or
      spaces, `ÑANDÚ` beside `ñandú`, and "favorites"; only the missing songs added, last and in order, once each;
      an album already held only with all its available songs; a song moved from last to first, first to last,
      by one and to its own place, with an unavailable one between; and a missing song, one of a removed folder
      and one not known kept in place, greyed, and left out of the queue. `FavoritesTest` still passes.
- [x] **T004** `[app]` In `PlaylistDatabase.kt`, add the tables `playlist` and `playlist_song` and `PlaylistDao`, whose
      every change reads the saved list, applies the rules of T003 and writes it in one transaction. Raise the
      version to 2 with `@AutoMigration(from = 1, to = 2)` (REQ-5, NFR-1, NFR-3, NFR-6). → T003
      *Done when:* `bin/build` exits 0; `app/schemas/com.dientuki.blaster.PlaylistDatabase/2.json` exists and its
      `favorite` table is that of `1.json`; the schemas of `LibraryDatabase` have not changed; and
      `git grep -n fallbackToDestructiveMigration app/src` finds only `LibraryDatabase.kt`.
- [x] **T005** `[app]` Write the `Playlists` class (the stream; `send`, `remove`, `move`, `delete`), held by
      `BlasterApplication.kt`, sharing with `Favorites` what a failed save does. Add the notices of songs added
      and of a failed change, with their texts. The notices of both wait for the one that shows; those of
      playback and of the radio stay as they are (NFR-6). → T004
      *Done when:* `bin/test` passes `PlaylistsTest` with a fake DAO (AC-12): two changes in a row both remain; songs
      sent to two playlists and a new one are in the three; and when saving fails the notice is raised and the
      playlists stay as they were. `bin/build` exits 0.

### Group 3 — the screens

- [x] **T006** `[app]` Move the body of `FavoritesScreen.kt` to a new `PlaylistScreen.kt`, for both, with a playlist's
      cover, taking a song out from its options (also a greyed one, whose sheet has only that) and deleting
      after a dialog. Add its route to `Navigation.kt` and `BlasterApp.kt`, with `Found` for a playlist that no
      longer exists, playing as a playlist (REQ-7 to REQ-10, REQ-12 to REQ-15). → T005
      *Done when:* `bin/build`, `bin/test` and `bin/lint` exit 0, and `FavoritesScreen.kt` only calls
      `PlaylistScreen`, without handle, "Remove from playlist" or delete.
- [x] **T007** `[app]` In a new `AddToPlaylist.kt`, write the dialog for a name; in `PlaylistsScreen.kt`, list the real
      playlists by name under Favorites, with the button to create one and the text for none. Delete
      `MockMusic.kt`, the made-up `Playlist` of `Library.kt`, the `mock_playlist_` strings and
      `playlist_made_here` (REQ-1, REQ-2, REQ-6). → T006
      *Done when:* `bin/build`, `bin/test` and `bin/lint` exit 0, and
      `git grep -nE "MockMusic|mock_playlist|playlist_made_here" app/src` returns nothing.
- [x] **T008** `[app]` In `AddToPlaylist.kt`, write the sheet to choose playlists, and open it from "Add to playlist" in
      `SongOptions.kt` and `CollectionOptions.kt`, with only the available songs, an artist's in
      `inAlbumOrder`. Leave the radio entries of 009 as they are (REQ-3 to REQ-5). → T007
      *Done when:* `bin/build` and `bin/lint` exit 0, and no "Add to playlist" is left without an action.
- [x] **T009** `[app]` In a new `ReorderList.kt`, write the drag of a row from its handle, with scrolling near the
      edges and one save on release, and use it in `PlaylistScreen.kt` (REQ-11, NFR-5). → T006
      *Done when:* `bin/build`, `bin/test` and `bin/lint` exit 0; Favorites has no handle;
      `gradle/libs.versions.toml` has not changed; the `uses-permission` lines of the merged release manifest
      are the same as before T003; and the Check of Article II returns nothing (AC-13).

### Group 4 — phone

- [x] **T010** `[phone]` Note how many favorites there are and the first three. Install once over the current version,
      without uninstalling, and check daily use. → T008, T009
      1. Library is there without a scan from scratch; Favorites is as noted; Playlists says there are none,
         and no made-up name appears (AC-1).
      2. Create "Road", send it a song from Tracks and play it: 1 song, with its cover (AC-2). Turn the phone on
         its side with the dialog open: the keyboard does not hide Create.
      3. Send a song to two playlists at once: it is first in both (last, until T016), and its options show them as already holding
         it (AC-3). Send another to a new playlist with one ticked: it is in both (AC-4).
      4. Try " road ", "favorites" and a blank name: none is created, and what was typed stays (AC-5).
      5. Tap the third song of a playlist of several albums: the queue follows it, and Shuffle and Random album
         are enabled, also after a Play next. From Tracks, both are disabled (AC-6). With the playlist sounding,
         choose "Similar songs": the queue becomes a radio and the playlist does not change (REQ-13).
      6. Delete a playlist while it sounds: the music goes on, and its songs are still in Library (AC-8).
      7. Send an album with one song already in, and look at its options again; then send an artist to a new
         playlist (AC-15).

      *Done when:* the user confirms the seven.
- [ ] **T011** `[phone]` Check the drag and that it is kept. → T010
      1. Drag a song from last to first and take another out; close the app from recents and open it; restart
         the phone: the playlist is as it was left (AC-7).
      2. In a playlist of some 1,000 songs, sent artist by artist: it opens, scrolls and reorders without
         stutter; dragging to the edge scrolls the list; moving the first row does not make it jump (NFR-5).

      *Done when:* the user confirms the two.
- [x] **T012** `[phone]` Check what goes missing, with a playlist of songs on the SD card, in internal storage and in
      a folder made for the test. → T010
      1. Eject the card: its songs are greyed in their place and do nothing, the count stays, and Play sounds
         the others. Put it back: they recover (AC-9).
      2. Take a test file away and scan: it is greyed. Put it back and scan: it plays. Take it away again and
         scan: it can be taken out of the playlist (AC-10).
      3. Remove the test folder in Folders: its songs are greyed. Add it again and scan: they recover (AC-11).

      *Done when:* the user confirms the three. Only the files put there for the test are deleted (Article II).
- [x] **T013** `[phone]` Check that playlists and Favorites survive a wiped library, with a throwaway build that raises
      the version of `LibraryDatabase` by one and is not committed. It takes two scans of some 8 minutes, and
      also closes T011 of 015. → T011, T012
      1. Install it and open it: the library is scanned again, and meanwhile the playlists and Favorites keep
         their songs and order. When the scan ends, they play (AC-14; 015, AC-14).
      2. Install the real build again: the same, once more.

      *Done when:* the user confirms the two, and `git status` shows neither the extra schema nor the changed
      version.

### Group 5 — docs

- [x] **T014** `[docs]` Update `CLAUDE.md`: the new files in its table, `MockMusic.kt` out of it and out of the state of
      002, version 2 of `PlaylistDatabase` and that no older APK may be installed over it, that uninstalling
      loses the playlists too, and the current state. Bring the entry of 008 in `docs/spec/roadmap.md` up to
      date, and add to `docs/pending.md` whatever is left open. → T008, T009
      *Done when:* the three describe the code as it is.
- [ ] **T015** `[docs]` Walk the acceptance criteria in `spec.md`, tick each box seen holding, set
      `status: Implemented` on `spec.md` and `plan.md` and `status: Done` here. Tick T011 in the `tasks.md` of
      015 if T013 confirmed it. → T002, T013, T014
      *Done when:* no box is left open, or the feature stays open with what is missing in
      `docs/pending.md`.

### Group 6 — songs sent go first (spec 0.6.0, 2026-12-30)

- [x] **T016** `[app]` In `Playlists.kt`, make `withAdded` put the missing songs before those saved, in the order sent, each once; those
      already there keep their place (REQ-3, REQ-4, REQ-5). In `PlaylistsTest.kt`, change its test and add one that sends several songs to a
      playlist that has others, one of them already in it. Leave `ImportCopy.kt` as it is.
      *Done when:* `bin/test`, `bin/lint` and `bin/build` exit 0, with the tests of the imports unchanged.
- [x] **T019** `[app]` Fix BUG-1 of `spec.md` ("Bugs found"): in landscape, with the keyboard open, the dialog for a name in `AddToPlaylist.kt`
      gives the field no room. Check every place that opens that dialog.
      *Done when:* `bin/test`, `bin/lint` and `bin/build` exit 0, and on the emulator (`bin/emulator start 30`) the field, what is typed in it
      and Create are all in sight in landscape and in portrait.
- [x] **T017** `[phone]` On Soundwave, over `adb` (Article XV). → T016, T019
      1. Send a song to two playlists with songs: it is first in both, and their covers show its own (AC-3).
      2. Send an album to a playlist that holds one of its songs: the rest go first, in the album's order, and that one keeps its place.
      3. Join a `.m3u8` with a playlist: what was missing goes last.

      4. In landscape, tap +, then Playlist, and type a name: the field and Create are in sight (BUG-1).

      *Done when:* the four are seen holding.
- [x] **T018** `[docs]` Tick REQ-3, REQ-4 and AC-3 in `spec.md`, and mark BUG-1 Fixed there and in `docs/bugs.md`. → T017
      *Done when:* the boxes say what was seen.

T010, T012 and T013 were ticked on 2026-12-30 from the criteria of `spec.md` already seen holding (AC-1 to AC-15). T011 and
T015 wait for NFR-5: a playlist of 1,000 songs.

## Blocked

Anything stopped on rather than worked around. Empty is the normal state; a non-empty entry is a
decision waiting for the user.

| Task | What blocked it | Needs |
| :-- | :-- | :-- |
| | | |

A permission, dependency, component or string that the spec does not list always lands here
(the plan's Surface Freeze): it is never added from inside a task.
