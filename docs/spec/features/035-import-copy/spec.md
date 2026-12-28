---
title: Import a Copy of Favorites and Playlists
spec_version: 0.1.0
created_at: 2026-12-28
last_updated: 2026-12-28
status: Approved
---

# SPEC: Import a Copy of Favorites and Playlists (`spec.md`)

## Context & Goal

Blaster can make a copy of Favorites and the playlists (spec `024`), but it cannot read it. Whoever uninstalls the app, or moves to another
phone, has a file with their playlists in it and no way to bring them back. Android's automatic backup (spec `031`) covers part of that, but
the user neither sees it nor chooses it, and it leaves the songs greyed when the music is in another folder.

Once this ships, the user picks a copy with Android's file picker and its Favorites and playlists join those on the phone. Nothing already
there is lost. A song that is now in another folder, on another SD card or on another phone is found by its title, artists and album.

It is a line of stage 2 of `docs/roadmap.md`, and it widens the scope of `docs/discovery.md` on purpose: that document left bringing the copy
back out, and `024` put it off until a spec said what happens with playlists already there. This is that spec.

## Requirements

What the screen shows is in spec `002`, REQ-20, as Article XIV asks. This spec says how it behaves. What is marked as decided was decided by
the user on 2026-12-28.

A path is called **lost** here when the library has no file at it: it never knew it, the file is gone, or its folder was removed from
Folders. A song in a folder that is still listed but out of reach, such as one on an SD card taken out, is not lost.

### Functional Requirements

**Choosing the copy**

- [x] **REQ-1 (Choose a file)**: The "Import" button must open Android's file picker, and the file chosen there must be imported with no
      further question. Closing the picker without choosing must change nothing and show no notice.
- [x] **REQ-2 (Any copy can be chosen)**: A copy must be selectable whatever type the app that saved it gave it, and whatever its name is now.
- [ ] **REQ-3 (When it can be used)**: Import must work with no favorites and no playlists, when Export is dimmed. It must be dimmed while
      Favorites, the playlists or the library are not loaded yet, and while an import is under way.

**What joins**

- [x] **REQ-4 (Playlists)**: Each playlist of the copy that the phone does not have must be created with its name and its songs in the copy's
      order, also when it has no songs.
- [x] **REQ-5 (Same name)**: A playlist whose name the phone already has, compared as in `008`, REQ-2, must be joined with it: the songs it
      lacks go at its end, in the copy's order. Those it had stay, in their place, and the name on the phone stays as written. Decided.
- [x] **REQ-6 (Favorites)**: The songs of the copy's Favorites that are not there yet must go after those that are, in the copy's order. With
      no favorites on the phone, Favorites must end up in the order of the copy.
- [x] **REQ-7 (The name of Favorites)**: A playlist of the copy that is called as Favorites is in the phone's language, which `008` does not
      allow, must be imported with " (2)" after its name. A second import joins that same one.

**Finding each song**

- [x] **REQ-8 (By its path, then by its data)**: A song whose path is not lost must be imported as the song at that path. If the path is lost,
      it must be imported as a song of the library, available at that moment, with the same title, the same artists and the same album.
      Decided. If several match, one with the same file name goes first, and the same one must be chosen every time.
- [x] **REQ-9 (Not found)**: A song found neither way must take its place in the playlist or in Favorites with the path of the copy, greyed, as
      any missing song (`008`, REQ-14, and `015`). It recovers by itself if a file appears at that path. Decided.
- [x] **REQ-10 (Greyed songs put right)**: When a song of the copy is found by its data, and the playlist it goes to, or Favorites, already
      holds the lost path, the song found must take that place, so that no greyed duplicate is left. If the song found is also there already,
      the lost one is taken out. This is what lets a second import put right one made before the music was scanned, and what puts right a
      phone that Android's backup restored with the music in another folder.
- [x] **REQ-11 (Once each)**: Songs of the copy that end up being the same one must go in once, in the first of their places.

**What the user is told**

- [x] **REQ-12 (Result)**: At the end, a notice must say that the copy was imported and, if any song was found neither way, how many, each
      counted once.
- [x] **REQ-13 (Not a copy)**: A file that is not a Blaster copy, or that is damaged or cut short, must be refused whole, with a notice.
- [x] **REQ-14 (A newer copy)**: A copy whose format is newer than the ones this version knows must be refused whole, with a notice that asks
      to update the app. Format 1 must always be accepted (`024`, NFR-5), and what a copy holds beyond what this version knows is ignored.
- [x] **REQ-15 (Failure)**: If the file cannot be read, or the changes cannot be saved, a notice must say so.

### Non-Functional & Operational Requirements

- [x] **NFR-1 (All or nothing)**: An import must be saved whole or not at all, also if the app's process ends halfway.
- [x] **NFR-2 (Nothing is lost)**: An import must delete no playlist and no available song, and must not change the order of what was there.
- [x] **NFR-3 (Twice)**: Importing the same copy again, with the library unchanged, must change nothing.
- [x] **NFR-4 (Read-only)**: The file chosen must only be read, and once: Blaster keeps no access to it. Nothing is written in a library
      folder (Article II).
- [x] **NFR-5 (No network)**: Blaster must fetch nothing itself. A file in Drive or another cloud is handed over by that app (Article III).
- [x] **NFR-6 (What sounds)**: An import must not change what sounds, nor its queue, nor what was heard, nor the choices of Settings.
- [ ] **NFR-7 (Fast)**: With the user's library of 5,941 songs, a copy with 2,000 songs must be imported within 3 seconds, without the
      screen freezing.
- [x] **NFR-8 (Any file)**: No file, however large or strange, may close the app: at worst it is refused.
- [x] **NFR-9 (Another language)**: A song with no artist must be found although the copy was made with the phone in the other language, which
      writes "Unknown artist" in its own words (`030`).

## Android Surface Delta

None. Android's file picker needs no permission, and gives read access to the one file chosen.

## User-Facing Text

Also in the table of spec `002`. `settings_export` stays as the text of its button, and is no longer that of the row and the title.

| Resource name | Text | Spanish | Shown when |
| :-- | :-- | :-- | :-- |
| `settings_backup` | `Backup` | `Copia de seguridad` | Settings row and screen title, in the place of Export |
| `settings_import` | `Import` | `Importar` | Button |
| `import_text` | `Bring back a copy. It adds what is missing and deletes nothing. On a new phone, add your music folders and wait for the scan first.` | `Recuperá una copia. Agrega lo que falta y no borra nada. En un teléfono nuevo, primero agregá tus carpetas de música y esperá a que termine la búsqueda.` | Over the button |
| `import_done` | `Copy imported.` | `Copia importada.` | Notice: every song was found |
| `import_done_missing` | `Copy imported. %d song was not found.` / `Copy imported. %d songs were not found.` | `Copia importada. No se encontró %d canción.` / `Copia importada. No se encontraron %d canciones.` | Notice: some were not (plural) |
| `import_not_a_copy` | `This file is not a Blaster copy, or it is damaged.` | `Este archivo no es una copia de Blaster, o está dañado.` | Failure of REQ-13 |
| `import_newer` | `This copy was made by a newer Blaster. Update the app to import it.` | `Esta copia es de una versión más nueva de Blaster. Actualizá la app para importarla.` | Failure of REQ-14 |
| `import_failed` | `The copy could not be imported.` | `No se pudo importar la copia.` | Failure of REQ-15 |

## Data Model Changes

None.

## Acceptance Criteria

On the phone, everything is done on Soundwave, with the songs and the copies in `music dev` (Article XV).

- [x] **AC-1**: Given a copy with Favorites and two playlists, and the app's data cleared and its folder added and scanned again, when the copy
      is imported, then Favorites and both playlists are there, with their names and their songs in the same order, and the notice says
      `Copy imported.`
- [x] **AC-2**: Given "Road" with songs A and B on the phone, and a copy whose "road" holds B and C, when it is imported, then there is one
      "Road", with A, B and C. When it is imported again, then nothing changes.
- [x] **AC-3**: Given a copy, when its songs are moved to another subfolder of `music dev`, scanned, and the copy is imported, then the songs of
      its playlists can be played and none is greyed twice.
- [x] **AC-4**: Given the app's data cleared and no folder added, when a copy is imported, then its playlists are there with their songs
      greyed, and the notice counts them. When the folder with the songs, now in another place, is added and scanned and the copy is imported
      again, then no song is greyed.
- [x] **AC-5 (failure)**: Given a copy with a song that is nowhere in the library, when it is imported, then the song is greyed in its place,
      the others can be played, and the notice says that 1 song was not found.
- [x] **AC-6 (failure)**: When a song file, a JSON file that is not Blaster's, an empty file or a copy cut in half is chosen, then the notice
      says that it is not a copy or is damaged, and Favorites and the playlists are as before.
- [x] **AC-7 (failure)**: Given a copy whose format says 2, when it is chosen, then the notice asks to update the app and nothing changes.
- [x] **AC-8**: Given music playing, when a copy is imported, then the music does not cut and the queue is the same. When the picker is closed
      without choosing, then the screen is as it was and there is no notice.
- [x] **AC-9**: Given a copy saved as `copy.txt`, then the picker lets it be chosen and it is imported.
- [ ] **AC-10 (failure)**: Given the SD card out and a copy whose songs are on it, when it is imported, then they are greyed, the notice does
      not count them as not found, and they recover when the card is back. For the user to do by hand (`docs/pending.md`).
      Waiting on the user.
- [x] **AC-11 (failure)**: `bin/test` passes a test in which saving fails halfway: nothing of the copy is saved and the caller is told.
- [x] **AC-12**: `bin/test` passes a test that reads back what `024` writes, with the names of its NFR-7 (quotes, line breaks, emoji), and tests
      of REQ-4 to REQ-11, REQ-13, REQ-14 and NFR-9.
- [x] **AC-13**: `bin/build`, `bin/test` and `bin/lint` exit 0, the merged manifest does not change, and the Check of Article II returns nothing.

## Out of Scope

- **Choosing what to import, or seeing what the copy holds first.** The import only adds, so there is nothing to protect.
- **Undoing an import.** A playlist it created can be deleted by hand.
- **Replacing what is on the phone with the copy.** The user chose to join them.
- **Opening a copy from another app**, by tapping it in a file manager or sharing it to Blaster. It would add an entry to the manifest.
- **Finding greyed songs without a copy.** Only an import looks for songs by their data; a scan does not.
- **Songs that are similar but not equal**, such as one with a title written in another way. They stay greyed.
- **History, what was heard and the choices of Settings.** The copy does not hold them (`024`).
- **`.m3u` and `.m3u8` playlists.** They come after publishing, in `docs/roadmap.md`.
