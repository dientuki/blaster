# Blaster

An offline Android music player for Opus files. Its main library is the folder Perceptor's spec
`156` sends to the phone through Syncthing-Fork, but it plays any folder the user chooses. It
exists because stock players flatten the multi-valued tags Perceptor writes.

`docs/discovery.md` holds the founding decisions: scope, stack, and the technical notes per
requirement. Read it before writing a spec. The scope is deliberately small; anything not listed
there is out until a spec adds it.

## Stack

Kotlin + Jetpack Compose + Media3 (ExoPlayer, `MediaSessionService`) + Room + Glance. Coroutines
and `Flow` for async, Coil for covers, DataStore for preferences; Room and Coil are not in the
build yet. No dependency injection
framework: dependencies are built by hand in one application-level container (Article X).

`minSdk = 30`. The phone of record runs Android 11; every feature works there (Article IV). The
app is installed by hand, never through the Play Store.

The user knows TypeScript/React, not Kotlin yet. When explaining Kotlin or Compose, map it to the
TypeScript/React equivalent (`docs/discovery.md` has the table).

## Layout

| Path | Holds |
| :-- | :-- |
| `app/` | The single Gradle module |
| `gradle/libs.versions.toml` | Every dependency and version |
| `bin/` | The only way to run anything (Article I); `lib.sh` is shared by the wrappers |
| `Dockerfile`, `compose.yaml` | The image with JDK 17, the Android SDK and Gradle, and its `build` and `adb` services |
| `docs/spec/features/NNN-slug/` | One directory per feature spec |

JVM tests are in `app/src/test/`, and the real `.opus` fixtures (Article IX) in its `resources/`:
five seconds of two songs as Perceptor filed them, and a copy of one with R128 gains. `app/schemas/`
(exported Room schemas, Article VIII) does not exist yet.

The sources are in `com.dientuki.blaster`; only the tag reader has a package of its own, `tags`,
which imports nothing from Android (Article V):

| Files | Hold |
| :-- | :-- |
| `tags/` | The Opus tag reader: `readOpusTags(InputStream)` returns `SongTags`, or `null` for an unreadable file |
| `Library.kt`, `MockMusic.kt` | The music model, pure Kotlin, and the made-up music that fills it |
| `FolderPath.kt`, `LibraryFolders.kt` | The library folders: the overlap rule, pure Kotlin, and the folders the user added, kept in DataStore, with their state |
| `BlasterApplication.kt`, `NowPlaying.kt` | The application-level container and the one playback state everything draws from |
| `PlaybackService.kt`, `QueuePlayer.kt`, `MediaConnection.kt` | Playback, and the `MediaController` connection that sends it orders |
| `MainActivity.kt`, `BlasterApp.kt`, `Navigation.kt`, `*Screen.kt`, `Components.kt`, `AfterQueue.kt`, `Theme.kt` | The app |
| `LockScreen*.kt`, `LockStyle.kt`, `PlayerWidget.kt` | The lock screen, the choice of it, and the home widget |

## Docker-first workflow

**Nothing is installed on the host.** No JDK, no Android SDK, no Gradle. Never run `gradle`,
`./gradlew`, `java`, `sdkmanager` or `adb` directly; always go through `bin/`:

| Wrapper | Does |
| :-- | :-- |
| `bin/build` | Builds the APK in the container |
| `bin/test` | Runs the JVM tests |
| `bin/lint` | Runs Android lint |
| `bin/install` | Installs the APK on the phone through `adb` in the container |
| `bin/logcat` | Streams the app's log from the phone |
| `bin/adb` | Passes its arguments to the container's `adb`: pairing and connecting over Wi-Fi |

There is no `gradlew`: Gradle is installed in the image, which the wrappers rebuild only when the
`Dockerfile` changes. The Gradle cache, the debug keystore and the ADB key live in
`~/.local/share/blaster`; losing it forces an uninstall of the app. The `adb` server stays up
between commands; `docker compose down` stops it.

Testing happens on the real phone, over USB or wireless ADB (`bin/adb pair`, then, if it does not
connect by itself, `bin/adb connect` with the other port). There is no emulator. Android Studio may be used as an editor (Compose previews,
debugger), never as the build of record.

## Conventions

- **Language**: chat with the user in Spanish. Everything committed is English: code, comments,
  identifiers, docs, specs, commit messages (Article VI). User-facing text lives only in
  `res/values/strings.xml`; the UI language is not decided yet.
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

`docs/spec/features/_templates/` holds the templates.

`.claude/skills/` holds official skills vendored from Google (Android) and Docker; `VENDORED.md`
there lists their sources, pinned commits, and every piece searched with nothing found. Every
framework, library or tool that enters the build is first looked up for its vendor's official
skill, and vendored when it applies (Article XIII); `/plan-feature` does the search. Skills inform,
the constitution decides: a skill that asks for a host install, Hilt, an emulator or the network is
overruled.

`/q <question>` answers a closed question about the repo (yes/no, a path, a count) in one line,
through the read-only `quick` agent (`.claude/agents/quick.md`, Haiku).

The spec order is in `docs/spec/roadmap.md`: the planned features, their dependencies, and why
each one comes where it does.

## Current state

- Constitution 1.3.0 (ratified 2026-12-12; last amended 2026-12-24).
- Spec `001` is built. Its `tasks.md` lists the checks still pending.
- Spec `002` is built and not yet checked on the phone: every screen of the mockup, the lock screen
  and the widget, over made-up music; whatever song is chosen, the bundled clip sounds. The
  `mock_` strings and `MockMusic.kt` are temporary, to be deleted by the specs that bring real data.
- Spec `005` is built and checked on the phone except AC-6, the SD card ejected and put back. The
  folders are real; nothing looks inside them yet.
- Spec `003` is built. Nothing in the app calls the tag reader yet. The phone applies the Opus header
  output gain by itself (checked 2026-12-24), so no code does it.
- **Article VIII is on hold**: the database may be wiped on any upgrade while the app is in
  development. The user will say when development is over; lifting the hold is an amendment.
