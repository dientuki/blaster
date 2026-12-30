---
title: Navigable Interface — Tasks
last_updated: 2026-12-30
status: In Progress
---

# TASKS: Navigable Interface (`tasks.md`)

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

## Tasks

Kotlin files are in `app/src/main/java/com/dientuki/blaster/`. "The three checks" are `bin/build`,
`bin/test` and `bin/lint`, all exiting 0.

### Group 1 — the made-up library

- [x] **T001** `[app]` Write `Library.kt` (`Song`, `Album`, `Playlist`, `Folder` and `Library`, with
      no Android import) and `LibraryTest.kt`.
      *Done when:* `bin/test` passes `LibraryTest`, which covers an artist's albums including
      compilations, "Various artists" not being an artist, a song listed under each of its artists,
      the album and song counts, and accented names in alphabetical order. No fixture is loaded:
      this feature reads no tag.
- [x] **T002** `[app] [P]` Add the icons and the six covers of the mockup as vector drawables.
      *Done when:* `bin/build` and `bin/lint` exit 0, and every icon and cover in
      `docs/mockup/index.html` has its drawable.
- [x] **T003** `[app] [P]` Add to `strings.xml` the spec's strings and the `mock_` names, the latter
      not translatable. `clip_title` stays until T005.
      *Done when:* `bin/build` and `bin/lint` exit 0, and every row of the spec's User-Facing Text
      and every name of its Made-up Music has a resource.
- [x] **T004** `[app]` Write `MockMusic.kt`, `NowPlaying.kt` and `BlasterApplication.kt`, and declare
      the application class in the manifest. → T001, T002, T003
      *Done when:* the three checks pass, `MockMusic` holds the 8 albums and 15 songs of the spec,
      and `NowPlaying` starts at "Dark Lighthouse", paused, with its album as the queue.

### Group 2 — playback with a queue

- [x] **T005** `[app]` Write `QueuePlayer.kt` and `MediaConnection.kt`; give `PlaybackService` the
      queue, the session callback that turns a song id into the clip, and the published `NowPlaying`
      with its reset; move `MainActivity` to the shared connection; remove `clip_title`. → T004
      *Done when:* the three checks pass, and `clip_title` appears nowhere under `app/src`.

### Group 3 — the screens

- [x] **T006** `[app]` Write `Theme.kt` and `Components.kt`, and set the dark window theme. → T004
      *Done when:* the three checks pass, and every icon-only button takes its spoken description
      from a string of the spec.
- [x] **T007** `[app] [P]` Write `LibraryScreen.kt` (tabs, grid or list, albums of an artist or
      genre) and `AlbumScreen.kt`. → T006
      *Done when:* the three checks pass.
- [x] **T008** `[app] [P]` Write `NowPlayingScreen.kt` and `QueueScreen.kt`. → T005, T006
      *Done when:* the three checks pass.
- [x] **T009** `[app] [P]` Write `PlaylistsScreen.kt`, `FoldersScreen.kt` and `SettingsScreen.kt`.
      → T006
      *Done when:* the three checks pass.
- [x] **T010** `[app]` Write `Navigation.kt` and `BlasterApp.kt` (back stack, bottom bar, mini
      player), open it from `MainActivity`, and delete `PlayerScreen.kt`. → T005, T007, T008, T009
      *Done when:* the three checks pass, every screen is reachable from `BlasterApp`, and
      `PlayerScreen` appears nowhere under `app/src`.
- [ ] **T011** `[phone]` Install and check the app. → T010
      *Done when:* the user confirms, with no crash in `bin/logcat`:
      the start on Artists with "Dark Lighthouse" paused (AC-2); every screen beside the mockup, clear
      of the system bars (AC-3), also with the system in light theme (AC-15); going back twice to the
      same scroll position (AC-4); Marea Baja with four albums and "4 albums / 9 songs" (AC-5); the
      grid and list toggle (AC-6); playing "Pier 3" and its queue (AC-7); next showing "Southeaster"
      in the app and the notification (first part of AC-8); the inert controls (AC-9). Also, from
      001, playback going on after swiping the app away, and the notification leaving when it is
      swiped away while paused (NFR-8).

- [x] **T020** `[app]` Draw every Library view with one component, pin the letter headings and
      collapse the title bar and tabs on scroll (REQ-25, REQ-26). Added on 2026-12-24. → T010
      *Done when:* the three checks pass. T011 also covers AC-16 and AC-17.

- [x] **T021** `[app]` Show album and song counts on genres, and give a genre its own screen with
      Albums and Tracks tabs (REQ-27). Added on 2026-12-24. → T020
      *Done when:* the three checks pass. T011 also covers AC-18.

- [x] **T022** `[app]` Make "Orbits" a two-disc album and pin a heading per disc in the album detail
      (REQ-28). Added on 2026-12-24. → T021
      *Done when:* the three checks pass. T011 also covers AC-19.

- [x] **T023** `[app]` Add shuffle, the end-of-queue button, pull to refresh, the new Settings and
      History (REQ-20, REQ-29 to REQ-32). Added on 2026-12-24. → T022
      *Done when:* the three checks pass. T011 also covers AC-20 to AC-22.

### Group 4 — the lock screen

- [x] **T012** `[app]` Write `LockScreenNotifier.kt` and `LockScreenActivity.kt`, with the activity,
      `USE_FULL_SCREEN_INTENT` and `POST_NOTIFICATIONS` in the manifest, and call the notifier from
      `PlaybackService`. → T010
      *Done when:* the three checks pass, and the activity is not exported.
- [ ] **T013** `[phone]` Install and check the lock screen. → T011, T012
      *Done when:* the user confirms, with no crash in `bin/logcat`: the centered cover and the four
      working controls after locking and turning the screen on, twice in a row (AC-10); a normal
      unlock by swipe and by fingerprint (AC-11); a call that pauses the clip and can be answered
      (AC-12).

- [x] **T024** `[app]` Add the lock screen choice to Settings, send the cover to the system's card
      and spread the cover's colours behind Blaster's lock screen (REQ-33, REQ-34). Added on
      2026-12-24. → T023
      *Done when:* the three checks pass. T013 also covers AC-24 and AC-25.

### Group 5 — the widget

- [x] **T014** `[build]` Add `glance-appwidget` 1.2.0 to `gradle/libs.versions.toml` and
      `app/build.gradle.kts`. → T010
      *Done when:* `bin/build` exits 0, which proves that no network permission came with it, and the
      merged release manifest gained only `RECEIVE_BOOT_COMPLETED`.
- [x] **T015** `[app]` Write `PlayerWidget.kt` (widget, receiver, button callback), its
      `player_widget_info.xml` and rounded backgrounds, declare the receiver, and update the widget
      from `PlaybackService`. → T012, T014
      *Done when:* the three checks pass, and the merged release manifest holds only the permissions
      AC-1 allows (AC-1).
- [ ] **T016** `[phone]` Install, add the widget at 2x2 and check it. → T013, T015
      *Done when:* the user confirms, with no crash or security exception in `bin/logcat`: next
      changing the song in the widget too (rest of AC-8); play and pause agreeing between the widget
      and the app (AC-13); "Dark Lighthouse" paused after swiping the app away while paused, and play
      sounding from there (AC-14); the cover opening the app.

### Group 6 — docs

- [x] **T017** `[docs] [P]` Add Tracks, sorting and Settings to the scope in `docs/discovery.md`,
      and correct its notes on the widget's buttons; renumber `docs/spec/roadmap.md` around this
      feature and say what it leaves of the widget and lock screen entries; close the open points of
      `docs/mockup/README.md` that this feature settles. → T016
      *Done when:* none of the three contradicts `spec.md`.
- [x] **T018** `[docs] [P]` Update `CLAUDE.md`: layout, current state and the made-up music. → T016
      *Done when:* it describes only what exists, and says that `mock_` strings are temporary.
- [ ] **T019** `[docs]` Walk the acceptance criteria in `spec.md`, tick each box, set
      `status: Implemented` on `spec.md` and `plan.md` and `status: Done` here. → T017, T018
      *Done when:* every criterion seen holding is ticked, and any other says what it waits on.

### Group 7 — fast scroll

- [x] **T025** `[app]` The fast-scroll handle of REQ-50 on the Library grid, with the letter; orders by
      date wait for the sort options.
      *Done when:* `bin/test` (`initialAtFollowsHeadingsAndEntries`), `bin/lint` and `bin/build` exit 0.
- [x] **T026** `[phone]` Install and check the handle. → T025
      *Done when:* the user confirms AC-27 on Tracks, and that the handle works on Artists and Albums.

### Group 8 — song options

- [x] **T027** `[app]` The bottom sheet of REQ-51.
      *Done when:* `bin/lint` and `bin/build` exit 0.
- [x] **T028** `[app]` The Information screen of REQ-52, with the tag reader giving every tag.
      *Done when:* `bin/test` (`InfoRowsTest`, on `compilation.opus`), `bin/lint` and `bin/build` exit 0.
- [x] **T029** `[app]` Play next and Add to queue, shuffled or not, and the two icons of the sheet's
      header. → T027
      *Done when:* `bin/test` (`QueueOrderTest`), `bin/lint` and `bin/build` exit 0.
- [x] **T031** `[app]` Format and bitrate in the header of Information, and the other tags folded under
      Info for geeks (REQ-52). → T028
      Done when `bin/test` passes `InfoRowsTest` with `compilation.opus`.

- [x] **T032** `[app]` The album's bottom sheet and Information (REQ-53, REQ-54). → T029, T031
      Done when `bin/test` and `bin/lint` pass.

- [x] **T033** `[app]` Options buttons on albums and artists, the artist's sheet (REQ-55), and no
      Play in the sheet of an album's detail. → T032
      Done when `bin/test` and `bin/lint` pass.

- [ ] **T030** `[phone]` Install and check all of it. → T028, T029, T031, T032, T033
      *Done when:* the user confirms AC-28, AC-29 and AC-30.

- [x] **T034** `[app]` Blaster's lock screen follows the system theme (REQ-34, NFR-5): it no longer
      forces the dark one.
      *Done when:* `bin/test`, `bin/lint` and `bin/build` exit 0.
- [ ] **T035** `[phone]` The lock screen in the light and dark themes. → T034
      *Done when:* the user confirms its half of AC-15.

### Group 9 — the round play button

- [x] **T036** `[app]` The large play button stays round where its row has little height (BUG-2, REQ-72).
      *Done when:* `bin/build` exits 0.
- [x] **T037** `[phone]` Install (`bin/build`, `bin/install`) and look at the play button with the phone in landscape and
      in portrait, on Now playing and on Blaster's lock screen. → T036
      *Done when:* `bin/test` and `bin/lint` exit 0 (T036 ran neither), and the user confirms that the button is round on
      both screens in landscape and as before in portrait. Then BUG-2 is Fixed in `spec.md` and in `docs/bugs.md`.
      Confirmed by the user on 2026-12-29, who closed it without running `bin/test` and `bin/lint`.

### Group 10 — the heart on a cover

- [x] **T038** `[app]` The heart of an album whose songs are all in Favorites goes to the bottom right of its cover, red, in a circle of
      the colour of the app's background (REQ-56). The mockup says the same.
      *Done when:* `bin/build`, `bin/test` and `bin/lint` exit 0.
- [x] **T039** `[phone]` Mark an album as favorite and look at its cover in the grid, in the list and on its own screen, in the light and
      dark themes. → T038
      *Done when:* it is seen on the phone; `adb` can observe it. Seen on the emulator with Android 11 on 2026-12-30, and in the light theme on Soundwave the same day,
      also with the album selected (spec `046`). The dark theme on the phone is in `docs/pending.md`.

## Blocked

Anything stopped on rather than worked around. Empty is the normal state; a non-empty entry is a
decision waiting for the user.

| Task | What blocked it | Needs |
| :-- | :-- | :-- |

A permission, dependency, component or string that the spec does not list always lands here
(the plan's Surface Freeze): it is never added from inside a task.
