---
title: Search — Tasks
last_updated: 2026-12-26
status: In Progress
---

# TASKS: Search (`tasks.md`)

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
task is `[build]`: neither the image, nor Gradle, nor a dependency changes. `bin/install` installs the debug build,
`com.dientuki.blaster.dev`, and every phone check is about it.

Spec `029` must be on `master` before T001: T004 is written over its `Places`.

### Group 1 — pure Kotlin

- [x] **T001** `[app]` Write `Search.kt`: `searchable`, `Query`, `queryOf` and `matching` (REQ-2, REQ-5, REQ-6, REQ-7).
      *Done when:* `bin/test` passes `SearchTest`, with every case listed under "Tests" in `plan.md` and the header of
      Article IX. No fixture is owed: no tag is read.
- [x] **T002** `[app]` Give `Song`, `Album` and `Group` a `searchName` in `Library.kt`, computed on creation (REQ-3,
      NFR-1). → T001
      *Done when:* `bin/test` passes `LibraryTest`, where a song, an album, an artist and a genre are each found by their
      own name, and a song is not found by its artist's.

### Group 2 — the screen

- [x] **T003** `[app]` In `LibraryScreen.kt`, make the search act: the text saved in `Browser`, the filter of the current tab
      before it is ordered, scroll states for the results apart from those of the whole view, the text with no results
      (`search_nothing`, new in `strings.xml`), and the field as step 3 of the plan says. `play` goes on receiving the whole
      list of the tab, never the songs found (REQ-1 to REQ-4, REQ-8 to REQ-10). → T002
      *Done when:* `bin/build`, `bin/test` and `bin/lint` exit 0, and `search_nothing` is the only string added.
- [x] **T004** `[app]` Hold the visit to Library in `BlasterApp.kt`, hand it to `LibraryScreen` and `GenreScreen`, and keep the
      search open only in the visit it was opened in (REQ-11). It grows only when a button of the bottom bar gives
      other `Places`. → T003
      *Done when:* `bin/build` and `bin/lint` exit 0.
- [x] **T005** `[app]` Add `android:windowSoftInputMode="adjustResize"` to `MainActivity` in the manifest, and
      `consumeWindowInsets(innerPadding)` with `imePadding()` to the content in `BlasterApp.kt` (NFR-5). → T004
      *Done when:* `bin/build`, `bin/test` and `bin/lint` exit 0, and `git diff` shows no other change in the manifest and
      none in `gradle/` or `app/schemas/`.

### Group 3 — the phone, in one install

- [ ] **T006** `[phone]` Check what is found. `bin/install`, then: → T005
      1. Artists: one letter shows everything, two only the matches; an artist with an accent, typed without it (AC-1, AC-2).
      2. Part of a name in each tab, in grid and in list, and Albums by year (AC-3). Text typed in Artists, then Albums
         (AC-4). In a genre, a song of another one (AC-5).
      3. Text with no match, and `%%`, `""` and `**` (AC-7).
      4. The options of a song, an album and an artist found (REQ-8).
      5. A word typed quickly in Tracks (AC-9), and a search left open during a rescan (NFR-3).

      *Done when:* each is seen as the criterion says, and `bin/logcat` shows no crash.
- [x] **T007** `[phone]` Check the queue, coming back and leaving, in the same install. → T005
      1. Tracks: tap a song found and open the queue: the songs after it are those of the whole of Tracks (AC-10).
      2. Albums scrolled, a search, its results scrolled, an album, back; then the close button (AC-6). The same turning the
         screen, and through another app and Now playing (REQ-10).
      3. Results, Settings, Library: the whole tab, with no search. Results, Settings, back to Home, Library: the same.
         Library tapped with the search in view: nothing changes (AC-11).

      *Done when:* each is seen as the criterion says.
- [x] **T008** `[phone]` Check the keyboard, in the same install. → T005
      1. More results than fit, keyboard up, in portrait: the last one is whole above the keyboard, with no empty strip (AC-12,
         changed by the user on 2026-12-26: in landscape the keyboard is lowered to see results).
      2. The back arrow, the back gesture and the close button with the keyboard up (AC-13).
      3. The dialog for a new playlist opens whole, with its keyboard.

      *Done when:* each is seen as the criterion says, and the rotation of the phone is as it was.
- [ ] **T009** `[phone]` The user ejects the SD card and searches one of its songs: it is greyed and does nothing (AC-8, NFR-2).
      Article XV: only the user does it, so `/implement-batch` writes it in `docs/pending.md`. → T005
      *Done when:* the user confirms it.

### Group 4 — docs

- [x] **T010** `[docs]` Update `CLAUDE.md`: `Search.kt` in the table, the state of the feature, and what `LibraryScreen.kt` and
      `BlasterApp.kt` now hold if it is named there; add the open checks to `docs/pending.md`. → T005
      *Done when:* both describe the code as it is.
- [ ] **T011** `[docs]` Run `bin/build`, `bin/test` and `bin/lint` (AC-14). Walk the acceptance criteria in `spec.md` and tick
      each box seen holding, with REQ-5 and REQ-67 of spec `002`. With all of them ticked, set `status: Implemented` on
      `spec.md` and `plan.md` and `status: Done` here. → T006, T007, T008, T009, T010
      *Done when:* every box is ticked, or what is left is in `docs/pending.md` and the spec stays `Approved`.

## Blocked

| Task | What blocked it | Needs |
| :-- | :-- | :-- |

A permission, dependency, component or string that the spec does not list always lands here
(the plan's Surface Freeze): it is never added from inside a task.
