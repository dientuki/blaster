# Pending

Work left open, as of 2026-12-24. Each feature's `tasks.md` holds the detail: remove a line here when
it is closed there.

## Checks on the phone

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
- [ ] One crash on a media button, 2026-12-24 12:29: media3 `packageName should be nonempty` in
      `onMediaButtonEvent`.
- [ ] One scan of two folders found no file, 2026-12-24; not explained, and not seen again.
- [ ] Twelve artists show in Japanese script, as the files carry them. Perceptor's side: its draft
      spec `179`.

## Features not built

- [ ] 004 Loudness measurement: spec in draft. It comes after 007 (`docs/spec/roadmap.md`).
