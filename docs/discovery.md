# Blaster — discovery notes

Decisions taken on 2026-12-12, before any spec exists. The project will follow Spec Driven
Development (constitution → spec → plan → tasks → implement), the same flow as Perceptor.
Everything here is input for the constitution and the specs, not a spec itself.

## What it is

An offline Android music player. Its library is the music Perceptor sends to the phone (Perceptor
spec `156`, a device folder synced with Syncthing-Fork), but it plays any folder the user chooses.

## Scope

In:

- Plays Opus, honouring the full Opus standard: multi-valued Vorbis comments (`ARTISTS`,
  `ALBUMARTIST`, several `GENRE`…), embedded cover (`METADATA_BLOCK_PICTURE`), the header output
  gain and `R128_TRACK_GAIN` / `R128_ALBUM_GAIN`.
- Plays MP3 too, with ID3v2.3 or ID3v2.4 tags and `REPLAYGAIN_*` gains (added on 2026-12-24 by spec
  `012`).
- Plays FLAC too, with its Vorbis comments, its picture blocks and `REPLAYGAIN_*` gains (added on
  2026-12-24 by spec `013`).
- Plays M4A too, when its audio is AAC, MP3, Opus or FLAC, with its MP4 tags and `replaygain_*`
  gains; ALAC is left out (added on 2026-12-24 by spec `014`).
- Crossfade between songs, with a duration chosen by the user and a choice to leave albums alone (out at
  first for being the hardest part; added on 2026-12-25 by spec `017`).
- Views by artist, album and genre, each in grid or list. A category view always lists **albums**
  of that category, never loose tracks, except a genre, which also has a Tracks tab (2026-12-24).
- A Tracks view listing every song, sorting of the views, and a Settings screen (added on
  2026-12-24 by spec `002`, which delivers only their place in the interface).
- Playlists.
- Shuffle, a history of what was heard and a choice of what happens when the queue ends (added on
  2026-12-24 during spec `002`).
- Radio: a queue of similar songs from a song, an album, an artist or a genre, that goes on while there are any
  (added on 2026-12-25 by spec `009`).
- Measuring the loudness of the songs that carry no R128 gain, in the background, with the phone
  locked and charging (added on 2026-12-24 by spec `004`).
- The interface in English and Latin American Spanish, following the phone's language (added on 2026-12-27 by spec
  `030`).
- Notifications without sound or vibration while music plays, chosen in Settings (added on 2026-12-31 by spec `050`).
- A home-screen widget, 4x1 when added: cover, previous, play/stop, next.
- On the lock screen: the cover centered, with the controls.
- Library folders chosen by the user, on internal storage or an SD card.
- Controls from a smartwatch and other apps allowed to read notifications, and going on with the last
  queue where it was left (added on 2026-12-25 by spec `018`).
- A Home screen with what was heard last, the albums added last and some at random (added on 2026-12-25 by
  spec `019`). Pulling down on it looks for new songs and makes its mixes and random albums again (added on
  2026-12-29 by spec `039`).
- Mixes on Home, made from the tags and from what was heard, and a record of each time a song was heard,
  kept on the phone (added on 2026-12-25 by spec `016`).
- Gapless albums: Opus songs joined with no filler between them, and albums played in order levelled by their
  album gain (added on 2026-12-25 by spec `020`).
- A visualizer: bars that follow the sound, in the player and behind what plays in the lists (added on
  2026-12-26 by spec `028`).
- Search by name in Library and in a genre, each tab searching what it lists (added on 2026-12-26 by spec `022`).
- The sections of Home shown, and their order, chosen in Settings (added on 2026-12-26 by spec `023`).
- A copy of Favorites and the playlists, in one file sent through Android's share sheet (added on 2026-12-26 by spec
  `024`), and bringing it back (added on 2026-12-28 by spec `035`).
- Playlists brought from and taken to other players as `.m3u8` files (added on 2026-12-28 by spec `038`).
- Covers that fade from one song to the next (added on 2026-12-26 by spec `025`).
- Favorites, the playlists and the choices in Android's automatic backup, without what was heard (added on 2026-12-27 by
  spec `031`).
- The effects that move turned off by Android's battery saver (added on 2026-12-27 by spec `032`).
- A comet that crosses the ambilight, and a page in Settings to choose the effects that move (added on 2026-12-28 by spec `037`).
- The music pausing while the phone gives no sound, and going on by itself when it does (added on 2026-12-29 by spec `040`).
- A fade out on pause, a fade in on play and on a change of output, each chosen in Settings (added on 2026-12-29 by spec `040`).
- A sleep timer: the music pausing after a time, or at the end of the song or of the queue (added on 2026-12-29 by spec `041`).
- Smart playlists: the user makes rules, and Blaster finds the songs that meet them (added on 2026-12-29 by spec `042`).
- The playlists on Home, the most used first (added on 2026-12-29 by spec `042`).
- Statistics: what was heard most, by month, by year and in all, kept on the phone (added on 2026-12-29 by spec `043`).
- Editing the queue, and saving it as a playlist (added on 2026-12-30 by spec `044`).
- The audio output in use, shown in the player, and chosen for Blaster alone if the phone allows it (added on 2026-12-30 by spec `045`).
- Swiping a song to Favorites or out of a playlist, and acting on several songs, albums, artists or genres at once (added on 2026-12-30 by spec `046`).
- Browsing Library by decade, and playing one (added on 2026-12-30 by spec `047`).
- A header with the cover and the buttons for an artist, a genre and a decade, that shrinks as the list goes down, and a drawn cover of their own for albums (added on 2026-12-30 by spec `048`).
- The tabs of Library shown, and their order, chosen in Settings (added on 2026-12-30 by spec `049`).

Out:

- Anything beyond the list above.

## Target

- The phone runs **Android 11** (API 30). `minSdk = 30`; the app is for personal use, installed by
  hand (no Play Store policies apply).

## Stack

**Kotlin + Jetpack Compose + Media3 (ExoPlayer, `MediaSessionService`) + Room + Glance.**

The user knows no Kotlin yet and comes from TypeScript/React; the code will be written through
SDD. React Native and Flutter were rejected: the widget, the lock screen and background playback
are Android-only and must be written in Kotlin anyway, so a cross-platform layer would add a second
language and a bridge exactly where the hard parts are. No iOS is needed.

Rough mapping for the learning curve:

| Known | Equivalent |
| :-- | :-- |
| TypeScript | Kotlin (null-safety `?`, lambdas, `data class`) |
| React | Compose (`@Composable`, `remember` ≈ `useState`, `LaunchedEffect` ≈ `useEffect`) |
| Prisma | Room (annotated entities, typed queries, migrations) |
| `async/await` | coroutines (`suspend`, `Flow`) |

## Technical notes per requirement

### Opus playback

Media3 ships an Ogg/Opus extractor and Android 11 decodes Opus natively; the Media3 `libopus`
extension is the fallback if full control is needed. Verify that the header output gain is applied.

### Tags

Android's MediaStore flattens multi-valued tags (one artist, one genre), so the app reads tags
itself. For Opus this is small: the `OpusTags` packet is a Vorbis comment (~150 lines of parser),
the cover is a base64 FLAC picture block (~50 lines). R128 gains are applied as a volume
adjustment or an `AudioProcessor`. The parser is pure Kotlin, no Android, so it is unit-testable
on the JVM; fixtures should be real files filed by Perceptor (multi-valued `ARTISTS`,
compilations, `PERCEPTOR_*` tags).

### Library model

Room: `track`, `album`, `artist`, `genre`, plus link tables track↔artist and track↔genre for the
multi-valued tags. Each view is a query returning albums. Grid/list is `LazyVerticalGrid` vs
`LazyColumn`.

### Library folders (SAF)

- Chosen with `ACTION_OPEN_DOCUMENT_TREE`; a **persistable read-only** permission per folder,
  several folders allowed (internal + SD). No storage permission needed. Media3 plays the
  `content://` URIs directly.
- Android 11 limits: the picker refuses the **root** of internal storage and of an SD card, the
  `Download` folder, and **any app's `Android/data/`**. The user picks a subfolder.
- Syncthing-Fork writing to the SD card was verified by the user. Its folder must be outside
  `Android/data/` (check the path in Syncthing-Fork), otherwise no other app can read it on
  Android 11.

### Scanning

- Never `DocumentFile` (very slow): query `DocumentsContract` children directly, one query per
  folder returning name, size and mtime together.
- First scan may take tens of seconds for thousands of tracks: show progress. Afterwards
  incremental: re-parse only new files or changed size/mtime.
- SAF does not notify changes: rescan on app open and with a manual button.
- SD card removed: its tracks become **unavailable**, never deleted from the database (playlists
  and history survive). The permission is tied to the card's UUID, so the same card comes back on
  its own; another card is another folder.

### Playlists

Made in the app and kept in a Room database of their own, which outlives the library (specs `008` and
`015`). Reading the `.m3u8` files Perceptor's `156` device folder carries is left for later (below).

### Home widget (resizable, 4x1 declared)

- Glance (Compose for widgets). On Android 11 `targetCellWidth`/`targetCellHeight` do not exist
  (Android 12+): use `minWidth="110dp"` / `minHeight="110dp"`. Rounded corners are not automatic
  on 11; draw them in the layout.
- Buttons run a Glance `ActionCallback` that connects a `MediaController` and holds it for three
  seconds. Media button intents to the service, the first idea, only work for play when the service
  is not running: Media3 drops previous and next.
- The service pushes updates on track/state change.
- The cover crosses IPC with a memory cap: scale it down (~300 px) or it fails silently on some
  phones.
- Android 11 cannot fade or blur an image in a widget: with a song, one bitmap holds the cover, its fades,
  the ambilight and the round corners, and only text and buttons are views over it. With no song every colour
  comes from resources, so the launcher follows the theme with the app closed.
- A widget gets no focus, so `ellipsize="marquee"` never runs: the title moves by a `layoutAnimation`.

### Lock screen

- Android 11 removed the full-screen album art on the lock screen. The standard media card (small
  cover + controls, OEM-styled) comes free with Media3 but is not what is wanted.
- Wanted: a custom Activity with `setShowWhenLocked(true)`, cover centered, controls, swipe to
  unlock. Background activity starts are blocked since Android 10, so the playback service posts a
  notification with a **full-screen intent** while music plays. On Android 11
  `USE_FULL_SCREEN_INTENT` is a normal permission (the Android 14 restriction does not apply; on a
  future phone a sideloaded app can enable it in settings).
- Edge cases: unlocking with swipe or fingerprint without fighting the keyguard; never over an
  incoming call.

## Later: Perceptor's playlists

No spec yet. Reads the `.m3u8` files Perceptor puts at the root of the device folder, one per playlist,
and shows them beside the ones made in the app. They are never modified (Article II). It was part of
spec `008` until the user took it out on 2026-12-24.

## Later: going on when headphones are connected again

No spec yet. When the headphones in use are disconnected, the music pauses, and connecting them again would make it go on
from where it was. Musicolet and VLC do it. The user asked to note it down on 2026-12-31.

- Only if the disconnection is what paused it. After a pause of the user's, connecting headphones must start nothing.
- It goes against `001`, REQ-11, and `018`, NFR-5, which its spec has to change. `045` left it out for that reason.
- `040` already goes on when headphones are connected, but only while the music waits for sound.
- To decide: for how long after the disconnection it still goes on (10 minutes proposed), and whether it has a switch in
  Settings (proposed).

## Later: own sync instead of Syncthing-Fork

Not for the first version. Start with Syncthing + SAF as above.

- **Embedding Syncthing in the player** (as Syncthing-Fork does with the Go binary): 3–5 weeks,
  essentially rewriting Syncthing-Fork. Not recommended.
- **Own one-way sync** (recommended if done): Perceptor's `156` only ever sends an exact copy to
  the phone, so no two-way sync is needed.
  1. Perceptor exposes a per-device manifest (path, size, mtime, hash); it already computes this
     set for the hardlink folder.
  2. The player downloads what is missing (HTTP ranges, resumable) and deletes what is extra.
  3. WorkManager in the background, with "Wi-Fi only" / "charging only" constraints.

  About 1–2 weeks in the player plus a Perceptor spec.

  Gains: one app and one container fewer; files in the app's own SD folder
  (`getExternalFilesDirs`) with direct `File` access, no SAF and fast scans; the server can send
  normalized metadata (artists, genres, compilations) and playlists, making the tag parser a
  fallback.

  Costs:
  - Uninstalling the player deletes the music (app-specific folder); SAF with write permission
    avoids it, slower.
  - LAN only, unlike Syncthing's NAT traversal and relays.
  - HTTPS with Perceptor's local CA: apps ignore user CAs since Android 7, so the app must trust
    `ca.crt` through `network_security_config`.
  - On Perceptor: file download is REST, a second exception to its GraphQL-only rule (today only
    tus), so it needs a constitution amendment, plus a per-device token and replacing or
    rewriting `156`.
