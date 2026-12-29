---
title: Pause Without Sound, and Fades — Implementation Plan
spec_version: 0.1.0
last_updated: 2026-12-29
status: Approved
---

# PLAN: Pause Without Sound, and Fades (`plan.md`)

## Approach

**One gate for every order.** Every play and pause that a person gives, in the app, the widget, the notification, headphones or a watch, reaches
`QueuePlayer` through the media session; next, previous and choosing a song end in its `play()` too. What must cut at once does not pass there: ExoPlayer
pauses itself for a call, another app or unplugged headphones, and the service pauses it for an ejected card. So `QueuePlayer` hands `play`, `pause`,
`setPlayWhenReady` and `stop` to a new `SoundGate`, and REQ-15 holds with no code of its own.

**Waiting is a state Media3 already has.** A player can say "I was told to play, but playback is suppressed". The buttons, the notification and the watch then
show play, which is REQ-8, and Media3 keeps the service in the foreground with no time limit, which is NFR-1. While waiting, `QueuePlayer` reports
`playWhenReady = true` with `PLAYBACK_SUPPRESSION_REASON_UNSUITABLE_AUDIO_OUTPUT`, and the ExoPlayer under it is really paused. That matters: a suppressed
ExoPlayer would keep the phone awake (NFR-2), hold the audio focus, so any other app would end the wait, and give up after 10 minutes. A paused one does none of
that. Alternatives left out:

- ExoPlayer's own suppression, with a `SuitableOutputChecker` of ours: it is reserved to the library (`@RestrictTo`), besides the three problems above.
- A plain pause and a flag beside it: Media3 takes a paused service out of the foreground after 10 minutes, a limit that cannot be raised, and Android may then end it.

**The fade out reports first and pauses later.** On pause `QueuePlayer` reports a pause at once, while ExoPlayer goes on for the 0.4 seconds of the fade and is then
paused. Fading inside the audio output instead was left out: it would have to play on what is left in the buffer, which may be less than 0.4 seconds, and the
simulated players of spec `026` could not test it.

Both need the listeners of the session to hear of a change ExoPlayer did not make. `QueuePlayer` keeps the list of its listeners and tells them. Kotlin's `by`
cannot wrap a `Player.Listener`: it does not pass on Java's default methods, and events would be lost with no error.

**One owner of the volume.** `Crossfader` is the only one that sets the volume of the players. It gains a `level`, from 0 to 1, that multiplies what it sets today.
`SoundGate` moves only that `level`, so a pause during a crossfade takes both songs down together, and neither feature knows the choices of the other (REQ-14).
No crossfade starts while a pause is fading.

**When the level is at zero before a play.** With nothing sounding (paused, ended, waiting, or suppressed by a call), `SoundGate` leaves the level ready: 0 if this
start must fade in, 1 if not. When the music really starts, it rises. A seek, a rebuffering or a change of song does not touch it.

**What the phone says.** `PhoneSound` reads the volume of the music and whether it is muted, and is told of changes by the broadcast Media3's own
`StreamVolumeManager` uses, and by `AudioDeviceCallback` for outputs that come and go. Media3's class is not reused: it says nothing when only the output changes.

When there is sound again, `SoundGate` waits 250 ms and looks again before going on: headphones that are unplugged may change the volume an instant before they are gone,
and the music must not come out of the speaker.

Reused: `Crossfader`, `QueuePlayer`, `app.notices` with `PlaybackNotices`, `SwitchRow` and `SettingsRow`, the shape of `CrossfadeSetting`, `FALL_PER_SECOND` of the visualizer, and `PlaybackBench`.

## New Concepts

| Concept | What it is | Closest in TypeScript/React |
| :-- | :-- | :-- |
| `AudioManager`, music stream | Android's service of volumes; music has one apart from the ringer's, and each output remembers its own | — |
| `AudioDeviceCallback` | Told when an audio output appears or goes | `navigator.mediaDevices.ondevicechange` |
| Becoming noisy | The notice Android gives just before the sound jumps to the speaker | — |
| Playback suppression | "Told to play, but held back": a third state between playing and paused | `status: 'playing' \| 'held' \| 'paused'` instead of a boolean |
| Audio playback configurations | The list of what is sounding in the phone, with no app names | — |
| Overriding a getter of the wrapped player | `QueuePlayer` answers for ExoPlayer with another value | A `Proxy` whose `get` changes one property |

## Files

| File | New / Modified | What changes |
| :-- | :-- | :-- |
| `Fades.kt` | New | Pure: `FadeChoices` (out, in, on output change; off, off, on), the two lengths taken from `FALL_PER_SECOND`, the level at each moment from any starting level |
| `FadesSetting.kt` | New | The three choices in DataStore, as `CrossfadeSetting` |
| `Waiting.kt` | New | Pure: from an event (silence, sound, play, pause, headphones gone, card ejected) and the state, whether to hold, go on, stay paused or ask again |
| `PhoneSound.kt` | New | What Android says: sound or not, the outputs, a call, another app sounding; and its receivers |
| `SoundGate.kt` | New | Joins them: takes the orders, moves the level, holds and goes on, and writes the log |
| `QueuePlayer.kt` | Modified | Hands its orders to the gate; reports waiting and leaving; tells its listeners |
| `Crossfader.kt` | Modified | `level`, applied to every volume it sets; no crossfade starts while leaving |
| `PlaybackService.kt` | Modified | Builds and releases the gate; `playing` is read from `QueuePlayer`, no longer from ExoPlayer; `onTaskRemoved` keeps the service while waiting; the ejection ends the wait |
| `Spectrum.kt` | Modified | `FALL_PER_SECOND` is no longer private |
| `BlasterApplication.kt` | Modified | `fades`, and `Notice.NoSound` |
| `BlasterApp.kt` | Modified | The text of the notice, the route, and a pause when the mini player is swiped away |
| `Navigation.kt`, `SettingsScreen.kt` | Modified | The route, the row and the page |
| `res/values/strings.xml`, `res/values-es/strings.xml`, `res/drawable/ic_fades.xml` | Modified / New | The texts of the spec; the icon of the mockup |
| `FadesTest.kt`, `WaitingTest.kt`, `PlaybackSoundTest.kt` | New | See Tests |
| `PlaybackBench.kt` | Modified | Sets the volume of the simulated phone and announces it; connects and disconnects outputs |
| `docs/discovery.md`, specs `001`, `017`, `018`, `CLAUDE.md`, `docs/pending.md` | Modified | What the spec says changes there; the files and the state |

The Kotlin files are in `app/src/main/java/com/dientuki/blaster/`, and the tests in the same package of `app/src/test/`. Specs `002` and the mockup are already updated.

Spec `039` is being implemented in the same folder and also changes `BlasterApp.kt`: `040` starts once `039` is merged.

## Steps

1. `docs/discovery.md` and specs `001`, `017` and `018`, as the spec says. *Nothing to run.*
2. `Fades.kt`, `Spectrum.kt` and `FadesTest.kt`. *`bin/test`.*
3. `Waiting.kt` and `WaitingTest.kt`. *`bin/test`.*
4. `Crossfader.kt`: the level. The tests of specs `017` and `026` pass unchanged. *`bin/test`.*
5. `QueuePlayer.kt`: the reported state and its listeners, with nobody using it yet; `PlaybackService.kt` reads `playing` from it. *`bin/test`.*
6. `PhoneSound.kt`, and `PlaybackBench.kt` able to change the volume and the outputs. *`bin/test`.*
7. `SoundGate.kt` with the pause without sound, joined to the service: `onTaskRemoved`, the ejection, the notice and the mini player. `PlaybackSoundTest.kt`, first half. *`bin/test`.*
8. **On the phone, before the fades**: AC-1 to AC-3, the log of `PhoneSound` when the volume changes and headphones come and go, and one hour waiting. It
   proves what the simulation cannot. If Android does not announce something, stop and tell the user.
9. `FadesSetting.kt` and the fades in `SoundGate.kt`; `PlaybackSoundTest.kt`, second half. *`bin/test`.*
10. The texts, the icon, the row and the page. *`bin/lint`, and the phone beside the mockup.*
11. The whole pass of Verification. *Phone, the user and the emulator.*
12. `CLAUDE.md` and `docs/pending.md`.

## Skills

None. No dependency is added; Media3 was already searched (`VENDORED.md`).

## Surface Freeze

- **`MODIFY_AUDIO_SETTINGS`, `READ_PHONE_STATE`, `BLUETOOTH_CONNECT`**: reading the volume, whether there is a call and which kind of output is connected needs none of them. The name of the headphones would, and is not used.
- **A receiver in the manifest**: those of `PhoneSound` live only as long as the service.
- **`setSuitableOutputChecker`, or `@Suppress("RestrictedApi")`**: reserved to Media3.
- **A second notification, a wake lock or an alarm for the wait**: the media notification is enough.
- **A text for a wait that ends, or for the notification while waiting**: it is shown as a pause.
- **A switch for the pause without sound, or a slider for the fades**: out of scope by the user's decision.

## Data Model

None. The three choices are preferences, in the DataStore that Android's backup already takes.

## Risks

| Risk | How it fails | Mitigation |
| :-- | :-- | :-- |
| The level stays below 1 | Silent: the music plays low, or not at all, with everything else right | One owner of the volume; a test ends every chain of orders with the level at 1 |
| Something other than the gate starts the music | Silent: it plays with the volume at zero, or starts by itself | Only the gate calls `play` on ExoPlayer, except the crossfade; tests of REQ-5 and REQ-6 |
| The app believes the music plays while it waits | A second tap on play sends a pause and ends the wait | `QueuePlayer` tells its listeners; a test taps play twice through a real controller |
| Unplugging gives sound back before Android says the headphones are gone | Music through the speaker | The 250 ms, and the becoming-noisy notice, which comes first; AC-6 |
| Bluetooth takes a moment to bring its own volume | Silent: the music does not go on | After an output appears, the volume is read three times in 2 seconds, and no more (NFR-2) |
| The output is changed from Android's own picker, with nothing connected or disconnected | No fade in | Step 8 looks at what Android 11 announces; if nothing public does, it goes to the user as a limit |
| Android moves the sound before saying so | An instant at full volume before the fade in | Cannot be ruled out in the code; AC-12, by ear. If it is heard, tell the user |
| A mode silences the music without lowering its volume | Silent: Blaster goes on, unheard | Blaster can only see volume and mute; AC-4 shows what this phone does |
| Android ends Blaster during the wait | The queue comes back paused | The service stays in the foreground; one hour, then two days (AC-9) |
| Newer Android takes a service that does not sound out of the foreground | The wait ends sooner there | Seen on the emulator with Android 17, waiting more than 10 minutes. If it happens, tell the user |
| The sound comes back during a call | Music over the call | Asks once a second whether the call is over, only while there is one: Android 11 has no notice for it |
| A song ends during the 0.4 seconds of a fade out | The pause falls on the next song | Accepted: it is almost silent, and next in the queue |

The process killed: the last queue comes back paused, as in `018`. The SD card taken out while waiting ends the wait if the current song was on it. Rotation and themes do not touch the service.

## Tests

No fixture is loaded: the feature reads no tag.

- `FadesTest.kt` defends against a fade that ends low or jumps: the ends of both, one that starts halfway, the length of the fade out equal to that of a bar falling in `Peaks`, the fade in twice that, and the initial choices.
- `WaitingTest.kt` defends against music that starts by itself, or never comes back: every row of REQ-1 to REQ-7, above all that what the user paused never goes on.
- `PlaybackSoundTest.kt`, on the simulated players and a real controller, defends against the parts failing together:
  - volume to zero and back, with playing and paused music, and muted instead of zero;
  - play, next and choosing a song without sound, play tapped twice, and a pause that ends the wait;
  - headphones connected and disconnected while waiting; another app sounding; a call;
  - waiting is shown as a pause, the service stays in the foreground beyond 10 minutes and when the app is swiped away, and a key with Blaster closed waits too;
  - each fade with its length, the pause shown at once, play during a fade out, pause during a fade in, and pause during a crossfade, each ending at full level;
  - a loss of focus and unplugged headphones cut at once; next and the crossfade have no fade; with the three off, pause and play set no volume in between.

## Verification

```bash
bin/test
bin/lint
bin/build
bin/build --release
bin/install
```

**On Soundwave, over `adb`**, with `bin/logcat` open. The agent may change the volume; it leaves it as it was.

1. A song playing, the volume to zero and back: it pauses and goes on from the same place, within 1 second (AC-1). The same with the song paused: nothing (AC-2).
2. The volume at zero and play in Now playing and in the mini player: the notice of the mockup, the button showing play; the volume up: it starts (AC-3).
3. Waiting, `bin/adb shell am force-stop` of Soundwave, the volume up, the app opened: paused (AC-10).
4. Waiting, the app closed from recents: the notification stays; after one hour, the volume up: it goes on (AC-9, first part).
5. Settings beside the mockup in the theme in use; the three switches changed, force-stopped and opened (AC-15).
6. Pause and play from the app, the notification and the widget with the fades on and off: the log says 400 and 800 ms, or nothing (AC-11). Quick taps, also during a crossfade (AC-13). The two combinations of AC-18.
7. Waiting, with another app playing a video, the volume up (AC-7). Which app is agreed with the user first.
8. The merged release manifest has the same permissions as before (AC-17).

**By the user**: headphones and Bluetooth, connected and disconnected, playing and waiting (AC-5, AC-6, AC-12, AC-14); a call (AC-8); vibrate and silent (AC-4); two days (AC-9); and by ear, that
the fades sound smooth and nothing jumps (AC-11 to AC-13).

**On the emulator**, with Android 17: waiting for more than 10 minutes with the app closed, and going on. With Android 11, the page in both themes and in Spanish.

AC-16 is `bin/test`, with the tests of steps 2 to 9.
