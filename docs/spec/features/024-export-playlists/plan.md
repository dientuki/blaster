---
title: Export Favorites and Playlists — Implementation Plan
spec_version: 0.2.0
last_updated: 2026-12-26
status: Approved
---

# PLAN: Export Favorites and Playlists (`plan.md`)

## Approach

The screen is drawn and its counts are real; the button does nothing. Three pieces join it to a file:

1. **What the copy holds, pure Kotlin.** A function takes Favorites, the playlists, the library and the date, and gives the text
   of the file. The app needs to write JSON only here, and only objects, lists, texts and one number, so it is written by a
   few lines of our own.
2. **The file, whole or none.** It is written with another name in `cacheDir/export/` and renamed at the end, as `CoverFiles` does with a
   cover. The copies of before are deleted then.
3. **The share sheet.** `FileProvider` gives the file an address that only the app chosen can read, and Android's chooser is opened with it.

The format, version 1:

```json
{
  "app": "Blaster",
  "format": 1,
  "created": "2026-12-26T18:04:09-03:00",
  "favorites": [
    { "path": "1A2B-3C4D:Music/Los Cuarzos/01 Night Shift.opus", "title": "Night Shift", "artists": ["Los Cuarzos"], "album": "Night Shift" }
  ],
  "playlists": [
    { "name": "Road", "songs": [{ "path": "1A2B-3C4D:Music/gone.opus" }] }
  ]
}
```

**Reused**: `Favorites.paths` and `Playlists.all`, already in the order shown; `Library.songAt`, which also finds songs of removed folders, and
`Library.album`; `app.notices` and `textOf` in `BlasterApp.kt`; the plural `song_count`.

**Rejected**:

- *`org.json`, which Android has.* In the JVM tests it is an empty shell that throws, so testing it would need a dependency, only for tests.
- *`kotlinx.serialization`.* A plugin and a library for one file with four shapes.
- *Declaring `androidx.core` in `libs.versions.toml`.* The app already uses it in five files through its other libraries.
- *`ACTION_CREATE_DOCUMENT` ("Save as").* Article II.

## New Concepts

- **`FileProvider`**: a component that lends a private file through a `content://` address, with a permission that ends by
  itself. Like a signed URL for one object of a private bucket.
- **`Intent.createChooser` with `ACTION_SEND`**: Android's share sheet. Like `navigator.share({ files: [file] })`.
- **`file_paths.xml`**: the list of folders `FileProvider` may lend. Like the `allow` list of a static file server.
- **`OffsetDateTime`** and **`LocalDate`**: a moment with its time zone, and a date alone. Like `Temporal.ZonedDateTime` and
  `Temporal.PlainDate`.

## Files

In `app/src/main/java/com/dientuki/blaster/` unless a path is given.

| File | New / Modified | What changes |
| :-- | :-- | :-- |
| `ExportCopy.kt` | New | Pure Kotlin: the text of the copy, its name, and the writing of the file with `java.io` |
| `ExportShare.kt` | New | What needs Android: makes the copy off the main thread, asks `FileProvider` for its address and opens the share sheet |
| `SettingsPages.kt` | Modified | `ExportScreen`: the button acts, is dimmed when REQ-6 says, and Favorites counts "86 songs" |
| `BlasterApplication.kt` | Modified | `Notice.ExportFailed` |
| `BlasterApp.kt` | Modified | Its text |
| `app/src/main/AndroidManifest.xml` | Modified | The provider, not exported, `grantUriPermissions`, authority `${applicationId}.export` |
| `app/src/main/res/xml/file_paths.xml` | New | One `cache-path`, `export/` |
| `app/src/main/res/values/strings.xml` | Modified | `export_failed` |
| `app/src/test/java/com/dientuki/blaster/ExportCopyTest.kt` | New | What the file holds, and that it is whole |
| `CLAUDE.md`, `docs/pending.md` | Modified | The new files and the state of the feature |

## Steps

1. `ExportCopy.kt`: the text and the name, with `ExportCopyTest.kt`. **`bin/test`** (AC-7)
2. In the same file, the writing, with its tests. **`bin/test`** (AC-5)
3. The provider in the manifest, `file_paths.xml`, `ExportShare.kt`, the notice and its string. **`bin/build`** (AC-8)
4. `ExportScreen`. **Phone** (AC-1 to AC-4, AC-6)
5. `CLAUDE.md` and `docs/pending.md`; the full pass.

Details that a step must not get wrong:

- **The authority carries the application id.** With a fixed one, Blaster and Soundwave cannot be installed side by side.
- **The library must be loaded.** `ExportScreen` reads `app.library`, not `LocalLibrary`, which is an empty library while it loads:
  exporting then would lose every title in silence. The button waits for the three (REQ-6).
- **`ClipData` and the read flag** go in the intent, and never the write flag, whose name Article II's Check looks for.
- **`artists` is the list**, never joined (Article V). The album is left out when the library does not hold it.
- **JSON escapes**: the quote, the backslash and every character below U+0020. Everything else goes as it is, in UTF-8.
- **One tap, one copy**: the button is dimmed while a copy is made.
- **Older copies** are deleted when the new one is ready, not after sharing: the other app may still be reading.

## Skills

**None.** The feature adds no dependency. The vendored `android-permissions-security` and `android-intent-security` apply to the provider and
are read before step 3.

## Surface Freeze

- **A storage permission, `openOutputStream` or `ACTION_CREATE_DOCUMENT`**: Article II.
- **A dependency** for JSON or for `FileProvider`, also as `testImplementation`.
- **A "Copy exported" notice**: the share sheet is the answer, and closing it says nothing (REQ-5).
- **An Import button**, disabled or not.
- **History, listens or settings in the file**: out, by the user's decision.
- **Strings**: only `export_failed`.

## Data Model

**None.**

## Risks

| Risk | How it fails | Mitigation |
| :-- | :-- | :-- |
| A name breaks the JSON | Silent: a copy that nothing can read, found out the day it is needed | Tests with exact text for every case of NFR-7; the file pulled from the phone is read with `python3 -m json.tool` |
| Exported before the library loads | Silent: a copy with paths only | The button waits, and AC-2 looks at the titles |
| Songs out of reach left out | Silent: a playlist shorter than it is | The copy goes through the saved paths, not through songs; a test, and AC-4 |
| The chosen app cannot read the file | An error in the other app | The grant goes in both `ClipData` and the flag; AC-2 with a real app |
| `FileProvider` misconfigured | The app closes on the tap | Only the phone shows it: AC-1. `ExportShare.kt` treats `IllegalArgumentException` as REQ-7 |
| No space left | A cut file | Written apart and renamed; `IOException` gives the notice (AC-5) |

The process killed with the share sheet open: the file stays in the cache, and the other app can go on reading it. Android may empty the
cache at any time; the next export makes the file again.

## Tests

`ExportCopyTest.kt` defends against a copy that is lost, short or unreadable without anybody knowing until it is needed:

- The whole text of a small copy, character by character.
- Favorites and playlists keep their order; an empty playlist is there.
- Quotes, backslash, line break, tab, U+0001, accents, Japanese and an emoji.
- A song with several artists gives them one by one; one that is not available is whole; one unknown carries only its path.
- The name of the file for a date.
- Writing where it cannot (a file in the place of the folder) throws and leaves no copy; a second copy replaces the first.

No fixture: no tag is read.

## Verification

```bash
bin/test
bin/lint
bin/build
bin/install
```

The Check of Article II, and the merged manifest: the provider is there, with no new permission.

On the phone, on Soundwave:

1. With two favorites and two playlists, Export: the share sheet shows `blaster-backup-` and today's date (AC-1).
2. The copy itself: `bin/adb exec-out run-as com.dientuki.blaster.dev cat cache/export/<name>`, read as JSON on the computer and compared with
   the screens (AC-2). `run-as` works on the debug build only.
3. Close the sheet: the Export screen is there and the music goes on (AC-3).
4. After clearing Soundwave's data: the button is dimmed (AC-6).
5. By the user: send it to a real app and open it there (AC-2), and export with the SD card out (AC-4). No agent sends anything from the
   user's accounts.
