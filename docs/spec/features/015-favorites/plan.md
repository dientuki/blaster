---
title: Favorites — Implementation Plan
spec_version: 0.2.0
last_updated: 2026-12-24
status: Approved
---

# PLAN: Favorites (`plan.md`)

## Approach

**Favorites live in a database of their own.** The library's database may be wiped on any upgrade, so
what must survive (NFR-4) cannot be in it. A second Room database, `PlaylistDatabase`, in the file
`playlists`, holds one table and never calls `fallbackToDestructiveMigration`. `008` adds its playlists
there. The alternatives: DataStore, where the folders are, rewrites its whole file on every change and
would leave 008 to move the data; lifting the hold of Article VIII for the whole library is more than
this feature needs.

**A favorite is the path of a file.** The table keeps the song's document path, such as
`primary:Music/Band/song.opus`, and not its row id, which changes when the library is wiped. The path
names the volume and is the same whichever library folder it is reached through, and folders cannot
overlap (005), so one path is one song. As a consequence, a song also stays a favorite when the user
swaps a folder for its parent.

**The order is the row number.** Each new row gets a higher number and the list is read from the highest
down. An album is inserted from its last song to its first, so it reads in its own order. Taking a song
out deletes its row, so adding it again puts it on top. The path is unique in the table, and a repeated
insert is ignored: the song keeps its place.

**The heart draws what is saved, never what was tapped.** `Favorites`, held by `BlasterApplication`,
exposes the saved paths as a stream and has one action, `toggle(songs)`: if all of them are in, it takes
them out, otherwise it adds the missing ones. The heart, the count and the screen read that stream. A
write that fails changes no row, so the heart stays as it was without any code to undo it (NFR-2). A song
and an album go through the same action; each write is one transaction. It runs in the application's
scope, so closing the sheet does not cancel it.

**A failure closes the sheet.** The notice is the app's own snackbar, which the open sheet would cover.

**The songs come from the library, looked up by path.** `buildLibrary` drops the songs of removed
folders today. It will build them too, as unavailable, and hand them to `Library` apart from the rest,
only for the lookup by path: Artists, Albums, Genres and Tracks do not change. When a path is in both,
the listed folder's song wins. A path the library knows nothing about, as after a wipe and before the
scan reaches it, or with its card out, is drawn greyed with its file name and "Unknown artist". Keeping
a copy of the title, artists and cover beside each path would avoid that, at the price of a second
source for the same data that goes stale when the tags change.

**The queue says it comes from a playlist.** Media3's `Player` carries metadata for the playlist as a
whole, separate from each song's. `playQueue` marks it as a playlist for Favorites and clears it for any
other queue; it stays through Play next and Add to queue. The service copies the mark to `NowPlaying`,
and whether shuffle is allowed becomes a property there, tested, instead of a condition inside
`NowPlayingScreen`. `008` uses the same mark.

**Reused**: `ListRow`, `Cover`, `Duration`, `TitleBar`, `IconAction` and `EmptyText`; `SongOptions` and
`OptionsSheet`; `playQueue`, which already leaves unavailable songs out and copies the queue (REQ-9,
REQ-11); the notice channel of 010; the Play and shuffle buttons of the album detail, moved out of
`AlbumHeader` so that both screens share them.

## New Concepts

| Concept | What it is | Closest equivalent |
| :-- | :-- | :-- |
| A second `@Database` | Another SQLite file, with its own version and tables, that Room opens apart | A second Prisma schema with its own `DATABASE_URL` |
| Room `@Insert(onConflict = IGNORE)` | Skips the rows that already exist | Prisma `createMany({ skipDuplicates: true })` |
| Media3 `playlistMetadata` | Data about the queue as a whole, sent to the service with it | A field on the list, not on its items |
| A fake DAO in a test | A hand-written class that implements the DAO's interface and fails on demand | A mock object passed in place of the Prisma client |
| `runBlocking` | Runs coroutines inside an ordinary function and waits for them; used only in tests | An `async` test that awaits |

## Files

Kotlin files are in `app/src/main/java/com/dientuki/blaster/`, tests in
`app/src/test/java/com/dientuki/blaster/`.

| File | New / Modified | What changes |
| :-- | :-- | :-- |
| `docs/spec/features/002-navigable-interface/spec.md` | Modified | The "Interface" and "User-Facing Text" of this spec, in its REQ-18, REQ-21, REQ-29, REQ-51, REQ-53, text table and out of scope |
| `docs/mockup/index.html`, `docs/mockup/README.md` | Modified | The marked heart, Favorites in Playlists, its screen |
| `PlaylistDatabase.kt` | New | `FavoriteEntity`, `FavoriteDao`, `PlaylistDatabase` and how it is opened |
| `app/schemas/com.dientuki.blaster.PlaylistDatabase/1.json` | New | Its exported schema |
| `Favorites.kt` | New | The rules, as pure functions (`allIn`, `missingFrom`, `favoriteSongs`), and the `Favorites` class: the stream and `toggle` |
| `Library.kt` | Modified | The songs of removed folders, and `songAt(path)` |
| `LibraryBuilder.kt` | Modified | Builds the songs of removed folders; `fileName` shared |
| `BlasterApplication.kt` | Modified | Holds the database and `Favorites`; `PlaybackNotice` becomes `Notice`, with a third case |
| `NowPlaying.kt` | Modified | `fromPlaylist`, and `canShuffle` |
| `MediaConnection.kt` | Modified | `playQueue` marks or clears the playlist |
| `PlaybackService.kt` | Modified | Copies the mark to `NowPlaying`; the notice's new name |
| `NowPlayingScreen.kt`, `AfterQueue.kt` | Modified | Use `canShuffle` |
| `SongOptions.kt` | Modified | The heart, the header without information, and the sheet of a greyed song |
| `CollectionOptions.kt` | Modified | The album's heart |
| `AlbumScreen.kt`, `Components.kt` | Modified | The Play and shuffle buttons, shared |
| `FavoritesScreen.kt` | New | The screen |
| `PlaylistsScreen.kt` | Modified | Favorites as the first row, which opens it |
| `Navigation.kt`, `BlasterApp.kt` | Modified | The route, playing as a playlist, and the notice's text |
| `res/drawable/ic_favorite_filled.xml` | New | The marked heart |
| `res/values/strings.xml` | Modified | The four strings of the spec |
| `FavoritesTest.kt`, `NowPlayingTest.kt` | New | See Tests |
| `LibraryBuilderTest.kt` | Modified | The songs of a removed folder |
| `CLAUDE.md`, `docs/pending.md` | Modified | Source table, the database that is never wiped, current state |

## Steps

1. Write the interface in spec `002` and draw it in the mockup, before any code (Article XIV). The
   "Interface" section of this spec is left as a pointer.
2. `LibraryBuilder.kt` and `Library.kt`: the songs of removed folders and the lookup by path, with their
   tests. **Provable with `bin/test`.**
3. `PlaylistDatabase.kt` and `Favorites.kt`, with `FavoritesTest.kt`, the notice and their place in
   `BlasterApplication`. The rules and the failed save are **provable with `bin/test`**, the table with
   `bin/build`, which exports the schema.
4. The queue's mark: `NowPlaying.kt` with its test, `MediaConnection.kt`, `PlaybackService.kt`,
   `NowPlayingScreen.kt`. `canShuffle` is **provable with `bin/test`**, the rest with `bin/build`.
5. The heart in the two sheets, with its drawable and strings. Provable with `bin/build` and `bin/lint`.
6. The Favorites screen, its row in Playlists, the route and the shared buttons. Provable with
   `bin/build` and `bin/lint`.
7. **Phone**: the pass under Verification.
8. Update `CLAUDE.md` and `docs/pending.md`, and tick the criteria seen holding.

Steps 2, 3 and 4 do not depend on each other; 5 needs 3, and 6 needs them all.

## Skills

None. The feature adds no dependency, plugin or base image. Of the skills already vendored,
`jetpack-compose-performance` applies to step 6 (keys, `contentType`, the list worked out once per
change).

## Surface Freeze

- **`fallbackToDestructiveMigration` on `PlaylistDatabase`**: the hold of Article VIII would allow it,
  NFR-4 does not. Copying `openLibraryDatabase` brings it in by accident.
- **A version bump of `LibraryDatabase`**: its tables do not change, so installing this feature costs no
  new scan.
- **`room-testing`, Robolectric, `kotlinx-coroutines-test` or a mocking library**: the fake DAO and
  `runBlocking` are enough.
- **A favorite column in `track`**: a wipe would take it.
- **Columns for the title, artists or cover in the favorites table**: see Approach.
- **An "undo" or "added" notice, or a confirmation before taking an album out**: the spec has none.
- **A general playlist screen, or making "Add to playlist" work**: 008 generalises with its own case in
  hand (Article X).
- **A heart in Now playing, the notification, the lock screen or the widget**: out of scope.

## Data Model

`PlaylistDatabase`, version 1, file `playlists`:

| Table | Column | |
| :-- | :-- | :-- |
| `favorite` | `id` | Primary key, generated, always growing: the order |
| | `path` | Text, not null, unique: the document path of the file |

It is new, so there are no rows to migrate. It is not wiped on an upgrade although Article VIII is on
hold: from now on, a change to it bumps its version and ships a migration, `008` first. Without one, Room
stops the app when it opens the database, which is loud and loses nothing.

`LibraryDatabase` stays at version 2, untouched.

## Risks

| Risk | How it fails | Mitigation |
| :-- | :-- | :-- |
| Favorites tied to something a wipe changes | Silent: after an upgrade, greyed songs or other songs in their place | The path is the key; AC-14 with a real wipe |
| A destructive fallback copied into the new database | Silent: Favorites empty after some later upgrade | Surface Freeze; checked with the `grep` under Verification |
| Songs of removed folders leaking into Library | Silent: music the user removed is seen again, or counted | They go apart; the existing test of removed folders stays and a new one covers the lookup |
| The same file under a removed folder and a listed one | Silent: a favorite greyed although it can be played | The listed one wins; its own test |
| An album inserted in the wrong direction | Silent: it reads backwards | Test of `missingFrom` with its order; AC-13 |
| The queue's mark left from the queue before | Silent: shuffle enabled for Tracks after playing Favorites | `playQueue` always sets it, marked or clear; AC-5 also checks Tracks afterwards |
| The mark and the songs reach the service as two orders | The shuffle button changes an instant late | Harmless; looked at in step 7 |
| The notice hidden behind the sheet | The user sees the heart do nothing | The sheet closes on failure |
| Two quick taps on the heart | The second one repeats the first, as the stream has not changed yet | Harmless: the insert ignores what is there and the delete finds nothing |
| Favorites drawn before the library is loaded | Every song flashes greyed | The screen waits for the library, as the album's does |
| The card ejected, a folder removed, the process killed | — | Paths stay in the database; the library decides what is greyed (AC-6, AC-7, AC-9) |
| The debug keystore lost, or the app uninstalled | Favorites are gone with the app's storage | Not covered: the spec speaks of upgrades. `CLAUDE.md` will say it beside the keystore |

A rename or a move makes another path, so the old one stays greyed: out of scope, as in 006.

## Tests

- `FavoritesTest.kt`: defends against favorites lost, repeated, out of order or shown as something they
  are not. With a fake DAO: the album's heart only with all its songs in, one missing or an empty list
  (REQ-2); only the missing songs are added, once, in the direction that keeps the album's order (REQ-4,
  REQ-8); a missing song, one of a removed folder and one the library does not know keep their place,
  greyed (REQ-12); a save that fails raises the notice and leaves the saved ones as they were (AC-11).
- `NowPlayingTest.kt`: defends against shuffle being offered or refused for the wrong queue: a playlist
  of several albums, one of a single song, an album, and a queue from Tracks (REQ-10).
- `LibraryBuilderTest.kt`: adds that a removed folder's song is found by its path, unavailable and with
  its cover, while no view lists it; and that the listed one wins.

What is left out of the queue (REQ-9) is a filter inside `playQueue`, which needs a `Player`. It moves to
a small pure function, tested in `NowPlayingTest.kt` with an unavailable song in the middle (AC-10).

No `.opus` fixture is loaded: the feature reads no tag. Room itself is not tested on the JVM; that the
unique path and the order hold in SQLite is seen on the phone (AC-3, AC-13).

## Verification

```bash
bin/test
bin/lint
bin/build
bin/install
bin/logcat
```

`git grep -n fallbackToDestructiveMigration app/src` finds only `LibraryDatabase.kt`. The Check of
Article II is run as the constitution gives it. `bin/build` refuses the forbidden permissions, and the
merged release manifest is compared with the one before (AC-12). `bin/test` covers AC-10 and AC-11.

On the phone:

1. Install over the current version: no new scan starts from scratch. Playlists shows Favorites first with
   0 songs; its screen explains how to add some, and nothing in it deletes, renames or moves (AC-1).
2. The heart of a song from Tracks, then the same song in its album, then Favorites, and out again
   (AC-2).
3. An album with one song already in: add it, take one song out, add it and take it all out (AC-3,
   AC-4). The heart is seen changing in each place.
4. A song and then an album of several: the album on top, in its order (AC-13).
5. Play the third song; the queue, shuffle and Random album; Play next, and they stay enabled; take out
   the song that sounds. Then play from Tracks: both are disabled (AC-5).
6. Close from recents and open; restart the phone (AC-6).
7. Eject the SD card, look at Favorites and play it; put the card back (AC-7).
8. In a folder made for the test on internal storage: take a favorite's file away and scan, look at its
   options, put it back and scan; then again, and take it out while greyed (AC-8). Remove that folder in Folders and
   add it again (AC-9). Only the files put there are deleted afterwards (Article II).
9. A throwaway build with `LibraryDatabase` at version 3, not committed: installing it wipes the library
   and scans it again, some 8 minutes. Before the scan ends Favorites keeps its count and order; when it
   ends the songs play (AC-14). Installing the real build again wipes and scans once more. The exported `3.json` is deleted.
10. With 1,000 songs, added album by album or from a debugging session, Favorites opens and scrolls
    without stutter (NFR-6).
