# Roadmap

The order in which features are specified and built. It comes from `docs/discovery.md`
§ "Proposed spec order", except 009, which was added on 2026-12-23; each entry becomes a `features/NNN-slug/` directory through `/specify`.
The numbers are planned, not reserved: a spec takes the next free number when it is created.

| # | Feature | Depends on |
| :-- | :-- | :-- |
| 001 | Skeleton and playback | — |
| 002 | Opus tag reader | — |
| 003 | Library folders | 001 |
| 004 | Library scan | 002, 003 |
| 005 | Library views | 004 |
| 006 | Playlists | 005 |
| 007 | Home widget 2x2 | 001 |
| 008 | Lock screen | 001 |
| 009 | Playlist from a song | 005, 006 |

## 001 — Skeleton and playback

The Gradle project, the Docker build and the `bin/` wrappers, and a `MediaSessionService` that
plays one short `.opus` clip shipped in the APK, with its media notification. It proves the
toolchain end to end (build in the container, install on the phone) and lays down the playback
service that 007 and 008 build on.

## 002 — Opus tag reader

A pure Kotlin parser for `OpusTags`: multi-valued Vorbis comments, the embedded cover
(`METADATA_BLOCK_PICTURE`) and the R128 gains. It needs no Android, so it is tested on the JVM
against real files filed by Perceptor. It also checks that playback applies the header output gain,
moved here from 001 on 2026-12-24. It is the reason the app exists: `MediaStore` flattens
these tags.

## 003 — Library folders

Add, list and remove library folders through the SAF picker, with persistable read-only
permissions, on internal storage or the SD card. Each folder shows whether it is connected.

## 004 — Library scan

Walks the folders with `DocumentsContract`, parses each file with the 002 reader and fills Room
(tracks, albums, artists, genres and their link tables). The first scan shows progress; later
scans re-parse only new or changed files. Tracks on a removed SD card become unavailable, never
deleted.

## 005 — Library views

Artist, album and genre views, each in grid or list and always listing albums; album detail and
the play queue. This is the first version usable as a daily player.

## 006 — Playlists

Reads the `.m3u8` playlists Perceptor already puts in the device folder. Creating playlists in
the app is optional and may be left out.

## 007 — Home widget 2x2

A Glance widget with the cover, previous, play/stop and next, updated by the playback service.

## 008 — Lock screen

A custom activity shown over the lock screen with the cover centered and the controls, launched
through a full-screen intent notification while music plays. Android 11 dropped the full-screen
album art, so the stock media card is not enough.

## 009 — Playlist from a song

Builds a playlist of similar tracks from one chosen song, using only the library on the device and
the tags already in Room; no network. Similarity comes from shared genres, weighted by their
position in the file (Perceptor writes them most voted first) and by how rare each genre is in the
library, so sharing only "Rock" counts for little. Close years and shared artists adjust the score.
Tracks under a minimum score are left out, even if the playlist ends up short: a song by Árbol must
not bring in "Enter Sandman". A cap per artist and some randomness keep it varied.

Known limit: Perceptor assigns genres per album (or inherits them from the artist) and copies them
to every track, so a ballad on a metal album still counts as metal. Tracks with no genre need a
defined behaviour in the spec.

## Later

Own one-way sync from Perceptor in place of Syncthing-Fork. Not for the first version; see
`docs/discovery.md` § "Later: own sync instead of Syncthing-Fork".
