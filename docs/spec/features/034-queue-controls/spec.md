---
title: Queue Controls
spec_version: 0.2.0
created_at: 2026-12-28
last_updated: 2026-12-28
status: Approved
---

# SPEC: Queue Controls (`spec.md`)

## Context & Goal

Several controls of the queue were drawn with the interface (spec `002`) and left for later. They look as if they work and do nothing:

- In the menu "When the queue ends", Continue with the album, Random album and Repeat the queue can be chosen, and the music stops
  all the same. Only Similar songs acts (spec `009`).
- Shuffle on Now playing is dimmed for a queue that is not an album or a playlist. There is no way to shuffle the whole library, and an
  artist or a genre started with Shuffle cannot be put back in order.
- In the queue, a song can be dragged but the order heard does not change, and tapping a song does nothing.

Once this ships, one tap in Tracks plays the whole library shuffled, the queue can be shuffled, reordered and moved through whatever it was
made from, and the music goes on after the last song as the user chose.

It completes "shuffle … and a choice of what happens when the queue ends", in the "Scope" of `docs/discovery.md`, and stage 2 of
`docs/roadmap.md`. The scope is not widened.

## Requirements

What the screens show is in spec `002`: REQ-5 (the button in Tracks), REQ-14 (next), REQ-15 (the queue), REQ-29 (shuffle) and REQ-30 (the
menu), as Article XIV asks. This spec says how they behave. All that is marked as decided was decided by the user on 2026-12-28.

### Functional Requirements

**Shuffle**

- [x] **REQ-1 (The whole library)**: The shuffle button of Tracks must replace the queue with every available song of the library, in a random
      order that starts with a random song. Turning shuffle off on Now playing must leave the songs in the order Tracks had. Decided.
- [x] **REQ-2 (Any queue but a radio)**: Shuffle on Now playing must work for any queue of two songs or more, whatever it was made from: an
      artist, a genre, Tracks, History or a mix, as it does for an album or a playlist. During a radio it stays dimmed (`009`). Decided.

**When the queue ends**

- [x] **REQ-3 (Continue with the album)**: After the last song, the whole album of that song must sound, from its first available song and in
      order, also when some of it was already heard. The music must stop at its end. Decided. With a last song that has no album, the music
      must stop.
- [x] **REQ-4 (Random album)**: After the last song, an available album chosen at random must sound whole, in order, and after it the radio of
      that album (`009`, REQ-2), which goes on while there are similar songs. Decided. The album must not be that of the last song unless
      there is no other. The radio must not bring back the album's own songs, which are in the queue already.
- [x] **REQ-5 (Repeat the queue)**: After the last song, the queue must sound again from its first one, in the same order, again and again.
      Decided. When it is chosen during a radio, the radio must stop adding songs, and what is repeated is the queue as it is then, with the
      songs already heard in it.
- [x] **REQ-6 (Seen in advance)**: While the last song sounds, the queue must already list what will follow it, and next must go to it. What
      follows must join as any next song does, with the crossfade too (`017`, REQ-11).
- [x] **REQ-7 (A change of mind)**: Choosing another entry before the last song ends must take away what the one before had brought. A song
      the user adds to the queue then must sound before what the choice brought.
- [ ] **REQ-8 (For that queue only)**: The choice must belong to the queue: anything else the user plays starts with Stop. Decided. It must be
      kept with the last queue (`018`, REQ-3) when the app is closed or the phone restarted.
- [x] **REQ-9 (Done once)**: Once the album of REQ-3 starts, the menu must show Stop. Once the radio of REQ-4 starts, it must show Similar
      songs, as for any radio (`009`, REQ-7). Repeat the queue stays chosen.

**The queue**

- [x] **REQ-12 (A long queue in parts)**: A queue longer than what the phone can start within 0.75 seconds must start with the part around
      the chosen song, and get the rest while it sounds, without cutting it. The size of the part must come from what that phone took the
      last times, kept in its database. Decided on 2026-12-28.
- [x] **REQ-10 (Reorder)**: Dropping a song in another place must change the order in which the songs sound, without cutting the one that
      sounds. With shuffle on it must change only the shuffled order: turning shuffle off leaves the songs as they were before it. Decided.
- [x] **REQ-11 (Jump)**: Tapping a song that follows must start it at once from its beginning, and leave the user in the queue. The songs
      jumped over stay behind it, and previous goes back through them. A greyed song must do nothing. Decided.
      *Seen on the emulator with Android 11, 2026-12-30.*

### Non-Functional & Operational Requirements

- [x] **NFR-1 (Fast)**: With the user's library of 5,941 songs, shuffling it all must sound within one second of the tap. Seen on
      2026-12-28: 0.75 s, and about 1.1 s the first time after opening the app, which the user accepted.
- [ ] **NFR-2 (App closed)**: What REQ-3 to REQ-5 say must happen too with the app closed from recents and the phone locked.
- [x] **NFR-3 (Available only)**: What the menu brings must be chosen among the songs that can be played at that moment. With none, the music
      must stop.
- [x] **NFR-4 (No endless loop)**: Repeating a queue whose songs all fail must stop, with the notice of `010`, and not go round without a sound.
- [x] **NFR-5 (Upgrade)**: Installing this over the previous version must keep Favorites, the playlists, what was heard and the last queue,
      which starts with Stop.

## Android Surface Delta

None.

## User-Facing Text

No new text. The button of Tracks is spoken as `action_shuffle` (`Shuffle`, `Aleatorio`), the entries of the menu exist (`after_…`), the
handle uses `playlist_move_song`, and songs that fail use the notices of `010`.

## Data Model Changes

| Entity | Change | Nullable / default | Survives an upgrade? |
| :-- | :-- | :-- | :-- |
| `queue_state`, in `PlaylistDatabase` | The choice of "When the queue ends" for the last queue | Not null, Stop | Yes. The database goes from version 5 to 6, with its migration and its test (Article VIII) |
| `load_speed`, in `PlaylistDatabase` | How many songs the last load had and the milliseconds it took | One row, or none | Yes, version 7. Left out of Android's backup: it is of that phone |

## Acceptance Criteria

- [x] **AC-1**: Given Tracks, when its shuffle button is tapped, then a song sounds within a second, the mini player shows it, the screen stays,
      and the queue lists songs from all over the library. When shuffle is turned off on Now playing, then the songs that follow are those
      that come after it in Tracks.
- [x] **AC-2**: Given a queue from an artist's Shuffle, from a genre, from History and from a mix, then shuffle on Now playing can be turned on
      and off. Given a radio, it is dimmed.
- [x] **AC-3**: Given a playlist whose last song is the third of an album of five, and Continue with the album chosen, when that song starts,
      then the queue lists the five songs of the album; when it ends, they sound from the first, the menu shows Stop, and the music stops
      after the fifth.
- [x] **AC-4**: Given Random album chosen, when the queue ends, then another album sounds whole and in order; when the album ends, then similar
      songs go on, none of them of that album, and the menu shows Similar songs.
- [x] **AC-5**: Given a radio, when Repeat the queue is chosen, then no more songs are added, and after the last one the first song of the queue
      sounds again.
- [x] **AC-6**: Given the last song playing and Random album chosen, when Stop is chosen, then the queue lists nothing more and the music stops
      after that song. Given the same, when a song is added to the queue instead, then it sounds before the album.
- [x] **AC-7**: Given Repeat the queue chosen, when the app's process is ended and the app is opened, then it is still chosen; when an album is
      played, then the menu shows Stop.
- [x] **AC-8**: Given an album playing, when the song at the end of the queue is dragged to the first place under "Up next", then the music does
      not cut and that song sounds next. Given the same with shuffle on, when shuffle is then turned off, then the album is in its order.
- [x] **AC-9**: Given a queue of ten songs, when the sixth is tapped, then it sounds from its beginning, the queue stays on screen, and previous
      goes to the fifth.
- [x] **AC-10 (failure)**: Given a queue in `music dev` whose files were all deleted, and Repeat the queue chosen, when it is played, then the
      notice shows once and the music stops.
- [x] **AC-11 (failure)**: Given a last song with no album and Continue with the album chosen, when it ends, then the music stops and the app
      goes on as normal.
- [x] **AC-12**: `bin/test` passes tests, on the simulated player of `026`, of what follows the last song with each choice, a change of choice on
      the last song, a queue where everything fails, the reorder with shuffle on and off, and the migration from version 5 with its last queue.
- [x] **AC-13**: `bin/build`, `bin/test` and `bin/lint` exit 0.

## Bugs found

- **BUG-1** — **A very long queue can leave the app not responding.** With a shuffled queue of some 900 songs of two
  seconds each, still loading in parts, Android showed "Soundwave isn't responding": the main thread was handing the
  whole queue to the system's media session. Seen once, on 2026-12-30, on the emulator with Android 11 under load, during
  spec `048`; not seen on the phone. Open.
  - Not reproduced on 2026-12-31: on the emulator with Android 11, on a host with a load of about 50, a library of 902 songs
    of five seconds was shuffled from Tracks six times, with "next" after each. Each queue was complete in 2.8 to 5.6 s,
    with no "isn't responding"; the longest the main thread stopped was 92 frames, about 1.5 s. The system takes 5 s to
    call an app stuck. No cause was shown, so nothing was changed.

## Out of Scope

- **A shuffle button in a genre's Tracks tab.** The options of the genre have Shuffle already (`033`).
- **Repeating one song.** Nobody asked for it, and spec `002` leaves it out.
- **A new random order in each round of Repeat the queue.** The user asked for the queue to be repeated.
- **Taking a song out of the queue.** Not asked for then; spec `044` adds it.
- **An album the menu brings treated as one played on its own.** It joins the queue, so it follows what `017`, REQ-6, and `020`, REQ-6, say of
  songs of another album: they crossfade, if the crossfade is on, and each keeps its track gain.
