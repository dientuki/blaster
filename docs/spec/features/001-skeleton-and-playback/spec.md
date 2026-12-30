---
title: Skeleton and Playback
spec_version: 0.1.0
created_at: 2026-12-24
last_updated: 2026-12-26
status: Approved
---

# SPEC: Skeleton and Playback (`spec.md`)

## Context & Goal

The repository holds decisions and no code. There is no way to build an APK, run a test or put
anything on the phone, and Article I forbids solving that with tools installed on the host. Every
later feature needs that chain to exist first.

This spec delivers the chain and the smallest app worth sending through it. The `bin/` wrappers
build, test, lint, install and read logs from a container. The app they install has one screen that
plays one short `.opus` clip shipped inside the APK. Playback belongs to a background service with
a media notification, so it goes on when the user leaves the app. The home widget (007) and the
lock screen (008) are later built on that same service.

It delivers item 1 of the "Proposed spec order" in `docs/discovery.md`, with one change decided by
the user on 2026-12-24: the phone is known to play Opus, so proving that is not a goal here, and
checking the header output gain moves to 002. The clip exists to exercise the service, not the
codec.

## Requirements

### Functional Requirements

- [x] **REQ-1 (Build)**: `bin/build` must produce an installable debug APK from a clean clone, on a
      host that has Docker and no JDK, Android SDK or Gradle.
- [x] **REQ-2 (Test)**: `bin/test` must run the JVM tests and exit non-zero when one fails.
- [x] **REQ-3 (Lint)**: `bin/lint` must run Android lint and exit non-zero on an error. `NewApi`,
      `HardcodedText` and `SetTextI18n` must be errors.
- [ ] **REQ-4 (Install)**: `bin/install` must install the built APK on the phone, over USB or
      wireless ADB, updating the app in place when it is already there.
- [x] **REQ-5 (Logs)**: `bin/logcat` must stream the log of Blaster only, until interrupted.
- [x] **REQ-6 (Identity)**: The app must be installed as `com.dientuki.blaster` and appear in the
      launcher as "Blaster".
- [ ] **REQ-7 (Player screen)**: The app must open on a single screen showing the clip's title and
      one button that plays or pauses it. The button must always reflect the real playback state,
      including changes made from the notification.
- [ ] **REQ-8 (Bundled clip)**: The app must play one `.opus` clip shipped inside the APK, about a
      minute long and free to redistribute. When it ends, playback stops, and play starts it again
      from the beginning.
- [x] **REQ-9 (Background playback)**: Playback must continue when the user leaves the app, turns
      the screen off, or swipes the app away from recents while it is playing.
- [x] **REQ-10 (Media notification)**: While the clip plays, the system media notification must
      show its title and a working play/pause control. Tapping it must open the app.
- [x] **REQ-11 (Interruptions)**: Playback must pause for a phone call or when another app starts
      playing media, and when headphones are disconnected. It must not resume by itself after
      headphones are disconnected. Connecting headphones may start the music only while it waits for sound (spec `040`,
      REQ-4).
      *Seen on the emulator with Android 11, 2026-12-30.*

### Non-Functional & Operational Requirements

- [ ] **NFR-1 (Stable signature)**: The debug signing key must be generated on first use, kept
      outside the repository, and survive rebuilding the container and its image, so that a new
      build always updates the installed app.
- [x] **NFR-2 (Phone authorization)**: The phone's ADB authorization must survive between wrapper
      runs: the user accepts or pairs the computer once, not on every install.
- [ ] **NFR-3 (Clear failure)**: `bin/install` and `bin/logcat` must exit non-zero with a message
      naming the problem when no phone is connected, when it is not authorized, or when several
      are connected.
- [x] **NFR-4 (File ownership)**: Files the wrappers write into the repository must belong to the
      host user, not to root.
- [x] **NFR-5 (Cached builds)**: A second `bin/build` must reuse the dependencies already
      downloaded.
- [x] **NFR-6 (No network)**: The merged release manifest must contain neither `INTERNET` nor
      `ACCESS_NETWORK_STATE`, including any contributed by a library, and playback must work
      without them.
- [x] **NFR-7 (Idle)**: When the app has been swiped away and nothing is playing, the playback
      service must not stay running.

## Android Surface Delta

| Kind | Change | Article |
| :-- | :-- | :-- |
| Permission | `android.permission.FOREGROUND_SERVICE` added: background playback | III, IV |
| Permission | `android.permission.FOREGROUND_SERVICE_MEDIA_PLAYBACK` added: required on Android 14+, ignored on Android 11 | III, IV |
| Permission | `android.permission.WAKE_LOCK` added: playback with the screen off | III, IV |
| Permission | `INTERNET` and `ACCESS_NETWORK_STATE` removed from the merge if a library adds them | III |
| Component | Launcher activity added: the player screen | VII |
| Component | Media playback foreground service added, reachable by the system's media controls | VII |
| Dependency | Kotlin and the Android Gradle Plugin added: the stack itself | X, XIII |
| Dependency | Jetpack Compose (with Material 3 and its activity integration) added: the UI stack; the platform only offers XML views | IV, X, XIII |
| Dependency | Media3 ExoPlayer and Session added: the platform has no player with an integrated session, service and notification | IV, X, XIII |
| Dependency | JUnit added, tests only: `bin/test` needs a runner | XIII |
| Minimum API | No behaviour above API 30. The foreground service type permission is declared only so newer phones behave the same | IV |

`POST_NOTIFICATIONS` is not requested: Android exempts media session notifications from it.
No storage permission is needed, because the clip is inside the APK.

## User-Facing Text

| Resource name | Text | Shown when |
| :-- | :-- | :-- |
| `app_name` | `Blaster` | Launcher and system settings |
| `clip_title` | `Test clip` | Player screen and media notification |
| `action_play` | `Play` | Button while paused or stopped |
| `action_pause` | `Pause` | Button while playing |
| `playback_channel_name` | `Playback` | Name of the notification channel in system settings |

The app has no failure text: its only input ships inside the APK, so there is no failure the user
can cause or fix. Wrapper messages (NFR-3) are terminal output, not app text, and are written in
English.

## Data Model Changes

None.

## Acceptance Criteria

- [x] **AC-1**: Given a clean clone and a host without JDK, Android SDK or Gradle, when `bin/build`
      runs, then it exits 0, prints the path of the APK, and every file it created in the
      repository belongs to the host user.
- [x] **AC-2** (pending: the user runs `bin/build` offline): When `bin/build` runs a second time with the network disconnected, then it exits 0.
- [x] **AC-3**: `bin/test` exits 0; with a deliberately failing test added temporarily, it exits
      non-zero and names that test.
- [x] **AC-4**: `bin/lint` exits 0; with a literal `android:text` added temporarily to a layout, it
      exits non-zero and reports `HardcodedText`.
- [x] **AC-5**: Given the phone connected and authorized, when `bin/install` runs, then "Blaster"
      appears in the launcher and opens on the player screen.
- [ ] **AC-6**: Given the app installed, when the build image is rebuilt from scratch and
      `bin/build` and `bin/install` run again, then the app updates without being uninstalled and
      the phone does not ask for authorization again.
- [ ] **AC-7 (failure)**: Given no phone connected, when `bin/install` or `bin/logcat` runs, then
      it exits non-zero with a message saying that no phone was found.
- [x] **AC-8**: Given the app open, when the user taps Play, then the clip sounds, the button
      changes to Pause, and the media notification appears with "Test clip".
- [x] **AC-9**: Given the clip playing, when the user turns the screen off or swipes the app away
      from recents, then it keeps sounding and can be paused from the notification.
- [x] **AC-10**: Given the clip playing, when the user pauses it from the notification and taps the
      notification, then the app opens with the button showing Play.
- [x] **AC-11**: Given the clip has reached its end, when the user taps Play, then it plays again
      from the beginning.
- [x] **AC-12 (failure)**: Given the clip playing, when a phone call comes in, then it pauses.
      *Seen on the emulator with Android 11, 2026-12-30.*
- [x] **AC-13 (failure)**: Given the clip playing through headphones, when they are disconnected,
      then it pauses and nothing sounds through the speaker.
      *Seen by the user on 2026-12-26, turning off Bluetooth headphones.*
- [x] **AC-14**: The merged release manifest contains no `INTERNET`, no `ACCESS_NETWORK_STATE` and
      no storage permission.
- [x] **AC-15** (pending: not confirmed on the phone): Given the clip paused, when the user swipes the app away from recents, then the
      media notification disappears.
- [x] **AC-16**: While `bin/logcat` runs, opening Blaster prints its log lines and using another
      app prints none.

## Out of Scope

- **Checking Opus decoding and the header output gain.** The phone is known to play Opus. The
  gain is checked in 002, with the R128 gains.
- **Reading tags or covers.** The title is a fixed string and the notification has no cover. 002
  reads tags.
- **Choosing a file or a folder.** 003 adds the SAF picker.
- **Queue, previous, next and a seek bar.** There is one clip. 005 brings the queue.
- **Room, DataStore, Coil and Glance.** Each enters the build with the first spec that uses it.
- **Release signing.** Development uses the debug key. Moving to a release key later requires
  uninstalling the app once, which loses its data.
- **Resuming playback after a reboot.** There is no history yet to resume from.
- **Continuous integration.** The wrappers run on the user's machine only.
