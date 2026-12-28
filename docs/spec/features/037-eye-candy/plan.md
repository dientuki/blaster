---
title: Eye Candy — Implementation Plan
spec_version: 0.1.0
last_updated: 2026-12-28
status: Approved
---

# PLAN: Eye Candy (`plan.md`)

## Approach

**One answer to "what may move", `effects`, in `BlasterApplication`.** Today each effect reads `batterySaver`. A pure function, `effectsOf(choices, saving)`,
joins the choices of the page with Android's battery saver and answers three things: `visualizer`, `comet` and `others` (the fade of the covers and the
title of the widget). `BlasterApplication` holds it as a `StateFlow<Effects>`, and every effect reads it in place of `batterySaver`, which only `effects` reads
from then on. Asking for the switch and the battery saver in each effect was rejected: four places to forget one of the two.

**The choices** are `EyeCandySetting`, kept in the `settings` DataStore as `CrossfadeSetting` does, with the failure to read or save handled as in `HomeChoice`.
Until they are read, everything is still: with eye candy off, nothing flashes on opening. That file is already in Android's backup (`031`): nothing to add.

**Visualizer.** It gets simpler. The bars already fall to nothing in pause, because `Peaks.step(null, …)` lowers them until `flat`. Turned off, it takes that
same road instead of leaving the canvas empty and making new `Peaks`; turned on, they rise from nothing by themselves. `SpectrumWatch` takes "the visualizer is on" instead of the
battery saver, so the analysis stops at once and the bars fall without it (NFR-3).

**Cover fade and widget.** `fadeMs` and `PlayerWidget` read `others`; `followBatterySaver` becomes `followEffects`, and updates the widget when `others` changes.

**Comet: the rules, in `Comet.kt`, pure Kotlin.** Three pieces, taken from `docs/mockup/shooting-star.html`:

- `CometColors`: the colours of the ambilight at a point, from the 24 x 24 picture `Ambilight` already makes of the cover, and the mix of several with the weights of
  `CoverPile` during a fade. The same picture and the same weights as the background, so they cannot disagree.
- `cometWay`: the way. The screen is cut into cells of 10 dp; the cheapest road from side to side is looked for, where a cell costs less the more the colour changes there.
  A wave of its own, with a random start, keeps it curved over a cover with straight borders or of one colour, and the last two ways cost more. Then it is smoothed.
- `CometPilot`: when one enters. It is told the time, whether the music plays, whether the comet is on, the song, and the seconds chosen, and answers how far the
  one that crosses has gone, or how long to wait. A crossing, once begun, always ends.

**Comet: the drawing, in `CometDrawing.kt`.** `Ambilight` takes an optional `Comet` and draws it over its own dimming, so it is under everything else, and with the same fade
of covers. The preview of the lock screen in Settings passes none, so it has none. `PlayerLayout` tells the `Comet` where the cover is and whether it is in landscape,
and draws the glow of the tip over the cover, clipped to it, at 30% or 75%. As the ambilight and the cover are far apart in the tree, both get the
`Comet` through a `CompositionLocal`, as `LocalCurrentSong` does. `MainActivity` and `LockScreenActivity` each have their own.

The tail is one small soft dot, made once, stamped about 60 times, smaller and fainter towards its end; in the dark theme it is added to what is under it, as the
ambilight does. A gradient made for each point, as the sketch does, was rejected: 200 new objects per frame. The way is worked out off the main thread, before the comet enters.

**No frames when there is nothing to draw.** The loop asks for frames only while a comet crosses. Between two it waits with `delay`; in pause, or off, it waits for a
change. It lives inside `repeatOnLifecycle(STARTED)`, as that of the visualizer. Coming back to the screen, one enters at once.

**Android's animations** are read from the setting itself, `Settings.Global.ANIMATOR_DURATION_SCALE`, when a comet is about to enter. `ValueAnimator.areAnimatorsEnabled()` was
rejected: Android's battery saver may turn animators off by itself, and the comet would then stop with Battery saver off, against REQ-9.

**The page** is `EyeCandyScreen`, beside `CrossfadeSettingsScreen`, with its same `SwitchRow`. `DurationRow` becomes `SecondsRow`, with its name and its range as arguments, and both pages use it.

**Reused**: `SpectrumWatch`, `Peaks`, `fadeMs`, `CoverPile`, `Ambilight`, `coverBitmap`, `SwitchRow`, `DurationRow`, `dimmedUnless`, `SettingsRow`, `Context.settings`, `crossfade_seconds`.

## New Concepts

| Concept | What it is | Closest equivalent |
| :-- | :-- | :-- |
| `combine` for a derived state | One `StateFlow` worked out from two others; the app has it, not yet for a rule everything reads | A selector over two stores |
| `BlendMode.Plus` with a tinted stamp | A white picture coloured as it is drawn, and added to what is under it | `globalCompositeOperation = 'lighter'` and `drawImage` |
| Reading state only while drawing | The position of the comet is read inside `drawBehind`, so a frame redraws and does not recompose | A canvas moved from `requestAnimationFrame` through a ref, with no `setState` |
| `boundsInWindow` shared between two composables | The cover tells the ambilight where it is | `getBoundingClientRect()` kept in a ref given by context |
| Dynamic programming (the way) | The cheapest road column by column, remembering where each came from | Not React: the same as "seam carving" in pictures |

## Files

Kotlin files are in `app/src/main/java/com/dientuki/blaster/`, tests in `app/src/test/java/com/dientuki/blaster/`.

| File | New / Modified | What changes |
| :-- | :-- | :-- |
| `EyeCandy.kt` | New | `EyeCandyChoices`, `Effects` and `effectsOf`, pure Kotlin; `EyeCandySetting`, kept in DataStore |
| `Comet.kt` | New | `CometColors`, `cometWay` and `CometPilot`, pure Kotlin |
| `CometDrawing.kt` | New | `Comet`, `LocalComet`, its loop, the tail and the tip |
| `BlasterApplication.kt` | Modified | `eyeCandy` and `effects`; `spectrumWatch` and the widget follow `effects` |
| `Spectrum.kt` | Modified | `SpectrumWatch` takes whether the visualizer is on |
| `Visualizer.kt` | Modified | Off, the bars fall as in pause |
| `CoverFade.kt` | Modified | `fadeMs` takes whether covers fade |
| `PlayerWidget.kt` | Modified | The title moves if `effects` says so |
| `Ambilight.kt` | Modified | Draws the comet it is given, with its own colours and weights |
| `PlayerLayout.kt` | Modified | Tells where the cover is, and draws the tip over it |
| `BlasterApp.kt`, `LockScreenActivity.kt` | Modified | Make the `Comet` and hand it down; `BlasterApp.kt` also opens the new page |
| `Navigation.kt` | Modified | `Route.EyeCandySettings` |
| `SettingsScreen.kt` | Modified | The row with its summary, `EyeCandyScreen`, `SecondsRow` |
| `app/src/main/res/drawable/ic_comet.xml` | New | The icon of the row, that of the mockup |
| `app/src/main/res/values/strings.xml`, `values-es/strings.xml` | Modified | The eleven resources of the spec |
| `EyeCandyTest.kt`, `CometTest.kt` | New | See Tests |
| `SpectrumTest.kt`, `CoverFadeTest.kt` | Modified | See Tests |
| `CLAUDE.md`, `docs/pending.md` | Modified | The new files, the current state, what is left to check |

Specs `002` and `032`, `docs/discovery.md` and the mockup already have the change.

Of the planned specs not built yet, `034` and `035` also touch `BlasterApplication.kt`, `BlasterApp.kt` and, `035`, `SettingsScreen.kt` and the strings, in other places. They are
not to be built at the same time as this one.

## Steps

1. `EyeCandy.kt`, `effects` in the application, and the visualizer, the fade and the widget reading it. With the choices as they start, the app behaves as today, but for the bars
   that fall. **Provable with `bin/test`.**
2. The page, its row, the route, the icon and the texts. Provable with `bin/build` and `bin/lint`.
3. `Comet.kt`: the colours, the way and the pilot. **Provable with `bin/test`.**
4. `CometDrawing.kt` and `Ambilight`: the comet on Now playing and on Blaster's lock screen. Provable with `bin/build` and `bin/lint`.
5. The cover: its place, the limit in portrait, the whole screen in landscape, and the tip seen through. Provable with `bin/build` and `bin/lint`.
6. The emulator with Android 11: AC-6, AC-7, AC-10, AC-12, and Blaster's lock screen in landscape for AC-13.
7. The phone: AC-1 to AC-5, AC-8, AC-9, AC-11, and Now playing in landscape for AC-13.
8. The documents.

2 needs 1. 3 needs nothing. 4 needs 1 and 3. 5 needs 4.

## Skills

None: no dependency is added. Of those vendored, `jetpack-compose-performance` applies to steps 4 and 5, and `glance-appwidget-updates-and-memory` to step 1.

## Surface Freeze

- **A sensor, or any movement of the cover.** Tried in the sketch and dropped.
- **Switches for the fade of the covers or the title of the widget**, or controls for the speed, the size or the glow of the comet: the values are those of `002`, REQ-75, and `037`, REQ-1.
- **`RuntimeShader` or any call above API 30** to draw the glow.
- **An animation library.** The loop of the visualizer is the model.
- **A text that says that the battery saver has turned the effects off.**
- **The comet in the preview of the lock screen, the mini player or the widget.**

## Data Model

None.

## Risks

| Risk | How it fails | Mitigation |
| :-- | :-- | :-- |
| An effect goes on reading `batterySaver` | Silent: it ignores Use eye candy | Only `effects` reads it; `grep -rn "batterySaver" app/src/main` names `BatterySaver.kt`, `BlasterApplication.kt` and nothing else |
| The analysis stays off after turning the visualizer on again | Silent: flat bars | `SpectrumTest` turns it on and off with a visualizer in sight |
| The loop never sleeps | Silent: battery spent with nothing moving | `CometPilot` answers how long to wait, with a test; on the phone, `dumpsys gfxinfo` counts no new frames in pause |
| The comet stutters, or makes the bars stutter | Seen only on the phone | One stamp made once, position read only while drawing, the way worked out off the main thread; `gfxinfo` with and without the comet |
| Android's battery saver turns animators off | The comet goes away with Battery saver off | The setting is read, not the animators; AC-7 on the emulator |
| A cover of one colour, or black | The way is straight, or the comet is not seen | The wave of its own and the brightening; a test with one colour and with black |
| The bounds of the cover are not known yet, or are those of before turning the phone | The comet climbs where it must not | No comet enters without them; turning the phone makes the screen again, and with it the `Comet` |
| The choices are not read | Silent: everything still for good | On a failure the ones at first are used, and it is logged, as in `HomeChoice` |
| The process ends in the background | The widget keeps the last title | As today (`032`, REQ-3) |

A call, the SD card out and a folder with no access pause the music or skip the song: for the comet they are a pause or a change of song.

## Tests

- `EyeCandyTest.kt` — defends against an effect that goes on when it was turned off, or never comes back. Every combination of the four switches and the battery saver; what the row says;
  with Robolectric, choices saved and read again, and the ones at first when nothing was saved.
- `CometTest.kt` — defends against a comet that climbs over the limit, repeats its way, goes straight, or never stops asking for frames. The way: from side to side, inside its limits in
  portrait, near the top and the bottom in landscape, curved, different twice in a row, and all of it again with one colour and with black. The colour: that of each cover at the ends of a fade and the mix
  half way. The pilot: 2 s and 8 s between two; pause and turning off let it finish and no other enters; going on, turning on and a change of song make one enter at once, but not
  over one that crosses.
- `SpectrumTest.kt` — the tests of the battery saver now turn the visualizer off and on: nothing is analysed and the sound comes out with the same bytes. One more: off, the bars reach
  nothing and stop asking for frames.
- `CoverFadeTest.kt` — the same cases, with the new argument.

No fixture is loaded: the feature reads no tag. The colours are small grids made in the test. The drawing is not tested on the JVM: it is seen.

## Verification

```bash
bin/test
bin/lint
bin/build
bin/install
```

These are AC-14 and AC-15.

**On the emulator with Android 11**, with songs with covers of several colours and one with none, through `bin/emulator adb`. The battery saver is `dumpsys battery unplug` and `settings put global
low_power 1`; the animations, `settings put global animator_duration_scale 0`.

1. A recording of Now playing while the battery saver is turned on with a comet crossing, and off again: the comet leaves, the bars fall and rise, no frame loses them at once, and the position goes on (AC-6).
2. Battery saver off in the page and on in Android: bars, comet, fade and the title of the widget go on (AC-7).
3. Use eye candy off with a comet crossing, next, and the widget with a long title; then on (AC-10).
4. Animations off: no comet, and the switch as it was (AC-12). Blaster's lock screen in landscape (AC-13).

**On the phone**, on Soundwave, with what Article XV allows:

1. Recordings of Now playing and of Blaster's lock screen, the latter only over USB: the way, the colours, the comet under the text, and the tip behind the cover (AC-1, AC-2). Both themes: the one the phone has; the other on the emulator.
2. The slider at 2 s and at 8 s, timed on the recording (AC-3). Next and pause with a comet crossing (AC-4, AC-5).
3. Visualizer off: no bars on Now playing, Blaster's lock screen and Tracks, and `bin/logcat` says "Spectrum: not analysing" (AC-8).
4. Choices changed, Soundwave force-stopped and opened: the page and its row (AC-9). A song with no cover from `music dev`, then one with a cover (AC-11).
5. The phone turned, and turned back (AC-13).
6. `dumpsys gfxinfo` in pause counts no new frames, and with the comet crossing few late ones (NFR-1, NFR-2).

By eye, for the user: that the comet looks as in the sketch, that text reads over it, and that the bars and the scroll do not suffer. Also Blaster's lock screen in landscape, with auto-rotate on, and the battery saver of the phone itself.
