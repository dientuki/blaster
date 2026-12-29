---
title: Playlists as .m3u8 Files
spec_version: 0.3.0
created_at: 2026-12-28
last_updated: 2026-12-29
status: Approved
---

# SPEC: Playlists as .m3u8 Files (`spec.md`)

## Context & Goal

The copy of Favorites and the playlists (specs `024` and `035`) is a file that only Blaster reads. It is a good backup, but no other player
understands it, and Blaster understands no other player's playlists. Whoever comes from VLC has to make their playlists again by hand, and
whoever leaves cannot take them along.

Once this ships, the user brings in a playlist from a `.m3u8` file, the format nearly every player reads and writes, and shares any playlist
of Blaster as one. The case that started it is three playlists taken out of VLC, whose songs are `.mp3` files that may be here in another
format or another folder: what identifies a song is its path without the extension, or else its artist and title. The JSON copy stays as it is
and stays the backup: a `.m3u8` holds one playlist, and little about each song.

It widens the scope of `docs/discovery.md` on purpose. `docs/roadmap.md` left importing `.m3u` for after publishing and did not mention
exporting; `024` and `035` left both out. It is not "Perceptor's playlists" of `docs/discovery.md`, which shows the files of the device folder
by itself: here the user chooses a file, once.

## Requirements

What is marked as decided was decided by the user on 2026-12-28. An **entry** is a song as the `.m3u8` file names it: a path and, optionally,
an `#EXTINF` line before it with a length and a text, usually "Artist - Title". The words **lost** and **not lost** mean the same as in `035`.

### Functional Requirements

**Importing**

- [ ] **REQ-1 (Choose a file)**: A button in Playlists, beside that of a new playlist, must open Android's file picker, and the `.m3u8` or `.m3u`
      file chosen there must be imported as one playlist, whatever type the app that saved it gave it. Closing the picker must change
      nothing. Decided.
- [ ] **REQ-19 (From another app)**: Blaster must be offered by Android to open a `.m3u8` or `.m3u` file, and to receive one shared from another
      app, when that app says its type is a playlist's. Before importing it, a dialog must ask, since the order comes from outside; if a
      playlist with its name exists, the dialog of REQ-4 is the only one. It must work with Blaster closed, waiting for the library to load.
- [ ] **REQ-2 (Name)**: The playlist must be called as the file, without its extension. A file with no usable name must not stop the import.
- [ ] **REQ-3 (Order, once each)**: The songs must keep the order of the file. Entries that end up being the same song go in once, in the first
      of their places (`008`, REQ-5).
- [ ] **REQ-4 (Same name)**: If a playlist with that name exists, compared as in `008`, REQ-2, a dialog must ask whether to join them or make a
      copy, and nothing is saved until the user answers. Decided.
      - Joining puts the songs that are missing at the end, in the order of the file; those it had keep their place.
      - A copy is a new playlist with the first free number after the name, as in "Road (2)".
      - Cancelling imports nothing.
- [ ] **REQ-5 (The name of Favorites)**: A file called as Favorites is in the phone's language must never change Favorites: it is imported with
      " (2)" after its name, as in `035`, REQ-7.

**Finding each song**

- [ ] **REQ-6 (By its path)**: An entry must be found as the song whose path is the same. The extension is secondary: a song at the same path
      with another extension is the same song, and the exact one goes first when both exist. Decided. The path may be written
      - from the root of a storage, as in `Music/Artist/Album/01 Song.mp3`, whichever storage the song is in;
      - whole, as in `/storage/…` or `file://…`;
      - from the folder where the file was, when only one song of the library ends in that path;
      - with `\` instead of `/`.
- [ ] **REQ-7 (By artist and title)**: An entry not found by its path must be found as a song, available at that moment, with the same artist
      and title as its `#EXTINF` text, ignoring case. Decided. The artist may be all those of the song or only one of them. A " - " inside
      a name must not prevent it.
- [ ] **REQ-8 (Several match)**: If several songs match an entry, one with the same file name, extension aside, goes first, then the one whose
      length is closest to that of the entry. The same one must be chosen every time.
- [ ] **REQ-9 (Not found)**: A song found neither way must take its place in the playlist, greyed, as any missing song (`008`, REQ-14).
      Decided. It must recover by itself if a file appears at the path it was given.
      If its path does not say in which storage it is, as in `Music/…`, it is expected in the storage where most songs of that file were found
      and, with none, in that of the first library folder.
- [ ] **REQ-10 (Greyed songs put right)**: When a file is joined with a playlist that holds, greyed, a song that is now found, the song found
      must take that place, and no greyed duplicate may be left. If the song found is there already, the greyed one is taken out.
- [ ] **REQ-11 (Not a file)**: An entry that is a web address must be left out, and counted as not found: Blaster has no network.

**Exporting**

- [ ] **REQ-12 (Share a playlist)**: The screen of a playlist, and that of Favorites, must have a button that makes a `.m3u8` with its songs and
      opens Android's share sheet with it, where the user chooses WhatsApp, mail or any other app. Each row of Playlists, that of Favorites too,
      must offer the same in its options. Decided. Closing the sheet must change nothing and show no notice.
- [ ] **REQ-20 (Options of a playlist)**: Those options, which playlists did not have, must be Play, Shuffle, Play next, Add to queue, Rename, Export
      and Delete. The first four take the available songs of the playlist in its order. Delete asks first, as in `008`, REQ-12, and Favorites does
      not have it. Decided. Rename is that of `008`, REQ-16, which Favorites does not have either: added by the user on 2026-12-29.
- [ ] **REQ-13 (What it holds)**: The file must hold every song in the order of the screen, the greyed ones too, each with its length in
      seconds, its artists, its title and its path from the root of its storage, as in `Music/Artist/Album/01 Song.opus`. A song the
      library does not know carries its path, with its file name as the text and -1 as the length.
- [ ] **REQ-14 (Name of the file)**: The file must be called as the playlist, without the characters a file name cannot have. A name left with
      nothing usable must still give a file with a name.
- [ ] **REQ-15 (Nothing to export)**: With no songs, or while the library is not loaded yet, the button and Export must be dimmed and do nothing.

**What the user is told**

- [ ] **REQ-16 (Result)**: At the end of an import, a notice must name the playlist and, if any song was not found, say how many.
- [ ] **REQ-17 (Not a playlist)**: A file with no entries, or with nothing but web addresses, that is not text in UTF-8, or that is one of
      the `.m3u8` files used for streaming, must
      be refused whole, with a notice.
- [ ] **REQ-18 (Failure)**: If the file cannot be read, the changes cannot be saved or the export cannot be made, a notice must say so.

### Non-Functional & Operational Requirements

- [ ] **NFR-1 (Standard)**: The exported file must be extended M3U in UTF-8, with no line only Blaster understands. A line break inside a name
      must not break it, nor a path that starts with `#` be taken as a comment.
- [ ] **NFR-2 (Read what others write)**: A file with or without `#EXTM3U`, `#EXTINF`, a byte order mark, blank lines, other `#` lines or
      Windows line endings must be imported.
- [ ] **NFR-3 (There and back)**: Exporting a playlist and joining the file with it, with the library unchanged, must change nothing.
- [ ] **NFR-4 (All or nothing)**: An import must be saved whole or not at all, also if the app's process ends halfway, and must delete no
      playlist and no available song.
- [ ] **NFR-5 (Read-only)**: The file chosen must only be read, and Blaster keeps no access to it. An export writes only in the app's private
      storage. Nothing is written in a library folder (Article II).
- [ ] **NFR-6 (Only that file)**: The app that receives an export must be able to read that file and nothing else, and not to change it.
- [ ] **NFR-7 (No network)**: Blaster must fetch and send nothing itself (Article III).
- [ ] **NFR-8 (What sounds)**: Neither importing nor exporting may change what sounds or its queue.
- [ ] **NFR-9 (Any file)**: No file, however large or strange, may close the app, nor may what another app sends in the place of one: at worst it is
      refused.
- [ ] **NFR-10 (Fast)**: With the user's library of 5,941 songs, a file with 2,000 entries must be imported within 3 seconds, without the screen
      freezing.

## Interface

It is in spec `002`, the only source for the interface (Article XIV): REQ-18, REQ-57, REQ-60 and REQ-77, and its text table. All of it is drawn
in the mockup but the notices.

## Android Surface Delta

| Kind | Change | Article |
| :-- | :-- | :-- |
| Permission | None. The file picker and the app that sends a file give read access to that one file | II, III |
| Component | `MainActivity`, already exported, also accepts opening (`VIEW`) and receiving (`SEND`) a playlist file (REQ-19), and becomes `singleTask`, so that a file opened from another app does not start a second Blaster | VII |
| Dependency | None. The `FileProvider` of `024` hands over the exported file | X, XIII |
| Minimum API | Nothing above API 30 | IV |

Android 11 offers an app by the type the sender declares, not reliably by the file's name. An app that sends a `.m3u8` as a generic file will
not list Blaster, and offering it for every generic file would put it in the way of any other. The button of REQ-1 always works.

## User-Facing Text

Also in the table of spec `002`. Cancel uses `playlist_cancel` and Import `settings_import`, and Delete `playlist_delete_confirm`, which exist.

| Resource name | Text | Spanish | Shown when |
| :-- | :-- | :-- | :-- |
| `playlist_export` | `Export` | `Exportar` | Option in Playlists, and spoken description of the button of REQ-12 |
| `playlist_import` | `Import a .m3u8 playlist` | `Importar una lista .m3u8` | Spoken description of the button of REQ-1 |
| `playlist_import_confirm_title` | `Import %s?` | `¿Importar %s?` | Title of the dialog of REQ-19 |
| `playlist_import_confirm_text` | `It will be added to your playlists.` | `Se va a agregar a tus listas.` | The dialog of REQ-19 |
| `playlist_import_unnamed` | `Imported playlist` | `Lista importada` | Name of a playlist whose file has none (REQ-2) |
| `playlist_import_title` | `You already have %s` | `Ya tenés %s` | Title of the dialog of REQ-4 |
| `playlist_import_text` | `Add the missing songs to it, or make a copy?` | `¿Agregar las canciones que faltan o crear una copia?` | The dialog of REQ-4 |
| `playlist_import_join` | `Add` | `Agregar` | Button: join them |
| `playlist_import_copy` | `Make a copy` | `Crear una copia` | Button: a new playlist |
| `playlist_imported` | `%s imported.` | `Se importó %s.` | Notice: every song was found |
| `playlist_imported_missing` | `%1$s imported. %2$d song was not found.` / `%1$s imported. %2$d songs were not found.` | `Se importó %1$s. No se encontró %2$d canción.` / `Se importó %1$s. No se encontraron %2$d canciones.` | Notice: some were not (plural) |
| `playlist_import_invalid` | `This file is not a playlist, or it is damaged.` | `Este archivo no es una lista, o está dañado.` | Failure of REQ-17 |
| `playlist_import_failed` | `The playlist could not be imported.` | `No se pudo importar la lista.` | Failure of REQ-18, importing |
| `playlist_export_failed` | `The playlist could not be exported.` | `No se pudo exportar la lista.` | Failure of REQ-18, exporting |

## Data Model Changes

None. A greyed song is kept by its path, as today, so the artist and title of its `#EXTINF` are not kept: it shows its file name.

## Acceptance Criteria

On the phone, everything is done on Soundwave, with the songs and the files in `music dev` (Article XV).

- [x] **AC-1**: Given a `.m3u8` with the paths of three songs of the library, when it is imported, then there is a playlist called as the file,
      with the three in its order, they play, and the notice names it.
- [x] **AC-2**: Given a file whose paths end in `.mp3` and the same songs in the library as `.opus`, when it is imported, then none is greyed.
- [x] **AC-3**: Given a file whose songs are now in another folder, when it is imported, then they are found by artist and title.
- [x] **AC-4 (failure)**: Given a file with a song that is nowhere in the library, when it is imported, then the song is greyed in its place, the
      others play, and the notice says that 1 song was not found.
- [x] **AC-5**: Given "Road" with songs A and B, and `road.m3u8` with B and C, when it is imported, then the dialog asks. Adding leaves A, B and
      C; making a copy leaves "Road" as it was and a new playlist with B and C; cancelling changes nothing.
- [x] **AC-6**: Given a playlist with a greyed song, when the song is put in the library in another folder, scanned, and the same file is
      imported and joined, then the song plays in that place and is there once.
- [x] **AC-7 (failure)**: When a song file, an empty file or a streaming `.m3u8` is chosen, then the notice says it is not a playlist, and the
      playlists are as before.
- [x] **AC-8**: Given a playlist, when its export button is tapped, then the share sheet opens with one `.m3u8` called as the playlist. Closing
      it leaves the screen as it was. With an empty playlist the button is dimmed.
- [ ] **AC-9**: Given an exported file placed in the root of the storage that holds the music, when VLC opens it, then it plays the songs in
      order. For the user to do by hand (`docs/pending.md`): Article XV allows no file outside `music dev`.
- [x] **AC-10**: Given music playing, when a playlist is imported and another exported, then the music does not cut and the queue is the same.
- [x] **AC-11**: `bin/test` passes tests of REQ-3 to REQ-11, REQ-13, REQ-14, REQ-17 and NFR-1 to NFR-3, among them an artist or title with " - ",
      a song with several artists, and names with accents, emoji and line breaks.
- [x] **AC-12 (failure)**: `bin/test` passes a test in which saving fails halfway: nothing is saved and the caller is told.
- [x] **AC-13**: `bin/build`, `bin/test` and `bin/lint` exit 0, the merged manifest gains the filters of REQ-19, `singleTask` and no permission, and
      the Check of Article II returns nothing.
- [x] **AC-14**: Given Blaster closed, when a `.m3u8` is opened from Android's Files app or shared from another app that declares its type, then
      Blaster asks, and Import leaves the playlist there; Cancel changes nothing.
- [x] **AC-15 (failure)**: When another app sends something that is not a playlist under that type, or a file that can no longer be read, then a
      notice says so and Blaster does not close.
- [x] **AC-16**: In Playlists, Export in the options of a playlist and of Favorites shares the same file as the button of its screen. Play,
      Shuffle, Play next and Add to queue do with its songs what they do with an artist's.
- [x] **AC-17 (failure)**: Given a playlist whose songs are all greyed, when its options are opened, then only Rename, Export and Delete can be used.
- [x] **AC-18**: When Delete is chosen in the options of a playlist, then the dialog asks; Cancel leaves it and Delete takes it out of the list.
      The options of Favorites have no Delete.

## Out of Scope

- **Replacing the JSON copy.** It holds Favorites and every playlist at once, and the album and each artist of a song.
- **Perceptor's playlists.** Showing the `.m3u8` files of the device folder by themselves stays an entry of its own in `docs/discovery.md`.
- **Exporting every playlist at once.** The user chose a button in each one. The JSON copy takes them all.
- **Importing several files at once.** Each one may need the question of REQ-4.
- **Saving straight to a folder of the phone.** As in `024`: the app would write outside its own storage.
- **Being offered for every file.** Only for those whose type is a playlist's.
- **Importing from Settings, Backup.** That button stays for the JSON copy.
- **Other formats** (`.pls`, `.xspf`, `.wpl`) and `.m3u` files in old encodings.
- **Similar but not equal names.** A title written in another way stays greyed.
- **Keeping an imported playlist up to date with its file.** It is read once.
