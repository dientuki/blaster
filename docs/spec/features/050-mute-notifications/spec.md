---
title: Mute Notifications
spec_version: 0.1.0
created_at: 2026-12-31
last_updated: 2026-12-31
status: Approved
---

# SPEC: Mute Notifications (`spec.md`)

## Context & Goal

A message that arrives while music plays lowers or covers the music with its sound, and makes the phone vibrate. Today the only way to avoid it is to turn on
Android's Do Not Disturb by hand before listening, and to remember to turn it off afterwards.

Once this ships, Settings has one switch, off at first. With it on, notifications make no sound and do not vibrate while Blaster plays, and sound again by
themselves shortly after the music stops. They still arrive and can be seen, and calls and alarms still sound.

The user asked for this on 2026-12-31 and chose, over a mockup, one switch instead of three (with calls and alarms apart). It is not in the "Scope" of
`docs/discovery.md`, so it **widens it**; that list gains "Notifications without sound or vibration while music plays, chosen in Settings".

Before the plan is carried out, what the screens show is written in spec `002` (REQ-20, a new requirement for the page, and its table of texts) and drawn in
`docs/mockup/settings.html`, as Article XIV asks. This spec keeps how it behaves.

## Requirements

"The mute" is what this feature turns on: a Do Not Disturb rule that belongs to Blaster, apart from the user's own. "Music plays" means that it sounds:
music that waits for sound (`040`) is paused. "Access" is Android's Do Not Disturb access, which the user gives to each app in a screen of Android.

### Functional Requirements

**The switch**

- [x] **REQ-1 (One switch)**: Settings, Playback must have a row "Mute notifications", under "Fade on pause and play", that opens a page with one switch and a
      text that says what still sounds. It must be off at first, and kept between runs.
- [x] **REQ-2 (What the row says)**: Under the row it must say that it is on, that it is off, or that it is on but has no access.
- [x] **REQ-3 (Asking for access)**: While access is missing and the switch is off, the page must say that Android will ask for it. Turning the switch on without access must
      open Android's screen for it. Blaster must open that screen at no other moment, except from the button of REQ-4.
- [x] **REQ-4 (No access)**: If the user returns without giving access, or takes it away later, the switch must stay on, and the page must say that
      notifications cannot be muted and offer "Open settings". With access given there, the notice must go away and the mute must work, with nothing else to do.
- [x] **REQ-5 (At once)**: Turning the switch on while music plays must mute at once, and turning it off must end the mute at once.

**The mute**

- [ ] **REQ-6 (While music plays)**: With the switch on and access given, notifications of every app must make no sound and not vibrate while music plays, whatever started it: the
      app, the widget, the lock screen, headphones or the watch. What the user lets through any Do Not Disturb, chosen in Android for an app or one of its channels, still sounds.
- [ ] **REQ-7 (Still seen)**: Muted notifications must still arrive and be seen as always, on the screen, the status bar and the lock screen.
- [ ] **REQ-8 (Calls and alarms)**: Calls from anyone, and alarms, must sound as they would without the mute. A phone on silent or vibrate stays so.
- [ ] **REQ-9 (After the music)**: The mute must end 10 seconds after the music stops, whatever stopped it: a pause, the end of the queue, the sleep timer, a call or
      another app. If music plays again before that, the mute must go on without a break. Going from one song to the next must not end it. Decided by the user on
      2026-12-31.
- [x] **REQ-10 (The user's own Do Not Disturb)**: The mute must never turn on, turn off or change the user's own Do Not Disturb nor the rules of others. While one of those is on when music starts, the
      mute must stay out and that one alone decides what sounds; if it ends with music still playing, the mute must start.
- [x] **REQ-11 (Turned off from outside)**: If the user turns the mute off from Android while music plays, Blaster must respect it: it must not come back until music
      starts again after having stopped for more than 10 seconds.

### Non-Functional & Operational Requirements

- [x] **NFR-1 (Never left on)**: The mute must not outlive the music. If Android ends Blaster while it is on, it must end the next time Blaster starts, even if nothing plays. Until then the user can
      turn it off from Android. The same goes for a restart of the phone with music playing: once the phone is unlocked, Blaster must be started in the background and end it, without the
      user opening it. Uninstalling Blaster must take the mute away.
- [x] **NFR-2 (Blaster as before)**: The mute must not pause, lower or silence the music (`040`, REQ-2), and Blaster's lock screen and the media notification must show as they do
      without it.
- [ ] **NFR-3 (Off is as before)**: With the switch off, Blaster must ask for nothing and touch nothing of Do Not Disturb.
- [x] **NFR-4 (Failure)**: If Android refuses the mute, for lack of access or any other reason, the music must go on as if the switch were off, and nothing may crash.
- [x] **NFR-5 (Recognizable)**: Where Android lists its Do Not Disturb rules, the one of Blaster must say what it is. There must be only one, however many times the switch is used.
- [ ] **NFR-6 (Backup and upgrade)**: The choice must be in Android's automatic backup, like the others of Settings (`031`, REQ-4). Android does not restore the access: a phone with a
      restored copy is in the case of REQ-4. Installing this must keep every other choice.
- [ ] **NFR-7 (Followable)**: `bin/logcat` must show when the mute starts and ends, and why, and when it could not start.

## Android Surface Delta

| Kind | Change | Article |
| :-- | :-- | :-- |
| Permission | `android.permission.ACCESS_NOTIFICATION_POLICY` added. Declaring it only puts Blaster in Android's list; the user gives the access there. It touches neither storage nor the network, and does not let Blaster read notifications | III, IV |
| Component | None new. Android asks each rule to name a screen of its app: it is the activity that already exists | VII |
| Dependency | None | IV, X, XIII |
| Minimum API | Nothing above API 30: rules of an app and what each lets through exist since API 29 | IV |

## User-Facing Text

| Resource name | English | Spanish | Shown when |
| :-- | :-- | :-- | :-- |
| `settings_mute` | `Mute notifications` | `Silenciar notificaciones` | Settings row and title of its page |
| `mute_on` | `While music plays` | `Mientras suena música` | Under the row, on and with access |
| `mute_off` | `Off` | `Desactivado` | Under the row, off |
| `mute_no_access` | `No access to Do Not Disturb` | `Sin acceso a No molestar` | Under the row, on and without access |
| `mute_use` | `Mute while music plays` | `Silenciar mientras suena música` | Switch |
| `mute_use_text` | `Notifications arrive, but make no sound and do not vibrate` | `Las notificaciones llegan, pero no suenan ni vibran` | Under the switch |
| `mute_text` | `Calls and alarms still sound. Notifications sound again a few seconds after you pause.` | `Las llamadas y las alarmas siguen sonando. Las notificaciones vuelven a sonar unos segundos después de pausar.` | Under both, always |
| `mute_ask` | `Android will ask you to give Blaster access to Do Not Disturb.` | `Android te pedirá que le des a Blaster acceso a No molestar.` | Switch off and no access |
| `mute_blocked` | `Blaster can't mute notifications: it has no access to Do Not Disturb.` | `Blaster no puede silenciar las notificaciones: no tiene acceso a No molestar.` | Switch on and no access |
| `mute_rule` | `Blaster: while music plays` | `Blaster: mientras suena música` | Name of the rule in Android's Do Not Disturb settings |

The button beside `mute_blocked` uses `lock_open_settings`, which already exists. The screen that gives the access is worded by Android.

The icon that Android shows in the status bar while any Do Not Disturb is on shows during the mute too, and is Android's.

## Data Model Changes

None. The switch is a preference, not a row.

## Acceptance Criteria

Do Not Disturb and its access are settings of the phone, which Article XV keeps from whoever works on Blaster. So AC-1 to AC-10 are seen on the emulator with Android 11, and
AC-11 is for the user, by hand.

- [x] **AC-1**: Given a new install, when Settings is opened, then the row says Off; when music plays, then Android's list of rules has none of Blaster's.
- [x] **AC-2**: Given no access, when the switch is turned on, then Android's screen opens; when access is given and the user returns, then there is no notice and the row says "While music plays".
- [x] **AC-3 (failure)**: Given the same, when the user returns without giving access, then the switch is on, the notice and "Open settings" show, the row says "No access to Do Not Disturb", and music plays as always.
- [x] **AC-4**: Given the switch on, access and music playing, when a notification with sound arrives, then it is seen, and Android's record of notifications says that it was silenced. After 10 seconds in pause, the next one sounds.
- [x] **AC-5**: Given the same, when a call and an alarm come in, then both ring.
- [x] **AC-6**: Given music playing, when it is paused for 5 seconds and played, and when the song changes, then `bin/logcat` shows no end of the mute.
- [x] **AC-7**: Given the user's own Do Not Disturb on, when music plays and is then paused for more than 10 seconds, then Blaster's was never on and the user's still is, with its settings as they were. Given the user's turned off while music
      plays, then Blaster's starts.
- [x] **AC-8 (failure)**: Given the mute on, when Blaster is ended by force and opened again without playing, then the mute is off. Given the mute on, when the emulator is restarted and unlocked, then it is off without
      opening Blaster.
- [x] **AC-9 (failure)**: Given the mute on, when the access is taken away while music plays, then the music goes on, nothing crashes, and the page shows the notice.
- [x] **AC-10**: Given the mute on, when the user turns it off from Android, then it stays off through the next songs, and is back when music plays after more than 10 seconds in pause. When the phone is locked with the mute on and
      Blaster's lock screen chosen, then that screen shows.
- [ ] **AC-11**: On the phone, by hand: given the switch on and music in the headphones, when a real message arrives, then nothing sounds nor vibrates and the message is there; when a real call comes in, then it rings.
- [x] **AC-12**: `bin/test` passes tests of when the mute starts, goes on and ends: a short pause, a long one, a change of song, the switch changed while playing, turned off from outside, and a start with nothing playing.
- [x] **AC-13**: `bin/build`, `bin/test` and `bin/lint` exit 0, and the merged release manifest gains only `ACCESS_NOTIFICATION_POLICY`.

This feature reads no tag, so it owes no new fixture (Article IX).

## Out of Scope

- **Choosing whether calls and alarms sound.** The user preferred one switch on 2026-12-31. They always do.
- **Choosing the apps that are muted, or the 10 seconds.** Not asked for.
- **Muting only what comes out of the headphones.** Android silences the whole phone: with music on a Bluetooth speaker in another room, notifications are not heard on the phone either.
- **Hiding notifications.** Only their sound and vibration are taken away.
- **Muting for the music of other apps.** Only while Blaster plays.
- **The user's own Do Not Disturb starting by a schedule while the mute is on.** Android 11 does not tell apps that it started, and joins the two rules: until the music stops, calls and alarms sound
  even if the user's would silence them. Known from Android's own code, and accepted by the user on 2026-12-31.
- **What the watch does.** A watch may vibrate by its own rules, whatever the phone does.
