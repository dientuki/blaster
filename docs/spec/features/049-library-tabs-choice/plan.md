---
title: Library Tabs Choice — Implementation Plan
spec_version: 0.1.0
last_updated: 2026-12-30
status: Approved
---

# PLAN: Library Tabs Choice (`plan.md`)

## Approach

Home already has everything this needs, written for `HomeSection` alone. The plan makes those pieces work for any list of named things, and uses them twice. Nothing is copied.

1. **One set of rules.** `HomeSections` becomes `ShownOrder<T>`: the entries in order, which are off, and `least`, how many must stay on (0 for Home, 1 for Library). Its text is the same as today, `Albums,-Genres,Artists`, so what the user chose for Home is read as it is.
   It gains `canTurnOff(entry)`, and `turned` refuses what that forbids, so the rule holds even if a tap gets past the switch.
2. **One way of keeping them.** `HomeChoice` becomes `ShownChoice<T>`, with the key and the entries as parameters. The container has two: `homeChoice`, with the key `home_sections` of today, and `libraryChoice`, with `library_tabs`. Both are in the `settings` DataStore, which Android's backup already takes (NFR-4), and are read from `onCreate`.
3. **One list on the page.** `HomeSectionList` becomes `ShownList<T>`, which takes the title and the text of each entry and the hint. The page puts `Tabs` over it and shows one of the two.
4. **Library takes its tabs from the choice.** `LibraryScreen` waits for it, as Home does, and passes `shown` to `Browser` instead of `Tab.entries`. `Browser` already takes the tabs and the one it opens on as parameters, for a genre and a decade.

**The tab in view** (REQ-9) is what `Browser` keeps, if it is still among the tabs, and otherwise the first one. That is worked out while drawing, so a tab that is off is never seen, and then kept: if the tab is turned on again later, Library stays where the user really was.

**Reused**: `rememberReorder`, `reorderable`, `reorderHandle` and `moved` in `ReorderList.kt`; `Tabs` in `LibraryScreen.kt`; `Context.settings` in `LockStyle.kt`; `Route.HomeSettings`.

**Rejected**:

- *A `LibraryTabs` class beside `HomeSections`.* The same sixty lines twice, and a fix in one would miss the other (Article X).
- *Saving the tab Library opens on.* It is the first of the order.
- *Drawing only what is on in `Browser`'s lists by tab.* `sorts`, `scroll` and `places` go on over `Tab.entries`, found by `ordinal`: a tab turned off costs nothing drawn, and its order is there when it returns.

### Details that are easy to get wrong

- **`opensOn` is read once.** `rememberSaveable` takes it only the first time, so `LibraryScreen` must not call `Browser` until the choice is read. Otherwise Library would open on Artists and stay there.
- **`Tab.entries` in the order at first.** The enum goes on in the order of today, which is that of the choice at first. Its names are what is saved: renaming one later loses its place.
- **All off, by hand or by another version.** With `least` 1, a text that leaves fewer on is read as the choice at first (NFR-2). With `least` 0, Home with everything off is still valid.
- **A single tab.** `Browser` leaves out the whole `tabRow`, with its line. The title bar goes on sliding, and `collapsedBy` measures what is left.
- **A selection of the tab turned off** needs nothing: moving to another screen already ends it in `BlasterApp`. Check 9 sees it.
- **`Tabs` is typed to `Tab`.** It becomes generic, with the title as a function; `StatisticsScreen` and `Browser` pass `Tab::title`.
- **Each list has its own state.** The two of the page are under `key`, so that neither the scroll nor a drag of one passes to the other.

## New Concepts

| Piece | What it is | In TypeScript/React |
| :-- | :-- | :-- |
| `class ShownOrder<T : Enum<T>>` | A type parameter limited to enums, so that `name` can be saved | `type ShownOrder<T extends string>` |
| `Tab::title` as an argument | A reference to a property, used as a function | `(tab) => tab.title` |

## Files

Kotlin files are in `app/src/main/java/com/dientuki/blaster/`, tests in `app/src/test/java/com/dientuki/blaster/`.

| File | New / Modified | What changes |
| :-- | :-- | :-- |
| `HomeSections.kt` → `ShownOrder.kt` | Renamed | `HomeSection` as it is; `ShownOrder<T>` and `ShownChoice<T>` in place of `HomeSections` and `HomeChoice` |
| `BlasterApplication.kt` | Modified | `homeChoice` by the new class; `libraryChoice`, read from `onCreate` |
| `SettingsPages.kt` | Modified | The page with its two tabs; `ShownList<T>`; the dimmed switch of the last tab |
| `SettingsScreen.kt` | Modified | The row's new name and its two counts |
| `LibraryScreen.kt` | Modified | `LibraryScreen` by the choice; the tab in view and the single tab in `Browser`; `Tabs<T>` |
| `StatisticsScreen.kt` | Modified | The call to `Tabs` |
| `values/strings.xml`, `values-es/strings.xml` | Modified | The five new texts; `settings_home_screen` and `home_sections_shown` go |
| `HomeSectionsTest.kt` → `ShownOrderTest.kt` | Renamed | The cases of Home, and those of Library |
| `docs/spec/features/002-navigable-interface/spec.md` | Modified | REQ-2, REQ-5, REQ-20, REQ-26, REQ-65 and the table of texts |
| `docs/mockup/settings.html`, `docs/mockup/library.html` | Modified | The row; the page on each tab; Library with three tabs and with one |
| `docs/discovery.md`, `CLAUDE.md`, `docs/pending.md` | Modified | The scope; the layout and the state; what is left |

`HomeScreen.kt` should need no change: it reads `chosen.shown`, which stays.

## Steps

It goes after `048` is merged: both change `LibraryScreen.kt` and `StatisticsScreen.kt`.

1. Spec `002`, the mockup and `docs/discovery.md` (Article XIV).
2. `ShownOrder.kt` and `ShownOrderTest.kt`, with Home on the new classes and nothing new in sight. **Provable with `bin/test`** (AC-9).
3. The texts, `libraryChoice`, `Tabs<T>`, the page and the row in Settings. `bin/test` (`TranslationTest`), then the **phone** (AC-1, AC-2). Needs 2.
4. `LibraryScreen` and `Browser` by the choice. **Phone** (AC-3 to AC-7). Needs 3.
5. The full pass on the phone and the emulator.
6. `CLAUDE.md` and `docs/pending.md`.

## Skills

**None.** The feature adds no dependency.

## Surface Freeze

- **A row of its own in Settings**, or a choice of the first tab: the user wants neither.
- **A notice when the last tab cannot be turned off**: the switch is dimmed and the hint says it.
- **A "Reset" button.** Not in the spec.
- **`WITHIN_TABS` and `STATISTICS_TABS` by the choice.** The tabs inside a genre, a decade and Statistics do not change.
- **Renaming `Route.HomeSettings`.** It is saved with the open screens, and nobody sees it.
- **The choice in Export.** Spec `024` leaves the choices out.

## Data Model

**None.** One more text in DataStore, absent until the user changes something.

## Risks

| Risk | How it fails | Mitigation |
| :-- | :-- | :-- |
| What was chosen for Home is lost on the way to the generic class | Silent: a section turned off comes back | The same key and text; the present cases of the test keep their expected texts; AC-8 installs over the version before |
| Library is drawn before the choice is read | Silent: it opens on Artists instead of the user's first tab, and stays | The choice is `null` until read, and Library waits; AC-4 looks at the first screens |
| A saved choice leaves no tab | Library with nothing to show, or a crash on `first()` | `least` when reading and when turning off, with a test for each (AC-9) |
| The tab in view was turned off | A crash, or a list with no tab chosen | It is worked out from the tabs at each drawing (AC-6, AC-7) |
| A tab of a later version | Silent: a tab missing with no way to know | It goes at the end, on, with a test |
| DataStore cannot be read | The app closes at start | Caught and logged, and the choice at first is used, as today |

Rotation keeps the tab of the page and that of Library, both in `rememberSaveable`; while dragging, it ends the drag and the order is the last one saved. An SD card taken out and a scan change nothing here: with no songs, any tab says what `EmptyLibrary` says.

## Tests

`ShownOrderTest.kt` defends against a choice that is read back as another, so that a section of Home or a tab of Library disappears with no error:

- The present cases of Home, with the same texts.
- Library: read back after moving and turning off; an unknown tab, one missing, repeated, empty and nonsense.
- All the tabs off is read as the choice at first, while all the sections of Home off is read as it is.
- The last tab on is not turned off, can be moved, and can be turned off once another is on.

No fixture: no tag is read. The screens are checked on the phone; there are no interface tests in Blaster, and this does not bring them.

## Verification

```bash
bin/test
bin/lint
bin/build
bin/install
```

These four cover AC-9 and AC-12. Then, on Soundwave over `adb`, noting its choices first and leaving them as they were:

1. With the version before installed, turn Random off and drag Recently added to the top of Home; note Folders, Lock screen, Crossfade and the count of Favorites. Install this one: Home, its list and the rest are the same, and the five tabs are on (AC-8).
2. Settings has the same rows; the count under "Home and Library" follows each switch (AC-1).
3. The page opens on Home; Library shows the five; turned to landscape, it is still on Library (AC-2).
4. Put Genres from Z to A, and turn Genres and Decades off: Library has three tabs. Genres on again: in its place, from Z to A (AC-3).
5. Drag Albums to the top, close from recents, open, and take several screenshots while Library loads (AC-4).
6. Only Albums on: its switch is dimmed and a tap does nothing; Library has no row of tabs; search, sort, grid or list and the sliding bar work, in portrait and landscape (AC-5).
7. Library on Tracks, far down: Tracks to the top, return, same place. Tracks off, return: the first tab. Tracks on, return: still the first tab (AC-6).
8. A genre open, Genres off, return: the genre with its three tabs; back: the first tab (AC-7).
9. Select two albums, go to Settings, turn Albums off, return: no selection is left.

On the emulator with Android 11:

10. No folders and only Decades on: the text and Add folder (AC-10).
11. In Spanish with the largest text, portrait and landscape: Settings and both lists (AC-11).
