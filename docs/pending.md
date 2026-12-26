# Pending

Work left open, as of 2026-12-25. Each feature's `tasks.md` holds the detail: remove a line here when
it is closed there.

## Checks on the phone

### 016 Mixes

The code is built, `bin/test`, `bin/lint` and `bin/build` pass, and it was installed on 2026-12-25. Nothing was
checked on the phone: the user chose to skip those checks for now. No older APK may be installed over it. AC-12 to
AC-15 are ticked.

- [ ] T011: the four of T002 after the upgrade, Home and the mixes with nothing heard yet (AC-3, AC-10, AC-11).
- [ ] T012: the genre and decade mixes, the same cards on coming back and turning, the sheet (AC-1, AC-5, AC-7,
      AC-8).
- [ ] T013: what counts as heard, and the renewal, also the next day (AC-2, AC-9).
- [ ] T014: the SD card ejected, and Home with no folders (AC-4, AC-6).
- [ ] T015: what was heard after a wiped library (NFR-1).
- [ ] T017: tick the criteria and close the feature.
- [ ] On repeat needs ten songs heard three times in thirty days, so days of use; its test stands for it.
- [ ] Not heard in a while cannot appear before 90 days of use; its test stands for it (REQ-12).

### 019 Home screen

The code is built and installed, `bin/test`, `bin/lint` and `bin/build` pass. On 2026-12-25 Claude checked the
rows, taps, options, Random and For you on the phone over `adb`, and nothing failed (AC-1, AC-2, AC-5, AC-6,
AC-10). Once installed, no older APK may be installed over it.

- [ ] T010: favorites, the playlist and the last queue against those noted before the upgrade (AC-13); Home
      with nothing heard yet (AC-9).
- [ ] T011: turn the phone with Random on screen (AC-4); restart it (AC-11); scroll Home (NFR-2).
- [ ] T012: a new album and a re-tagged one, in a test folder (AC-3, AC-12, NFR-3).
- [ ] T013: the SD card ejected, and Home with no folders (AC-7, AC-8).
- [ ] T014: history after a wiped library (NFR-4).
- [ ] REQ-1 as changed on 2026-12-26: the song playing is not in Recently played; it enters when it ends or is
      left past its half; a skipped one does not (AC-1).
- [ ] T016: tick the criteria left and close the feature.

### 017 Crossfade

The code is built and `bin/test`, `bin/lint` and `bin/build` pass. The user saw on 2026-12-25 that two songs
crossfade and an album does not. The build with T010 (the ejected card) was installed that day. Once installed, no
older APK may be installed over it.

- [ ] T009, what was left: the media notification stays put during a crossfade, with the app closed.
- [ ] T011: albums from their detail and options, shuffle, after a restart, the three choices kept (AC-3, AC-4,
      AC-5, AC-7).
- [ ] T012: next and previous, pause, a call, headphones, another app, the buttons, the last song (AC-6, AC-8,
      AC-11).
- [ ] T013: a damaged next song and the SD card ejected (AC-9, AC-10). Left for later: a damaged next song was
      skipped on 2026-12-25, but within one album, with no crossfade due. Repeat after a song of another album.
- [ ] T014: a mixed queue for 20 minutes with the phone locked, and a long radio (AC-12).
- [ ] T016: tick the criteria and close the feature.

### 018 External controls

The code is built, `bin/test`, `bin/lint` and `bin/build` pass, and it was installed on 2026-12-25. The watch
buttons work, and the log no longer says that Xiaomi's app does not exist (AC-1, AC-2). The user has not
tested the rest. Once installed, no older APK may be installed over it.

- [ ] T003: take the access to notifications away from Xiaomi's app: the watch must not control Blaster; give it
      back and it does (AC-3).
- [ ] T012: favorites and playlists as before; play on the headphones before anything was played, and after
      swiping the app away; play from the watch; opening the app; the widget (AC-4, AC-5, AC-6, AC-9).
- [ ] T013: restart with a shuffled album and a radio; end the process while playing; reconnect the
      headphones (AC-7).
- [ ] T014: the current song on the SD card, with the card out and back (AC-8).
- [ ] T015: a wiped library (NFR-1).
- [ ] T017: tick the criteria left and close the feature.

### 009 Radio

The code is built and `bin/test`, `bin/lint` and `bin/build` pass; installed on 2026-12-25. The user said
the radios sounded good. The log holds one song radio, started in 149 ms with 31 songs.

- [ ] T009: still to see: the radios of an album of 11 songs, of an artist with more than 26 and of one with
      5, played twice; and that a song radio opens Now playing from the start with no song twice (AC-1, AC-2,
      AC-11). If radios feel short, lower the threshold of `Radio.kt`.
- [ ] T010: it goes on, also with the app closed; "Similar songs" and the menu (AC-3, AC-4, AC-5, AC-10).
- [ ] T011: nothing similar, and the SD card out (AC-6, AC-7).
- [ ] T013: tick the criteria and close the feature.

### 008 Playlists

The code and its docs are built (T001 to T009, T014) and `bin/test`, `bin/lint` and `bin/build` pass; installed
on 2026-12-25. AC-12 and AC-13 were seen holding through `bin/` and are not ticked yet. Once installed, no
older APK may be installed over it.

On the first run a copy of the phone's database showed version 2, two favorites and two playlists with their
songs in order and none repeated, and the log showed no crash and no song read again. The user has not yet
reported what was seen on the screen.

- [ ] T010: daily use. None of these is confirmed:
  - Favorites is as before and Playlists said there were none, with no made-up name (AC-1).
  - A new playlist shows its count and cover and plays; the keyboard does not hide Create in landscape (AC-2).
  - A song sent to two playlists, or to a new one with one ticked, is in both; "Already added" shows (AC-3, AC-4).
  - " road ", "favorites" and a blank name are refused, keeping what was typed (AC-5).
  - A playlist's queue follows it, with Shuffle and Random album enabled, and disabled from Tracks (AC-6).
  - Deleting a playlist while it sounds (AC-8), not done.
  - Sending an album with a song already in, and an artist to a new playlist (AC-15), not done.
- [ ] T011: the drag, what is kept, and 1,000 songs (AC-7).
- [ ] T012: the SD card, a file taken away, a folder removed (AC-9 to AC-11).
- [ ] T013: a wiped library, which also closes T011 of 015 (AC-14).
- [ ] T015: tick the criteria and close the feature.
- T009 and T010 of 015 were meant to be checked before installing; see 015.

### 014 M4A support

The code is built and `bin/test`, `bin/lint` and `bin/build` pass; it was never installed. AC-1 to AC-4,
AC-10 and AC-11 were seen holding through `bin/` and are not ticked yet.

- [ ] T011: `bin/install` over the app, with the phone connected.
- [ ] T012: prepare the test files outside the repository, from M4A files the user downloads from YouTube.
- [ ] T013: the updated app keeps the library, and the log counts the known files as unchanged (AC-7).
- [ ] T014 and T015: scan, play and seek the test folder; the ALAC copy is ignored and `broken.m4a` counts
      as unreadable (AC-5, AC-8, AC-9, AC-12).
- [ ] T016: Information says "M4A", and the gain in the log is the file's less 5 dB (AC-6, REQ-11).
- [ ] T018: tick the criteria and close the feature.

### 013 FLAC support

The code is built and `bin/test`, `bin/lint` and `bin/build` pass; it was never installed. The test
files are in `~/blaster-flac-test`, outside the repository.

- [ ] T008: `bin/install` over the app, with the phone connected.
- [ ] T009: copy the test files to a new folder on the phone, without adding it to Blaster yet.
- [ ] T010: the updated app keeps the library, and the log counts the known files as unchanged (AC-7).
- [ ] T011: scan the test folder, play, seek and queue an Opus with a FLAC; `cut.flac` counts as
      unreadable (AC-4, AC-8).
- [ ] T012: the gain of `gain.flac`, Information of a FLAC and of the mixed album, and `96khz.flac` in a
      queue (AC-5, AC-6, AC-9). Then remove the test folder and delete only the files put there.
- [ ] T013 and T014: update `CLAUDE.md` and this file, tick the criteria and close the feature.

### 012 MP3 support

- [ ] T012: with the test folder, an MP3 shows cover and length, plays and seeks, a queue goes from an
      Opus to an MP3, and `broken.mp3`, a text file, counts as unreadable (AC-6, AC-10). The user added
      one MP3 on 2026-12-24 and the scan read it.
- [ ] T013: the gain in the log is the file's ReplayGain less 5 dB, and Information says "MP3" with
      `TRACKNUMBER`, and "MP3, Opus" for a mixed album (AC-7, AC-8).
- [ ] T015: tick the criteria left and close the feature.
- [ ] The release APK with MP3 (`blaster-v0.apk`) was built on 2026-12-24 and never run on a phone.

### 015 Favorites

- [ ] T009: daily use (AC-1 to AC-5, AC-13). Installed on 2026-12-24; the user saw Favorites in
      Playlists, added two songs with the heart and played them. Left: taking a song out, adding and
      taking out an album and its order, an album with one song taken out, the empty screen, Shuffle
      and "Random album" from Favorites and from Tracks, and taking out the song that sounds.
- [ ] T010: what goes missing: restart, SD card, a moved file, a removed folder (AC-6 to AC-9).
- [ ] T011: a wiped library and 1,000 songs (AC-14, NFR-6).
- [ ] T013: tick the criteria and close the feature.

### 007 Library views

- [ ] T010: eject the SD card while one of its songs plays, from the settings, by hand and with the
      phone locked (AC-7).
- [ ] AC-8: with the card out, its music is greyed and does nothing; with the card back, it recovers.
- [ ] AC-1, the part left: the numbers of albums, artists and genres agree with the log.
- [ ] AC-9: a test song removed before a scan gives the notice; after a scan it is grey.
- [ ] AC-10: removing a folder takes its music away; adding it brings it back.
- [ ] AC-11, the part left: with no folder, Library invites to add one.
- [ ] AC-12: a test song with no tags is under "Unknown artist" and "Unknown album", and plays.
- [ ] AC-14, the part left: a test song with another cover shows it after a scan, and the log counts
      one deleted.
- [ ] T015: the pass that covers the five lines above with test songs in a folder made for it.

The checks of 002 and 010 below that name made-up songs can no longer be run as written, since 007
deleted them; they have to be run with the user's music.

### 005 Library folders

- [ ] AC-6: with Folders open, unmount the SD card (`bin/adb shell sm unmount <volume>`; the name
      comes from `bin/adb shell sm list-volumes public`). Its folder shows "Unavailable" within 5
      seconds; after `sm mount <volume>` it returns to "Connected" by itself. Then tick AC-6, T006
      and T008, and set `spec.md` and `plan.md` to `Implemented` and `tasks.md` to `Done`.
- [ ] Clean up: remove the empty test folder from Blaster and delete `Music/BlasterTest` from the
      phone's internal storage.

### 006 Library scan

- [ ] AC-6 (T014): the SD card ejected during a scan, with the same ejection as 005. Then tick it and
      T014, set `spec.md` and `plan.md` to `Implemented` and `tasks.md` to `Done`.
- [ ] Clean up: remove the `blaster-test` folder from Blaster and delete it, now empty, from the SD
      card.

### 010 Player

- [ ] T005: volume and failures (AC-1, AC-3, AC-4, AC-5).
- [ ] T009: the empty player, the notice, a call and what 001 already did (AC-3, AC-4, AC-6, AC-7,
      AC-10, AC-11).
- [ ] T010 and T011: bring the docs up to date and close the feature.

### 001 Skeleton and playback

- [ ] AC-2 (T009): `bin/build` with the computer offline exits 0.
- [ ] AC-13 (T014): disconnecting headphones pauses the clip.
- [ ] AC-15 (T014): swiping the app away while paused.
- [ ] T016: close the feature once the three above hold.

### 002 Navigable interface

- [ ] T011: the app, screen by screen.
- [ ] T013: the lock screen.
- [ ] T016: the widget.
- [ ] T019: walk the acceptance criteria and close the feature.

## Bugs and loose ends

- [ ] "Previous" cannot get past a song that fails: the skip always goes on to the next one.
- [ ] Media3 `packageName should be nonempty` on a media button (2026-12-24 12:29 and 2026-12-25 02:08): Android
      11 hands over an order with no sender's name, and Media3 throws before the app is asked
      (<https://github.com/androidx/media/issues/3563>, open). `UnnamedSender.kt` catches that one error, and the
      order is ignored. Seen working in Soundwave on 2026-12-25 with `bin/adb shell cmd media_session dispatch
      pause`: before, it closed the app. Left: the watch and headset buttons with it, and Blaster, the release
      build, which has not been installed with it. Remove it once Media3 handles that sender.
- [ ] One scan of two folders found no file, 2026-12-24; not explained, and not seen again.
- [ ] Twelve artists show in Japanese script, as the files carry them. Perceptor's side: its draft
      spec `179`.

- [ ] 012: the reader renames some ID3 frames that no fixture holds, such as `TCOM` and `TPUB`, so no
      test with a real file covers them (Article IX). Drop those names, so they show under their ID3
      code, or add a fixture that has them.

## Features not built

- [ ] 004 Loudness measurement: spec in draft. It comes after 007 (`docs/spec/roadmap.md`).
