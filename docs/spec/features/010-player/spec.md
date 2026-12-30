---
title: Player
spec_version: 0.6.0
created_at: 2026-12-24
last_updated: 2026-12-27
status: Approved
---

# SPEC: Player (`spec.md`)

## Context & Goal

Blaster's player assumes that nothing goes wrong: it always has a song loaded, every song plays, and
all sound at the level they were recorded. Real music breaks the three. This spec makes the player
ready for it: it levels the volume with the R128 track gain, goes on when a song cannot be played,
and has an honest state for when nothing has been chosen.

By the user's decision on 2026-12-24, it is **about the player only**, and the demo clip shipped in the
APK is enough to build and check it. The screens keep the made-up music and the clip keeps sounding,
whatever song is chosen, until 007 brings the real library with its files. A few made-up songs
carry a gain or a deliberate fault, so each case can be tried on the phone without adding music.

It delivers part of the "Plays Opus" item of the scope in `docs/discovery.md`, the R128 gains, and
entry 010 of `docs/spec/roadmap.md`. It needs neither the folders nor the scan.

## Requirements

What the screens, the lock screen and the widget show is in spec `002`, REQ-4, REQ-17, REQ-24,
REQ-40, REQ-41 and REQ-42, updated for this feature (Article XIV). The requirements here are what lies
behind it.

### Functional Requirements

**Volume**

- [x] **REQ-1 (Levelling)**: Each song must be played at the volume its track gain asks for, on top of
      the gain in the Opus header, which the phone already applies. The album gain is not used, not
      even for an album. Spec `020`
      (REQ-4 to REQ-6) levels an album played as an album by its album gain instead.
- [x] **REQ-2 (No gain)**: A song with no gain must play at its original level.
- [x] **REQ-3 (Never louder)**: A gain above 0 dB must leave the song at its original level: raising it
      could distort it.
- [ ] **REQ-4 (When it changes)**: The volume must be right from the first sound of each song, and must
      not change in the middle of one. The phone's own volume setting is never touched.

**Failures**

- [ ] **REQ-5 (Bad song)**: When a song's file is missing or cannot be played, before or after it
      starts, the player must say so and go on with the next song in the queue. After the last one,
      it stops. Reached with previous, it must instead go on backwards, with a notice for each such
      song, until one that plays; with none before it, it must stop there with the notice, without
      turning forward or restarting. Changed on 2026-12-27 for spec `026`, REQ-18.

**Nothing to play**

- [x] **REQ-6 (Empty player)**: Until a song is chosen, and with no queue to remember, the player must
      hold no song and no queue. With one, it is loaded, paused, as spec `018` says. Changed on 2026-12-25
      for spec `018`; before that nothing was loaded in advance.

**Trying it**

- [ ] **REQ-7 (Test songs)**: Every made-up song must play the demo clip, with these exceptions, which
      007 deletes with the rest of the made-up music:

| Song | Album | Stands for |
| :-- | :-- | :-- |
| Pier 3 | Dark Lighthouse | The clip with a track gain of -10.5 dB |
| Southeaster | Dark Lighthouse | The clip with a track gain of +2 dB |
| Letters to the Port | Dark Lighthouse | A file that does not exist |
| Fog | Dark Lighthouse | A file that is not audio |
| Last Bus | Summer of 98 | A file that does not exist, at the end of a queue |

### Non-Functional & Operational Requirements

- [x] **NFR-1 (No loop)**: However many songs of a queue fail, each must be tried only once per pass, and
      playback must end.
- [ ] **NFR-2 (001 still holds)**: Playback in the background, interruptions, headphones and the idle
      service must behave as in 001.
- [x] **NFR-3 (Followable)**: `bin/logcat` must show, for each song that starts, its gain and the volume
      applied, and for each failure, the song and the reason.

## Android Surface Delta

None. The manifest and `gradle/libs.versions.toml` are untouched, and nothing needs an API above 30.

## User-Facing Text

The texts are in the table of spec `002` (Article XIV). This feature brings these:

| Resource name | Shown when |
| :-- | :-- |
| `player_empty` | Spoken: the player with no song chosen (REQ-6) |
| `play_song_failed` | Failure: a song's file was missing or damaged (REQ-5) |

## Data Model Changes

None.

## Acceptance Criteria

- [x] **AC-1**: Given "Dark Lighthouse" playing, when next is tapped, then "Pier 3" sounds clearly
      quieter and the log shows -10.5 dB; when it is tapped again, then "Southeaster" sounds as loud
      as "Dark Lighthouse".
- [x] **AC-2**: `bin/test` passes a test that reads `r128.opus` (003) and turns its track gain, -10.5 dB,
      into a volume of about 0.30 of the original; no gain, and a gain of +2 dB, both give 1.
- [x] **AC-3 (failure)**: Given "Southeaster" playing, when next is tapped, then one notice says that a
      song could not be played, "Last Ferry" sounds, and the log names the two songs skipped with
      their reasons.
- [x] **AC-4 (failure)**: Given "Blue Bicycle" playing from its album, when it ends, then the notice
      appears, playback stops and the app does not crash.
- [x] **AC-5 (failure)**: Given "Southeaster" playing with the phone locked, when it ends, then "Last
      Ferry" starts by itself.
- [ ] **AC-6**: Given the app just installed, when it opens, then there is no mini player, Player
      shows its skeleton, and its buttons and the widget's are dimmed and do nothing. When a song is
      tapped, its data takes the place of the shapes and nothing else on Player moves.
- [x] **AC-7**: Given a paused song, when the app is swiped away and opened again, then that song is
      there, paused, and nothing sounds (spec `018`). Changed on 2026-12-25.
- [x] **AC-8 (failure)**: Given a song playing, when a call comes in, then it pauses.
      *Seen on the emulator with Android 11, 2026-12-30.*
- [x] **AC-10**: Given a song paused with Library on screen, when one minute passes, then the mini
      player goes away and Player still shows the song; when play is tapped there, then the mini
      player is back in Library. The same holds if the phone was locked during that minute.
- [x] **AC-11**: Given a song playing in Player, when the position bar is tapped or dragged and
      released, then the song goes on from that point; given it paused, then it moves and stays
      paused. The same works on Blaster's lock screen, where swiping up still unlocks.
- [x] **AC-9**: `bin/build`, `bin/test` and `bin/lint` exit 0, and the merged release manifest gains no
      permission.

## Out of Scope

- **Playing the files in the user's folders.** 007 connects them, when the screens can name them. What the
  user already decided for that moment, such as pausing when the SD card is taken out, is in its
  entry of the roadmap.
- **The gains 004 measures.** 004 is built later, and brings them to the player.
- **What the widget does with nothing playing.** The user wants it to look in the history to know what
  to play. That needs a history that survives closing the app, which no spec has yet.
- **Remembering the song, queue and position between runs.** Added later by spec `018`.
- **Levelling by album.** The user chose the track gain, for albums too. Spec `020` changed this on 2026-12-25 for
  albums played in order.
- **Softening the jump between songs with and without a gain.** The user chose the original level for
  songs with no gain, so one with a gain may sound much quieter beside it.
- **When the queue ends.** The choices of 002's REQ-30. Spec `034` says what each one does.

## Bugs found

- **BUG-1** — **Previous cannot get past a song that fails (REQ-5).** The skip always goes on to the next song, so previous over a
  bad song comes back to where it started. Moved from `docs/pending.md` on 2026-12-26; not seen again in the pass of
  2026-12-25, which did not try it. **Fixed on 2026-12-27** by spec `026`, REQ-18, and seen on the phone.
