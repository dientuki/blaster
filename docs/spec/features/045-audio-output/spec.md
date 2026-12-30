---
title: Audio Output
spec_version: 0.1.0
created_at: 2026-12-30
last_updated: 2026-12-30
status: Draft
---

# SPEC: Audio Output (`spec.md`)

## Context & Goal

Blaster does not say where the music sounds. With Bluetooth headphones, a speaker at home and the phone's own, the user finds out by listening, and at night that means waking someone up.

Once this ships, Now playing and Blaster's lock screen name the output in use, as "OpenRun Pro by Shokz" or "Phone speaker". The idea came from Nori, compared with Blaster on the user's phone on 2026-12-30.

The user also asked whether the output can be changed for Blaster alone. Android lets an app ask for an output for its own sound, without moving that of the others, but it takes it as a preference and not
as an order. Whether the phone of record obeys has not been checked, so changing the output is written here as conditional: REQ-5 comes first.

It is not in the "Scope" of `docs/discovery.md`, which gains "The audio output in use, shown in the player" and, if REQ-4 stays, "and chosen for Blaster alone".

## Requirements

What the screens show belongs in spec `002`, REQ-13 and REQ-22, and in the mockup, as Article XIV asks. Both are changed when the questions below are answered, before this is approved.

### Functional Requirements

- [ ] **REQ-1 (Show it)**: Now playing and Blaster's lock screen must show the output through which Blaster sounds, with an icon of its kind (phone speaker, wired, USB, Bluetooth) and its name: the one the device gives itself for Bluetooth and USB, and a
      text of Blaster's for the speaker and wired headphones. [NEEDS CLARIFICATION: where does it go on each screen? Now playing already holds the cover, the title, the album with its genres, the visualizer and the buttons.]
- [ ] **REQ-2 (The speaker too)**: [NEEDS CLARIFICATION: is it shown always, or only when it is not the phone's speaker? Proposed: always, so that the place does not come and go.]
- [ ] **REQ-3 (Follows the change)**: It must change by itself when headphones are connected or disconnected, or when the output is changed from Android. While paused, it must show where the music would sound.
- [ ] **REQ-4 (Choose it)**: [NEEDS CLARIFICATION: what does tapping the output do on Now playing: open a sheet to choose one for Blaster alone, open Android's own panel, which moves the sound of the whole phone, or nothing? Proposed: Blaster alone, if REQ-5 holds.] For
      Blaster alone, the rest of this section applies:
      - the sheet must list the outputs connected at that moment, with the one in use marked, and one more entry, Automatic, which leaves the choice to Android as today;
      - choosing one must move the music there without pausing it, and other apps must go on sounding where they did;
      - if the chosen output is disconnected, the music must pause, as when headphones are unplugged (`001`, REQ-11), and the choice must go back to Automatic;
      - if Android does not obey, Blaster must keep showing the real output, and a notice must say that it could not be changed.
- [ ] **REQ-5 (Check first)**: Before REQ-4 is planned, it must be seen on the phone of record whether Android moves only Blaster's sound between the speaker and the Bluetooth headphones, and back. If it does not, REQ-4 is taken out or becomes Android's panel, as the user
      decides. REQ-1 to REQ-3 do not depend on it.
- [ ] **REQ-6 (How long the choice lasts)**: [NEEDS CLARIFICATION: is a chosen output kept until it is disconnected, until Blaster is closed, or remembered for the next time it is connected? Proposed: until it is disconnected or Blaster's process ends.]
- [ ] **REQ-7 (Lock screen)**: On Blaster's lock screen the output must only be shown. [NEEDS CLARIFICATION: or should it be possible to change it there too? Proposed: only shown, as with the sleep timer, `041`, REQ-7.] The system's media card is drawn by Android and does not change.

### Non-Functional & Operational Requirements

- [ ] **NFR-1 (True)**: The output shown must be the one that sounds, never the one asked for. It must be right within 1 second of a change.
- [ ] **NFR-2 (Fades and waiting)**: Changing the output must follow `040`: the fade in on output change, if it is on, and the wait when the new output has its volume at zero.
- [ ] **NFR-3 (Both players)**: During a crossfade (`017`) both songs must sound through the same output.
- [ ] **NFR-4 (Battery)**: Knowing the output must not look for it over and over, nor do any work while no screen shows it.
- [ ] **NFR-5 (Failure)**: If the name cannot be read, the kind must be shown alone, as "Bluetooth". It must never be blank or show an address.
- [ ] **NFR-6 (Followable)**: `bin/logcat` must show each change of output with its kind, what was asked for and what Android gave. The name of the device must not be logged.

## Android Surface Delta

| Kind | Change | Article |
| :-- | :-- | :-- |
| Permission | None expected. The plan must confirm that the name of a Bluetooth output is read without one on Android 11 and on 17. If it needs `BLUETOOTH_CONNECT`, only the kind is shown there | III, IV |
| Component | None | VII |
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
| `output_failed` | `The output could not be changed.` | `No se pudo cambiar la salida.` | Notice of REQ-4 |

The last three are only needed if REQ-4 stays as proposed.

## Data Model Changes

None.

## Acceptance Criteria

On the phone, everything is done on Soundwave (Article XV). Connecting and disconnecting headphones is done by the user.

- [ ] **AC-1**: Given music on the phone's speaker, when Bluetooth headphones are connected, then Now playing shows their name within 1 second; when they are disconnected, then the music pauses and it shows the speaker.
- [ ] **AC-2**: Given the phone locked with Blaster's lock screen and music on the headphones, then it shows their name.
- [ ] **AC-3**: Given music on the headphones, when the output is changed from Android's own panel, then Now playing shows the new one.
- [ ] **AC-4 (REQ-5)**: Given headphones connected and a video sounding in another app, when Blaster is asked to use the speaker, then Blaster sounds through the speaker and the video stays on the headphones. *By the user, by ear.*
- [ ] **AC-5**: Given the speaker chosen for Blaster alone, when Automatic is chosen, then the music goes back to the headphones without pausing.
- [ ] **AC-6 (failure)**: Given the headphones chosen for Blaster, when they are turned off, then the music pauses, nothing sounds through the speaker, and the choice is Automatic.
- [ ] **AC-7 (failure)**: Given an output that Android does not grant, when it is chosen, then the notice appears and the output shown is still the real one.
- [ ] **AC-8**: `bin/test` passes tests of the text for each kind of output, with and without a name, and of what is shown when the one asked for is not the one given.
- [ ] **AC-9**: `bin/build`, `bin/test` and `bin/lint` exit 0.

## Out of Scope

- **Chromecast and other outputs over the network.** Article III.
- **Two outputs at once.** Not asked for.
- **An equalizer or a volume for each output.** The equalizer was left out by the user on 2026-12-29.
- **Connecting or pairing Bluetooth devices.** Android does it; Blaster only lists what is connected.
- **Going on by itself when headphones are connected again.** It is another change, against `001`, REQ-11, and `018`, NFR-5, and needs a decision of its own.
- **The widget.** It has no room for one more text.
