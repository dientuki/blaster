---
title: Import a Copy of Favorites and Playlists — Implementation Plan
spec_version: 0.1.0
last_updated: 2026-12-28
status: Approved
---

# PLAN: Import a Copy of Favorites and Playlists (`plan.md`)

## Approach

It mirrors the export of `024`, which has the rules in `ExportCopy.kt` and what needs Android in `ExportShare.kt`:

1. **The file.** `ImportFile.kt` reads the bytes that Android's picker hands over, up to a limit, and turns them into a `BlasterCopy`: Favorites
   and the playlists, each song with its path, title, artists and album. It refuses what is not a copy or is newer.
2. **The rules, pure Kotlin.** `ImportCopy.kt` finds each song in the library and joins the lists. It touches neither Android nor the
   database, so all of REQ-4 to REQ-11 is tested as lists that go in and out.
3. **The saving.** A class in `ImportFile.kt`, `CopyImport`, held by `BlasterApplication`, reads the file, asks for the library and saves everything
   in one transaction. It runs in the application's scope, so leaving the screen or turning the phone does not cut it. Each list is read
   again inside the transaction, so a heart tapped meanwhile is not lost.

**Reused**:

- `LibraryStore.read()`, which the last queue uses (`018`): the library just built and the folders out of reach. It also works when Android
  ended the process while the picker was open.
- The rule of `restored()` in `LastQueue.kt` for what is lost: a path is not lost when its song is available or its folder is in `outOfReach`.
- `PlaylistDao.create` and `rewrite`; `fileName`; `NO_ALBUM_PREFIX`; `unknownArtists`; `saving()`; the notices and `textOf`; and the comparison
  of names of `checkName`, taken out to a function that both use.

**Rejected**:

- *`org.json`.* It accepts text that is not JSON and text after the end, and a file with thousands of nested lists closes the app.
- *`kotlinx.serialization`.* A plugin and a library for one file (`024` rejected it too).
- *A DAO that inherits from the two that exist.* Their `insert` functions clash. Room's `withTransaction`, already in the app, does it.
- *A `lost` mark in `Song`.* The last queue already tells it from what there is.

## New Concepts

- **`ActivityResultContracts.OpenDocument`**: Android's file picker, for one file. Like `<input type="file">`: the app gets that file and
  nothing else. Its brother for folders is already used in `FoldersScreen.kt`.
- **`android.util.JsonReader`**: reads JSON piece by piece, in order, instead of building the whole object as `JSON.parse` does. The code asks
  "is the next one a name, a list, a text?". It is strict: what is not JSON throws.
- **`withTransaction`**: several changes to the database that are all saved or none. Like `prisma.$transaction(async (tx) => …)`.

## Files

In `app/src/main/java/com/dientuki/blaster/` unless a path is given.

| File | New / Modified | What changes |
| :-- | :-- | :-- |
| `ImportCopy.kt` | New | Pure Kotlin: `BlasterCopy`, how each song is found, how a list is joined and the names of the playlists |
| `ImportFile.kt` | New | The reading of the file with its limit, the JSON to `BlasterCopy`, and `CopyImport`, with a `running` state |
| `PlaylistDatabase.kt` | Modified | `FavoriteDao`: read once, clear and `rewrite`, as `PlaylistDao` has. `PlaylistDao`: the playlists read once. No table changes |
| `Playlists.kt` | Modified | The comparison of names, out of `checkName` |
| `BlasterApplication.kt` | Modified | `copyImport`, and two notices: imported, with how many were not found; and not imported, with its text |
| `BlasterApp.kt` | Modified | The text of both |
| `SettingsPages.kt` | Modified | `ExportScreen`: the title, the text and the Import button with its picker |
| `SettingsScreen.kt` | Modified | The title of the row |
| `app/src/main/res/values/strings.xml`, `values-es/strings.xml` | Modified | The eight resources of the spec |
| `app/src/test/java/com/dientuki/blaster/ImportCopyTest.kt` | New | The rules |
| `app/src/test/java/com/dientuki/blaster/ImportFileTest.kt` | New | The file, there and back, and the saving |
| `CLAUDE.md`, `docs/pending.md`, `docs/roadmap.md` | Modified | The new files, the state and what is left to check |

`ExportScreen` and `Route.Export` keep their names: only what the user reads changes. Spec `002` and the mockup already have the screen.

## Steps

1. `ImportCopy.kt`: how each song is found, with the tests of REQ-8, REQ-9 and NFR-9. **`bin/test`**
2. In the same file, how lists are joined and playlists named, with the tests of REQ-4 to REQ-7, REQ-10, REQ-11 and NFR-3. **`bin/test`**
3. `ImportFile.kt`: the reading and its refusals, with `ImportFileTest.kt` (AC-12, REQ-13, REQ-14, NFR-8). **`bin/test`**
4. `PlaylistDatabase.kt` and `CopyImport`, with the tests of the saving (AC-11, NFR-1). **`bin/test`**
5. The strings, the notices, the row and the screen. **`bin/build`, `bin/lint`** (AC-13)
6. The pass on the phone. **Phone** (AC-1 to AC-9)
7. `CLAUDE.md`, `docs/pending.md` and `docs/roadmap.md`.

Details that a step must not get wrong:

**Finding (step 1)**

- The key is the title, the artists as a set and the album, exactly as written. An artist alone that is in `unknownArtists` counts as no artist.
  An album whose id starts with `NO_ALBUM_PREFIX` counts as no album, which is how the export leaves it out.
- Only available songs go in the index. Among several, first one whose `fileName` is that of the copy's path, then the lowest path.
- A song of the copy with only its path is never looked for by its data.

**Joining (step 2)**

- A lost path that is already in the list gives its place to the song found, unless that song is in the list too: then the lost one goes out and
  the other does not move. Only the paths of that same list of the copy are replaced (REQ-10).
- What is left goes at the end, each once. Joining twice gives the same list, and a list that did not change is not written.
- Two playlists of the copy with the same name go into one. The names are compared trimmed and ignoring case, in Kotlin: SQLite only ignores the case
  of A to Z.
- " (2)" is for the name that Favorites has in the phone's language at that moment.
- The songs not found are counted by path across the whole copy, each once. Those out of reach are not counted.

**Reading (step 3)**

- The bytes are read first and the JSON after, so that a failure of the source (REQ-15) is not taken for a damaged copy (REQ-13): a cut text and a
  cut read throw the same kind of exception.
- The limit is 16 MiB, some 80,000 songs. A bigger file is refused as not being a copy, without reading the rest. `readNBytes` of a stream needs
  Android 13: the loop is written by hand.
- `app` must be `Blaster`, and `format` a number from 1. With `format` above 1 the answer is "newer", also if the rest cannot be understood.
- `favorites`, `playlists`, each `name` that is not blank and each `path` are required; `title`, `artists` and `album` are not. Any other name is
  skipped with `skipValue`. After the end there must be nothing.
- Every exception of the reader is caught: `IOException`, `IllegalStateException` and `NumberFormatException`. From the source, also
  `SecurityException` and whatever the other app throws.

**Saving (step 4)**

- Favorites are kept newest first by their `id`, so the list is written backwards, as `toggle` does with several.
- `running` goes back to false whatever happens.
- The log says how many songs, how many were not found and the milliseconds, never a name.

**Screen (step 5)**

- The picker is opened with `*/*`: WhatsApp and others save a JSON with any type (REQ-2).
- Import does not look at `anything`, which dims Export (REQ-3).
- No lasting permission is taken on the file (NFR-4).
- The Spanish plural needs its `many` form ("No se encontraron %,d de canciones"), as the others in `values-es`, or lint fails. Counts are written
  with `%,d`, as in the rest of the app.

## Skills

**None.** The feature adds no dependency. The vendored `android-intent-security` was looked at: it is about components other apps can call, and
this adds none.

## Surface Freeze

- **An intent filter to open a copy from another app**: out of the spec.
- **A persisted permission on the file**, or a storage permission: the picker is enough.
- **A dependency** for JSON, also for the tests: Robolectric brings the real `JsonReader`.
- **A dialog** to confirm, to preview or to choose: out of the spec.
- **A bar or a text of progress**: the dimmed button is enough for 3 seconds.
- **Looking for greyed songs by their data after a scan**: only an import does it.
- **Format 2**: the export does not change.
- **Strings**: only the eight of the spec.

## Data Model

**None.** The queries are new and the tables are not: `PlaylistDatabase` stays at the version it has, with no migration. Spec `034` does raise it, and
the two do not collide.

## Risks

| Risk | How it fails | Mitigation |
| :-- | :-- | :-- |
| A song matched to another | Silent: a playlist plays the wrong recording | Title, artists and album must all be equal; tests with a live version and the same title in two albums |
| Greyed duplicates | Silent: every import makes the playlist longer | The joining is tested by doing it twice, and before and after the scan |
| Songs on the SD card taken for lost while it is out | Silent: places changed for a file elsewhere | The rule of the last queue; a test with the folder out of reach; AC-10 |
| Favorites backwards | Silent: the order is lost | A test through the real database, on an empty one and on one with favorites |
| Half an import saved | Silent: some playlists missing | One transaction; a test where the database refuses a song halfway, with Favorites already written |
| The process ends while the picker is open | The file comes to an app just started, with no library yet | `LibraryStore.read()` waits for it; checked on the phone |
| The library read is old | Songs just scanned come in greyed | It is built again for each import, not taken from the screen |
| A strange file | The app closes | The limit, a reader that does not call itself, and tests with a song, an empty file, a cut copy and 100,000 nested lists |

**A limit that stays**: the export leaves out the album of a song whose folder had been removed from Folders. Such a song has its title and artists in the copy
but no album, so it is not found by its data and stays greyed.

**A difference from the spec's wording**: if a file was deleted and its folder is out of reach now, its path is treated as out of reach, not as lost, because
that is what the last queue does. Importing again with the folder back puts it right.

## Tests

- `ImportCopyTest.kt`, on the JVM, defends against songs that are lost, repeated, out of order or changed for others after an import. By its path; by its
  data in another folder; the same title in two albums; several equal, and the one with the same file name; folder out of reach; file gone;
  folder removed; "Unknown artist" and "Artista desconocido"; no album; joining, twice, with greyed ones before and with the song found
  already there; a playlist called Favorites or favoritos; names that differ in case and accents; an empty playlist; the count of songs not found.
- `ImportFileTest.kt`, on Robolectric, defends against a good copy refused, a bad one accepted and an import saved by half. What `copyText` writes is read
  back equal, with the names of `024`, NFR-7; unknown fields are skipped; each refusal of REQ-13 and REQ-14, with `compilation.opus` as the song;
  a source that throws; and through a real `PlaylistDatabase`: the order of Favorites, a second import that changes nothing, and a trigger that refuses a
  song of the last playlist, after which nothing has changed and the failure is told.

No tag is read, so no new fixture is owed (Article IX).

## Verification

```bash
bin/test
bin/lint
bin/build
bin/install
```

Then the Check of Article II, and the merged manifest compared with that of `master` (AC-13).

On the phone, on Soundwave, with a few songs in `music dev` and the copies pushed there through `bin/adb`:

1. Two favorites and the playlists "Road" and an empty one. The copy is taken with `run-as` from `cache/export/` and put in `music dev`. Clear
   Soundwave's data, add the folder, scan and import: all is there, in order, and the notice says `Copy imported.` (AC-1).
2. "Road" with A and B, and a copy whose "road" has B and C: A, B, C. Again: the same (AC-2).
3. Move the songs to another subfolder of `music dev`, scan and import: they sound, and none is twice (AC-3).
4. Clear the data and import with no folder: greyed and counted. Move the songs, add the folder, scan and import again: none is greyed (AC-4).
5. A copy with a path and a title that do not exist: `1 song was not found.` (AC-5).
6. Choose a song, another JSON, an empty file, half a copy and a copy with `"format": 2`: the notice of each, and nothing changed (AC-6, AC-7).
7. With music playing, import; then open the picker and go back: the music and the queue go on, and there is no notice (AC-8).
8. The copy named `copy.txt` (AC-9).
9. A copy with 2,000 made-up paths: the milliseconds in `bin/logcat`, under 3,000 (NFR-7). Soundwave's library is small, so the time with the
   user's 5,941 songs is left for the user.
10. With the picker open, `bin/adb shell am kill com.dientuki.blaster.dev`, then choose the copy: it is imported.
11. Take out of `music dev` every file put there.

For the user, in `docs/pending.md`: AC-10, with the SD card out; and an import in Blaster itself, with the whole library and a copy kept in Drive or sent
by WhatsApp.
