# <img src="docs/icon.png" alt="" width="64" align="absmiddle"> Blaster

**Your music, on your phone, filed the way you tagged it. No account, no ads, no internet.**

Blaster is an Android music player for people who keep their own music files. Point it at a folder,
on the phone or on an SD card, and it plays your Opus, MP3, FLAC and M4A files.
See it at **[dientuki.github.io/blaster](https://dientuki.github.io/blaster/)**.

<p align="center">
  <img src="docs/screenshots/home.webp" alt="Home, with what was played last, the mixes and the albums added last" width="30%">
  <img src="docs/screenshots/now-playing-moving.webp" alt="Now playing, with the cover, its glow and the visualizer" width="30%">
  <img src="docs/screenshots/albums.webp" alt="The albums of the library as a grid" width="30%">
</p>

## Why it exists

You spend time getting your library right: a song with three artists has three artists, an album
belongs to more than one genre. Then you copy it to your phone, and the player keeps the first
artist, or glues all three into one that doesn't exist.

That happens because many players rely on Android's own music index, which keeps a single value per
tag. Blaster reads the files itself, so **a song by three artists shows up under all three**.

## What you get

- **A library that respects your tags.** Browse by artist, album, genre, decade or track, as a grid or a list, sort it by
  name, year or date added, and search it as you type. Choose which tabs you see and in which order.
- **Messages won't turn your music down.** Turn on Mute notifications in Settings and they stay silent while you listen;
  calls and alarms still sound.
- **A Home that is yours.** What you played last, the albums you added last, a few at random, and up to
  eight mixes made from your own library: a genre, a decade, the artist of the day, what you have on repeat,
  what you have never played. Your most used playlists are there too, and pulling down refreshes it.
- **Radio without the internet.** Start from a song, an album, an artist, a genre or a decade, and Blaster keeps
  adding similar songs from your own library. A rare genre in common counts for more than both being "Rock".
- **Even volume.** Songs play at a matching level, so you don't reach for the volume button. Blaster measures the ones
  that carry no loudness information while the phone is locked and charging, and never writes to the files.
- **Crossfade that knows when to stay out.** Songs blend into each other for 1 to 12 seconds, while
  albums played in order are left as they were recorded, with no gap between their songs.
- **A queue you control.** Shuffle an album, an artist or the whole library, drag songs to reorder them, swipe one
  out, undo it, or save it all as a playlist. Choose what follows the last song: stop, its whole album, similar songs,
  a random album or the queue again.
- **It picks up where you left off.** The last queue is there when you come back, paused at the same spot.
- **Favorites and playlists**, reordered by dragging, each with a cover made from those of its songs. Swipe a song to add it to
  Favorites, or hold to select several and act on them all.
- **Smart playlists.** Write the rules, and the playlist finds its songs by itself.
- **What you really listen to.** The artists, albums, genres and songs you heard most in a month, a year or all time,
  counted on your phone and kept there.
- **Your playlists are yours to take.** Share one as a `.m3u8` file, bring in one made by another player, or save a
  copy of them all and bring it back on another phone.
- **A sleep timer.** The music pauses after a time, at the end of the song or at the end of the queue.
- **Sound where you want it.** See which output is in use and choose another. Turn the volume down to zero and the music
  waits for you, and it can fade when you pause, play or change the output.
- **Some eye candy.** Bars that move with the music, a glow taken from the cover and a comet that crosses it. Turn off
  what you don't want, or let the battery saver do it.
- **Controls where you need them.** A full-cover lock screen, a home screen widget that adapts to
  the size you give it, and your smartwatch.
- **SD card friendly.** Take the card out and its songs turn grey. Put it back and they return, with
  your playlists intact.
- **English and Spanish**, following the language of the phone.

<p align="center">
  <img src="docs/screenshots/artists.webp" alt="The artists of the library as a grid, each with its count of albums and songs" width="30%">
  <img src="docs/screenshots/playlists.webp" alt="Favorites and the playlists, with covers made from their songs" width="30%">
  <img src="docs/screenshots/album.webp" alt="An album with its songs, some by several artists" width="30%">
</p>

<sub>The music in these pictures is made up, and the covers are CC0 works:
[credits](docs/screenshots/README.md).</sub>

### What it will never do

- **Touch your files.** Blaster only asks for read access. It cannot edit, move or delete your music.
- **Go online.** It has no internet permission. Android's own backup, if you have it on, may carry your favorites,
  playlists and settings, and never what you have listened to.

## Status

Blaster is in active development, and I build it for my own phone and a library of about 6,000 songs.
It is in beta: **[download the signed APK from Releases](https://github.com/dientuki/blaster/releases)**
and open it on your phone, or [build it yourself](#build-it).

| | |
| :-- | :-- |
| **Built and tried on a phone** | Library, sorting and search, the four formats, playback, gapless albums, crossfade, the queue, Home and its mixes, playlists and their import and export, smart playlists, favorites, statistics, radio, sleep timer, muting notifications, the choice of audio output, visualizer, lock screen, widget |
| **Built, waiting for a last check on a phone** | The Spanish texts, and measuring the volume in the background |
| **Still to be checked on a phone** | Taking the SD card out, restarting and calls, tried so far on an emulator, and most of the watch. The full list is in [`docs/pending.md`](docs/pending.md) |
| **Next** | A clearer first use, and Google Play: the steps are in [`docs/roadmap.md`](docs/roadmap.md). Later, more languages |

It needs Android 11 or later.

## How it is made

Kotlin, Jetpack Compose, Media3 (ExoPlayer), Room and Glance, in a single Gradle module.

```mermaid
flowchart LR
    Files[Music folders<br/>read-only] --> Scan[Scanner]
    Scan --> Tags[Tag readers<br/>pure Kotlin]
    Tags --> Library[(Library<br/>Room)]
    Library --> UI[Compose UI]
    Library --> Service[Playback service<br/>Media3]
    Personal[(Favorites, playlists,<br/>last queue, history)] --> UI
    Personal --> Service
    UI --> Service
    Service --> Outside[Widget, lock screen,<br/>watch]
```

The parts I find most interesting:

- **Tag readers written from scratch.** Four file formats, no tag library and no Android code, so they are
  tested on a plain JVM against real audio files.
  [`tags/`](app/src/main/java/com/dientuki/blaster/tags)
- **Rules kept apart from Android.** What to scan, what counts as similar, what goes in a mix and when to crossfade
  are plain Kotlin: see [`ScanPlan.kt`](app/src/main/java/com/dientuki/blaster/ScanPlan.kt),
  [`Radio.kt`](app/src/main/java/com/dientuki/blaster/Radio.kt),
  [`Mixes.kt`](app/src/main/java/com/dientuki/blaster/Mixes.kt) and
  [`Crossfade.kt`](app/src/main/java/com/dientuki/blaster/Crossfade.kt).
- **Scans that skip what they know.** The first scan of my library takes 6 to 8 minutes. Later ones
  read only the files that are new or have changed.
- **Two databases, on purpose.** The library can always be rebuilt from the files. Favorites,
  playlists and what you have heard cannot, so they live apart and survive when the library is wiped.
- **Two players behind one session.** Crossfade alternates between two ExoPlayers, while Android, the
  widget and the watch see a single one.
  [`Crossfader.kt`](app/src/main/java/com/dientuki/blaster/Crossfader.kt)
- **Promises checked by the build.** `bin/build` fails if the internet or a storage permission reaches
  the release manifest, even through a dependency.
- **The same scripts everywhere.** GitHub Actions runs the tests, the lint and the build on every pull request
  through the same `bin/` commands I use, and a version tag builds, signs and publishes the APK.
  [`docs/releasing.md`](docs/releasing.md)

### Specs first

Every feature starts as a written spec with acceptance criteria, then becomes a plan, a list of tasks,
and only then code. A short [constitution](docs/constitution.md) sets the rules nothing may break, and
each one says how to check it.

I write the code with AI agents (Claude Code) inside that process. The specs decide what gets built,
the tests cover the bugs that would fail silently, and a feature is closed only when I have seen it
work on a real phone.

To follow one feature from idea to code, start with [radio](docs/spec/features/009-radio/spec.md).
The scope and the reasons behind the stack are in [`docs/discovery.md`](docs/discovery.md).

## Build it

You need Docker with Compose, and nothing else: the JDK, the Android SDK and Gradle live in the image.

```bash
git clone https://github.com/dientuki/blaster.git
cd blaster
bin/build
```

Connect a phone with USB debugging on and install it:

```bash
bin/install
```

| Command | Does |
| :-- | :-- |
| `bin/test` | Runs the tests |
| `bin/lint` | Runs Android lint |
| `bin/logcat` | Shows the app's log from the phone |
| `bin/adb` | Runs `adb`, for example to pair a phone over Wi-Fi |
| `bin/emulator` | Runs an emulator with Android 11 or 17 in the container |

## About me

I'm Juan "Dientuki" Farias, a developer with a TypeScript and React background. I started Blaster
without knowing Kotlin, because the player I wanted didn't exist and a cross-platform framework would
have got in the way of the widget, the lock screen and background playback.

It shows how I like to work: start from a real problem, keep the scope small, write decisions down,
and be clear about what is finished and what isn't.

Blaster is the companion of [Perceptor](https://dientuki.github.io/perceptor/), my self-hosted media
stack, which prepares and tags the music I play here. Each works without the other.

If you'd like to work together or talk about either project, find me on
[GitHub](https://github.com/dientuki).

## License

Blaster is free software, licensed under the [GNU Affero General Public License v3.0](LICENSE)
(`AGPL-3.0-only`). You can use, study, modify and share it; if you distribute a modified version, or
run one as a service other people use over a network, you must offer them its source under the same
license.

The skills in `.claude/skills/` come from Google and Docker and keep their own licenses, included there.
