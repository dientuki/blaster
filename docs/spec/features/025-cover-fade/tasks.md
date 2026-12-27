---
title: Cover Fade — Tasks
last_updated: 2026-12-26
status: In Progress
---

# TASKS: Cover Fade (`tasks.md`)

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

The code is in `app/src/main/java/com/dientuki/blaster/`, the tests in `app/src/test/java/com/dientuki/blaster/`. No
fixture is needed: the feature reads no tag. No task is `[build]`: neither the image, nor Gradle, nor a dependency
changes. Every phone check is on Soundwave, the debug build. What Article XV leaves to the user, and what `adb` cannot
observe, goes to `docs/pending.md`.

Spec `028` comes first: it changes four of the same files.

### Group 1 — the mix, on the JVM

- [x] **T001** `[app]` Write the pure part of `CoverFade.kt`: the pile of layers with their shares, the weight of each, and the time a
      fade takes with a crossfade under way or without one (REQ-1, REQ-3, REQ-5, REQ-7, NFR-1).
      *Done when:* `bin/test` passes `CoverFadeTest`, with the header of Article IX and every case under "Tests" in `plan.md`:
      weights that add up to one with one, two and four layers; a change half way that leaves the others as they were; the
      same picture, which adds nothing; a fifth one; the top one arriving; and the time (AC-10).

### Group 2 — the player and the screens

- [x] **T002** `[app]` Make `Crossfader.kt` give the length with `onSwap` and call `onEnd` from `end`. `PlaybackService.kt` keeps in
      `crossfading`, in `BlasterApplication.kt`, when it began and how long it lasts, before the new song is published, and `null`
      at its end and when the service ends (REQ-3, REQ-7). → T001
      *Done when:* `bin/build`, `bin/test` and `bin/lint` exit 0, and `Crossfade.kt` has no change.
- [x] **T003** `[app]` Make `Cover` in `Components.kt` tell when its picture is ready, or failed. Write `FadingCover` in `CoverFade.kt` and
      use it in `PlayerLayout.kt` and in the mini player of `BlasterApp.kt`, with `coverEdges` on the box that holds the pile. The
      first picture does not fade, and with no current song nothing does. Read first the vendored
      `jetpack-compose-performance` (REQ-1, REQ-2, REQ-4 to REQ-8, NFR-2 to NFR-5). → T002
      *Done when:* `bin/build`, `bin/test` and `bin/lint` exit 0, and the share is read only while drawing.
- [x] **T004** `[app]` In `Ambilight.kt`, make `Ambilight` and `Halo` pile up their pictures and add them by weight in a layer of
      their own, that of the halo as large as the halo (REQ-1, REQ-2, REQ-6). → T003
      *Done when:* `bin/build`, `bin/test` and `bin/lint` exit 0, and the manifest, `gradle/`, `strings.xml` and `app/schemas/` have no
      change.

### Group 3 — the phone, in one install

- [x] **T005** `[phone]` `bin/install`, then, with the crossfade off and several `bin/adb exec-out screencap -p` in a row at each change: → T004
      1. Next between two albums: the cover, the halo and the background mix and settle in under half a second (AC-1).
      2. Two songs of one album: every picture has the same cover (AC-4).
      3. A song with no cover between two with one: the missing picture in the middle, and no crash (AC-5).
      4. Next five times quickly: within a second, the cover is that of the song in the title (AC-6).

      *Done when:* each is seen as the criterion says, and any test file is deleted.
- [ ] **T006** `[phone]` In the same install, with the crossfade at 6 s and songs of different albums: → T004
      1. Half way on Now playing, both covers; at the end, only the second (AC-2). The same in the mini player, from Library
         (AC-3).
      2. Now playing opened half way shows the second cover, whole (AC-9).
      3. A pause just after it begins: within a second, the second cover is whole (AC-7).
      4. **Phone locked**: the same as 1 on Blaster's lock screen (AC-3).

      *Done when:* each is seen as the criterion says, `bin/logcat` shows no crash, and the crossfade is left as it was.
- [ ] **T007** `[phone]` By the user: with Android's animations off, the cover changes at once (AC-8); and by eye, that no change
      blinks and that a fade does not stutter beside the visualizer. → T004
      *Done when:* the user confirms both.

### Group 4 — closing

- [x] **T008** `[docs]` Update `CLAUDE.md`: `CoverFade.kt` in the table and the current state. Add to `docs/pending.md` what is left
      open. → T005, T006
      *Done when:* both describe the code as it is.
- [ ] **T009** `[docs]` Run `bin/build`, `bin/test` and `bin/lint` (AC-11). Walk the acceptance criteria in `spec.md` and tick each box
      seen holding, and REQ-68 of spec `002`. With all of them ticked, set `status: Implemented` on `spec.md` and `plan.md` and
      `status: Done` here. → T007, T008
      *Done when:* every box is ticked, or what is left is in `docs/pending.md` and the spec stays `Approved`.

## Blocked

Anything stopped on rather than worked around. Empty is the normal state; a non-empty entry is a
decision waiting for the user.

| Task | What blocked it | Needs |
| :-- | :-- | :-- |

A permission, dependency, component or string that the spec does not list always lands here
(the plan's Surface Freeze): it is never added from inside a task.
