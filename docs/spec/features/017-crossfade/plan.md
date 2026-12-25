---
title: Crossfade — Implementation Plan
spec_version: 0.1.0
last_updated: 2026-12-25
status: Approved
---

# PLAN: Crossfade (`plan.md`)

## Approach

An `ExoPlayer` sounds one song at a time, and Media3 1.11.2 has no crossfade of its own (its classes were
searched). So the service gets a **second, identical player**, and the two take turns:

1. About 10 seconds before the crossfade is due, the resting player gets a copy of the active one's queue
   (songs, shuffle order, mark of album, playlist or radio) and loads the next song, paused and at volume 0.
2. At the point set by the rule, it starts to sound. Once it does, it becomes **the active player**:
   `MediaSession.setPlayer` puts it behind the session, and the service publishes its song. This is at the
   *start* of the crossfade, as REQ-8 asks.
3. The volumes cross over: the outgoing one falls to 0 as its song ends, the incoming one rises to 1. The
   outgoing player then rests, empty, until the next turn.

Anything that disturbs the active player during a crossfade (pause, call, headphones, next, previous,
moving the position, another queue) ends it by one single rule: the outgoing player stops and the active
one goes to volume 1. If the resting player cannot load its song, nothing is swapped: the current song ends
by itself and today's path (`skipFailed`) gives the notice or pauses, which is NFR-4 with no code of its own.

**Reused**: `renderers()` and `sources()` of `PlaybackService.kt`, called once per player, so each has its own
`TrackGainProcessor` (REQ-9); `QueuePlayer`, one around each player; the listeners `publisher`,
`skipFailed`, `shuffleFromCurrent` and `keepRadioGoing`; `Context.settings` and the shape of
`LockStyleSetting`; the mark in `playlistMetadata`, as playlists and radios use; `QueueKind` and `origin` of
the remembered queue.

**Rejected**:

- *The second player sounds the tail of the outgoing song, and the main one skips ahead.* The service would
  hardly change, but the song passes from one player to the other at full volume, and they cannot be aligned to
  the sample: an audible stumble at every crossfade, against REQ-5.
- *Mixing both songs in an audio step inside one player.* Exact, but it leans on how Media3's audio output
  counts positions and changes format, which is internal, and it makes NFR-4 and NFR-6 hard.
- *A player per song, with a queue of our own.* It rewrites what 002, 009 and 018 already do.

## New Concepts

- **Two `ExoPlayer`s taking turns**: like two `<audio>` elements, with a `ref` that says which one is current.
- **`MediaSession.setPlayer`**: changes the player behind the session. Like changing the `value` of a context
  provider: whoever listens (notification, widget, watch, screens) gets the new one without reconnecting.
- **Playback looper**: the thread where a player does its work. Both share one, so their orders run in
  sequence: like two callers sharing one event loop instead of two workers.
- **Audio focus handed over**: Android gives the sound to one owner. The outgoing player lets go of it
  before the incoming one asks; otherwise Android would pause the outgoing one, as if it were another app.
- **`pauseAtEndOfMediaItems`**: tells the outgoing player not to go on to its own next song.
- **`player.volume`**: 0 to 1, on top of the gain of each song. Like `audio.volume`.
- **Equal-power curve**: cosine down and sine up. With a straight line, the middle of the crossfade sounds
  quieter. Like choosing an easing function.
- **Compose `Slider` and `Switch`**: `<input type="range">` and a controlled checkbox (`checked` +
  `onCheckedChange`). The app has none of them yet.

## Files

All in `app/src/main/java/com/dientuki/blaster/` unless a path is given.

| File | New / Modified | What changes |
| :-- | :-- | :-- |
| `Crossfade.kt` | New | Pure Kotlin: the choices (`on`, `seconds`, `offForAlbums`), the rule (how long the crossfade lasts, or why there is none) and the two volumes at a point of it |
| `CrossfadeSetting.kt` | New | The three choices in `Context.settings`, as `LockStyleSetting` does |
| `Crossfader.kt` | New | The turn: when to load, start, swap and end; the volumes; the log of NFR-8 |
| `PlaybackService.kt` | Modified | Builds two players with one function; its listeners act only for the active one; what a swap must refresh is called by it; ejection looks at both players |
| `QueuePlayer.kt` | Modified | Puts back the album mark of a remembered queue |
| `MediaConnection.kt` | Modified | `playQueue` takes a `QueueKind` instead of `fromPlaylist`; the album mark |
| `LastQueue.kt` | Modified | `QueueKind.Album`, with its origin saved as that of an album radio; `RestoredQueue` carries the album |
| `BlasterApp.kt`, `LibraryScreen.kt`, `CollectionOptions.kt` | Modified | Playing an album is told apart from playing other songs: its detail and its options |
| `SettingsScreen.kt` | Modified | The three controls of 002, REQ-59 |
| `BlasterApplication.kt` | Modified | `crossfade` in the container |
| `app/src/main/res/values/strings.xml`, `app/src/main/res/drawable/ic_crossfade.xml` | Modified / New | The four strings of 002 and the icon of the mockup |
| `app/src/test/java/com/dientuki/blaster/CrossfadeTest.kt` | New | The rule |
| `app/src/test/java/com/dientuki/blaster/LastQueueTest.kt` | Modified | A remembered album queue |
| `CLAUDE.md`, `docs/pending.md` | Modified | The new files and the state of the feature |

## Steps

1. `Crossfade.kt` and `CrossfadeTest.kt`. **`bin/test`**
2. `CrossfadeSetting.kt`, the container, the strings, the icon and the Settings controls. Both lower controls are
   dimmed while the crossfade is off. **Phone** (AC-7)
3. The album mark: `QueueKind.Album`, `playQueue`, the album's detail and options, `QueuePlayer`, saving and
   restoring. **`bin/test`** for what is remembered
4. `PlaybackService.kt`: one function builds a player with its listeners, which act only when it is the active
   one; refreshing the state and the radio become functions a swap can call. Still one player, and nothing
   changes for the user. **Phone**: a quick pass of next, shuffle, radio and a failed song
5. `Crossfader.kt`, the good path: load, start, swap, cross, rest. **Phone, and a stop point**: if the
   notification flickers, the focus is lost or the swap is heard, stop and come back to this plan
6. What breaks a crossfade: the single rule, a next song that does not load, and the ejected card, which must
   release the files of both players. **Phone**
7. `CLAUDE.md` and `docs/pending.md`; `bin/test`, `bin/lint`, `bin/build`; the full pass. **Phone**

## Skills

**None.** The feature adds no dependency, and Media3 already has its row in `.claude/skills/VENDORED.md`.

## Surface Freeze

- **Permissions**: none. `WAKE_LOCK`, which each player uses while it sounds, is already in the manifest.
- **Dependencies**: none. Not `media3-ui`, `media3-effect` or `media3-transformer`, nor a crossfade library.
- **A second service or session**: the two players live in `PlaybackService`, behind the one session.
- **Strings**: only the four of 002. A crossfade that does not happen is told in the log, never on screen.
- **A column in `queue_state`**: `kind` and `origin` are enough.
- **`NowPlaying`**: it does not get to know there is a crossfade; it holds the active song, as always.

## Data Model

**No schema change.** `queue_state.kind` is a `TEXT` column that Room fills with the name of the `QueueKind`, and
`origin` a nullable one. A queue saved as `Album` is new text in the same column: `PlaylistDatabase` stays at
version 3, with no migration, and its exported schema must not change. Queues saved before come back as they
were, so an album saved by the current version comes back as an ordinary queue, once.

Going back to an older APK would not understand `Album` and would fail to read the queue. `CLAUDE.md` already
warns against older APKs for this database; the note is extended.

## Risks

| Risk | How it fails | Mitigation |
| :-- | :-- | :-- |
| A listener acts for the wrong player | Silent: the widget, History or the saved position keep the outgoing song | Every listener asks whether its player is the active one, in one place; AC-2 looks at each surface |
| Nothing announces the swap to the service: the next song was already current in the resting player | Silent: the radio stops adding songs, or the screen changes late | The swap itself calls the refresh of the state and of the radio; pass with a radio beyond its first 50 songs |
| The copy of the queue gets old: a song added, taken out or reordered after loading | Silent: the queue goes back to what it was | Any change of queue, order or mark in the active player throws the copy away and makes it again |
| Shuffle is drawn again when copied | Silent: next plays another song than the queue shows | The shuffle order itself is copied, after turning shuffle on |
| Both players fight for the audio focus | The music pauses at every crossfade | The outgoing one lets go first, and one shared thread keeps the order; step 5 |
| Each step of the volume counts as a change of state | Silent: about 20 saves of the position and widget checks per second, and battery | The service ignores events that only change the volume |
| `setPlayer` sends the whole queue again to the notification and the watch, as Media3 sees a new list | Stutter at each crossfade with a queue of thousands | Step 5 is tried with Tracks, 5,942 songs. If it stutters, stop and tell the user |
| Android removes the notification or stops the service during the swap | The music stops with the phone locked | The swap happens only when the incoming player is already sounding; AC-12 |
| The file states a wrong length (MP3 without an index) | The crossfade starts early or late | The length is the one the player measures, not the tag's. If the song ends before, it just ends; nothing is cut in the incoming one |
| The next song loads too late, or the position is moved to the last second | No overlap | The song ends and the next starts as today; the log says why |
| The ejected card has a file open in the resting player | Android kills the app | Step 6 releases it in both, also while it is only loaded; AC-10 |
| The outgoing player fails halfway | A notice about a song that was already ending, or the next one is skipped | Only the active player's failures count; the other one goes silent and is logged |
| The origin of a remembered album is no longer in the library | Its songs crossfade | Accepted: same as the radio of an album |

The process killed in the background restores the active song, as 018 does. Rotation does not touch the
service.

## Tests

- `CrossfadeTest.kt`: defends against a crossfade where there should be none, or none where there should be,
  and against one that eats a short song, with no error anywhere. The cases of AC-13: off; mixed queue; album in
  order; album shuffled; two songs of an album in a playlist; a song of another album added, into it, out of it
  and between two of them; less than twice the duration, on either side; unknown length, on either side; position
  moved near the end; last song. And the volumes: 1 and 0 at the ends, equal power in the middle.
- `LastQueueTest.kt`, extended: an album queue comes back as that album, plain and shuffled; with its origin gone, as
  an ordinary one; those saved as ordinary, playlist and radio stay as they were.

No fixture is loaded: the feature reads no tag, and the gain is already covered by `TrackGainTest`. The turn
between players needs Android and is checked on the phone.

## Verification

```bash
bin/test
bin/lint
bin/build
bin/install
bin/logcat
```

`bin/test` covers AC-13. `app/schemas/` must show no change.

On the phone, with short songs or moving the position near the end to save time:

1. Without touching anything: Crossfade off, 6 s, "Off for albums" on; two songs follow each other as before
   (AC-1). Change the three, restart the phone, and look again; off and on keeps the seconds (AC-7).
2. Crossfade at 8 s with two songs of different albums, one with a strong gain. Look at Now playing, the mini
   player, the queue, the notification, the lock screen, the widget and History as it starts. In the log, the
   crossfade and the gain of each (AC-2).
3. Play on an album, from its detail and from its options: no overlap. Shuffle on, or the switch off: overlap.
   Shuffle off again: none (AC-3). Close the app, restart the phone and go on: still none (AC-4).
4. Two songs of one album together in Favorites (AC-5). An album added to another album's queue.
5. Next in the middle of a song and in the middle of a crossfade; also previous, and choosing another song (AC-6).
6. During a crossfade: pause and play; a call; unplug the headphones; move the position; music from another app
   (AC-8).
7. A damaged file put on the phone by hand for the test, as the next song (AC-9); and one in a folder that is
   not connected.
8. One song on the card and the next on internal storage, and the other way round: eject the card from Android's
   settings during the crossfade, and also a few seconds before it (AC-10).
9. The last song of a queue (AC-11).
10. The phone locked, 20 minutes, Opus, MP3, FLAC and M4A mixed, with Blaster closed from recents: every
    transition is in the log (AC-12). Then the buttons of the watch and of the headphones during a crossfade.
11. Tracks, whole: no stutter at the crossfade. A radio past its first group: it goes on adding songs.
