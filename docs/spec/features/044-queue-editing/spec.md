---
title: Queue Editing
spec_version: 0.2.0
created_at: 2026-12-30
last_updated: 2026-12-30
status: Approved
---

# SPEC: Queue Editing (`spec.md`)

## Context & Goal

The queue (`034`) can be reordered and jumped through, but not shortened. A song the user does not want has to be skipped when its turn comes, and one added by mistake stays
there. The queue does not say how many songs it has, how long they last nor what it was made from, and one put together by hand is lost as soon as something else is played.

Once this ships, the user swipes songs out of the queue, sees how much music is left and at what time it ends, empties what follows, and keeps a good queue as a playlist.

It came from comparing Blaster with four other players on the user's phone on 2026-12-30: Nori takes songs out and shows the total; Musicolet shows the total, too; VLC shows the time the
queue ends and saves it as a playlist. `034` left "Taking a song out of the queue" out because nobody had asked for it. Now the user has, and with this the "Scope" of `docs/discovery.md` is widened: it
gains "Editing the queue, and saving it as a playlist".

## Requirements

What the screens show is in spec `002`: REQ-15 (the queue, its title bar and the swipe) and REQ-85 (the options of the queue), as Article XIV asks, and in `docs/mockup/now-playing.html`. This spec says how they behave.
The user chose the design on 2026-12-30, on sketches that worked: the header and the swipe of the first of three, and the options in a bottom sheet headed by the name of the queue. An X on each song, and "Remove from queue" in the options of
each song with a card on top, were left out. "What follows" is every song after the current one, in the order they will sound.

### Functional Requirements

**Taking out**

- [ ] **REQ-1 (Take a song out)**: Swiping to the left a song that follows must take it out of the queue, a greyed one included, without cutting what sounds. The music files, the playlists and Favorites
      must not change. The current song cannot be taken out.
- [ ] **REQ-2 (Undo)**: After a song is taken out, and after REQ-4, a notice must offer to undo it for a few seconds. Undoing must put back what was taken out in its place, or right after the current song if the music has already
      passed that place. Only the last change can be undone, and the offer must go away when another queue starts.
- [ ] **REQ-3 (Shuffle)**: A song taken out with shuffle on must be out of the queue also when shuffle is turned off. Undoing must bring it back to both orders.
- [ ] **REQ-4 (Clear)**: "Clear queue" must take out everything that follows. The current song must go on, and the music must stop when it ends: a radio (`009`) must stop adding songs, and "When the queue ends" (`034`) must go back to Stop.
      Undoing must bring back the radio or the choice too. With nothing that follows, it must be dimmed.
- [ ] **REQ-5 (What is brought at the end)**: Songs brought by "When the queue ends" or by a radio must be taken out as any other. A radio must not bring back a song the user took out, for as long as that queue lasts, also after the
      app is closed.

**How much is left**

- [ ] **REQ-6 (Total)**: The queue must show how many songs are left and how long they last, both from the current song on. Of the current song, only what is left of it counts in the length. A song that cannot be played, or whose length is
      not known, must count as a song and add nothing to the length.
- [ ] **REQ-7 (Time it ends)**: It must show the time of day at which the music will end if nothing is changed, and keep it right while the music is paused, a song is skipped or the queue changes. It must follow the phone's 12
      or 24-hour format. It need not take off what songs overlap while they cross (`017`).
- [ ] **REQ-8 (When no time is shown)**: With a radio, Repeat the queue, Random album or Similar songs, which go on by themselves, "∞" must take the place of the end time. With more than 24 hours left there must be neither, since a time alone would mislead. The sleep timer (`041`) must not
      change the time shown: it is that of the queue, and the timer shows its own.

**What it was made from**

- [ ] **REQ-9 (Name)**: A queue must have the name of what it was made from: the album, the playlist, Favorites, the artist, the genre, the mix, Tracks or History; and a radio, that of its song, album, artist or genre, as "Pier 3 radio". When it is not known, as with a
      queue that starts by adding songs with nothing playing, it is "Queue".
- [ ] **REQ-10 (The name stays)**: Taking songs out, adding, moving, shuffling and clearing must not change the name, nor must a radio that stops adding songs. It must change only when another queue starts, or when the queue becomes a radio, after Similar songs or after Random album
      (`034`, REQ-4). Renaming or deleting the playlist later must not change it.

**Keeping it**

- [ ] **REQ-11 (Save as a playlist)**: The user must be able to save the whole queue, with what was already heard, as a new playlist, with a name that follows `008`, REQ-2, and the songs in the order in which they sound. The queue must go on as it was, and later
      changes to one must not touch the other (`008`, REQ-13).
- [ ] **REQ-12 (Once each)**: A song that is in the queue more than once must be saved once, at its first place, since a playlist holds each song once (`008`, REQ-5). Greyed songs must be saved too.

### Non-Functional & Operational Requirements

- [ ] **NFR-1 (No cut)**: None of this may cut, restart or change the level of what sounds, also while two songs cross (`017`).
- [x] **NFR-2 (Kept)**: The queue as edited, and its name, must be what comes back after closing the app or restarting the phone (`018`).
      *Seen on the emulator with Android 11, 2026-12-30.*
- [ ] **NFR-3 (A long queue)**: With the 5,941 songs of the user's library, the total must count all of them, also while the queue is still loading in parts (`034`, REQ-12), and taking a song out must show at once.
- [ ] **NFR-4 (Failure)**: If the playlist cannot be saved, a notice must say so, no half-made playlist may be left, and the queue must not change.
- [ ] **NFR-5 (Upgrade)**: Installing this over the previous version must keep Favorites, the playlists, what was heard and the last queue. That queue must have the name of its album or of its radio, and "Queue" if it was made from anything else.
- [ ] **NFR-6 (Without the gesture)**: Taking a song out must also be possible with TalkBack, as an action of its row.

## Android Surface Delta

None.

## User-Facing Text

The dialog of the name uses `playlist_name`, `playlist_create` and `playlist_cancel`; a name already taken, `playlist_name_taken`; and a failed save, `playlist_save_failed`. The number of songs is `song_count`, and a length under an hour, `sleep_minutes_short`.
The names of REQ-9 are those of the music, or `playlist_favorites`, `tab_tracks`, `settings_history`, `mix_…` and `queue_title`.

| Resource name | English | Spanish | Shown when |
| :-- | :-- | :-- | :-- |
| `queue_length_hours` | `%1$d h %2$d min` | `%1$d h %2$d min` | Length of REQ-6, of an hour or more |
| `queue_ends_at` | `Ends at %s` | `Termina a las %s` | After the total, except in the cases of REQ-8 |
| `queue_endless` | `∞` | `∞` | In place of the end time, when the music goes on by itself (REQ-8) |
| `queue_endless_spoken` | `Goes on without end` | `Sigue sin fin` | Spoken: that symbol |
| `queue_options` | `Queue options` | `Opciones de la cola` | Spoken: the button that opens the sheet |
| `queue_radio` | `%s radio` | `Radio de %s` | Name of a radio |
| `queue_remove` | `Remove` | `Quitar` | Behind a song being swiped |
| `queue_remove_song` | `Remove %s from the queue` | `Quitar %s de la cola` | Spoken: the action of NFR-6 |
| `queue_song_removed` | `Removed from the queue.` | `Se quitó de la cola.` | Notice of REQ-2 |
| `queue_undo` | `Undo` | `Deshacer` | Button of the notices of REQ-2 |
| `queue_clear` | `Clear queue` | `Vaciar la cola` | Option of REQ-4 |
| `queue_cleared` | `Queue cleared.` | `Se vació la cola.` | Notice after REQ-4 |
| `queue_save` | `Save as playlist` | `Guardar como lista` | Option of REQ-11, and title of its dialog |
| `queue_saved` | `%s saved.` | `%s guardada.` | Notice after saving |

## Data Model Changes

| Entity | Change | Nullable / default | Survives an upgrade? |
| :-- | :-- | :-- | :-- |
| The last queue, in `PlaylistDatabase` | What it was made from, with its name (REQ-9). Today it keeps it only for an album and a radio | Absent for a queue saved before this | Yes: the version goes up from the one it has then, with its migration and its test (Article VIII) |
| The last queue, in `PlaylistDatabase` | The songs taken out of a radio (REQ-5) | None at first | Yes, in the same migration |

## Acceptance Criteria

On the phone, everything is done on Soundwave (Article XV).

- [x] **AC-1**: Given an album playing, when the second song under "Up next" is swiped to the left, then the music does not cut, the total goes down by one song, and that song does not sound. When a song is swiped to the right, or let go before a third of
      the row, then it stays.
- [x] **AC-2**: Given a song just taken out, when Undo is tapped, then it is back in its place.
- [x] **AC-3**: Given an album shuffled, when a song is taken out and shuffle is turned off, then the album is in its order without that song.
- [x] **AC-4**: Given a queue of ten songs with Repeat the queue chosen, when it is cleared, then the current song goes on, nothing follows, the menu shows Stop, the music stops when the song ends, and the album it came from is whole in Library. When it is cleared and Undo is
      tapped, then the songs and Repeat the queue are back.
- [x] **AC-5**: Given a radio, when it is cleared, then no song is added. Given a radio with a song taken out, when it adds songs, also after the app's process is ended and the app opened, then that song is not among them.
- [x] **AC-6**: Given a queue of three songs, then the time shown is now plus what is left of them; when the music is paused for a minute, then the time is one minute later. With the phone in 12-hour format, it is shown in that format.
- [x] **AC-7**: Given a radio, Repeat the queue or Random album chosen, then "∞" is shown in place of the end time; given all of Tracks shuffled, then neither is. The number of songs and their length are shown in all of them.
- [x] **AC-8**: Given queues from an album, a playlist, an artist, a genre, a mix, Tracks, and the radio of a song, then the sheet of each is headed by its name; when songs are moved and taken out, and the app's process is ended and the app opened, then the name is the same
      and the songs are still out.
- [x] **AC-9**: Given a reordered queue with a song in it twice and its first songs already heard, when it is saved as a playlist, then the playlist has all of them in the same order and that song once, and the queue goes on.
- [x] **AC-10 (failure)**: Given the dialog to save the queue, when the name is that of another playlist, then the dialog says so, what was typed is kept and nothing is saved.
- [x] **AC-11 (failure)**: Given a queue whose files in `music dev` were deleted, when a greyed song is taken out, then it goes away and the rest stay.
- [x] **AC-12**: `bin/test` passes tests, on the simulated player of `026`, of taking out and undoing with shuffle on and off, taking out during a crossfade, clearing and undoing during a radio, a radio that does not bring back a song, the length with songs of unknown
      length, the cases with no end time, a save that fails, and the migration with its last queue.
- [x] **AC-13**: `bin/build`, `bin/test` and `bin/lint` exit 0.

## Out of Scope

- **Several queues.** Musicolet has up to 20. One queue is what every screen, the widget and the lock screen show, and saving it as a playlist covers keeping it.
- **Searching in the queue.** Not asked for.
- **Adding the queue to a playlist that exists.** Only a new one is made here. It can be asked for later.
- **Taking out the song that sounds.** Next already leaves it behind.
- **The options of a song in the queue.** They were in a sketch the user did not choose.
- **The name of the queue anywhere but in its options.** Now playing, the widget and the lock screens do not change.
- **The audio output.** It is spec `045`.
