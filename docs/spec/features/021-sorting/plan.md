---
title: Sorting — Implementation Plan
spec_version: 0.1.0
last_updated: 2026-12-26
status: Approved
---

# PLAN: Sorting (`plan.md`)

## Approach

The button, its menu and the bubble exist; the lists are drawn by one component, `Catalog`, fed with sections.
What is missing is the rule that orders, the place that remembers the choice, and joining them.

**The rules are pure functions** in a new `Sorting.kt`. An order is a criterion (name, year or date added) and
whether it is reversed. "Not reversed" is where each criterion starts: A to Z, or newest first. So the down arrow
always means "not reversed", in the icons and in the menu, and nothing translates between ascending and descending.

**Nothing is sorted by name again.** `Library` already holds every list by name, ordered off the main thread with a
`Collator`, the slow part. By name reversed is that list backwards. By year or date, Kotlin's sort is stable: what
ties stays as it came, by name, which is REQ-7 in both directions. What is left compares numbers, cheap enough for
the screen to do when the order changes (NFR-1).

**The choice is a `SortChoice`**, shaped like `GridChoice`: an enum with the eight places that remember an order
(four tabs of Library, three of a genre, the albums of an artist) and one saved text for each in DataStore. It
differs in one thing: a tap changes a value in memory first, and is saved after. The list turns at once, and if
saving fails the order holds until the app closes, as the spec asks. `GridChoice` waits for the disk, and a failed
write there would close the app.

**The start of the list** is a new scroll state for each new order: `rememberSaveable` with the order as its
input. Asking the list to scroll to 0 is not enough: `Catalog` gives each entry a key, so when the entries move the
list follows the one that was first. Going back restores the saved state, so the position survives (REQ-11). That
same following of keys is what NFR-2 needs after a scan, and stays as it is.

**Playing an artist** follows their screen (REQ-13): `Group.inAlbumOrder` stops being a fixed value and takes the order,
which `rememberArtistOptions` reads from the same `SortChoice`. Play, Shuffle, Play next, Add to queue and Add to
playlist share that list, so they all follow it.

**The bubble** receives today a name and takes its initial. `Catalog` will receive the label itself: an initial, a
year, "No year", or a month and year. With headings it goes on saying the heading.

**Reused**: `Catalog`, `FastScroll`, `IconAction`, `byInitial`, `SortButton` and its menu; `context.settings`; `Album.added`
and `Album.modified` of spec `019`; `DateUtils`, as in `SettingsScreen.kt`. `recentlyAdded` of `HomeRows.kt` drops its own
comparison and takes the first 7 of the new order, newest first, so both
agree on what was added last. It never reads `SortChoice`: what is chosen in Library does not reach Home (REQ-14).

**Rejected**: *ordering in Room*, since the screens read a `Library` in memory, not queries; *keeping every order
ready in `Library`*, which is memory and work at each scan for lists seldom opened.

## New Concepts

| Concept | What it is | Closest equivalent |
| :-- | :-- | :-- |
| Stable sort | `sortedWith` leaves in place what compares equal | The same promise as `Array.prototype.sort` |
| `Modifier.rotate` | Draws a piece turned; one arrow drawing serves both directions | `transform: rotate(180deg)` |

Already in the app, and what the code leans on: `rememberSaveable` with an input (a `useState` made anew when a `key`
changes), `asReversed` (a list seen backwards, with no copy), `stateDescription` (what TalkBack says after a
control's name), `combine`, `Flow.catch`, `StateFlow`, `compareBy` and DataStore.

## Files

Kotlin files are in `app/src/main/java/com/dientuki/blaster/`, tests in `app/src/test/java/com/dientuki/blaster/`.

| File | New / Modified | What changes |
| :-- | :-- | :-- |
| `Sorting.kt` | New | Pure Kotlin: the criteria, the order, the eight places with their criteria, the text saved, and the functions that order and section |
| `SortChoice.kt` | New | The choice in memory and in DataStore, and `rememberSort`, beside `GridChoice.kt` |
| `Library.kt` | Modified | `Song.added` and `Song.modified`; `initialAt` becomes `labelAt`, which takes the label; `initialOf` stops being private; `inAlbumOrder` takes the order |
| `LibraryBuilder.kt` | Modified | Gives each song its two dates |
| `CollectionOptions.kt` | Modified | The options of an artist take the songs in the order of their screen |
| `HomeRows.kt` | Modified | `recentlyAdded` uses the order by date added |
| `BlasterApplication.kt` | Modified | Holds `sortChoice`, and starts reading it with `gridChoice` |
| `LibraryScreen.kt` | Modified | `SortButton` acts; each tab is ordered, sectioned and labelled; the button and the order in `ArtistAlbumsScreen`; `Catalog` takes the label |
| `res/drawable/ic_sort_name.xml`, `ic_sort_name_reversed.xml`, `ic_sort_year.xml`, `ic_sort_year_reversed.xml` | New | The four icons of the mockup, with the same paths |
| `res/drawable/ic_arrow_down.xml` | New | The arrow of the menu |
| `res/values/strings.xml` | Modified | The five new strings of spec `002` |
| `SortingTest.kt` | New | See Tests |
| `LibraryTest.kt`, `LibraryBuilderTest.kt` | Modified | The label in place of the initial; the dates of a song |
| `docs/spec/features/002-navigable-interface/spec.md` | Modified | On closing: sort leaves REQ-5's "neither acts yet", REQ-21 and AC-9 |
| `CLAUDE.md`, `docs/pending.md` | Modified | The new files, the current state, what is left to check |

The mockup already draws all this.

## Steps

1. `Song.added` and `Song.modified` in `Library.kt` and `LibraryBuilder.kt`, with their test. **Provable with
   `bin/test`.**
2. `Sorting.kt` and `SortingTest.kt`; `recentlyAdded` over it, with `HomeRowsTest` unchanged and passing.
   **Provable with `bin/test`.**
3. `labelAt` in `Library.kt` and its use in `Catalog`, with every list still by name. **Provable with `bin/test`**
   and `bin/build`.
4. `SortChoice.kt` and its place in `BlasterApplication`. Provable with `bin/build`.
5. The five drawings and the strings. Provable with `bin/build`.
6. `LibraryScreen.kt`: the button and its menu, the seven tabs, the queue of Tracks taken from the list shown, and
   the scroll state per order. Provable with `bin/build` and `bin/lint`.
7. `ArtistAlbumsScreen`: the button, the order by year and the bubble; and the options of an artist over the same
   order, with its test. Provable with `bin/test`, `bin/build` and `bin/lint`.
8. **Phone**: the pass under Verification.
9. Update spec `002`, `CLAUDE.md` and `docs/pending.md`, and tick the criteria seen holding.

Step 2 needs 1; 6 needs 2 to 5; 7 needs 6.

## Skills

None. The feature adds no dependency, plugin or base image. Of those vendored, `jetpack-compose-performance` applies
to steps 6 and 7.

## Surface Freeze

- **A library to reorder or animate lists**: the list turns at once, with no animation.
- **A notice when the choice cannot be saved**: the spec has none; only the log.
- **A change to the Room schema or an `ORDER BY`**: both dates are already read by `scannedSongs`.
- **Changing `Library.albums`, `Library.tracks` or `Group.albums`** to the chosen order: the mixes and
  radio read them. Only what the screen draws, the queue of Tracks and the options of an artist follow the choice.
- **Making `GridChoice` like `SortChoice`**, or both into one: another change.
- **Sorting History, Favorites, playlists or an album's songs**, or making search act: out of scope, and spec `022`.
- **Any string beyond the five.**

## Data Model

None. Eight texts in the `settings` DataStore, one per place, absent until the user chooses. A text that is not
understood counts as absent.

## Risks

| Risk | How it fails | Mitigation |
| :-- | :-- | :-- |
| Albums with no year take 0 as theirs | Silent: they come first when reversed, as if the oldest | The missing go last before the years are compared; tests in both directions |
| Reversing the whole list in place of the comparison | Silent: ties and albums with no year turn over too | Year and date are compared again, never reversed; tests |
| The queue of Tracks is made from the list by name | Silent: another song follows | The row and the queue use the same list; AC-3 |
| The options of an artist keep the order by title | Silent: the queue contradicts the screen | One order for both, and a test; AC-11 |
| The list follows its first entry when the order changes | It lands somewhere in the middle | A scroll state per order; seen in AC-1 |
| The saved position is applied to another order: from an artist the user goes to a second one, sorts there, and goes back twice | The first artist opens in the new order, not at its start | Accepted: one screen of albums, seldom longer |
| "#" goes first from Z to A | Silent: the headings contradict the list | The sections are reversed whole; test |
| A saved text of another version | The app closes on opening | Read without `valueOf`; test |
| Reading or writing DataStore fails | The app closes, with the music | `catch` in the flow and around the write, and the log |
| The order is read late when the process starts on Library | One frame by name, then the chosen order | Read from `onCreate`, like the grid |
| Ordering 5,941 songs on the main thread | A stall on tapping | Only numbers are compared; NFR-1 is checked on the phone. If it stalls, it moves to `Dispatchers.Default` |
| "Mar 2026" does not fit the bubble | Cut or wrapped text | Checked in the pass, in portrait |
| SD card out, folder removed, rotation, call | — | Greyed songs keep their dates and year; a removed folder leaves the lists as today; the choice and the scroll state survive a rotation; a call changes nothing |

## Tests

No tag is read that was not read before, so no new fixture is owed. These defend against lists in the wrong order,
which look like any other list:

- `SortingTest.kt`:
  - albums by name, year and date added, in both directions;
  - albums of the same year by title in both directions; those with no year last in both, by title;
  - albums and songs added together, by the date of their file;
  - the sections by name reversed, with "#" last; by year, one per year and the missing at the end; by date, one
    with no heading;
  - each place starts with its order: by name, and by year for the albums of an artist;
  - choosing the same criterion reverses it, and another starts not reversed;
  - an order written and read is the same; an unknown text, or a criterion the place does not offer, gives the
    first order.
- `LibraryBuilderTest.kt`: a song carries its own dates, not its album's.
- `LibraryTest.kt`: the label follows headings and entries, as the initial did; an artist's songs go album by
  album, newest first and oldest first.
- `HomeRowsTest.kt`: unchanged; it proves that Recently added did not move.

`SortChoice` and the screens have no test: they need Android, and what fails there is seen.

## Verification

```bash
bin/test
bin/lint
bin/build
bin/install
```

All exit 0 (AC-7). Then, on the phone:

1. Artists: no menu; Z to A, the arrow up, "Z" first and "#" last; again, A to Z. The same in Genres (AC-8).
2. Albums, scrolled halfway: Year. The list goes to its start, newest first, a heading per year, "No year" last; the
   bubble says years. Year again: oldest first, "No year" still last (AC-1).
3. Albums by Date added: no headings, the first 7 are those of Home, and the bubble says month and year. Reverse
   it, then put it by name: Home still shows the same 7 (AC-2).
4. Open an album halfway down the list and go back: the same place (AC-5).
5. Tracks by Date added: tap a song and look at the queue; go back, change the order, and look at the queue again
   (AC-3). The list turns with no stall (NFR-1).
6. An artist with albums of several years, one without if there is any: newest first; tap, oldest first; another
   artist has the same order (AC-9). In each direction, Play in their options, and look at the queue (AC-11).
7. With Albums of Library by year, a genre: its Albums by name. Put them by date added; another genre has them so;
   Library is still by year (AC-10).
8. Close from recents and open: every order is still chosen (AC-4). Restart the phone and look again (REQ-12).
9. With Albums by date added and scrolled, copy a new song to a library folder and rescan: the list does not jump, and
   the album is at the start (NFR-2). Afterwards delete only that file.
10. Albums by Year: eject the SD card, then put it back (AC-6, NFR-3).
11. With TalkBack, the button says "Sort" and the order in place.
