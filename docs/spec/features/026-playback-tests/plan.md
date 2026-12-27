---
title: Playback Tests — Implementation Plan
spec_version: 0.1.0
last_updated: 2026-12-26
status: Approved
---

# PLAN: Playback Tests (`plan.md`)

## Approach

The tests start the real `PlaybackService`, with its real `Crossfader`, `QueuePlayer`, databases and `MediaSession`, and
two real ExoPlayers. Only four things are simulated: the clock, the audio output, the song files and the documents
provider that says whether a folder is there. Orders arrive as in the app, from a `MediaController`, through the
functions of `MediaConnection.kt`.

It needs spec `027` built first: from it come Robolectric, `isIncludeAndroidResources`, `robolectric.properties` with
Android 11, and the CI cache of `.m2`. This feature adds one dependency, `media3-test-utils-robolectric`, at Media3's version. It
brings `FakeClock`, `FakeAudioRenderer`, `FakeMediaSource` and `FakeTimeline`.

Testing `Crossfader` alone with made-up players was the alternative. Most of the requirements are about what the service
does around it, and a made-up player would only repeat what we believe ExoPlayer does.

**Tried on 2026-12-26** in a throwaway copy of the repository. These ran and gave what their specs ask for: a whole
crossfade, with its volumes and the swap; a damaged song skipped; a queue where all fail, with four notices and an end; a
folder out of reach; the card ejected during a crossfade; a shuffled playlist kept after a crossfade; loss and return of
audio focus; a radio that grows; the last queue brought back, paused at its position; and a play with nothing to
remember. No other fault of the app appeared. Sixty seconds of song take about one.

### What changes in the app

Three small openings, and the fix of previous. Nothing is moved.

1. `BlasterApplication` becomes `open`, with `protected open fun guardMainThread() = ignoreUnnamedSenders()`, which
   `onCreate` calls. That loop on the main thread never returns in Robolectric: a test with it hangs with no error.
2. `PlaybackService` becomes `open`, with a `protected open fun playerBuilder(renderers, sources, looper)` that returns
   `ExoPlayer.Builder(this, renderers, sources).setPlaybackLooper(looper)`; `deck` goes on from it as today. It needs
   `@OptIn(UnstableApi::class)`, or `bin/lint` fails.
3. Previous (REQ-18), in `QueuePlayer.kt` and `skipFailed`:
   - `QueuePlayer` remembers that it is going back. `seekToPrevious` sets it; `seekToNext`, `setMediaItems` and a song
     that starts to sound clear it.
   - What `skipFailed` does at its end moves to a function of `QueuePlayer`: going back, it goes to the previous song and
     stays going back; otherwise, to the next one. With no song on that side it does nothing. It clears the mark first, so
     that a later play over the same song fails as any other. It prepares the player after moving, as today.
   - A folder out of reach also clears the mark: playback pauses there, as today.

### The test bench

`PlaybackBench.kt` holds what the four test files share:

- **`BenchApplication`** and **`BenchService`**, which replace the two openings. The service gives ExoPlayer a
  `FakeAudioRenderer`, the simulated clock and the made-up songs.
- **Made-up songs**: a `MediaSource.Factory` that turns each `MediaItem` into a `FakeMediaSource` with the length the test
  chose, unknown (`C.TIME_UNSET`) included. A song that fails does not allow its preparation (`setAllowPreparation(false)`)
  and throws from `maybeThrowSourceInfoRefreshError`; without the first, Media3's fake breaks by itself when released.
  Whether a song fails is asked when it is loaded, not when the queue is made.
- **`FakeDocuments`**, a `ContentProvider` for `com.android.externalstorage.documents` that answers whether the folder is
  there. The folder is added with `LibraryFolders.add`, as the app does.
- **The library**, saved through `LibraryDao.save` **before** anything reads it. `LibraryStore` waits two real seconds
  between two builds, so a song saved later costs that to each test.
- **`advance(ms)`**: in steps of 10 ms, `FakeClock.advanceTime(10)` and then, a few times, the playback looper and the
  main looper left idle. The clock starts at `SystemClock.uptimeMillis()`. It already moves Robolectric's own clock, so
  the main looper is left with `idle()`: `idleFor` would count the time twice.
- **`await { … }`**: for what runs in other threads, Room and DataStore, it repeats until the condition holds, with a
  limit that fails the test saying what it waited for. It is never used to let a song advance (NFR-2).

After each test the controller is released, the service destroyed and the settings put back: DataStore lives as long as
the process, so what one test chooses is seen by the next.

## New Concepts

| Piece | What it is | In TypeScript/React |
| :-- | :-- | :-- |
| `FakeClock` | Media3's clock moved by hand | `jest.useFakeTimers()` and `advanceTimersByTime` |
| `FakeMediaSource`, `FakeAudioRenderer` | A song with no file, and an output with no sound | A mock of `fetch`, and one of the audio element |
| `ServiceController` (`Robolectric.buildService`) | Creates and destroys a service from a test | `render` and `unmount` of Testing Library |
| `shadowOf(looper).idle()` | Runs what is waiting in a thread's queue | `await act(async () => {})`, which empties the pending work |
| `open class`, `protected open fun` | Kotlin's classes are closed; `open` lets a test's class extend one and replace that function | A normal class in TypeScript, which can always be extended |

## Files

| File | New / Modified | What changes |
| :-- | :-- | :-- |
| `gradle/libs.versions.toml`, `app/build.gradle.kts` | Modified | `media3-test-utils-robolectric`, as `testImplementation` |
| `.claude/skills/VENDORED.md` | Modified | Its row |
| `app/src/main/java/com/dientuki/blaster/BlasterApplication.kt` | Modified | Opening 1 |
| `app/src/main/java/com/dientuki/blaster/PlaybackService.kt` | Modified | Opening 2, and `skipFailed` asks `QueuePlayer` where to go |
| `app/src/main/java/com/dientuki/blaster/QueuePlayer.kt` | Modified | Which way it is going, and the skip |
| `app/src/test/java/com/dientuki/blaster/PlaybackBench.kt` | New | The test bench |
| `app/src/test/java/com/dientuki/blaster/PlaybackCrossfadeTest.kt` | New | REQ-1 to REQ-7 |
| `app/src/test/java/com/dientuki/blaster/PlaybackFailureTest.kt` | New | REQ-8 to REQ-10 and REQ-18 |
| `app/src/test/java/com/dientuki/blaster/PlaybackQueueTest.kt` | New | REQ-11 to REQ-14 |
| `app/src/test/java/com/dientuki/blaster/PlaybackStateTest.kt` | New | REQ-15 and REQ-16 |
| `docs/spec/features/002-navigable-interface/spec.md` | Modified | REQ-14 says what previous does over a song that fails |
| `docs/spec/features/010-player/spec.md`, `docs/bugs.md` | Modified | REQ-5 gains the rule; BUG-1 is closed |
| `CLAUDE.md` | Modified | Stack, tests and current state |

`Crossfader.kt` does not change, unless a test finds a fault in it (REQ-17).

## Steps

1. In spec `002`, REQ-14, and spec `010`, REQ-5, write the rule of previous. It goes first (Article XIV).
2. The dependency and its `VENDORED.md` row.
3. The two openings and `PlaybackBench.kt`, with one test: a whole crossfade. (`bin/test`)
4. The rest of `PlaybackCrossfadeTest.kt`. (`bin/test`)
5. `PlaybackFailureTest.kt`, without previous. (`bin/test`)
6. Previous: its tests, seen failing, and then the fix. (`bin/test`)
7. `PlaybackQueueTest.kt`. (`bin/test`)
8. `PlaybackStateTest.kt`. (`bin/test`)
9. The four changes on purpose of AC-5, the ten runs and the run with no network. (`bin/test`)
10. The check on the phone.

## Skills

Searched on 2026-12-26 in the vendor's GitHub organization.

| Piece | Official skill | Decision |
| :-- | :-- | :-- |
| `androidx.media3:media3-test-utils-robolectric` | github.com/android/skills: only `media3-cast-integration` | Left out: network (Article III). It is already so in `VENDORED.md` |

## Surface Freeze

- **No `mockito`, `truth`, `kotlinx-coroutines-test` or Turbine declared.** The first ones come along with Media3's utilities:
  they are not used either. JUnit's asserts and `runBlocking` are what the other tests use.
- **No interface or factory for the player, the clock or the service.** The two openings are enough (Article X).
- **No fixture is played.** The simulated songs need lengths the five-second fixtures do not have.
- **No new notice.** Previous uses `play_song_failed`.
- **No setting, permission or component.** `BenchService` lives in the tests and is not in the manifest.
- **No test left off with `@Ignore`** (REQ-17).
- **`Crossfader` and `PlaybackService` are not split or tidied up**, however tempting it is with tests in place.

## Data Model

None.

## Risks

| Risk | How it fails | Mitigation |
| :-- | :-- | :-- |
| A test passes without checking anything | A crossfade that never began also ends with one song at full volume | Each test asserts first that what it breaks was happening: two songs sounding. AC-5 breaks the app on purpose |
| Tests that sometimes fail | Room and DataStore run in real threads | Only `advance` moves the songs; only `await` waits for those threads; ten runs (AC-6) |
| The fake hides a real fault | Media3's real decoder and files behave otherwise | The spec says so: sound, files, Bluetooth and a locked phone are still checked on the phone |
| One test spoils the next | The crossfade stays on, or the last queue comes back | The bench puts the settings back and gives each test an empty database |
| Previous goes back and forth for ever | A queue of bad songs, and the phone never stops trying | Each skip goes one way until the end of the queue; a test where all fail |
| The openings change the app | The release build shrinks the code and something is missing | `bin/build`, and the check on the phone (AC-9) |
| Too slow | `bin/test` stops being run | The library saved before it is read. If a minute is not enough, that is a block: tell the user, take no test out |

## Tests

They are the feature. None reads a tag, so none loads a fixture (Article IX, NFR-6). Each opens with its failure:

- `PlaybackCrossfadeTest.kt` — two songs left sounding, one left quiet, or a song nobody chose.
- `PlaybackFailureTest.kt` — playback that stops, skips or turns round with no reason when a song or the card fails.
- `PlaybackQueueTest.kt` — a queue saved by halves, brought back wrong or replaced without being asked.
- `PlaybackStateTest.kt` — the app showing the wrong song, or a song counted twice or never.

What to look at: the volumes and the state of both players for the crossfade, which the bench keeps as the service builds
them; `app.nowPlaying` for the shared state; the tables of `playlists` for what is saved and heard; `app.notices` for the
notices, read all along since that channel holds none.

## Verification

```bash
bin/test
bin/lint
bin/build
bin/install
```

| Criterion | How |
| :-- | :-- |
| AC-1 to AC-4, AC-10 | `bin/test` |
| AC-5 | Each of the four changes by itself: made, `bin/test` seen failing, undone. `git diff` ends clean of them |
| AC-6 | `bin/test --rerun` ten times |
| AC-7 | With a file outside the repository that holds `services: {build: {network_mode: none}}`, `COMPOSE_FILE=compose.yaml:<that file> bin/test --rerun` exits 0 |
| AC-8 | `bin/build` and `bin/lint` |
| AC-9, AC-11 | On the phone, on Soundwave, over `adb` |

For AC-11, three short songs made for the test go in a folder of their own in `Music` on the SD card, with the second
one cut or overwritten with text **after the scan**, so that it is in the library and does not play. They are deleted at
the end (Article XV).
