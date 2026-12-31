---
title: Audio Output
spec_version: 0.7.0
created_at: 2026-12-30
last_updated: 2026-12-31
status: Approved
---

# SPEC: Audio Output (`spec.md`)

## Context & Goal

Blaster does not say where the music sounds. With Bluetooth headphones, a speaker at home and the phone's own, the user finds out by listening, and at night that means waking someone up.

Once this ships, Now playing and Blaster's lock screen show an icon of the output in use. While there is more than one, tapping it opens a sheet that names it and lets the user choose another, also with the phone locked.
The idea came from Nori, compared with Blaster on the user's phone on 2026-12-30.

The user also asked whether the output can be changed for Blaster alone. Android lets an app ask for an output for its own sound, without moving that of the others, but it takes it as a preference and not
as an order. Whether the phone of record obeys has not been checked, so changing the output is written here as conditional: REQ-5 comes first.

It widens the "Scope" of `docs/discovery.md`, by the user's decision of 2026-12-30.

## Requirements

"Output" means one that music can go through: the phone's speaker, wired, USB or Bluetooth. The earpiece and those only for calls do not count.

### Functional Requirements

- [ ] **REQ-1 (Show it)**: Now playing and Blaster's lock screen must always show the icon of the one through which Blaster sounds, by its kind (phone speaker, wired, USB, Bluetooth) and, over Bluetooth, by the device (REQ-9). Its name must be read by
      TalkBack and seen in the sheet of REQ-4: the one the device gives itself for Bluetooth and USB, and a text of Blaster's for the speaker and wired headphones.
- [ ] **REQ-2 (Nothing to choose)**: With the phone's speaker as the only output, its icon must be there but dimmed, and do nothing when tapped; TalkBack must say its name and that it is disabled. It must become active when there is more than one output, also
      if the speaker is the one in use. Decided by the user on 2026-12-30.
- [ ] **REQ-3 (Follows the change)**: It must change, and be dimmed or active, by itself when headphones are connected or disconnected, or when the output is changed from Android. While paused, it must show where the music would sound.
- [ ] **REQ-4 (Choose it)**: Tapping the output must open a bottom sheet to choose one for Blaster alone, if REQ-5 holds:
      - the sheet must list Automatic, which leaves the choice to Android as today and says under it which output that is now, and the outputs connected at that moment, with the choice marked;
      - it must follow what is connected and disconnected while it is open, and close if only one output is left;
      - choosing one must close the sheet and move the music there without pausing it, as REQ-8 says, and other apps must go on sounding where they did. While paused, it must stay paused and sound there on play;
      - if the chosen output is disconnected, the music must pause, as when headphones are unplugged (`001`, REQ-11), and the choice must go back to Automatic;
      - if the speaker is the one chosen and the headphones are disconnected, the music must go on, as it already sounded there;
      - Android has up to 4 seconds from when it is asked. The music is taken there as soon as it obeys, so a phone that is quick is not made to wait;
      - if by then it has not obeyed, Blaster must keep showing the real output, the choice must go back to the one before, and a notice must say that it could not be changed.
- [ ] **REQ-5 (Check first)**: Before REQ-4 is built, it must be seen on the phone of record, with Bluetooth headphones connected:
      - whether Android moves only Blaster's sound to the speaker and back;
      - whether the volume keys then change the volume of the speaker. Android keeps a volume for each output, and the keys may go on changing that of the headphones, which would leave the music on the speaker with no way to turn it down;
      - whether the wait of `040` then reads the volume of the output that really sounds.

      If the first or the second fails, REQ-4 is taken out or becomes Android's own panel, which moves the sound of the whole phone, as the user decides. REQ-1 to REQ-3 do not depend on it.
- [ ] **REQ-6 (How long the choice lasts)**: A chosen output must be kept until it is disconnected or Blaster's process ends; then the choice is Automatic. The speaker, which is never disconnected, must be kept until no other output is left. It is not remembered for
      the next time something is connected.
- [ ] **REQ-7 (Lock screen)**: On Blaster's lock screen the output must be shown and changed with the same sheet, without unlocking the phone. If REQ-4 becomes Android's own panel, it is only shown there, as that panel is not Blaster's and may ask to unlock.
      The system's media card is drawn by Android and does not change.
- [ ] **REQ-8 (Fades around the change)**: Fade in on output change (`040`, REQ-10), which is on at first, must decide what is heard when the output changes while the music sounds, whoever changes it. Decided by the user on 2026-12-31. With it on:
      - changed by the user in the sheet, also to Automatic: the music fades out on the output in use, only then is Android asked for the other, and it fades in on it. In between it stays silent, with no pause, until it really sounds through the new one or
        the 4 seconds of REQ-4 are over. If Android did not obey, it fades in where it was, and a late change must not be heard. What passes of the song in that silence is lost;
      - changed by Android, as on connecting headphones: the same fade out and fade in, as far as Android lets it. Blaster does not decide when the sound moves, and may learn of it once it has: then there is nothing left to fade out, and it goes to silence and
        fades in on the new one. It must never be heard fading out on the new one.

      With it off there is no fade in either case: the music goes on sounding where it is until Android moves it, and if Android does not obey only the notice of REQ-4 is seen.

      The fades last what those of `040`, REQ-9 do: 0.4 seconds out and 0.8 in. If the output does not change, as on choosing the one in use, there is no fade. Headphones disconnected still silence and pause the music at once (`040`, REQ-15).

      While paused, the choice is only kept, and on play the music starts as the switches of `040` say, with no silence to wait for Android. If Android obeys once it already sounds, it fades in on the new output; if it does not in 4 seconds, the notice appears,
      the music fades out, the choice is undone and it fades in where it was. Both only with that switch on.

- [ ] **REQ-9 (Which Bluetooth device)**: Over Bluetooth, the icon must be that of the device, as far as Android tells what it is. Decided by the user on 2026-12-31. It is the same on the button and in the sheet, on both screens:
      - headphones, for headphones, a headset or a hearing aid;
      - a loudspeaker, for a loudspeaker, a portable one or a hi-fi. It must not be the icon of the phone's speaker, as both may be in the sheet at once;
      - a car, for the audio of a car;
      - the Bluetooth logo for anything else: a device that says nothing, that says only "hands-free", which both cars and headsets do, or a phone that does not let Blaster read it.

      What a device says of itself is taken as it is: one that lies shows the wrong icon. Only the icon changes: the name, the texts and which outputs are listed stay as they are.
- [ ] **REQ-10 (The Bluetooth permission)**: What the device is must be read only from the outputs already connected. Blaster must not search for devices, connect, pair or turn Bluetooth on or off.
      - On Android 11 the permission is granted on installing or updating, with no dialog.
      - On Android 12 or later it is one the user grants, in Android's own dialog about nearby devices. Blaster must ask for it the first time the sheet of REQ-4 is opened from Now playing with a Bluetooth output connected whose device cannot be told without it.
        The dialog comes over the sheet, with no text of Blaster's before it. Decided by the user on 2026-12-31, over a row in the sheet that asked for it.
      - If it is granted, the icons must change at once, with the sheet still open. If it is refused, or the dialog is closed with no answer, the Bluetooth logo stays, the sheet works the same, and Blaster must not ask again by itself.
      - Blaster's lock screen must never ask for it, as the phone would have to be unlocked: until it is granted, the Bluetooth logo is shown there.
- [ ] **REQ-11 (Widget)**: While something besides the phone's speaker is connected, the home widget must show the icon of the output through which Blaster sounds, by the rules of REQ-1, REQ-3 and REQ-9: with headphones connected and the speaker chosen, it is that of the
      speaker. It only shows: the output is not chosen from the widget, which never asks for the permission of REQ-10. Where it goes in each size is in spec `002`, REQ-24. Decided by the user on 2026-12-31.
      - It must appear, change and leave by itself within 2 seconds while Blaster's process is alive.
      - With the process gone, a Bluetooth output must still appear and leave, within 10 seconds, as Android tells Blaster of it: on Android 11, and on later ones with the permission of REQ-10.
      - Android tells a closed app nothing of a wired or USB output, nor of a Bluetooth one without that permission. Those must be on the widget only while the music sounds, as no icon is better than a wrong one.

### Non-Functional & Operational Requirements

- [ ] **NFR-1 (True)**: The output shown must be the one that sounds, never the one asked for. It must be right within 1 second of a change.
- [ ] **NFR-2 (Fades and waiting)**: The fades must be those of REQ-8. Every change of output must follow the wait of `040` when the new output has its volume at zero.
- [ ] **NFR-3 (Both players)**: During a crossfade (`017`) both songs must sound through the same output.
- [ ] **NFR-4 (Battery)**: Knowing the output must not look for it over and over, nor do any work while neither a screen nor the widget shows it.
- [ ] **NFR-5 (Failure)**: If the name cannot be read, the kind must be shown alone, as "Bluetooth". It must never be blank or show an address. If what a Bluetooth device is cannot be read, its icon must be the Bluetooth logo, with no notice and with the choice of output working the same.
- [ ] **NFR-6 (Followable)**: `bin/logcat` must show each change of output with its kind, what was asked for and what Android gave. What a Bluetooth device says it is must be logged too, as a number. Its name and its address must not be logged.

## Interface

What the screens show is in spec `002`, REQ-86, with what changed for it in REQ-13 and REQ-22, and in `docs/mockup/now-playing.html` and `docs/mockup/lock-screen.html`, as Article XIV asks. The user chose it on 2026-12-30 among four
sketches; the others were the name under the title, under the buttons, and between the two times of the song.

## Android Surface Delta

| Kind | Change | Article |
| :-- | :-- | :-- |
| Permission | `BLUETOOTH`, up to API 30 only (`maxSdkVersion="30"`): granted on installing. For REQ-9 | III, IV |
| Permission | `BLUETOOTH_CONNECT`, from API 31, asked for as REQ-10 says. Never `BLUETOOTH_SCAN`, `BLUETOOTH_ADMIN` or a location permission | III, IV |
| Component | A receiver, told by Android when a Bluetooth audio device connects or disconnects, also with Blaster closed. For REQ-11 | VII |
| Feature | `android.hardware.bluetooth`, not required, so that the permission does not leave out phones without Bluetooth | IV |
| Dependency | None | X, XIII |
| Minimum API | Nothing above API 30 | IV |

## User-Facing Text

| Resource name | English | Spanish | Shown when |
| :-- | :-- | :-- | :-- |
| `output_speaker` | `Phone speaker` | `Parlante del teléfono` | The music sounds through it |
| `output_wired` | `Wired headphones` | `Auriculares con cable` | Wired headphones |
| `output_usb` | `USB audio` | `Audio USB` | A USB output with no name |
| `output_bluetooth` | `Bluetooth` | `Bluetooth` | A Bluetooth output with no name |
| `output_other` | `Other output` | `Otra salida` | Any other kind with no name |
| `output_spoken` | `Playing on %s` | `Suena en %s` | Spoken by TalkBack |
| `output_title` | `Play Blaster on` | `Reproducir Blaster en` | Title of the sheet of REQ-4 |
| `output_automatic` | `Automatic` | `Automática` | Entry of that sheet |
| `output_automatic_now` | `Now: %s` | `Ahora: %s` | Under Automatic, with the output Android uses |
| `output_failed` | `The output could not be changed.` | `No se pudo cambiar la salida.` | Notice of REQ-4 |

From `output_title` on, they are only needed if REQ-4 stays. REQ-9 adds none: the icon is not spoken, the name is.

## Data Model Changes

None.

## Acceptance Criteria

On the phone, everything is done on Soundwave (Article XV). Connecting and disconnecting headphones is done by the user.

- [ ] **AC-1**: Given music on the phone's speaker, when Bluetooth headphones are connected, then Now playing shows the icon of headphones within 1 second, and the sheet their name; when they are disconnected, then the music pauses and the icon is that of the speaker, dimmed.
- [ ] **AC-2**: Given the phone locked with Blaster's lock screen and music on the headphones, when the icon is tapped and the speaker chosen, then the music moves there without pausing and the phone stays locked.
- [ ] **AC-3**: Given music on the headphones, when the output is changed from Android's own panel, then the icon of Now playing is that of the new one.
- [ ] **AC-4 (REQ-5)**: Given headphones connected and a video sounding in another app, when Blaster is asked to use the speaker, then Blaster sounds through the speaker and the video stays on the headphones. *By the user, by ear.*
- [ ] **AC-5**: Given the speaker chosen for Blaster alone, when Automatic is chosen, then the music goes back to the headphones without pausing.
- [ ] **AC-6 (failure)**: Given the headphones chosen for Blaster, when they are turned off, then the music pauses, nothing sounds through the speaker, and the choice is Automatic.
- [ ] **AC-7 (failure)**: Given an output that Android does not grant, when it is chosen, then the notice appears 4 seconds after Android is asked, the music goes on where it was, with the fades of REQ-8 if their switch is on, and the icon is still that of the real one.
- [ ] **AC-8**: Given the speaker chosen and Bluetooth headphones connected, when the volume keys are pressed, then the music on the speaker gets louder and quieter. *By the user, by ear.*
- [ ] **AC-9**: Given the speaker chosen, when the headphones are turned off, then the music goes on through the speaker without pausing.
- [ ] **AC-10**: Given nothing connected, then the icon of the speaker is dimmed on Now playing and on the lock screen, and tapping it does nothing; given the sheet open, when the headphones are turned off, then it closes.
- [x] **AC-11**: `bin/test` passes tests of the text for each kind of output, with and without a name, and of what is shown when the one asked for is not the one given.
- [x] **AC-12**: `bin/build`, `bin/test` and `bin/lint` exit 0.

- [ ] **AC-13**: Given music on the headphones and Fade in on output change on, when the speaker is chosen, then the music fades out on the headphones and fades in on the speaker, and choosing Automatic does the same the other way, with no
      notice; with that switch off, the same changes have no fade and no notice. *By the user, by ear; `bin/logcat` shows both fades and how long Android took.*
- [x] **AC-14**: `bin/test` passes tests of an output given after 1.4 seconds, which is kept with no notice, of one never given, of one given while the choice is being undone, of one chosen while paused, and of one changed by Android, each with Fade in on output change on and off.
- [ ] **AC-15**: Given the user's Bluetooth headphones on the phone of record, when they are connected, then the button and the sheet show the icon of headphones, also on Blaster's lock screen, with no dialog on the way. *`bin/logcat` shows what they say they are.*
- [ ] **AC-16**: `bin/test` passes tests of the icon for each kind of device of REQ-9.
- [ ] **AC-17 (failure)**: Given a device that says nothing, one that says only "hands-free", and one that cannot be read, then the icon is the Bluetooth logo, nothing crashes, and it can be chosen. *`bin/test`.*
- [ ] **AC-18**: The merged manifest gains no permission but those of "Android Surface Delta".
- [ ] **AC-19**: Given Android 12 or later and a Bluetooth output, when the sheet is opened from Now playing for the first time, then Android's dialog appears over it; when it is granted, then the icon is that of the device with the sheet still open; when the sheet is opened again, then there is no dialog.
- [ ] **AC-20 (failure)**: Given that dialog refused, then the Bluetooth logo stays, an output can still be chosen, and opening the sheet again does not ask; given Blaster's lock screen, then opening the sheet there never asks.
- [ ] **AC-21**: Given the widget at 4x1 with a song and nothing connected, when the Bluetooth headphones are connected, then their icon appears at the right of the title within 2 seconds; when the speaker is chosen in Blaster, then it is that of the speaker; when the headphones are disconnected, then it leaves.
- [ ] **AC-22**: Given headphones connected, when the widget is resized through its sizes, then the icon is where `002`, REQ-24, says, and covers neither the title nor a button.
- [ ] **AC-23 (failure)**: Given Blaster's process ended and a song on the widget, when the Bluetooth headphones are connected, then their icon appears within 10 seconds; when they are disconnected, then it leaves. No music starts, and Blaster is not left running because of it.
- [ ] **AC-24**: `bin/test` passes tests that a wired or USB output, or a Bluetooth one without the permission, is on the widget only while the music sounds.

## Bugs found

- **BUG-1** — **Fixed, 2026-12-31. A choice that Android obeys is undone (REQ-4).** Seen by the user on the published version 0.2.0-beta.5 on 2026-12-30, and on Soundwave on 2026-12-31, on the phone of record with Bluetooth headphones: choosing the phone's speaker
  gives the notice "The output could not be changed." and the music goes back to the headphones. The log of Soundwave: asked at 01:48:28.617, given up at 01:48:29.635, and the speaker ready at 01:48:29.995, 1.4 seconds after asking. Blaster waited only 1.
  Fixed with the 4 seconds of REQ-4 and the fades of REQ-8, and published in 0.2.0-beta.6. On 2026-12-31 the user reported that the headphones work well. What they did not detail is still in `docs/pending.md`: the change paused, connecting them
  with music on the speaker, the same with Fade in on output change off, and the times in the log (AC-13).

## Out of Scope

- **Chromecast and other outputs over the network.** Article III.
- **Two outputs at once.** Not asked for.
- **An equalizer or a volume for each output.** The equalizer was left out by the user on 2026-12-29.
- **Connecting or pairing Bluetooth devices.** Android does it; Blaster only lists what is connected, also with the permission of REQ-10.
- **Going on by itself when headphones are connected again.** It is another change, against `001`, REQ-11, and `018`, NFR-5, and needs a decision of its own.
- **The name of the output, or choosing it, on the widget.** It has no room for one more text, and cannot open the sheet. It shows only the icon (REQ-11).
