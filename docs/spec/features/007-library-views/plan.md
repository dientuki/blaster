---
title: Library Views — Implementation Plan
spec_version: 0.2.0
last_updated: 2026-12-24
status: Approved
---

# PLAN: Library Views (`plan.md`)

## Approach

**One pure function builds the library.** `buildLibrary` takes the scanned songs, the folders in the list
with whether each is connected, and the three "unknown" names, and returns the `Library` the screens
already draw. Everything where a mistake is silent is in it: albums per artist, order, songs with no
album, availability, removed folders. It runs in `bin/test`. The alternative, one query per
view, would spread the same rules over SQL that only the phone can run; 5,941 songs fit in memory.

**The library is a stream, not a value.** `LibraryStore`, held by `BlasterApplication`, reads the database
again when its tables change or a folder comes, goes or changes state, and publishes a new
`Library`, at most one every two seconds, built off the main thread. It is `null` until the first one is ready,
which waits for the state of the folders, so nothing flashes grey (NFR-4). It only works
while a screen is watching: with the app off screen, nothing asks for the folders every two seconds.

**Albums are told apart by id.** Today a route carries the album's title, and `Library.album(title)` finds
the first with it. Album ids replace titles. An artist, genre or album that is no
longer there, such as after removing its folder, sends its screen back instead of crashing.

**A song carries what the player needs.** Its file, gain, album id, genres and cover travel in `Song`, and
`Song` in the `MediaItem`'s tag, where 010 puts the gain alone. The service then never looks a
queued song up in the library, so a queue survives scans and removed folders (REQ-10). The service
publishes the queue again only when it or its order changes, not on every player event.

**Out of reach is decided when the song fails.** On an error, the service asks `LibraryFolders` whether the
song's folder is still listed and connected. If so, it skips as in 010. If not, it pauses and says so.
Media3 keeps the queue and the position after an error, and its play button prepares the song
again, so the repeated notice and the continuation need no code of their own. The media notification
also stays. All checked in the sources of 1.11.2 on 2026-12-24.

**The player lets go of the card before it leaves.** Android kills any app holding a file open on a
card being unmounted, which would lose the queue. While it exists, the service listens for the system's
eject announcement and, if the current song is on that card, stops as above, which closes the file.

**The scan keeps the covers, named by their content.** `readOpusTags` already returns the picture of
each song, and today the scan drops it. Now it takes its SHA-256, stores the hash in the song's row and
the bytes, as they come, in a file with that name, unless it is already there. Fifteen songs with one
picture share one file, a changed picture gets another name, and nothing is opened again to show
it. When a scan ends, the files no row names are deleted. The user's idea, on 2026-12-24; it replaces a
cache filled when each cover was first shown, which needed Coil to be taught to open `.opus` files, only
had the covers already seen and could not tell equal pictures.

**A copy is whole or is not there.** It is written under another name and renamed, before the row that
names it is saved. If the storage is full the scan fails and says so, as 006 does for the database.

**From then on a cover is an ordinary file.** The screens hand it to Coil's `AsyncImage`; the widget and the
lock screen ask Coil for a small bitmap through `coverBitmap`; the notification gets its address.

**Covers are not put in the queue.** Today every queued song carries its cover as bytes; with thousands
of songs that would be hundreds of megabytes. Each one carries the address of the file, and Media3's
own loader reads it, reduced, only for the song that is playing (checked in its sources, 1.11.2).

**Reused**: `readOpusTags`; `LibraryFolders`; the DAO, with its `albumArtistNames`; `songRow` in the
tests; `FolderFiles` for the address of a file; `Catalog`, `CoverEntry`, `ListRow` and
`IconAction`; the picker, notice and `nameOf` of `FoldersScreen.kt`; the notice channel of 010.

A throwaway copy of the project with Coil 3.7.0 was built on 2026-12-24 with Room's table stream
and the Coil calls used here. It compiles with Kotlin 2.4.21, although Coil brings the 2.5.0
standard library, adds nothing to the merged release manifest and 0.6 MB to the APK.

## New Concepts

| Concept | What it is | Closest equivalent |
| :-- | :-- | :-- |
| Coil `AsyncImage` | Loads a picture off the main thread and draws it when ready | `next/image` with a placeholder |
| `MessageDigest` (SHA-256) | Turns the bytes of a picture into a short name that depends only on them | `crypto.subtle.digest`; the hash in `main.3f2a1b.js` |
| Room `InvalidationTracker.createFlow` | Says which tables changed | A database `subscribe` |
| `combine`, `conflate` | Joins two streams; drops the values nobody had time to use | RxJS `combineLatest`; keeping only the latest |
| `stateIn` with `WhileSubscribed` | Keeps the last value and works only while somebody watches | A store that stops when it has no subscribers |
| `compositionLocalOf` | Like the `staticCompositionLocalOf` in use, but redraws only who reads it. Needed now that the library changes | React context |
| `key` in a lazy list | Identity of each entry, so the list keeps its place when others appear above | React's `key` |
| `BroadcastReceiver` for `ACTION_MEDIA_EJECT` | The system's notice that a card is about to leave. The lock screen already uses one for the screen going off | `window.addEventListener` |
| `ColorMatrix` | Takes the colour out of a cover | CSS `grayscale(1)` |

## Files

Kotlin files are in `app/src/main/java/com/dientuki/blaster/`, tests in
`app/src/test/java/com/dientuki/blaster/`.

| File | New / Modified | What changes |
| :-- | :-- | :-- |
| `gradle/libs.versions.toml`, `app/build.gradle.kts` | Modified | `coil-compose` 3.7.0; the `noCompress` line for `.opus` goes with the clip |
| `LibraryBuilder.kt` | New | `ScannedSong`, `UnknownNames` and `buildLibrary`. Pure Kotlin |
| `LibraryStore.kt` | New | The stream of `Library` |
| `Covers.kt` | New | `CoverFiles`: saves a picture by its hash, gives its file and deletes the unused ones; `coverBitmap`, moved from `Components.kt` |
| `SongRows.kt` | Modified | The hash of the cover in `SongRow` |
| `LibraryScanner.kt` | Modified | Saves each cover, deletes the unused ones at the end, and logs both |
| `app/schemas/` | New file | Version 2 of the schema |
| `Library.kt` | Modified | `Song` and `Album` with the real data; `Group`; albums by id; genres by song; letter sections made once; "#" |
| `LibraryDatabase.kt` | Modified | The cover column, version 2; one reading transaction that returns every `ScannedSong`; the hashes in use |
| `FolderFiles.kt` | Modified | The address of a file, shared with playback |
| `LibraryFolders.kt` | Modified | Says whether an address is listed and connected |
| `BlasterApplication.kt` | Modified | Holds the store and the cover files; `library` becomes the stream; notices carry which one; history starts empty |
| `PlaybackService.kt` | Modified | Real files, no cover bytes, queue published when it changes, out of reach, ejection, log |
| `TrackGainProcessor.kt` | Modified | Reads the gain from the `Song` in the tag |
| `MediaConnection.kt` | Modified | `playQueue` leaves unavailable songs out |
| `BlasterApp.kt`, `Navigation.kt` | Modified | Library from the stream; missing entries go back; the two notices |
| `Components.kt` | Modified | `Cover` through Coil; grey, disabled `ListRow`; no duration when unknown |
| `LibraryScreen.kt`, `AlbumScreen.kt`, `HistoryScreen.kt`, `QueueScreen.kt`, `NowPlayingScreen.kt` | Modified | Real data, grey entries, keys, empty states |
| `FoldersScreen.kt` | Modified | Its picker, with its notices, can be used from Library |
| `PlaylistsScreen.kt` | Modified | Takes the made-up playlists directly |
| `LockScreenActivity.kt`, `PlayerWidget.kt` | Modified | Cover bitmaps prepared outside the drawing |
| `MockMusic.kt` | Modified | Only `mockPlaylists` is left |
| `res/drawable/cover_missing.xml` | New | The drawn cover |
| `res/drawable/cover_*.xml` (the six of the demo), `res/raw/` | Deleted | Demo covers, `test_clip.opus` and `not_audio.opus` |
| `res/values/strings.xml` | Modified | The spec's strings; every `mock_` but the playlists' deleted |
| `LibraryBuilderTest.kt` | New | See Tests |
| `SongRowsTest.kt` | Modified | The cover's hash |
| `LibraryTest.kt` | Modified | The new model; genres counted by song |
| `CLAUDE.md`, `docs/pending.md` | Modified | Source table, stack, current state |

## Steps

The pending phone checks of 002 and 010 that use the made-up music are done, and that work committed,
before step 3, which deletes it.

1. Add Coil to the build. Provable with `bin/build`, which also refuses a network permission.
2. Keep the covers in the scan: the hash in `SongRows.kt` with its test, `CoverFiles`, the column with
   version 2 of the schema, and the scanner. The rule is **provable with `bin/test`**, the rest with
   `bin/build`. It is not installed yet: doing so wipes the database, and the scan that follows is the one
   step 5 watches.
3. Change the model in `Library.kt`, write `LibraryBuilder.kt` with its test, the reading transaction and
   `LibraryStore.kt`, and move every user of the old model to it: screens, service, widget, lock screen.
   `MockMusic.kt` keeps only the playlists. One step, because the compiler asks for all of it; the
   rules are **provable with `bin/test`**, the rest with `bin/build`.
4. Playback: `Song` in the tag, unavailable songs left out, queue published only when it changes, out of
   reach, ejection, the two notices and their log. Provable with `bin/build`.
5. **Phone**, before polishing any screen. The first opening scans everything: the songs appear meanwhile,
   and the log gives the time (NFR-10) and the number of covers (AC-11, AC-14). Then the real library
   appears within 2 seconds; a song from the middle of Tracks sounds within 2 seconds; the card is ejected while playing (AC-7). If Tracks is too
   slow, the queue stops being copied to the controllers: `QueuePlayer` withdraws
   `COMMAND_GET_TIMELINE`, which no screen uses.
6. Screens: grey entries, missing data, "#", keys, empty states and Add folder in Library. Provable with
   `bin/build` and `bin/lint`.
7. Delete the demo: drawables, `res/raw/`, strings, the `noCompress` line. Provable with `bin/build`,
   `bin/lint` and the `git` commands under Verification.
8. **Phone**: the remaining criteria.
9. Update `CLAUDE.md` and `docs/pending.md`, and tick the criteria seen holding.

## Skills

| Piece | Official skill | Decision |
| :-- | :-- | :-- |
| `io.coil-kt.coil3:coil-compose` | None published. `coil-kt/coil` has an `AGENTS.md`, for those who develop Coil itself | Its row in `VENDORED.md` stands |

Of the skills already vendored, `jetpack-compose-performance` applies to steps 3 and 6 (keys,
`contentType`, no `indexOf` inside a list), and `glance-appwidget-updates-and-memory` to the widget's
cover. Its advice to decode before drawing is followed; its `FileProvider` is not needed.

## Surface Freeze

- **`coil-network-*`, `coil-video`, `coil-gif`, `coil-svg`**: covers come from the music files (Article III).
- **`MediaMetadataRetriever` for covers**: Article V, although Coil's documentation suggests it for media.
- **A Coil `Fetcher` or disk cache, or a `BitmapLoader` of our own**: a cover is already a file on disk.
- **`androidx.paging`**: 5,941 rows are light, and the letter headings need them all.
- **A receiver in the manifest for the ejection**: the service registers it while it exists.
- **A table of covers, or a stored availability**: the hash in the song's row is enough, and the second is
  worked out.
- **Resizing or re-encoding the copies**: Coil and Media3 reduce them when reading.
- **Resuming by itself when the card returns, retrying, or a "skip" button in the notice**: the user chose
  to tap play.
- **Clearing the songs whose file is gone**: out of scope.
- **A text for a cover that could not be read**: the drawn cover says it.

## Data Model

`track` gains a nullable column with the hash of its cover, and the database goes to version 2, with its
schema exported. Database wiped on upgrade (Article VIII on hold): the next opening scans everything
again, some 6 minutes, and the folders stay. The pictures are files in the app's private storage, not
rows. With 436 albums and covers like the test one (62 KB) they take some 27 MB; there is no limit.

## Risks

| Risk | How it fails | Mitigation |
| :-- | :-- | :-- |
| Android kills the app when the card is ejected while a song is open | The queue is lost, with no error of ours | The ejection notice closes the file first; step 5 tries it before anything is built on top. A card pulled out by hand may give no notice: tried too |
| Song missing from a view, shown twice or under the wrong album | Silent | `LibraryBuilderTest`, with real files; AC-1 compares with the scan's totals |
| A removed folder's songs shown, or a disconnected one's hidden | Silent | Tests of both cases |
| Two entries with the same key in a list | The app crashes when it scrolls to them | Keys are database ids, or names already unique; the made-up "Unknown album" ids have a prefix of their own |
| Thousands of songs in the queue | The app freezes when tapping a song in Tracks | No cover bytes, one publication per queue, measured in step 5, with its way out |
| Library rebuilt all the time during a scan | Stutter, battery | At most every two seconds, off the main thread; AC-11 |
| Library replaced while a screen of an album is open | Crash, or the wrong album | Search by id; a missing one goes back |
| Cover of another song, or an old one | Silent | The name comes from the bytes; `SongRowsTest` with the known hash of `compilation.opus` |
| The app closed while a cover is being written | Silent: half a picture for ever, as its name says it is there | Written apart and renamed |
| A cover deleted while still in use | The drawn cover in its place | Only the scanner writes and deletes, and only at the end, against the rows |
| Saving covers slows the scan | Over 10 minutes | Once per different picture; measured in step 5 |
| Checking the folder takes an instant after a failure, with the phone locked | Android could drop the service before the next song | The check of 010 with the phone locked (its AC-5) is repeated with a real file |
| The user changes song during that check | The new song is skipped or paused | The answer is ignored if the current song is no longer the one that failed |
| Very large or not square covers | Memory, deformed covers | Decoded at the size drawn and cropped to a square |
| Permission withdrawn, or access lost | Same as a card out | Same path: the folder is not connected |

## Tests

- `LibraryBuilderTest.kt`: defends against music missing, repeated, out of order or in the wrong album,
  and against a wrong grey. `compilation.opus` and `second_disc.opus` go from the file to the built
  library (AC-2). Hand-made rows cover two "Greatest Hits", disc and track order with gaps, year and
  genres of an album, no title, artist or album, file missing, folder disconnected and folder removed.
- `LibraryTest.kt`: keeps its cases over the new model and adds the "#" heading. The genre counts change
  on purpose: by song, no longer by album.
- `SongRowsTest.kt`: `compilation.opus` gives the hash of its cover that `OpusTagReaderTest` already
  knows, two songs with the same picture give the same one, and `r128.opus` none (AC-14).

Not tested on the JVM: the cover files, the store and the service are Android, and are checked on the phone.

## Verification

```bash
bin/test
bin/lint
bin/build
bin/install
bin/logcat
```

`bin/build` refuses the forbidden permissions. The Checks of Articles II and V are run as the
constitution gives them. `git ls-files app/src/main/res/raw` returns nothing, and `git grep mock_ app`
only the playlists (AC-13).

On the phone, with `bin/logcat` open:

1. Install over the current version, without uninstalling: the songs appear as they are read, and the log
   gives the time and the covers (AC-11, AC-14). Some 6 minutes.
2. Open the app: the real library, against the totals in the log (AC-1). Artists with several albums,
   a compilation, an album with two discs.
3. Play from an album, let one song end, lock the phone, look at the notification (AC-4, AC-5). The
   widget is looked at once 011 is built.
4. Tracks from end to end, tap a song in the middle (AC-6).
5. Eject the card with a song playing, tap play, put it back, tap play (AC-7, AC-8). Repeat with the
   phone locked.
6. In a folder made for the test on internal storage: a song taken away before choosing it (AC-9), a
   song without tags (AC-12), and one whose cover is changed on the computer (AC-14).
   Remove only those files afterwards.
7. Remove that test folder in Folders and add it again (AC-10).
8. With every folder removed from the list, Library invites to add one (AC-11); the user adds their
   folder again, and its songs come back without being read again.
