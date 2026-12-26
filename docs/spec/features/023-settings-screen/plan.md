---
title: Settings Screen — Implementation Plan
spec_version: 0.2.0
last_updated: 2026-12-26
status: Approved
---

# PLAN: Settings Screen (`plan.md`)

## Approach

Most of Settings is built. This plan joins its Home screen page to Home, and makes Errors list what its row counts.

1. **One list says it all.** `HomeSections` holds the four sections in order, and which are off. Its rules are pure Kotlin:
   move one, turn one on or off, write itself as text and read itself back. The text is the names in order, separated by
   commas, with a `-` before one that is off: `ForYou,-Random,RecentlyPlayed,RecentlyAdded`.
2. **Kept like the order of the lists.** `HomeChoice` reads and saves that text in the `settings` DataStore, as `SortChoice`
   does: the change is seen at once and written behind, and a failure to read or write goes to the log and never closes the app.
   Unlike `SortChoice`, its value is `null` until the saved one is read, so that Home can wait for it (NFR-2).
3. **Home goes through the list.** `HomeScreen` draws, in order, each section that is on, with the content each has today.
4. **Errors** filters its files by the connected folders, with the same function that counts them.

**Reused**: `Context.settings` in `LockStyle.kt`; the shape of `SortChoice`; `rememberReorder`, `reorderable` and `moved`,
which the page already uses; the enum `HomeSection` and its titles; `unreadableCount` in `SettingsScreen.kt`.

**Rejected**:

- *One switch and one number per section in DataStore.* Eight keys that can disagree with each other, for what one text says.
- *Room.* The choice is not music nor data to look up; every other choice is in DataStore.
- *Not letting the last section be turned off.* A rule and a dimmed switch to explain. Home can already be almost empty by
  itself, with only Recently played on and nothing heard.
- *Not making the mixes while For you is off.* They cost little, and stopping them would touch the rules of spec `016`.

## New Concepts

None new to the app. Two worth a line when reading the code:

- **`StateFlow<HomeSections?>`**: `null` means "not read yet", like a `useQuery` whose `data` is still `undefined`.
- **`key(section) { … }`** inside a plain column: React's `key` prop. When the order changes, each row keeps its own sideways
  scroll instead of taking that of the row that was in its place.

## Files

In `app/src/main/java/com/dientuki/blaster/` unless a path is given.

| File | New / Modified | What changes |
| :-- | :-- | :-- |
| `HomeSections.kt` | New | `HomeSection`, moved from `SettingsPages.kt`; `HomeSections` with its rules; `HomeChoice`, which keeps it |
| `BlasterApplication.kt` | Modified | `homeChoice`, read from `onCreate` like the others |
| `HomeScreen.kt` | Modified | Draws the sections of the choice, and nothing of them until it is read |
| `SettingsPages.kt` | Modified | `HomeSettingsScreen` shows and changes the choice; `ErrorsScreen` lists only connected folders |
| `SettingsScreen.kt` | Modified | The count of sections on; the connected folders, in a function that both the count and the list use |
| `app/src/test/java/com/dientuki/blaster/HomeSectionsTest.kt` | New | The rules of the choice |
| `CLAUDE.md`, `docs/pending.md` | Modified | The new file and the state of the feature |

## Steps

1. `HomeSections.kt`, its rules, and `HomeSectionsTest.kt`. **`bin/test`** (AC-8)
2. `HomeChoice` in the container, `HomeSettingsScreen` and the count in `SettingsScreen.kt`. **Phone**
3. `HomeScreen.kt` by the choice. **Phone** (AC-1 to AC-5)
4. `ErrorsScreen` with only connected folders. **Phone** (AC-6, AC-7)
5. `CLAUDE.md` and `docs/pending.md`; the full pass.

Details that a step must not get wrong:

- **While a row is dragged** the page moves its own copy of the order, and saves on drop: `onMove` is called many times per second.
  A change that arrives from the store while dragging must not undo the drag.
- **Reading.** Unknown names are ignored, a repeated one counts once, the first time; the sections missing go at the end, on, in the order
  at first. An empty text or one with no known name gives the order at first, all on.
- **Names of the enum are what is saved**, so renaming one later loses its place. R8 may rename classes, but not what `name` returns.
- **`HomeScreen` waits for the choice** as it waits for the library: with the choice `null`, only the title bar.
- **Home with no songs** goes on showing `EmptyLibrary`, also with every section off.

## Skills

**None.** The feature adds no dependency.

## Surface Freeze

- **Strings**: none. The page has its texts, and "0 sections shown" comes from the plural.
- **A "Reset" button, or a text for an empty Home**: not in the spec.
- **A theme row**: out, by the user's decision.
- **A column with the reason of an unread file**: out of scope.
- **`HomeSection` in the database or in the export**: it is a choice, and spec `024` leaves the choices out.

## Data Model

**None.**

## Risks

| Risk | How it fails | Mitigation |
| :-- | :-- | :-- |
| Home draws before the choice is read | Silent: a section that is off is seen for a moment at each opening | The choice is `null` until read, and Home waits; AC-3 looks at the first screens |
| A saved text of another version | Silent: a section missing for ever, with no way to turn it on | The rules of reading, with a test for each case (AC-8) |
| DataStore cannot be read | The app closes at start | It is caught, logged, and the order at first is used, as in `SortChoice` |
| Saving on each step of a drag | Stutter, and writes that arrive out of order | Saved only on drop |
| The filter of Errors differs from that of the count | A row that counts 2 and lists 3, as today | One function for both |

A removed SD card: its unread files leave both the count and the list, and return with it. Rotation while dragging ends the drag, and the
order is the last one saved.

## Tests

`HomeSectionsTest.kt` defends against a choice that is read back as another, so that a section disappears from Home with no error:

- What is saved is read back the same, after moving and turning off.
- A section turned off keeps its place, and is on again in it.
- Unknown, repeated and missing names, an empty text and nonsense (NFR-3).

No fixture: no tag is read. The connected filter and the screens are checked on the phone.

## Verification

```bash
bin/test
bin/lint
bin/build
bin/install
```

On the phone, on Soundwave:

1. Note Folders, Lock screen and Crossfade before installing; the same after (AC-9).
2. Home screen: turn Random off; Settings says 3; Home has no Random. On again: it is back in its place (AC-1).
3. Drag Recently added to the top: Home shows it first (AC-2). Close from recents, open, and take several screenshots
   while it loads (AC-3).
4. The four off: only the title bar; the row says 0 (AC-4).
5. Recently played off, hear a song past its half and leave it, turn it on: the song is there (AC-5).
6. `broken.mp3` in a test folder inside `Music` on the SD card, Rescan: it is in Errors with its folder. Delete it, Rescan: gone, and the row
   dimmed if there was no other (AC-6).
7. AC-7 needs a folder that is not connected with an unread file: the SD card out. The user does it (Article XV).
