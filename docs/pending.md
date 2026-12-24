# Pending

Work left open, as of 2026-12-24. Each feature's `tasks.md` holds the detail: remove a line here when
it is closed there.

## Checks on the phone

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

## Features not built

- [ ] 010 Player: tasks written; next is `/implement 010`. It does not depend on 006.
- [ ] 004 Loudness measurement: spec in draft. It comes after 007 (`docs/spec/roadmap.md`).
