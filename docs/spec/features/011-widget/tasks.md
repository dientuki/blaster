---
title: Widget Fix and Customization — Tasks
last_updated: 2026-12-27
status: In Progress
---

# TASKS: Widget Fix and Customization (`tasks.md`)

## Legend

| Marker | Meaning |
| :-- | :-- |
| `[build]` | The build itself: `bin/`, the Docker image, Gradle files, `gradle/libs.versions.toml`. |
| `[app]` | Kotlin and resources under `app/`, with the tests that prove them. |
| `[phone]` | A check only the user can do on the phone: install, tap, look, listen. Claude prepares it (`bin/build`, `bin/install`) and states exactly what to check; the user reports the result. |
| `[docs]` | Prose only: `CLAUDE.md`, `docs/`, the feature's own files. |
| `[P]` | Independent of the other `[P]` tasks in the same group: may be done in any order. |
| `→ Tnnn` | Blocked by that task. |

Exactly one tag per task. A task is one coherent change that can be finished **and verified** on
its own; a task that cannot be checked off without also doing another is scoped wrong. An `[app]`
task owed a test under Article IX includes that test: the code and the test that proves it land
together.

## Before starting

T001 to T014 are on `master`. **The feature is not finished**: T015 to T017, in Group 6, fix BUG-5 and BUG-6, and are the only code left. T012 is
the user's and does not hold the merge. The old branch of this feature is already merged: start a new one from `master`.

## Tasks

Kotlin is in `app/src/main/java/com/dientuki/blaster/`, resources in `app/src/main/res/`. "What each step must not get wrong", in `plan.md`,
holds the measures and the details: read it before each task. Every phone check is on Soundwave, over `adb`, with what the user allowed on the
home screen ("Verification" in `plan.md`). No fixture is needed: the feature reads no tag.

### Group 1 — what is not known yet

- [x] **T001** `[phone]` Look into "Problem loading widget" with the code as it is: three installs over itself with the numbers of the resources
      moved, and a clearing of Soundwave's data, with a song in the widget (REQ-1).
      *Done when:* the screenshots after 5 and 60 seconds and the launcher's lines of the log are summed up under "Bugs found" in `spec.md`. An error
      still there after 60 seconds has its cause found and fixed; if none stays, nothing is changed. Any string changed for the test is put back.
- [x] **T002** `[app]` Write the text that moves, `widget_text*.xml` in `layout/` and `anim/`, and use it in today's 2x4 layout in place of
      `widget_title.xml`, which is deleted. With it, how to measure whether a text fits and which duration it gets (REQ-3). → T001
      *Done when:* `bin/build` and `bin/lint` exit 0.
- [x] **T003** `[phone]` See it move on this launcher, before anything else is built on it. → T002
      *Done when:* with a long title and the widget at 4x2, two screenshots two seconds apart show it in different places, and a short title is still.
      If it does not move after the attempts of `/implement-batch`, it goes to `Blocked`.

### Group 2 — the widget with a song

- [x] **T004** `[app]` Write `WidgetLayout.kt`, pure Kotlin, with the table of measures and the choice of plate, and `WidgetLayoutTest.kt`, with the header of
      Article IX (REQ-3). → T003
      *Done when:* `bin/test` passes the layout of each size of AC-3, 5x1 and 3x1; that in every size from 110 x 40 to 400 x 400 the cover, text and buttons fit;
      and the choice of plate.
- [x] **T005** `[app]` Write `WidgetPicture.kt`: the cover, its fades, the ambilight with `blurred` and the round corners, on one bitmap (REQ-3, NFR-1). → T004
      *Done when:* `bin/build` and `bin/lint` exit 0, and no side of the bitmap can go over 800 px.
- [x] **T006** `[app]` Draw the widget with a song in `PlayerWidget.kt` from T004 and T005, always dark, with `widget_song` in `strings.xml`. The old layouts and
      `widget_shade.xml` are deleted. The song's text and its picture change together (REQ-3, REQ-4). → T005
      *Done when:* `bin/build`, `bin/test` and `bin/lint` exit 0, and nothing refers to what was deleted.
- [x] **T007** `[app]` Name it: `widget_name` in `strings.xml` and as the `android:label` of the receiver in the manifest (REQ-2). → T006
      *Done when:* `bin/build` exits 0, and the manifest has no other change.

### Group 3 — the widget with no song

- [x] **T008** `[app]` Draw it from resources alone: the three colours in `values/` and `values-night/`, the background, the plates, the stroke of `ic_previous.xml` and
      `ic_next.xml`, the app's icon, and buttons with no action and no `ColorFilter`, all inside one more `Box` (REQ-4). → T007
      *Done when:* `bin/build` and `bin/lint` exit 0, and no colour of this state is written in Kotlin.
- [x] **T009** `[app]` Update the widget when `BlasterApplication` starts, also with no last queue (REQ-1). → T008
      *Done when:* `bin/build`, `bin/test` and `bin/lint` exit 0; the playback tests pass with no change.

### Group 4 — the phone

- [x] **T010** `[phone]` With a long title playing, the widget at 2x2, 4x1, 4x2, 5x2, 3x3 and 4x3. → T009
      1. Each beside the mockup and REQ-24 of spec `002` (AC-3), dark though the system is light.
      2. The title moves at 4x1 and at 2x2 (AC-8); two long titles in a row, with no jump where the text starts again.
      3. A very light cover, and a song with no cover.
      4. `bin/adb shell dumpsys appwidget` and `bin/logcat`: no picture rejected for its memory.

      *Done when:* each is seen in a screenshot.
- [x] **T011** `[phone]` The buttons and the life of the widget. → T010
      1. Next, on the widget, changes song, title and cover together, in the app too (spec `002`, AC-8).
      2. Pause in the app, play on the widget (spec `002`, AC-13).
      3. Paused and swiped away: it keeps the song, play sounds, the cover opens the app (spec `002`, AC-14).
      4. `bin/install` over itself with the widget in sight: it draws and its buttons work (AC-1).
      5. The launcher's list has one widget of Soundwave, named Player (AC-5).
      6. From a song to none, by clearing Soundwave's data: the icon and dimmed, inert buttons, light with no pale icon left (AC-7). Then the
         previous and next of the app itself are as before.

      *Done when:* each is seen, `bin/logcat` shows no crash, the folder is added again, and the home screen is as it was.
- [ ] **T012** `[phone]` Only the user can do it, so it goes to `docs/pending.md`: with no song and Soundwave closed, change the system theme (AC-6; spec `002`,
      AC-15); and restart the phone (AC-2). → T011
      *Done when:* the user confirms both.

### Group 5 — closing

- [x] **T013** `[docs]` Bring `CLAUDE.md` (layout, current state), the "Home widget" of `docs/discovery.md`, `docs/pending.md` and `docs/bugs.md` in line with
      the widget as it is. → T011
      *Done when:* none describes the old layouts, BUG-2 is Fixed if AC-8 was seen, and BUG-1 is Fixed only if everything of T010 and T011 held.
- [x] **T014** `[docs]` Run `bin/build`, `bin/test` and `bin/lint` (AC-4). Walk the acceptance criteria of `spec.md`, and AC-8, AC-13 and AC-14 of spec `002`, and
      tick each one seen holding. With all of this spec's ticked, set `status: Implemented` on `spec.md` and `plan.md` and `status: Done` here. → T012, T013
      *Done when:* every box is ticked, or what is left is in `docs/pending.md` and the spec stays `Approved`.

### Group 6 — the release build (BUG-5, BUG-6)

"The release build", in `plan.md`, has the rules and the reasons. No key is needed, and the release app on the phone is never touched.

- [x] **T015** `[build]` Write `check_release_code` in `bin/lib.sh`, `bin/build --release`, which runs `:app:minifyReleaseWithR8` and calls it, and call it from
      `bin/release` before signing.
      *Done when:* with no rule written yet, `bin/build --release` fails and names `OverwritingInputMerger` and `PlayerAction`; `bin/build` alone exits 0
      without running R8.
- [x] **T016** `[build]` Write `app/proguard-rules.pro` with the two rules, and name it in the `release` type of `app/build.gradle.kts` (BUG-5, BUG-6). → T015
      *Done when:* `bin/build --release` exits 0, `usage.txt` no longer lists those two constructors, and `bin/build`, `bin/test` and `bin/lint` exit 0.
- [ ] **T017** `[docs]` In `docs/pending.md`, leave AC-9 for the user, with the next version: place Blaster's widget, see it draw, and tap previous, play and next.
      In `docs/bugs.md` and `spec.md`, say that both are fixed in the code and wait for AC-9. In `CLAUDE.md`, add `bin/build --release` to the wrappers,
      `app/proguard-rules.pro` to the layout, and the current state. The spec stays `Approved`. → T016
      *Done when:* the four agree, and none says that the user saw it work.

## Blocked

Anything stopped on rather than worked around. Empty is the normal state; a non-empty entry is a
decision waiting for the user.

| Task | What blocked it | Needs |
| :-- | :-- | :-- |

A permission, dependency, component or string that the spec does not list always lands here
(the plan's Surface Freeze): it is never added from inside a task.
