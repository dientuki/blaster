---
title: Sleep Timer
spec_version: 0.2.0
created_at: 2026-12-29
last_updated: 2026-12-30
status: Approved
---

# SPEC: Sleep Timer (`spec.md`)

## Context & Goal

Whoever falls asleep with music has to choose today between a queue that ends by itself (`034`) and music that plays all night: a radio or a
repeated queue never ends. The user wakes up to turn it off, or finds the battery spent and the queue far from where they stopped listening.

Once this ships, the user chooses how long the music goes on, or that it ends with the song or the queue, and it then pauses. The time left can be seen without unlocking the
phone.

`023` left it for a spec of its own. The user decided on 2026-12-29 to widen the scope of `docs/discovery.md` with it.
`docs/roadmap.md` puts it after publishing.

## Requirements

"Running" means that a choice was made and has not ended yet. All of this was decided by the user on 2026-12-29.

### Functional Requirements

- [x] **REQ-1 (Choose)**: The user must be able to start the timer with one of six choices: 15, 30 or 45 minutes, 1 hour, "End of the song" and "End of the
      queue". There is no other time to type.
- [x] **REQ-2 (A time ends)**: When the time ends, the music must pause where it is, keeping the queue and the position, so that play goes on from there. It
      must pause as when the user does: with the fade of `040`, REQ-11, if Fade out is on, and at once if it is off.
- [x] **REQ-3 (End of the song)**: With that choice, the music must pause when the song that sounds ends, without starting the next one nor crossing into it (`017`). If the
      user changes the song, it must apply to the new one.
- [x] **REQ-4 (End of the queue)**: With that choice, the music must pause when the last song of the queue ends, whatever "When the queue ends" says (`034`): nothing is
      added and nothing is repeated. That choice itself does not change, and rules again once the timer ends or is turned off. If the user changes the queue or plays another, it must
      apply to what the queue then has.
- [x] **REQ-5 (Radio)**: With "End of the queue", a radio (`009`) must stop adding songs: those already in the queue sound, and the music pauses. If the timer is turned
      off before, the radio adds songs again.
- [ ] **REQ-6 (What is left)**: While it runs, what is left must be seen where `002`, REQ-81, says: Now playing and both lock screens. With a time, it is the minutes, rounded up, so
      that it never says 0. With "End of the queue", it is the number of songs left with the one that sounds: one sounding and two to come are "3 songs", and one to come, "2 songs".
      With none to come it says "This song", as "End of the song" always does. It must follow each change of song and of the queue.
- [x] **REQ-7 (Change and turn off)**: The user must be able to make another choice, which replaces the one running, and to turn it off, from Now playing. Neither may touch what
      sounds. The lock screens only show it.
- [x] **REQ-8 (Paused meanwhile)**: The time must go on counting while the music is paused or waits for sound (`040`). If it ends then, the music must stay paused, a wait must end, and
      nothing may start it by itself afterwards. Play given by the user works as always. The choices that end with a song or the queue go on once the music does.
- [x] **REQ-9 (The music ends first)**: If the music ends by itself before the time does, or the player is left with no song, the timer must end too. With a choice of "When the queue ends" that goes on
      (`034`), a time rules: the music pauses when it ends.
- [x] **REQ-10 (Once)**: The timer must act once. Playing again after it does not start another.

### Non-Functional & Operational Requirements

- [ ] **NFR-1 (Phone asleep)**: It must act with the app closed from recents, the screen off and the phone locked; a time, within 5 seconds of its end.
- [ ] **NFR-2 (Battery)**: Showing what is left must do no work while nobody sees it, but for the text of the system's card, at most once a minute.
- [ ] **NFR-3 (Level)**: After the fade, play must sound at the level of the song, never low or silent (`040`, NFR-4), and the phone's own volume is never touched.
- [ ] **NFR-4 (Process ended)**: If Android ends Blaster or the phone restarts, the timer is lost, and the last queue comes back paused (`018`, REQ-5): nothing sounds.
- [x] **NFR-5 (Followable)**: `bin/logcat` must show when it starts, with its time, when it is changed or turned off, and when it acts.
- [x] **NFR-6 (Only the text of the card)**: What is added to the artist for the system's card must reach nothing else of Blaster's: not its screens, the widget, nor what is
      kept of what was heard. Other devices that show the song, as a watch or a car, may show it: the user accepted it.

## Interface

What the screens show is in spec `002`, REQ-81, with what changed for it in REQ-13 and REQ-22, and in `docs/mockup/now-playing.html` and
`docs/mockup/lock-screen.html`, as Article XIV asks. The user chose it on 2026-12-29 among four sketches; the others were a section of the menu "When the queue ends", a row in Settings and
a text between the two times of the song.

Android draws the system's card. It was checked on 2026-12-29 that a text after the artist is shown and changes while a song sounds: on Android 11 in one step, and on Android 17
with the title and the artist fading out and in for about 0.4 seconds at each change. The user accepted that fade. `plan.md` has the detail.

## Android Surface Delta

| Kind | Change | Article |
| :-- | :-- | :-- |
| Permission | None. An exact alarm would need one, and it is not needed: music that sounds already keeps the playback service running | III, IV |
| Component | None | VII |
| Dependency | None | X, XIII |
| Minimum API | None above 30 required. What the system's card shows may differ on Android 13 or later (REQ-6) | IV |

## User-Facing Text

The songs left use `song_count`, which exists.

| Resource name | English | Spanish | Shown when |
| :-- | :-- | :-- | :-- |
| `sleep_timer` | `Sleep timer` | `Temporizador para dormir` | Heading of the sheet, and spoken: its button |
| `sleep_minutes` | `min` | `min` | Sheet: under 15, 30 and 45 |
| `sleep_hour` | `hour` | `hora` | Sheet: under 1 |
| `sleep_song_end` | `End of the song` | `Al terminar la canción` | Sheet |
| `sleep_queue_end` | `End of the queue` | `Al terminar la cola` | Sheet |
| `sleep_off` | `Turn off` | `Desactivar` | Sheet, while it runs |
| `sleep_minutes_short` | `%d min` | `%d min` | What is left, in the button and on the lock screens |
| `sleep_song_short` | `This song` | `Esta canción` | The same, with "End of the song", or with the last song of the queue |
| `sleep_minutes_left` | `%d minute left` / `%d minutes left` | `Falta %d minuto` / `Faltan %d minutos` | Top of the sheet, and spoken (plural) |
| `sleep_songs_left` | `%d song left` / `%d songs left` | `Falta %d canción` / `Faltan %d canciones` | Top of the sheet, and spoken (plural) |
| `sleep_song_left` | `Until the song ends` | `Hasta que termine la canción` | Top of the sheet, and spoken, where the button says "This song" |

There is no failure for the user to see: if Blaster ends, so does the music.

## Data Model Changes

None. A timer is not kept once Blaster's process ends (NFR-4).

## Acceptance Criteria

On the phone, everything is done on Soundwave (Article XV). Those with a locked phone need USB, or the user.

- [ ] **AC-1**: Given music playing and Fade out on, when 15 minutes is chosen and passes, then the music fades and pauses, and `bin/logcat` shows it within 5 seconds of its time; when play is
      tapped, then it goes on from there at its own level. With Fade out off, it pauses at once.
      Seen on 2026-12-30: with Fade out on, the fade in the log and the pause 0.2 s after its time, and play went on from there. With Fade out off it paused 0.1 s after its time. Waiting on: by ear the fade and the level.
- [ ] **AC-2**: Given "End of the song" and the crossfade on, when the song ends, then the music pauses and nothing of the next one is heard.
      Seen on 2026-12-30: the pause at the end of the song with the crossfade on, and no crossfade in the log. Waiting on: by ear, that nothing of the next one is heard.
- [x] **AC-3**: Given a queue with three songs left, the one that sounds among them, when "End of the queue" is chosen, then the button says "3 songs"; after next it says "2 songs", then "This song", and when that one ends the music
      pauses, also with Repeat the queue chosen.
- [x] **AC-4**: Given a radio, when "End of the queue" is chosen, then no song is added and the number only goes down; when it is turned off, then the radio adds songs again.
- [ ] **AC-5**: Given a timer running, when another choice is made, then only the new one acts; when it is turned off, then none does. The music does not cut in either.
      Seen on 2026-12-30: changed and turned off while the music went on. Waiting on: by ear, that nothing cuts.
- [ ] **AC-6**: Given a timer running, the app closed from recents and the phone locked, when the time ends, then the music pauses.
      Seen on the emulator with Android 11 and 17 (app closed, screen off). Waiting on: the phone, locked.
- [ ] **AC-7**: Given a timer running, when the locked phone is lit, then what is left is seen beside the time on Blaster's lock screen and after the artist on the system's card; when the timer
      ends, then the card shows the artist alone.
      Seen on the emulator with Android 11 (Blaster's lock screen, both themes, and the card) and 17 (the card). Waiting on: the phone, locked.
- [x] **AC-8 (failure)**: Given a timer running and the music waiting with the volume at zero, when the time ends and the volume is raised, then nothing sounds.
- [x] **AC-9 (failure)**: Given a timer running, when Soundwave is force-stopped and opened, then the queue is there, paused, and there is no timer.
- [x] **AC-10**: Given a radio and a repeated queue, when a time ends, then the music pauses in both.
- [ ] **AC-11**: Given Now playing, upright and in landscape and in both themes, then the moon, the sheet and what is left are as in the mockup.
      Seen on 2026-12-30: the dark theme on the phone, upright and in landscape; the light theme on the emulator with Android 11. Waiting on: the light theme on the phone.
- [x] **AC-12**: `bin/test` passes tests of REQ-2 to REQ-5 and REQ-8 to REQ-10 on the simulated player of `026`, and of the text of REQ-6.
- [x] **AC-13**: `bin/build`, `bin/test` and `bin/lint` exit 0, and the merged manifest gains no permission.

## Out of Scope

- **An alarm to wake up with music.** Another feature, which needs exact alarms.
- **Starting by itself every night.** The user starts it each time.
- **Noticing that the user fell asleep.** It would need sensors.
- **A time typed by the user.** The six choices are enough.
- **Changing it from a lock screen.** It is only seen there.
- **The widget and the mini player.** Not asked for.
