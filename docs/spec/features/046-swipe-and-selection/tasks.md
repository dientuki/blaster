---
title: Swipe and Selection — Tasks
last_updated: 2026-12-30
status: In Progress
---

# TASKS: Swipe and Selection (`tasks.md`)

## Legend

| Marker | Meaning |
| :-- | :-- |
| `[app]` | Kotlin and resources under `app/`, with the tests that prove them. |
| `[phone]` | A check on the phone or the emulator. Claude drives Soundwave over `adb` within Article XV; what only the user can do says so. |
| `[docs]` | Prose only: `CLAUDE.md`, `docs/`, the feature's own files. |
| `[P]` | Independent of the other `[P]` tasks in the same group: may be done in any order. |
| `→ Tnnn` | Blocked by that task. |

"Check n" is that number in the Verification of `plan.md`. "The build passes" means that `bin/test`, `bin/lint` and `bin/build` exit 0.

## Tasks

### Group 1 — rules and saving, without screens

- [x] **T001** `[app] [P]` Add the texts of `spec.md` to `values/` and `values-es/`, and the icons `ic_check.xml` and `ic_select_all.xml`, from the mockup.
      *Done when:* the build passes, with `TranslationTest`.
- [x] **T002** `[app] [P]` Write `Undo.kt`: the last change that can be undone, for `UNDO_MS`, and `putBack`, pure Kotlin (REQ-4). With it, `UndoTest.kt`.
      *Done when:* `bin/test` passes `UndoTest`: the first song, the last, several together and with a change in between; the 8 seconds; a second change that replaces the first.
- [x] **T003** `[app]` In `Favorites.kt`, `Playlists.kt` and `PlaylistDatabase.kt`, add and take out several songs in one transaction that reads what is saved, and undo each change; no table changes (REQ-1, REQ-3, REQ-4, REQ-13, REQ-14, NFR-2). → T002
      *Done when:* `bin/test` passes `FavoritesTest` and `PlaylistsTest`, with the save of several songs that fails (AC-13), and the new `PlaylistUndoTest`, on the real database, with the order kept (AC-14); `app/schemas/` has no change.
- [x] **T004** `[app] [P]` Write `Selection.kt`: start, tap, all or none, what is left of it, its songs in the order of the list and each once, how many and how long (REQ-6 to REQ-8, REQ-10, REQ-12, REQ-15, NFR-5). With it, `SelectionTest.kt`.
      *Done when:* `bin/test` passes `SelectionTest`, with every case the plan lists for it (AC-14).
- [x] **T005** `[app] [P]` In `PlaybackService.kt` and `QueuePlayer.kt`, prepare a long list outside the main thread and add it in parts; any other edit finishes it first and another queue drops it; the songs still to come count in the total of `044` (NFR-3).
      *Done when:* `bin/test` passes in `PlaybackQueueTest` a list longer than a part, added at the end and next, with shuffle on and off, in the same order as in one go, and with an edit and another queue in the middle; the log says how long it took.

### Group 2 — swiping

- [x] **T006** `[app]` Put `Undo` in `BlasterApplication.kt` and make `UndoNotice`, in `BlasterApp.kt`, show its offer and that of the queue, each withdrawing the other. "Remove from playlist" of a song's sheet uses it (REQ-4). → T001, T003
      *Done when:* the build passes.
- [x] **T007** `[app]` Move `SwipeToRemove` from `QueueScreen.kt` to `SwipeRow.kt`, with the queue behaving as before. → T006
      *Done when:* the build passes, and `QueueScreen.kt` has no swipe of its own.
- [x] **T008** `[app]` In `SwipeRow.kt`, add the right side: it adds to Favorites and the row goes back; a favorite and a greyed song do not move; the sides change only with the row at rest; a change that is not saved brings the row back. With it, the actions for TalkBack in `ListRow`
      (REQ-1, REQ-2, REQ-3, REQ-5, NFR-4, NFR-6; `002`, REQ-87). Use it in the queue, the current song too. → T007
      *Done when:* the build passes.
- [x] **T009** `[app]` Use `SwipeRow` in `LibraryScreen.kt` (Tracks of Library and of a genre, and their search), `AlbumScreen.kt`, `PlaylistScreen.kt` and `FavoritesScreen.kt` (with the left side in a playlist made by hand and in Favorites, off while a row is moved), `HistoryScreen.kt` as a list,
      `StatisticsScreen.kt` and `SmartRulesScreen.kt`, whose sheet shows the offer to undo too. → T008
      *Done when:* the build passes, and each row of the spec's table that swipes is one of these or the queue.
- [x] **T010** `[phone]` Install, and see that the queue still does AC-1 and AC-2 of `044`; then checks 1 to 3 (AC-1 to AC-4, NFR-4). → T009
      *Done when:* each is seen holding on Soundwave.

### Group 3 — selecting

- [x] **T011** `[app]` Hold the selection in `BlasterApplication.kt`; in `BlasterApp.kt`, give each screen its id and end the selection in `moveTo` when the section changes or its screen is gone (REQ-9, NFR-5). → T004, T010
      *Done when:* the build passes.
- [x] **T012** `[app]` Write `SelectionBar.kt`: the title bar with the X, the count, all or none and the options button, the back gesture, and the tick over a cover. In `Components.kt` and `LibraryScreen.kt`, `ListRow` and `CoverEntry` selected, and held also when greyed where REQ-10 allows it, with the long press of `CoverEntry` as a
      parameter; what TalkBack says of them (REQ-6, REQ-8, REQ-10, NFR-6; `002`, REQ-88). → T011
      *Done when:* the build passes, and `HomeScreen.kt` and `PlaylistsScreen.kt` have no change.
- [x] **T013** `[app]` In `CollectionOptions.kt`, the sheet of the selection: cover, count and length; Play, Shuffle, Play next, Add to queue and Add to playlist, dimmed with nothing playable; the heart, with its offer to undo inside the sheet; and "Remove from playlist". In `AddToPlaylist.kt`, say whether songs were
      added, so that only then the selection ends (REQ-9 to REQ-16). → T012
      *Done when:* the build passes.
- [x] **T014** `[app]` Select in the four tabs of Library and in their search: the bar in place of the title or the search, shown whole while it lasts, the tabs dimmed, and no swipe (REQ-6 to REQ-9). → T005, T013
      *Done when:* the build passes.
- [x] **T015** `[app]` Select in a genre, the albums of an artist, an album, a playlist, Favorites, a smart playlist, History as a list and as a grid, and Tracks of Statistics; without handles or swipe meanwhile (REQ-3, REQ-6, REQ-10, REQ-14). → T014
      *Done when:* the build passes, and each row of the spec's table that selects is one of these or Library.

### Group 4 — verification and docs

- [x] **T016** `[phone]` Checks 4 to 6: the actions, the order and the name of the queue; two artists and two albums; removing, the search and holding (AC-5 to AC-11). → T015
      *Done when:* each is seen holding on Soundwave.
- [x] **T017** `[phone]` Checks 7 to 9: when the selection ends and when it stays, with everything selected and the app left; greyed songs, with files put in `music dev` and removed at the end; and all of Tracks to the queue (AC-12, AC-15, NFR-3, NFR-5). → T016
      *Done when:* each is seen holding, and the log gives the time with the number of songs Soundwave has.
      *Seen:* with the greyed songs already on the card, so no file was put or removed. With 23 songs nothing is logged: the
      line is written only for a queue longer than one part.
- [x] **T018** `[phone]` Check 10: each screen beside the mockup. On the emulator with Android 11, the other theme, Spanish, and the actions for TalkBack and what is selected in the accessibility tree (NFR-6). → T016
      *Done when:* they match, and what differs is fixed or written here.
      *Seen:* the ticks and the greyed covers differed and were fixed. `uiautomator` shows what is selected, not the actions
      for TalkBack: those are in `docs/pending.md`.
- [ ] **T019** `[phone]` The user, by hand: swipe and scroll holding the phone as usual, TalkBack, all 5,941 songs selected and added to the queue on a release build, the phone locked with a selection made, and by ear that nothing cuts (NFR-1, NFR-3 to NFR-6). → T017, T018
      *Done when:* the user confirms each; what is left goes to `docs/pending.md`.
- [x] **T020** `[docs]` In `CLAUDE.md`, the four new files in the layout and the state of `046`; what is left open, in `docs/pending.md`; and `docs/roadmap.md` if it lists this. → T017, T018
      *Done when:* they describe the code as it is.
- [x] **T021** `[docs]` Walk the acceptance criteria in `spec.md` and tick each one seen holding, AC-16 with the commands; tick REQ-87 and REQ-88 in spec `002`; set `status: Implemented` on `spec.md` and `plan.md` and `status: Done` here. → T019, T020
      *Done when:* no box is left open, or the feature stays open with what is missing in `docs/pending.md`.

## Blocked

Anything stopped on rather than worked around. Empty is the normal state; a non-empty entry is a
decision waiting for the user.

| Task | What blocked it | Needs |
| :-- | :-- | :-- |

A permission, dependency, component or string that the spec does not list always lands here
(the plan's Surface Freeze): it is never added from inside a task.
