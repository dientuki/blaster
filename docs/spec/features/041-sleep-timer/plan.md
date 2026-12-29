---
title: Sleep Timer — Implementation Plan
spec_version: 0.1.0
last_updated: 2026-12-29
status: Approved
---

# PLAN: Sleep Timer (`plan.md`)

## Approach

**What the system's card can do was checked first**, on 2026-12-29, with a throwaway copy of the app, outside the repository, that changed the text every 10
seconds. The text is added where the player answers "what is this song?", not to the songs of the queue.

| Where | What was seen |
| :-- | :-- |
| Android 11, the phone, notification shade | "311 · 54 min". Each change is one step: nothing blinks |
| Android 17, emulator, lock screen | "Hagi/Furukawa Nobuo · 49 min". On each change Android fades the title and the artist out and in, for about 0.4 s, as when the song changes. The cover, the buttons and the bar stay still. The user accepted it |
| Both | The music went on playing, by the log and the state of the session, and Blaster's screens kept the artist alone |

Not checked: the lock screen of Android 11, since the phone was on Wi-Fi and may not be locked so (Article XV), and by ear that nothing is cut. Both are in Verification.

**One state, in the application.** `app.sleep`, a `MutableStateFlow<Sleep?>` beside `afterQueue`, holds the choice: until a moment, the end of the song or the end of the queue;
`null` is off. The sheet writes it, as `AfterQueueMenu` writes `afterQueue`; no order goes through the media session. It outlives the service, which Android may stop
while the music is paused, and dies with the process (NFR-4).

**`SleepWatch`, in the service, makes it act.** The three choices end in three ways:

- *A time* calls `gate.pause()`, the same pause as the user's. That gives the fade, the end of a wait and a paused player that stays so (REQ-2, REQ-8) with no new code.
- *End of the song* uses ExoPlayer's `pauseAtEndOfMediaItems`, which `Crossfader` already uses on the song that leaves. `Crossfader` gains `stopsAtEnd`: it sets that on
  the active player, drops a next song already loaded and starts no crossfade. A pause fired by our own clock near the end was left out: it would cut the end or let the next song begin.
- *End of the queue* makes `QueueEnd` act as with Stop, without touching `app.afterQueue`: repeat off, and the album it brought taken back. `goOnWithRadio` adds nothing. When
  the last song ends, the player is also paused: an ended ExoPlayer still says "play", and giving it back its repeat or its album must start nothing.

**The time is a moment, not a countdown.** It is kept as the instant it ends, by `elapsedRealtime`, which goes on while the phone sleeps. While music sounds, ExoPlayer
keeps the phone awake and a coroutine wakes on time. Paused, the phone may sleep and that coroutine is late: so `SoundGate` asks, before any play and before a wait goes on, whether
the time is over, and closes the timer first. Without it, music started in the morning would be paused a moment later. `AlarmManager` was left out: exact, it needs a permission; inexact, it adds nothing to that question.

**What is left is worked out, not stored.** A pure function takes the choice, the time and `NowPlaying`, whose queue is already in playing order. The button, the sheet and
Blaster's lock screen work it out while they are seen, waking at each change of minute. For the card, `SleepWatch` hands the text to `QueuePlayer`, which overrides
`getMediaMetadata()` and tells its listeners. Replacing the media items, as `renameUnnamed` does, was left out: it touches the queue and drops a loaded crossfade each minute.

Reused: `SoundGate.pause`, `QueueEnd.follow`, `Crossfader`, the listeners `QueuePlayer` already keeps, `NowPlaying`, `TitleBar`, `IconAction`, the bottom sheet of
`SongOptions.kt`, `song_count`, `detail_separator` and `PlaybackBench`.

## New Concepts

| Concept | What it is | Closest in TypeScript/React |
| :-- | :-- | :-- |
| `pauseAtEndOfMediaItems` | ExoPlayer pauses by itself at the end of each song. The app used it only for the song that leaves in a crossfade | `audio.onended = () => {}` instead of loading the next one |
| Overriding `getMediaMetadata()` | The player answers with a changed copy of the song's data, and the song stays as it was | A selector that returns `{ ...song, artist }` |
| `elapsedRealtime` against `delay` | The first counts while the phone sleeps; a coroutine's `delay` does not | `Date.now()` against a `setTimeout` in a throttled tab |
| `repeatOnLifecycle` | Runs a block only while the screen is seen, and again when it returns | `useEffect` that depends on `document.visibilityState` |

A sealed interface for the choice, `MutableStateFlow` and `ModalBottomSheet` are already in the app.

## Files

| File | New / Modified | What changes |
| :-- | :-- | :-- |
| `Sleep.kt` | New | Pure: `Sleep` (`Until`, `SongEnd`, `QueueEnd`), what is left (minutes rounded up, songs, this song, or nothing if over) and when that next changes |
| `SleepWatch.kt` | New | In the service: waits for the time, pauses, ends the timer, gives the card its text and writes the log |
| `SleepTimer.kt` | New | The moon and what is left in the title bar, the sheet, and the text of Blaster's lock screen |
| `BlasterApplication.kt` | Modified | `sleep` |
| `PlaybackService.kt` | Modified | Builds `SleepWatch`; tells it of the end, an empty queue and a last song that fails; the radio asks before adding; the text goes to the new player before the session changes to it |
| `QueuePlayer.kt` | Modified | The text after the artist, and telling the listeners |
| `QueueEnd.kt` | Modified | Acts as Stop while "End of the queue" runs |
| `Crossfader.kt` | Modified | `stopsAtEnd` |
| `SoundGate.kt` | Modified | Asks whether the time is over before a play and before a wait goes on |
| `NowPlayingScreen.kt`, `LockScreenActivity.kt` | Modified | The button left of the queue; what is left before the clock |
| `res/values/strings.xml`, `res/values-es/strings.xml`, `res/drawable/ic_sleep.xml` | Modified / New | The texts of the spec; the moon of the mockup |
| `SleepTest.kt`, `PlaybackSleepTest.kt` | New | See Tests |
| `CLAUDE.md`, `docs/roadmap.md`, `docs/pending.md` | Modified | The files and the state; what is left to check |

The Kotlin files are in `app/src/main/java/com/dientuki/blaster/`, and the tests in the same package of `app/src/test/`. Spec `002`, the mockup and `docs/discovery.md` are already updated.

## Steps

1. `Sleep.kt` and `SleepTest.kt`. *`bin/test`.*
2. `app.sleep`, and `SleepWatch` with a time: it acts through the gate, ends with the music, is asked before a play, and writes the log. With its tests in `PlaybackSleepTest`. *`bin/test`.*
3. End of the song: `stopsAtEnd` in `Crossfader`, with its tests, crossfade on and off. *`bin/test`.*
4. End of the queue: `QueueEnd`, the radio and the pause at the end, with their tests. *`bin/test`.*
5. The text of the card: `QueuePlayer`, and `SleepWatch` on each minute, song, change of the queue, change of language and crossfade. With its tests. *`bin/test`.*
6. The strings, the moon, the button and the sheet in Now playing. *`bin/build`, then the phone.*
7. What is left on Blaster's lock screen. *The emulator with Android 11, then the phone locked.*
8. The checks on the phone and the emulator, and the documents.

## Skills

None. The feature adds no dependency.

## Surface Freeze

- **`SCHEDULE_EXACT_ALARM`, `USE_EXACT_ALARM` or `AlarmManager`** — see Approach: the question before each play replaces them.
- **`WAKE_LOCK` of our own** — ExoPlayer already holds one while music sounds. Paused, nothing needs the phone awake.
- **A button on the system's card**, for the timer or to turn it off — the spec only shows it there.
- **The widget and the mini player** — out of scope.
- **A mark in the menu "When the queue ends"** saying that it does not rule for now — not in the spec; its choice shows unchanged.
- **Keeping the last choice, or the timer, in DataStore** — NFR-4.
- **A string for a failure** — there is none for the user to see.

## Data Model

None. No table changes, and the saved queue keeps the user's own choice of "When the queue ends", never the Stop the timer imposes.

## Risks

| Risk | How it fails | Mitigation |
| :-- | :-- | :-- |
| The time ends while the phone sleeps, paused | Music started hours later is paused at once, with no error | The gate asks before every play and before a wait goes on; tests of both |
| The queue ends, and its repeat or its album comes back | Music starts by itself in the night | The player is paused before the timer ends; test with Repeat and with an album at random |
| The crossfade swaps players | The text, or the pause at the end, stays on the player that left | Both are set on the new player on the swap; tests with crossfade on |
| "End of the song" stays set after acting | Every song after it pauses | It is taken off in the same step that ends the timer; REQ-10's test plays two more songs |
| "End of the song" chosen in the last instant, with the next song already being read | ExoPlayer reads again: a tiny gap may be heard | Accepted if heard: by ear on the phone. Any other moment does not touch the sound |
| The last song fails to play | The music is over but the timer goes on and shows "This song" | Failing with nothing to skip to ends the timer, as the end does |
| The text reaches what was heard, the widget or a screen | A made-up artist, kept for good | They read the `Song`, not the player's metadata; the test looks at `nowPlaying` too |
| A long queue still loading (`034`) | The songs left go up for a second or two | Accepted: it follows each part |
| The card is redrawn too often | Battery, and the fade of Android 17 seen again and again | Told only when the text differs: once a minute at most |
| The process ends | The timer is lost | NFR-4: the queue comes back paused |
| SD card ejected, or folder access lost | The music pauses by itself (`010`) | A time goes on and ends in silence; the others wait for the music |
| A call | The music is held by Android when the time ends | `gate.pause()` pauses the held player, so it does not come back after the call; test |
| Rotation or change of theme | The sheet closes, or the timer restarts | The state is in the application; the open sheet is kept with `rememberSaveable` |

## Tests

No tag is read, so no music fixture is owed.

- `SleepTest.kt` — defends against a time left that says 0, or a count of songs that is one off: minutes at their edges, songs shuffled, last song, repeat, and a time already over.
- `PlaybackSleepTest.kt`, on `PlaybackBench` — defends against a timer that never acts, acts twice or starts music, all with no error:
  - a time, with Fade out on and off; during a crossfade, a call, a pause and a wait for sound; with a radio and a repeated queue; and over while the phone slept, before a play
  - end of the song: crossfade on and off, song changed, turned off, one-song queue repeated
  - end of the queue: each choice of "When the queue ends", radio, a song added, another queue, turned off, last song that fails
  - acts once, and what the card is told: the artist with the text, on each change, after a crossfade, and alone at the end

The screens have no test: they are compared with the mockup (AC-11).

## Verification

```bash
bin/test
bin/lint
bin/build
bin/install
```

On the phone, on Soundwave, with `bin/logcat` open. The volume, Fade out and the crossfade are put back afterwards.

1. **AC-1**: 15 minutes, with Fade out on; then play. Again with it off. The log gives the time of the end and that of the pause.
2. **AC-2, AC-3**: the crossfade on and End of the song near an end, by ear; then three songs left, next, next, with Repeat the queue chosen.
3. **AC-4, AC-10**: a radio with End of the queue, turned off after; then 15 minutes on a radio and on a repeated queue, which may run while other checks do not need the phone.
4. **AC-5**: change and turn off while listening, also in the last seconds of a song.
5. **AC-8, AC-9**: volume at zero until the time ends, then raised; force-stop and open.
6. **AC-11**: Now playing upright, in landscape and in both themes, beside the mockup; in Spanish too, where the title may be cut beside "Esta canción".
7. **AC-6, AC-7**, phone locked: over USB, or by the user. Both lock screens, and the card with the artist alone at the end. Without USB, the emulator with Android 11 shows how they look.
8. The emulator with Android 17: the card, and a time that ends with the app closed.
9. **AC-12, AC-13**: the commands above; `bin/build` already fails on a forbidden permission, and the merged manifest is compared with that of `master`.

What cannot be checked goes to `docs/pending.md`.
