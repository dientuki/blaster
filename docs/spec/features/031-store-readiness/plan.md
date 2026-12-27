---
title: Store Readiness — Implementation Plan
spec_version: 0.2.0
last_updated: 2026-12-27
status: Approved
---

# PLAN: Store Readiness (`plan.md`)

## Approach

Three parts that share nothing, and a tool to check them. Each part can be finished if another is stuck.

**The emulator comes first**, because the backup and Android 17 can only be seen there (constitution, Article XV). It is a
second image, `Dockerfile.emulator`, built on top of the build image, so that neither `bin/build` nor CI grows. It takes the
Android version as a build argument: 30 or 37, each in its own image, built only when asked for. The container keeps its own
network and its own `adb` server, and publishes no port. That is what makes the two worlds separate: `bin/adb` and `bin/install` cannot see
the emulator, and `bin/emulator` cannot see the phone. Sharing the `adb` service was rejected: `require_phone` would find two
devices, and a wrong `-s` would reach the phone. The virtual device is created when the container starts and dies with it.

**The permission.** `LockScreenNotifier` already checks it before showing. That check becomes one function,
`lacksNotifications(context)`, in `LockStyle.kt`, used by the notifier and by the page of Settings. It is `false` below Android 13, which
keeps everything about this away from the phone of record. The page asks with `rememberLauncherForActivityResult` when Blaster's is tapped, and
shows the notice while the function says so, looking again at each resume: that covers the answer to the question and the return from Android's
settings. Nothing is saved: Blaster asks only on that tap, so there is no "already asked" to remember. The one at first
changes in `LockStyleSetting`, in its two places: the value for nothing saved, and the one before reading.

**The backup.** Android copies files, by rules in XML. With only rules, `playlists` would go whole, with what was heard in it.
Moving those tables to another database was rejected: a migration that moves data the user cannot get back, for the sake of a copy. Instead a backup agent, `BackupCopy`, makes a copy of
the database without them, and the rules name that copy and the settings, and nothing else:

1. `onFullBackup` calls `copyForBackup(database, copy)` and then `super.onFullBackup`, which follows the rules, and always
   deletes the copy. With no database yet, there is no copy.
2. `copyForBackup` runs `VACUUM INTO`, one SQL order that writes a whole, consistent copy even while others write (NFR-2). In
   the copy it empties **every table but those on a list** (`favorite`, `playlist`, `playlist_song`, `room_master_table`,
   `android_metadata`), and their rows in `sqlite_sequence`, which would tell how many songs were heard. Then `VACUUM`, because
   SQLite leaves deleted rows readable in the file. A list of what stays, not of what goes: a table added later is left
   out until someone decides otherwise.
3. `onRestoreFinished` moves the copy to where Room looks for `playlists`, removes any `-wal`, `-shm` and `-journal` beside it, and forgets
   `last_scan` and `scanned_library_version` in the settings. With the second one there, the scan would believe that it is not the first and date every song today.

`VACUUM INTO` keeps the version number of the database, so Room opens it and migrates it if the app is newer.

`android:fullBackupOnly="true"` is what makes Android use the rules with an agent of our own; without it, it expects another kind of backup and
copies nothing, with no error. While a backup runs, Android starts the process with the plain `Application`, not
`BlasterApplication`: the agent must never cast to it.

**Android 17** is expected to need no code. Google's page says that a foreground service started by a tap on a widget or a
notification, or by a media key, may sound, and recommends `MediaSessionService`, which Blaster uses. It is checked; if it fails, it is a block, not an improvisation.

**Reused**: `LockStyleSetting`, `LockSettingsScreen`, `Note`, `Context.settings`, `openPlaylistDatabase`, `LibraryFolders` (a
folder without access can be added again, and says "Access lost"), `bin/lib.sh`.

## New Concepts

| Concept | What it is | Closest equivalent |
| :-- | :-- | :-- |
| `BackupAgent` | A class that Android calls to make and to restore the copy, with the app closed | A `pre-backup` and `post-restore` hook |
| Backup rules in XML | Which files go. Once one `<include>` is there, nothing else goes | `files` in `package.json` |
| `VACUUM INTO` | SQLite writes a clean, consistent copy of the database to another file | `pg_dump` to a file, in one order |
| `rememberLauncherForActivityResult` with `RequestPermission` | Asks Android for a permission and gets the answer in a callback | `await Notification.requestPermission()` |
| `LifecycleResumeEffect` | Runs each time the screen is in front again | `useEffect` with a `visibilitychange` listener |
| `Build.VERSION.SDK_INT` guard | What exists only from one version of Android on | `if ('share' in navigator)` |

## Files

Kotlin files are in `app/src/main/java/com/dientuki/blaster/`, tests in `app/src/test/java/com/dientuki/blaster/`.

| File | New / Modified | What changes |
| :-- | :-- | :-- |
| `Dockerfile.emulator` | New | From the build image: the libraries the emulator needs, `emulator`, and `system-images;android-30;default;x86_64` or `system-images;android-37.0;default;x86_64` |
| `compose.yaml` | Modified | A service `emulator`, in a profile of its own, with `/dev/kvm`, the repository read-only, and no port |
| `bin/emulator` | New | `start 30` or `start 37`, `install`, `adb …`, `stop` |
| `.claude/skills/VENDORED.md` | Modified | The row of the emulator |
| `LockStyle.kt` | Modified | System at first; `lacksNotifications` |
| `LockScreenNotifier.kt` | Modified | Uses `lacksNotifications` |
| `SettingsPages.kt` | Modified | `LockSettingsScreen` asks, and shows the notice with its button |
| `values/strings.xml`, `values-es/strings.xml` | Modified | `lock_blocked`, `lock_open_settings` |
| `BackupCopy.kt` | New | The agent and `copyForBackup` |
| `res/xml/backup_rules.xml` | New | Android 11: `<full-backup-content>` with the two files |
| `res/xml/data_extraction_rules.xml` | New | Android 12 and later: the same two in `<cloud-backup>` and in `<device-transfer>` |
| `AndroidManifest.xml` | Modified | `backupAgent`, `fullBackupOnly`, `fullBackupContent`, `dataExtractionRules` |
| `LockPermissionTest.kt`, `BackupCopyTest.kt` | New | See Tests |
| `README.md`, `docs/play-store.md`, `docs/pending.md`, `CLAUDE.md` | Modified | What each says of the backup, the lock screen, the emulator and the current state |

The two files the rules name, both with `domain="file"`: `backup/playlists` and `datastore/settings.preferences_pb`.

## Steps

1. The emulator: image, service and wrapper. Provable by itself: both versions start, take the APK and open it.
2. The lock screen at first and the permission, with its test. **Provable with `bin/test`.**
3. `copyForBackup`, with its test. **Provable with `bin/test`.**
4. The agent, the rules and the manifest. Provable with `bin/build` and `bin/lint`.
5. The backup on the emulator, with 30 and with 37 (AC-1, AC-2).
6. The permission and Android 17 on the emulator with 37 (AC-3, AC-4, AC-5).
7. The phone (AC-7).
8. The documents.

2 and 3 need nothing of the rest; 4 needs 3; 5 and 6 need 1. If 1 cannot be done, 2, 3 and 4 are still finished, and the block names 5 and 6.

## Skills

| Piece | Official skill | Decision |
| :-- | :-- | :-- |
| Android Emulator | github.com/android/skills, searched on 2026-12-27: no skill of its own; `android-cli` also drives emulators | Left out: it is a host install (Article I), already in `VENDORED.md` |

Of those vendored, `docker-build-strategies` applies to step 1, `android-permissions-security` to steps 2 and 4.

## Surface Freeze

- **`android:allowBackup="false"`**: the user wants the copy.
- **Asking when music plays, when the app opens, or for the full-screen permission**: the spec asks only on the tap in Settings.
- **A notice of the missing permission outside Settings.**
- **A migration, or a second database for what was heard.**
- **`PROPERTY_USE_RESTRICTED_BACKUP_MODE` or `backupInForeground`**: the agent needs neither.
- **The emulator in CI, in `bin/test`, or as a requirement of another wrapper.**
- **An image of the emulator with Google Play, or a published port.**

## Data Model

None. `playlists` stays at version 5 and `library` is not touched.

## Risks

| Risk | How it fails | Mitigation |
| :-- | :-- | :-- |
| A deleted row still in the file | Silent: what was heard reaches Google | `VACUUM` after emptying; the test looks for the bytes of a path that was only heard |
| A table added later goes in the copy | Silent, the same | The list is of what stays; the test goes through every table |
| `fullBackupOnly` missing, or a wrong path in a rule | Silent: nothing is copied | AC-1 on the emulator, in both versions, since each reads other rules |
| The settings bring the version of the scan | Silent: Recently added shows any song as new | Forgotten on restoring; AC-1 looks at the time of the scan and at Recently added |
| A `-wal` from a previous database beside the restored one | The database is damaged | Removed on restoring |
| The agent casts its context to `BlasterApplication` | It fails only during a backup | It uses only the plain context; AC-1 |
| The user's lock screen changes without a word | They never chose one, and the system's shows | It is the user's decision; `docs/pending.md` tells them to choose Blaster's again if they want it |
| A test left `LockStyle.Blaster` as the one at first | A test that passes for the wrong reason | `LockPermissionTest` checks the choice with nothing saved |
| Libraries missing in the image of the emulator | It does not start, with an error that names the library | They are added one by one until `emulator -accel-check` and the start pass |
| The emulator is slower than a phone | A time measured there means nothing | No time is measured there |
| Android 17 silences a play | Silent: the position advances and nothing sounds, or it does not advance | The log is searched for `AudioHardening`, with `cmd audio set-enable-hardening enable` |

## Tests

- `BackupCopyTest.kt`, with Robolectric and the real `PlaylistDatabase`: defends against a copy that takes along what the user
  heard, or that Room cannot open. With 5,941 favorites, all also in a playlist, a queue, History and listens: in the copy,
  every table but those on the list is empty; a path that was only heard is nowhere in its bytes; it is under 5 MB; Room opens it and finds the
  favorites and the playlist in order; the original is untouched. A copy made while another connection writes opens too. With no database, there is no copy.
- `LockPermissionTest.kt`, with Robolectric as Android 11 and as Android 13: defends against a permission asked where it does not
  exist, or a lock screen that never shows with nobody told. On 30 nothing is missing; on 33 it is, until given. With nothing
  saved the choice is System, and one saved is kept. The interface is not tested on the JVM: Compose has no test library here.

No fixture is loaded: the feature reads no tag. The rules in XML and the agent's own calls need Android: AC-1.

## Verification

```bash
bin/test
bin/lint
bin/build
```

`bin/build` leaves the merged release manifest: the same `uses-permission` lines as before, the agent and the two rules (AC-6).

**On the emulator, with 30 and then with 37** (AC-1, AC-2). Start it, install, push two files of `app/src/test/resources/` to a folder of its
storage, add it to Soundwave through Android's picker. Make a favorite and a playlist, change a choice (sorting), play a song to its end. Then:

```bash
bin/emulator adb shell bmgr enable true
```

```bash
bin/emulator adb shell bmgr transport com.android.localtransport/.LocalTransport
```

```bash
bin/emulator adb shell bmgr backupnow com.dientuki.blaster.dev
```

It must say `Success`. The copy is in the data of `com.android.localtransport`; as root (`bin/emulator adb root`), list what it holds and its size. Uninstall, install, which
restores by itself, and open the app.

**On the emulator with 37** (AC-3 to AC-5):

1. A new install, a folder added, music playing: nothing is asked. Lock: the system's controls.
2. Settings, Lock screen, Blaster: Android asks. Refuse: the notice shows, the music goes on. Close from recents and open: nothing is asked. "Open
   settings", allow, go back: the notice is gone.
3. `appops set com.dientuki.blaster.dev USE_FULL_SCREEN_INTENT allow`, play, turn the screen off and on: Blaster's lock screen.
4. `cmd audio set-enable-hardening enable`. Pause, swipe the app away, wait for the service to end, and play: with the widget, added by hand
   with `input`; with the notification, if it is still there; with `input keyevent MEDIA_PLAY`. Each time the position in `dumpsys media_session`
   advances and neither `logcat` nor `dumpsys audio` has an `AudioHardening` line for Blaster.

**On the phone** (AC-7), on Soundwave: clear its data and open Settings, Lock screen. NFR-5 is seen before clearing it: `bin/install` over the
previous version keeps Favorites, playlists, folders, choices made and the queue.
