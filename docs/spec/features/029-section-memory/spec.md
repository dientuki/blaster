---
title: Section Memory and Playing in Place
spec_version: 0.4.0
created_at: 2026-12-26
last_updated: 2026-12-26
status: Approved
---

# SPEC: Section Memory and Playing in Place (`spec.md`)

## Context & Goal

Every button of the bottom bar opens the first screen of its section. A user who is in Library, in an album of
an artist, and goes to Settings for a moment finds the Artists tab on returning, and has to look for the artist
and the album again. Playlists loses the open playlist in the same way.

Once this ships, Library and Playlists remember where the user was: their button returns to that screen, as it
was left. For that, each section gets a path of its own, and back goes up that path instead of through
every screen visited, in the order of the visits.

Starting music moves the user too: Play, shuffle, a song tapped, a mix and a radio all open Now playing, so whoever
only wanted to hear an album has to go back to where they were. Once this ships, they play and nothing else: the
screen stays, and the mini player, already there, leads to Now playing.

With the music paused, the mini player stays for a minute and then goes. Once this ships, the user can also take it
away at once, by swiping it to a side as a notification is dismissed.

It adds nothing to the "Scope" of `docs/discovery.md`: it changes how the views already there are reached. The
user asked for it on 2026-12-26, and took the decisions below that day.

The interface is in spec `002` (Article XIV): REQ-65 and REQ-66, which are new, and what changed for
this in REQ-1, REQ-3, REQ-4 and REQ-12. Specs `009`, `016` and `019` were corrected where they said that Now playing opens.
The mockup does not change, since no drawn screen does.

## Requirements

### Functional Requirements

- [x] **REQ-1 (Interface)**: The bottom bar, the highlighted section, the place that Library and Playlists keep,
      and back must work as spec `002` says (REQ-1, REQ-3 and REQ-65).
- [x] **REQ-2 (What the place is)**: It must be the open screen, every screen above it up to the first of the
      section, and the tab and scroll position of each. In Library that takes in its tabs, an artist, a genre
      with its tab, an album, and the information of a song or an album; in Playlists, Favorites, a playlist, and
      what is opened from them.
- [x] **REQ-3 (Every way out)**: The place must be kept however the user leaves the section: by another button of
      the bar or by the mini player.
- [ ] **REQ-4 (How long)**: The place must last while the app is open: through another app, the phone's home
      button, a locked phone and a turned screen. Leaving with the back gesture on Home must keep it too: the app
      opens on Home again, and Library and Playlists return to their places. Only closing the app from recents must
      forget it: the app opens on Home, with every section on its first screen. Decided by the user on 2026-12-26.
- [x] **REQ-5 (Playing stays in place)**: Whatever starts music must leave the user on the screen they are in, at the
      same scroll position, as spec `002` says (REQ-66). What sounds, the queue and shuffle must be the same as
      today. Decided by the user on 2026-12-26.
- [x] **REQ-6 (Swiping the mini player away)**: With playback paused or stopped, swiping the mini player to either side
      must take it away, as spec `002` says (REQ-4). It must have the same effect as the minute without playing: the
      song, its position and the queue stay, and the mini player comes back in the same cases. A swipe let go too soon
      must leave it in its place. While music plays, the swipe must do nothing. Decided by the user on 2026-12-26.

### Non-Functional & Operational Requirements

- [x] **NFR-1 (Something is gone)**: If a remembered screen shows something no longer in the library, such as an album
      whose folder the user removed, the section must open on the nearest screen above it that still exists. It
      must never open empty or on an error.
- [ ] **NFR-2 (Missing music)**: An album or artist greyed because its SD card is out (`002`, REQ-43) is still there: its
      screen must stay the place.
- [x] **NFR-3 (Scans)**: A scan that changes the library while the user is in another section must not lose the
      place.
- [x] **NFR-4 (Ended by Android)**: If Android ends the app in the background to free memory, opening it again
      from recents must bring back the places, also after leaving with back on Home.
- [ ] **NFR-5 (Quick)**: Returning to a section must be as quick as going back to a screen is today, with the
      user's 5,941 songs.

## Android Surface Delta

None.

## User-Facing Text

None. No new text, and no failure reaches the user: a screen that is gone gives way to the one above it (NFR-1).

## Data Model Changes

None. The place is not kept once the app is closed.

## Acceptance Criteria

- [x] **AC-1**: Given Library in an album opened from an artist, when the user goes to Settings and taps Library,
      then that album is shown, scrolled as it was; the same after going to Home, to Playlists and to Now playing.
- [x] **AC-2**: Given AC-1, when the user goes back three times, then the artist, Artists at its scroll position, and
      Home appear, in that order, and never Settings.
- [x] **AC-3**: Given a playlist open and scrolled, when the user goes to Library and taps Playlists, then the playlist is
      at the same place; the same with Favorites.
- [x] **AC-4**: Given Library on Albums, scrolled down, when the user goes to Home and taps Library, then Albums is
      shown at the same place.
- [x] **AC-5**: Given an album open in Library, when the user taps Library, then nothing changes; the same with Home,
      Playlists and Settings, each with one of its inner screens open.
- [x] **AC-6**: Given an artist open in Library, when the user opens an album from Home, then Home stays
      highlighted; when Library is tapped, then the artist is shown, not that album. The same with Go to album from
      a playlist, where Playlists stays highlighted.
- [x] **AC-7**: Given an artist open in Library, when the user chooses Go to album in Now playing, then no button is
      highlighted and back returns to Now playing; when Library is tapped instead, then the artist is shown.
- [x] **AC-8**: Given Folders open in Settings, when the user goes to Library and taps Settings, then the first
      screen of Settings is shown.
- [x] **AC-9**: Given an album open in Library, when the phone is locked and unlocked, and when another app is used
      for a while, then the album is still there; when Blaster is closed from recents and opened, then it shows Home,
      and Library opens on Artists.
      *Seen on the emulator with Android 11, 2026-12-30.*
- [x] **AC-10**: Given a playlist open and scrolled, when the user taps Home, leaves the app with the back gesture, opens
      it again and taps Playlists, then the app shows Home first and then that playlist, at the same place.
- [x] **AC-11 (failure)**: Given an album open in Library, reached from an artist whose only music is in one folder, when
      that folder is removed from the list in Folders and Library is tapped, then Artists is shown, with no empty
      screen, and the app does not close.
- [x] **AC-12 (failure)**: Given an album of the SD card open in Library, when the user goes to Home, the card is
      taken out and Library is tapped, then the album is shown, greyed.
      *Seen on the emulator with Android 11, 2026-12-30.*
- [x] **AC-13**: Given an album, a playlist and Favorites, when Play is tapped, and then shuffle, then music sounds, the
      mini player shows the song and the screen stays; when the mini player is tapped, then Now playing opens, and back
      returns to that screen.
- [x] **AC-14**: Given Tracks scrolled down, when a song is tapped, then it plays and the list does not move; the same
      with a song of an album, of a playlist, of History and of Recently played, with a mix, with Play and Shuffle in the
      sheet of an artist, and with a radio.
- [x] **AC-15 (failure)**: Given an album whose first song is damaged, when Play is tapped, then the notice of
      `002`, REQ-41 shows over the album, the next song plays and the screen stays.
- [x] **AC-16**: `bin/build`, `bin/test` and `bin/lint` exit 0, with tests of the path of each section, of back from
      each kind of screen, of tapping the section in place, and of a screen that is gone.
- [x] **AC-17**: Given a song paused halfway, when the mini player is swiped to the left, then it goes and the screen takes
      its space; when play is tapped in the widget, then that song goes on from where it was and the mini player is
      back, whole. The same swiping to the right.
      *Seen on the emulator with Android 11, 2026-12-30.*
- [x] **AC-18 (failure)**: Given music playing, when the mini player is swiped, then it does not move and the music goes on;
      given it paused, when the swipe is short, then the mini player returns to its place, and its buttons and
      a tap on it work as before.

## Out of Scope

- **Remembering the place in Home and Settings.** The user asked for Library and Playlists; the other two open on their
  first screen, as today.
- **Keeping the place after the app is closed from recents**, or the phone restarted. Left out by the user on 2026-12-26.
- **Returning to the first screen by tapping the section again.** By the user's decision, the button of the
  section in place does nothing; back is the way up.
- **A setting to open Now playing when music starts.** Nobody has asked for it.
- **A search left open.** It closes when the user leaves Library by the bottom bar (`022`, REQ-11): the place is kept
  without it.
- **Swiping the mini player to change song, or while music plays.** By the user's decision, the swipe only takes it away,
  and only when paused.
- **Another way to Now playing with the mini player gone.** It is as after the minute: it comes back when something plays.
- **Open sheets, menus and dialogs.** They close when the user leaves the screen, as today.
