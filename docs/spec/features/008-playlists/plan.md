---
title: Playlists — Implementation Plan
spec_version: 0.6.0
last_updated: 2026-12-30
status: Approved
---

# PLAN: Playlists (`plan.md`)

## Approach

**Playlists live beside Favorites.** `PlaylistDatabase` (015) goes from version 1 to 2 with two new tables:
the playlists, and their songs. A song is kept as the path of its file, as in Favorites, so it survives a
wiped library and is found again by `Library.songAt(path)`. Room writes the migration itself by comparing the
exported schemas `1.json` and `2.json` (`@AutoMigration`): two tables are added and `favorite` is not touched.
A migration written by hand would say the same with more to get wrong.

**Every change reads the saved list, works out the new one and writes it whole**, in one transaction. Adding,
taking out and moving are three pure functions over a list of paths, and the database has a single way to
write a playlist's songs. The list is read inside the transaction and not taken from the screen, so two
quick changes cannot undo one another. The alternative, updating only the rows that move, writes less but puts
the rules of REQ-5 and REQ-11 in SQL, where `bin/test` does not reach. A thousand rows are written in the
background, well under what is noticed.

**Sending is one action.** `Playlists.send(songs, ids, newName)` creates the new playlist, if there is one, and
adds the songs to it and to the ticked ones in the same transaction: all or none (NFR-6). Creating an empty
playlist from Playlists is the same action with no songs. In the sheet, "New playlist" with others ticked sends
to all of them.

**The screen draws what is saved.** `Playlists`, held by `BlasterApplication` like `Favorites`, exposes the
playlists with their paths as one stream; the list, the ticks and the detail read it. Room reads both tables
in one transaction, so a playlist is never seen without its songs. A failed write changes nothing on screen.
The one exception is a song being dragged: the screen keeps its own order until the saved one arrives, or goes
back to the saved one if it fails.

**One screen for Favorites and for a playlist.** `FavoritesScreen` already is that screen. Its body becomes
`PlaylistScreen`, with the handle, "Remove from playlist" and the delete button present only when it is given
their actions; `FavoritesScreen` is left as a short call to it. `favoriteSongs` serves both and is renamed
`songsAt`.

**Dragging is our own code.** Compose has no list that reorders, and the known libraries are a new dependency
that the spec rules out. A small file, `ReorderList.kt`, follows the finger from the handle, works out which
row it is over, and scrolls the list near its edges. It saves once, on release.

**The sheet to choose playlists replaces the options sheet**, as its own sheet: its Add button must stay in
sight below a list that scrolls. The three places that offer "Add to playlist" (song, album, artist) open
the same one. It closes on success and on failure, since the notice would be hidden behind it.

**The name is checked in Kotlin**, against the other playlists and "Favorites", without spaces around it and
ignoring case. SQLite ignores case only for the letters A to Z, so by itself it would accept "ÑANDÚ" beside
"ñandú". Its unique index stays as a second barrier.

**Notices wait their turn.** Today a notice asked for while another shows is dropped. A failure right after
"Added to Road." would go unexplained, so those of Playlists and Favorites wait for the previous one. Those of
playback stay as they are, because several failed songs must share one (002, REQ-41).

**Reused**: `PlaylistDatabase` and the shape of `Favorites`; `Library.songAt`, `allIn` (which playlists already
hold everything sent), `playableOf`, `Group.inAlbumOrder`; `playQueue(fromPlaylist = true)` and `canShuffle`,
which already meet REQ-8, REQ-9 and REQ-13; `ListRow`, `Cover`, `PlayButtons`, `TitleBar`, `EmptyText`,
`IconAction`, `Option`; `Found`, which leaves a screen whose content no longer exists; the `AlertDialog` of
Folders as the model for the two dialogs; `ic_add`, `ic_remove` and `ic_list`.

**Songs sent go first (2026-12-30).** REQ-3 and REQ-4 changed: `withAdded`, in `Playlists.kt`, puts the missing songs before those saved, in the order sent. It is the only place, for a song, an album or an artist, and a new playlist or the
queue saved as one come out the same. The cover needs no code: it is made from the first songs (`036`). `ImportCopy.kt` joins by its own function and does not change: a copy (`035`) or a `.m3u8` (`038`) still adds at the end. Playlists
already made keep their order.

## New Concepts

| Concept | What it is | Closest equivalent |
| :-- | :-- | :-- |
| Room `@AutoMigration` | Room compares two exported schemas and writes the step between them at build time | `prisma migrate dev`, which writes the SQL from the change in the schema |
| Room `@Relation` | A query result that brings its child rows with it | `include: { songs: true }` in Prisma |
| `@ForeignKey(onDelete = CASCADE)` | Deleting a playlist deletes its rows of songs, never a file | `onDelete: Cascade` in Prisma |
| `collate = NOCASE` | A text column that SQLite compares without case, only from A to Z | A `citext` column |
| `OutlinedTextField` | A text field whose value lives in state | `<input value onChange>`, controlled |
| `Checkbox` with `Modifier.toggleable` | The whole row ticks, and a screen reader says so | A `<label>` around an `<input type="checkbox">` |
| `rememberLazyListState` | The list's scroll position, and which rows are on screen and where | A `ref` to a virtualised list |
| `detectDragGestures` | The finger's movement in both axes from a point | `pointerdown`, `pointermove` and `pointerup` |
| `Modifier.animateItem` | A row slides to its new place when the order changes | `layout` in Framer Motion |

## Files

Kotlin files are in `app/src/main/java/com/dientuki/blaster/`, tests in
`app/src/test/java/com/dientuki/blaster/`.

| File | New / Modified | What changes |
| :-- | :-- | :-- |
| `docs/spec/features/002-navigable-interface/spec.md` | Modified | The "Interface" and "User-Facing Text" of this spec: REQ-18, REQ-21, REQ-29, REQ-43, REQ-51, REQ-53, REQ-55, two new requirements (the playlist screen, and sending), the text table, the made-up data, AC-9 and the out of scope |
| `docs/spec/features/008-playlists/spec.md` | Modified | "Interface" becomes a pointer to `002` |
| `docs/mockup/index.html`, `docs/mockup/README.md` | Modified | Playlists with its button, a playlist, a song's sheet in it, the sheet to choose, the two dialogs |
| `PlaylistDatabase.kt` | Modified | `PlaylistEntity`, `PlaylistSongEntity`, `PlaylistDao`, version 2 with its migration |
| `app/schemas/com.dientuki.blaster.PlaylistDatabase/2.json` | New | The exported schema |
| `Playlists.kt` | New | `Playlist`; the rules as pure functions (`withAdded`, `without`, `moved`, the check of a name); the `Playlists` class: stream, `send`, `remove`, `move`, `delete` |
| `Favorites.kt` | Modified | `favoriteSongs` becomes `songsAt`; the handling of a failed save is shared with `Playlists` |
| `Library.kt` | Modified | The made-up `Playlist` goes; sorting by name is shared |
| `BlasterApplication.kt` | Modified | Holds `Playlists`; the notices of a change saved and of one that failed; notices that wait |
| `PlaylistScreen.kt` | New | The body of `FavoritesScreen`, with the actions only a playlist has, and the dialog to delete |
| `ReorderList.kt` | New | Dragging a row of a `LazyColumn` |
| `AddToPlaylist.kt` | New | The sheet to choose playlists and the dialog for a name, also used by Playlists |
| `FavoritesScreen.kt` | Modified | Only calls `PlaylistScreen` |
| `PlaylistsScreen.kt` | Modified | The real playlists, the button to create, the text for none |
| `SongOptions.kt` | Modified | "Add to playlist" works; "Remove from playlist"; the sheet of a greyed song in a playlist |
| `CollectionOptions.kt` | Modified | "Add to playlist" works for an album and an artist |
| `Navigation.kt`, `BlasterApp.kt` | Modified | The route of a playlist, `Found` for it too, the text of the notices |
| `res/drawable/ic_drag.xml`, `res/drawable/ic_delete.xml` | New | The handle and the delete button |
| `res/values/strings.xml` | Modified | The strings of the spec in; `mock_playlist_*` and `playlist_made_here` out |
| `MockMusic.kt` | Deleted | — |
| `PlaylistsTest.kt` | New | See Tests |
| `FavoritesTest.kt` | Modified | The new name of `favoriteSongs` |
| `CLAUDE.md`, `docs/pending.md`, `docs/spec/roadmap.md` | Modified | Source table, current state, what is left to check |

## Steps

1. Write the interface in spec `002`, leave a pointer in this spec, and draw it in the mockup, before any code
   (Article XIV).
2. `Playlists.kt`, the pure part: `Playlist` and the rules, with their tests; `songsAt` and the shared sort.
   **Provable with `bin/test`.**
3. `PlaylistDatabase.kt` version 2 and the `Playlists` class, with its place in `BlasterApplication`, the
   notices and the test of a failed save. The class is **provable with `bin/test`**, the tables and the
   migration's code with `bin/build`, which exports `2.json`.
4. `PlaylistScreen.kt` from `FavoritesScreen.kt`, its route, playing as a playlist, taking a song out, and
   deleting. Provable with `bin/build` and `bin/lint`.
5. `PlaylistsScreen.kt` with the real playlists and the dialog to create one; `MockMusic.kt` and its strings
   go. Provable with `bin/build` and `bin/lint`.
6. `AddToPlaylist.kt`, the sheet, opened from `SongOptions.kt` and `CollectionOptions.kt`. Provable with
   `bin/build` and `bin/lint`.
7. `ReorderList.kt` and the handle in `PlaylistScreen.kt`. It builds without the phone, but whether it feels
   right **needs the phone**.
8. **Phone**: the pass under Verification.
9. Update `CLAUDE.md`, `docs/pending.md` and the roadmap, and tick the criteria seen holding.

Step 3 needs 2; 4 and 5 need 3; 6 needs the dialog of 5; 7 needs 4.

## Skills

None. The feature adds no dependency, plugin or base image. Of those already vendored,
`jetpack-compose-performance` applies to steps 4 and 7 (keys, `contentType`, moving the dragged row without
recomposing the list) and `edge-to-edge` to the keyboard over the dialog of step 5.

## Surface Freeze

- **A library to reorder lists**: it looks like the obvious way in; the spec adds no dependency.
- **`fallbackToDestructiveMigration` on `PlaylistDatabase`**: it would "fix" a migration that fails by deleting
  the favorites (NFR-3).
- **A version bump of `LibraryDatabase`**: its tables do not change, so installing this costs no new scan.
- **`room-testing`, Robolectric or a mocking library**: the fake DAO of 015 is enough. The migration is checked
  on the phone.
- **Title, artists or cover kept beside each path**: a second source that goes stale (015).
- **Renaming, "undo", a notice for taking a song out, a length limit for names, or an order for the list of
  playlists**: the spec has none.
- **Options for a playlist** (Play next, Add to queue, radio), or Add to playlist in Now playing: no
  requirement asks for them.
- **Perceptor's `.m3u8`**: a roadmap entry of its own.

## Data Model

`PlaylistDatabase`, file `playlists`, from version 1 to 2:

| Table | Columns | Rules |
| :-- | :-- | :-- |
| `favorite` | As in 015 | Untouched |
| `playlist` | `id`, growing and never reused; `name` | `name` unique, `NOCASE` |
| `playlist_song` | `playlistId`, `path`, `position` | Primary key `playlistId` + `path`: a song once per playlist. Deleted with its playlist |

An upgrade keeps every favorite: `@AutoMigration(from = 1, to = 2)`. The hold of Article VIII covers only the
library's database (CLAUDE.md; 015, NFR-4). It exempts this feature from a migration test, not from the
migration. The library's database does not change and is not wiped.

`id` never being reused matters: the back stack holds it, and a deleted playlist must not become another.

## Risks

| Risk | How it fails | Mitigation |
| :-- | :-- | :-- |
| The migration is missing or wrong | The app closes on opening, or the favorites are lost | Room writes it, and the build fails without `1.json`. The first check on the phone, with real favorites, noted before installing (AC-1) |
| The old APK installed over the new one | It closes on opening: it does not know version 2 | Never go back to an older build once this is installed; `CLAUDE.md` will say it. Uninstalling would lose Favorites |
| Two changes in a row | Silent: the second undoes the first | The list is read inside the transaction; test |
| Saving fails halfway through several playlists | Silent: the song is in some and not in others | One transaction for all; test of the notice with a fake DAO that fails; that SQLite undoes it all is Room's own guarantee |
| The notice dropped because another shows | Silent: the change seems saved | These notices wait their turn |
| An unavailable song left out when saving a move | Silent: it disappears from the playlist | The rules work on the saved paths, never on the songs that can be played; test |
| A scan rebuilds the library during a drag, every 2 seconds | The row is dropped by itself | The drag depends on the paths, not on the `Song` objects |
| The row flashes back on release | It is seen in its old place for an instant | The screen keeps its order until the saved one arrives |
| Dragging the first visible row | The list jumps after it, as it anchors to that row | The scroll position is fixed when that row changes place; looked at with a long playlist |
| The gesture of the handle competes with the scroll | The list scrolls instead of moving the song | The gesture starts only on the handle and takes the finger from there |
| The keyboard covers the dialog | Create cannot be seen | Looked at on the phone, also in landscape |
| A playlist deleted with its screen further back | An empty screen when going back | `Found` leaves it, as with an album |
| Rotating with a sheet or a dialog open | It closes and what was typed is lost | The dialog in Playlists and its text are kept with `rememberSaveable`; the sheets close, as today |
| Card ejected, folder removed, process killed, call | — | The paths stay in the database and nothing is written in the background on their account (AC-7, AC-9, AC-10, AC-11) |
| `009` and Home (`002`, REQ-58) touch the same files | Changes overwritten: `002`, the mockup, `SongOptions.kt`, `CollectionOptions.kt`, `BlasterApp.kt`, `BlasterApplication.kt`, `NowPlaying.kt` | One feature at a time, each committed before the next starts |

## Tests

- `PlaylistsTest.kt`: defends against songs lost, repeated or out of order in a playlist, with no error
  anywhere. No Room and no `Player`:
  - names: blank, repeated with other case or spaces, with accents (`ÑANDÚ`), and "favorites" (REQ-2);
  - adding: first, in the order sent, only the missing ones, the rest in their place; a list that repeats a song
    adds it once (REQ-5);
  - a playlist appears as already holding an album only with all the available songs sent (REQ-5);
  - moving: from last to first, first to last, one place, and to its own place, with an unavailable song in
    between that stays (REQ-11);
  - the songs of a playlist: a missing one, one of a removed folder and one not known keep their place,
    greyed (REQ-14, REQ-15); they are left out of the queue, which starts at the first that can be played
    (REQ-8);
  - with a fake DAO in memory: two changes in a row both remain; with one that fails: the notice is raised and
    the playlists stay as they were (NFR-6).
- `FavoritesTest.kt`: unchanged but for a name. It proves that Favorites still works.

No `.opus` fixture is loaded: the feature reads no tag. Not tested on the JVM: the SQL, the migration and the
drag, which need Android; they are in the pass on the phone.

## Verification

```bash
bin/test
bin/lint
bin/build
bin/install
bin/logcat
```

`bin/test` covers AC-12. For AC-13: `git grep -nE "MockMusic|mock_playlist|playlist_made_here" app/src` returns nothing,
`git grep -n fallbackToDestructiveMigration app/src` finds only `LibraryDatabase.kt`, the Check of Article II
returns nothing, and the `uses-permission` lines of the merged release manifest are the same as before.

On the phone, with the pending checks of 015 (T010) done first, so a failure can be told apart:

1. Note how many favorites there are and which come first. Install over the current version, without
   uninstalling: Favorites is the same, no playlist is listed and no made-up name appears (AC-1).
2. Create "Road", send it a song from Tracks, and play it. Its cover is in the list (AC-2). Open the dialog in
   landscape too, with the keyboard.
3. With a second playlist, send a song to both; open its options again (AC-3). Send another to a new playlist
   with one ticked: it is in both (AC-4).
4. " road ", "favorites" and a blank name (AC-5).
5. Play from the third song of a playlist of several albums; shuffle and Random album, also after Play next;
   then from Tracks (AC-6).
6. Drag from last to first and by the edge of the screen in a long playlist; take a song out; close from
   recents and open; restart the phone (AC-7).
7. Delete a playlist while it plays (AC-8).
8. Send an album with one song already in, then an artist to a new playlist (AC-15).
9. Eject the SD card and put it back (AC-9).
10. In a folder made for the test: take a file away, scan, take it out of one playlist while greyed, put it
    back and scan; remove the folder in Folders and add it again (AC-10, AC-11). Only the files put there are
    deleted afterwards (Article II).
11. With 1,000 songs, sent artist by artist: open, scroll and reorder (NFR-5).
12. A throwaway build that raises the version of `LibraryDatabase` by one, not committed: it scans everything
    again, some 8 minutes, and meanwhile the playlists keep their songs and order; when it ends they play
    (AC-14). It is the same build that T011 of 015 needs, so both are checked with it at once. Installing the
    real build again scans once more, and the extra schema is deleted.
