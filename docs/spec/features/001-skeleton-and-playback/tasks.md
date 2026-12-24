---
title: Skeleton and Playback — Tasks
last_updated: 2026-12-24
status: In Progress
---

# TASKS: Skeleton and Playback (`tasks.md`)

## Legend

| Marker | Meaning |
| :-- | :-- |
| `[build]` | The build itself: `bin/`, the Docker image, Gradle files, `gradle/libs.versions.toml`. |
| `[app]` | Kotlin and resources under `app/`, with the tests that prove them. |
| `[phone]` | A check only the user can do on the phone: install, tap, look, listen. Claude prepares it (`bin/build`, `bin/install`) and states exactly what to check; the user reports the result. |
| `[docs]` | Prose only: `CLAUDE.md`, `docs/`, the feature's own files. |
| `[P]` | Independent of the other `[P]` tasks in the same group: may be done in any order. |
| `→ Tnnn` | Blocked by that task. |

## Tasks

### Group 1 — the build

- [x] **T001** `[docs]` Add rows for JUnit and Eclipse Temurin to `.claude/skills/VENDORED.md`.
      *Done when:* every piece in the plan's version table has a row under `## Searched`.
- [x] **T002** `[build]` Write `Dockerfile`, `.dockerignore`, `compose.yaml`, `.gitignore`,
      `bin/lib.sh` and `bin/adb`. → T001
      *Done when:* `bin/adb version` builds the image and prints the ADB version, a second run does
      not rebuild it, and `~/.local/share/blaster` belongs to the host user.
- [x] **T003** `[build]` Write the Gradle files, `bin/build`, and the least `app/` that compiles:
      the manifest with only the launcher activity, `app_name`, the launcher icon and an empty
      `MainActivity`. → T002
      *Done when:* `bin/build` exits 0 and prints the path of a debug APK; the same holds in a copy
      of the repository's files with an empty data directory, and no file there belongs to root
      (AC-1).
- [x] **T004** `[build]` Make `bin/build` produce the merged release manifest and fail when it is
      missing or holds a network or storage permission. → T003
      *Done when:* `bin/build` exits 0, and exits non-zero naming the permission when `INTERNET` is
      added temporarily to the manifest.
- [x] **T005** `[build] [P]` Write `bin/test`, with JUnit in the module. → T003
      *Done when:* `bin/test` exits 0, and exits non-zero naming the test when a failing one is
      added temporarily (AC-3).
- [x] **T006** `[build] [P]` Write `bin/lint`, with `NewApi`, `HardcodedText` and `SetTextI18n` as
      errors. → T003
      *Done when:* `bin/lint` exits 0, and exits non-zero reporting `HardcodedText` when a layout
      with a literal `android:text` is added temporarily (AC-4).
- [x] **T007** `[build] [P]` Write `bin/install` and `bin/logcat`. → T003
      *Done when:* with no phone connected, both exit non-zero saying that no phone was found
      (AC-7).

### Group 2 — the toolchain on the phone

- [x] **T008** `[phone]` Connect and authorize the phone, by USB or by pairing over Wi-Fi with
      `bin/adb`, and install the empty app. → T004, T007
      *Done when:* the user confirms that "Blaster" is in the launcher and opens (first half of
      AC-5), and that `bin/logcat` prints lines while Blaster opens and none while another app is
      used (AC-16).
- [ ] **T009** `[phone]` Remove the build image and the containers, then run `bin/build` and
      `bin/install` again. Then disconnect the computer from the network and run `bin/build` once
      more. → T008
      *Done when:* the app updates without being uninstalled, the phone does not ask for
      authorization again (AC-6), and the build with no network exits 0 (AC-2).

### Group 3 — playback

- [x] **T010** `[app]` Generate `app/src/main/res/raw/test_clip.opus`, a synthetic melody of about
      one minute, and declare `.opus` as not compressible. → T003
      *Done when:* `bin/build` exits 0 and the clip is stored uncompressed inside the APK.
- [x] **T011** `[app]` Write `PlaybackService` with its manifest entry, permissions, notification
      icon and strings, and remove the network permissions Media3 declares. → T004, T010
      *Done when:* `bin/build` exits 0, which proves the merged release manifest is clean (AC-14),
      and `bin/lint` exits 0.
- [x] **T012** `[app]` Write `PlayerScreen` and connect it to the service from `MainActivity`.
      → T011
      *Done when:* `bin/build`, `bin/test` and `bin/lint` exit 0.

### Group 4 — playback on the phone, and docs

- [x] **T013** `[phone]` Install and check playback from the app and the notification. → T009, T012
      *Done when:* the user confirms the player screen (AC-5), Play with its notification (AC-8),
      pausing from the notification and tapping it (AC-10), and playing again after the end
      (AC-11); `bin/logcat` shows no crash and no security exception.
- [ ] **T014** `[phone]` Check background playback and interruptions. → T013
      *Done when:* the user confirms playback with the screen off and after swiping the app away
      (AC-9), the notification leaving when swiped away while paused (AC-15), the pause on a call
      (AC-12) and on disconnecting headphones (AC-13).
- [x] **T015** `[docs]` Update `CLAUDE.md`: layout, wrappers including `bin/adb`, JDK and Gradle in
      the image, the data directory, and the current state. → T012
      *Done when:* it describes only what exists and no longer says that there is no code, no
      `bin/` and no git repository.
- [ ] **T016** `[docs]` Walk the acceptance criteria in `spec.md`, tick each box, set
      `status: Implemented` on `spec.md` and `plan.md` and `status: Done` here. → T014, T015
      *Done when:* every criterion seen holding is ticked, and any other says what it waits on.

## Blocked

| Task | What blocked it | Needs |
| :-- | :-- | :-- |
| T014 | Disconnecting headphones (AC-13) and swiping the app away while paused (AC-15) were left for later by the user. AC-9 and AC-12 held. | Those two checks on the phone. |
| T016 | Waits on AC-2, AC-13 and AC-15; the other criteria are ticked. | T009 and T014. |
| T009 | The offline build (AC-2) is not checked yet: the user will run it at the next reboot. The update without reauthorization (AC-6) held. | The user runs `bin/build` with the computer offline. |

A permission, dependency, component or string that the spec does not list always lands here
(the plan's Surface Freeze): it is never added from inside a task.
