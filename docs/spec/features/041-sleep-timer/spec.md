---
title: Sleep Timer
spec_version: 0.1.0
created_at: 2026-12-29
last_updated: 2026-12-29
status: Draft
---

# SPEC: Sleep Timer (`spec.md`)

## Context & Goal

Whoever falls asleep with music has to choose today between a queue that ends by itself (`034`) and music that plays all night: a radio or a
repeated queue never ends. The user wakes up to turn it off, or finds the battery spent and the queue far from where they stopped listening.

Once this ships, the user chooses how long the music goes on, and it then fades away and pauses. The time left can be seen without unlocking the
phone.

It is not in the "Scope" of `docs/discovery.md`, and `023` left it for a spec of its own. The user decided on 2026-12-29 to widen the scope.
`docs/roadmap.md` puts it after publishing.

## Requirements

"Running" means that a time was chosen and has not ended yet. What is marked as decided was decided by the user on 2026-12-29; the rest is proposed.

### Functional Requirements

- [ ] **REQ-1 (Choose)**: The user must be able to start the timer with one of a few choices.
      [NEEDS CLARIFICATION: which choices? Proposed: 15, 30 and 45 minutes, 1 hour, and "End of the song". Is a time typed by the user needed?]
- [ ] **REQ-2 (The end)**: When the time ends, the music must fade away and pause where it is, keeping the queue and the position, so that play goes on from
      there.
      [NEEDS CLARIFICATION: how long is the fade? The fade on pause (`040`) lasts 0.4 seconds, which may be too sudden for someone falling asleep. And does it happen also
      with Fade out turned off?]
- [ ] **REQ-3 (End of the song)**: With that choice, the music must pause when the song that sounds ends, without starting the next one nor crossing into it (`017`). If the
      user changes the song, it must apply to the new one.
- [ ] **REQ-4 (Seen while it runs)**: While it runs, the player must show that it does and the time left. It must be seen on the lock screen too. Decided.
      [NEEDS CLARIFICATION: on which lock screen? Blaster's own is chosen in Settings; the one at first is the system's media card (`002`, REQ-33), where Android decides what is drawn. Is it
      required on both? If so, `/plan-feature` must first check what the card allows on Android 11 and on 13 or later.]
- [ ] **REQ-5 (Change and cancel)**: The user must be able to choose another time, which replaces the one running, and to turn it off. Neither may touch what sounds.
      [NEEDS CLARIFICATION: can it also be changed or turned off from the lock screen, or is it only seen there?]
- [ ] **REQ-6 (Paused meanwhile)**: If the music is paused or waits for sound (`040`) when the time ends, it must stay paused, and nothing may start it by itself
      afterwards. Play given by the user works as always.
      [NEEDS CLARIFICATION: does the time go on counting while the music is paused, or stop with it? Proposed: it goes on, as a clock would.]
- [ ] **REQ-7 (The queue ends first)**: If the music ends by itself before the time does, the timer must end too. With a choice of "When the queue ends" that goes on
      (`034`), the timer rules: the music pauses when the time ends.
- [ ] **REQ-8 (Once)**: The timer must act once. Playing again after it does not start another.

### Non-Functional & Operational Requirements

- [ ] **NFR-1 (Phone asleep)**: It must act with the app closed from recents, the screen off and the phone locked, within 5 seconds of the time chosen.
- [ ] **NFR-2 (Battery)**: Showing the time left must do no work while nobody sees it.
- [ ] **NFR-3 (Level)**: After the fade, play must sound at the level of the song, never low or silent (`040`, NFR-4), and the phone's own volume is never touched.
- [ ] **NFR-4 (Process ended)**: If Android ends Blaster or the phone restarts, the timer is lost, and the last queue comes back paused (`018`, REQ-5): nothing sounds.
- [ ] **NFR-5 (Followable)**: `bin/logcat` must show when it starts, with its time, when it is changed or turned off, and when it acts.

## Interface

Spec `002` is the only source for the interface (Article XIV). Nothing is written there yet: it is chosen first, among sketches.

[NEEDS CLARIFICATION: where is it, and how does it look? The user asked on 2026-12-29 for different sketches to choose from, and for it to be seen on the locked screen. To draw, each with the
timer off, running, and on the lock screen: (a) a moon button in the title bar of Now playing, with the minutes beside it; (b) an entry in the menu "When the queue ends"; (c) a
row in Settings, Playback; and any better idea. Portrait and landscape.]

Once chosen, it is written in `002` and drawn in `docs/mockup/now-playing.html` and `docs/mockup/lock-screen.html`, in the same change.

## Android Surface Delta

| Kind | Change | Article |
| :-- | :-- | :-- |
| Permission | None. An exact alarm would need one, and it is not needed: music that sounds already keeps the playback service running | III, IV |
| Component | None | VII |
| Dependency | None | X, XIII |
| Minimum API | None above 30 required. What the system's card shows may differ on Android 13 or later (REQ-4) | IV |

## User-Facing Text

Proposed; it closes with the interface.

| Resource name | English | Spanish | Shown when |
| :-- | :-- | :-- | :-- |
| `sleep_timer` | `Sleep timer` | `Temporizador para dormir` | Title, and spoken: its button |
| `sleep_minutes` | `%d minute` / `%d minutes` | `%d minuto` / `%d minutos` | Choice (plural) |
| `sleep_hour` | `1 hour` | `1 hora` | Choice |
| `sleep_end_of_song` | `End of the song` | `Al terminar la canción` | Choice |
| `sleep_off` | `Turn off` | `Desactivar` | While it runs |
| `sleep_left` | `%d minute left` / `%d minutes left` | `Falta %d minuto` / `Faltan %d minutos` | While it runs, and spoken (plural) |

There is no failure for the user to see: if Blaster ends, so does the music.

## Data Model Changes

None. A timer is not kept once Blaster's process ends (NFR-4).

## Acceptance Criteria

On the phone, everything is done on Soundwave (Article XV). Those with a locked phone need USB, or the user.

- [ ] **AC-1**: Given music playing, when the shortest time is chosen and passes, then the music fades and pauses, and `bin/logcat` shows it within 5 seconds of its time; when play is
      tapped, then it goes on from there at its own level.
- [ ] **AC-2**: Given "End of the song" and the crossfade on, when the song ends, then the music pauses and nothing of the next one is heard.
- [ ] **AC-3**: Given a timer running, when another time is chosen, then only the new one acts; when it is turned off, then none does.
- [ ] **AC-4**: Given a timer running, the app closed from recents and the phone locked, when the time ends, then the music pauses.
- [ ] **AC-5**: Given a timer running, when the locked phone is lit, then the time left is seen, as `002` says.
- [ ] **AC-6 (failure)**: Given a timer running and the music waiting with the volume at zero, when the time ends and the volume is raised, then nothing sounds.
- [ ] **AC-7 (failure)**: Given a timer running, when Soundwave is force-stopped and opened, then the queue is there, paused, and there is no timer.
- [ ] **AC-8**: Given a radio and a repeated queue, when the time ends, then the music pauses in both.
- [ ] **AC-9**: `bin/test` passes tests of REQ-2, REQ-3 and REQ-6 to REQ-8 on the simulated player of `026`.
- [ ] **AC-10**: `bin/build`, `bin/test` and `bin/lint` exit 0, and the merged manifest gains no permission.

## Out of Scope

- **An alarm to wake up with music.** Another feature, which needs exact alarms.
- **Starting by itself every night.** The user starts it each time.
- **Noticing that the user fell asleep.** It would need sensors.
- **The widget.** Not asked for.
