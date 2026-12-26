# Pendings

What the full pass of 2026-12-25 over the debug build (Soundwave) could not check. It started from a clean
install, one spec at a time, in the order they were built, driven over `adb`. It will be merged with
`docs/pending.md`. The bugs found are in the `spec.md` of their feature, under "Bugs found".

Not done anywhere in this pass, by the user's decision: taking the SD card out or unmounting it, restarting the
phone, and changing files outside `Music` on the SD card.

## 001 Skeleton and playback

- [ ] AC-6: only the update in place was seen; the build image was not rebuilt from scratch.
- [ ] AC-7: needs the phone unplugged.
- [ ] AC-12: needs a phone call.
- [ ] AC-13: needs headphones.
- [ ] REQ-11: another app starting to play; no other app was used.
- The bundled clip no longer exists since 007: the criteria that name it were checked with a real song.

## 003 Opus tag reader

- [ ] AC-10: the header gain is judged by ear, with two temporary builds.

## 002 Navigable interface

- [ ] AC-3: comparing each screen with the mockup, which was being changed that day. Every screen was opened and no
      control sat behind the system bars.
- [ ] AC-11: unlocking by pattern and by fingerprint. Swiping on Blaster's lock screen was seen to lead to the
      phone's own unlock.
- [ ] AC-12: needs a phone call.
- [ ] AC-15: only the widget is left. The app was seen in the light and dark themes on 2026-12-25.
- AC-5 names made-up music that 007 deleted, so it can no longer be checked as written.

## 005 Library folders

- [ ] AC-3: the restart. Closing and opening the app was seen.
- [ ] AC-6: needs the SD card out.
- [ ] AC-7 and AC-12: clearing the access from Android's settings.
- [ ] AC-8: renaming with Android's Files app. Renaming with `bin/adb shell mv`, and back, was seen.

## 006 Library scan

- [ ] AC-6: needs the SD card out.
- [ ] AC-12: whether a cut is heard. The song advanced in real time while the scan ran and the lists were scrolled.

## 011 Widget

Skipped at the user's request: the widget works badly. See "Bugs found" in its spec.

- [ ] AC-1, AC-2 (needs a restart) and AC-3.
- [ ] 002: AC-8 (the widget's cover), AC-13 and AC-14; and that the widget stays dark (AC-15).

## 007 Library views

- [ ] AC-6: whether the scroll is smooth to the eye, on a release build. On Soundwave, which is a debug build, half the
      frames of Tracks took more than 12 to 17 ms. The list scrolled from the start to its middle, and a song there
      sounded in under a second.
- [ ] AC-7 and AC-8: need the SD card out.

## 014 M4A support

- [ ] AC-5: with M4A files really downloaded from YouTube. Files made with `ffmpeg` (AAC, and a fragmented one) were
      scanned, and the AAC one plays, seeks and shares a queue with Opus, MP3 and FLAC.

## 017 Crossfade

- [ ] AC-2: by ear, that the first song fades out; and the widget. Seen: both sounded for 8 s, and the app and the
      notification showed the second.
- [ ] AC-8: a call during a crossfade. Pausing and going on was seen.
- [ ] AC-4 and AC-7: need a restart. Turning the crossfade off and on kept its 8 s.
- [ ] AC-10: needs the SD card out.

## 008 Playlists

- [ ] AC-9: needs the SD card out.

## 009 Radio

- [ ] AC-7: needs the SD card out.

## 010 Player

- [ ] AC-6: the widget's buttons. On a fresh install there was no mini player, but the skeleton of Player cannot be
      reached: Player is no longer a section, and Now playing opens only from a song. The criterion needs an update.
- [ ] AC-8: a call.

## 015 Favorites

- [ ] AC-6: the restart. Closing from recents was seen.
- [ ] AC-7: needs the SD card out.

## 018 External controls

- [ ] AC-1, AC-3 and AC-5: the watch, its buttons and Xiaomi's app.
- [ ] AC-2: with the watch connected. The line was not in the log, but nobody saw that the watch was asking.
- [ ] AC-6: the widget. In the app the song was there, paused, at its position.
- [ ] AC-7: the restart. After its process ended and it was opened, a shuffled album kept its order.
- [ ] AC-8: needs the SD card out.
- [ ] Not a criterion: press next and pause on real headphones, wired and Bluetooth, with the phone locked and its
      screen off. `input keyevent MEDIA_NEXT` made Android end the app three times on 2026-12-26 ("Input dispatching
      timed out", `LockScreenActivity` "does not have a focused window"). It is probably an effect of `adb`: Android
      hands an injected key to the window in front even with the screen off, and a real one goes to the media session.
- AC-4 is not here: it was tried and fails. See "Bugs found" in its spec.

## 019 Home screen

- [ ] AC-7: needs the SD card out.
- [ ] AC-11: the restart. Closing from recents and ending the process were seen.

## 016 Mixes

- [ ] AC-4: needs the SD card out.
- [ ] AC-11: whether it scrolls smoothly to the eye, on a release build. On Soundwave the rows came with the opening
      and the mixes about 2 seconds later; 1 of every 5 frames was late.
