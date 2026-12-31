---
title: Audio Output — Implementation Plan
spec_version: 0.1.0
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

## New Concepts

| Concept | What it is | Closest in TypeScript/React |
| :-- | :-- | :-- |
| `AudioTrack` and `routedDevice` | The pipe that takes the sound to Android, and the device it really reaches | An `<audio>` element and its `sinkId`, if that told the truth |
| `setPreferredAudioDevice` | Asks for an output for this player alone; Android may not obey | `audio.setSinkId(id)`, without the promise that fails |
| `ForwardingAudioOutputProvider` | A wrapper that passes everything on, to listen in between | A higher-order function around a factory |
| `MediaRouter` | Android's list of where media goes, with the one selected | `navigator.mediaDevices` with the default device |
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
| `CLAUDE.md`, `docs/roadmap.md`, `docs/pending.md` | Modified | The files and the state; what is left to check |

The Kotlin files are in `app/src/main/java/com/dientuki/blaster/`, and the tests in the same package of `app/src/test/`. Spec `002`, the mockup and the scope of `docs/discovery.md` are already updated.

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

## Skills

None. The feature adds no dependency.

## Surface Freeze

- **`BLUETOOTH_CONNECT` or `BLUETOOTH`** — a name comes from `AudioDeviceInfo`. Where it cannot be read, the kind is shown (NFR-5).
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
9. **AC-11, AC-12**: the commands above; the merged manifest gains no permission.

What cannot be checked, as the name of a Bluetooth output on Android 17, goes to `docs/pending.md`.
