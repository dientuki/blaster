---
title: Audio Output — Implementation Plan
spec_version: 0.7.0
last_updated: 2026-12-31
status: Approved
---

# PLAN: Audio Output (`plan.md`)

## Approach

**The feature is in two halves, and the second waits for a check.** Showing the output (REQ-1 to REQ-3) depends on nothing. Choosing it (REQ-4, REQ-6 and the change from the lock screen in REQ-7) depends on REQ-5, which has not
been seen: no headphones were connected on 2026-12-30. What is written here about choosing is how it is built if the check passes. **No step marked (choice) starts until its result is in the table below.** The user approved the plan on 2026-12-30 with the check still to be done. Later the same day, with no headphones connected, the user lifted the gate: "que la 45 llegue a master sola, que quede en pending el checqueo manual". The steps marked (choice) are built with the
table still empty, and the check is in `docs/pending.md`.

### The check (REQ-5)

With a throwaway copy of the app, outside the repository, as `041` did: a build of Soundwave that, by a broadcast from `bin/adb`, asks its player for the speaker or for none, and logs the output its sound really has. It needs the user's headphones
connected and the user's ear, because music comes out of the speaker. Afterwards the build of the branch is installed again.

| Question | How it is seen | Result |
| :-- | :-- | :-- |
| Does only Blaster move to the speaker, and back? | `routedDevice` in the log; a video in another app, by ear | Partly: on 2026-12-31 Soundwave moved to the speaker in 1.4 seconds, and back in 1.1. A video in another app was not tried |
| Do the volume keys then change the speaker? | The volume of each output in the phone's audio report (`dumpsys audio`, read only) before and after a key; by ear | Not checked |
| Which volume does `getStreamVolume` read then? | The log, beside that report. Android 11 was seen to keep one volume per output: on 2026-12-30, 2 for the speaker and 15 for Bluetooth | Not checked |
| Is a name read without a permission? | `productName` in the log | Not checked |
| Does Bluetooth turned off send the "becoming noisy" notice with the speaker chosen? | The log | Not checked |
| What do the user's headphones say they are, and may an app read it? (REQ-9) | On 2026-12-31, a throwaway copy of Soundwave with `BLUETOOTH`, which logged `BluetoothDevice.bluetoothClass` for the address that `AudioDeviceInfo` gives | Yes, on Android 11 and with target 37: the address is a real one, the class is 1048, `AUDIO_VIDEO_HEADPHONES`, and the permission was granted on installing |
| Is a closed Blaster told that Bluetooth headphones connect? (REQ-11) | Step 10, after the code | Not checked: in `docs/pending.md`, by the user |

If the first or the second fails, the steps marked **(choice)** are taken out, or become Android's own panel, as the user decides, and the spec and this plan are changed and approved again first.

### Showing it

**What sounds is asked of the sound itself.** Each player's audio goes through an `AudioTrack`, which knows the device it really reaches and tells when that changes. Media3 1.11 lets the app wrap who makes those tracks
(`ForwardingAudioOutputProvider`, given to the `DefaultAudioSink` that `PlaybackService.renderers` already builds). `TrackRoute`, one per player, listens there. It satisfies NFR-1: it is the output given, never the one asked for.

**While paused there is no such answer**, so the output is that chosen or, with Automatic, the one Android has selected for media, which `MediaRouter` tells with no permission. That is also what the row Automatic says under it while something else is chosen.
Working it out from the list of devices was left out: it would be a guess at Android's rules.

**What there is to choose from** comes from `AudioManager.getDevices` and its callback, which `PhoneSound` already uses for `040`. A pure function turns each device into a kind and a name, and drops the earpiece, those for calls and the virtual ones.

**One state, in the application.** `OutputWatch`, in the service as `SleepWatch` is, joins the three and publishes `app.output`: the outputs, the one in use, the one Android would use, and the choice. The screens only read it. Everything is told, nothing is
polled (NFR-4). The choice, `app.outputChoice`, lives in the application, beside `sleep`: it outlives the service and dies with the process (REQ-6). It is checked against the devices each time the service starts.

### Choosing it (choice)

`ExoPlayer.setPreferredAudioDevice` moves the sound without stopping it. `OutputWatch` gives it to both players, also to the second one when it is made, so that a crossfade never sounds in two places (NFR-3).

**Whether Android obeyed** is asked once the music sounds: if within 4 seconds the track is not on the device chosen, the choice before comes back, with a notice. Chosen while paused, it is asked on the next play. It was 1 second until 2026-12-31, and
the phone of record took 1.4 (`spec.md`, BUG-1). The 4 seconds are a limit, not a delay: `TrackRoute` tells as soon as the output changes. Measuring each phone and headphones beforehand was left out: it would move the sound without being asked to.

**Around the change, the fades** (REQ-8). `SoundGate` fades out, then `OutputWatch` asks Android, and the gate fades in when the watch says that the sound has settled, on the new output or on the one before. They reuse the lengths and the
level of `Fades.kt`, and are done only with `onOutput` on; with it off Android is asked at once and the gate does nothing. The music goes on at level zero in between, because a paused player tells no output. After giving up, the watch waits for the sound to be on the output before, or for a new limit, before the fade in, so a
late change is not heard. While paused the gate does none of this: play goes through it as today, and the 4 seconds and the notice apply.

A change made by Android is learnt from `PhoneSound`'s list of devices, which may come before or after the sound moves. The gate fades out only while `TrackRoute` still gives the output before; as soon as it gives the new one the level goes to zero and the fade in starts.
How often there is time for the fade out is to be seen on the phone.

**Unplugging** has two cases, and today ExoPlayer handles only one, by itself: it pauses on Android's "becoming noisy" notice.

| Chosen | What is disconnected | What must happen | How |
| :-- | :-- | :-- | :-- |
| Automatic, or the output Android uses anyway | It | Pause before the speaker sounds | ExoPlayer, as today |
| Another one, as the speaker | The headphones Android uses | The music goes on | ExoPlayer's handling is off while the choice is not Android's |
| Another one | The one chosen | Pause, and Automatic | `OutputWatch` pauses when the device goes, through the gate and with no fade |

Reused: `SoundGate` and its fade on output change, `PhoneSound`'s list of devices, the listener per player as `gate.follow` and `sleep.follow`, `IconAction`, the look of the sheet of `SleepTimer.kt`, `app.notices` and `PlaybackBench.connect`.

**As built.** `OutputWatch` itself gives the choice to the two players, which it follows one by one. The wait of `040` goes on reading `getStreamVolume`, and reads it again after a choice: which volume that is with a chosen output is one
of the open questions of the check, so NFR-2 stays as it was.

### Which Bluetooth device (REQ-9, REQ-10)

**What it is, is asked of Bluetooth.** `AudioDeviceInfo` gives the address of an output; `BluetoothAdapter.getRemoteDevice(address).bluetoothClass` gives the number with which the device describes itself. Nothing is searched for or connected. A pure function turns that number, or the
type Android already gives for a BLE headset, a BLE speaker or a hearing aid, into a `BluetoothLook`: `Headphones`, `Loudspeaker`, `Car` or `Unknown`. No address, an address that is not valid, a class that is null and a permission that is missing all give `Unknown`, the logo.

**The look stays out of `SoundOutput`.** That class says which output was chosen, by equality: with the look inside, a permission granted while the headphones are chosen would make them another output, and the choice would be lost, with a pause. `OutputState` gets a map of looks beside its list instead.

**It is read once per device**, and again only while it is unknown or when the permission changes: it is a call to another process, and `refresh` runs often.

**The permission is asked for by the button of Now playing**, when it opens the sheet, with the same launcher as the notifications of `SettingsPages.kt`. A pure function decides: Android 12 or later, not granted, never asked, and a Bluetooth output whose look is unknown. The button of the
lock screen is the same composable, told not to ask. That it was asked is kept in DataStore when the dialog opens, so that a rotation or a dialog closed with no answer does not bring it back. The key is taken out on restoring a backup, as `finishRestore` already does with others: on a new phone nobody was asked yet.

### The widget (REQ-11)

**The place is measured in `WidgetLayout`**, pure: in the title's line, in the corner, on the cover, or nowhere. In the title's line the title is given 24dp less, so that `MovingText` decides well whether it fits. The icon is an image of its own, not part of the picture with the cover, which is slow to make and would be made again on each connection.

**While the process lives**, the application collects `app.output` and redraws the widget when its icon changes, as it does with `effects`.

**With the process gone**, Android is the one to tell. Its broadcast for Bluetooth audio (`BluetoothA2dp.ACTION_CONNECTION_STATE_CHANGED`) is among the few that a closed app may still receive through its manifest. The receiver wakes Blaster, waits at most 5 seconds for the list of outputs to agree with
what it was told, since it may come before, redraws and ends. It starts no service and no music. It costs one start of the process for each time headphones connect or disconnect, and nothing in between.

| Other way | Why not |
| :-- | :-- |
| Take the icon off when the service ends | The process is often ended without a warning, and the icon would stay. And headphones connected before opening Blaster would never show, which is when the widget is looked at |
| Look every so often | NFR-4 |
| The same receiver for wired and USB | Android does not tell a closed app of wired headphones. USB could be, but it tells of any USB device, not only of audio |
| `ACTION_ACL_CONNECTED` | It comes for the watch and any other device, and before the audio is ready |

So a wired or USB output, and a Bluetooth one without the permission, is on the widget only while the music sounds, when the process is safe from being ended.

**Reading without the service.** Today only `OutputWatch`, in the service, reads the outputs. The part that reads devices, `MediaRouter` and looks moves to `ConnectedOutputs`, which `OutputWatch`, the receiver and the start of the application share. When the service ends, the state is read once more without a choice in use.

## New Concepts

| Concept | What it is | Closest in TypeScript/React |
| :-- | :-- | :-- |
| `AudioTrack` and `routedDevice` | The pipe that takes the sound to Android, and the device it really reaches | An `<audio>` element and its `sinkId`, if that told the truth |
| `setPreferredAudioDevice` | Asks for an output for this player alone; Android may not obey | `audio.setSinkId(id)`, without the promise that fails |
| `ForwardingAudioOutputProvider` | A wrapper that passes everything on, to listen in between | A higher-order function around a factory |
| `MediaRouter` | Android's list of where media goes, with the one selected | `navigator.mediaDevices` with the default device |
| `BluetoothClass` | The number with which a device says what it is | `navigator.userAgent` of a gadget: its own word, and it may be wrong |
| `maxSdkVersion` in a permission | Asked for only up to that Android | A polyfill loaded only in old browsers |
| A receiver in the manifest | Code that Android runs when something happens, even with the app closed. In the app since `018`, for the play button | A service worker woken by a push |
| `AudioDeviceCallback` | Told when something is connected or disconnected. In the app since `040` | `mediaDevices.ondevicechange` |

## Files

| File | New / Modified | What changes |
| :-- | :-- | :-- |
| `Outputs.kt` | New | Pure: `OutputKind`, `SoundOutput`, `OutputState`; which device counts, its kind and name, the one shown, what a disconnection does, and whether the choice was obeyed |
| `OutputWatch.kt` | New | In the service: joins devices, `MediaRouter` and `TrackRoute`, publishes the state, writes the log; **(choice)** applies the choice and undoes it |
| `TrackRoute.kt` | New | The wrapper of the audio output that tells the real device |
| `AudioOutput.kt` | New | The button; **(choice)** the sheet |
| `BlasterApplication.kt` | Modified | `output`; **(choice)** `outputChoice` and `Notice.OutputFailed` |
| `PlaybackService.kt` | Modified | Builds `OutputWatch`, and gives each player its `TrackRoute` and listener |
| `PhoneSound.kt`, `SoundGate.kt` | Modified | The list of devices that count is shared; **(choice)** a pause with no fade for a lost output, the fade in on a choice, and the volume of an output that is not Android's |
| `NowPlayingScreen.kt`, `LockScreenActivity.kt` | Modified | The button, left of the sleep timer |
| `BlasterApp.kt` | Modified | **(choice)** The text of the notice |
| `res/drawable/ic_output_speaker.xml`, `ic_output_headphones.xml`, `ic_output_usb.xml`, `ic_output_bluetooth.xml`, `ic_output_automatic.xml` | New | The icons. The mockup draws the speaker, the headphones and Automatic |
| `res/values/strings.xml`, `res/values-es/strings.xml` | Modified | The texts of the spec |
| `OutputsTest.kt`, `PlaybackOutputTest.kt` | New | See Tests |
| `PlaybackBench.kt` | Modified | Its false players keep the device asked for, and a test can say which one was given |
| `Outputs.kt` | Modified | `BluetoothLook`, the look of a class and of a type, when the permission is asked for, and what the widget shows |
| `ConnectedOutputs.kt` | New | Reads devices, `MediaRouter` and looks, for the service and without it |
| `BluetoothOutputReceiver.kt` | New | Told of Bluetooth audio with Blaster closed; redraws the widget |
| `OutputWatch.kt` | Modified | Reads through `ConnectedOutputs`; logs the class of the device; leaves the state right when the service ends |
| `AudioOutput.kt` | Modified | The icon by look, shared with the widget; the permission, asked only from Now playing |
| `WidgetLayout.kt`, `PlayerWidget.kt` | Modified | Where the icon goes, and its drawing |
| `BlasterApplication.kt` | Modified | The outputs read at the start, the widget redrawn when its icon changes, and the permission's change told to the service |
| `BackupCopy.kt` | Modified | Takes out, on restoring, that the permission was asked for |
| `AndroidManifest.xml` | Modified | `BLUETOOTH` up to API 30, `BLUETOOTH_CONNECT`, the feature not required, and the receiver |
| `res/drawable/ic_output_loudspeaker.xml`, `ic_output_car.xml`, `widget_output.xml` | New | The two icons, and the disc behind the icon on the widget |
| `docs/mockup/now-playing.html` | Modified | The loudspeaker and the car, in a drawing of the sheet |
| `OutputsTest.kt`, `PlaybackOutputTest.kt`, `WidgetLayoutTest.kt`, `BackupCopyTest.kt` | Modified | See Tests |
| `CLAUDE.md`, `docs/roadmap.md`, `docs/pending.md` | Modified | The files and the state; what is left to check |

The Kotlin files are in `app/src/main/java/com/dientuki/blaster/`, and the tests in the same package of `app/src/test/`. Spec `002`, the mockup and the scope of `docs/discovery.md` are already updated, but for the two new icons.

## Steps

1. `Outputs.kt` and `OutputsTest.kt`. *`bin/test`.*
2. `TrackRoute.kt` and `OutputWatch.kt`, showing only, with `app.output`, the log and their tests. *`bin/test`, then `bin/logcat` on the phone.*
3. The strings, the icons and the button on Now playing and on the lock screen, dimmed with one output. Until step 6 tapping it does nothing with more, so no version is published between the two. *`bin/build`, then the phone.*
4. The check above. *The phone, with the user.*
5. **(choice)** The choice applied to both players, undone when Android does not obey or the output goes, with the three cases of unplugging. With its tests. *`bin/test`.*
6. **(choice)** The sheet, on Now playing and on the lock screen, and the notice. *The emulator with Android 11 locked, then the phone.*
7. **(choice)** The fade and the wait of `040` with a chosen output, with their tests. *`bin/test`.*
8. The checks on the phone and the documents.
9. BUG-1: the limit of 4 seconds and the fades of REQ-8, with their tests. *`bin/test`, then the phone, with the user.*

Added on 2026-12-31, for REQ-9 to REQ-11. The branch takes in `master` first.

10. The check of the receiver, by the user with their headphones, on the build that has it: with the process ended, not force-stopped, they connect and disconnect them, and the log tells if it was woken, after how long, and when the list of outputs agreed. It was to come before the code, with a throwaway copy. On
    2026-12-31 the user asked for documents that `/implement-batch` can carry out without them, so the receiver is built first and this goes to `docs/pending.md`, before publishing. *The phone, by the user.*
    If it is not woken, the receiver is taken out, a Bluetooth output is treated as a wired one, and `spec.md` is changed first.
11. The icons of the loudspeaker and the car, in the mockup and as drawables. The user has not seen them: that goes to `docs/pending.md`. *A picture in both themes.*
12. The looks, when the permission is asked for and what the widget shows, in `Outputs.kt`, with their tests. *`bin/test`.*
13. `ConnectedOutputs`, taken out of `OutputWatch` with nothing else changed; then the permission for Android 11, the looks in the state, the log and the icons on both screens. *`bin/test`, then the phone.*
14. The permission on Android 12 or later, with what is kept and what a restore takes out. *`bin/test`, then the emulator with Android 17.*
15. The place of the icon in `WidgetLayout`, its drawing, the redrawing and the receiver. *`bin/test`, then the phone.*
16. The checks on the phone and the documents.

## Skills

None. The feature adds no dependency.

## Surface Freeze

- **`BLUETOOTH_SCAN`, `BLUETOOTH_ADMIN` or a location permission** — nothing is searched for. `BLUETOOTH` stops at API 30, and `BLUETOOTH_CONNECT` is only for REQ-9 and REQ-11.
- **The name of the device from `BluetoothDevice`** — it comes from `AudioDeviceInfo`, as before. Where it cannot be read, the kind is shown (NFR-5).
- **A text of Blaster's before Android's dialog, or a row to ask again** — the user chose neither (REQ-10).
- **Starting `PlaybackService`, or going on with the music, from the receiver** — it only redraws. Going on by itself is out of scope.
- **Choosing the output from the widget** — out of scope.
- **`MODIFY_AUDIO_SETTINGS`, or changing the volume** — the user has the keys; Blaster never touches the volume (`041`, NFR-3).
- **`androidx.mediarouter`, or Android's `MediaRouter2`** — Android's own `MediaRouter` tells what is needed.
- **`AudioManager.getAudioDevicesForAttributes`** — above API 30, and `MediaRouter` answers the same on both.
- **Keeping the choice in DataStore** — REQ-6.
- **A text beside the icon, or an accent colour when something is chosen** — not in `002`, REQ-86.

## Data Model

None.

## Risks

| Risk | How it fails | Mitigation |
| :-- | :-- | :-- |
| The volume keys go on changing the headphones | Music on the speaker that cannot be turned down | The check, before anything is built |
| The wait of `040` reads the volume of the headphones while the speaker sounds | The music stops by itself, or plays unheard, with no error | The check tells which volume is read. If it is that of Android's output, a chosen output that is not Android's never waits, and NFR-2 is changed to say so, with the user's yes, before step 4 |
| Unplugging what was chosen, when Android was using another output | An instant of music on the speaker: Android sends no notice before | Paused as soon as the device goes. With the headphones Android uses, which is the usual case, ExoPlayer pauses before, as today |
| The choice returns to Automatic while the "becoming noisy" notice is on its way | The music that had to go on pauses (AC-9) | The handling is turned on only once the device has gone; test, and the phone |
| Bluetooth with no name | `productName` gives the model of the phone, as if it were the headphones | A name equal to `Build.MODEL`, blank, or that looks like an address counts as none; test |
| The second player of a crossfade does not have the choice | One song on each output for some seconds | It is given when the player is made and on each change; test |
| The route is told on another thread, or for the player that left | The icon of an output that no longer sounds | The listener is on the main thread, and only the active player's counts; test |
| Android's panel moves the sound to the speaker with headphones on | Android 11 may stop listing the headphones: the icon is the speaker, dimmed, though they are connected | It is true to what can be chosen. AC-3 is looked at with this in mind |
| The music is left silent | A pause, a second choice, a crossfade, the wait of `040` or headphones turned off in the middle of the change, and nobody fades in | Each one ends the change or starts it again from the level heard; a test for each |
| Two Bluetooth devices connected | Android 11 lists only the active one | Accepted: the sheet shows what Android lists |
| The service ends with an output chosen, which is then disconnected | A choice of something that is not there | The choice is checked when the service starts; test |
| Wrapping the audio output changes the sound | Gaps, or a format that no longer plays | The wrapper only listens. Playback of the four formats, gapless and the crossfade are heard again |
| The sheet does not open over the lock, or closes it | The change from the lock screen does not work | The emulator with Android 11 first, then the phone |
| The look is put inside `SoundOutput` | The permission is granted, the chosen headphones become another output, and the music pauses | It lives beside the list; test: the look changes with the headphones chosen, and the choice stays |
| The headphones call themselves something else | The wrong icon, with no error | It is taken as it is (REQ-9). The number is in the log |
| Android 12 or later hides the address, even with the permission | The logo, though the user said yes | It cannot be seen without a phone with that Android and headphones: to `docs/pending.md` |
| The receiver is not exported | Android's Bluetooth runs as another user, and its broadcast never comes, with no error | Exported; it takes nothing from the message but that something changed, and reads the outputs itself, so another app can only make it redraw. Only step 10 proves it, after the merge |
| The broadcast comes before the list of outputs changes | The widget is drawn as it was, and stays wrong | The receiver waits for the list to agree, 5 seconds at most |
| The maker of the phone stops closed apps from waking | A wrong icon on the widget | Step 10 on the phone of record. A forced stop also silences it: the icon is right once Blaster is opened |
| Waking the process does more than the widget needs | Battery, or a scan, for each connection | The start of the application is the one of today, which the play button already causes. The log tells how long it takes |
| The process ends abruptly while music sounds through a cable | The icon stays | Accepted: it is redrawn as soon as Blaster runs |
| The icon takes the taps of what is under it | A corner of the widget that does nothing | It has no action, and the tap is tried there on the phone |
| A call | Another output for a while | Outputs for calls are not listed, and the music is held |
| Rotation or change of theme | The sheet closes | It is kept open with `rememberSaveable`, and the state is in the application |

## Tests

No tag is read, so no music fixture is owed.

- `OutputsTest.kt` — defends against an output with a false name or one that cannot play music: each kind with and without a name, the model of the phone as a name, an address, the earpiece and those for calls, the same device listed twice, and
  what is shown when the one given is not the one asked for.
- `PlaybackOutputTest.kt`, on `PlaybackBench` — defends against music that goes on in the wrong place, or stops, with no error:
  - connecting and disconnecting, playing and paused; the route of the player that left ignored
  - **(choice)** both players get it, also in a crossfade; not obeyed, playing and paused; each case of unplugging, with the two orders of the notices; the choice after the service ends; the fade and the wait
  - **BUG-1**: given after 1.4 seconds, never given, and given while it is being undone; chosen while paused, given and never given; changed by Android, told before and after the sound moves; all with Fade in on output change on and off; and what interrupts a change

- `OutputsTest.kt`, for REQ-9 to REQ-11 — defends against the wrong icon, a dialog that comes back, and an icon on the widget of something no longer there: each class and type and its look; no class, only "hands-free", and a number unknown (AC-16, AC-17); when the permission is asked for, on Android 11 and 12, granted, asked, and
  with nothing over Bluetooth; and what the widget shows, by kind, permission and music (AC-24).
- `PlaybackOutputTest.kt` — the look read through the simulated Bluetooth of Robolectric; an address that is not valid and a permission missing give the logo, and the output can be chosen; the look changing with the headphones chosen keeps the choice; the state after the service ends; the receiver called with no service, whose list agrees or never does.
- `WidgetLayoutTest.kt` — where the icon goes in each shape, that it never lies over a button, and the title's width with it.
- `BackupCopyTest.kt` — a restore forgets that the permission was asked for.

What Android really does with the sound is not tested on the simulated player: that is for the phone. The screens are compared with the mockup.

## Verification

```bash
bin/test
bin/lint
bin/build
bin/install
```

On the phone, on Soundwave, with `bin/logcat` open and the user connecting the headphones. By day: it sounds on the speaker.

1. **AC-1, AC-10**: with nothing connected, the icon dimmed on both screens; connect, open the sheet, disconnect with it open.
2. **AC-3**: the output changed from Android's panel, which the user does.
3. **AC-4, AC-5, AC-8**, by the user, by ear: a video in another app, Blaster to the speaker and back, and the volume keys.
4. **AC-6, AC-9**: the headphones turned off with each one chosen; the log gives the order.
5. **AC-2**: the phone locked, over USB or by the user; the emulator with Android 11 first, for how it looks.
6. **AC-7**: the phone may never refuse, so it is proven by the test, and on the phone only if it happens.
7. **AC-13**, several times each way: the fades by ear, and in the log how long Android took, to see that 4 seconds are enough.
8. The crossfade with the speaker chosen, an album without gaps, and one song of each format, by ear.
8. Both themes, landscape and Spanish, beside the mockup, also with the sleep timer running.
9. **AC-11, AC-12, AC-14, AC-16, AC-17, AC-24**: the commands above.
10. **AC-15**, by the user: the headphones connected: their icon on the button, in the sheet and on Blaster's lock screen, with no dialog, and 1048 in the log.
11. **AC-18**: the permissions of the merged manifest against those of `master`: only the two of the spec.
12. **AC-19, AC-20**: the emulator with Android 17, with a throwaway build that makes up a Bluetooth output, as on 2026-12-30: the dialog over the sheet, granted, refused, closed and turned; the sheet opened again; the lock screen.
13. **AC-21**: the widget at 4x1 with the headphones connected, the speaker chosen, and the headphones disconnected. By the user. **AC-22**: the widget resized through its sizes, beside the mockup, with a tap on the icon in each, on the emulator with Android 11 and a made-up output.
14. **AC-23**: the process ended with `am kill` once Blaster is in the background, not with a forced stop; the headphones connected and disconnected, with `bin/adb shell pidof` before and after. By the user, with the widget in sight.

What cannot be checked, as the name and the look of a Bluetooth output on Android 17, a loudspeaker, a car and USB, goes to `docs/pending.md`.
