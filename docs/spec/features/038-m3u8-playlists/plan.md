---
title: Playlists as .m3u8 Files — Implementation Plan
spec_version: 0.2.0
last_updated: 2026-12-28
status: Approved
---

# PLAN: Playlists as .m3u8 Files (`plan.md`)

## Approach

It follows the split of `024` and `035`: rules in pure Kotlin, and one class that touches Android and the database.

1. **The text.** `PlaylistFile.kt` turns a playlist into the text of a `.m3u8` and such a text into its entries. Both ways are in one file, so that
   there and back (NFR-3) is one test.
2. **The rules.** `PlaylistFinder.kt` finds the song of each entry, says where a greyed one is expected and chooses names.
3. **The import.** `PlaylistImport.kt`, held by `BlasterApplication`, reads the file, asks when it has to and saves in one transaction. The question
   is a state of that class, not of a screen: it survives turning the phone, and it is the same one whether the file came from the picker or
   from another app.
4. **From another app.** `MainActivity` gains two intent filters and hands the address of the file to that class. It becomes `singleTask`: today, a
   file opened from Files would start a second Blaster inside the task of Files.

**Reused**:

- `Song.path` is the document id, such as `primary:Music/A/01.opus` or `1234-ABCD:Music/A/01.opus`. What follows the `:` is the path that a `.m3u8`
  carries, and `FolderPath.of` already splits it.
- `joined()` and `FoundSong` of `ImportCopy.kt`, which put a found song in the place of a greyed one; `sameName`, `checkName`, `fileName`, `songsAt`.
- `LibraryStore.read()`, which gives the library and the folders out of reach also when the app has just started.
- `PlaylistDao.saved`, `create` and `rewrite`, `withTransaction`, `saving()` and the notices.
- `writeCopy` and the `FileProvider` of `024`; `readUpTo` of `ImportFile.kt`.
- `OptionsSheet`, `Option`, `PlayOption`, `ShuffleOption` and `QueueOptions`; and the `DeleteDialog` of `PlaylistScreen.kt`.

**Rejected**:

- *One Import button that tells a copy from a playlist.* The user chose a button in Playlists.
- *Media3's HLS parser.* It reads the streaming kind, which REQ-17 refuses.
- *A separate activity for the files of other apps.* It would have to pass its temporary access to the file on to `MainActivity`.
- *Filters by file name (`pathPattern`).* The address of a file from another app seldom holds its name.

## New Concepts

- **Intent filter with a type**: the manifest says "I can open this kind of file", and Android lists Blaster in "Open with" and in the share sheet. Like
  `file_handlers` and `share_target` in the manifest of a PWA.
- **`onNewIntent`**: how an activity already open receives a new order. Like the handler of a `message` event in a page that is already loaded.
- **`launchMode="singleTask"`**: one Blaster window at most; a second order goes to it. Like focusing the tab that is already open.
- **`CharsetDecoder` with `REPORT`**: decodes UTF-8 and fails on a wrong byte. `new TextDecoder("utf-8", { fatal: true })`.
- **`OpenableColumns.DISPLAY_NAME`**: asks the app that owns a file for its name. `File.name` of an `<input type="file">`.

## Files

In `app/src/main/java/com/dientuki/blaster/` unless a path is given.

| File | New / Modified | What changes |
| :-- | :-- | :-- |
| `PlaylistFile.kt` | New | Pure Kotlin: the text of a `.m3u8`, its entries, and the name of the file |
| `PlaylistFinder.kt` | New | Pure Kotlin: which song each entry is, where a greyed one is expected, and the names of REQ-2, REQ-4 and REQ-5 |
| `PlaylistImport.kt` | New | The reading, the question as a state, the saving, and the dialogs of `002`, REQ-77 |
| `ImportFile.kt` | Modified | `readUpTo` stops being private |
| `ExportCopy.kt`, `ExportShare.kt` | Modified | The writing takes what to do with older files; the share sheet, out of `shareCopy`, also serves a playlist and leaves Blaster out |
| `BlasterApplication.kt` | Modified | `playlistImport`, and the notices of REQ-16 to REQ-18 |
| `MainActivity.kt` | Modified | Takes the file of a `VIEW` or `SEND`, in `onCreate` and in `onNewIntent` |
| `app/src/main/AndroidManifest.xml` | Modified | The two filters and `singleTask` |
| `BlasterApp.kt` | Modified | The texts of the notices, the dialogs over Playlists, and what `PlaylistsScreen` needs to play |
| `PlaylistsScreen.kt` | Modified | The import button, and the options of each row, also by holding it |
| `CollectionOptions.kt`, `SongOptions.kt` | Modified | The sheet of a playlist; an option that can be dimmed; a sheet that takes a drawn cover; "Add to playlist" optional |
| `PlaylistScreen.kt` | Modified | The export button in the title bar, and `DeleteDialog` shared with Playlists |
| `app/src/main/res/drawable/ic_import.xml`, `ic_share.xml` | New | The two icons of the mockup |
| `app/src/main/res/values/strings.xml`, `values-es/strings.xml` | Modified | The strings of the spec |
| `app/src/test/java/com/dientuki/blaster/PlaylistFileTest.kt`, `PlaylistFinderTest.kt`, `PlaylistImportTest.kt` | New | See Tests |
| `CLAUDE.md`, `docs/pending.md`, `docs/roadmap.md` | Modified | The new files, the state and what is left to check |

## Steps

1. `PlaylistFile.kt` with its tests. **`bin/test`** (REQ-13, REQ-14, REQ-17, NFR-1, NFR-2)
2. `PlaylistFinder.kt` with its tests. **`bin/test`** (REQ-2 to REQ-11, NFR-3)
3. `PlaylistImport.kt` without its dialogs, the notices and the container, with the tests of the reading and the saving. **`bin/test`** (AC-12, NFR-4, NFR-9)
4. The import button and the dialogs. **`bin/build`, phone** (AC-1 to AC-7)
5. The sharing, the button of a playlist and the options of Playlists. **`bin/build`, phone** (AC-8, AC-16 to AC-18)
6. The filters, `singleTask` and `MainActivity`. **`bin/build`, phone** (AC-14, AC-15)
7. The whole pass on the phone and `bin/lint`. **Phone** (AC-10, AC-13)
8. `CLAUDE.md`, `docs/pending.md` and `docs/roadmap.md`.

Details that a step must not get wrong:

**Text (step 1)**

- Each song is `#EXTINF:<seconds>,<artists> - <title>` and its path. The artists are joined with ", ". With no known artist, only the title. Line
  breaks inside a name become a space. A path that starts with `#` is written with `./` before it.
- Reading: strict UTF-8 without its mark; any `\r\n`, `\n` or `\r`. A NUL or a line that starts with `#EXT-X-` refuses the file.
- A file with no `#EXTM3U` is taken only if every entry ends in the extension of an audio file. Without this rule Blaster's own JSON copy would come in
  as a playlist of nonsense.
- The seconds end at the first comma or space and may have decimals; anything else counts as unknown. An `#EXTINF` serves only the next path.
- `%20` is decoded only in `file://` addresses. In a plain path, `100% Hits` is a name.
- Limits: 4 MiB and 50,000 entries. Beyond them the file is refused.
- The file name loses `/ \ : * ? " < > |`, control characters and the dots and spaces at its ends, and is cut at 200 bytes without splitting a
  character. With nothing left it is `playlist.m3u8`.

**Finding (step 2)**

- Paths are compared without the storage and the extension, in Unicode's composed form (NFC) and ignoring case. `./` is dropped, `\` becomes `/`, and
  of a path with `..` only what follows the last one counts.
- `/storage/emulated/0/` and `/sdcard/` are `primary`; `/storage/<id>/` is that card. With a storage written, a song there goes before one elsewhere.
- The order is: the same path; the only song that ends in it; artist and title; not found. The first two take songs that are **not lost**, as in
  `035`; the third, only available ones.
- Among several, first the one already in the playlist being joined, then the same extension, the same file name, the closest length, and the lowest
  path. The first of these is what keeps NFR-3 when a file is in two storages.
- Artist and title are compared by building "artist - title" from each song, with all its artists and with each one, and never by cutting the text
  of the entry: that is what makes a " - " inside a name harmless. All the artists are tried joined by `, `, ` · `, `; ` and ` & `.
- An entry not found that has the path of a song already in the playlist is that song, whatever the storage. If not, its place is the storage of
  REQ-9.
- `replaces` is a greyed path of the playlist, lost, with the path of the entry in any storage.
- A web address is counted and left out. A file with nothing but web addresses is refused.

**Import (step 3)**

- The bytes are read at once, before any question: the access that another app gives ends with the activity.
- The names and the playlist are read again inside the transaction. If the playlist to join was deleted while the dialog was open, it is created.
- A second file that arrives with a question open takes its place. Nothing had been saved.
- The name is the display name, or else the end of the address, without `.m3u8` or `.m3u`; with neither, `playlist_import_unnamed`.
- The log says how many songs, how many were not found and the milliseconds, never a name.

**Screens (steps 4 and 5)**

- The picker is opened with `*/*`, as in `035`.
- The options of a playlist open also when all its songs are greyed. Play, Shuffle, Play next and Add to queue are then dimmed.
- Play and Shuffle go through `QueueKind.Playlist`, as those of its screen do.
- The playlists are written in `cache/export/playlists/`, where only files older than a day are deleted: sharing two in a row must not take the
  first from an app that is still reading it.
- The type sent is `audio/x-mpegurl`. `EXTRA_EXCLUDE_COMPONENTS` takes Blaster out of its own share sheet.
- Both Spanish plurals need their `many` form, or lint fails. The count is `%2$,d`.

**From another app (step 6)**

- The types are `audio/x-mpegurl`, `audio/mpegurl`, `application/x-mpegurl`, `application/vnd.apple.mpegurl`, `audio/x-m3u` and
  `audio/m3u`, for `VIEW` with `content` addresses and for `SEND`. Android compares them minding the case, but lint refuses a type
  with capitals, so `application/x-mpegURL`, the spelling of the streaming lists that Blaster refuses anyway, is left out.
- Only a `content://` address is taken, and never one of Blaster's own provider. With `file://` another app could make Blaster read its own private files.
- An order is taken once: not when the activity is made again (`savedInstanceState`), nor when Blaster is opened from the recent apps
  (`FLAG_ACTIVITY_LAUNCHED_FROM_HISTORY`).
- With `singleTask`, the lines of `onCreate` that close a second Blaster (`029`, REQ-4) are not needed and go away.

## Skills

The feature adds no dependency. `android-intent-security`, already vendored, applies for the first time: `MainActivity` takes orders from any app. What it
asks is met: no intent inside another is launched, the address is checked, and nothing is saved without the user's answer.

## Surface Freeze

- **A filter for `*/*`, `text/plain` or `application/octet-stream`**: Blaster would be offered for any file. The spec says no.
- **A storage permission, or a lasting one on the file.**
- **A dependency** to read playlists or to guess an encoding.
- **"Add to playlist" in the options of a playlist, Delete in those of Favorites, or a radio**: the user chose the six.
- **A column for the artist and title of a greyed song**: it would need a migration, and the spec says it shows its file name.
- **Strings**: only those of the spec.

## Data Model

**None.** `PlaylistDatabase` stays at its version, with no migration.

## Risks

| Risk | How it fails | Mitigation |
| :-- | :-- | :-- |
| Another recording is chosen by artist and title | Silent: a live version, or that of a compilation, plays | Only after the path fails; the same file name and the closest length first; tests with both. What is left was accepted by the user |
| A greyed duplicate on each import | Silent: the playlist grows | Tests that join twice, with the storage guessed wrong and with the song back |
| A path with accents written in the other Unicode form | Silent: songs greyed that are there | NFC on both sides, with a test |
| The order of another app is taken twice | A playlist asked again after turning the phone | The two conditions of step 6, checked on the phone |
| `singleTask` closes Android's picker when Blaster is opened again from its icon | The user has to open the picker again | Accepted; the pass checks that adding a folder and importing a copy still work, and the notification, the widget and the lock screen too |
| An app does not accept the type, or sends Blaster a generic one | The file is not sent, or Blaster is not offered | Left for the user with the real WhatsApp and mail (`docs/pending.md`); the picker always works |
| The process ends with the question open | The question is lost | Nothing was saved; the file is chosen again |

**Two limits that stay.** A greyed song for which the library now has another with the same artist and title is replaced on joining, also when
the file came from Blaster: REQ-10 asks for it, and doing it again changes nothing. And a playlist with a character that a file name cannot have comes back with another name.

## Tests

- `PlaylistFileTest.kt`, on the JVM, defends against a file that other players misread, or that Blaster reads short, with no error. The exact text of
  a playlist; line breaks, emoji and `#` at the start; each variant of NFR-2; what REQ-17 refuses, with `compilation.opus` as the song and what `copyText`
  writes as the JSON; the names of files.
- `PlaylistFinderTest.kt`, on the JVM, defends against a song greyed though it is there, or changed for another. Each way of writing a path; another
  extension; two storages; artist and title with " - " and with several artists; ties; the storage of a greyed one; there and back; joining twice; the
  names "Road (2)" and "Favorites (2)".
- `PlaylistImportTest.kt`, on Robolectric, defends against an import saved by half or without asking. When it asks and when it does not; cancelling; a
  trigger that refuses a song halfway (AC-12); a source that throws; addresses that are not `content://`.

No tag is read, so no new fixture is owed (Article IX).

## Verification

```bash
bin/test
bin/lint
bin/build
bin/install
```

Then the Check of Article II, and the merged manifest compared with that of `master`: two filters, `singleTask` and no permission (AC-13).

On the phone, on Soundwave, with a few songs and the `.m3u8` files in `music dev`:

1. Import three songs by path; the same written as `.mp3`; the same after moving them (AC-1 to AC-3).
2. One that does not exist: greyed and counted (AC-4). Put it in another folder, scan and import again with Add: in its place, once (AC-6).
3. "Road" with A and B, and `road.m3u8` with B and C: Add, Make a copy and Cancel. Turn the phone with the dialog open (AC-5).
4. A song, an empty file, a streaming list and a JSON copy (AC-7).
5. Export from the screen and from the options: the name in the share sheet, and the text through `run-as` in `cache/export/playlists/`. Close the sheet. An
   empty playlist (AC-8, AC-16).
6. The six options, with a normal playlist, a greyed one and Favorites (AC-16 to AC-18).
7. With music playing, import and export (AC-10).
8. Open a `.m3u8` from the Files app with Soundwave open, closed and stopped with `am force-stop`; Import and Cancel; then turn the phone and come back from
   the recent apps: it does not ask again (AC-14).
9. `bin/adb shell am start` with a `VIEW` whose address cannot be read, and one with `file://`: a notice or nothing, and no crash (AC-15).
10. What `singleTask` touches: add a folder, import a JSON copy, and open Soundwave from its icon, the notification and the widget.
11. A file with 2,000 made-up entries: the milliseconds in `bin/logcat`, under 3,000 (NFR-10).
12. Take out of `music dev` every file put there.

For the user, in `docs/pending.md`: AC-9, with VLC; sending a playlist through WhatsApp and mail, and opening one received there; NFR-10 with the whole
library; and the three playlists of VLC in Blaster itself.
