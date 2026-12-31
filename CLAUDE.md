# Blaster

An offline Android music player for Opus, MP3, FLAC and M4A files. Its main library is the folder Perceptor's spec
`156` sends to the phone through Syncthing-Fork, but it plays any folder the user chooses. It
exists because stock players flatten the multi-valued tags Perceptor writes.

`docs/discovery.md` holds the founding decisions: scope, stack, and the technical notes per
requirement. Read it before writing a spec. The scope is deliberately small; anything not listed
there is out until a spec adds it.

## Stack

Kotlin + Jetpack Compose + Media3 (ExoPlayer, `MediaSessionService`) + Room + Glance + WorkManager. Coroutines
and `Flow` for async, Coil for covers, DataStore for preferences. Tests are JUnit on the JVM; Robolectric (Android 11)
is for the database migrations and playback, with `room-testing` for the first and Media3's test utilities (a clock moved
by hand, players with no sound) for the second. None of them reaches the APK.
Room 2 (not 3: WorkManager, under Glance, already brings it) generates its code through KSP. No
dependency injection
framework: dependencies are built by hand in one application-level container (Article X).

`minSdk = 30`. The phone of record runs Android 11; every feature works there (Article IV). The
app is installed by hand, never through the Play Store.

The user knows TypeScript/React, not Kotlin yet. When explaining Kotlin or Compose, map it to the
TypeScript/React equivalent (`docs/discovery.md` has the table).

## Layout

| Path | Holds |
| :-- | :-- |
| `app/` | The single Gradle module |
| `app/proguard-rules.pro` | What R8 must keep in the release build, because it is created by its name (spec `011`) |
| `gradle/libs.versions.toml` | Every dependency and version |
| `bin/` | The only way to run anything (Article I); `lib.sh` is shared by the wrappers |
| `Dockerfile`, `compose.yaml` | The image with JDK 17, the Android SDK and Gradle, and its `build` and `adb` services |
| `Dockerfile.emulator` | On top of that image, the emulator with Android 11 or 17, one image each, built only when asked for (spec `031`) |
| `.github/` | CI (`ci.yml`) and the signed release of a `v*` tag (`release.yml`), which call `bin/`; and the landing page (`pages.yml`) |
| `docs/releasing.md` | Branches, versions and the release key |
| `docs/roadmap.md` | The four stages of version 2, up to Google Play, and what comes next; tick it when a line is done |
| `docs/index.html` | The landing page, in English and Spanish; `.github/workflows/pages.yml` publishes what `bin/page` makes of it to GitHub Pages, with its pictures and nothing else of `docs/` |
| `docs/screenshots/` | The pictures of the README, with made-up music, and the credits of their CC0 covers |
| `docs/spec/features/NNN-slug/` | One directory per feature spec |

`PlaybackBench.kt` starts the real `PlaybackService` for `PlaybackCrossfadeTest`, `PlaybackEditTest`, `PlaybackEndTest`, `PlaybackFailureTest`,
`PlaybackKeysTest`, `PlaybackOutputTest`, `PlaybackQueueTest`, `PlaybackSleepTest`, `PlaybackSoundTest` and `PlaybackStateTest` (specs `026`, `018`, `040`, `041`, `044` and `045`). `BlasterApplication` and
`PlaybackService` are `open` only for it: it replaces the loop that guards the main thread, which never ends in a test,
the scheduling of the background measuring and the builder of each player.

JVM tests are in `app/src/test/`, and the real `.opus` fixtures (Article IX) in its `resources/`:
five seconds of two songs as Perceptor filed them, a copy of one with R128 gains, and `real_end.opus`, the last
seconds of a third with the filler its end declares (spec `020`). The `.mp3`, `.flac` and
`.m4a` ones are those songs converted and, for the most part, tagged by Perceptor's own code, never filed by
it (specs `012`, `013` and `014`); `fragmented.m4a` and `lossless.m4a` (ALAC, ignored by the scan) come from
`ffmpeg` alone. `app/schemas/`
holds the exported Room schemas (Article VIII), of both databases. Any change to the database tables raises its version,
even while upgrades may wipe it: Room refuses to open a changed schema under the same number.
`PlaylistDatabase` is the exception to the wiping: a change to its tables ships a migration. `PlaylistMigrationTest`
demands that migration and its test data for each new version. The debug APK carries the exported schemas, which the
test reads from its assets; the release APK does not. It is at
version 9 (spec `044`), and no APK built before it may be installed over it. Nor may one built before spec
`017`: it cannot read a saved album queue.

The sources are in `com.dientuki.blaster`; only the file readers have a package of their own,
`tags`, which imports nothing from Android (Article V):

| Files | Hold |
| :-- | :-- |
| `tags/` | The Opus, MP3, FLAC and M4A readers, chosen by `SongFormat` from the file's extension: each format returns `SongTags`, or `null` for an unreadable file, and the length, and may skip a file it cannot play (an M4A with ALAC or other audio). MP3 and M4A tags take the names Opus uses |
| `ScanPlan.kt`, `SongRows.kt` | The scan's rules, pure Kotlin: what to read, restore or mark as gone, the date a song was added, and how tags become rows and albums |
| `LibraryDatabase.kt` | The Room database: songs, albums, artists, genres, their links, the unreadable files and what was measured |
| `Loudness.kt`, `LoudnessStore.kt` | Spec `004`: the loudness of EBU R128 and the gains that follow, pure Kotlin; and the measured gains, kept in the library's database and in memory |
| `LoudnessWorker.kt`, `LoudnessProcessor.kt` | Spec `004`: the measuring in the background while the phone is locked and charging, with Android's decoders; and the audio step that measures what is heard whole |
| `FolderFiles.kt`, `LibraryScanner.kt` | Lists the folders through `DocumentsContract`, and the scan that fills the database |
| `Library.kt`, `LibraryBuilder.kt` | The music model and how the scanned rows become it, pure Kotlin |
| `Sorting.kt`, `SortChoice.kt` | The orders of the lists and their headings, pure Kotlin; and the order chosen in each place, kept in DataStore |
| `Search.kt` | What a typed text finds: the name as it is compared and the filter of the lists, pure Kotlin |
| `InfoRows.kt` | Which tags of a file the Information screen lists, and in which rows, pure Kotlin |
| `LibraryStore.kt` | The `Library` the screens and playback read, rebuilt as the database and the folders change |
| `PlaylistDatabase.kt`, `Favorites.kt` | A second database, `playlists`, for what must outlive the library, never wiped on an upgrade; and Favorites: its rules, pure Kotlin, and the action of the heart |
| `Playlists.kt` | The user's playlists: their rules (add, take out, move, the check of a name), pure Kotlin, and the actions that save them |
| `PlaylistScreen.kt`, `AddToPlaylist.kt`, `ReorderList.kt` | The screen of a playlist, also that of Favorites and of a mix; the sheet to choose playlists and the dialog for a name; dragging a row to reorder |
| `SmartRules.kt`, `SmartPlaylists.kt` | Spec `042`: a smart playlist's rules, orders and limit, pure Kotlin; and their saving in `playlists` and the songs that meet them |
| `SmartRulesScreen.kt`, `SmartRuleSheets.kt`, `SmartWords.kt` | Spec `042`: the screen of the rules and its sheets, and a rule in words |
| `HomePlaylists.kt` | Spec `042`: which playlists Home shows and in which order, pure Kotlin, and the count of their uses |
| `PlaylistCovers.kt` | Spec `036`: which covers make that of a playlist or a mix, pure Kotlin, and the composable that draws it, with the heart of Favorites; the same arrangement drawn as one picture |
| `LookAlikes.kt`, `CoverLooks.kt` | Spec `036`: which covers look the same though their files differ, pure Kotlin; and the small print of each, kept in private storage |
| `SavedCovers.kt` | Spec `036`: the covers made of several, saved once as a picture in the cache: its name and in which order they are made, pure Kotlin; their making in the background and the deleting of those no one uses |
| `LastQueue.kt` | The last queue, kept in `playlists`: what is brought back and in which order, pure Kotlin, and the class that reads and saves it |
| `BatterySaver.kt` | Spec `032`: Android's battery saver as a state, which only `effects` in `BlasterApplication` reads |
| `EyeCandy.kt` | Spec `037`: the choices of the Eye candy page, kept in DataStore, and what may move, which also counts the battery saver |
| `Comet.kt`, `CometDrawing.kt` | Spec `037`: the comet of the ambilight: its colours, its way and when it enters, pure Kotlin; and its drawing, under everything and through the cover |
| `BackupCopy.kt` | Spec `031`: what Android's automatic backup takes, a copy of `playlists` without what was heard; and what is done on restoring it |
| `ExportCopy.kt`, `ExportShare.kt` | The backup of Favorites and the playlists: the text of the JSON file and its writing, pure Kotlin; and the share sheet that hands it over through `FileProvider` |
| `ImportCopy.kt`, `ImportFile.kt` | Bringing a copy back: how each song is found and how the lists are joined, pure Kotlin; and the reading of the file and its saving in one transaction |
| `PlaylistFile.kt`, `PlaylistFinder.kt` | A `.m3u8` of one playlist: its text and its reading, and how each of its songs is found in the library, pure Kotlin |
| `PlaylistImport.kt` | Bringing a `.m3u8` in, chosen in Playlists or sent by another app: its dialog and its saving in one transaction |
| `Language.kt` | Spec `030`: a text in every language of Blaster, the new name of the queued songs with no artist, and the notification channels |
| `Covers.kt` | The covers, saved once per picture in private storage and named by their hash |
| `CoverFade.kt` | The fade of the cover when the song changes: the pile of pictures, how much of each is seen and how long it takes, pure Kotlin; and the composables that draw it |
| `ShownOrder.kt` | Which sections Home shows and which tabs Library shows, and in which order: the rules, pure Kotlin, and the choices kept in DataStore |
| `History.kt`, `HomeRows.kt`, `HomeScreen.kt` | What was heard, kept in `playlists`; the rules of Recently played, Recently added and Random, pure Kotlin; and Home |
| `Listening.kt` | How long a song has sounded and when it counts as heard, pure Kotlin; and the record of it in `playlists` |
| `Statistics.kt`, `StatisticsScreen.kt` | Spec `043`: what was heard most in a period, pure Kotlin; and its screen, a list or a chart |
| `FollowedListens.kt` | Spec `043`: what was heard follows its file when it is moved or renamed, after a scan |
| `Mixes.kt`, `MixCards.kt`, `DailyArtist.kt` | The mixes: their rules and renewal, pure Kotlin; the row of cards and when it is made again; and the artist of the day, kept in DataStore |
| `QueueEditor.kt`, `QueueSheet.kt` | Spec `044`: taking a song out of the queue, clearing it and undoing either, and saving it as a playlist; and the sheet of the queue's options |
| `Undo.kt` | Spec `046`: the one change to Favorites or a playlist that can be undone, and putting songs back in their places |
| `SwipeRow.kt` | Spec `046`: the row that is swiped right to Favorites or left out of a list |
| `Selection.kt`, `SelectionBar.kt` | Spec `046`: what is selected and in which order it acts, pure Kotlin; and the bar, the ticks and the sheet of a selection |
| `QueueName.kt`, `QueueLeft.kt` | Spec `044`: what a queue was made from and how that is written; and the songs and time left, pure Kotlin |
| `Decades.kt` | Spec `047`: the decades of the library, their names and order, and what a decade's radio and smart playlist start from, pure Kotlin |
| `HeaderRules.kt`, `ShrinkingHeader.kt` | Spec `048`: the header of an artist, a genre and a decade: where it is and settles and what fits in its row, pure Kotlin; and its drawing, under the title bar or inside it in landscape |
| `Radio.kt` | Radio: what is similar to a song, album, artist, genre or decade, and the group of songs to add next, pure Kotlin |
| `FolderPath.kt`, `LibraryFolders.kt` | The library folders: the overlap rule, pure Kotlin, and the folders the user added, kept in DataStore, with their state |
| `BlasterApplication.kt`, `NowPlaying.kt` | The application-level container and the one playback state everything draws from |
| `PlaybackService.kt`, `QueuePlayer.kt`, `MediaConnection.kt` | Playback, and the `MediaController` connection that sends it orders |
| `PlayButtonReceiver.kt` | The play button with Blaster closed: it starts the service only if there is a last queue |
| `UnnamedSender.kt` | Keeps the app open when Android 11 hands Media3 an order with no sender's name, which Media3 cannot take |
| `Waiting.kt`, `PhoneSound.kt`, `SoundGate.kt` | Spec `040`: when the music waits for sound, pure Kotlin; what Android says of the volume, the outputs and calls; and the gate every play and pause of the user goes through, which also does the fades |
| `Outputs.kt` | Spec `045`: which outputs are offered, the kind and name of each, which one is shown and whether a choice was obeyed; which icon a Bluetooth device gets, when its permission is asked for and what the widget shows, pure Kotlin |
| `ConnectedOutputs.kt`, `BluetoothOutputReceiver.kt` | Spec `045`: the outputs as Android tells them, with what each Bluetooth device says it is, for the service and without it; and the note of Android that redraws the widget with Blaster closed |
| `OutputWatch.kt`, `TrackRoute.kt`, `AudioOutput.kt` | Spec `045`: inside the service, the output in use and the choice given to both players; the device a player's sound really reaches; and the button and its sheet, with the permission of Android 12 |
| `Fades.kt`, `FadesSetting.kt` | Spec `040`: the lengths of the fades and the level at each moment, pure Kotlin; and the three choices |
| `Sleep.kt`, `SleepWatch.kt`, `SleepTimer.kt` | Spec `041`: the choice of the sleep timer and what is left, pure Kotlin; what pauses when it ends, inside the service; and the moon, its sheet and the note on Blaster's lock screen |
| `Mute.kt`, `NotificationMute.kt` | Spec `050`: when the Do Not Disturb rule of Blaster starts and ends, pure Kotlin; and the rule, the switch, the access and the wake lock of the wait |
| `QueueEnd.kt` | What follows the last song: the albums or similar songs "When the queue ends" brings, and Repeat the queue |
| `QueueParts.kt`, `LoadSpeeds.kt` | A long queue loaded in parts: how big a part is, by what the phone took the last times, and where the first one starts |
| `Crossfade.kt`, `CrossfadeSetting.kt`, `Crossfader.kt` | The crossfade: when and how long, pure Kotlin; the three choices; and the two players that take turns behind the one session |
| `TrackGain.kt`, `TrackGainProcessor.kt` | The R128 gain, the album's in an album played in order and the track's elsewhere: from decibels to a volume, pure Kotlin, and the audio step that applies it |
| `OpusEndExtractor.kt` | Wraps Media3's Ogg reader so that an Opus song ends where its file says: it reads the last pages first and hands Media3 the filler to drop |
| `Spectrum.kt`, `SpectrumProcessor.kt`, `Visualizer.kt` | The visualizer: the bands of the sound, its feed by song and position, the clock between two positions and the count of bars in sight, pure Kotlin; the audio step that reads the sound; and the bars |
| `MainActivity.kt`, `BlasterApp.kt`, `Navigation.kt`, `*Screen.kt`, `Components.kt`, `FastScroll.kt`, `SongOptions.kt`, `CollectionOptions.kt`, `GridChoice.kt`, `AfterQueue.kt`, `Theme.kt` | The app |
| `LockScreen*.kt`, `LockStyle.kt` | The lock screen and the choice of it |
| `PlayerWidget.kt`, `WidgetLayout.kt`, `WidgetPicture.kt`, `WidgetText.kt` | The home widget: what it draws, the icon of the output among it; the measures of each size, pure Kotlin; the picture with the cover and its ambilight; and the title that moves |

## Docker-first workflow

**Nothing is installed on the host.** No JDK, no Android SDK, no Gradle. Never run `gradle`,
`./gradlew`, `java`, `sdkmanager` or `adb` directly; always go through `bin/`:

| Wrapper | Does |
| :-- | :-- |
| `bin/build` | Builds the APK in the container; with `--release`, runs R8 with no key and fails if it removes a class that is created by name |
| `bin/test` | Runs the JVM tests |
| `bin/lint` | Runs Android lint |
| `bin/publish beta` or `prod` | Publishes the version that follows, from `master` on GitHub, by creating its tag; it asks first, and only the user runs it |
| `bin/page` | Makes the landing page in `site/`, which git ignores, with the version it offers |
| `bin/release <version>` | Builds the R8 release APK, signs it with the release key named in `.env` and leaves it in `apk/`, which git ignores |
| `bin/release-key` | Creates the release key, once; the user runs it, it asks for a password |
| `bin/install` | Installs the APK on the phone through `adb` in the container |
| `bin/logcat` | Streams the app's log from the phone |
| `bin/adb` | Passes its arguments to the container's `adb`: pairing and connecting over Wi-Fi |
| `bin/emulator` | `start 30` or `start 37` runs an empty emulator in the container, `install` and `adb …` act on it, `stop` removes it; it cannot reach the phone |
| `bin/social-preview` | Renders `docs/social-preview.svg` to the PNG that GitHub shows for a shared link; the user uploads it in the repository settings |

There is no `gradlew`: Gradle is installed in the image, which the wrappers rebuild only when the
`Dockerfile` changes. The Gradle cache, the debug keystore and the ADB key live in
`~/.local/share/blaster`; losing it forces an uninstall of the app, which loses Favorites and the playlists. The `adb` server stays up
between commands; `docker compose down` stops it.

Article XV of the constitution says what may be done on the phone and what never: read it before using `bin/adb`.
Testing happens on the real phone, over USB or wireless ADB (`bin/adb pair`, then, if it does not
connect by itself, `bin/adb connect` with the other port). An emulator, in the container, is only for what the phone may not do or cannot show (Article XV), through `bin/emulator`. Android Studio may be used as an editor (Compose previews,
debugger), never as the build of record.

## Conventions

- **Language**: chat with the user in Spanish. Everything committed is English: code, comments,
  identifiers, docs, specs, commit messages (Article VI). User-facing text lives only in
  `res/values/strings.xml`, with its Spanish in `res/values-es/` (spec `030`).
- **Branches**: only `master` is long-lived; work goes in short branches, and a tag publishes a version
  (`docs/releasing.md`).
- **Commits**: `[scope] lowercase message`, scope `[app]`, `[build]` or `[docs]`.
- **Comments**: none, except an external URL, an Article IX test header, or a
  `// Spec NNN, <ref>[ <ref>…]` locator (Article XI).
- **Music files are read-only, and a folder the user added is never deleted** (Article II), **there is no network** (Article III), and **tags are
  read by our own parser, never `MediaStore`** (Article V). These three are the ones a helpful
  shortcut is most likely to break.

## Spec Driven Development

`docs/constitution.md` holds the rules that outrank every other document here. When it and a
`CLAUDE.md` disagree, the constitution wins and the `CLAUDE.md` is the bug. `/constitution`
reviews it or guides an amendment.

A change starts as a feature spec when it adds something the user can see or do, changes the Room
schema, adds or removes a dependency, or touches the manifest (Article VII). A bug fix, a rename or
a doc correction does not need one. The flow:

| Step | Produces |
| :-- | :-- |
| `/specify <description>` | `docs/spec/features/NNN-slug/spec.md`: requirements, Android surface delta, user-facing text, acceptance criteria. Open questions left as `[NEEDS CLARIFICATION]` |
| `/plan-feature NNN` | `plan.md`: approach, new Kotlin/Android concepts, files, steps, surface freeze, data model, risks, tests, verification. Refuses to run while any clarification is open; on the user's yes, approves spec and plan |
| `/tasks NNN` | `tasks.md`: tasks tagged `[build]`, `[app]`, `[phone]` (a check only the user can do on the phone) or `[docs]`, each with a *Done when* and its dependencies |
| `/implement NNN` | The code, task by task, verified through `bin/`; pauses at each `[phone]` task for the user to check on the phone; ticks the acceptance criteria only when seen holding |

The features of the next APK go through those same steps together, with two commands, each in its own session:

- `/sdd-batch NNN NNN …`, on Opus: every spec, plan and task list, approved together and committed on `master`.
- `/implement-batch NNN NNN …`, on Sonnet: a queue with one session per feature, never two at once: a branch, the code, the
  check on the phone, the fixes, the close and the merge into `master`. It asks nothing once it starts. The user publishes
  the APK with a tag.

`docs/spec/features/_templates/` holds the templates.

`.claude/skills/` holds official skills vendored from Google (Android) and Docker; `VENDORED.md`
there lists their sources, pinned commits, and every piece searched with nothing found. Every
framework, library or tool that enters the build is first looked up for its vendor's official
skill, and vendored when it applies (Article XIII); `/plan-feature` does the search. Skills inform,
the constitution decides: a skill that asks for a host install, Hilt, an emulator or the network is
overruled.

`/q <question>` answers a closed question about the repo (yes/no, a path, a count) in one line,
through the read-only `quick` agent (`.claude/agents/quick.md`, Haiku).

What is left to build shows in each feature's directory: a spec with `status: Draft`, or a `tasks.md` with
open `[app]` tasks. Ideas with no spec are under the "Later" headings of `docs/discovery.md`.

## Current state

- Constitution 1.7.0 (ratified 2026-12-12; last amended 2026-12-27).
- Every spec below but `011` was checked again from scratch on the phone, on the debug build, on 2026-12-25. What it
  could not check is in `docs/pending.md`; bugs are listed in `docs/bugs.md`, with the detail
  under "Bugs found" in the spec of each. "The SD card" below means ejecting it and putting it back. On 2026-12-30 an emulator
  pass with Android 11 covered many of the "Left" items below; `docs/pending.md` has what is still open.
- Spec `001` is built. Left: rebuilding the image from scratch, a wrapper with no phone connected, a call and
  another app starting to play.
- Spec `002` is built, and nothing in it is made up any more. Its screens changed on 2026-12-26, after that pass:
  they were seen again beside the mockup on 2026-12-27. Blaster's lock screen and its preview in Settings follow the
  system theme since that day. Since 2026-12-30 the heart of a favorite album is red, at the bottom right of its cover, seen on
  the phone in the light theme. Left: unlocking, a call, the lock screen in both themes, the widget when the theme changes and
  that heart in the dark theme.
- Spec `003` is implemented. The scan of `006` calls the tag reader. The phone applies the Opus header
  output gain by itself (checked 2026-12-24), so no code does it.
- Spec `005` is built. Left: the SD card, a restart, and access lost or a folder renamed in Android's Files app.
- Spec `006` is built. Left: the SD card, and by ear that a scan cuts no music. A song
  is available when its row is `found` and its folder is connected. A first scan of the user's 5,941
  songs takes 6 to 8 minutes, and Android may end it if the app is left; the next opening carries on.
- Spec `007` is built: Library shows and plays the user's music. Left: the SD card, and how smoothly Tracks scrolls
  on a release build.
- Spec `010` is built: the volume of each song, failed songs skipped with a notice, and a player that holds no song
  (`nowPlaying` is `null`) until one is chosen or a last queue is brought back (`018`). Left: a call, and AC-6,
  which needs an update.
- Spec `015` is built: the heart in the sheets of a song and of an album, and the Favorites playlist. Favorites
  holds document paths, so it outlives a wiped library (checked). Left: the SD card and a restart.
- Spec `008` (Playlists) is built: songs sent to a playlist go first in it, and in landscape the dialog for a name is one row
  (BUG-1). Checked on the phone over `adb`, a restart on the emulator with Android 11. Left: a playlist of 1,000 songs.
- Spec `011` (Widget) is built and checked on the phone over `adb`: six sizes, the moving title, the buttons and the
  app closed. It is added at 4x1. Left: a restart and the theme changing. In the release build it did not draw
  (BUG-5, BUG-6): fixed, and seen working there by the user on 2026-12-30.
- Spec `012` (MP3) is implemented and checked on the phone.
- Spec `013` (FLAC) is implemented and checked on the phone, where a 96 kHz file plays too. Two checks by ear
  are left.
- Spec `014` (M4A with AAC, MP3, Opus or FLAC audio) is built. Left: M4A files really downloaded from YouTube.
- Spec `009` (Radio) is built. Since 2026-12-30 Similar songs, in "When the queue ends", waits for the last song (BUG-1): checked on the
  phone over `adb`. Left: by ear what radios bring.
  A radio is a queue marked in the player's `playlistMetadata`; `PlaybackService` adds songs while the
  mark is there.
- Spec `018` (External controls) is built: play with Blaster closed brings the last queue back (checked with `adb`'s
  play key on 2026-12-27). BUG-3, a key that froze the app after its process ended, was fixed and checked on 2026-12-28.
  Left: the watch, the SD card, a restart, and real headphones. A `<queries>` element lets Media3 trust apps with
  access to notifications. `nowPlaying` holds the last queue, paused, from the start of the process.
- Spec `017` (Crossfade) is built; it held for 20 minutes with the phone locked, across every format. Left: a call, a
  restart, the SD card, and by ear that the first song fades out.
- Spec `019` (Home screen) is built. An album tagged again moves among those found by the same scan: REQ-6 and AC-12
  disagree, and the user has to choose. Left: the SD card and a restart. On 2026-12-26 REQ-1 changed: a song enters
  History once it is heard and left; that is to be checked. BUG-1 is fixed: within one date added, the order is by the date
  each file had when first found, so replacing an album's files does not move it. The library is at version 5.
- Spec `016` (Mixes) is built. Since 2026-12-31 tapping a mix opens its songs instead of playing it, checked on the phone over `adb`,
  and on the emulator with Android 11 Spanish, the dark theme and files deleted with the mix open. Left: the SD card, and how smoothly
  Home scrolls on a release build.
- Spec `020` (Gapless albums) is built and checked over `adb`. About 7% of the user's Opus songs declare filler. No
  song of the user's library carries an album gain, so that half changes nothing heard until files do or spec `004` is
  built. Left: the joins and levels by ear, and a cut file with the phone locked.
- Spec `023` (Settings screen) is built and checked on the phone over `adb`: the Home screen page changes Home and is
  kept, and Errors lists only the files of connected folders. Left: the SD card.
- Spec `021` (Sorting) is built and checked on the phone over `adb`. Left: the SD card, a restart and TalkBack.
- Spec `029` (Section memory and playing in place) is built and checked on the phone over `adb`: Library and Playlists
  keep their place, playing no longer opens Now playing, and a paused mini player can be swiped away. Left: a locked
  phone, the widget, the SD card, and by eye that returning to a section does not stall.
- Spec `022` (Search) is built and checked on the phone over `adb`: the search of Library and of a genre filters the
  tab in view. In landscape the keyboard leaves no room for results, and the user accepted it. Left: a locked phone, the
  SD card, and by eye that typing does not stall.
- Spec `028` (Visualizer) is built: bars on Now playing, Blaster's lock screen and behind the row of what sounds in the
  lists. Checked on the phone over `adb`. BUG-1 and BUG-2 (bars in jumps) are fixed, and the user
  saw them move well on 2026-12-27. Left: that they neither lead nor lag the sound, Bluetooth, the dark theme and a locked phone.
- Spec `024` (Export) is built and checked on the phone over `adb`: Export makes a JSON copy of Favorites and the
  playlists and opens the share sheet. Nothing was sent to another app. Left: sending it to a real app, and the SD card.
- Spec `025` (Cover fade) is built and checked on the phone over `adb` from screen recordings: Now playing and the mini
  player fade covers, halo and background, as long as the crossfade or 400 ms. Left: the lock screen, Android's
  animations off, and by eye.
- Spec `027` (Playlist migration tests) is built: `bin/test` upgrades `playlists` from every earlier version.
- Spec `026` (Playback tests) is built: `bin/test` runs the crossfade, failures, the queue and what is heard on a
  simulated player. It fixed `010`, BUG-1: previous goes back over songs that fail. Checked on the phone over `adb`.
  Left: by ear.
- Spec `030` (Spanish) is built and checked in English on the phone over `adb`. On Android 11 a million songs reads
  without "de", and the user accepted it. Left: everything with the phone in Spanish, and the widget.
- Spec `031` (Store readiness) is built: the system's lock screen is the one at first, Blaster's asks for notifications on
  Android 13 or later, and Android's backup holds Favorites, the playlists and the settings, never what was heard. Checked
  on the phone over `adb`, and on the emulator with Android 11 and 17 (backup and restore on both; the permission and play
  with Blaster closed on 17). Left: headphones and the watch on Android 17, and a transfer from one phone to another.
- Spec `032` (Battery saver) is built: with Android's battery saver on there is no visualizer, no cover fade and no moving
  title in the widget, and an album's options offer Shuffle. Shuffle was checked on the phone over `adb`, the rest on the
  emulator with Android 11. Left: the phone's own battery saver.
- Spec `033` (Genre options and titles) is built and checked on the phone over `adb`, and on the emulator with Android 11:
  each genre of the Genres tab has the options of an artist, with a genre radio, and Home and Library are headed by their
  own names. Left: by ear, what the genre radio brings.
- Spec `034` (Queue controls) is built and checked on the phone over `adb`: the choices of "When the queue ends", shuffle of
  any queue and of the whole library from Tracks, dragging and tapping in the queue, and a long queue loaded in parts. Shuffling
  the 5,941 songs takes 0.75 s, and about 1.1 s the first time after opening. Left: a locked phone, a restart, a greyed song, and
  by ear the joins.
- Spec `035` (Import a copy) is built and checked on the phone over `adb`: Settings, Backup, Import brings a copy back,
  joining it with what there is and finding songs that moved. Left: the SD card, and an import with the whole library.
- Spec `036` (Playlist covers) is built and checked on the phone over `adb`: the cover of a playlist, of Favorites and of each mix
  is made of up to four covers of its songs, saved as one picture in the cache, and the hearts of a list are in one column. Left:
  the SD card, the phone turned while pictures are made, by ear that no music cuts, and by eye the change to the saved picture and
  the scrolling on a release build.
- Spec `037` (Eye candy) is built: a comet crosses the ambilight of Now playing and of Blaster's lock screen, going through its
  colours, and Settings, Eye candy turns it, the visualizer and every moving effect on and off. Checked on the phone over `adb`,
  and the battery saver, Android's animations, the widget and Blaster's lock screen on the emulator with Android 11. Left:
  Blaster's lock screen on the phone, the phone's own battery saver, and by eye.
- Spec `038` (M3U8 playlists) is built and checked on the phone over `adb`: each playlist, and Favorites, is shared as a `.m3u8`;
  one is imported from Playlists, or from another app; and each row of Playlists has options. Blaster's one screen is
  `singleTask`. Left: VLC, WhatsApp and mail, the whole library, and opening from the widget.
- Spec `039` (Home refresh) is built and checked on the phone over `adb`: pulling down in Home looks for new songs and
  makes For you and Random again without waiting for them, Random repeating no album. A folder out of reach and no folders
  were checked on the emulator with Android 11. Left: the time with the whole library (mixes made in 86 to 160 ms with 993
  songs), a pull while a scan runs, a scan that fails, by ear that no music cuts, and the SD card.
- Spec `040` (Pause without sound, and fades) is built: with the volume of the music at zero it waits and goes on by itself, and
  Settings has the fades on pause, play and change of output. Checked on the phone over `adb`: the pause, the switches and the lengths in the log. On the emulator with
  Android 17 and the app closed the system ends the wait after 10 minutes, and the queue comes back paused. Left: headphones,
  Bluetooth, vibrate, a call, the widget, two days of waiting and the fades by ear.
- Spec `004` (Loudness measurement) is built: songs without a track gain are measured while the phone is locked and charging,
  and from a playback heard whole; the player uses the gain after that of the file. The library is at version 4. Listening was
  checked on the phone over `adb`, within 0.05 dB of `ffmpeg`; the background measuring, on the emulator with Android 11. The
  whole library is some 11 nights of 8 hours. Left: the background measuring on the phone, locked, a real restart and cable,
  the SD card and by ear that no music cuts. On the emulator with Android 17 it started 23 minutes after locking, not within 20.
- Spec `041` (Sleep timer) is built: the moon on Now playing pauses the music after a time, at the end of the song or at the end of
  the queue, and what is left shows there and on both lock screens. Checked on the phone over `adb`, in the dark theme, and both
  lock screens and the light theme on the emulator with Android 11. On Android 11 a long artist name cuts what is left off the
  system's card. Left: by ear, a locked phone, and Spanish and the light theme on the phone.
- Spec `042` (Smart playlists) is built: playlists made of rules, which find their songs by themselves, and a Playlists
  section on Home with the most used. Checked on the phone over `adb`, and on the emulator with Android 11 the light theme,
  Spanish, the update and the backup. Left: the SD card, the time with the whole library, by ear that no music cuts, the
  scrolling on a release build, and the screens beside the mockup.
- Spec `043` (Listening statistics) is built: Settings, Statistics shows the artists, albums, genres and songs heard most in a
  month, a year or all time, and what was heard follows a moved file. Checked on the phone over `adb`, and on the emulator with
  Android 11 the light theme and Spanish. Left: the SD card, a wiped library, the whole library, by ear that no music cuts, and
  the scrolling on a release build.
- Spec `044` (Queue editing) is built: a song is swiped out of the queue, the queue is cleared, either is undone, and it is
  saved as a playlist; its title bar says the songs, the length and when it ends. Checked on the phone over `adb`, and on the
  emulator with Android 11 the 12-hour format, Spanish and the light theme. Left: by ear and by hand, TalkBack, a restart, the
  SD card, and the whole library.
- Spec `046` (Swipe and selection) is built: a song is swiped right into Favorites and, in a playlist or Favorites, left out of
  it, with Undo; holding selects songs, albums, artists or genres, to act on all of them. Checked on the phone over `adb`, and on
  the emulator with Android 11 the dark theme and Spanish. Left: by hand and by ear, TalkBack, the whole library on a release
  build, a locked phone and the SD card.
- Spec `045` (Audio output) is built: Now playing and Blaster's lock screen show the output in use and, with more than one, a
  sheet chooses it for Blaster alone. Over Bluetooth the icon is that of the device, which needs `BLUETOOTH_CONNECT` on Android
  12 or later, and the widget shows the icon while something is connected. Merged by the user's decision before the check of
  REQ-5: whether Android moves only Blaster and whether the volume keys follow is unchecked, as is everything with real
  headphones. Checked on the phone over `adb` with only the speaker, and on the emulator with a made-up second output: the
  sheet, the widget's sizes and, on Android 17, the permission. Left: `docs/pending.md`, what it marks before publishing first.
- Spec `047` (Library Decades) is built: Library has a Decades tab, and a decade is opened like a genre, played, shuffled,
  queued, sent to a playlist, made into a radio or into a smart playlist. Checked on the phone over `adb`, and on the emulator
  with Android 11 the light theme, Spanish with the largest text and a folder out of reach. Left: the time with the whole
  library, and by ear what a decade's radio brings.
- Spec `048` (Collection header) is built: an artist, a genre and a decade open under a header with their cover, counts, Play,
  Shuffle and options, which shrinks with the list, and an album with no cover shows a disc. Checked on the phone over `adb`,
  and on the emulator with Android 11 Spanish, the largest text, the dark theme and a folder out of reach. Left:
  `docs/pending.md`.
- Spec `049` (Library tabs choice) is built: Settings, Home and Library chooses the tabs of Library and their order, and Library
  opens on the first one. Checked on the phone over `adb`, and on the emulator with Android 11 no folders, Spanish and the
  largest text. Left: `docs/pending.md`.
- Spec `050` (Mute notifications) is built: with Settings, Mute notifications on, and Do Not Disturb access, a rule of Blaster's
  own silences notifications while music plays and ends 10 seconds after it stops; calls and alarms still sound. Checked on the
  emulator with Android 11 and 17; on the phone, over `adb`, the screen with no access. Left: `docs/pending.md`.
- **Article VIII is on hold for the library's database**: it may be wiped on any upgrade while the app is in
  development (never that of the playlists, spec `015`, NFR-4). The user will say when development is over; lifting the hold is an amendment.
  Version 5 (spec `019`, BUG-1) migrates from 4 all the same, to keep the dates added and the measured loudness. A version that
  wipes again must raise `LAST_WIPING_VERSION` in `ScanPlan.kt`, so that the scan after it counts as the first.
