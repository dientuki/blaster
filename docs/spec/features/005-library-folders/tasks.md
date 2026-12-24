---
title: Library Folders — Tasks
last_updated: 2026-12-24
status: In Progress
---

# TASKS: Library Folders (`tasks.md`)

## Legend

| Marker | Meaning |
| :-- | :-- |
| `[build]` | The build itself: `bin/`, the Docker image, Gradle files, `gradle/libs.versions.toml`. |
| `[app]` | Kotlin and resources under `app/`, with the tests that prove them. |
| `[phone]` | A check only the user can do on the phone: install, tap, look, listen. Claude prepares it (`bin/build`, `bin/install`) and states exactly what to check; the user reports the result. |
| `[docs]` | Prose only: `CLAUDE.md`, `docs/`, the feature's own files. |
| `[P]` | Independent of the other `[P]` tasks in the same group: may be done in any order. |
| `→ Tnnn` | Blocked by that task. |

Exactly one tag per task. A task is one coherent change that can be finished **and verified** on
its own; a task that cannot be checked off without also doing another is scoped wrong. An `[app]`
task owed a test under Article IX includes that test: the code and the test that proves it land
together.

## Tasks

The code is in `app/src/main/java/com/dientuki/blaster/`. The plan's steps 2 and 3 are cut here by
what the user can do (see, add, remove) instead of by layer: the new `Folder` cannot live beside the
made-up one in the same package, so the class and the screen change together.

### Group 1 — the rule

- [x] **T001** `[app]` Write `FolderPath.kt`, pure Kotlin: volume and path of a folder from its
      document id, and whether two folders are the same or overlap.
      *Done when:* `bin/test` passes `FolderPathTest` (AC-10): same folder, parent, child, siblings,
      `Music` against `Music 2`, the same path on two storages, and a USB drive with an empty path. It
      loads no fixture: no tag is read.

### Group 2 — the Folders screen

- [x] **T002** `[app]` Show the saved folders: share the DataStore of `LockStyle.kt`, write
      `LibraryFolders.kt` with the saved addresses and their state asked every two seconds while
      visible, hold it in `BlasterApplication`, and draw in `FoldersScreen.kt` the list by path, the
      empty list, the three states and the animation. Remove the made-up folders from `Library.kt` and
      `MockMusic.kt`, with the `mock_folder_*` and `mock_location_*` strings. → T001
      *Done when:* `bin/build`, `bin/test` and `bin/lint` exit 0, and
      `grep -rnE "mock_(folder|location)_" app/src` returns nothing.
- [x] **T003** `[app]` Add a folder: the picker, the checks and the read permission inside one
      DataStore edit, access restored when the same folder is chosen again, and the four refusals as
      notices, with their colours in `Theme.kt` if the defaults clash. → T002
      *Done when:* `bin/build` and `bin/lint` exit 0, and `takePersistableUriPermission` is called once
      in `app/src/main`, with `FLAG_GRANT_READ_URI_PERMISSION` alone.
- [x] **T004** `[app]` Remove a folder: the confirmation dialog, taking it off the list and giving its
      permission back when it is still held. → T003
      *Done when:* `bin/build`, `bin/test` and `bin/lint` exit 0; the `uses-permission` lines of the
      merged release manifest are the same as before this feature; and Article II's `grep` returns
      nothing (AC-11).

- [x] **T009** `[app]` Tapping a folder with access lost opens the picker at that folder (002,
      REQ-39). Added after T005, by the user's request. → T004
      *Done when:* `bin/build`, `bin/test` and `bin/lint` exit 0; AC-12 is checked in T006.

### Group 3 — on the phone

Claude runs `bin/build`, `bin/install` and `bin/logcat`, and the `bin/adb` commands below; the log must
show no crash. One install serves both tasks.

- [x] **T005** `[phone]` Adding and refusing. Claude first clears the app's data with
      `bin/adb shell pm clear com.dientuki.blaster`, with the user's yes: it also resets the lock
      screen choice. → T004
      *Done when:* the user confirms that:
      - Folders says there are none and invites to add one (AC-1);
      - the Syncthing-Fork folder on the SD card and another on internal storage appear with path,
        place, animation and "Connected" (AC-2);
      - opening the picker and going back changes nothing (AC-4);
      - with `Music/Perceptor` listed, choosing `Music`, then a folder inside `Music/Perceptor`, gives a
        notice naming it, and choosing itself says that it is already there (AC-5). If the real paths
        differ, the same check is done with a parent and a child of the real one.
- [ ] **T006** `[phone]` Losing and coming back, then removing. → T005, T009
      *Done when:* the user confirms that:
      - after swiping the app away and restarting the phone, both folders are listed and connected
        (AC-3);
      - with Folders open, the card's folder changes to "Unavailable" within 5 seconds of
        `bin/adb shell sm unmount <volume>`, and to "Connected" after `sm mount <volume>`, without
        touching the screen (AC-6);
      - after clearing the access in Android's settings for Blaster, the folders say that access was
        lost, and adding one again leaves it listed once and connected (AC-7);
      - a test folder renamed with `bin/adb shell mv` shows "Unavailable", and "Connected" with its name
        back; renamed with the Files app, it says that access was lost (AC-8). The folder is an empty
        one made for this, never the one Syncthing-Fork keeps in sync;
      - after clearing the access, tapping a folder opens the picker at it, and using it leaves it
        connected (AC-12);
      - cancelling a removal changes nothing; confirming it takes the folder off the list, also after
        reopening the app, and its files are still on the phone (AC-9).

### Group 4 — docs

- [x] **T007** `[docs]` Update `CLAUDE.md`: `FolderPath.kt` and `LibraryFolders.kt` in the source table,
      the made-up music no longer including folders, and the current state. → T004
      *Done when:* every file and fact it names about this feature matches the code.
- [ ] **T008** `[docs]` Walk the acceptance criteria in `spec.md`, tick those seen holding, set
      `status: Implemented` on `spec.md` and `plan.md` and `status: Done` here. → T005, T006, T007
      *Done when:* the twelve boxes are ticked, or the ones that are not have a row under Blocked.

## Blocked

Anything stopped on rather than worked around. Empty is the normal state; a non-empty entry is a
decision waiting for the user.

| Task | What blocked it | Needs |
| :-- | :-- | :-- |
| T006 | Everything else in T006 and AC-12 was seen holding. AC-6 (card ejected and put back) was not checked: the user chose to skip it for now, 2026-12-24 | The user's go-ahead to run `bin/adb shell sm unmount` and `sm mount` with Folders open |
| T008 | AC-6 is unticked, so `spec.md` and `plan.md` stay `Approved` | AC-6 checked on the phone |

A permission, dependency, component or string that the spec does not list always lands here
(the plan's Surface Freeze): it is never added from inside a task.
