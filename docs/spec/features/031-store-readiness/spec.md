---
title: Store Readiness
spec_version: 0.2.0
created_at: 2026-12-27
last_updated: 2026-12-27
status: Approved
---

# SPEC: Store Readiness (`spec.md`)

## Context & Goal

Blaster was made for one phone with Android 11. Before it can reach other people, three technical problems have to go.
Two are expected on newer phones and were never tried: Android 17 may silence music started with the app closed, and
since Android 13 Blaster's own lock screen needs a permission that the app never asks for. The third is silent: the
manifest says nothing about Android's automatic backup, which is on by default, so Favorites, the playlists and the
history may be copied to the user's Google account. Over 25 MB Android copies nothing at all, and the saved covers
alone may take more than that.

Once this ships, music started from outside sounds on Android 17, the lock screen asks for what it needs or says why it
does not show, and the backup holds what cannot be made again and nothing else.

Each fix is worth having without the store, so this spec does not decide to publish. That needs an amendment of
Article IV; what else it needs is in `docs/play-store.md`. None of this is in the "Scope" of `docs/discovery.md`, which
lists features: approving this spec widens it with the automatic backup.

The user has no phone newer than Android 11. By their decision of 2026-12-27, what needs one is checked on an emulator that
runs in the container (constitution 1.7.0, Article XV). This spec brings it.

## Requirements

### Functional Requirements

**Android 17**

- [ ] **REQ-1 (Heard on Android 17)**: On Android 17, with the app closed, a play from the widget, the media
      notification or headphones must sound, as it does on Android 11. Nothing is known to fail: if it sounds as it is,
      there is nothing to change. *Seen with the widget, the notification and the play key; headphones are
      pending (`docs/pending.md`).*

**Permission for the lock screen**

Android's own media notification does not need the notification permission; only Blaster's lock screen does.

- [x] **REQ-2 (Asked for)**: The system's lock screen must be the one at first, on every version of Android; whoever chose one
      keeps it. On Android 13 or later, Blaster must ask for the notification permission when the user chooses Blaster's in
      Settings, Lock screen, and at no other moment. Blaster's stays chosen whatever the answer. Decided by the user on
      2026-12-27.
- [x] **REQ-3 (Refused)**: If the user refuses, music must play the same and the system's controls must show on the
      lock screen. Blaster must not ask again by itself. While Blaster's is chosen and the permission is missing, Settings, Lock screen must say that Blaster's cannot show and
      offer to open Android's settings for it. With the permission given there, the notice must go away.

**Automatic backup**

- [ ] **REQ-4 (What is copied)**: Android's backup must hold Favorites, the playlists and the choices made in Settings.
      It must not hold what the user heard (History, the record of each listen, the last queue), nor the library, the saved
      covers or the export file. The same goes for a transfer from one phone to another. Decided by the user on 2026-12-27:
      what they hear does not leave the phone, so on a new one Recently played and the mixes made from listens start empty.
      *The backup was seen; a transfer between phones is pending (`docs/pending.md`).*
- [x] **REQ-5 (Restored)**: On a new install with a restored copy, the playlists, Favorites and choices must be there.
      Android does not restore the access to the folders, so each must show "Access lost. Add it again", as in `005`.
      Once added again, its music must be scanned in full, as on a first scan: Recently added must follow the dates of the files,
      and Settings must not show the time of a scan made on another phone. The songs of Favorites and the playlists must play.

### Non-Functional & Operational Requirements

- [x] **NFR-1 (Under the limit)**: With the user's library of 5,941 songs, what is copied must stay well under the 25 MB
      from which Android copies nothing: 5 MB at most.
- [x] **NFR-2 (No half copies)**: A copy made while music plays or a playlist is being saved must not restore a damaged
      database.
- [x] **NFR-3 (Still offline)**: Blaster must declare no network permission (Article III). The copy is made by Android,
      not by the app.
- [x] **NFR-4 (Android 11 the same)**: On the phone of record nothing the user sees may change but one thing: whoever never chose a
      lock screen gets the system's. Besides that, only what is backed up changes.
- [x] **NFR-5 (Upgrade)**: Installing this over the previous version must keep Favorites, the playlists, the folders, the
      choices made and the last queue.

## Android Surface Delta

| Kind | Change | Article |
| :-- | :-- | :-- |
| Permission | None added. `POST_NOTIFICATIONS`, already declared, is now asked for on Android 13 and later | III, IV |
| Component | One backup agent, `BackupCopy`, named in `<application>`. Only Android's backup can call it | VII |
| Manifest | On `<application>`: `backupAgent`, `fullBackupOnly`, `fullBackupContent` for Android 11 and `dataExtractionRules` for Android 12 and later | II, III |
| Dependency | None | IV, X, XIII |
| Minimum API | Asking for `POST_NOTIFICATIONS` (33), behind a guard. Android 11 has no such permission, and there Blaster's lock screen shows once chosen. `dataExtractionRules` (31) is ignored there | IV |

## User-Facing Text

| Resource name | Text | Spanish | Shown when |
| :-- | :-- | :-- | :-- |
| `lock_blocked` | `Blaster can't show its lock screen: notifications are off.` | `Blaster no puede mostrar su pantalla de bloqueo: las notificaciones están desactivadas.` | Settings, Lock screen, with Blaster chosen and the permission missing |
| `lock_open_settings` | `Open settings` | `Abrir ajustes` | The button beside that notice |

The question of the permission itself is worded by Android.

## Data Model Changes

None. What is left out of the copy is left out while making it: the database does not change.

## Acceptance Criteria

**The backup, on the emulator with Android 11 and again with Android 17**

It is never tried on the phone: choosing where the copy goes is a setting of the phone (Article XV).

- [x] **AC-1**: Given a playlist, a favorite, a changed choice and a song heard, when a copy is made with Android's own
      backup command, the app is uninstalled, installed and restored, then the first three are there, the folder says "Access
      lost. Add it again", History is empty and Settings does not show the time of a scan. With the folder added again, the
      playlist plays.
- [x] **AC-2**: That copy holds neither the `library` database nor `covers`, and `bin/test` passes a test where the copy
      of 5,941 favorites, all of them in a playlist too, is under 5 MB, has no table with rows but those of Favorites and the
      playlists, and names nowhere a song that was only heard.

**The permission and Android 17, on the emulator with Android 17**

- [x] **AC-3**: Given a queue paused and Blaster closed, when play is pressed on the widget, on the media notification and
      with `MEDIA_PLAY`, then the position advances each time and the log has no `AudioHardening` line for Blaster.
- [x] **AC-4**: Given a new install, when music plays, then nothing is asked and the system's controls show on the lock
      screen. When Blaster's is chosen in Settings, then Android asks for the permission, and with it given Blaster's lock
      screen shows. The full-screen permission is given by hand first.
- [x] **AC-5 (failure)**: Given the same, when the user refuses, then music goes on, Settings shows the notice, and
      closing and opening the app does not ask again. With notifications allowed in Android's settings, the notice goes.

**On the phone of record**

- [x] **AC-7**: Given Soundwave with its data cleared, when Settings, Lock screen is opened, then System is chosen. With
      Blaster chosen, nothing is asked, no notice shows, and the choice is there after closing and opening the app.

**In the build**

- [x] **AC-6**: `bin/build`, `bin/test` and `bin/lint` exit 0, and the merged release manifest gains no permission and
      names the agent and the two backup rules.

## Out of Scope

- **The key that freezes the app.** It is BUG-3 of spec `018`, and is fixed there.
- **The full-screen permission.** Android 14 and later may also want it given by hand for Blaster's lock screen. Asking for it,
  and whether that lock screen can go to the store at all, is a decision of its own (`docs/play-store.md`).
- **Asking again on a new phone.** A restored choice of Blaster's lock screen comes without its permission. Settings says so;
  nothing else does.
- **Publishing.** The account, the bundle, the listing, the declarations and the privacy policy, which will have to
  mention the backup, are in `docs/play-store.md`.
- **Bringing back the export file of `024`.** Another way of recovering the playlists, for a spec of its own.
- **Playlists on a phone whose songs are elsewhere.** Songs are kept by the name of their storage and their path. A copy
  restored with the music on another SD card or in another folder leaves them greyed.
- **Memory on Android 17.** It has to be measured before there is anything to fix (`docs/play-store.md`).
