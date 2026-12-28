---
title: Playlist Covers — Implementation Plan
spec_version: 0.2.0
last_updated: 2026-12-28
status: Approved
---

# PLAN: Playlist Covers (`plan.md`)

The first part (REQ-1 to REQ-7) is built and merged; its plan is in git, version 0.1.0. This one is for what version 0.2.0 of the spec adds, and says of the first
part only what changes.

## Approach

**What is there.** `firstCovers` gives the first 4 different covers of some songs, and `PlaylistCover` puts them together on the spot from pieces with masks. Both stay. The
first plan rejected saving a picture; the user chose it on 2026-12-28.

**The mixes.** `MixCard` holds the covers that `firstCovers` gives for its songs, in place of one file, and `Library.coverOf(mix)` is deleted. `CoverEntry` and `OptionsSheet` take
an optional list of covers that is drawn with `PlaylistCover` in place of their one cover; their other callers do not change.

**One description of the arrangement.** `Quarters` and `Slices` become one list of parts: for 2, 3 or 4 covers, where each goes, as fractions of the side, and what is erased of it.
The composable lays the parts out as today; the saved picture is drawn from the same list on a bitmap, with `CanvasDrawScope`, which runs the same erasing functions. With two
descriptions, the change from one to the other could be seen.

**`SavedCovers`**, in the application's container, holds the saved pictures:

- *Files.* A second `CoverFiles`, the class that keeps the covers, over `cacheDir/playlist-covers`: it already writes through a partial file and deletes what is unused. Android leaves
  `cacheDir` out of the backup, and may empty it.
- *Name.* The SHA-256 of the side in pixels and the hashes of the covers in order, by the `coverHash` that names covers. The four hashes joined do not fit: they are 259 characters, and a file name
  holds 255. With the side in it, a change of the phone's display size makes sharper pictures instead of using small ones.
- *Which there are.* A `StateFlow` with the names, listed once in the background at the start and updated on each change, so that no screen asks the disk.
- *Making one.* Loads each cover with Coil at the size of the picture, draws, compresses to JPEG at quality 95 and saves. One at a time, behind a `Mutex`, off the main thread. If a cover cannot
  be read or the file cannot be written, nothing is saved, it is logged, and that name is not tried again until the app is opened again.

The side is that of the largest place, the 150 dp card of Home, for all: `CARD` moves next to `PlaylistCover`.

**What is drawn.** `PlaylistCover` looks its name up in the `StateFlow`. If the picture was there from the first moment, it draws only that, with the existing `Cover`. If it comes later, the
pieces stay and the picture is loaded over them; they go only once it is drawn, so there is no gap. If the picture fails to load, `SavedCovers` forgets it and the pieces are drawn. The heart is
always drawn on top, apart.

**In which order.** A pure function, `nextToMake`, takes the covers of the whole row or list, which are in sight and which names are saved or failed, and gives the next one: the first out of sight, in
order; with none left, the first in sight. A loop in the screen asks for it, makes it and asks again, so it follows any scroll or turn. It starts once the row has been laid out, from its
`LazyListState`. It ends when the screen is left and goes on when it is back. Home and Playlists have it. The screen of a playlist and that of Favorites have one cover: they ask for it after half
a second with no change, so that dragging a song does not make one for each place it passes.

**Cleaning.** Each time the mixes settle on Home, which is where the app opens, the pictures of no playlist, Favorites or mix are deleted. It waits until the library, Favorites and the
playlists have been read, and uses the same `Mutex`.

**Rejected**: a queue in the application that goes on with the screen left, which spends work on mixes nobody may look at; making the picture from a capture of the screen, which exists
only for what is in sight; and a table for the names, when the folder already says which there are.

**Reused**: `firstCovers`, `PlaylistCover` and its erasures, `Cover`, `CoverFiles`, `coverHash`, `coverBitmap`, `CoverEntry`, `OptionsSheet`.

## New Concepts

- **`LazyListState.layoutInfo.visibleItemsInfo`**: which items of a row or list are in sight. An `IntersectionObserver` that is already there.
- **`snapshotFlow { … }`**: turns state read in its block into a `Flow`, here to wait for the first layout. Like a promise that resolves when an effect sees a value.
- **`CanvasDrawScope`**: runs Compose drawing code on a bitmap, with no screen. An `OffscreenCanvas` that takes the same drawing functions.
- **`Bitmap.compress`**: `canvas.toBlob('image/jpeg', 0.95)`.
- **`Mutex`**, already in `LastQueue.kt`: one at a time among coroutines, without blocking a thread.

## Files

Kotlin files are in `app/src/main/java/com/dientuki/blaster/`, tests in `app/src/test/java/com/dientuki/blaster/`.

| File | New / Modified | What changes |
| :-- | :-- | :-- |
| `SavedCovers.kt` | New | The name of a picture, `nextToMake` and which are unused, pure Kotlin; `SavedCovers`; the loop the screens use |
| `PlaylistCovers.kt` | Modified | The parts as one list, drawn on the screen or on a bitmap; `PlaylistCover` draws the saved picture when there is one; the largest side |
| `Covers.kt` | Modified | `coverBitmap` is split, so that a cover that cannot be read can be told from the drawn one |
| `SongRows.kt` | Modified | `coverHash` is no longer private |
| `BlasterApplication.kt` | Modified | `savedCovers` in the container |
| `Mixes.kt`, `MixCards.kt` | Modified | `coverOf` deleted; `MixCard` holds several covers; `MixRow` runs the loop |
| `HomeScreen.kt` | Modified | The cleaning; `CARD` moves |
| `LibraryScreen.kt`, `SongOptions.kt`, `CollectionOptions.kt` | Modified | `CoverEntry`, `OptionsSheet` and the sheet of a mix take several covers |
| `PlaylistsScreen.kt`, `PlaylistScreen.kt`, `FavoritesScreen.kt` | Modified | The loop, and the one cover of each header |
| `SavedCoversTest.kt` | New | See Tests |
| `CLAUDE.md`, `docs/pending.md` | Modified | The new file, the current state, what is left to check |

Specs `002` and `016` and the mockup already have the change. Spec `037` touches `BlasterApplication.kt` too: this starts from a `master` that has it.

## Steps

1. On the phone, before any code: the share of late frames of Home with its mixes, with the debug build of `master`. AC-17 compares with it, and it cannot be measured later.
2. The names, `nextToMake` and the unused ones, with their tests. **Provable with `bin/test`.**
3. The covers of the mixes, on the card and in the sheet, put together on the spot. Provable with `bin/build` and `bin/lint`.
4. The parts as one list. Nothing changes to the eye. Provable with `bin/build` and `bin/lint`.
5. `SavedCovers`: making, saving, forgetting, deleting. Provable with `bin/build` and `bin/lint`.
6. `PlaylistCover` draws the saved picture; the loop in Home and Playlists, the two headers, and the cleaning. Provable with `bin/build` and `bin/lint`.
7. The phone.
8. The documents.

3 and 4 need nothing of the others. 5 needs 2 and 4. 6 needs 3 and 5.

## Skills

None: no dependency is added. Coil has no official skill (`VENDORED.md`). Of those vendored, `jetpack-compose-performance` applies to step 6.

## Surface Freeze

- **WorkManager, a service or anything that makes pictures with the app closed.** They are made with their screen in view.
- **`filesDir`, a table or a preference for the pictures**: they are a copy that can be lost (NFR-5).
- **Saving the mixes**, or preparing those of the next opening: `016`, REQ-2, does not change.
- **A fade between the pieces and the picture**: the change must not be seen.
- **The heart, the rounded corners or a greyed look inside the picture**: they are drawn on top, or they would split what is shared.
- **Mosaics for artists, genres, the widget or the queue**: out of scope.
- **A text or a notice when a picture cannot be made**: only the log.

## Data Model

None. The files in `cacheDir/playlist-covers` are not in any database, and an upgrade may find them or not.

## Risks

| Risk | How it fails | Mitigation |
| :-- | :-- | :-- |
| A picture that does not match its covers | Silent: a playlist with the cover of another | The name comes from the covers, their order and the side; tests |
| A picture saved with a gap | Silent and lasting | A cover that cannot be read is told apart, and then nothing is saved; AC-16 |
| Deleting one in use | Silent: made again each time, or a blink | Pure rule with tests; it waits for what it needs to know; one `Mutex` with the making |
| Two makers of the same picture | Work twice, a broken file | The `Mutex`, a look at what is saved once inside, and the partial file |
| The change is seen | A blink, or a shift of colour or of a pixel | One description of the parts; pieces kept under the picture; JPEG at 95; AC-19 frame by frame. If the colours are seen to change, PNG, at more space |
| Android empties the cache with the app open | A drawn cover in place of the picture | On a failed load the name is forgotten and the pieces are drawn |
| One that fails is tried for ever | Battery | Not tried again until the app is opened again |
| Making them competes with scrolling or the music | Stutter, a cut | One at a time, off the main thread, after the first layout; AC-17. In For you it is added work at each opening: if Home comes out worse than in step 1, it goes to Blocked for the user to decide |
| Working out the covers of 50 playlists for the order | Playlists opens late | Done in the background, for the loop alone; the rows go on with their own `remember` |

"In sight" is of the row: when For you is lower than the screen reaches, its first cards still count as in sight. It only changes the order.

The process ended in the middle leaves a partial file, which the cleaning deletes. A removed SD card changes the covers of a mix, not those of a playlist. A rotation starts the loop again
with what is in sight then. A theme change touches no picture.

## Tests

- `SavedCoversTest.kt` — defends against a playlist shown with the cover of another, or a picture in use deleted, with no error anywhere. The name: the same covers in the same order, another
  order, one changed, another side, and none for no cover or one; with four it fits in a file name. The order: out of sight first and in order, then those in sight, none saved, failed or repeated,
  and an end. The unused: never one in use, also when two share it.
- `PlaylistCoversTest.kt` stays as it is: the mixes use the same `firstCovers`.

No fixture is loaded: the feature reads no tag. The drawing and the files have no test: they are looked at.

## Verification

```bash
bin/test
bin/lint
bin/build
bin/install
```

On Soundwave over `adb`, with made-up songs in `music dev`, as in the first check. The log says each picture made, with which place it had, each one deleted and each failure.

1. The first part again: playlists with 5, 3, 2, 1 and no covers, one that starts with an album, Favorites with 4 to none, moving and taking out the first song, a file taken away and a scan
   (AC-1 to AC-7), each with the pieces and with the saved picture.
2. Home: the cards beside the mockup, and the sheet of one (AC-11).
3. End the app and open it: Playlists draws the saved pictures and the log makes none for them (AC-12). Two playlists with the same first four; a song added and taken out that changes nothing, and one
   that does, there and in Favorites (AC-13).
4. Delete playlists, let the mixes change by opening again, and list the folder with `run-as` (AC-14).
5. With the app ended, empty the folder with `run-as` and open (AC-15). Break one cover of Soundwave's private storage with `run-as`, open, look; put it back and open again (AC-16). Make the folder
   read-only with `run-as`: the pieces are drawn and it does not crash (NFR-5); undo it.
6. End the app and open it on Home without touching it, then again moving the row to its end at once, with the log (AC-20). A screen recording, frame by frame, of the change on a card, in Playlists and
   on a header (AC-19).
7. Fifty playlists, and Home, scrolled with `dumpsys gfxinfo` as in the check of 2026-12-28 and in step 1 of "Steps" (AC-17).

`bin/test`, `bin/lint` and `bin/build` close AC-9, AC-10 and AC-18; AC-8 is not touched by this part. For `docs/pending.md`, since only the user can: that the music does not cut while pictures are made, by ear
(AC-17), the SD card taken out (REQ-4, REQ-8), and Home and Playlists by eye on a release build.
