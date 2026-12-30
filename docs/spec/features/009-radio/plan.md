---
title: Radio — Implementation Plan
spec_version: 0.4.0
last_updated: 2026-12-25
status: Approved
---

# PLAN: Radio (`plan.md`)

## Approach

**One pure function chooses the songs.** `Radio.kt` holds everything about likeness, with no Android in it:
from the library, the origin and the songs already in the queue, it returns the next group of up to 50, or
none. The first group and every later one come from it, for the four ways to start a radio. It works on the
`Library` already in memory; a query in Room would be a second source for the same music.

**The queue carries the mark of the radio.** `playQueue` already marks a playlist's queue with Media3's
`playlistMetadata` (015). A radio uses the same mark with another type, `MEDIA_TYPE_RADIO_STATION`, and its
origin as text in the `station` field: `song:12`, `album:7`, `artist:Árbol`. Whether there is a radio is that
mark and nothing else, so it ends by itself when another list is played, since `playQueue` always sets or
clears it. A variable in the application would have to be cleared in every place that changes the queue.
The `extras` field is not used: Media3 1.11.2 does not compare its contents, so going from one radio to
another could pass unnoticed. This was checked in its compiled classes on 2026-12-25.

**The app starts a radio; the service keeps it going.** The app is on screen when a radio is asked for, so it
works out the first group, off the main thread, and either sends it to the player or shows the notice
without touching what sounds (REQ-11). The service sees the mark, works out the origin once and keeps it,
so a removed folder cannot take the origin away (NFR-3). Each time the song changes with 5 or fewer left, it
asks for another group and adds it at the end. It lives as long as playback does, so this works with the
app closed (NFR-2). A group that arrives when the mark or the queue have changed meanwhile is dropped.

**The queue is the memory of the radio.** Songs heard stay in the queue, before the current one, and nothing
takes songs out of it. "Never repeated" (REQ-5) is then "not in the queue", with no list to maintain.

**"Similar songs" waits for the last song.** Changed on 2026-12-30 (BUG-1). It is one more choice of `QueueEnd` (spec `034`): with the
last song sounding it asks `radioGroup` for songs similar to it, off the main thread, and brings them; when the first of them
starts, the queue gets the mark of a radio of that last song, and `goOnWithRadio` adds the rest.

**The menu shows what is true.** While the mark is there the menu shows "Similar songs"; `afterQueue` holds
that value only until the radio it waits for starts, and goes back to Stop then. Choosing another entry clears the mark and leaves
the queue. When a radio ends in any way, the menu is already in Stop (REQ-7).

**Which folders are connected is asked each time.** With the app closed nobody listens to `LibraryStore`, so
its songs may still look available after their card is out. `LibraryFolders.connected()`, which exists,
is asked before each group, and a song goes in only if it is available and its folder is there (REQ-12).
Keeping the library listened to from the service would look at the folders every two seconds, all along.

### How likeness is worked out

The figures are constants in `Radio.kt`. They are a first proposal, adjusted by ear in step 7.

1. **Rarity of a genre**: `ln(1 + songs in the library / songs with the genre)`. `Group.songCount` has the
   count.
2. **Weight of a genre in a song**: its rarity times 1, 0.8, 0.6 and then 0.5, by its place in the file. For
   an album or an artist, the sum over its songs divided by their number.
3. **Likeness**: over the genres of the origin, the sum of the smaller of both weights, divided by the
   sum of the origin's. It goes from 0 to 1. Dividing by what the origin has is what makes "Rock" enough for a
   song that only has "Rock", and little for one with three genres (REQ-9).
4. **Artists**: sharing one adds 0.2. **Threshold**: 0.4, after adding it.
5. **Years**: up to 0.1 more, going down to nothing at 10 years from the nearest year of the origin. It is
   added after the threshold: a close year orders songs, it does not let one in.
6. **Choice**: each likeness is multiplied by a random number between 0.7 and 1.3, and the highest go in, with
   the limit of 5 per artist. The origin's own songs are drawn at random apart, in the number REQ-2 gives, and
   need no threshold.
7. **Order**: each artist's songs, and the origin's own as one more, are spread evenly over the group. A song
   that shares an artist with the one before gives way to the next that does not, and an artist with so many
   songs left that two would end up together goes first. The group's first song looks at the queue's last.

An origin with no genre skips 1 to 3 and 5: its similar songs are those that share an artist.

"Unknown artist" and "Various artists" never count as a shared artist, nor have the limit of 5. The origin's own
songs always count, so the radio of an album with no tags plays that album; the notice shows only when
there are neither own nor similar songs. Half an album is half of its available songs.

**Reused**: `Library`, `Group.songCount` and `Album.year`; the playlist mark, `playQueue`, `playableOf` and
`itemOf` of `MediaConnection.kt`; `QueuePlayer`, which keeps the order when songs are added; the notice
channel; `LibraryFolders.connected()`; `LocalPlayer`'s pattern to reach the sheets without a parameter in
every screen.

## New Concepts

| Concept | What it is | Closest equivalent |
| :-- | :-- | :-- |
| `kotlin.random.Random(seed)` passed as a parameter | Random numbers that a test can repeat | A seeded generator injected in place of `Math.random` |
| `Player.removeMediaItems`, `addMediaItems` around the current song | Changes the queue without touching what sounds | `splice` on the list while the `<audio>` element goes on |
| `Player.Listener.onMediaItemTransition` | Called when the current song changes | An `onTrackChange` event |
| `MediaMetadata.station` | A text field of the queue's mark that travels to the service | A discriminating `id` on the list's metadata |
| `withContext(Dispatchers.Default)` for arithmetic | Runs heavy work on another thread and comes back with the result | `await` on a worker's answer |

`Dispatchers.Default` is already used by `LibraryStore`, there on a stream.

## Files

Kotlin files are in `app/src/main/java/com/dientuki/blaster/`, tests in
`app/src/test/java/com/dientuki/blaster/`.

| File | New / Modified | What changes |
| :-- | :-- | :-- |
| `docs/spec/features/002-navigable-interface/spec.md` | Modified | The "Interface" and text of this spec, in its REQ-29, REQ-30, REQ-41, REQ-51, REQ-53, REQ-55 and text table |
| `docs/spec/features/009-radio/spec.md` | Modified | Its "Interface" section becomes a pointer to `002` |
| `docs/mockup/README.md` | Modified | Radio no longer does nothing |
| `docs/discovery.md`, `docs/spec/roadmap.md` | Modified | Radio in the scope; entry 009 as decided, without 008 |
| `Radio.kt` | New | The origin, likeness, choice and order. Pure Kotlin |
| `RadioTest.kt` | New | See Tests |
| `MediaConnection.kt` | Modified | The radio's mark, `playRadio` and `turnIntoRadio` |
| `NowPlaying.kt` | Modified | `radio`; `canShuffle` is false during one |
| `NowPlayingTest.kt` | Modified | Shuffle during a radio |
| `PlaybackService.kt` | Modified | Copies the mark to `NowPlaying`; keeps the origin and adds groups |
| `BlasterApplication.kt` | Modified | `Notice.NothingSimilar` |
| `Components.kt` | Modified | `LocalRadio`, beside `LocalPlayer` |
| `BlasterApp.kt` | Modified | Starts a radio or shows the notice; the notice's text |
| `SongOptions.kt`, `CollectionOptions.kt` | Modified | The three entries work |
| `AfterQueue.kt`, `NowPlayingScreen.kt` | Modified | The menu during a radio, and "Similar songs" |
| `res/values/strings.xml` | Modified | `radio_nothing_similar` |
| `CLAUDE.md`, `docs/pending.md` | Modified | Source table, current state |

## Steps

1. Write the interface in spec `002`, the pointer in this spec, and bring the mockup's README, the discovery
   notes and the roadmap up to date (Article XIV).
2. `Radio.kt`: origin, likeness and threshold, with their tests. **Provable with `bin/test`.**
3. `Radio.kt`: the choice of a group and its order, with their tests. **Provable with `bin/test`.**
4. The mark: `MediaConnection.kt`, `NowPlaying.kt` with its test, and the publisher of `PlaybackService.kt`.
   `canShuffle` is **provable with `bin/test`**, the rest with `bin/build`.
5. The service adds groups, with a log line for each: origin, songs added, similar songs left and time
   taken. Provable with `bin/build`.
6. The interface: the three entries, the menu, the notice and its string. Provable with `bin/build` and
   `bin/lint`.
7. **Phone**: the pass under Verification, adjusting the constants by ear. A change of constants runs
   `bin/test` again.
8. Update `CLAUDE.md` and `docs/pending.md`, and tick the criteria seen holding.

Step 3 needs 2; 5 needs 3 and 4; 6 needs 3 and 4. The changes of `011` that shared files with
step 1 were committed on 2026-12-25.

## Skills

None. The feature adds no dependency, plugin or base image, and the row of Media3 in `VENDORED.md` stands.

## Surface Freeze

- **A table or a column for likeness, or a version bump of `LibraryDatabase`**: it is worked out in memory. A
  bump would cost a scan of 8 minutes.
- **`year` in `Song`**: the album has it.
- **A setting for the length, the limits or the threshold**: they are constants.
- **WorkManager, a new service or a permission to add songs in the background**: the playback service is
  already running.
- **A custom session command**: the mark is enough.
- **A name for the radio in Now playing or in the queue**, a loading indicator, or a notice when a radio runs
  out: the spec has none.
- **Making Continue with the album, Random album or Repeat the queue work**: out of scope.
- **Renaming "When the queue ends"**: the text is frozen.

## Data Model

None.

## Risks

| Risk | How it fails | Mitigation |
| :-- | :-- | :-- |
| The threshold is too low or too high | Silent: a radio with music that has nothing to do with the origin, or of a few songs | Tests with the example of the spec; the log; step 7 with real songs |
| A group worked out for a radio that is no longer there | Silent: songs of the old radio in the new queue | The mark and the queue are compared before adding; starting a radio clears the mark, sends the songs and only then marks |
| Two song changes in a row ask for two groups | Silent: 100 songs, some repeated | One group at a time; the queue is compared before adding |
| The songs look available with their card out and the app closed | Playback pauses on a song that cannot be reached | The folders are asked before each group |
| The origin disappears during a radio | Silent: it stops growing | The service keeps the origin it worked out at the start |
| "Similar songs" with shuffle on | Silent: the new songs sound before the queue ends | They are brought after the last one in the shuffled order; a test of `PlaybackEndTest` covers it |
| Many songs in a row that fail | It skips through group after group | No song is repeated, so it ends (010, NFR-1) |
| Genres written in different ways, `Hip hop` and `Hip-Hop` | Silent: they do not count as shared | Known limit: Library also lists them apart |
| A notice asked for while another shows | The second one is dropped, as in 010 | Harmless: what sounds has not changed |
| The process killed | The radio is lost with the queue | As in 002, REQ-17 |

A call, a rotation or the screen going off do not touch the radio: it lives in the service.

## Tests

- `RadioTest.kt`: defends against a radio that sounds fine and is wrong. With made-up libraries and a fixed
  seed: the "Rock" examples of AC-8; the place and the rarity of a genre; a missing year is neutral and a
  close one does not let a song in; the figures of REQ-2 for albums of 1, 11 and 100 songs and artists of 5
  and 120; at most 50, and 5 per artist; no two together when it can be avoided; groups that never repeat
  and end; nothing asked for with 6 left; no unavailable song nor one of a folder that is out; an origin
  with no genre; "Unknown artist" not counting as an artist; nothing similar; two seeds, two lists (AC-9).
- `NowPlayingTest.kt`: adds that a radio offers no shuffle, also when its songs share an album.

No `.opus` fixture is loaded: the feature reads no tag (Article IX). Adding songs to the player is not tested
on the JVM, since it needs a real `Player`; it is seen on the phone.

## Verification

```bash
bin/test
bin/lint
bin/build
bin/install
bin/logcat
```

`bin/test` covers AC-8 and AC-9; the three together, AC-12, with the merged release manifest compared with the
one before.

On the phone:

1. Play song radio from Tracks: it sounds within a second, by the log too, and the queue has up to 50 more
   (AC-1, AC-11). Shuffle and Random album are disabled and the menu shows "Similar songs" (AC-10).
2. Radios of an album of 11 songs, of an artist with more than 26 and of one with 5; count their own songs in
   the queue. Play one again and compare (AC-2).
3. Radios of at least ten very different songs, reading the queue: does anything not belong? The constants
   are adjusted here.
4. Tap next until 5 are left: the queue grows with no cut (AC-3). Again with the app closed from recents and
   the phone locked, with next from the lock screen (AC-4).
5. An album on its third song, "Similar songs": the queue does not change until its last song sounds, and the similar
   ones follow it. Again with shuffle on (AC-5).
6. "Stop" during a radio, then next until the end: nothing is added and it stops. Play an album during a
   radio: only the album, shuffle enabled, menu in "Stop" (AC-10).
7. A test song with no genre and an artist of its own, in a folder made for the test: its radio shows the
   notice and changes nothing (AC-6). Only that file is deleted afterwards (Article II).
8. With the SD card out, a radio from a song in internal storage: no song of the card in the queue (AC-7).
