---
title: Eye Candy — Implementation Plan
spec_version: 0.2.0
last_updated: 2026-12-28
status: Approved
---

# PLAN: Eye Candy (`plan.md`)

## Approach

Built once on 2026-12-28 with the way of version 0.1.0, from side to side. That day the user changed REQ-2, and this plan with it: what is left to do is under
"The new way", at the end of Steps. The rest is built and stays.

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
- `cometWay`: the way, decided by the colours (REQ-2). At a point, the direction in which the colours change most, and how much, come from comparing
  the points around it. From 60 points at random, a way is walked forwards and backwards in steps of 6 dp, turning little by little towards that direction, until it leaves the screen,
  reaches the limit behind the cover, or, backwards only, comes to where the colour no longer changes. That gives the end that is inside. Of the 60, one is chosen by its marks: how much
  colour it goes through, how far it is from the last two and, in landscape, how much of the width it covers. One that is hardly seen, because it is short, behind the cover or
  within 24 dp of an edge, or that turns back on itself, is left out. Every second comet takes its way backwards.
  - *Straight or curved.* If at least 70% of the change over the screen is across or down, as with four squares, the cover is orderly: a straight line that goes
    along the change is preferred to any curve. In other covers every way turns with the colours. With hardly any change at all, a straight line in a direction at random.
  - *Its ends.* `CometWay` says which of its ends are inside, and how lit the comet is at each point: it fades over the 70 dp next to them.
  - *Its cost.* The sketch takes 40 to 170 ms for each way on a computer, as it compares colours again at every step. Here the change is worked out once for each cover, on a grid
    of 48 x 48, and read from it. What is kept is the squares and the product of the differences, never the angle: angles cannot be averaged.
  - *Rejected.* Only bending more the road from side to side: it cannot go from inside to an edge. Following the line where two colours meet: the comet would hardly change colour, and
    the user chose going through them.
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
| Structure tensor (the way) | From the differences of colour around a point, the direction in which it changes most and how clear that direction is | Not React: what an edge detector does, as in `ctx.getImageData` filters |
| Following a field (the way) | At each step, look at the direction there, turn a little and go on | The "flow field" lines of p5.js sketches |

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

### The new way

Steps 1 to 8 are done. For version 0.2.0 of the spec:

9. `Comet.kt`: the change of colour over the screen, and the new `cometWay`, `CometRoom` (it takes the place of the cover, and loses `turns`) and `CometWay` (its ends and how lit it is).
   The old road by columns goes. The numbers of the sketch are the start, but its picture is finer than the 24 x 24 one of the app: they are set again with the tests. **Provable with `bin/test`.**
10. `CometDrawing.kt`: the room with the cover, and tail and tip dimmed at the ends that are inside, over the cover too. If no way fits, none enters and it is tried again after the
    rest, as when Android's animations are off. Provable with `bin/build` and `bin/lint`.
11. The emulator and the phone: AC-1, AC-2, AC-13 and AC-16, with test covers of four squares, of one colour and of many colours, and NFR-2 again.
12. The documents.

`Comet.kt`, `CometDrawing.kt`, `CometTest.kt`, `CLAUDE.md` and `docs/pending.md` are the only files that change. The pilot, the colours, the page, the visualizer and the widget do not.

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
| A cover of one colour, or black | There is no direction to follow, or the comet is not seen | A direction at random and the brightening; a test with one colour and with black |
| Noise in an almost plain cover is taken for a change of colour | The comet trembles, or curves for no reason | Below a least change the cover counts as plain; a test with one colour and a little noise |
| A way takes long to work out on the phone | A late comet after a change of song, or bars that stutter | The change is worked out once for each cover, off the main thread; the time is logged and looked at on the phone, with 100 ms as the most |
| No way fits | Silent: no comet for that cover | A test asks for ways over covers of every kind and none may come back empty |
| The colours change only from top to bottom, in landscape | Brief comets | Accepted by REQ-2: with 48 covers of the user, 9% of the ways in the sketch, nearly all from 4 covers |
| The bounds of the cover are not known yet, or are those of before turning the phone | The comet climbs where it must not | No comet enters without them; turning the phone makes the screen again, and with it the `Comet` |
| The choices are not read | Silent: everything still for good | On a failure the ones at first are used, and it is logged, as in `HomeChoice` |
| The process ends in the background | The widget keeps the last title | As today (`032`, REQ-3) |

A call, the SD card out and a folder with no access pause the music or skip the song: for the comet they are a pause or a change of song.

## Tests

- `EyeCandyTest.kt` — defends against an effect that goes on when it was turned off, or never comes back. Every combination of the four switches and the battery saver; what the row says;
  with Robolectric, choices saved and read again, and the ones at first when nothing was saved.
- `CometTest.kt` — defends against a comet that climbs over the limit, repeats its way, does not follow the colours, or never stops asking for frames. The way, in portrait and in landscape: straight, across
  or down, with four squares; curved with colours in many directions; straight with one colour, with black and with one colour and a little noise; one end inside with the colour that
  no longer changes, and lit from nothing there; the next one the other way round; never above its limit in portrait; most of the width in landscape; never along an edge; different twice in
  a row; and never none. The colour: that of each cover at the ends of a fade and the mix half way. The pilot: 2 s and 8 s between two; pause and turning off let it finish and no other enters; going
  on, turning on and a change of song make one enter at once, but not over one that crosses. The tests of the old way (`itGoesFromOneSideToTheOtherWithinItsLimits`,
  `inLandscapeItReachesNearTheTopAndTheBottom`, `itIsNeverStraightAndNeverTwiceTheSame`) are replaced: they ask for what REQ-2 no longer says.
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

For the new way, on both: recordings of about ten comets with each test cover, in portrait and in landscape: straight with four squares, curved with many colours, from inside and
towards inside, with no end that appears or vanishes at once, never above the limit (AC-1, AC-2, AC-13, AC-16); and `gfxinfo` with the comet crossing, against the numbers of the first round (NFR-2).

By eye, for the user: that the comet looks as in the sketch, that text reads over it, and that the bars and the scroll do not suffer. Also Blaster's lock screen in landscape, with auto-rotate on, and the battery saver of the phone itself.
