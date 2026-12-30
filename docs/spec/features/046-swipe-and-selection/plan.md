---
title: Swipe and Selection — Implementation Plan
spec_version: 0.1.0
last_updated: 2026-12-30
status: Approved
---

# PLAN: Swipe and Selection (`plan.md`)

## Approach

Three pieces, each usable without the next: changes that can be undone, the swipe, and the selection.

**Changes that can be undone.** `Favorites` and `Playlists` go on saving, each in one transaction. What is new is that a change tells what it did, and an `Undo` object in the container holds the last one for 8 seconds (`UNDO_MS`, of `044`): its text and how to undo it. It lives in the container, not in
a screen, so it survives turning the phone and leaving the screen. Undoing does not write back the old list, which would lose anything done since: `putBack` returns each song to the place after the one that preceded it, over what is saved at that moment. Undoing an addition takes out only the songs it added.

**The swipe** is `SwipeToRemove`, today private in `QueueScreen.kt`. It moves to a file of its own, gains the right side, and every list uses that one, the queue included.

**The selection** is one value in the container: the screen it belongs to, the kind of its entries (the `Tab` that already names the four) and their keys. A screen asks for its own. The alternative, `rememberSaveable` in each screen, was left out: Android would have to save 5,941 paths each time the app is left, close to the 1 MB
it allows, and above it the app crashes. In the container it survives turning, locking and leaving the app, and is lost only if Android ends the process, as the notices are. There is only ever one, so ending it is one line in `moveTo` of `BlasterApp.kt`: when the section changes or its screen is gone.

What is selected is always the keys crossed with the entries in view, in their order. That one function gives REQ-8 (in a search the list is the results), REQ-12 and NFR-5.

**The sheet** is `OptionsSheet`, which already takes several covers and a heart, with `PlayOption`, `ShuffleOption` and `QueueOptions` under it. It plays through `LocalPlayer`, with no name and as an ordinary queue, so it is called "Queue" and counts as no use of the playlist.

**Adding thousands of songs to the queue** (NFR-3). `addToQueue` sends the whole list at once. In `034`, giving ExoPlayer the 5,941 songs took 1.5 seconds and preparing them 0.5, both freezing the app. The service will prepare a long list outside the main thread and add it 1,000 at a time, with the loop that already loads a long
queue in parts. Doing it from the screen was left out: its connection to the player closes when the app is left, and half the songs would be missing with no error.

**Songs sent to a playlist go first** is a change of `008` (its T016), not of this plan. The selection sends its songs with the same function, so it follows whichever is there.

**Reused**: `Tab`, `playableOf`, `inAlbumOrder`, `songsIn`, `firstCovers`, `PlaylistCover`, `lengthOf` and `lengthText`, `OptionsSheet`, `AddToPlaylistSheet`, `TitleBar`, `FavoriteDao.rewrite`, `PlaylistDao.rewrite`, `saving`, `UndoNotice`, `addPart` and `finishLoading`.

### Details that are easy to get wrong

- **A row that goes back after the swipe.** To the right, the song becomes a favorite while the row is returning, and a favorite does not move: taking that side away in the middle would make it jump. The sides allowed change only while the row is at rest.
- **A change that fails.** If it is not saved, a row swiped to the left must come back: its state is reset when the save answers no. Its state is a plain `remember`, as in `044`, or a song undone would come back invisible.
- **A notice behind a sheet.** A sheet is a window over the app, and covers its notices. The heart of the selection leaves the sheet open, and a smart playlist's songs are swiped inside one: both sheets draw the offer to undo too, from the same `Undo`.
- **Two offers to undo**, that of the queue and this one: showing one withdraws the other, as REQ-4 asks.
- **`Favorites.toggle` decides with what the screen last knew.** It must read what is saved inside the transaction, or undoing could take out a song that was already there.
- **A greyed song has no tap**, and `ListRow` only listens to a long press when there is one. It must listen when there is either.
- **Holding in Home and in Playlists** uses the options button's action as the long press of `CoverEntry`. It becomes a parameter that starts as that action, so neither changes (AC-11).
- **The title bar of Library hides on scrolling.** While selecting it is shown whole and stays.
- **Closing Add to playlist** says the same whether songs were added or not. The selection must end only if they were.
- **Now playing opened over a selection**, and an album opened from it, are other screens with other ids: they do not show it, and it is there on coming back.

## New Concepts

| Piece | What it is | In TypeScript/React |
| :-- | :-- | :-- |
| `SwipeToDismissBoxState.reset()` | Takes a swiped row back to its place, animated | Animating a drag library's `x` back to 0 |
| `staticCompositionLocalOf` | A context whose value hardly ever changes, for the id of the screen | `createContext` with a value set once |
| `Modifier.selectable` semantics (`selected`) and `onLongClickLabel` | What TalkBack says of a row, and the name of its long press | `aria-selected` and an `aria-label` for an action |

The rest is already used: `CustomAccessibilityAction` in the queue, `BackHandler` in the search, `MutableStateFlow` in the container.

## Files

Kotlin files are in `app/src/main/java/com/dientuki/blaster/`.

| File | New / Modified | What changes |
| :-- | :-- | :-- |
| `Undo.kt` | New | The last change that can be undone, its 8 seconds, and `putBack`, pure Kotlin |
| `SwipeRow.kt` | New | The swipe to both sides, taken from `QueueScreen.kt`, and its actions for TalkBack |
| `Selection.kt` | New | The selection and its rules, pure Kotlin: start, tap, all or none, what is left of it, its songs, count and length |
| `SelectionBar.kt` | New | The title bar of the selection, its back gesture, and the tick over a cover |
| `Favorites.kt`, `Playlists.kt` | Modified | Add, take out several and undo |
| `PlaylistDatabase.kt` | Modified | A transaction in `FavoriteDao` that reads and changes; no table changes |
| `BlasterApplication.kt` | Modified | `undo` and `selection` in the container |
| `BlasterApp.kt` | Modified | The id of the screen, the end of the selection in `moveTo`, and `UndoNotice` for both offers |
| `Components.kt` | Modified | `ListRow`: selected, long press without tap, actions |
| `CollectionOptions.kt`, `SongOptions.kt`, `AddToPlaylist.kt` | Modified | The sheet of the selection; the offer to undo inside a sheet; whether songs were added |
| `LibraryScreen.kt` | Modified | Library, genre and artist: swipe, selection, dimmed tabs, `CoverEntry` |
| `AlbumScreen.kt`, `PlaylistScreen.kt`, `FavoritesScreen.kt`, `HistoryScreen.kt`, `StatisticsScreen.kt`, `SmartRulesScreen.kt`, `QueueScreen.kt` | Modified | What the table of the spec says of each |
| `QueuePlayer.kt`, `PlaybackService.kt` | Modified | Adding a long list in parts |
| `res/values/strings.xml`, `res/values-es/strings.xml` | Modified | The texts of the spec |
| `res/drawable/ic_check.xml`, `ic_select_all.xml` | New | The two icons of the mockup |
| `app/src/test/…` | New / Modified | See Tests |

## Steps

1. **[bin/test]** `Undo.kt` with `putBack`; `Favorites` and `Playlists` add, take out several and undo, whole or not at all.
2. **[phone]** The container and `UndoNotice` show the offer. "Remove from playlist" of a song's sheet is the first to use it.
3. **[phone]** `SwipeRow.kt`, with the queue moved to it and nothing else changed there. Then the right side in the queue.
4. **[phone]** The swipe in the other lists of the table, one screen at a time.
5. **[bin/test]** `Selection.kt`.
6. **[phone]** The selection in the container, its end in `BlasterApp.kt`, the bar, and `ListRow` and `CoverEntry` selected. First in Library, with its tabs and search.
7. **[phone]** The sheet of the selection, with its heart, Undo and Add to playlist.
8. **[phone]** The selection in genre, artist, album, playlist, Favorites, smart playlist, History and Statistics.
9. **[bin/test]** A long list added to the queue in parts. Then timed on the phone.
10. TalkBack: the actions of the rows and what is said of a selected one.
11. **[docs]** Tick what was seen holding in `046` and `002`; `CLAUDE.md`, `docs/pending.md`.

## Skills

None. The feature adds no dependency. `jetpack-compose-performance`, already vendored, applies to steps 6 to 8.

## Surface Freeze

- **A setting for what each swipe does** — out of scope in the spec.
- **`android.permission.VIBRATE`** — tempting for the long press; Compose already gives the phone's own feedback with no permission.
- **A `ViewModel` or a navigation library to hold the selection** — the container is enough (Article X).
- **A string for the count of songs left out as greyed** — the entries are dimmed, and that is all the spec asks.
- **A swipe on albums, or a radio from several** — left out by the user.

## Data Model

None. `favorite` and `playlist_song` keep their columns, so `PlaylistDatabase` stays at its version. Undoing in Favorites rewrites its rows, as importing a copy does, because the order is that of their ids.

## Risks

| Risk | How it fails | Mitigation |
| :-- | :-- | :-- |
| Undo puts a song in another place, or loses what was done since | The list looks right and is not | `putBack` works over what is saved then; tests with first, last, several together, and a change in between |
| The songs of a selection in the order they were tapped, or twice | The queue sounds in another order | One function crosses keys and list; tests with artists that share an album |
| Part of a long list never reaches the queue | Fewer songs, no error | Done in the service; any other edit finishes the adding first, and a new queue drops it. Tests of both |
| A selection too big to be saved by Android | The app closes on leaving it | It is not saved; checked by selecting everything and going to another app |
| The selection acts on songs no longer seen | A song of a folder taken away is queued | What is selected is worked out from the list in view; tests of an entry that goes |
| A swipe starts while scrolling, or takes Android's back | A favorite nobody asked for | The same box and threshold as the queue. On the phone: scroll at an angle, and go back from the edge over a row. A short, fast flick may also count, as in the queue; Undo covers it |
| All selected makes the list stutter | Frames lost | Keys in a `Set`; the songs are worked out only on opening the sheet. Seen with as many songs as Soundwave has, and by the user on a release build |
| A smart playlist whose rules look at Favorites | The song swiped leaves the list at once | It is what its rules say; Undo brings it back |
| The queue's own swipe breaks on moving it | A song cannot be taken out | It moves first and alone (step 3), and AC-1 and AC-2 of `044` are seen again |

The SD card out, or a folder with no access, greys its songs: they leave the selection, except in a playlist or Favorites. A call changes nothing here.

## Tests

No tag is read, so no real file is owed (Article IX).

- `SelectionTest.kt` (new) — defends against acting on other songs than those seen selected. Order of the list, a song in two entries, an album in its order, an artist and a genre in theirs, all and none with greyed entries and in a search, an entry that goes, count and length with unknown lengths.
- `UndoTest.kt` (new) — defends against an undo that leaves the list in another order. `putBack` in the cases of the risk above, the 8 seconds, and a second change that replaces the first.
- `FavoritesTest.kt`, `PlaylistsTest.kt` — adding and taking out several, undoing, and the save that fails: nothing changes and the notice is asked for (AC-13).
- `PlaylistUndoTest.kt` (new, Robolectric) — defends against a transaction saved by half and an order the fake DAOs cannot show: Favorites and a playlist in the real database, changed and undone.
- `PlaybackQueueTest.kt` — a list longer than a part: added at the end and next, with shuffle on and off, in the same order as in one go; another edit and another queue in the middle of it.
- `TranslationTest.kt` already checks that each text has its Spanish.

The screens have no tests in this project; they are seen on the phone.

## Verification

```bash
bin/test
bin/lint
bin/build
bin/install
```

On Soundwave, over `adb`, with music in `music dev`:

1. Tracks: swipe a song to the right, see it first in Favorites, Undo (AC-1). Swipe it a little and let go: nothing. A favorite, and a swipe to the left, do not move it (AC-3, AC-4). Scroll at an angle; go back from the edge over a row (NFR-4).
2. The right side in each screen of the table: a genre, its search, an album, a playlist, a smart playlist, the queue and its current song, History as a list, Statistics, the songs of the rules, with the notice seen over that sheet (AC-2).
3. A playlist of five songs and Favorites: third out, Undo, third again (AC-4). Turn the phone with the notice up. Move a song by its handle.
4. Tracks: hold one, tap two from the bottom up, open the sheet; each of its five actions, and the name of the queue (AC-5, AC-6).
5. Two artists with an album in common (AC-7). Two albums, one in Favorites: the heart, and Undo from inside the sheet (AC-8). A genre with its order changed.
6. A playlist: two out, Undo (AC-9). Search, select all, back (AC-10). Hold in Library, in Home and in Playlists (AC-11).
7. Close the sheet, and Add to playlist, with nothing done: the selection goes on. Change section: it ends. Open Now playing and come back: it is there. Turn the phone; leave the app with everything selected and return.
8. Delete from `music dev` files put there: the greyed song in a playlist and in Tracks (AC-12). A scan with a selection made.
9. All of Tracks, Add to queue and Play next: count of the queue, time in the log, and the list still scrolls (AC-15, as many songs as Soundwave has).
10. Each screen beside the mockup, as a list and as a grid.

AC-13, AC-14 and AC-16 are the commands above. On the emulator with Android 11: the other theme and Spanish, and the actions for TalkBack in the accessibility tree. For `docs/pending.md`: TalkBack by hand, the 5,941 songs, a release build's scrolling, the SD card, the phone locked, and by ear that nothing cuts.
