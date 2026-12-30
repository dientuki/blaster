---
title: Listening Statistics — Implementation Plan
spec_version: 0.2.0
last_updated: 2026-12-29
status: Approved
---

# PLAN: Listening Statistics (`plan.md`)

## Approach

Three pieces, on top of the `listen` table as it is.

1. **The numbers.** `Statistics.kt`, pure Kotlin: a period and its edges, the columns of the chart, and the four rankings from what the database counted and the `Library` in memory. SQLite groups the times by path
   and period; Kotlin adds them up by artist, album and genre.
2. **Following files.** `FollowedListens.kt`: when a scan ends, the paths heard that are lost are looked for with `SongFinder`, that of Import, and changed in one transaction.
3. **The screen.** `StatisticsScreen.kt`: one `LazyColumn` with the top (list or chart), the tabs as a sticky header and the rows.

**Reused**:

- `SongFinder` and `CopySong` (`ImportCopy.kt`): the whole rule of REQ-9 and REQ-10, card out included.
- `LibraryStore.read()`, which gives the library and the folders out of reach, as Import and the last queue use it.
- `Listens`, `ListenDao` and `SongListens` (`times`, `latest`); `saving()` and the log for failures.
- `songsAt` (`Favorites.kt`): a path the library does not know becomes a greyed song with its file name (REQ-13).
- `Group.cover` and `Album.cover`: genres have the cover of Genres with no work.
- `ListRow`, `Cover`, `TitleBar`, `IconAction`, `EmptyText`, `SettingsRow`, `joinedArtists`; `Tab` and `Tabs` of `LibraryScreen.kt`, no longer private.
- `rememberGrid` with one more `GridView`, `Statistics(false)`, where "grid" means chart: it already keeps a choice of two views (REQ-6).
- `play` as `HistoryScreen` gets it: tapping a song plays the songs of the list from it (REQ-5).

**Rejected**:

- *Reading every time heard into memory.* 100,000 rows with their paths are tens of megabytes. Only the moments are read whole, as numbers.
- *An index or a table of totals.* It changes the schema, and one pass over the table is expected to fit in NFR-1. Step 6 measures it.
- *Finding moved files each time the screen opens.* It would be lost once the library is wiped (REQ-11), and the mixes would not see it.
- *A library for the chart.* They are twelve boxes (Article X).

## New Concepts

- **`YearMonth`, `ZoneId`** (`java.time`): a month with no day, and the time zone that says when it begins. Like `Temporal.PlainYearMonth`.
- **`flatMapLatest` on the chosen period**: a new period drops the query of the one before. A `useEffect` that aborts its fetch when the dependency changes.
- **`LongArray`**: a list of plain numbers, a `BigInt64Array`, in place of 100,000 objects.
- **`drawBehind`**: draws under a composable without another element, as a `background` with a gradient that stops at 40%.
- **`SingleChoiceSegmentedButtonRow`** (Material 3): joined buttons, one chosen. Also in the plan of `042`; whichever is built second reuses what the first left.

`LazyColumn`, `stickyHeader`, `rememberSaveable`, `Flow` and `@Transaction` are already in use.

## Files

In `app/src/main/java/com/dientuki/blaster/` unless a path is given.

| File | New / Modified | What changes |
| :-- | :-- | :-- |
| `Statistics.kt` | New | Pure Kotlin: `Period`, its edges and steps, the columns, the rankings |
| `FollowedListens.kt` | New | Which paths move and where, pure Kotlin; and the class that runs it after a scan |
| `StatisticsScreen.kt` | New | `002`, REQ-84 |
| `PlaylistDatabase.kt` | Modified | `ListenDao` only: times by path between two moments, their count, all the moments, the distinct paths, and moving paths in a transaction. No entity, no version |
| `Listening.kt` | Modified | `Listens` offers those reads, `null` when they fail |
| `LibraryScanner.kt` | Modified | A callback, called when a scan has ended well |
| `BlasterApplication.kt` | Modified | `followedListens`, handed to the scanner |
| `GridChoice.kt` | Modified | `GridView.Statistics` |
| `LibraryScreen.kt` | Modified | `Tab` and `Tabs` stop being private |
| `Navigation.kt`, `BlasterApp.kt` | Modified | `Route.Statistics` and its screen |
| `SettingsScreen.kt` | Modified | The row under History, with the times of this month |
| `app/src/main/res/drawable/ic_statistics.xml` | New | The three bars of `docs/mockup/statistics.js` |
| `app/src/main/res/values/strings.xml`, `values-es/strings.xml` | Modified | The strings of the spec |
| `app/src/test/java/com/dientuki/blaster/StatisticsTest.kt`, `FollowedListensTest.kt` | New | See Tests |
| `ListeningTest.kt`, `PlacesTest.kt` | Modified | The broken DAO gains the new reads; the new route |
| `CLAUDE.md`, `docs/pending.md`, `docs/roadmap.md` | Modified | The new files, the state and what is left to check |

## Steps

1. `Statistics.kt` with `StatisticsTest.kt`. **`bin/test`** (REQ-1 to REQ-4, REQ-13, NFR-5; AC-10)
2. The queries of `ListenDao` and the reads of `Listens`, with their tests. **`bin/test`** (REQ-2, NFR-4; AC-9)
3. `FollowedListens.kt` with its test, the callback of `LibraryScanner` and the container. **`bin/test`** (REQ-9 to REQ-12, NFR-6; AC-9, AC-11)
4. The strings, the icon, the route, the row in Settings, and the screen with its top as a list, its tabs and rows. **`bin/build`, `bin/lint`** (REQ-5, REQ-7, REQ-8)
5. The top as a chart, and the button that is remembered. **`bin/build`** (REQ-6)
6. The pass on the phone. **Phone** (AC-1 to AC-8, AC-12, NFR-1, NFR-3)
7. `CLAUDE.md`, `docs/pending.md` and `docs/roadmap.md`; AC-13.

Details that a step must not get wrong:

**Numbers (step 1)**

- A period goes from its first moment, included, to the first of the next one, excluded. Edges come from `atStartOfDay(zone)`, never from adding days in milliseconds: some months have an hour more or less.
- A song with an artist or a genre repeated in its tags counts once for it.
- Artists, albums and genres count only songs of `Library.tracks`. `songAt` also gives songs of a folder the user removed: those are only in the list of songs, greyed.
- Order: times, then the last time heard, then the name, so that it never changes by itself. The limit is taken after ordering.
- The total is the sum of the times of every path, known or not, and not that of any list.
- The arrows go from the month of the first time heard to the current one, or to that of the last time heard if a changed clock left it later. With nothing heard there is only the current month.
- From a year to Month, it is the last month of that year inside those limits.

**Reads (step 2)**

- A failure is `null`, never an empty list, as `Listens.read()` does today; the screen then shows `stats_failed` and nothing else. Not read yet is a third state, which draws nothing.
- Only a listed screen subscribes. The row of Settings asks for a count, not for the list, and shows no text with zero or with a failure.
- The period on screen stays until the new one is ready, so the lists do not blink.

**Following (step 3)**

- `SongFinder` answers with the same path if it is there or out of reach, and with `replaces` if it moved: only those are written.
- `CopySong` takes title, artists and album from `songAt`. With `null` there, nothing is known: it is left as it is.
- A song of a removed folder may have an album that `Library.album` does not hold. It must not be looked for as a song with no album, which could match another one: it is left as it is.
- The library is read after the scan, and the moves are one transaction of `UPDATE listen SET path`, so no time can be dropped or repeated. Nothing is written with nothing to move, so the mixes are not woken.
- The scan does not wait for it, and one run waits for another (`Mutex`). A failure is only logged; the next scan tries again.
- A song that goes on sounding while its file moves may add a time to its old path later: the next scan moves it.
- The log gives how many paths and the milliseconds, never a name.

**Screen (steps 4 and 5)**

- Period and tab are `rememberSaveable`: they are kept when coming back from an artist and on rotation, and a fresh opening starts in the current month, on Artists.
- `ListRow` never gets `sounding`: `002`, REQ-63, does not give this list the visualizer. Its bar is `drawBehind`, flat.
- The bar is measured against the first of the list; a greyed row has it too.
- The number is spoken as `stats_times`, and a column as its month and its times.
- Month and year are written by `DateUtils`, as in Tracks; the initials are the first letter of the name of the month alone, in capitals.
- With All time, the row of years scrolls sideways when they do not fit.
- In landscape the whole page scrolls, so the chart needs no layout of its own.

## Skills

None. No dependency, plugin or base image is added.

## Surface Freeze

- **A new version of `PlaylistDatabase`**, for an index or for how long a song sounded: the spec says no. If the phone misses NFR-1, stop and amend it.
- **A notice when following fails**: the spec has no text for it. It goes to the log.
- **A chart library.**
- **A button in History or a row in Home**: the user left both out.
- **Following in Favorites, the playlists or History**: out of scope, however near the code is.
- **`stats_failed` twice**: if `042` is already built, use its `smart_heard_failed`.

## Data Model

No entity, field or version changes. Following a file rewrites `listen.path` of the rows there are. `listen` stays out of the backup: `BackupCopy.kt` keeps only the tables it names. `LibraryDatabase` does not change.

## Risks

| Risk | How it fails | Mitigation |
| :-- | :-- | :-- |
| The times of a song given to another | Silent, and it cannot be undone | `SongFinder` as it is, tested; no search without knowing the album |
| A card that is out taken for a loss | Silent: its times go to copies on the phone | `outOfReach`, with its test (REQ-10) |
| A month cut in the wrong place | Silent: a time counted in the month beside | Edges in several zones, one with a change of hour (AC-10) |
| A failed read that looks like nothing heard | Silent | `null` apart from empty, tested (AC-9) |
| A song counted twice for an artist | Silent | `distinct`, tested |
| Following while a song is saved as heard | A time lost | One `UPDATE` by path in a transaction, and an insert that adds a row |
| 100,000 times are slow on the phone | The period takes more than 500 ms | Measured in step 6 on Soundwave, with made-up rows |
| `042` built first or at the same time | Conflicts in `Listening.kt`, `PlaylistDatabase.kt`, `Navigation.kt` and Settings | One goes after the other is merged; neither needs the other |
| The process ends between the scan and the following | The times stay where they were | The next scan does it, unless the library was wiped in between (REQ-11 accepts it) |

## Tests

- `StatisticsTest.kt` — defends against times counted in the wrong period, twice or for nobody. First and last moment of a month and a year in Buenos Aires, Madrid (change of hour) and Tokyo; ties; the limit of 50; a removed folder; an unknown
  path; and the four genres of `second_disc.opus` with the two artists of `compilation.opus`, read by the real reader as `LibraryBuilderTest` does.
- `FollowedListensTest.kt` — defends against times lost, repeated or given to another song. The cases of AC-11, and on a real `PlaylistDatabase` under Robolectric: times added to a song that had its own, the same total in each period, and a
  transaction that fails half way and leaves everything as it was.
- `ListeningTest.kt` — a DAO that cannot be read gives `null` in each new read, and reports it.
- `PlacesTest.kt` — the new route belongs to Settings.
- The screen has no test: it is compared with the mockup (AC-12).

## Verification

```bash
bin/test
bin/lint
bin/build
bin/install
```

On Soundwave, over `bin/adb`, with made-up songs in `music dev`, removed at the end (Article XV):

1. **AC-6**: with the data cleared, Settings shows Statistics with no text under it, and the screen says that nothing was heard.
2. **AC-1, AC-2**: one song heard three times, another once, and one with two artists and three genres: order, bars, numbers and total. The row of Settings has the same total.
3. **AC-3**: tap an artist, an album and a genre, and come back to the same period and tab each time; tap a song.
4. **AC-4**: move and rename a file heard twice, rescan: its 2 times are under its title, it plays, and the total is the same. The log says one path moved.
5. **AC-5**: delete a file heard, rescan: greyed, tapping it does nothing, the same total.
6. **AC-7, AC-8**: the button, the months, the year and All time; force-stop and open again.
7. **AC-12**: list and chart, scrolled and not, upright and in landscape, beside the mockup in both themes; and in Spanish.
8. **NFR-1, NFR-3**: Soundwave's own database with 100,000 made-up rows, put there with `run-as`, while music plays: the log gives the milliseconds of each period, and nothing cuts. Its data is cleared afterwards.
9. **AC-9, AC-10, AC-11, AC-13**: `bin/test`, `bin/lint`, `bin/build`.

Left for `docs/pending.md`: a card that is really out (REQ-10), and by ear that following cuts no music with the whole library.

## Decided here, not in the spec

- Coming back from an artist keeps the period and the tab; only opening from Settings starts again at the current month, on Artists.
- Tapping a song plays the up to 50 songs of the list, from it.
- A removed folder's songs appear only in Tracks, greyed.
- A lost song whose album cannot be known is not followed, rather than risking a wrong match.
- `043` and `042` can be built in either order, never at once.
