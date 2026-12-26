# Roadmap

The order in which features are specified and built. It comes from `docs/discovery.md` § "Proposed
spec order", with two additions: the playlist from a song (2026-12-23) and the navigable interface
(2026-12-24), which was built before the tag reader and renumbered what follows. Specs written
before that date use the old numbers. Loudness measurement took 004 the same day, when its spec was
written, and moved the rest one place. The player was added last, as 010, to avoid renumbering
again. Each entry becomes a `features/NNN-slug/` directory through `/specify`. The numbers are planned, not reserved: a spec takes the next free number when it is created.

The numbers are not the build order from 004 on. That order is 005, 006 and 010 in either order, 007,
then 004, 015, 008 and 009. Favorites (015) goes before 008 by the user's decision on 2026-12-24.

| # | Feature | Depends on |
| :-- | :-- | :-- |
| 001 | Skeleton and playback | — |
| 002 | Navigable interface | 001 |
| 003 | Opus tag reader | — |
| 004 | Loudness measurement | 003, 006, 007, 010 |
| 005 | Library folders | 002 |
| 006 | Library scan | 003, 005 |
| 007 | Library views | 006, 010 |
| 008 | Playlists | 007, 015 |
| 009 | Radio | 007 |
| 010 | Player | 002, 003 |
| 011 | Widget fix and customization | 002 |
| 012 | MP3 support | 003, 006, 007, 010 |
| 013 | FLAC support | 012 |
| 014 | M4A support | 012 |
| 015 | Favorites | 007 |
| 016 | Mixes | 008, 009, 019 |
| 017 | Crossfade | 009, 010 |
| 018 | External controls | 008, 009, 010 |
| 019 | Home screen | 002, 006, 007 |
| 020 | Gapless albums | 003, 010, 017 |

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
(006) and real music playing (007), so it is built after them. The player of 010 already levels the
volume with the gains in the files; 004 brings it the measured ones.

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
and the widget. It also plays the files in the library folders in place of the demo clip, which is
deleted with the made-up music. The made-up playlists stay until 008.

Decided by the user on 2026-12-24 for that moment: when the folder of the current song is out of
reach, such as its SD card taken out, playback pauses with a notice and keeps the song, the queue
and the position, instead of skipping through the queue; it goes on only when the user taps play.

## 008 — Playlists

Playlists made in the app: created, filled with songs sent to one or several at once, reordered and
deleted; the made-up ones go away. Reading Perceptor's `.m3u8` files was taken out by the user on
2026-12-24 and is under "Perceptor's playlists" below. Playlists are kept with Favorites (015), in the database
that outlives the library, and a playlist's queue enables Shuffle and "Random album". Built on 2026-12-25;
what is left to check is in `docs/pending.md`.

## 009 — Radio

Plays songs similar to a song, an album or an artist, using only the library on the device and the
tags already in Room; no network. "Similar songs", when the queue ends, is the radio of the current
song. It makes a queue and not a saved playlist, by the user's decision on 2026-12-25, so it does not
depend on 008; it goes on adding songs while there are similar ones. Similarity comes from shared
genres, weighted by their position in the file (Perceptor writes them most voted first) and by how rare
each genre is in the library, so sharing only "Rock" counts for little. Close years and shared artists
adjust the score. Songs under a minimum score are left out, even if the radio ends up short: a song by
Árbol must not bring in "Enter Sandman". A cap per artist and some randomness keep it varied.

Known limit: Perceptor assigns genres per album (or inherits them from the artist) and copies them
to every track, so a ballad on a metal album still counts as metal. A song with no genre takes the
others by its artists.

## 010 — Player

What the player does beyond playing a clip: it levels the volume with the R128 track gain, goes on
with the next song when one is missing or damaged, and has an empty state for when nothing has been
chosen. A song with no gain plays at its own level. It is built and checked with the demo clip, so it
needs neither the folders nor the scan; 007 connects it to the real files.

## 011 — Widget fix and customization

Added on 2026-12-24, when the widget showed "Problem loading widget" while 006 was being checked. It
fixes that and changes how the widget looks: text, more shapes and another background.

## 012 — MP3 support

Added on 2026-12-24, outside the first scope, by the user's decision: Blaster reads, lists and plays
MP3 beside Opus, with a second pure Kotlin reader for ID3v2.3 and ID3v2.4.

## 013 — FLAC support

Added on 2026-12-24 by the user's decision: Blaster reads, lists and plays FLAC too. It reuses the
Vorbis comments of 003, and it comes after 012, which prepared the app for more than one format.

## 014 — M4A support

Added on 2026-12-24 by the user's decision, for the audio that programs take out of YouTube videos:
Blaster reads, lists and plays an M4A with AAC, MP3, Opus or FLAC audio, whole or in fragments, and
ignores ALAC. It comes after 012, which prepared the app for more than one format.

## 015 — Favorites

Added on 2026-12-24. A playlist that comes with the app and cannot be deleted, renamed or reordered: the
heart in the options of a song or an album puts songs in it and takes them out. It is built before 008,
and brings the first screen that shows the songs of a playlist, which 008 reuses. Its songs survive an
upgrade that wipes the library, and so do the playlists of 008.

## 016 — Mixes

Added on 2026-12-25. Fills the "For you" row of Home: eight mixes made from the tags and from what was
heard, which the app starts to keep between runs. Only that row, by the user's decision.

## 017 — Crossfade

Added on 2026-12-25 by the user's decision, against the first scope: the end of a song and the start of
the next one overlap for the seconds chosen in Settings, with a choice to leave albums alone.

## 018 — External controls

Added on 2026-12-25 by the user's decision: the buttons of a smartwatch work, a play from outside with
Blaster closed goes on with the last queue, and the app opens with that queue, paused.

## 019 — Home screen

Added on 2026-12-25 by the user's decision: Recently played, Recently added and Random show the user's
music in place of the made-up one. For you stays made up until the mixes of 016.

## 020 — Gapless albums

Added on 2026-12-25 by the user's decision, against the first scope: an Opus song ends where its file says,
without the filler after it, and an album played in order is levelled by its album gain. That gain needs
files that carry it, or 004, which measures it.

## 028 — Visualizer

Added on 2026-12-26 by the user's decision, against the first scope: bars that follow the sound in the
player and behind what plays in the lists. A first version came with the new player; this spec takes it to
the other lists, keeps its failures away from playback and stops its work while nobody sees it.

## Perceptor's playlists

Not numbered yet; it takes the next free number when its spec is written. Reads the `.m3u8` files
Perceptor puts at the root of the device folder, one per playlist, and shows them beside the ones
made in the app. They are never modified (Article II). It comes after 008, which it was part of until
2026-12-24.

## Later

Own one-way sync from Perceptor in place of Syncthing-Fork. Not for the first version; see
`docs/discovery.md` § "Later: own sync instead of Syncthing-Fork".
