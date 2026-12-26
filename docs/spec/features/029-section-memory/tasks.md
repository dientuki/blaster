---
title: Section Memory and Playing in Place — Tasks
last_updated: 2026-12-26
status: In Progress
---

# TASKS: Section Memory and Playing in Place (`tasks.md`)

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

The code is in `app/src/main/java/com/dientuki/blaster/`, the tests in `app/src/test/java/com/dientuki/blaster/`. No
fixture is needed: the feature reads no tag. No task is `[build]`: neither the image, nor Gradle, nor a dependency
changes. No two `[app]` tasks are `[P]`: nearly all touch `BlasterApp.kt`.

### Group 1 — the rules, on the JVM

- [x] **T001** `[app]` In `Navigation.kt`, write `Places` and its saver beside `BackStack`, which stays until T002: one
      path per section, `over` for Now playing and what is opened from it, and the functions to open a screen, go to a
      section and go back (REQ-1, REQ-2; `002`, REQ-1, REQ-3, REQ-65). With `PlacesTest.kt` and its header.
      *Done when:* `bin/test` passes `PlacesTest` for every case under "Tests" in `plan.md`, and for an album and its
      artist both gone: going back from each lands on the first screen of Library (AC-16).

### Group 2 — joined to the app

- [x] **T002** `[app]` In `BlasterApp.kt`, hold `Places` in place of `BackStack`: the bar goes to a section, the
      highlighted button is the current section or none, back follows `Places`, and one function drops the saved state of
      the screens that are gone. `BackStack`, `Route.section` and `sectionRoute` go away (REQ-1 to REQ-3, NFR-1). → T001
      *Done when:* `bin/build`, `bin/test` and `bin/lint` exit 0, and `grep -rnE "BackStack|sectionRoute" app/src`
      returns nothing.
- [x] **T003** `[app]` Make back on the first screen of Home send the app to the background with `moveTaskToBack`, in
      `BlasterApp.kt` (REQ-4). → T002
      *Done when:* `bin/build` and `bin/lint` exit 0; with the app on Home, after the back gesture
      `bin/adb shell dumpsys activity activities` still lists its `MainActivity`.
- [x] **T004** `[app]` Write in `MainActivity.kt` the intent that opens the app as the launcher does, and use it in
      `PlaybackService.kt` and `PlayerWidget.kt`, so that neither puts a second screen over the first (REQ-4). The manifest
      is not touched. → T003
      *Done when:* `bin/build` and `bin/lint` exit 0, and
      `grep -rnE "MainActivity::class|<MainActivity>" app/src/main` finds only that intent. That one screen is
      open is seen in T008.
- [x] **T005** `[app]` In `BlasterApp.kt`, draw Library and the list of playlists only once their data has been read, so a
      restored list is not measured empty (NFR-4). → T004
      *Done when:* `bin/build` and `bin/lint` exit 0. That the scroll comes back is seen in T008.
- [x] **T006** `[app]` In `BlasterApp.kt`, make `playFrom` and `rememberRadio` start the music without opening Now playing
      (REQ-5; `002`, REQ-66). → T005
      *Done when:* `bin/build`, `bin/test` and `bin/lint` exit 0, and `Route.NowPlaying` is opened only by the mini
      player.
- [x] **T007** `[app]` Let the mini player be swiped away to either side while paused: in `BlasterApplication.kt`, the flag
      that ends its minute early, within `miniPlayerVisible`; in `BlasterApp.kt`, the gesture around `MiniPlayer`
      (REQ-6; `002`, REQ-4). → T006
      *Done when:* `bin/build`, `bin/test` and `bin/lint` exit 0. The gesture is seen in T009.

### Group 3 — on the phone, one install

- [ ] **T008** `[phone]` Install with `bin/install` and check the places, with `bin/logcat` running. → T007
      1. Library, an artist, an album, scrolled. Go to Settings, Home, Playlists and Now playing, tapping Library after
         each: the album is there, scrolled. Back three times: the artist, Artists where it was, Home (AC-1, AC-2).
         Returning shows no stall (NFR-5).
      2. A playlist, scrolled; Library; Playlists: the same place. The same with Favorites (AC-3). Albums, scrolled; Home;
         Library: the same place (AC-4).
      3. In an album in Library, tap Library: nothing changes. The same with an album opened from Home, a playlist, and
         Folders in Settings, each with its own button (AC-5).
      4. With an artist open in Library, open an album from Home, and another with Go to album from a playlist: Home, and then
         Playlists, stay highlighted, and Library shows the artist (AC-6). Go to album from Now playing: no button is
         highlighted, back returns to Now playing, and Library shows the artist (AC-7).
      5. Folders, Library, Settings: the first screen of Settings (AC-8).
      6. With an album open in Library: lock and unlock, use another app, turn the phone: it is still there. Close from recents
         and open: Home, and Library on Artists (AC-9).
      7. A playlist, scrolled; Home; the back gesture; open Blaster; Playlists: Home first, then the playlist at the same
         place (AC-10).
      8. Opened from the launcher, with an album in view and music playing, go to the phone's home and open Blaster from the
         notification, and again from the widget: the album is there. Claude checks with
         `bin/adb shell dumpsys activity activities` that there is one `MainActivity`.
      9. With the music stopped and a list scrolled, go to the phone's home; Claude runs
         `bin/adb shell am kill com.dientuki.blaster.dev`; open from recents: same screen and scroll. With Tracks, the list of
         playlists, a playlist and Favorites (NFR-4).
      10. With an album open in Library, start Rescan library in Settings, and tap Library when it ends: the album is there
          (NFR-3).
      *Done when:* the user confirms each check.
- [ ] **T009** `[phone]` On the same install, check that playing stays in place, and the swipe of the mini player. → T007
      1. In an album, a playlist and Favorites: Play, then shuffle. Music sounds, the mini player shows the song and the screen
         stays. Tap the mini player: Now playing; back returns to that screen (AC-13).
      2. Tracks, scrolled: tap a song; it plays and the list does not move. The same with a song of an album, a playlist,
         History and Recently played, a mix, Play and Shuffle in an artist's sheet, and a radio (AC-14).
      3. Claude puts on the phone a test copy of an album with its first song damaged, in a library folder, and it is
         scanned. Play on that album: the notice shows over it, the next song sounds and the screen stays (AC-15). Claude
         then removes only the files it put there (Article II).
      4. Pause a song halfway and swipe the mini player to the left: it goes, and the screen takes its space. Play from the
         widget: the same song goes on from where it was, and the mini player is back, whole. The same to the right (AC-17).
      5. With music playing, swipe it: it does not move. Paused, swipe it a little and let go: it returns to its place, and its
         buttons and a tap on it work (AC-18).
      *Done when:* the user confirms each check.
- [ ] **T010** `[phone]` On the same install, check music that is gone or missing. → T008
      1. With an album open in Library, reached from an artist whose only music is in one folder, remove that folder from the
         list in Folders, never from the phone, and tap Library: Artists shows, with no empty screen (AC-11). Add the folder
         again.
      2. With an album of the SD card open in Library, go to Home, eject the card from Android's settings and tap Library: the
         album shows, greyed (AC-12). Put the card back.
      *Done when:* the user confirms each check. If the card cannot be taken out, AC-12 goes to `docs/pending.md`.

### Group 4 — docs

- [x] **T011** `[docs]` Update `CLAUDE.md`: the current state gains spec `029`, and says what is left. In `docs/pending.md`,
      what could not be checked. → T008, T009, T010
      *Done when:* both describe the app as built.
- [x] **T012** `[docs]` Walk the acceptance criteria in `spec.md` and tick those seen holding, and with them what this feature
      unticked in `002` (REQ-3, REQ-4, REQ-12, AC-7), `009` (AC-1), `016` (REQ-1) and `019` (REQ-3, AC-2), and REQ-65 and REQ-66 of
      `002`. Set `status: Implemented` on `spec.md` and `plan.md` and `status: Done` here. → T011
      *Done when:* every box is ticked, or its reason is in `docs/pending.md`.

## Blocked

Anything stopped on rather than worked around. Empty is the normal state; a non-empty entry is a
decision waiting for the user.

| Task | What blocked it | Needs |
| :-- | :-- | :-- |

A permission, dependency, component or string that the spec does not list always lands here
(the plan's Surface Freeze): it is never added from inside a task.
