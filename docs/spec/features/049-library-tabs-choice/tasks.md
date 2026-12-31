---
title: Library Tabs Choice — Tasks
last_updated: 2026-12-30
status: In Progress
---

# TASKS: Library Tabs Choice (`tasks.md`)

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

It goes after `048` is merged: both change `LibraryScreen.kt` and `StatisticsScreen.kt`.

### Group 1 — the interface on paper

- [x] **T001** `[docs]` Write the change in spec `002`: REQ-2, REQ-5, REQ-20, REQ-26, REQ-65 and the table of texts; and add the item to the "Scope" of `docs/discovery.md`.
      *Done when:* `002` says what the page, the row and Library show, `settings_home_screen` and `home_sections_shown` are no longer in its table, and it agrees with `spec.md`.
- [x] **T002** `[docs]` Draw it in the mockup: in `settings.html`, the row and the page on each of its tabs, with a dimmed last switch; in `library.html`, Library with three tabs and with one. → T001
      *Done when:* each drawing says what `002` says, in both themes.

### Group 2 — the rules, with nothing new in sight

- [x] **T003** `[app]` Rename `HomeSections.kt` to `ShownOrder.kt` and its test to `ShownOrderTest.kt`; make `ShownOrder<T>`, with `least` and `canTurnOff`, and `ShownChoice<T>` out of `HomeSections` and `HomeChoice`, and put Home on them with the key `home_sections` (REQ-4, REQ-7, NFR-2). → T001
      *Done when:* the build passes, and `ShownOrderTest` holds the present cases of Home with their texts unchanged, and for the tabs of Library: read back after moving and turning off; one unknown, missing, repeated, empty and of nonsense; all off read as the choice at first; the last one on refusing to be turned off, but moving (AC-9). No fixture: no tag is read.

### Group 3 — the screens

- [x] **T004** `[app]` Add `libraryChoice` to `BlasterApplication`, with the key `library_tabs` in the `settings` DataStore, read from `onCreate` (REQ-10, NFR-4). → T003
      *Done when:* the build passes, and nothing looks different.
- [x] **T005** `[app]` Make `Tabs` generic in `LibraryScreen.kt`, with the title as a function, and adapt its call in `StatisticsScreen.kt`. → T003
      *Done when:* the build passes, and Library, a genre and Statistics show the same tabs as before.
- [x] **T006** `[app]` In `SettingsPages.kt`, make `ShownList<T>` out of `HomeSectionList` and put the two tabs over it; in `SettingsScreen.kt`, the new name and the two counts; the five texts in both languages, without the two they replace (REQ-1 to REQ-4, REQ-7). → T004, T005
      *Done when:* the build passes, with `TranslationTest`, and `grep -rnE "settings_home_screen|home_sections_shown" app/src` returns nothing.
- [x] **T007** `[app]` In `LibraryScreen.kt`, wait for the choice and give `Browser` the tabs that are on; there, work out the tab in view and keep it, and leave out the row of tabs when there is one (REQ-5, REQ-6, REQ-8, REQ-9, REQ-11, NFR-1). → T004, T005
      *Done when:* the build passes, and `WITHIN_TABS` and `STATISTICS_TABS` have no change.

### Group 4 — verification and docs

- [x] **T008** `[phone]` Check 1 on Soundwave: with the version before installed, change Home and note the other choices; install this one over it (AC-8, NFR-3). It goes first, while the version before is still the one installed. → T006, T007
      *Done when:* Home, its list and the noted choices are the same, and the five tabs of Library are on.
- [x] **T009** `[phone]` Checks 2 to 9 on Soundwave: the row and the page, tabs off and moved, the opening, a single tab, the tab in view turned off, a genre left open and a selection (AC-1 to AC-7); each screen beside the mockup. The choices are left as they were. → T002, T008
      *Done when:* each is seen holding.
- [x] **T010** `[phone]` Checks 10 and 11 on the emulator with Android 11: only Decades on with no folders, and Spanish with the largest text, in portrait and landscape (AC-10, AC-11, NFR-5). → T006, T007
      *Done when:* each is seen holding.
- [ ] **T011** `[phone]` The user, by hand: drag tabs with the finger, and see that Library opens with no flash of another tab (REQ-3, NFR-1). → T009
      *Done when:* the user confirms both; what is left goes to `docs/pending.md`.
- [x] **T012** `[docs]` In `CLAUDE.md`, `ShownOrder.kt` in place of `HomeSections.kt` in the layout, and the state of `049`; what is left open, in `docs/pending.md`. → T009, T010
      *Done when:* they describe the code as it is, and `CLAUDE.md` names no file that is gone.
- [x] **T013** `[docs]` Walk the acceptance criteria in `spec.md` and tick each one seen holding, AC-12 with the commands; tick what is complete in spec `002`; set `status: Implemented` on `spec.md` and `plan.md` and `status: Done` here. → T011, T012
      *Done when:* no box is left open, or the feature stays open with what is missing in `docs/pending.md`.

## Blocked

Anything stopped on rather than worked around. Empty is the normal state; a non-empty entry is a
decision waiting for the user.

| Task | What blocked it | Needs |
| :-- | :-- | :-- |

A permission, dependency, component or string that the spec does not list always lands here
(the plan's Surface Freeze): it is never added from inside a task.
