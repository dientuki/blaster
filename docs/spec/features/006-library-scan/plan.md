---
title: Library Scan — Implementation Plan
spec_version: 0.1.0
last_updated: 2026-12-24
status: Approved
---

# PLAN: Library Scan (`plan.md`)

## Approach

**One scanner, three stages.** `LibraryScanner`, held by `BlasterApplication`, first lists every file
of the connected folders, then compares that list with the database, and only then opens the files
that need reading. The total is therefore known before the first song is read, which the progress
needs, and a scan with nothing new never opens a file.

**The decisions are apart, in pure Kotlin.** What to read, what came back and what is gone is one
function over plain lists; how tags become rows and which album a song belongs to is another. Both
are where a mistake is silent, and both run in `bin/test`. The classes that talk to Android and to
Room only carry data between them.

**Availability is worked out, not stored.** A song has a `found` mark, set by the scan. It is available
when it is found *and* its folder is connected, which 005 already knows. Taking a card out or
removing a folder therefore changes no row, and putting it back brings its songs back at once,
without a scan. The alternative, marking thousands of rows each time a card goes out, can be
interrupted halfway.

**One trigger for opening, adding and reconnecting.** While the app is on screen, `BlasterApp`
collects the folder stream of 005. The first answer after opening or returning, and any later one
with a connected folder that was not there, asks for a scan. "Rescan library" and pulling down ask
for the same. The scanner ignores a request while it runs, unless it brings a folder that the
current scan is not covering; that one waits its turn. Rotating the phone counts as returning, and
costs one scan that opens no file.

**One transaction per song.** A song and its links are saved together, so an interruption loses at
most the song being read. "Carrying on" needs no code of its own: the next scan finds the saved
songs unchanged.

**Album identity lives in the scanner.** It loads the albums, artists and genres into maps when it
starts and adds to them as it goes; it is the only writer. A unique column would need the album
artists joined into one text, which Article V forbids.

**Room 2, not Room 3.** Room 3 is stable, but WorkManager, which Glance brings, already puts Room 2 in
the APK. Declaring Room 2.8.5 leaves one Room instead of two. A throwaway copy of the project with
Room 2.8.5 and KSP 2.3.16 was built on 2026-12-24: it compiles with Kotlin 2.4.21, exports its schema
and adds no permission.

**Reused**: `readOpusTags` (003), `LibraryFolders` and its states (005), the DataStore of
`LockStyle.kt`, `SettingsRow`, `FolderCard` and its placeholder, the `song_count` plural, the
`PullToRefreshBox` of `LibraryScreen.kt`.

## New Concepts

| Concept | What it is | Closest equivalent |
| :-- | :-- | :-- |
| Room `@Entity`, `@Dao`, `@Database` | A table, its typed queries, and the database joining them | Prisma's `model`, client calls and `schema.prisma` |
| KSP | Generates Room's code at compile time | `prisma generate` |
| Link table with a position | Which artists a song has, and in what order | An explicit many-to-many model with an `order` field |
| `@Transaction` | Several writes that happen together or not at all | `prisma.$transaction` |
| A query returning `Flow` | Emits again each time its tables change | A live query, like `useLiveQuery` in Dexie |
| `sealed interface` | A closed set of states, each with its own data | A discriminated union |
| `Channel` | A queue between coroutines; here it holds one pending request | An async queue of size one |
| `shareIn`, `WhileSubscribed` | One stream shared by several readers, stopped when none is left | A ref-counted store |
| `repeatOnLifecycle` | Runs work only while the app is on screen | An effect tied to `visibilitychange` |
| `DocumentsContract` children query | Lists a folder with name, size and date in one call | `readdir` with `stat` included |
| `FileChannel` | Reads a file at any position | `fs.read` with a position |

## Files

Kotlin files are in `app/src/main/java/com/dientuki/blaster/`, tests in
`app/src/test/java/com/dientuki/blaster/`.

| File | New / Modified | What changes |
| :-- | :-- | :-- |
| `gradle/libs.versions.toml`, `build.gradle.kts`, `app/build.gradle.kts` | Modified | Room 2.8.5 (runtime, compiler, plugin), KSP 2.3.16, schemas exported to `app/schemas/` |
| `.claude/skills/VENDORED.md` | Modified | Row for KSP |
| `tags/OpusDuration.kt` | New | Duration from the first and last Ogg pages. No Android import |
| `SongRows.kt` | New | Tags to rows, and the album rule (`AlbumKey`). Pure Kotlin |
| `ScanPlan.kt` | New | What to read, restore and mark as gone. Pure Kotlin |
| `LibraryDatabase.kt` | New | Entities, one DAO and the database |
| `FolderFiles.kt` | New | Lists a folder through `DocumentsContract` and opens a file for reading |
| `LibraryScanner.kt` | New | Requests, the three stages, `ScanStatus` and the log |
| `LibraryFolders.kt` | Modified | Its stream is shared, so the app and Folders ask Android once; lets the scanner see the saved folders and check one |
| `BlasterApplication.kt` | Modified | Holds the database and the scanner |
| `BlasterApp.kt` | Modified | Asks for a scan on opening, returning, and a new connected folder |
| `SettingsScreen.kt` | Modified | The rescan row works and shows status, last scan and unreadable files |
| `FoldersScreen.kt` | Modified | Real counts |
| `LibraryScreen.kt` | Modified | Pulling down scans; the progress bar |
| `app/src/main/res/values/strings.xml` | Modified | The spec's strings; `mock_last_scan` removed |
| `tags/OpusDurationTest.kt`, `SongRowsTest.kt`, `ScanPlanTest.kt` | New | See Tests |
| `app/schemas/` | New | The exported schema, committed |
| `CLAUDE.md` | Modified | Stack, source table, tests, current state |

## Steps

1. Add Room and KSP to the build, with the row in `VENDORED.md`. Provable with `bin/build`.
2. Write `OpusDuration.kt` and its test. The last page with the song's own serial number and a valid
   position gives the end; the header's pre-skip is subtracted. **`bin/test` alone.**
3. Write `LibraryDatabase.kt` and `SongRows.kt` with its test. **`bin/test`** for the rows, `bin/build`
   for the queries, which Room checks while compiling.
4. Write `ScanPlan.kt` and its test. **`bin/test` alone.**
5. Write `FolderFiles.kt` and `LibraryScanner.kt`, share the stream of `LibraryFolders.kt`, hold
   everything in `BlasterApplication` and trigger it from `BlasterApp.kt`. Provable with
   `bin/build`; its real check is the log on the phone.
6. **Phone**: first scan of the real library, with `bin/logcat` open. Its duration is compared with
   NFR-1 and NFR-2 before any screen is touched. If it is too slow, stop and add a step here, such as
   reading several files at once.
7. Connect the screens: Settings, Folders and Library, with their strings. Provable with `bin/build`
   and `bin/lint`.
8. **Phone**: the rest of the acceptance criteria.
9. Update `CLAUDE.md` and tick the criteria seen holding.

Spec `005` must be finished on the phone before step 6, which relies on its folder states.

## Skills

| Piece | Official skill | Decision |
| :-- | :-- | :-- |
| `androidx.room` | None in `android/skills` (searched again 2026-12-24) | Its row in `VENDORED.md` stands |
| `com.google.devtools.ksp` | None published. `google/ksp` has an `AGENTS.md`, for those who develop KSP itself | Row added to `VENDORED.md` |

Of the skills already vendored, `jetpack-compose-performance` applies to the progress, which changes
many times a second, and `anr-audit-and-fix` to keeping files and database off the main thread.

## Surface Freeze

- **A foreground service, WorkManager or a wake lock for the scan**: the user chose that it goes on
  only while Android keeps the app alive.
- **`androidx.lifecycle:lifecycle-process`**: tempting to tell a return from a rotation; an extra quick
  scan does not justify a dependency.
- **Room 3, `room-ktx`, `room-paging`, `room-testing`, Robolectric**: not needed.
- **`androidx.documentfile`**: too slow (`docs/discovery.md`).
- **Any storage permission**: the folders of 005 already give access.
- **Saving covers**: 007.
- **Real music in Library, or feeding `Library.kt` from the database**: 007 and 010.
- **Extra strings**: no notice when a scan ends, and no text for a card taken out halfway; the folder
  already says so.

## Data Model

Database `library`, version 1, wiped on upgrade (Article VIII on hold) with
`fallbackToDestructiveMigration`. Room refuses to open a database whose tables changed under the
same version, so any later change raises the version even during the hold.

| Table | Columns | Keys |
| :-- | :-- | :-- |
| `track` | `id`, `folder` (the address 005 keeps), `path` (Android's document id), `size`, `modified`, `title`, `track`, `disc`, `year`, `compilation`, `durationMs`, `trackGainDb`, `albumGainDb`, `albumId`, `found` | `id`; `folder` + `path` unique |
| `album` | `id`, `title` | `id` |
| `artist`, `genre` | `id`, `name` | `id`; `name` unique |
| `track_artist`, `track_genre`, `album_artist` | owner, `position`, the artist or genre | owner + `position` |
| `unreadable_file` | `folder`, `path`, `size`, `modified` | `folder` + `path` |

- A changed file updates its `track` row and replaces its links, so its `id` stays.
- Every total counts only what is reached from an available track. Albums, artists and genres left with
  no song are not deleted: no view can reach them.
- The time of the last scan is a new key in the DataStore of `LockStyle.kt`: one value needs no table.

## Risks

| Risk | How it fails | Mitigation |
| :-- | :-- | :-- |
| Android 11 answers a folder it cannot list with an empty list and no error (seen in its source) | Silent: a card pulled out while listing makes its songs look gone | After listing, and before marking anything, the folder is checked again; if it does not answer, its marks are left alone. Nothing is deleted, so the next scan corrects any leftover |
| A subfolder's query fails | Silent: its songs are marked as gone | Failed subfolders are reported, and nothing under them is judged; `ScanPlanTest` |
| `Music/A` taken as the parent of `Music/A 2` | Silent: wrong songs spared or marked | Compared up to the separator; `ScanPlanTest` |
| Card pulled out while reading a file | A good song recorded as unreadable, or a crash | A failed read is an exception, not an unreadable file (003). The folder is checked; if gone, its scan stops and the rest goes on |
| A song that came back with the same size and date | Silent: it is unchanged, so it stays marked as gone | Restoring is its own result in `ScanPlan`; `ScanPlanTest` |
| The same album from two songs with different `ARTIST` | Silent: a compilation split in many | Album rule on `ALBUMARTIST`; `SongRowsTest`. On the user's library, title and album artists give exactly its 436 albums |
| Duration taken from another stream or a page with no position | Silent: wrong length | Serial number and position checked; `OpusDurationTest` |
| A removed folder still readable for a while, because the picker's own permission lasts longer | Its scan goes on | The scanner looks at the saved list before each song |
| Newer Room under WorkManager, built for 2.2.5 | The widget stops updating or crashes | The throwaway build compiled, but it was not run: the widget is checked in step 6 |
| Phone storage full | The scan dies | A database error ends it as failed, with its text, and the next request tries again |
| Thousands of progress updates | Stutter | The bar reads its value while drawing; Room groups its own emissions |
| Process killed in the background | Songs lost | One transaction per song |
| The app killed by its memory limit on large covers | Crash | One file at a time; the cover is dropped as soon as the tags are read |

## Tests

- `tags/OpusDurationTest.kt` — defends against a wrong length shown with no error: about 5 seconds for
  `compilation.opus` and `second_disc.opus`; a copy cut short gives the length it still has; bytes
  that are not Opus give none.
- `SongRowsTest.kt` — defends against an artist or genre lost, joined or out of order, and an album
  split or merged: rows from `compilation.opus`, `second_disc.opus` and `r128.opus` (gains and no
  genre), and the album rule of AC-11.
- `ScanPlanTest.kt` — defends against songs that vanish, never return or are never read again: new,
  changed, unchanged, gone, back, unreadable and unchanged, unreadable and changed, failed subfolder,
  look-alike names, and a whole card with no path.

The database, the folder listing and the scanner are wiring to Android: Room checks its queries while
compiling, and the log's totals prove the rest on the phone. The malformed cases use a damaged copy.

## Verification

```bash
bin/test
bin/lint
bin/build
bin/install
bin/logcat
```

`bin/logcat` stays open during the pass on the phone. Files are added, changed and moved in the
Syncthing-Fork folder or with `bin/adb push` and `bin/adb shell mv`, always on copies the user agrees
to touch.

| Criterion | How |
| :-- | :-- |
| AC-1 | **Phone**: clear the app's data with the user's yes, add the folder, watch the three screens; compare with `bin/adb shell find <folder> -name "*.opus"`, leaving out paths with a dot folder |
| AC-2 | The totals in the log against those Claude counts from the same files on the computer, with a throwaway script outside the repository |
| AC-3 | **Phone**: close and open; the log says 0 files read and the duration |
| AC-4 | **Phone**: one song added and another retagged, then rescan; repeat with another pair, pulling down |
| AC-5 | **Phone**: leave for a minute and return; then `bin/adb shell am force-stop com.dientuki.blaster` halfway, and open |
| AC-6 | **Phone**: `bin/adb shell sm unmount <volume>` during the scan, then `sm mount <volume>`, as in 005 |
| AC-7 | **Phone**: push an empty `broken.opus` and a text file named `text.opus`; rescan twice; remove both |
| AC-8 | **Phone**: move a song out and back; the log counts it as gone, then as restored, not as read |
| AC-9 | **Phone**: remove the folder and add it again; the log says 0 files read |
| AC-10, AC-11 | `bin/test` |
| AC-12 | **Phone**: music playing and scrolling Library during a first scan |
| AC-13 | The commands above, and the `grep` of Articles II and V |

Also on the phone, for spec `002`: the widget still works, and AC-26 is seen during AC-1.
