---
title: Sorting — Tasks
last_updated: 2026-12-26
status: In Progress
---

# TASKS: Sorting (`tasks.md`)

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
fixture is needed: the feature reads no new tag. No task is `[build]`: neither the image, nor Gradle, nor a dependency
changes.

Spec `028` has an open task (T008) on `LibraryScreen.kt` too. The two are never done at the same time: whichever comes
second starts from the other's code, committed.

### Group 1 — the rules, on the JVM

- [x] **T001** `[app]` Give `Song` its `added` and `modified` in `Library.kt`, and fill them in `LibraryBuilder.kt` from the
      scanned row and its file (REQ-5, REQ-7).
      *Done when:* `bin/test` passes a new test of `LibraryBuilderTest` where two songs of one album keep each its own
      dates.
- [x] **T002** `[app]` Write `Sorting.kt`, pure Kotlin: the three criteria, an order (criterion and whether it is reversed),
      the eight places with the criteria each offers and its first order, what choosing a criterion does, the text an
      order is saved as, and the functions that order albums, songs and groups (REQ-2 to REQ-9). → T001
      *Done when:* `bin/test` passes `SortingTest` for: each criterion in both directions; albums of the same year by title
      in both; those with no year last in both; equal dates settled by the date of the file; the first order of each
      place; the same criterion reversing and another starting not reversed; an order that is the same once saved and
      read; and an unknown text, or a criterion the place does not offer, giving the first order (AC-7).
- [x] **T003** `[app]` In `Sorting.kt`, write the sections of a list for its order: initials by name, reversed whole from Z to A;
      a heading per year and one for the missing at the end; one with no heading by date added (REQ-1). → T002
      *Done when:* `bin/test` passes `SortingTest` for the three, with "#" first from A to Z and last from Z to A, and the
      missing years last in both directions (AC-7).
- [x] **T004** `[app] [P]` Make `recentlyAdded` in `HomeRows.kt` the first 7 of the albums by date added, newest first, with
      no comparison of its own and without reading any choice (REQ-14). → T002
      *Done when:* `bin/test` passes `HomeRowsTest` with no change in that file.
- [x] **T005** `[app] [P]` In `Library.kt`, turn `initialAt` into `labelAt`, which takes the label of an entry instead of its name,
      and open `initialOf`; `Catalog` and its callers in `LibraryScreen.kt` pass the initial, so nothing changes on
      screen (REQ-1). → T001
      *Done when:* `bin/test` passes `LibraryTest` for the label with headings and without, and `bin/build` exits 0.

### Group 2 — the choice and what it is drawn with

- [x] **T006** `[app] [P]` Write `SortChoice.kt`: the order of each place, changed in memory first and saved in DataStore after,
      with a failure to read or write only logged; and `rememberSort`. `BlasterApplication.kt` holds it and starts
      reading it in `onCreate`, with `gridChoice` (REQ-12). → T002
      *Done when:* `bin/build`, `bin/test` and `bin/lint` exit 0.
- [x] **T007** `[app] [P]` Add `ic_sort_name.xml`, `ic_sort_name_reversed.xml`, `ic_sort_year.xml`, `ic_sort_year_reversed.xml` and
      `ic_arrow_down.xml`, with the paths of the mockup, and the strings `sort_no_year`, `sort_a_to_z`, `sort_z_to_a`,
      `sort_newest_first` and `sort_oldest_first` (REQ-1).
      *Done when:* `bin/build` exits 0, and the path of each icon is found in `docs/mockup/index.html`.

### Group 3 — the screens

- [x] **T008** `[app]` In `LibraryScreen.kt`, make `SortButton` act: in Artists and Genres a tap reverses, with the icon of the
      order in place; in Albums and Tracks the menu marks the chosen order with its arrow. Order, section and label
      the four tabs of Library and the three of a genre, each place with its own choice. The rows of Tracks and the
      queue they make use the same list. Each new order gets a new scroll state (REQ-1 to REQ-5, REQ-10, REQ-11).
      → T003, T005, T006, T007
      *Done when:* `bin/build`, `bin/test` and `bin/lint` exit 0, and `Library.albums`, `Library.tracks` and `Group.albums` keep
      their order.
- [x] **T009** `[app]` In `ArtistAlbumsScreen`, add the sort button, the order by year with no headings, the bubble with the
      year and the scroll state per order. `Group.inAlbumOrder` takes the order, and `rememberArtistOptions` in
      `CollectionOptions.kt` gives it that of the screen (REQ-6, REQ-13). → T008
      *Done when:* `bin/test` passes `LibraryTest` where an artist's songs go album by album, newest first and oldest first,
      each album in its own order; `bin/build` and `bin/lint` exit 0.

### Group 4 — the phone

- [ ] **T010** `[phone]` Install once with `bin/install` and check the orders. → T004, T009
      1. Artists: tap sort. No menu; the arrow goes up, Z comes first and "#" last. Tap again: A to Z. The same in
         Genres (AC-8).
      2. Albums, scrolled halfway: choose Year. The list goes to its start, newest first, a heading per year, `No year`
         last, and the bubble says years. Year again: oldest first, `No year` still last (AC-1).
      3. Albums by Date added: no headings, the first 7 are those of Recently added on Home, and the bubble says month and
         year, whole. Reverse it, then choose Name: Home still shows the same 7 (AC-2).
      4. Open an album from halfway down and go back: the same place (AC-5).
      5. Tracks by Date added: the list turns with no stall (NFR-1). Tap a song and open the queue: it goes on with the
         song shown below. Go back, change the order, and open the queue: it is as it was (AC-3).
      6. An artist with albums of several years: newest first, and with no year last; tap sort, oldest first. Another
         artist has the same order (AC-9). In each direction, choose Play in the artist's options and open the queue: the
         albums go as on the screen (AC-11).
      7. Albums of Library by Year; open a genre: its Albums are by name. Put them by Date added and open another genre: by
         date too. Library is still by year (AC-10).
      8. With TalkBack, the button says "Sort" and the order in place.

      *Done when:* the user confirms each check. If 5 stalls, the ordering moves off the main thread, as the plan says.
- [ ] **T011** `[phone]` Check what must last. → T010
      1. Close the app from recents and open it: every order is still chosen (AC-4). Restart the phone and look again
         (REQ-12).
      2. With Albums by Date added and scrolled, Claude copies one test song to a library folder and the user rescans: the
         list does not jump, and at its start is the new album (NFR-2). Claude then deletes only that file.
      3. Albums by Year: eject the SD card in Android's settings. Its albums are greyed in the same places and nothing
         closes. Put it back: they recover (AC-6, NFR-3).

      *Done when:* the user confirms each check. What cannot be done that day, such as the SD card, goes to
      `docs/pending.md`, and its criterion stays without a tick.

### Group 5 — closing

- [x] **T012** `[docs]` In spec `002`, take sort out of what does not act: REQ-5, REQ-21 and AC-9. → T010
      *Done when:* spec `002` says of sort only what the app does.
- [x] **T013** `[docs]` Update `CLAUDE.md`: `Sorting.kt` and `SortChoice.kt` in the table of files, and the current state. Add to
      `docs/pending.md` what is left open, and correct what it says of sort under `002`. → T011
      *Done when:* both describe the code as it is.
- [ ] **T014** `[docs]` Walk the acceptance criteria in `spec.md`, tick each box seen holding, set `status: Implemented` on `spec.md`
      and `plan.md` and `status: Done` here. → T011, T012, T013
      *Done when:* every box is ticked, with a last run of `bin/build`, `bin/test` and `bin/lint` for AC-7, and `git status`
      shows no change in the manifest, `gradle/libs.versions.toml` or `app/schemas/`.

## Blocked

Anything stopped on rather than worked around. Empty is the normal state; a non-empty entry is a
decision waiting for the user.

| Task | What blocked it | Needs |
| :-- | :-- | :-- |
| T010 | All checks but 8 (TalkBack) were seen over `adb`; TalkBack was not turned on | The user, with TalkBack |
| T011 | Closing from recents (AC-4) and a scan with a new song (NFR-2) were seen over `adb` | The user: a restart and the SD card |

A permission, dependency, component or string that the spec does not list always lands here
(the plan's Surface Freeze): it is never added from inside a task.
