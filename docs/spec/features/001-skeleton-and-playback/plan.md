---
title: Skeleton and Playback — Implementation Plan
spec_version: 0.1.0
last_updated: 2026-12-24
status: Approved
---

# PLAN: Skeleton and Playback (`plan.md`)

## Approach

`app/` does not exist yet: this feature creates it, so there is nothing to reuse. It has two halves.

**The toolchain.** One image holds the JDK, the Android SDK and Gradle. `compose.yaml` declares two
services on it: `build`, started for one command and removed, and `adb`, a small server that stays
up. The server is kept alive because a wireless ADB connection lives inside it and would be lost if
each wrapper started its own. It stops with `docker compose down`.

Gradle is installed in the image instead of committing a `gradlew` wrapper: Article I forbids
running `gradlew`, and the wrapper would download Gradle at run time. Everything that must outlive
the containers lives in one host directory, `~/.local/share/blaster`, mounted as the container's
home: the Gradle cache, the debug keystore and the ADB key. A bind mount is chosen over a named
volume because `docker compose down -v` cannot delete it. The Android Gradle Plugin creates the
debug keystore there by itself, so there is no signing configuration to write.

The wrappers rebuild the image only when the `Dockerfile` changes, by tagging it with the file's
hash. Building on every run would contact the registry and break AC-2.

**The app.** `PlaybackService` owns the ExoPlayer and the media session, and loads the clip.
`MainActivity` connects to it with a `MediaController` and draws one Compose screen. The screen
never touches the player directly, so the service stays the only owner of playback, which is what
007 and 008 need. Media3 supplies the notification, audio focus and the headphone handling; the app
only turns them on. The alternative, a player inside the activity, is simpler but dies with it.

There is no application-level container yet (Article X): the service builds its only dependency.

### Versions

Checked on 2026-12-24.

| Piece | Version | Why |
| :-- | :-- | :-- |
| Base image | `eclipse-temurin:17.0.21.1_2-jdk-noble` | JDK 17 is the default of the Android Gradle Plugin |
| Gradle | 9.9.4 | Plugin 9.5 needs 9.6.0 or later |
| Android Gradle Plugin | 9.5.3 | Latest stable; compiles Kotlin without a separate plugin |
| Kotlin and its Compose plugin | 2.4.21 | 2.5.0 is newer than what Gradle 9.9.4 was tested with |
| `compileSdk` | 37.1 | Compose UI 1.13.1 refuses anything lower |
| `targetSdk` / `minSdk` | 37 / 30 | `minSdk` from Article IV; `targetSdk` changes nothing on Android 11 |
| Compose BOM | 2026.12.00 | |
| `activity-compose` | 1.13.1 | |
| Media3 | 1.11.2 | |
| JUnit | 4.13.2 | |

## New Concepts

| Concept | What it is | Closest equivalent |
| :-- | :-- | :-- |
| Gradle, `build.gradle.kts` | Build tool and its config, written in Kotlin | `package.json` scripts + `vite.config.ts` |
| Version catalog (`libs.versions.toml`) | The one list of dependencies and versions | `dependencies` in `package.json` |
| Compose BOM | Fixes matching versions for every Compose library | A preset pinning a family of packages |
| `AndroidManifest.xml` | Declares permissions, screens and services to the system | `manifest.json` of a browser extension |
| `Activity` | The entry point the system opens | `index.html` + `createRoot` |
| `@Composable` | A function that describes UI | A function component |
| `remember` + `mutableStateOf` | State that survives a redraw | `useState` |
| `DisposableEffect` | Setup with cleanup | `useEffect` returning a cleanup |
| `Service` | Code that runs without a screen | A service worker, roughly |
| `MediaSessionService` | A service that exposes a player to the system and draws its notification | Media Session API |
| `ExoPlayer` | The player | An `<audio>` element |
| `MediaController` | Remote control for the service's player | A client over `postMessage` |
| `ListenableFuture` | A value that arrives later, from Java | `Promise` |
| `PendingIntent` | An action handed to the system to run later as us | A serialized callback |
| Resources (`R.string`, `R.raw`) | Texts and files compiled into the APK, reached by id | Imported assets and an i18n file |

## Files

| File | New / Modified | What changes |
| :-- | :-- | :-- |
| `Dockerfile` | New | JDK, Android SDK 37.1, build tools 37.0.0, platform tools, Gradle; downloads checked by checksum |
| `.dockerignore` | New | Excludes everything: the image copies nothing from the repository |
| `compose.yaml` | New | Services `build` and `adb` |
| `bin/lib.sh` | New | Shared by the wrappers: image, host user, data directory, choosing the phone |
| `bin/build`, `bin/test`, `bin/lint` | New | Run Gradle in `build` |
| `bin/install`, `bin/logcat` | New | Run against the phone through `adb` |
| `bin/adb` | New | Passes its arguments to the container's `adb`; needed to pair over Wi-Fi |
| `.gitignore` | New | Build output, `.gradle/`, `local.properties`, `.env`, keystores, IDE files |
| `settings.gradle.kts`, `build.gradle.kts`, `gradle.properties` | New | Project setup |
| `gradle/libs.versions.toml` | New | The versions above |
| `app/build.gradle.kts` | New | The module: identity, SDK levels, lint errors, dependencies |
| `app/src/main/AndroidManifest.xml` | New | Permissions, activity, service, network permissions removed |
| `app/src/main/res/values/strings.xml` | New | The five strings of the spec |
| `app/src/main/res/drawable/ic_launcher_foreground.xml`, `ic_notification.xml` | New | Vector icons |
| `app/src/main/res/mipmap-anydpi/ic_launcher.xml`, `res/values/colors.xml` | New | Launcher icon |
| `app/src/main/res/raw/test_clip.opus` | New | The clip |
| `app/src/main/java/com/dientuki/blaster/MainActivity.kt` | New | Opens the screen and holds the controller |
| `app/src/main/java/com/dientuki/blaster/PlayerScreen.kt` | New | Title and button |
| `app/src/main/java/com/dientuki/blaster/PlaybackService.kt` | New | Player, session, notification |
| `.claude/skills/VENDORED.md` | Modified | Rows for JUnit and Eclipse Temurin |
| `CLAUDE.md` | Modified | Layout, wrappers (with `bin/adb`) and current state |

## Steps

1. Record JUnit and Eclipse Temurin in `VENDORED.md`.
2. Write `Dockerfile`, `.dockerignore`, `compose.yaml`, `.gitignore` and `bin/lib.sh`. Building the
   image accepts the Android SDK licenses, so it waits for the user's approval of this plan.
3. Write the Gradle files, the manifest, the strings, the icons and an empty `MainActivity`, with
   `bin/build`. Provable with `bin/build`.
4. Make `bin/build` also produce the merged release manifest and fail if it contains a network or
   storage permission. Provable with `bin/build`.
5. Write `bin/test` and `bin/lint`. Provable by breaking each one on purpose.
6. Write `bin/adb`, `bin/install` and `bin/logcat`. The failure with no phone is provable here; the
   rest needs the **phone**.
7. Generate `test_clip.opus`: a synthetic one-minute melody, made once with `ffmpeg` in a throwaway
   `docker compose run` container. Nobody holds rights over it and `ffmpeg` stays out of the image.
8. Write `PlaybackService`. Provable with `bin/build` only as far as compiling.
9. Write `PlayerScreen` and connect it in `MainActivity`. Needs the **phone**.
10. Run the manual pass on the **phone**.
11. Update `CLAUDE.md`.

## Skills

| Piece | Official skill | Decision |
| :-- | :-- | :-- |
| Android Gradle Plugin, Compose, Media3, Kotlin, Gradle, Docker | Already in `VENDORED.md` | Not searched again |
| `androidx.activity` | `android/skills` | Covered by the vendored `edge-to-edge` |
| JUnit | None published (`junit-team`) | — |
| Eclipse Temurin | None published (`adoptium`) | — |

`docker-build-strategies` and `edge-to-edge` guide the image and the screen. `testing-setup` asks
for Hilt, Robolectric and JaCoCo; none is followed (Article X). Its choice of JUnit 4 is.

## Surface Freeze

- **`POST_NOTIFICATIONS`** — lint and tutorials suggest it; media session notifications are exempt.
- **`INTERNET`, `ACCESS_NETWORK_STATE`** — Media3 declares the second one in its own manifest. It is
  removed, not accepted.
- **`READ_PHONE_STATE`** — looks needed to pause on a call; audio focus already does it.
- **Hilt, Navigation, Coil, Room, DataStore, `kotlinx-coroutines-guava`, `media3-ui-compose`** —
  none is needed for one screen with one button.
- **`MediaLibraryService`, playback resumption, a `MediaButtonReceiver`** — out of scope.
- **Strings for errors or "loading"** — the spec has five strings.

## Data Model

None.

## Risks

| Risk | How it fails | Mitigation |
| :-- | :-- | :-- |
| A library adds a network permission | Silent: the app works and breaks Article III | `bin/build` fails when the merged manifest has it (step 4) |
| Media3 without `ACCESS_NETWORK_STATE` | It may log a security warning or crash on start | Checked on the phone with `bin/logcat` in AC-8 |
| The clip is compressed inside the APK | Playback fails to open it, with no visible error | `.opus` declared as not compressible in `app/build.gradle.kts` |
| Button out of step with the player | Shows Pause while nothing sounds, for example during a call | The state comes from Media3's own helper, which counts focus loss as paused |
| Play after the clip ended | The button does nothing | The same helper rewinds first; AC-11 |
| Debug key regenerated | The install is rejected | It lives in `~/.local/share/blaster`; AC-6 |
| Data directory created by Docker | It belongs to root and builds fail | `bin/lib.sh` creates it before starting a container |
| Another ADB server on the host | It takes the USB phone or port 5037, and ours sees nothing | None is running today; NFR-3's message covers it |
| Phone maker kills the service | Playback stops with the screen off | AC-9 on the real phone; the fix is a battery setting, not code |
| Merged manifest path differs from Article III's Check | The check reads a missing file and passes | Step 4 fails when the file is missing. If the path differs, propose a PATCH amendment |

Rotation recreates the activity, not the service: playback goes on and the screen reconnects.

## Tests

No unit test is owed. Under Article IX tests go where failure is silent, and this feature reads no
tag. Its logic is wiring to Android and Media3, which a JVM test could only check against fakes.
Its one silent failure, a network permission arriving through a library, is caught by `bin/build`.

JUnit still enters now, so that `bin/test` is proven to fail when a test fails (AC-3) before 002
relies on it.

## Verification

```bash
bin/build
bin/test
bin/lint
bin/install
```

| Criterion | How |
| :-- | :-- |
| AC-1 | `bin/build` in a fresh clone with an empty data directory; check owners with `git` clean and `ls` |
| AC-2 | The user disconnects the network and runs `bin/build` again |
| AC-3, AC-4 | Add a failing test, then a layout with literal text; run; remove both |
| AC-5 | **Phone**: `bin/install`, open Blaster |
| AC-6 | Remove the image, run `bin/build` and `bin/install` again; **phone** asks nothing |
| AC-7 | `bin/install` and `bin/logcat` with the phone disconnected |
| AC-8, AC-10, AC-11 | **Phone**: play, pause from the notification, tap it, let the clip end and play again |
| AC-9, AC-15 | **Phone**: screen off, then swipe away while playing; repeat while paused |
| AC-12, AC-13 | **Phone**: receive a call; unplug headphones |
| AC-14 | `bin/build` checks it on every run |
| AC-16 | **Phone**: `bin/logcat` while using Blaster and then another app |
