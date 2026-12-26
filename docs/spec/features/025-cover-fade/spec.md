---
title: Cover Fade
spec_version: 0.1.0
created_at: 2026-12-26
last_updated: 2026-12-26
status: Draft
---

# SPEC: Cover Fade (`spec.md`)

## Context & Goal

When the song changes, the cover changes at once: one picture is replaced by the next, on Now playing and on
Blaster's lock screen, where it is large enough for the jump to show.

Once this ships, the outgoing cover fades into the incoming one.

Animating covers is not in the "Scope" of `docs/discovery.md`: this widens it, at the user's request on
2026-12-26.

How it looks belongs in spec `002` (Article XIV). What this spec says about it moves there before this is
approved. The mockup has no screen for it: a still drawing cannot show a fade.

## Requirements

### Functional Requirements

- [ ] **REQ-1 (Fade)**: When the current song changes to one with another cover, the outgoing cover must fade
      out while the incoming one fades in, in the same place and at the same size.
- [ ] **REQ-2 (Where)**: On Now playing and on Blaster's lock screen, including the blurred background taken
      from the cover there.
      [NEEDS CLARIFICATION: also the small cover of the mini player?]
- [ ] **REQ-3 (How long)**: [NEEDS CLARIFICATION: a short fixed time, under half a second, or, when the songs
      crossfade (spec `017`), as long as the crossfade?]
- [ ] **REQ-4 (Every change)**: The same whether the song ends by itself or the user chooses another: next,
      previous, a tap on a list, a button of the notification, the widget, headphones or a watch.
- [ ] **REQ-5 (Same cover)**: Between two songs with the same cover, as those of an album, nothing must
      move or blink.
- [ ] **REQ-6 (No cover)**: A song with no cover fades to and from the picture shown for a missing one.

### Non-Functional & Operational Requirements

- [ ] **NFR-1 (Quick changes)**: Changing song several times in a row must end on the cover of the current
      song, with no queue of fades still running.
- [ ] **NFR-2 (Nothing waits)**: The fade must not delay the sound, the title or the buttons.
- [ ] **NFR-3 (No animations)**: With Android's animations turned off, the cover must change at once.
- [ ] **NFR-4 (Screen off)**: Must not keep the screen on, and must not run while it is off.

## Android Surface Delta

None.

## User-Facing Text

None.

## Data Model Changes

None.

## Acceptance Criteria

- [ ] **AC-1**: Given Now playing and two songs with different covers, when next is tapped, then one cover
      fades into the other.
- [ ] **AC-2**: Given Blaster's lock screen, when a song ends and the next has another cover, then the cover
      and the background fade.
- [ ] **AC-3**: Given two songs of one album, when the second starts, then the cover does not move or blink.
- [ ] **AC-4 (failure)**: Given a song with no cover between two that have one, when they play in turn, then
      each change fades, with the missing picture in the middle, and nothing crashes.
- [ ] **AC-5 (failure)**: Given next tapped five times quickly, then the cover shown is that of the song that
      sounds.
- [ ] **AC-6**: Given Android's animations off, when the song changes, then the cover changes at once.
- [ ] **AC-7**: `bin/build`, `bin/test` and `bin/lint` exit 0.

## Out of Scope

- **The widget.** It cannot animate its cover this way.
- **The system's lock screen and the media notification.** Android draws them.
- **Covers elsewhere**: lists, grids, album headers. They do not change with the song.
- **Other movements of the cover**: shrinking on pause, sliding with a swipe, turning, zooming. Talked about
  on 2026-12-26 and not asked for.
- **Fading the title and the artist.** Nobody has asked for it.
