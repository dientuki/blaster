---
title: Battery Saver — Implementation Plan
spec_version: 0.1.0
last_updated: 2026-12-27
status: Approved
---

# PLAN: Battery Saver (`plan.md`)

## Approach

**One state, `batterySaver`, in `BlasterApplication`**: a `StateFlow<Boolean>` fed by Android's notice that the battery saver changed
(`ACTION_POWER_SAVE_MODE_CHANGED`), and starting from what Android says when the process starts. It is written in a new file,
`BatterySaver.kt`. The three effects read it; none asks Android by itself. Looking at `isPowerSaveMode` where each effect
is drawn was rejected: it does not tell when it changes, and REQ-2 wants it at once.

**Visualizer.** `SpectrumWatch` already decides whether the sound is analysed, from how many visualizers are in sight. It
also takes the state of the battery saver: with it on, nobody is counted, so `watched` is `false` and
`SpectrumProcessor` lets the sound through as it does today with no visualizer. That is NFR-1, in a class that `bin/test` reaches. The log line "Spectrum: not
analysing" comes from the same place. `Visualizer` draws an empty space of the same size and stops its loop of frames.

**Cover fade.** `fadeMs` takes one more argument and answers 0 with the battery saver on. `rememberFadingPile` reads the state when a fade
starts, not as a reason to start it again: a fade under way finishes (REQ-2). The cover, halo and background all go through that function.

**Widget.** `MovingText` takes whether it may move. If not, a title that does not fit uses the two layouts of those that do, which gain
`android:ellipsize="end"`. `PlayerWidget` collects the state while it is being drawn, and the application asks for an update when it changes,
beside the one for a change of language.

**Shuffle.** `rememberAlbumOptions` takes a `shuffle` that may be `null`, as `play` already may. It is `shuffleAlbum` of `BlasterApp.kt`,
the same that the album's screen gets, handed down to Home, Library, a genre and an artist's albums. Not the `shuffle` those screens already have: that one marks the
queue as an ordinary one, and the queue of an album is an album's (`017`, REQ-6). The option itself is the same as in an artist's sheet: the two become one, `ShuffleOption`.

**Reused**: `SpectrumWatch`, `fadeMs`, `MovingText` and its layouts, `followLanguage` as the model, `shuffleAlbum`, `action_shuffle`, `ic_shuffle`.

## New Concepts

| Concept | What it is | Closest equivalent |
| :-- | :-- | :-- |
| `PowerManager.isPowerSaveMode` and its broadcast | Android's battery saver, and the notice that it changed | `matchMedia('(prefers-reduced-motion)')` and its `change` event |
| `callbackFlow` | Turns a listener into a `Flow`, and removes it when nobody listens | An `Observable` made from `addEventListener`, with its cleanup |

## Files

Kotlin files are in `app/src/main/java/com/dientuki/blaster/`, tests in `app/src/test/java/com/dientuki/blaster/`.

| File | New / Modified | What changes |
| :-- | :-- | :-- |
| `BatterySaver.kt` | New | The state, from Android |
| `BlasterApplication.kt` | Modified | Holds it, hands it to `spectrumWatch`, updates the widget when it changes |
| `Spectrum.kt` | Modified | `SpectrumWatch` counts nobody with the battery saver on |
| `Visualizer.kt` | Modified | An empty space of the same size with it on |
| `CoverFade.kt` | Modified | `fadeMs` answers 0 with it on |
| `PlayerWidget.kt`, `WidgetText.kt` | Modified | The title stays still with it on |
| `res/layout/widget_text_still.xml`, `widget_text_still_start.xml` | Modified | `android:ellipsize="end"` |
| `CollectionOptions.kt` | Modified | Shuffle in an album's options; `ShuffleOption` |
| `BlasterApp.kt`, `HomeScreen.kt`, `LibraryScreen.kt` | Modified | Hand `shuffleAlbum` down |
| `SpectrumTest.kt`, `CoverFadeTest.kt`, `BatterySaverTest.kt` | Modified, modified, new | See Tests |
| `CLAUDE.md`, `docs/pending.md` | Modified | The new file, the current state, what is left to check |

Spec `002` and the mockup already have both changes.

## Steps

1. `BatterySaver.kt` and its place in the application. **Provable with `bin/test`.**
2. The visualizer. **Provable with `bin/test`** (AC-9).
3. The cover fade. **Provable with `bin/test`.**
4. The widget. Provable with `bin/build` and `bin/lint`.
5. Shuffle. Provable with `bin/build` and `bin/lint`.
6. The emulator with Android 11: AC-1 to AC-6.
7. The phone: AC-7 and AC-8.
8. The documents.

2, 3 and 4 need 1. 5 needs nothing.

Step 6 uses `bin/emulator`, from spec `031`. **It is not a condition**: if that spec was left out or blocked, the code is
done the same, and AC-1 to AC-6 go to `docs/pending.md` for the user, who can turn the battery saver on.

## Skills

None: no dependency is added. Of those vendored, `glance-appwidget-updates-and-memory` applies to step 4.

## Surface Freeze

- **A switch in Settings, or any text that says that the effects are off.**
- **Reading the battery level.**
- **Turning off the crossfade, the halo or the colours of the background.**
- **Shuffle in the options opened from the album's screen, or in those of a mix.**
- **A receiver in the manifest**: Android does not deliver this notice to a closed app, and REQ-3 does not ask for it.

## Data Model

None.

## Risks

| Risk | How it fails | Mitigation |
| :-- | :-- | :-- |
| The maker's own battery saver does not tell Android's | Silent: the effects go on | The user turns it on and `bin/adb shell settings get global low_power` must say 1; if it does not, it is reported and not worked around |
| The analysis stays off after turning it off | Silent: flat bars | A test turns it on and off with a visualizer in sight |
| The notice comes between reading the state and listening | Silent: the wrong state until the next change | The state is read again once the listener is in place |
| Shuffle of an album made an ordinary queue | Silent: the volume and the crossfade of an album do not apply when shuffle is turned off | `shuffleAlbum`, as said in Approach |
| The widget keeps the old title | It moves until its next update | The application updates it; with the process ended the spec accepts it |
| The bars' space collapses | The controls of Now playing jump | The empty space takes the same `modifier`; AC-1 |

## Tests

- `SpectrumTest.kt`: with a visualizer in sight and the battery saver on, nothing is analysed and the sound comes out with the same bytes; turned
  off, the analysis starts without the visualizer leaving; the log's callback fires once for each change (AC-9).
- `CoverFadeTest.kt`: with it on a fade takes 0, also during a crossfade; with it off, what it takes today.
- `BatterySaverTest.kt`, with Robolectric: defends against effects that go on, or that never come back, because nobody heard the
  change. The state starts as Android says and follows the notice both ways.

No fixture is loaded: the feature reads no tag. The widget and the sheet are not tested on the JVM: they are drawn.

## Verification

```bash
bin/test
bin/lint
bin/build
```

**On the emulator with Android 11**, with a folder that holds songs with different covers, the crossfade off and the widget added. The battery saver is
`dumpsys battery unplug` and then `settings put global low_power 1`; 0 turns it off.

1. A song on Now playing: the bars go away and come back, nothing else moves from its place, and the position goes on (AC-1). Two screenshots compared.
2. With it on, Tracks and Blaster's lock screen have no bars, and the log says "Spectrum: not analysing" (AC-2).
3. With it on, next: in a screen recording no frame mixes two covers, in Now playing and in the mini player (AC-3).
4. The widget with a long title: two screenshots a second apart are the same with it on, and differ with it off (AC-4).
5. End the process with `am kill` once in the background, turn it on, and play from the widget: it plays and the title is still (AC-5).
6. Crossfade on, battery saver on: as a song ends, `dumpsys media.audio_flinger` shows two tracks sounding (AC-6).

**On the phone**, on Soundwave:

1. An album's options in Random, Recently added, Albums, a genre and an artist: Shuffle is under Play and plays it shuffled. From the album's
   screen it is not there (AC-7).
2. An album with a song deleted from `music dev`, a file put there for this: Shuffle plays only the others, with no notice (AC-8).

By eye, for the user: the battery saver of the phone itself, on and off, on Now playing.
