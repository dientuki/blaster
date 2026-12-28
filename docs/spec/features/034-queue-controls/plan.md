---
title: Queue Controls — Implementation Plan
spec_version: 0.2.0
last_updated: 2026-12-28
status: Approved
---

# PLAN: Queue Controls (`plan.md`)

## Approach

Everything is decided in `PlaybackService`, as the radio is, so that it happens with the app closed (NFR-2). The screens only
send orders through the `MediaController` and draw `app.nowPlaying`.

**The choice stays in `app.afterQueue`**, the `StateFlow` the menu already writes. What is new is that the service reads it, puts it
back to Stop when a queue is loaded, and saves it with the last queue. Carrying it in the player's `playlistMetadata`, as the radio does,
was the alternative: that field already says whether the queue is an album or a playlist, and holds one mark only.

**Repeat the queue is ExoPlayer's own `REPEAT_MODE_ALL`.** It goes round in the same order, shuffled or not. It is on only while Repeat
is chosen and there is no radio.

**The two albums are songs added at the end of the queue while its last song sounds.** A new class, `QueueEnd`, does it:

1. `follow(player)` runs when the song, the songs, the shuffle, the mark of the queue or the choice change, and after a crossfade.
2. If the current song is the last and an album is chosen, it finds the album's songs and adds them, and keeps **how many it
   brought**. They are always the last ones, both in the queue as it was made and in the order it plays.
3. If that no longer holds (another choice, another last song), it takes them away.
4. When the first of them starts, they are the queue's own: the count goes to zero and the choice to Stop. For Random album the
   queue is marked as the radio of that album at that moment, and all that REQ-4 asks after the album is what `goOnWithRadio` does
   today: it adds songs when 5 are left, and leaves out those already queued.
5. Before anyone else changes the queue (adds, removes, shuffles, loads another), `QueuePlayer` calls `takeBack`. So a song the user
   adds goes before the album (REQ-7), and the count is never wrong. The album comes back when the new last song sounds; the one chosen
   at random is remembered meanwhile, so that it is the same.

What was brought is **never saved** with the last queue: on opening, `follow` brings it again. Saved, it would be taken for the user's
own songs, and the choice would bring one album more after it.

**Moving a song is `moveMediaItem(from, to)`**, which Media3 already sends to the service. `QueuePlayer` gives it one meaning: the song
takes the place of the one at `to`, in the order it is heard. With shuffle off, ExoPlayer moves it; with shuffle on, only the shuffle order
changes (REQ-10). A command of our own through the session was the alternative, and needs more pieces for the same.
**Jumping is `seekTo(place, 0)`**. For both, the queue screen needs the place of each row in the player: `NowPlaying` gains `order`, which
the service already works out.

**Shuffling the library** is the function the options of an artist use today, over `sortedTracks`.

**Reused**: `Player.playQueue`, `playOrder`, `markRadio`; `keepRadioGoing` and `addGroup`; `Song.canSound` (`Radio.kt`, no longer
private); `moved` (`Playlists.kt`, made generic); `Reorder`; `mediaItem`; `LastQueue`; `IconAction`; the bench of `026`.

**Tried on 2026-12-28** in a throwaway copy of the repository, on the simulated player: both albums, with and without crossfade; the
radio after the album; a change of choice, also with the next song already loaded; two rounds of a shuffled queue; one song repeated
with the crossfade; a queue where all fail; a last song that fails; the move with shuffle on and off; the last queue brought back; and the
migration. All gave what the spec asks.

### A long queue in parts (REQ-12, added on 2026-12-28)

NFR-1 failed: 5,941 songs took 1.9 to 3.7 seconds. `onSetMediaItems` resolves only a first part, around the chosen song, and
`QueuePlayer` adds the rest once it sounds: what follows at the end, what precedes at the start, so that nothing moves under the current song.
With shuffle on, what is not yet heard is shuffled again after each addition. `QueueParts.kt` holds the rules: the part is
`songs * 750 / millis` of the last measure, 300 with none and never under 100; the rest is added 1,000 or more at a time. While parts are missing the queue is not saved and nothing is
brought after it. A song added at the end, or a crossfade, adds them all first; removing to the end or from the start drops those of that side.

`load_speed` is a new table of `PlaylistDatabase`, version 7 (`AutoMigration(6, 7)`). Android's backup already empties every table it does
not list.

### Details that are easy to get wrong

- **Previous on the first song** must restart it (`002`, REQ-14). With `REPEAT_MODE_ALL`, `hasPreviousMediaItem()` is true there and it
  would jump to the last. `QueuePlayer` asks the timeline with `REPEAT_MODE_OFF`, also when it goes back over songs that fail.
- **All fail** (NFR-4): `QueuePlayer` keeps the ids of the songs that failed, and `skipFailed` stops when every song of the queue is
  there. It is emptied by any change of song that is not a seek, not by `isPlaying`: a file that opens and breaks at once is "playing" for an
  instant, and would go round for ever.
- **The last song fails** before its album was added: `skipFailed` waits for `QueueEnd.ready()` and checks again that the error is the same.
- **The crossfade** copies the queue into the other player: `Crossfader.load` must copy `repeatMode` too.
- **From a radio to another choice**, the menu writes the choice at once and the end of the radio arrives later. While the radio's mark
  is there, `QueueEnd` ignores the choice and must not put it back to Stop.

## New Concepts

| Piece | What it is | In TypeScript/React |
| :-- | :-- | :-- |
| `Player.REPEAT_MODE_ALL` | After the last song, ExoPlayer goes to the first | `<audio loop>`, for a whole list |
| `@ColumnInfo(defaultValue = …)` | The value the rows that already exist take when a migration adds a column | `DEFAULT` in a Prisma or SQL migration |
| Generic function (`fun <T> moved(…)`) | One function for lists of any type | `function moved<T>(list: T[], entry: T, to: number)` |

## Files

Kotlin files are in `app/src/main/java/com/dientuki/blaster/`, tests in `app/src/test/java/com/dientuki/blaster/`.

| File | New / Modified | What changes |
| :-- | :-- | :-- |
| `QueueEnd.kt` | New | The rules, pure Kotlin: the album of the last song and the album at random; and the class `QueueEnd` |
| `PlaybackService.kt` | Modified | Builds `QueueEnd`, calls `follow`, collects `afterQueue`, saves the choice without what was brought, fills `order` and `repeats` |
| `QueuePlayer.kt` | Modified | `moveMediaItem`, `takeBack` before each change, Stop or the saved choice on loading a queue, previous, and the end when all fail |
| `Crossfader.kt` | Modified | Copies `repeatMode` |
| `Radio.kt`, `Playlists.kt` | Modified | `canSound` no longer private; `moved` and `without` generic |
| `NowPlaying.kt` | Modified | `order`, `repeats`, what comes next; `canShuffle` is two songs or more and no radio; `fromPlaylist` goes, nothing else reads it |
| `LastQueue.kt` | Modified | `SavedQueue` and `RestoredQueue` carry the choice |
| `PlaylistDatabase.kt` | Modified | The column, version 6 |
| `app/schemas/com.dientuki.blaster.PlaylistDatabase/6.json` | New | The exported schema |
| `MediaConnection.kt` | Modified | `jumpTo(place)`: seek, prepare and play |
| `AfterQueue.kt`, `NowPlayingScreen.kt` | Modified | Every entry can be chosen; `canShuffle` is no longer passed to the menu |
| `BlasterApp.kt` | Modified | `QueueScreen` gets the player; starting a radio no longer writes Stop, loading the queue does. "Similar songs" still does |
| `QueueScreen.kt` | Modified | Tap, drop, and what follows when the queue repeats |
| `LibraryScreen.kt` | Modified | The shuffle button in Library's Tracks |
| `QueueEndTest.kt`, `PlaybackEndTest.kt` | New | See Tests |
| `PlaybackBench.kt`, `PlaylistMigrationTest.kt`, `LastQueueTest.kt`, `NowPlayingTest.kt`, `PlaybackCrossfadeTest.kt` | Modified | See Tests |
| `docs/spec/features/010-player/spec.md`, `018-external-controls/spec.md` | Modified | `010`: the line "When the queue ends" of Out of Scope. `018`, REQ-3: the choice is remembered too |
| `CLAUDE.md`, `docs/roadmap.md`, `docs/pending.md` | Modified | `QueueEnd.kt`, version 6, the state of `034`, what is left to check |

Spec `002` and the mockup were changed with the spec.

## Steps

1. Specs `010` and `018`.
2. **The database**: the column, version 6, `SavedQueue` and `RestoredQueue` with the choice, `savedQueue()` of the bench and the
   migration test. Run `bin/test` **twice**: the first exports `6.json`, too late for the test to find it. (`bin/test`)
3. **The rules** of `QueueEnd.kt`, with `QueueEndTest`. (`bin/test`)
4. **Shuffle for any queue**: `NowPlaying.canShuffle`, without `fromPlaylist`. (`bin/test`)
5. **Repeat**: `QueueEnd.follow` with `repeatMode` alone, the collection of `afterQueue`, Stop on a new queue, the choice saved and brought
   back, `Crossfader`, previous, and the end when all fail; `PlaybackEndTest` begins. (`bin/test`)
6. **The two albums**: bring, take back, start; `skipFailed` waits. (`bin/test`)
7. **Order and jump** in the player: `NowPlaying.order`, `moveMediaItem`, `jumpTo`. (`bin/test`)
8. **The queue screen**: rows keyed by their place in the player; tap, only if not greyed; on drop, `moveMediaItem` with the place of
   the row and that of the song it takes the place of. A drop whose song is no longer there does nothing. (`bin/build`, `bin/lint`)
9. **The menu** without `canShuffle`, and **the button of Tracks**, in Library only, dimmed with no available song. (`bin/build`, `bin/lint`)
10. **Phone**: the pass under Verification.
11. `CLAUDE.md`, the roadmap, `docs/pending.md`, and the criteria seen holding.

Step 5 needs 2; 6 needs 3 and 5; 8 needs 7. Step 4 needs nothing.

## Skills

None. The feature adds no dependency, plugin or base image.

## Surface Freeze

- **Any string.** Not a notice when no album is found or a radio finds nothing similar: the music stops, as REQ-3 and NFR-3 say.
- **A `SessionCommand`, `onCustomCommand` or `onConnect`**: `moveMediaItem` and `seekTo` are enough.
- **A shuffle button in a genre's Tracks, repeating one song, taking a song out of the queue**: Out of Scope.
- **A new mark in `playlistMetadata`**, or saving which songs were brought.
- **`fallbackToDestructiveMigration` on `PlaylistDatabase`**: it would delete Favorites and the playlists.
- **Splitting `PlaybackService`** beyond what goes in `QueueEnd`.

## Data Model

`PlaylistDatabase`, from version 5 to 6, with `@AutoMigration(from = 5, to = 6)`.

| Table | Column | Rules |
| :-- | :-- | :-- |
| `queue_state` | `atEnd`, text, not null, default `Stop` | The name of the `AfterQueue` entry. A last queue saved before the upgrade starts with Stop (NFR-5) |

It is not called `after`, a word of SQL. No other table changes. Android's backup leaves the last queue out already (`031`). The library's
database does not change, so there is no new scan. No older APK may be installed over this one.

## Risks

| Risk | How it fails | Mitigation |
| :-- | :-- | :-- |
| What was brought is saved | Silent: after reopening, one album more | `keep` drops the last ones; test that reads the table |
| The count of brought songs no longer matches | Silent: songs of the user disappear from the queue | `takeBack` before every change; tests with add, shuffle, Similar songs and a crossfade |
| The choice is lost or kept too long | Silent: the music stops, or goes on, unasked | Only loading a queue, starting an album and Similar songs write Stop; tests |
| Repeating with nothing that plays | Silent: the phone goes round for ever and drains the battery | The set of failed songs; test, also with a file that breaks once open |
| The shuffled order changes in each round, or after a crossfade | Silent | Test of two whole rounds, with and without crossfade |
| A drag while the song changes | The wrong song is moved | Rows are keyed by place, and the drop looks its song up again |
| The library is not loaded yet when the last song starts | Silent: it stops | The restored queue's library, as the radio does |
| The SD card goes out with an album of it already brought | Its songs are out of reach | What a next song out of reach does today: it pauses (`007`, REQ-11) |
| 5,941 songs shuffled take over a second | Heard | Measured on the phone. If it does, stop and tell the user |
| The process dies, or a call comes, on the last song | — | `follow` runs again on restoring; a call changes neither the song nor the choice |

## Tests

None reads a tag, so none loads a fixture (Article IX). The songs are those of the bench of `026`.

- `QueueEndTest.kt` — a queue that goes on with the wrong album, or with songs that cannot be played: no album, unavailable songs, a
  folder not connected, the only album, never the last song's, the remembered one, no album at all.
- `PlaybackEndTest.kt` — a queue that stops, repeats or goes on otherwise than chosen: each choice, with and without crossfade; the
  menu's choice after each; a change of choice, also with the next song loaded; a song added; shuffle turned on and off on the last song;
  Repeat from a radio; Similar songs with an album brought; previous on the first song; all fail; the last one fails; another queue played;
  the choice saved, and brought back; the move with shuffle on and off; the jump and the previous after it.
- `PlaylistMigrationTest.kt` — version 6 adds no table, so its entry in the test data is empty. A new test checks that a last queue of
  versions 3, 4 and 5 comes back with its songs and Stop, and that every choice is saved and read.
- `LastQueueTest.kt` — the choice comes back, and changing only it is saved. `NowPlayingTest.kt` — `canShuffle` as REQ-2 says, and what
  comes next when the queue repeats. `PlaybackCrossfadeTest.kt` — `shape()` loses `fromPlaylist`.

The screens have no test: that the right row is moved is seen on the phone.

## Verification

```bash
bin/test
bin/lint
bin/build
bin/install
```

| Criterion | How |
| :-- | :-- |
| AC-12, AC-13 | The first three commands |
| AC-3 to AC-7, AC-10, AC-11 | `bin/test`, and then the phone |

On Soundwave, over `bin/adb`, with short songs made for the test in `music dev` (Article XV): an album of five, two more albums
that share its genre, and a song with no album. They are removed at the end.

1. **Upgrade** (NFR-5): with the version before installed, a favorite, a playlist and a queue halfway, `bin/install`. All is there, and
   the menu shows Stop.
2. **Tracks** (AC-1, NFR-1): tap shuffle with the whole library; `bin/logcat` tells when the song starts. The screen stays. Turn shuffle off
   on Now playing and compare what follows with Tracks. With another sort, the same.
3. **Any queue** (AC-2): Shuffle from an artist and a genre, a song from History, a mix; then a radio, dimmed.
4. **When it ends** (AC-3, AC-4, AC-11): the playlist, going to the last song and near its end. Look at the queue, the menu and what
   comes next, with the crossfade off and on.
5. **Repeat** (AC-5, AC-7): from a radio, `Repeat the queue`, then next on the last song. `bin/adb shell am force-stop
   com.dientuki.blaster.dev` and open: still chosen. Play an album: Stop.
6. **A change of mind** (AC-6): on the last song, Random album, Stop; again, and add a song.
7. **The queue** (AC-8, AC-9): drag the last one to the first place, with shuffle off and on, with a recording of the screen; tap the sixth;
   previous. Tap a greyed song: nothing.
8. **All fail** (AC-10): a queue of songs of `music dev`, Repeat, pause, delete those files, play: one notice, and it stops.
9. **App closed** (NFR-2): step 4 with the app closed from recents. With the phone locked only if it is connected by USB; otherwise it goes to
   `docs/pending.md`, with the restart of REQ-8, and by ear that nothing cuts on a drop or at a join.
