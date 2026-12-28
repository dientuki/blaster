---
title: Battery Saver
spec_version: 0.1.0
created_at: 2026-12-27
last_updated: 2026-12-27
status: Approved
---

# SPEC: Battery Saver (`spec.md`)

## Context & Goal

Blaster has effects that are there only to look good, and they go on the same when the phone is short of battery. The
visualizer costs the most by far: while it is in sight, the sound is analysed and the bars are drawn about 60 times per
second. Once this ships, turning on Android's battery saver, by hand or by the phone itself at the level the user chose
there, turns off the effects that move, and the music goes on the same.

The code was reviewed for what else could go. This is what was found, by reading it; nothing was measured:

| Effect | What it costs | With the battery saver on |
| :-- | :-- | :-- |
| Visualizer (`028`) | About 60 analyses and 60 drawings per second while in sight | Off |
| Title that moves in the widget (`011`) | An animation with no end while the home screen is in sight, with Blaster closed too | Off |
| Cover fade (`025`) | A redraw per frame for 400 ms per change of song, or as long as the crossfade | Off |
| Crossfade (`017`) | Two songs decoded at once for some seconds per song | Stays: it changes what is heard |
| Halo and background colours | Made once per song, then still | Stays: almost nothing to save |

The second part is a small one: the options of an album offer no Shuffle, though those of an artist do. It was noticed
in the Random row of Home, but the sheet is the same one everywhere, so it changes everywhere.

The battery saver is not in the "Scope" of `docs/discovery.md`: approving this spec widens it.

## Requirements

What the screens show is in spec `002`, REQ-69 (battery saver) and REQ-53 (album options), as Article XIV asks. This
spec says how they behave.

### Functional Requirements

**Battery saver**

- [x] **REQ-1 (When)**: The effects of 002, REQ-69 must be off while Android's battery saver is on, whoever turned it
      on, and only then. The battery level alone changes nothing. *Spec `037` adds a choice in Settings, on at first, that lets
      the user keep the effects.*
- [x] **REQ-2 (At once)**: With Blaster open, turning the battery saver on or off must change the visualizer without
      leaving the screen or changing song, and apply to the next change of cover. A fade under way may finish. *Since
      spec `037` the bars fall and rise instead of vanishing and appearing.*
- [x] **REQ-3 (Widget)**: While music plays, the widget's title must stop or move again as the battery saver changes.
      With Blaster's process ended, Android does not tell it of the change: the title follows at the widget's next update.

**Album options**

- [x] **REQ-4 (Shuffle)**: Shuffle in an album's options must do what the shuffle button of the album's screen does,
      with its available songs.

### Non-Functional & Operational Requirements

- [x] **NFR-1 (No analysis)**: While the battery saver is on, the sound must not be analysed for the visualizer, not only
      left undrawn.
- [x] **NFR-2 (The music does not notice)**: Turning the battery saver on or off must not stop, cut or change what sounds.

## Android Surface Delta

None. Reading the state of the battery saver needs no permission and works on Android 11.

## User-Facing Text

No new text. Shuffle uses `action_shuffle` (`Shuffle`, `Aleatorio`), which exists. Nothing tells the user that the
effects are off: they turned the battery saver on, or let the phone do it.

## Data Model Changes

None.

## Acceptance Criteria

The battery saver is a setting of the phone, which Article XV does not let an agent change. AC-1 to AC-6 are seen on the
emulator with Android 11 that spec `031` brings; on the phone, the user turns it on and off.

- [x] **AC-1**: Given a song playing on Now playing, when the user turns the battery saver on, then the bars go away,
      nothing else on the screen moves from its place and the music does not cut; when it is turned off, they come back by
      themselves.
- [x] **AC-2**: Given the battery saver on and a song playing, when Tracks and Blaster's lock screen are looked at, then
      neither has bars, and `bin/logcat` shows that the sound is not analysed.
- [x] **AC-3**: Given the battery saver on and two songs with different covers, when next is tapped, then the cover, the
      halo and the background change at once on Now playing, and the cover in the mini player.
- [x] **AC-4**: Given the widget with a title that does not fit and music playing, when the battery saver is turned on,
      then the title stays still, cut at its end; when it is turned off, it moves again.
- [x] **AC-5 (failure)**: Given the battery saver turned on after Blaster's process ended, when music is started from the
      widget, then it sounds and the title stays still.
- [x] **AC-6**: Given the battery saver on and the crossfade on, when a song ends, then the two songs still mix.
- [x] **AC-7**: Given an album in Random, in Recently added and in Albums, when its options are opened, then Shuffle is
      under Play, and tapping it plays the album shuffled. In the options opened from the album's screen it is not there.
- [x] **AC-8 (failure)**: Given an album with some songs unavailable, when Shuffle is chosen, then only the available
      ones play, with no notice of a failed song.
- [x] **AC-9**: `bin/test` passes a test where the visualizer is in sight and the battery saver is on: nothing is analysed
      and the sound comes out with the same bytes; with it off, the analysis starts.

## Out of Scope

- **Switches in Settings.** The phone's battery saver is the switch. (Added later by spec `037`.) Turning off the visualizer for good was left out by
  spec `028`.
- **A battery level of Blaster's own.** The phone already lets the user choose when its battery saver starts.
- **The crossfade, the halo and the background colours.** See the table above.
- **Titles that move inside the app.** Only a long title at the head of a screen does, and it stops by itself.
- **The options of a mix.** They stay as in 002, REQ-58.
- **Go to artist in an album's options.** 002, REQ-53 leaves it out, and the user did not ask for it.
