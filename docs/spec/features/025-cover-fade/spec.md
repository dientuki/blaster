---
title: Cover Fade
spec_version: 0.2.0
created_at: 2026-12-26
last_updated: 2026-12-26
status: Approved
---

# SPEC: Cover Fade (`spec.md`)

## Context & Goal

When the song changes, the cover changes at once: one picture is replaced by the next, on Now playing and on
Blaster's lock screen, where it is large enough for the jump to show. With the crossfade on, the sound melts from one
song into the other while the picture jumps.

Once this ships, the outgoing cover fades into the incoming one, for as long as the songs do.

Animating covers was not in the "Scope" of `docs/discovery.md`; it now is, at the user's request on
2026-12-26. Where the fade is belongs to spec `002` (REQ-68). The mockup has no screen for it: a still drawing cannot
show a fade.

## Requirements

### Functional Requirements

- [ ] **REQ-1 (Fade)**: When the current song changes to one with another cover, the outgoing cover must fade
      out while the incoming one fades in, in the same place and at the same size, without the background showing through
      half way.
- [ ] **REQ-2 (Where)**: On Now playing, on Blaster's lock screen and in the mini player. On the first two, the halo and
      the colours spread behind the screen must fade with the cover.
- [ ] **REQ-3 (How long)**: When the songs crossfade (spec `017`), the fade must last as long as that crossfade, which may be
      shorter than the one chosen in Settings. In any other change, 400 ms.
- [ ] **REQ-4 (Every change)**: It must be the same whether the song ends by itself or the user chooses another: next,
      previous, a tap on a list, a button of the notification, the widget, headphones or a watch.
- [ ] **REQ-5 (Same cover)**: Between two songs with the same cover, as those of an album, nothing must
      move or blink.
- [ ] **REQ-6 (No cover)**: A song with no cover, or whose cover cannot be read, fades to and from the picture shown for a missing one.
- [ ] **REQ-7 (Crossfade cut short)**: When the crossfade ends before its time (a pause, a seek, next), the cover must finish its
      fade within 400 ms.
- [ ] **REQ-8 (Opened half way)**: A screen opened during a crossfade must show the cover of the incoming song, whole.

### Non-Functional & Operational Requirements

- [ ] **NFR-1 (Quick changes)**: Changing song several times in a row must end on the cover of the current
      song, with no queue of fades still running. A change during a fade starts from what is on screen, without a jump.
- [ ] **NFR-2 (Nothing waits)**: The fade must not delay the sound, the title or the buttons.
- [x] **NFR-3 (No animations)**: With Android's animations turned off, the cover must change at once.
      *Seen on the emulator with Android 11, 2026-12-30.*
- [ ] **NFR-4 (Screen off)**: Must not keep the screen on, and must not run while it is off or while the screen that holds
      it is not shown.
- [ ] **NFR-5 (No blink)**: The picture for a missing cover must not appear while the cover of the incoming song loads.

## Android Surface Delta

None.

## User-Facing Text

None.

## Data Model Changes

None.

## Acceptance Criteria

- [x] **AC-1**: Given Now playing, the crossfade off and two songs with different covers, when next is tapped, then one cover
      fades into the other, with the halo and the background, in under half a second.
- [x] **AC-2**: Given the crossfade at 6 s and two songs of different albums, when one ends on Now playing, then half way
      through the crossfade both covers are seen mixed, and at its end only the second.
- [x] **AC-3**: The same as AC-2 on Blaster's lock screen, and with the mini player in sight on another screen.
      *Seen on the emulator with Android 11, 2026-12-30.*
- [x] **AC-4**: Given two songs of one album, when the second starts, then the cover does not move or blink.
- [x] **AC-5 (failure)**: Given a song with no cover between two that have one, when they play in turn, then
      each change fades, with the missing picture in the middle, and nothing crashes.
- [x] **AC-6 (failure)**: Given next tapped five times quickly, then the cover shown is that of the song that
      sounds, within a second of the last tap.
- [x] **AC-7 (failure)**: Given a crossfade of 6 s just begun, when the user pauses, then the cover of the incoming song is whole within a second.
- [x] **AC-8**: Given Android's animations off, when the song changes, then the cover changes at once.
      *Seen on the emulator with Android 11, 2026-12-30.*
- [x] **AC-9**: Given a crossfade under way, when Now playing is opened, then it shows the second song's cover, whole.
- [x] **AC-10**: `bin/test` passes tests of the mix of covers: its parts always add up to one, and a change during a fade leaves
      what was on screen as it was.
- [x] **AC-11**: `bin/build`, `bin/test` and `bin/lint` exit 0.

## Out of Scope

- **The widget.** It cannot animate its cover this way.
- **The system's lock screen and the media notification.** Android draws them.
- **Covers elsewhere**: lists, grids, album headers. They do not change with the song.
- **Other movements of the cover**: shrinking on pause, sliding with a swipe, turning, zooming. Talked about
  on 2026-12-26 and not asked for.
- **Fading the title and the artist.** Nobody has asked for it.
- **Following the curve of the volume.** The cover fades evenly; the volumes follow a sine (spec `017`).
