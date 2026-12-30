---
title: Widget Fix and Customization
spec_version: 0.6.1
created_at: 2026-12-24
last_updated: 2026-12-30
status: Approved
---

# SPEC: Widget Fix and Customization (`spec.md`)

## Context & Goal

The home widget of spec `002` failed on the phone on 2026-12-24, while spec `006` was being checked:
the launcher showed "Problem loading widget". The user also wants to change how the widget looks,
so both are handled here instead of holding up `006`.

What was seen that day, for whoever plans this: at 10:10:58 the launcher logged `Package name
com.dientuki.blaster not found` and `Resources$NotFoundException` while drawing the widget's views,
after the app had been reinstalled and its data cleared with the widget already on the home screen.
Blaster logged no crash, and Glance's work finished with success at 10:11:44. The cause is not
known, and neither is whether Room, added by `006`, has a part in it.

On 2026-12-27 the user redesigned it, on the mockup, after seeing on the phone that the one-row widget
made little of its height: on that launcher (5 x 5 cells) four columns by one row are about 262 x 104 dp,
and two by two about 123 x 224 dp.

That day Soundwave's widget, at 4x1 on that home screen, was loaded and showed the last song. The user does not remember what
failed and asked for all of it to be checked.

It delivers the home-screen widget of the "Scope" of `docs/discovery.md`.

## Requirements

What the widget shows and does is in spec `002`, REQ-24, NFR-3 and NFR-4 (Article XIV). The changes
decided here are written there first, and in the mockup.

### Functional Requirements

- [ ] **REQ-1 (Loads)**: The widget must draw after the app is installed, updated or has its data
      cleared, with the widget already on the home screen, and after the phone restarts.
- [ ] **REQ-2 (Name)**: The widget list must show one widget, named Player (spec `002`, REQ-24).
- [ ] **REQ-3 (Layouts)**: The widget must lay itself out for each size as it is resized, with the
      text, cover and ambilight of spec `002`, REQ-24.
- [ ] **REQ-4 (Theme)**: With no current song the widget must follow the system theme, and with one
      it stays dark (spec `002`, REQ-24), also when the
      theme changes with the widget already on the home screen. Replaces "keeps its dark colours",
      decided on 2026-12-24.

### Non-Functional & Operational Requirements

- [ ] **NFR-1 (Android 11)**: Everything must work on Android 11, with the limits of spec `002`,
      NFR-3 and NFR-4.

## Android Surface Delta

| What | Change | Article |
| :-- | :-- | :-- |
| Component | The widget receiver gets the label Player | VII |

## User-Facing Text

`widget_name` and `widget_song` (spec `002`, "User-Facing Text").

## Data Model Changes

None.

## Acceptance Criteria

- [x] **AC-1 (failure)**: Given the widget on the home screen, when the app is installed over itself,
      then the widget draws and its buttons work, with no "Problem loading widget".
- [x] **AC-2**: Given the widget on the home screen, when the phone restarts, then it draws.
      *Seen on the emulator with Android 11, 2026-12-30.*
- [x] **AC-3**: Given a song playing, when the widget is resized to 2x2, 4x1, 4x2, 5x2, 3x3 and 4x3
      (columns x rows), then each shows what spec `002`, REQ-24, describes for it.
- [x] **AC-5**: Given the widget list, when it is opened, then Blaster offers one widget, named Player.
- [x] **AC-6**: Given the widget on the home screen with no current song, when the system theme changes, then the widget
      changes with it.
      *Seen on the emulator with Android 11, 2026-12-30.*
- [x] **AC-7**: Given no current song, when the widget is looked at, then it shows the app's icon and
      dimmed buttons, as spec `002`, REQ-24, says.
- [x] **AC-8**: Given a song whose title does not fit, when the widget is at 4x1 and at 2x2, then the title, or the
      "title - artist" line, moves sideways without being touched.
- [x] **AC-9 (release build)**: Given Blaster, the release build, when its widget is placed on the home screen, then it draws
      instead of staying on the loading spinner, and previous, play and next work (BUG-5, BUG-6). Only the user can check it
      on the phone (Article XV).
- [x] **AC-4**: `bin/build`, `bin/test` and `bin/lint` exit 0.

## Out of Scope

- **Real covers.** 007 brings them to the widget.
- **The lock screen and the media notification.** Not part of the widget.

## Bugs found

- **BUG-1** — **Fixed, 2026-12-27**, every check of this spec and of the widget in spec `002` that `adb` can make held.
  **2026-12-25**: the user reports that the widget works badly and asked to skip its checks. What fails was not
  described and was not reproduced: no check of this spec was run on the phone in that pass. On 2026-12-27 the user did not remember
  it either: it is closed when every check of this spec and those of the widget in spec `002` hold.
- **BUG-2** — **Fixed, 2026-12-27**: the title moves by a `layoutAnimation`, seen at 4x1 and 2x2.
  **2026-12-27**: a title that does not fit cannot scroll. Read in the code and on the phone, not seen: `widget_title.xml` scrolls only
  with the focus, and the launcher keeps widgets in a view that does not give it to what is inside.

- **BUG-4** — **Fixed, 2026-12-27**: at two columns by one row (123 x 104dp, nearly square on that launcher) the widget had
  the buttons alone. The user expects the cover there; spec `002`, REQ-24, changed with it. Seen on the phone.

- **BUG-5** — **Fixed, 2026-12-30**: seen by the user on the phone in `v0.2.0-beta.5`, where the widget draws. **2026-12-27**: the user reports that Blaster's widget, once placed on the home screen, shows the
  loading spinner for ever, while Soundwave's works. It breaks REQ-1, only in the release build.
  - Cause, read in the reports of R8 for the release build of 2026-12-26 and in the libraries, not seen in the phone's log:
    `usage.txt` lists the constructor of `androidx.work.OverwritingInputMerger` among what R8 removed. WorkManager 2.7.1, which
    Glance brings, creates that class by its name before it runs a one-time work, and its own rule keeps the class but not its
    constructor. The work fails with "Could not create Input Merger", and the widget is drawn by that work. Soundwave does
    not go through R8.
  - Every check of this spec was made on Soundwave, so none could show it.
- **BUG-6** — **Fixed, 2026-12-30**: seen by the user on the phone in `v0.2.0-beta.5`, where the buttons work. **2026-12-27**: in the release build the widget's buttons would do nothing. Found with BUG-5, in the
  same report, and hidden by it: R8 also removed the constructor of `PlayerAction`, which Glance creates by its name on each
  tap. It breaks spec `002`, REQ-24.

BUG-5 and BUG-6 were closed once, in a release build, those two constructors were no longer in `usage.txt`, which `bin/release` checks, and the
user saw Blaster's widget draw and its buttons work (AC-9).

### Looked into on 2026-12-27 (T001)

With the widget on the home screen and a song in it, on Soundwave: three installs over itself, two of them with a string added so
that the numbers of the resources move, and a clearing of the data. No screenshot showed "Problem loading widget", after 5 or
after 60 seconds, and the launcher logged no error of `AppWidgetHostView` or `RemoteViews` and no `NotFoundException`. After an
install the widget showed the icon for some seconds, until the last queue was brought back; after the clearing it showed the
icon and stayed there. Nothing was changed for it.

On the same launcher the widget lands at 2 x 3 cells when added, not at the 2x2 that spec `002`, REQ-24, then asked for: see BUG-3.

- **BUG-3** — **Fixed, 2026-12-27**: added from the launcher's list, the widget took two columns and three rows: NFR-4 asked for
  110dp by 110dp and on this launcher a row is 104dp tall in portrait and less in landscape. The user chose 4x1; spec `002`,
  REQ-24 and NFR-4, changed with it. The widget list shows Player 4 x 1. Widgets already placed keep their size.

### Checked on 2026-12-27

On Soundwave over Wi-Fi, in the light theme: the six sizes of AC-3, the moving title, the buttons, the app swiped away, an
install over itself, the widget list, a clearing of the data, a very light cover and a song with no cover. After an install the
widget shows Android's loading spinner for 7 to 40 seconds, until Android runs the update of the replaced package and the last
queue is read. After a clearing of the data it keeps its old picture until something starts Blaster: a tap on it, or opening
the app. Android tells no app that its data was cleared.

