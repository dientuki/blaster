---
title: Store Readiness — Tasks
last_updated: 2026-12-27
status: In Progress
---

# TASKS: Store Readiness (`tasks.md`)

## Legend

| Marker | Meaning |
| :-- | :-- |
| `[build]` | The build itself: `bin/`, the Docker image, Gradle files, `gradle/libs.versions.toml`. |
| `[app]` | Kotlin and resources under `app/`, with the tests that prove them. |
| `[phone]` | A check on a running app: on the user's phone within Article XV, or on the emulator where the task says so. What only the user can do goes to `docs/pending.md`. |
| `[docs]` | Prose only: `CLAUDE.md`, `docs/`, the feature's own files. |
| `[P]` | Independent of the other `[P]` tasks in the same group: may be done in any order. |
| `→ Tnnn` | Blocked by that task. |

Exactly one tag per task. A task is one coherent change that can be finished **and verified** on
its own; a task that cannot be checked off without also doing another is scoped wrong. An `[app]`
task owed a test under Article IX includes that test: the code and the test that proves it land
together.

## Before starting

Spec `002`, the mockup, `docs/discovery.md` and the constitution (1.7.0) already say what this feature changes. The emulator is
only reached through `bin/emulator`, never `bin/adb`. If T001 or T002 cannot be done, do T003 to T008 and T012 all the same, and
name T009, T010 and T011 in the entry under "Blocked".

## Tasks

The code is in `app/src/main/java/com/dientuki/blaster/`, the tests in `app/src/test/java/com/dientuki/blaster/`.

### Group 1 — the emulator

- [x] **T001** `[build]` Write `Dockerfile.emulator`, on top of the build image and with the Android version as a build
      argument, and the service `emulator` in `compose.yaml`, in a profile of its own: `/dev/kvm`, the repository read-only, its
      own network and `adb` server, no published port. It does not run as root.
      *Done when:* the images of 30 and of 37 build, `emulator -accel-check` in each says that KVM is usable, and
      `docker compose config` without the profile gives the same `build` and `adb` services as before.
- [x] **T002** `[build]` Write `bin/emulator`: `start 30` or `start 37` waits until Android has started, `install` installs the debug
      APK, `adb …` passes its arguments, `stop` removes the container. Each start is empty. → T001
      *Done when:* with each version, `start`, `install` and opening Soundwave work, and a screenshot shows Home;
      `bin/emulator adb devices` lists only the emulator, `bin/adb devices` never lists it, and after `stop` no container is left.
      `bin/build` and `bin/test` exit 0 with no emulator image built.

### Group 2 — the permission

- [x] **T003** `[app]` In `LockStyle.kt`, make System the one at first, both for nothing saved and before reading, and add
      `lacksNotifications(context)`, `false` below Android 13; use it in `LockScreenNotifier.kt` (REQ-2, NFR-4).
      *Done when:* `bin/test` passes `LockPermissionTest` on Android 11 and 13: missing only on 13 and until given; System with
      nothing saved; a saved choice kept.
- [x] **T004** `[app]` In `SettingsPages.kt`, ask for the permission when Blaster's is tapped and it is missing, and show
      `lock_blocked` with `lock_open_settings` while Blaster's is chosen and it is missing, looking again on each resume, as the mockup's
      `settings-lock-screen-blocked`. Add both strings in English and Spanish (REQ-2, REQ-3). → T003
      *Done when:* `bin/build` and `bin/lint` exit 0, and nothing else in the code asks for a permission.

### Group 3 — the backup

- [x] **T005** `[app]` In a new `BackupCopy.kt`, write `copyForBackup` as "Approach" of `plan.md` says: `VACUUM INTO`, every table but those
      on the list emptied, their rows of `sqlite_sequence` too, and `VACUUM` (REQ-4, NFR-1, NFR-2).
      *Done when:* `bin/test` passes `BackupCopyTest` for everything that "Tests" of `plan.md` lists for it (AC-2).
- [x] **T006** `[app]` In `BackupCopy.kt`, write what is done on restoring: the copy moved to the place of `playlists`, the `-wal`, `-shm` and
      `-journal` beside it removed, and `last_scan` and `scanned_library_version` forgotten in the settings (REQ-5). → T005
      *Done when:* `bin/test` passes `BackupCopyTest` for a restore over an existing database with a `-wal`, which Room then opens with the
      restored favorites; for settings that keep the other choices and lose those two; and for a restore with no copy, which changes nothing.
- [x] **T007** `[app]` Add the agent to `BackupCopy.kt`, the two files of rules in `res/xml/`, and in `AndroidManifest.xml`
      `backupAgent`, `fullBackupOnly`, `fullBackupContent` and `dataExtractionRules`. The agent never casts its context to
      `BlasterApplication` (REQ-4, REQ-5, NFR-3). → T006
      *Done when:* `bin/build`, `bin/test` and `bin/lint` exit 0; the merged release manifest names the agent and both rules, and its
      `uses-permission` lines are the same as before (AC-6).

### Group 4 — the checks

- [ ] **T008** `[phone]` On Soundwave, on the phone (AC-7, NFR-5). → T004, T007
      1. With a favorite, a playlist, a folder, a changed order and a queue made with the version of `master`, run `bin/install`: all are there.
      2. Clear Soundwave's data. Settings, Lock screen: System is chosen. Choose Blaster: nothing is asked and no notice shows. Close
         the app and open it: Blaster is still chosen.

      *Done when:* each was seen.
- [ ] **T009** `[phone]` On the emulator with 30 and again with 37, make and restore a copy, with the commands of "Verification" in
      `plan.md` (AC-1, AC-2; REQ-4, REQ-5, NFR-2). Make the copy while music plays. → T002, T007
      *Done when:* in both, `bmgr` says `Success`; the copy holds the copy of `playlists` and the settings and neither `library` nor `covers`; after
      uninstalling and installing, the favorite, the playlist and the choice are there, the folder says "Access lost. Add it again", History
      is empty and no time of a scan shows; with the folder added again the playlist plays, and Recently added follows the dates of the files.
- [ ] **T010** `[phone]` On the emulator with 37, the permission: steps 1 to 3 of its list in "Verification" (AC-4, AC-5). → T002, T004
      *Done when:* each step was seen, with screenshots.
- [ ] **T011** `[phone]` On the emulator with 37, play with Blaster closed: step 4 of that list (AC-3, REQ-1). → T002
      *Done when:* from the widget, the notification and `MEDIA_PLAY` the position advances and there is no `AudioHardening` line for
      Blaster. If one is silenced, record it under "Blocked" with the log: how to fix it is not decided.

### Group 5 — closing

- [ ] **T012** `[docs]` Bring the documents in line. → T008
      - `CLAUDE.md`: `bin/emulator`, `Dockerfile.emulator`, `BackupCopy.kt` and the current state.
      - `.claude/skills/VENDORED.md`: the emulator among what was searched with nothing vendored.
      - `README.md`: Android's own backup may carry Favorites, the playlists and the settings, and never what was heard.
      - `docs/play-store.md`: the lock screen is optional, not the one at first, and asks for notifications; the full-screen permission stays open;
        what was seen on Android 17; the privacy policy has to mention the backup.
      - `docs/pending.md`: headphones and the watch on Android 17; and that whoever never chose a lock screen now gets the system's.

      *Done when:* each agrees with the code.
- [ ] **T013** `[docs]` Walk the acceptance criteria in `spec.md`, tick each box seen holding, set `status: Implemented` on `spec.md` and
      `plan.md` and `status: Done` here. → T009, T010, T011, T012
      *Done when:* every box is ticked, or the open ones are in `docs/pending.md` and the spec stays `Approved`.

## Blocked

Anything stopped on rather than worked around. Empty is the normal state; a non-empty entry is a
decision waiting for the user.

| Task | What blocked it | Needs |
| :-- | :-- | :-- |

A permission, dependency, component or string that the spec does not list always lands here
(the plan's Surface Freeze): it is never added from inside a task.
