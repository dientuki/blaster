---
title: Mute Notifications — Implementation Plan
spec_version: 0.1.0
last_updated: 2026-12-31
status: Approved
---

# PLAN: Mute Notifications (`plan.md`)

## Approach

**A rule of our own, not the phone's switch.** Android offers two ways. `setInterruptionFilter` moves the user's own Do Not Disturb: turning it off would turn off theirs, which REQ-10 forbids. An
`AutomaticZenRule` belongs to Blaster, has its own list of what sounds, is removed with the app, and exists since API 29. Asking for the audio focus that silences notifications was also left out: it is meant for
recording, tells other players that they may go on afterwards, and does not stop vibration.

**What Android 11 does was read in its source** (`ZenModeHelper`, `ZenPolicy`, `ZenModeConfig`, `ZenModeConditions`, tag `android-11.0.0_r1`):

| Found | What follows |
| :-- | :-- |
| When the user turns Do Not Disturb off, a rule that is on is put aside until its owner says "off" | REQ-11 comes from Android, as long as Blaster does not edit the rule or say "off" in between. Android 16 does the same |
| The user's own Do Not Disturb, turned on by hand, carries no list of its own, so a rule that allows calls makes calls sound over it | Ours stays out while another is on. The case of a schedule that starts later cannot be seen, and is in the spec's Out of Scope |
| What a rule leaves unsaid comes from the user's settings | Every kind of sound and every visual effect is said, one by one |
| A rule that is on is still on after a restart | See "A mute left on" |
| Taking the access away in Android's settings also deletes the rule. Taking it away with `adb` does not | AC-9 is done from the settings screen |

**Tried on the emulator with Android 11** (T001, 2026-12-31), with a throwaway copy of the app: a notification posted with the rule on arrives marked as intercepted, and not with it off; a call from the console rings with its
screen up; after Do Not Disturb is turned off from the quick settings, saying "on" again leaves it off, and "off" then "on" brings it back; Blaster's lock screen shows with the rule on; after a restart with it on, the process
started by itself and "off" ended it. Android tells the new filter a moment late: read right after "off", it was still the old one.

**The rule.** Priority filter; calls from anyone, repeated callers, alarms, media and system sounds allowed; messages, conversations, reminders and events not; `showAllVisualEffects()`, which also lets Blaster's lock
screen through, since it is a full-screen notification. Its configuration activity is `MainActivity`, so the manifest gains no component. It is found by asking Android for the app's rules, so no id is saved; a spare one is deleted. It is
created when first needed and deleted when the switch is turned off.

**One place decides.** `NotificationMute`, in the application and not in the service, because a mute left on must end without a service. It joins four things: the switch, the access,
`nowPlaying.playing`, and whether another Do Not Disturb is on. `playing` is already false in a call, in a wait for sound and at the end of the queue, and stays true between songs. The decision and the 10 seconds are in
`MuteTurns`, which knows nothing of Android's notifications.

**The 10 seconds with the phone asleep.** In pause ExoPlayer lets the phone sleep, and a coroutine's `delay` stops with it: the mute would last until the phone woke up, with no error. So a wake lock is held
for those 10 seconds, with a limit of its own. The app already has the permission. `AlarmManager` was left out: exact, it needs another permission; inexact, it may be minutes late. If the service ends during the wait, the mute ends
at once, since Android may then freeze or end the process.

**A mute left on.** When the process starts nothing plays, so the first thing said is "off" for a rule that exists. After a restart of the phone, WorkManager's own boot receiver starts the process to schedule the
measuring of loudness (`004`) again: that is what ends it, with no receiver of ours.

Reused: the shape of `EyeCandySetting` (a choice that is `null` until read), of `batterySaverOf` (a broadcast as a `StateFlow`), `SwitchRow`, `SettingsRow`, `SettingsPage`, `Note`, the notice with "Open settings" of `LockSettingsScreen`, and
`LifecycleResumeEffect`.

## New Concepts

| Concept | What it is | Closest in TypeScript/React |
| :-- | :-- | :-- |
| `AutomaticZenRule` | A Do Not Disturb rule that belongs to an app. Android keeps it, also with the app closed | A row in someone else's database that you own by foreign key |
| `ZenPolicy` | What the rule lets sound and be seen. Whatever is not said is taken from the user's settings | An options object merged over the user's defaults |
| `Condition` | How the app tells Android that its rule is on or off now | `setState(true)` on a remote store |
| Special access | A permission with no dialog: the user gives it in a list of Android's settings, and the app looks again on returning | A redirect to an OAuth page, re-checked when the tab gets focus |
| `PowerManager.WakeLock` with a time limit | Keeps the processor awake for a moment | None: a browser never sleeps in the middle of a `setTimeout` it promised |

`callbackFlow`, `combine`, `StateFlow` and DataStore are already in the app.

## Files

| File | New / Modified | What changes |
| :-- | :-- | :-- |
| `Mute.kt` | New | Only Kotlin and coroutines: `MuteTurns`, when the mute starts, goes on and ends, and what the row of Settings says |
| `NotificationMute.kt` | New | The switch in DataStore; the access and the other Do Not Disturb as flows; the rule; the wake lock; the log |
| `BlasterApplication.kt` | Modified | `mute`, started in `onCreate` |
| `PlaybackService.kt` | Modified | `onDestroy` ends the mute |
| `SettingsScreen.kt`, `SettingsPages.kt` | Modified | The row and the page; the notice of the lock screen becomes a composable that both pages use |
| `Navigation.kt`, `BlasterApp.kt` | Modified | `Route.MuteSettings` |
| `AndroidManifest.xml` | Modified | `ACCESS_NOTIFICATION_POLICY` |
| `res/values/strings.xml`, `res/values-es/strings.xml`, `res/drawable/ic_mute.xml` | Modified / New | The texts of the spec; the crossed-out bell |
| `MuteTest.kt`, `NotificationMuteTest.kt` | New | See Tests |
| `docs/spec/features/002-navigable-interface/spec.md`, `docs/mockup/settings.html`, `docs/mockup/README.md`, `docs/discovery.md` | Modified | The interface, first (Article XIV), and the scope |
| `CLAUDE.md`, `docs/pending.md` | Modified | The files and the state; what is left to check |

The Kotlin files are in `app/src/main/java/com/dientuki/blaster/`, and the tests in the same package of `app/src/test/`.

## Steps

1. The documents: `002` (REQ-20, a new requirement, its texts and what is kept between runs), the mockup with the four screens approved on 2026-12-31, and `discovery.md`.
2. **A trial on the emulator with Android 11, before the rest**: the permission, the rule and a throwaway way to turn it on. It must show that a notification is silenced and seen, a call rings, turning it off by hand holds, Blaster's lock screen
   shows, and a restart ends it. If one fails, stop: the approach or the spec changes. *The emulator.*
3. `Mute.kt` with `MuteTest`. *`bin/test`.*
4. `NotificationMute.kt` with `NotificationMuteTest`, in `BlasterApplication` and `PlaybackService`. *`bin/test`.*
5. The strings, the icon, the row, the page and the shared notice. *`bin/build`, `bin/lint`, then the phone, where only how it looks may be seen.*
6. The checks on the emulator with Android 11, then 17, and the documents.

## Skills

None. The feature adds no dependency. `android-permissions-security`, already vendored, is read before step 4.

## Surface Freeze

- **`RECEIVE_BOOT_COMPLETED` in our manifest, or a boot receiver** — WorkManager already brings both.
- **`SCHEDULE_EXACT_ALARM` or `AlarmManager`** — see "The 10 seconds with the phone asleep".
- **A `NotificationListenerService`** — it could silence app by app, but it reads every notification of the user.
- **A `ConditionProviderService`** — the other way to own a rule. It is an exported component, and the activity is enough.
- **The hidden screen of access for one app** (`NOTIFICATION_POLICY_ACCESS_DETAIL_SETTINGS`) — not public in Android 11. The public one opens the list, where the user looks for Blaster.
- **Switches for calls and alarms, or a choice of the seconds** — out of scope.
- **A notice when the mute fails** — the page and the row already say it; the music goes on.

## Data Model

None. The switch is one more key in `settings`, which the automatic backup already takes.

## Risks

| Risk | How it fails | Mitigation |
| :-- | :-- | :-- |
| The mute outlives the music, with the phone asleep | Hours of messages with no sound, and no error | Wake lock for the wait; test that it is taken and released; seen with the emulator's screen off |
| The process ends with the mute on | The same | "Off" on every start; AC-8, also after a restart |
| The boot receiver of WorkManager is off, because no work is scheduled | The mute stays after a restart until Blaster is opened | The loudness work is scheduled on every start; seen in step 2 |
| The user's own Do Not Disturb is loosened | A call rings at night | Ours stays out while another is on; test; AC-7. The schedule that starts later is accepted in the spec |
| Android tells late that our own rule ended | Ours is taken for the user's and does not start | It is looked at again on each change of Do Not Disturb, so it starts a moment later; test |
| The rule is edited while it is on | Android forgets that the user had turned it off | It is only edited while off |
| Blaster's lock screen does not show | The user chose it and gets the system's | Every visual effect is allowed; AC-10 |
| The switch is not read yet at the start | The rule is deleted and made again, or a mute missed | `null` until read: nothing is decided before, except saying "off" |
| Access taken away with music playing | `SecurityException` | Each call to Android is guarded: it is logged, and counts as no access; AC-9 |
| A phone with no screen for the access | Crash on tapping | The opening is guarded; the notice stays |
| Rotation or change of theme | The screen of access opens again | It opens from the tap, never from the state |
| SD card out, folder lost, a call | The music stops | It is a stop like any other: 10 seconds, and the mute ends |

## Tests

No tag is read, so no music fixture is owed.

- `MuteTest.kt` — defends against a phone left silent, or a mute that never starts, both with no error: a short pause, a long one, a change of song, the switch and the access changed while playing, a start with nothing playing, another Do Not
  Disturb before and one that ends in the middle, the service ended during the wait, and that a mute turned off from outside is not asked for again until after a long pause.
- `NotificationMuteTest.kt`, with Robolectric's `NotificationManager` — defends against a rule that lets the wrong things sound: each kind of sound and the visual effects, only one rule after several uses, none with the switch off, a leftover rule
  turned off at the start, no access, and the wake lock released.

Robolectric does not silence anything, nor does it put a rule aside as Android does: that is only seen on the emulator. The screens have no test: they are compared with the mockup.

## Verification

```bash
bin/test
bin/lint
bin/build
bin/emulator start 30
bin/emulator install
```

On the emulator with Android 11. Notifications are posted with `bin/emulator adb shell cmd notification post`, calls come from the emulator's console, and what Android did is read in `dumpsys notification`.

1. **AC-1, AC-2, AC-3**: a new install, the row and the list of rules; the switch without giving access, then giving it.
2. **AC-4, AC-5, AC-6**: a notification with music, and after 10 seconds in pause, also with the screen off; a call and an alarm; short pauses and changes of song in `bin/emulator adb logcat`.
3. **AC-7**: the user's Do Not Disturb on before the music, turned off during it, and its settings before and after.
4. **AC-8, AC-9**: force-stop and open; restart and unlock; the access taken away in Android's settings.
5. **AC-10**: turned off from the quick settings, through three songs, and back after a long pause; Blaster's lock screen.
6. Spanish, both themes and the largest text, beside the mockup. The backup: the switch on with no access after restoring (NFR-6).
7. With `bin/emulator start 37`: AC-2, AC-4, AC-8 and AC-10 again.
8. **AC-12, AC-13**: the commands above, and the merged release manifest compared with that of `master`.

On the phone, with `bin/install`: only how the row and the page look, and that nothing changed with the switch off. Giving the access is a setting of the phone (Article XV), so **AC-11** is the user's, and goes to `docs/pending.md`.
