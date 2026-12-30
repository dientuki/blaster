---
title: Queue Editing
spec_version: 0.1.0
created_at: 2026-12-30
last_updated: 2026-12-30
status: Draft
---

# SPEC: Queue Editing (`spec.md`)

## Context & Goal

The queue (`034`) can be reordered and jumped through, but not shortened. A song the user does not want has to be skipped when its turn comes, and one added by mistake stays
there. The queue does not say how many songs it has nor how long they last, and one put together by hand is lost as soon as something else is played.

Once this ships, the user takes songs out of the queue, sees how much music is left and at what time it ends, empties what follows, and keeps a good queue as a playlist.

It came from comparing Blaster with four other players on the user's phone on 2026-12-30: Nori takes songs out and shows the total; Musicolet shows the total, too; VLC shows the time the
queue ends and saves it as a playlist. `034` left "Taking a song out of the queue" out because nobody had asked for it. Now the user has, and with this the "Scope" of `docs/discovery.md` is widened: it
gains "Editing the queue, and saving it as a playlist".

## Requirements

What the screens show belongs in spec `002`, REQ-15, and in the mockup, as Article XIV asks. Both are changed when the questions below are answered, before this is approved. "What follows" is every
song after the current one, in the order they will sound.

### Functional Requirements

**Taking out**

- [ ] **REQ-1 (Take a song out)**: The user must be able to take any song that follows out of the queue, a greyed one included, without cutting what sounds. The music files, the playlists and Favorites
      must not change. [NEEDS CLARIFICATION: how is it taken out: by swiping the row, with an X on each row, or from an options sheet? The row already has the heart, the length and the handle. Proposed: swiping.]
- [ ] **REQ-2 (Undo)**: After taking a song out, a notice must offer to undo it, which puts it back where it was. [NEEDS CLARIFICATION: is undo wanted, for one song and for REQ-4? Proposed: yes, for both.]
- [ ] **REQ-3 (Shuffle)**: A song taken out with shuffle on must be out of the queue also when shuffle is turned off.
- [ ] **REQ-4 (Clear)**: The user must be able to empty the queue at once. [NEEDS CLARIFICATION: does it take out only what follows, so that the current song ends and the music stops there, or everything,
      stopping the music? Proposed: only what follows.]
- [ ] **REQ-5 (What is brought at the end)**: Songs brought by "When the queue ends" (`034`) or by a radio (`009`) can be taken out as any other. A radio must not bring back, in that queue, a song the user took out.
      [NEEDS CLARIFICATION: when the queue is cleared during a radio, or with a choice made in "When the queue ends", does the music stop after the current song, or does the radio or the choice bring more? Proposed: it stops, and
      the choice goes back to Stop.]

**How much is left**

- [ ] **REQ-6 (Total)**: The queue must show how many songs it has and how long they last together. [NEEDS CLARIFICATION: do both count the whole queue, or only what is left from the current song on? Proposed: what is left,
      which is what the screen lists.]
- [ ] **REQ-7 (Time it ends)**: It must show the time of day at which the music will end if nothing is changed, and keep it right when the music is paused, a song is skipped or the queue changes. It must follow the phone's 12
      or 24-hour format.
- [ ] **REQ-8 (When no time can be told)**: With a radio, Repeat the queue or Random album, which go on by themselves, no end time must be shown. A song that cannot be played, or whose length is not known, must add nothing to the length. With the sleep
      timer running (`041`), [NEEDS CLARIFICATION: is the time shown that of the timer, when it comes first, or still that of the queue? Proposed: still that of the queue, since the timer shows its own].

**Keeping it**

- [ ] **REQ-9 (Save as a playlist)**: The user must be able to save the queue as a new playlist, with a name that follows `008`, REQ-2, and the songs in the order in which they sound. The queue must go on as it was, and later changes to one must not
      touch the other (`008`, REQ-13). [NEEDS CLARIFICATION: does it save the whole queue, with what was already heard, or only from the current song on? Proposed: the whole queue.]
- [ ] **REQ-10 (Once each)**: A song that is in the queue more than once must be saved once, at its first place, since a playlist holds each song once (`008`, REQ-5). Greyed songs must be saved too.

### Non-Functional & Operational Requirements

- [ ] **NFR-1 (No cut)**: None of this may cut, restart or change the level of what sounds, also while two songs cross (`017`).
- [ ] **NFR-2 (Kept)**: The queue as edited must be the one that comes back after closing the app or restarting the phone (`018`).
- [ ] **NFR-3 (A long queue)**: With the 5,941 songs of the user's library, the total must count all of them, also while the queue is still loading in parts (`034`, REQ-12), and taking a song out must show at once.
- [ ] **NFR-4 (Failure)**: If the playlist cannot be saved, a notice must say so, no half-made playlist may be left, and the queue must not change.

## Android Surface Delta

None.

## User-Facing Text

Names already taken and a failed save use `playlist_name_taken` and `playlist_save_failed`. The dialog of the name uses `playlist_name`, `playlist_create` and `playlist_cancel`. Final wording depends on the open questions.

| Resource name | English | Spanish | Shown when |
| :-- | :-- | :-- | :-- |
| `queue_total` | `%1$s · %2$s` | `%1$s · %2$s` | Under the title: the songs (`song_count`) and their length |
| `queue_ends_at` | `Ends at %s` | `Termina a las %s` | After the total, except in the cases of REQ-8 |
| `queue_remove_song` | `Remove %s from the queue` | `Quitar %s de la cola` | Spoken by TalkBack for the action of REQ-1 |
| `queue_song_removed` | `Removed from the queue.` | `Se quitó de la cola.` | Notice of REQ-2 |
| `queue_undo` | `Undo` | `Deshacer` | Button of that notice |
| `queue_clear` | `Clear queue` | `Vaciar la cola` | Action of REQ-4 |
| `queue_cleared` | `Queue cleared.` | `Se vació la cola.` | Notice after REQ-4 |
| `queue_save` | `Save as playlist` | `Guardar como lista` | Action of REQ-9, and title of its dialog |
| `queue_saved` | `%s saved.` | `%s guardada.` | Notice after saving |

## Data Model Changes

None expected. The last queue and the playlists are already kept in `PlaylistDatabase`. If the plan finds that remembering the songs of REQ-5 needs a column, it ships its migration (Article VIII).

## Acceptance Criteria

On the phone, everything is done on Soundwave (Article XV).

- [ ] **AC-1**: Given an album playing, when the second song under "Up next" is taken out, then the music does not cut, the total goes down by one song, and that song does not sound.
- [ ] **AC-2**: Given a song just taken out, when Undo is tapped, then it is back in its place.
- [ ] **AC-3**: Given an album shuffled, when a song is taken out and shuffle is turned off, then the album is in its order without that song.
- [ ] **AC-4**: Given a queue of ten songs, when it is cleared, then what `REQ-4` decides happens, and the album it came from is whole in Library.
- [ ] **AC-5**: Given a queue of three songs, then the time shown is now plus what is left of them; when the music is paused for a minute, then the time is one minute later.
- [ ] **AC-6**: Given a radio, or Repeat the queue chosen, then no end time is shown.
- [ ] **AC-7**: Given a reordered queue with a song in it twice, when it is saved as a playlist, then the playlist has the same order and that song once, and the queue goes on.
- [ ] **AC-8**: Given a queue with a song taken out, when the app's process is ended and the app opened, then the song is still out.
- [ ] **AC-9 (failure)**: Given the dialog to save the queue, when the name is that of another playlist, then the notice says so and nothing is saved.
- [ ] **AC-10 (failure)**: Given a queue whose files in `music dev` were deleted, when a greyed song is taken out, then it goes away and the rest stay.
- [ ] **AC-11**: `bin/test` passes tests, on the simulated player of `026`, of taking out with shuffle on and off, taking out during a crossfade, clearing during a radio, the length with songs of unknown length, and a save that fails.
- [ ] **AC-12**: `bin/build`, `bin/test` and `bin/lint` exit 0.

## Out of Scope

- **Several queues.** Musicolet has up to 20. One queue is what every screen, the widget and the lock screen show, and saving it as a playlist covers keeping it.
- **Searching in the queue.** Not asked for.
- **Adding the queue to a playlist that exists.** Only a new one is made here. It can be asked for later.
- **Taking out the song that sounds.** Next already leaves it behind.
- **The audio output.** It is spec `045`.
