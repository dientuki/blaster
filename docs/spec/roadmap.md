# Roadmap

The order in which features are specified and built. It comes from `docs/discovery.md` § "Proposed
spec order", with two additions: the playlist from a song (2026-12-23) and the navigable interface
(2026-12-24), which was built before the tag reader and renumbered what follows. Specs written
before that date use the old numbers. Loudness measurement took 004 the same day, when its spec was
written, and moved the rest one place. Playing the library was added last, as 010, to avoid
renumbering again. Each entry becomes a `features/NNN-slug/` directory through `/specify`. The
numbers are planned, not reserved: a spec takes the next free number when it is created.

The numbers are not the build order from 004 on. That order is 005, 006, 010, then 004 and 007 in
either order, 008 and 009.

| # | Feature | Depends on |
| :-- | :-- | :-- |
| 001 | Skeleton and playback | — |
| 002 | Navigable interface | 001 |
| 003 | Opus tag reader | — |
| 004 | Loudness measurement | 003, 006, 010 |
| 005 | Library folders | 002 |
| 006 | Library scan | 003, 005 |
| 007 | Library views | 006, 010 |
| 008 | Playlists | 007 |
| 009 | Playlist from a song | 007, 008 |
| 010 | Play the library | 001, 003, 006 |
| 011 | Widget fix and customization | 002 |

## 001 — Skeleton and playback

The Gradle project, the Docker build and the `bin/` wrappers, and a `MediaSessionService` that
plays one short `.opus` clip shipped in the APK, with its media notification. It proves the
toolchain end to end (build in the container, install on the phone) and lays down the playback
service that 002 builds on.

## 002 — Navigable interface

Every screen of `docs/mockup/index.html` on the phone, filled with made-up music; whatever song is
chosen, the bundled clip sounds. It also builds the home widget and the lock screen activity, which
had their own entries: nothing of them is left to build beyond real covers (007).

## 003 — Opus tag reader

A pure Kotlin parser for `OpusTags`: multi-valued Vorbis comments, the embedded cover
(`METADATA_BLOCK_PICTURE`) and the R128 gains. It needs no Android, so it is tested on the JVM
against real files filed by Perceptor. It also checks that playback applies the header output gain,
moved here from 001 on 2026-12-24. It is the reason the app exists: `MediaStore` flattens
these tags.

## 004 — Loudness measurement

Measures the loudness of the songs whose files carry no R128 gain, in the background, while the
phone is locked and charging, and keeps the results in the database. It needs the library in Room
(006) and real music playing (010), so it is built after them. It only measures: 010 uses the
results.

## 005 — Library folders

Add, list and remove library folders through the SAF picker, with persistable read-only
permissions, on internal storage or the SD card. Each folder shows whether it is connected.

## 006 — Library scan

Walks the folders with `DocumentsContract`, parses each file with the 003 reader and fills Room
(tracks, albums, artists, genres and their link tables). The first scan shows progress; later
scans re-parse only new or changed files. Tracks on a removed SD card become unavailable, never
deleted.

## 007 — Library views

Artist, album and genre views, each in grid or list and always listing albums; album detail and
the play queue. This is the first version usable as a daily player. The screens already exist from
002: this replaces their made-up music with the library, and brings real covers to the lock screen
and the widget.

## 008 — Playlists

Reads the `.m3u8` playlists Perceptor already puts in the device folder. Creating playlists in
the app is optional and may be left out. Shuffle and the "Random album" choice of 002 are enabled
for albums and playlists only; 002 tells an album queue by all its songs sharing one album, so this
spec has to tell a playlist queue apart and enable both for it.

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

## 010 — Play the library

Continues 001, whose service only plays the bundled clip: each song plays its own file from the
library folders. It defines what happens when a file is missing or damaged, or its SD card is out.
It also levels the volume with the R128 gains, those in the files and those 004 measures; a song
with no gain plays at its own level, so levelling is heard as 004 measures songs.

## 011 — Widget fix and customization

Added on 2026-12-24, when the widget showed "Problem loading widget" while 006 was being checked. It
fixes that and changes how the widget looks: text, more shapes and another background.

## Later

Own one-way sync from Perceptor in place of Syncthing-Fork. Not for the first version; see
`docs/discovery.md` § "Later: own sync instead of Syncthing-Fork".
