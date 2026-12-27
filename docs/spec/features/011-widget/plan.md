---
title: Widget Fix and Customization — Implementation Plan
spec_version: 0.6.0
last_updated: 2026-12-27
status: Approved
---

# PLAN: Widget Fix and Customization (`plan.md`)

## Approach

The widget stays what it is: `PlayerWidget`, drawn by Glance from `BlasterApplication.nowPlaying`, with its receiver and its button
callback. What it draws is new, in four parts:

1. **The measures are pure Kotlin.** `WidgetLayout.kt` takes the size of the widget in dp and answers which layout it gets, where the
   cover goes, how big the buttons are and whether the text fits. Today those sums are spread over three composables.
2. **With a song, one picture fills the widget.** Glance on Android 11 cannot fade the edge of an image or blur one, so the cover, its
   fades, the ambilight and the round corners are painted on a single bitmap of the widget's shape, and only the text and the buttons are
   views over it. The ambilight reuses `blurred` of `Blur.kt`.
3. **With no song, everything comes from resources.** Background, plate and icons take their colours from `values/colors.xml` and
   `values-night/colors.xml`. The launcher reads them each time it draws, so the widget follows the theme with Blaster closed,
   which a bitmap or a colour chosen by the app would not.
4. **The text moves by an animation, not by `ellipsize="marquee"`.** Android runs that marquee only in a view that has the focus, and
   the phone's launcher keeps its widgets in a `LauncherAppWidgetHostView` (seen on 2026-12-27), which in Launcher3 blocks the focus of what is
   inside. A `layoutAnimation` needs no focus.

"Problem loading widget" (REQ-1) is looked into before anything is drawn again, since its cause is not known. On 2026-12-27 Soundwave's
widget at 4x1 was loaded and right after several installs, so it may not come back.

**Reused**: `coverBitmap` and `drawableBitmap` (`Covers.kt`), `blurred` (`Blur.kt`), `openAppIntent`, `connectController`, `PlayerAction` as it
is, and `refreshWidget` in `PlaybackService`.

**Rejected**:

- *`SizeMode.Responsive`*: a fixed set of sizes would leave the picture stretched or cut on the real one.
- *The cover and the ambilight as two images*: the fade between them would still need a mask.
- *Redrawing when the theme changes*, with `onConfigurationChanged`: it only works while Blaster is running.
- *A `MY_PACKAGE_REPLACED` receiver of our own*: Glance already brings one.
- *Making the marquee's view selected*: `RemoteViews` cannot call `setSelected`.

### The release build (BUG-5 and BUG-6, added on 2026-12-27)

R8 removes what nobody calls, and does not see a class created by its name. WorkManager creates `OverwritingInputMerger` that way, and Glance
`PlayerAction`. The rules that both libraries bring keep the class but not its constructor. A file of our own, `app/proguard-rules.pro`,
keeps the constructor with no arguments of every `InputMerger` and of every `ActionCallback`, and nothing else:

```
-keepclassmembers class * extends androidx.work.InputMerger { public <init>(); }
-keepclassmembers class * implements androidx.glance.appwidget.action.ActionCallback { public <init>(); }
```

They name the kind and not the class, so that a second button action is covered too. Among the classes that some rule keeps, the report of
2026-12-26 shows no other that lost a constructor with no arguments and that Blaster creates by its name.

No test on the JVM can see this: R8 does not run there. So the build looks for it. `check_release_code`, in `bin/lib.sh`, reads R8's `usage.txt`
and fails, naming the class, if it lists the constructor of either class, or the whole class, as removed, or if the file is missing. `bin/release` calls it before signing, so no
version can be published with this bug. `bin/build --release` runs R8 with no key, `:app:minifyReleaseWithR8`, and calls it too; `bin/build` alone stays
as fast as it is.

**Rejected**: turning R8 off, since the APK would grow from about 6 MB; raising WorkManager, a new dependency for one line;
`-keep` on all of Glance and WorkManager, which keeps what nobody uses.

## New Concepts

- **R8 and its rules**: the bundler's tree shaking, and the `sideEffects` list that tells it what not to drop.

- **`values-night/colors.xml`**: the same colour name with another value in the dark theme, like a CSS variable redefined under
  `prefers-color-scheme: dark`. Whoever draws, here the launcher, resolves it.
- **`BitmapShader` with `CLAMP`**: paints with a picture and, past its edge, repeats the last pixel for ever. It is how the edge of the
  cover becomes the ambilight. The app already uses it to round corners.
- **`PorterDuff.Mode.DST_IN`**: keeps what is drawn only where the next thing is opaque: `mask-image` with a gradient.
- **`layoutAnimation`**: an animation that a container runs on its children as it appears, declared in XML: a CSS `@keyframes` with
  `animation-iteration-count: infinite`.
- **`AndroidRemoteViews`** (already used): a piece of classic XML layout inside a Glance tree, like `dangerouslySetInnerHTML` in React.

## Files

In `app/src/main/` unless a path is given; Kotlin in `java/com/dientuki/blaster/`.

| File | New / Modified | What changes |
| :-- | :-- | :-- |
| `WidgetLayout.kt` | New | The layout of each size: pure Kotlin |
| `WidgetPicture.kt` | New | Paints the picture: cover, fades, ambilight, corners |
| `PlayerWidget.kt` | Modified | The new layouts; loses `SquareLayout`, `WideLayout`, `RowLayout`, `Cover`, `emptyCover` and `clipped` |
| `BlasterApplication.kt` | Modified | Updates the widget on starting, also with no last queue |
| `AndroidManifest.xml` | Modified | `android:label` of the widget's receiver |
| `res/values/strings.xml` | Modified | `widget_name`, `widget_song` |
| `res/values/colors.xml`, `res/values-night/colors.xml` | Modified, New | `widget_background`, `widget_plate`, `widget_content` |
| `res/drawable/widget_background_empty.xml`, `widget_plate.xml`, `widget_plate_round.xml`, `widget_plate_left.xml` | New | The background and the plate with no song |
| `res/drawable/ic_previous.xml`, `ic_next.xml` | Modified | Their stroke takes `widget_content`; everywhere else they are tinted, so nothing else changes |
| `res/drawable/widget_shade.xml` | Deleted | There is no shade |
| `res/layout/widget_title.xml` | Deleted | Replaced by the next two |
| `res/layout/widget_text.xml`, `widget_text_slow.xml`, `widget_text_slower.xml`, `widget_text_still.xml` | New | The text that moves, at three durations, and the one that fits |
| `res/anim/widget_text*.xml` | New | The animation and its `layoutAnimation`, for each duration |
| `app/src/test/java/com/dientuki/blaster/WidgetLayoutTest.kt` | New | The measures |
| `app/proguard-rules.pro` (path from the root) | New | BUG-5, BUG-6: the two rules, each under its locator, `# Spec 011, BUG-5` and `# Spec 011, BUG-6` |
| `app/build.gradle.kts` (path from the root) | Modified | The release build reads that file too |
| `bin/lib.sh`, `bin/build`, `bin/release` | Modified | `check_release_code`, and `bin/build --release` |
| `docs/discovery.md`, `docs/pending.md`, `docs/bugs.md`, `CLAUDE.md` | Modified | The widget as it is |

## Steps

1. Look into "Problem loading widget" with the code as it is. **Phone**, over `adb`
2. The moving text, alone, in today's 2x4 layout: it is the one piece not proven to work on this launcher. **Phone**, over `adb`
3. `WidgetLayout.kt` with its test. **`bin/test`**
4. `WidgetPicture.kt`. **`bin/build`**
5. The layouts with a song, in `PlayerWidget.kt`, and the name in the manifest. **`bin/build`, `bin/lint`**
6. The widget with no song, with its colours and drawables, and the update on starting. **`bin/build`, `bin/lint`**
7. The whole widget on the **phone**, over `adb`: every size, then its buttons.
8. What only the user can do: theme, restart. **Phone, by the user**
9. The documents.
10. BUG-5 and BUG-6: the check, seen to fail, and then the rules. **`bin/build --release`**
11. Blaster's widget. **Phone, by the user**, with the next version.

### What each step must not get wrong

**The failure to load (step 1).** With the widget in sight and a song in it: `bin/install` three times, a change of any string between two
of them so that the numbers of the resources move; then `pm clear com.dientuki.blaster.dev` and open the app. Each time, a screenshot after
5 and after 60 seconds, and the launcher's lines in `bin/logcat` (`AppWidgetHostView`, `RemoteViews`, `NotFoundException`). If an error is still
there after 60 seconds, its cause is found and fixed here, before going on. If it only flashes, or never shows, nothing is invented: what
was seen is written under "Bugs found" in the spec. Clearing the data takes the folder away: add it again through the app.

**The measures**, all in dp:

| | One row, 4+ columns | One row, 3 columns | One row, fewer | 2 columns, 2+ rows | 3+ columns, 2+ rows |
| :-- | :-- | :-- | :-- | :-- | :-- |
| When | height < 110, width ≥ 250 | height < 110, width 180 to 250 | height < 110, width < 180 | height ≥ 110, width < 180 | the rest |
| Cover | height, at the left | height, at the left | none | the shorter side, centered | 95% of the shorter side, centered |
| Its fade | right edge, from 62% to the end | the same | — | none | 12% of each side |
| Behind it | the right edge, stretched | the same | plain dark background | each edge, stretched | one blurred copy, stretched to the widget |
| Text | title 15sp bold, artist 12sp | none | none | "title - artist" 14sp bold | the same, 15sp |
| Buttons | up to 40 | up to 48, over what the cover leaves | up to 48 | up to 44 | up to 48, 20 apart from 250 wide, else 8 |

- The thresholds are today's constants. On this launcher the columns measure 123, 193, 262 and 332 dp, and the rows 104, 224 and 344.
- Buttons shrink to the width there is, never overlap and never leave the widget. A button narrower than 48 keeps 48 of height, so
  that it can be tapped.
- One row lower than 84 dp has no room for text over the buttons: it has the buttons alone beside the cover.
- Text and buttons sit 8 dp from the bottom edge, the text 4 dp over the buttons; in one row both are centered in the height.

**The picture.**

- The longest side of the cover is painted at 300 px (NFR-3) and the rest at the same scale, with no side over 800 px. `SizeMode.Exact`
  composes portrait and landscape, so two pictures travel: about 2 MB of the 15 that this phone allows (6 bytes per pixel of the screen).
- The ambilight is painted at 64 x 64 and stretched. The cover, shrunk, goes in the inner 34 x 34 where the layout puts it, and
  `CLAMP` fills the rest, the margin of 15 included. That margin is what three passes of radius 5 reach: with less, the edges come out
  see-through and dark, because `blurred` counts what is outside as empty.
- In one row the ambilight is dimmed with 30% of `#0B0E13` and saturated 1.8, as in the mockup. That is the ambilight of the dark theme, not a
  shade behind the text: spec `002` wants none.
- The corners of the picture are round, 24 dp. Android 11 does not round them (NFR-4).
- It is painted in `Dispatchers.Default`, once per song and size, and never when only play or pause changes. Until it is ready the widget keeps
  the one before: a first frame with no picture would flash.
- The song's cover comes from `nowPlaying`, not from a value read before `provideContent`: Glance keeps a session open some 45 seconds and
  does not run `provideGlance` again in that time.

**The text.**

- Whether it fits is measured with a `Paint` of the same size and weight, `scaledDensity` included. If it fits it is still and centered,
  or at the left in one row.
- If it does not, the view holds the text twice with a gap, and moves from 0 to −50% of its own width, linear, for ever: the end meets
  the start with no jump. It needs a negative right margin (`-4000dp`) to be measured whole inside its container.
- The duration depends on the length, so that it moves at about 30 dp per second: the nearest of 8, 16 and 30 seconds. `RemoteViews` cannot set a
  duration, hence a layout for each.
- Its spoken description is the text once.
- The artist, in one row, does not move: it ends in dots. The spec asks for movement in the title and in the "title - artist" line.
- Artists are joined with `detail_separator`, as everywhere.

**With no song.**

- The plate is where the cover would be. Its drawable is `widget_plate_left` in one row, `widget_plate_round` when its corners would leave the round corner
  of the widget, and `widget_plate` otherwise. `WidgetLayout` decides.
- The icon is `R.mipmap.ic_launcher`, 72 dp in one row, centered on the plate, and up to 96 dp in the others, centered in the space above
  the buttons.
- **The buttons carry no `ColorFilter`**: Glance turns it into a fixed colour. Play keeps its red circle and white triangle in both themes. All
  three at 38%, with no action.
- Going from a song to none must not reuse the views: a filter already set would stay. The content with no song hangs from one more `Box`, which makes
  Glance choose another layout.

**The tap.** Everything that is not a button opens the app: the picture is one view.

**On starting**, `BlasterApplication` updates the widget even when there is no last queue. Today it returns before.

## Skills

**None** to look for: the feature adds no dependency. `glance-appwidget-updates-and-memory`, already vendored, applies to steps 4 to 6.
It is overruled on `WindowManager` and on `FileProvider`: the size of the pictures is bounded here.

## Surface Freeze

- **`androidx.glance:glance-material3`**: a skill may suggest it for day and night colours. On Android 11 it resolves them in the app, which
  is what this plan avoids.
- **A shade or a shadow behind the text**: some covers read badly. The user accepted it.
- **A second widget**, or a configuration screen.
- **`previewImage`** in `player_widget_info.xml`: not asked for.
- **A permission or a receiver** for the theme, the restart or the update.
- **`targetCellWidth`**: Android 12 (Article IV).

## Data Model

**None.**

## Risks

| Risk | How it fails | Mitigation |
| :-- | :-- | :-- |
| The launcher does not run the `layoutAnimation` | Silent: the title is cut and still, as today | Step 2 proves it before the rest is built |
| The text jumps because its width changes with the song | The end does not meet the start | Glance inflates that layout again on each update; seen in step 7 with two long titles in a row |
| The picture goes over the memory cap | Silent: the widget keeps the previous song | 800 px at most per side, two pictures; `dumpsys appwidget` in step 7 |
| Edges of the ambilight dark or see-through | A dark frame around the widget | The margin of 15 |
| A light tint left on the icons with no song | Pale buttons on a light background | The extra `Box`; step 7 goes from a song to none in the light theme |
| The launcher does not draw again when the theme changes | The widget keeps the old theme | Resources are resolved when it draws; AC-6, by the user. If it fails, it is a bug to write down |
| The picture is painted late | Title of one song on the cover of another | Song and picture change together: the text drawn is that of the song the picture belongs to |
| `ic_previous` and `ic_next` change colour in the app | Wrong colour in the transport | They are always drawn with `Icon`, which tints; seen in the light and dark themes of the preview in Settings |
| Process killed in the background | The widget shows pause | Known, spec `002`: the next tap corrects it |
| R8 removes another constructor created by its name | Silent, and only in the release build | `check_release_code` knows the two of today; the release build has to be tried by the user (AC-9) |

A removed SD card, a revoked folder and a call are untouched: the widget only reads `nowPlaying`.

## Tests

`WidgetLayoutTest.kt`, plain JUnit, defends against a widget that is wrong only at a size nobody looked at:

- The sizes of AC-3 with the measures of this launcher, 5x1 and 3x1 too, each get the layout of the table.
- In every size from 110 x 40 to 400 x 400, in steps of 10: the cover is inside the widget and square, the buttons fit in the width, and the text
  and the buttons fit in the height.
- The plate is the round one exactly when a corner would show.

The pictures and the text have none: they are seen, not silent. No fixture is needed: no tag is read.

## Verification

```bash
bin/test
bin/lint
bin/build
bin/install
```

**The home screen.** On 2026-12-27 the user allowed, for this feature, over `adb`: going to the home screen, resizing Soundwave's widgets, and
using a new, empty page of it for them. Nothing else there is moved, resized or removed, and it ends as it was: what was added is taken away, and
a widget that was there gets its size back. Two widgets on that page are the user's from another player: never touched. That page scrolls, and the
gestures of the launcher depend on the page in view: take a screenshot before each one and find the widget's bounds with `uiautomator dump`.

Then, on Soundwave, with the phone in its light theme as the user has it:

1. A long title playing, the widget at 2x2, 4x1, 4x2, 5x2, 3x3 and 4x3, each beside the mockup (AC-3). Two screenshots two seconds apart: the
   title has moved (AC-8). A cover that is very light and a song with no cover. All dark, though the system is light (AC-15 of spec `002`).
2. Next, on the widget: song, title and cover change together, in the app too (AC-8 of `002`). Pause in the app: the widget shows play. Play on the
   widget: it sounds and the app shows pause (AC-13 of `002`).
3. Paused, swipe the app away: the widget keeps the song, and play sounds (AC-14 of `002`). The cover opens the app.
4. `bin/install` again with the widget in sight: it draws and its buttons work (AC-1).
5. The launcher's list of widgets: one of Soundwave's, named Player (AC-5).
6. Clear Soundwave's data: the app's icon and dimmed, inert buttons, light (AC-7). Add the folder again.
7. `bin/logcat` with no crash and no `exceeds maximum bitmap memory usage`.

BUG-5 and BUG-6: `bin/build --release` fails before the rules, naming both classes, and exits 0 with them. AC-9 is the user's, since Article XV keeps
agents away from Blaster on the phone: with the next version installed, place its widget, see it draw, and tap its three buttons.

By the user, in `docs/pending.md`: the dark theme with no song, with Soundwave closed (AC-6), and a restart (AC-2). AC-4 is the commands above.
