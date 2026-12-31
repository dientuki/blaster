---
title: Pause Without Sound, and Fades
spec_version: 0.1.0
created_at: 2026-12-29
last_updated: 2026-12-31
status: Approved
---

# SPEC: Pause Without Sound, and Fades (`spec.md`)

## Context & Goal

With the volume of the music at zero Blaster goes on playing, and the user loses the songs that pass unheard. Pausing and playing also cut the
sound at once, with a jump that the user wants to spare the speaker.

Once this ships, the music pauses when the phone stops giving sound, and goes on by itself when there is sound again, even two days later. The user can
also have the music fade out on pause, fade in on play, and fade in when the sound changes to another output, such as headphones.

Neither is in the "Scope" of `docs/discovery.md`, and spec `017` left the fade on pause out as not asked for. The user, who knows both from the player
Musicolet, widened the scope on purpose on 2026-12-29. The pause has no switch: the user wants to see it work first, and to decide on choices later.

## Requirements

"Without sound" means that the music cannot be heard because its volume, on the output in use, is at zero or muted, whatever did it: the volume keys, the
slider, or a mode of the phone. "Waiting" means paused by this feature, to go on when there is sound.

What the screens show is in spec `002`, REQ-20, REQ-79 and REQ-80, and in the mockup, as Article XIV asks. This spec says how it behaves.

These change too, before any code is written:

- `001`, REQ-11, and `018`, NFR-5: connecting headphones may start the music, only while waiting (REQ-4).
- `017`, only its text: "Out of Scope" says that the fade on pause is not asked for, and NFR-3 that a pause silences both songs at once. The crossfade itself does not change (REQ-14).
- `docs/discovery.md`, "Scope": gains both features.

### Functional Requirements

**Pause without sound**

- [ ] **REQ-1 (Pause)**: When the phone is left without sound while music plays, the music must pause at that point.
- [ ] **REQ-2 (Modes of the phone)**: Vibrate, silent and Do Not Disturb must not pause by themselves: if the music is still heard, it goes on. If the mode also
      leaves the music without sound, it must pause as in REQ-1. Decided by the user on 2026-12-29.
- [ ] **REQ-3 (Going on)**: While waiting, the music must go on by itself, from where it paused, as soon as there is sound again. There is no time limit.
- [ ] **REQ-4 (Another output)**: Connecting headphones or Bluetooth whose volume is not at zero is also sound again, and must make waiting music go on. Connecting
      them must start nothing that was not waiting. Decided by the user on 2026-12-29.
- [ ] **REQ-5 (Play without sound)**: A play given without sound, from the app or from outside, must start nothing and leave the music waiting, so that it starts when
      there is sound. The same goes for choosing a song or a list, next and previous: the song changes and waits. In the app, a notice must say why nothing sounds.
- [ ] **REQ-6 (Only what was going to sound)**: Music that the user had paused must stay paused when the volume goes to zero and back.
- [ ] **REQ-7 (No longer waiting)**: These must end the wait and leave the music paused:
      - a pause from any control, or swiping the mini player away;
      - disconnecting headphones: the music must not go on through the speaker (`001`, REQ-11);
      - another app playing at the moment the sound comes back. Blaster must not take the sound from it.

      During a call, the music must wait until the call ends.
- [ ] **REQ-8 (What is shown)**: Waiting must be shown everywhere as a pause.

**Fades**

- [ ] **REQ-9 (Lengths)**: The fade out must last what a bar of the visualizer takes to fall from its highest point to nothing, 0.4 seconds today, and the fade in twice
      that, 0.8 seconds. The user cannot change them. If the bars are ever made to fall at another speed, the fades follow.
- [ ] **REQ-10 (Three switches)**: The user must be able to turn on and off, each apart from the others: Fade out, Fade in, and Fade in on output change. The first two
      are off at first, and the third is on. They must apply from the next pause or play, and be kept between runs and in Android's backup, as the other
      choices of Settings are (`031`, REQ-4).
- [ ] **REQ-11 (Fade out)**: With it on, a pause given by the user from any control must take the music down to silence before it stops. The
      controls must show the pause at once.
- [ ] **REQ-12 (Fade in)**: With it on, music that starts when nothing was sounding must rise from silence to its own level: on play, on choosing a song, and when it goes on by itself.
- [ ] **REQ-13 (Fade in on output change)**: With it on, music must rise from silence whenever it begins to sound through another output, whether it was waiting or already
      playing, also with Fade in off. While it is playing, a fade out on the output before comes first, as `045`, REQ-8 says; with it off there is neither.
- [ ] **REQ-14 (Apart from the crossfade)**: These fades and the crossfade (`017`) must be independent: each has its own switches and its own lengths, and none turns on, turns off or
      changes the other. These act only when the music stops or starts to sound; the change from one song to another is not theirs, and stays as it is
      today, with the crossfade on or off. If the user pauses while two songs cross, what is sounding, both songs, fades out as one. Decided by the user on 2026-12-29.
- [ ] **REQ-15 (At once)**: A call, another app taking the sound, headphones disconnected and an ejected card must silence the music at once, also with Fade out on.
- [ ] **REQ-16 (Changing one's mind)**: Play during a fade out, or pause during a fade in, must go on from the level heard at that moment, with no jump to silence or to full.

### Non-Functional & Operational Requirements

- [ ] **NFR-1 (Two days)**: The wait must last with the app closed from recents, the screen off and the phone locked, for two days or more. For that, the media notification stays in
      place while waiting and cannot be swiped away. If the phone restarts, or Android ends Blaster all the same, the last queue comes back paused, as in `018`, REQ-5.
- [ ] **NFR-2 (Battery)**: Waiting must not keep the phone awake, nor look at the volume over and over.
- [ ] **NFR-3 (Prompt)**: The music must pause, and go on, within 1 second of the change of volume.
- [ ] **NFR-4 (Levels)**: A fade must end exactly at the level of the song (`010`, `020`), and never touch the phone's own volume. After any chain of pauses, plays, crossfades and
      changes of output, the music must not be left silent or low.
- [ ] **NFR-5 (Off is as before)**: With the three switches off, pause and play must sound as today.
- [ ] **NFR-6 (Followable)**: `bin/logcat` must show when the music starts to wait and why, when it goes on and why, what ended a wait, each change of output, and each fade with its length.

## Android Surface Delta

| Kind | Change | Article |
| :-- | :-- | :-- |
| Permission | None. The volume of the music, and which output is in use, are read without one | III, IV |
| Component | None in the manifest. The playback service stays in the foreground while waiting | VII |
| Dependency | None | IV, X, XIII |
| Minimum API | Nothing above API 30 | IV |

## User-Facing Text

| Resource name | English | Spanish | Shown when |
| :-- | :-- | :-- | :-- |
| `no_sound_waiting` | `The volume is at zero. Music will start when you turn it up.` | `El volumen está en cero. La música empezará cuando lo subas.` | Notice of REQ-5 |
| `settings_fades` | `Fade on pause and play` | `Fundido al pausar y reproducir` | Settings row, under Playback, and screen title |
| `fades_on` | `%d fade on` / `%d fades on` | `%d fundido activado` / `%d fundidos activados` | Under the row (plural) |
| `fades_off` | `Off` | `Desactivados` | Under the row, with the three off |
| `fades_out` | `Fade out` | `Fundido de salida` | Switch |
| `fades_out_text` | `The music fades away when you pause` | `La música se apaga de a poco al pausar` | Under Fade out |
| `fades_in` | `Fade in` | `Fundido de entrada` | Switch |
| `fades_in_text` | `The music rises gently when it starts` | `La música sube de a poco al empezar` | Under Fade in |
| `fades_output` | `Fade in on output change` | `Fundido al cambiar de salida` | Switch |
| `fades_output_text` | `When the sound moves to headphones, Bluetooth or the speaker` | `Cuando el sonido pasa a auriculares, Bluetooth o el parlante` | Under Fade in on output change |

A wait that ends without music (REQ-7) has no text: the controls already show the pause.

## Data Model Changes

None. The three switches are preferences, not rows, and a wait is not kept once Blaster's process ends.

## Acceptance Criteria

On the phone, everything is done on Soundwave (Article XV). Until now many checks were made with the volume at zero: from this feature on, nothing plays that way, and
they need a volume of at least one step.

- [x] **AC-1**: Given a song playing, when the volume of the music is taken to zero, then it pauses; when it is raised, then it goes on from the same place. Both within 1 second.
- [x] **AC-2**: Given a song paused by the user, when the volume goes to zero and back, then it stays paused.
- [x] **AC-3**: Given the volume at zero, when play is tapped in the app, then nothing sounds, the controls show a pause and the notice appears; when the volume is raised, then the song starts.
- [x] **AC-4**: Given a song playing, when the user puts the phone on vibrate and then on silent, then it goes on if it is still heard, and pauses if the phone leaves it without sound.
      *Seen on the emulator with Android 11, 2026-12-30.*
- [ ] **AC-5**: Given music waiting with the speaker at zero, when headphones with their volume up are connected, then it goes on, rising from silence. Given music paused by the user instead, then nothing starts.
- [ ] **AC-6 (failure)**: Given music waiting on headphones with their volume at zero, when they are disconnected and the speaker has volume, then nothing sounds.
- [x] **AC-7 (failure)**: Given music waiting, when another app plays a video and the volume is raised, then the video goes on and Blaster stays paused, also after the video ends.
- [x] **AC-8 (failure)**: Given music waiting, when a call comes in and the volume of the music is raised during it, then nothing sounds until the call ends.
      *Seen on the emulator with Android 11, 2026-12-30.*
- [ ] **AC-9**: Given music waiting, the app closed from recents and the phone locked, when two days pass and the volume is raised, then the music goes on. Before that, the same after one hour.
- [x] **AC-10 (failure)**: Given music waiting, when Blaster is force-stopped, the volume raised and the app opened, then the queue is there, paused, and nothing sounds.
- [x] **AC-11**: Given Fade out on, when pause is tapped in the app, in the notification and in the widget, then the music fades away and `bin/logcat` shows 400 ms; given Fade in on, when play is tapped,
      then it rises and the log shows 800 ms. With both off, neither happens.
      *Seen on the emulator with Android 11, 2026-12-30.*
- [ ] **AC-12**: Given Fade in off and Fade in on output change on, when headphones are connected with music playing, then the music rises from silence in them; with that switch off too, it does not.
- [ ] **AC-13**: Given Fade out and Fade in on, when pause and play are tapped quickly several times, also during a crossfade, then the music ends at its own level, with no jump.
- [x] **AC-18**: Given the crossfade off and the three switches on, when a song ends or next is tapped, then there is no fade; given the crossfade on and the three off, then songs cross as
      before, and pause and play have no fade. Changing the switches of one leaves those of the other as they were.
- [ ] **AC-14 (failure)**: Given Fade out on, when headphones are disconnected while music plays, then nothing is heard through the speaker.
- [x] **AC-15**: Given the switches changed, when Soundwave is force-stopped and opened, then they are as they were left, and the row in Settings says how many are on, or Off.
- [x] **AC-16**: `bin/test` passes tests of: when the music waits, goes on or stays paused (REQ-1 to REQ-7); that music the user paused never starts by itself; the level along each fade, also when it is
      reversed halfway; that the length of the fade out is that of a falling bar; and that the level is full after a pause during a crossfade.
- [x] **AC-17**: `bin/build`, `bin/test` and `bin/lint` exit 0, and the merged release manifest gains no permission.

This feature reads no tag, so it owes no new fixture (Article IX).

## Out of Scope

- **A switch for the pause without sound.** The user wants to see it work first.
- **Choosing the length of the fades.** Decided by the user on 2026-12-29.
- **Pausing because the phone is on silent or vibrate.** What counts is whether the music can be heard.
- **Volume that Android does not know about.** Headphones or a speaker turned down with a control of their own that does not tell the phone: Blaster cannot see it.
- **A button to cancel the wait.** A pause from outside, or swiping the mini player away, does it (REQ-7).
- **Going on after a restart of the phone.** Blaster would have to start by itself with the phone.

## Bugs found

- **BUG-1** — **A queue that waits has no mini player (REQ-5, `002` REQ-4).** With the music paused for more than a
  minute, or the mini player swiped away, and the volume of the music at zero, choosing a new queue left it loaded and
  waiting, but the mini player did not come back, so nothing led to Now playing until the app was opened again. Seen
  on the phone while checking `008`, and reproduced on the emulator with Android 11. Cause: the minute of the mini
  player starts again only when playing changes, and a queue that waits goes from not playing to not playing. Fixed on
  2026-12-30: a play that is left waiting brings the mini player back for another minute. A test in
  `PlaybackSoundTest` holds it.

