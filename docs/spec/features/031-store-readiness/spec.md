---
title: Store Readiness
spec_version: 0.1.0
created_at: 2026-12-27
last_updated: 2026-12-27
status: Draft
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

## Requirements

### Functional Requirements

**Android 17**

- [ ] **REQ-1 (Heard on Android 17)**: On Android 17, with the app closed, a play from the widget, the media
      notification or headphones must sound, as it does on Android 11.

**Permission for the lock screen**

Android's own media notification does not need the notification permission; only Blaster's lock screen does.

- [ ] **REQ-2 (Asked for)**: On Android 13 or later, Blaster must ask for the notification permission only when its own
      lock screen is the chosen one, never on a phone where it is not needed. [NEEDS CLARIFICATION: when is it asked:
      the first time music plays, or when the user chooses Blaster in Settings, Lock screen? The second only works if
      the system's lock screen becomes the default.]
- [ ] **REQ-3 (Refused)**: If the user refuses, music must play the same and the system's controls must show on the
      lock screen. Blaster must not ask again by itself. Settings, Lock screen must say that Blaster's cannot show and
      offer to open Android's settings for it. With the permission given there, the notice must go away.

**Automatic backup**

- [ ] **REQ-4 (What is copied)**: Android's backup must hold Favorites, the playlists and the choices made in Settings.
      It must not hold the library, the saved covers or the export file: they are made again. [NEEDS CLARIFICATION:
      are the history, the record of each listen and the last queue copied too? They live in the same database as the
      playlists, so leaving them out costs more; copying them sends what the user hears to their Google account.]
- [ ] **REQ-5 (Restored)**: On a new install with a restored copy, the playlists, Favorites and choices must be there.
      Android does not restore the access to the folders, so each must show "Access lost. Add it again", as in `005`.
      Once added again, its music must be scanned in full, and the songs of Favorites and the playlists must play.

### Non-Functional & Operational Requirements

- [ ] **NFR-1 (Under the limit)**: With the user's library of 5,941 songs, what is copied must stay well under the 25 MB
      from which Android copies nothing: 5 MB at most.
- [ ] **NFR-2 (No half copies)**: A copy made while music plays or a playlist is being saved must not restore a damaged
      database.
- [ ] **NFR-3 (Still offline)**: Blaster must declare no network permission (Article III). The copy is made by Android,
      not by the app.
- [ ] **NFR-4 (Android 11 the same)**: On the phone of record nothing the user sees may change. Only what is backed up does.
- [ ] **NFR-5 (Upgrade)**: Installing this over the previous version must keep Favorites, the playlists, the folders, the
      choices and the last queue.

## Android Surface Delta

| Kind | Change | Article |
| :-- | :-- | :-- |
| Permission | None added. `POST_NOTIFICATIONS`, already declared, is now asked for on Android 13 and later | III, IV |
| Component | None added | VII |
| Manifest | Backup rules on `<application>`: `fullBackupContent` for Android 11, `dataExtractionRules` for Android 12 and later | II, III |
| Dependency | None | IV, X, XIII |
| Minimum API | Asking for `POST_NOTIFICATIONS` (33), behind a guard. Android 11 has no such permission and its lock screen shows as today. `dataExtractionRules` (31) is ignored there | IV |

## User-Facing Text

| Resource name | Text | Spanish | Shown when |
| :-- | :-- | :-- | :-- |
| `lock_blocked` | `Blaster can't show its lock screen: notifications are off.` | `Blaster no puede mostrar su pantalla de bloqueo: las notificaciones están desactivadas.` | Settings, Lock screen, with Blaster chosen and the permission refused |
| `lock_open_settings` | `Open settings` | `Abrir ajustes` | The button beside that notice |

The question of the permission itself is worded by Android.

## Data Model Changes

None. If the clarification of REQ-4 leaves the history out of the copy, the plan may have to move it to another
database, and that change comes back here with its migration (Article VIII).

## Acceptance Criteria

**On the phone of record**

- [ ] **AC-1**: Given a playlist, a favorite and a changed choice in Soundwave, when a copy is made with Android's own
      backup command, the app is uninstalled, installed and restored, then the three are there and the folder says
      "Access lost. Add it again". With `music dev` added again, the playlist plays. *That command may change a setting
      of the phone: Article XV has to be checked first. If it does, this is done by the user or on an emulator.*
- [ ] **AC-2**: The size of that copy, made with the whole library, is under 5 MB, and it holds neither the `library`
      database nor `covers`.

**On newer versions of Android**

[NEEDS CLARIFICATION: where are these checked? The user has no phone with Android 13 or later. An emulator in the
container would do, but `CLAUDE.md` says there is none and Article XIII rejects one, so it needs an amendment. The
other way is a borrowed phone.]

- [ ] **AC-3**: On Android 17, given a queue paused and Blaster closed, when play is pressed on the widget, on the media
      notification and with `MEDIA_PLAY`, then the position advances each time and the log has no `AudioHardening` line
      for Blaster.
- [ ] **AC-4**: On Android 13 or later, given a new install with Blaster's lock screen chosen, when the moment of REQ-2
      comes, then Android asks for the permission, and with it given Blaster's lock screen shows. On Android 14 or
      later the full-screen permission is given by hand first.
- [ ] **AC-5 (failure)**: Given the same, when the user refuses, then music goes on, Settings shows the notice, and
      closing and opening the app does not ask again. With notifications allowed in Android's settings, the notice goes.

**In the build**

- [ ] **AC-6**: `bin/build`, `bin/test` and `bin/lint` exit 0, and the merged release manifest gains no permission and
      names the backup rules.

## Out of Scope

- **The key that freezes the app.** It is BUG-3 of spec `018`, and is fixed there.
- **Blaster's lock screen as optional or removed, and its full-screen permission.** Since Android 14 the user has to give
  that permission by hand. Whether the lock screen stays, and as what, is a decision of its own (`docs/play-store.md`). It
  comes before REQ-2: if the lock screen goes, REQ-2 and REQ-3 go with it.
- **Publishing.** The account, the bundle, the listing, the declarations and the privacy policy, which will have to
  mention the backup, are in `docs/play-store.md`.
- **Bringing back the export file of `024`.** Another way of recovering the playlists, for a spec of its own.
- **Playlists on a phone whose songs are elsewhere.** Songs are kept by the name of their storage and their path. A copy
  restored with the music on another SD card or in another folder leaves them greyed.
- **Memory on Android 17.** It has to be measured before there is anything to fix (`docs/play-store.md`).
