---
title: Playlist Covers — Tasks
last_updated: 2026-12-28
status: Done
---

# TASKS: Playlist Covers (`tasks.md`)

## Legend

| Marker | Meaning |
| :-- | :-- |
| `[build]` | The build itself: `bin/`, the Docker image, Gradle files, `gradle/libs.versions.toml`. |
| `[app]` | Kotlin and resources under `app/`, with the tests that prove them. |
| `[phone]` | A check on a running app: on the user's phone within Article XV, or on the emulator where the task says so. What only the user can do goes to `docs/pending.md`. |
| `[docs]` | Prose only: `CLAUDE.md`, `docs/`, the feature's own files. |
| `[P]` | Independent of the other `[P]` tasks in the same group: may be done in any order. |
| `→ Tnnn` | Blocked by that task. |

Exactly one tag per task. A task is one coherent change that can be finished **and verified** on
its own; a task that cannot be checked off without also doing another is scoped wrong. An `[app]`
task owed a test under Article IX includes that test: the code and the test that proves it land
together.

## Before starting

Specs `002` (REQ-18, REQ-57, REQ-60, REQ-73, REQ-74) and `008`, and the mockup ("Playlist covers"), already say what this feature changes. Work starts
from a `master` that has the three commits of this spec. Spec `034` changes `QueueScreen.kt`, which this feature does not touch: neither waits for the
other.

## Tasks

The code is in `app/src/main/java/com/dientuki/blaster/`, the tests in `app/src/test/java/com/dientuki/blaster/`. No fixture is needed: the feature reads
no tag.

### Group 1 — which covers

- [x] **T001** `[app]` In the new `PlaylistCovers.kt`, write `firstCovers`: the first 4 different covers of the songs, in order, reading no further than it needs (REQ-1 to
      REQ-4). With it, `PlaylistCoversTest.kt`, headed by the class of bug it defends against.
      *Done when:* `bin/test` passes `PlaylistCoversTest` for every case that "Tests" of `plan.md` lists (AC-9).

### Group 2 — the screens

- [x] **T002** `[app]` In `PlaylistCovers.kt`, write `PlaylistCover` with its masks: 4, 3, 2, 1 and no cover, and the heart over them or on a plain square, as "Approach" of
      `plan.md` says (REQ-3, NFR-2, NFR-3; `002`, REQ-73). → T001
      *Done when:* `bin/build` and `bin/lint` exit 0, each piece is drawn by the existing `Cover`, and nothing is drawn between the heart and the covers.
- [x] **T003** `[app]` Use both in the rows of `PlaylistsScreen.kt` and in the headers of `PlaylistScreen.kt` and `FavoritesScreen.kt`, worked out inside a `remember`, and
      delete `PlaylistIcon` and `HeartCover` (REQ-5, REQ-6, NFR-1). → T002
      *Done when:* `bin/build`, `bin/test` and `bin/lint` exit 0, and neither old drawing is left in `app/src/main`.
- [x] **T004** `[app] [P]` In `Components.kt`, make `Duration` always take the width of `00:00` at the phone's font size, with its text at the right and nothing for
      TalkBack to read when there is no duration (REQ-7; `002`, REQ-74).
      *Done when:* `bin/build`, `bin/test` and `bin/lint` exit 0, and no list was changed for it.

### Group 3 — the check

- [x] **T005** `[phone]` On Soundwave, steps 1 to 4 of "Verification" in `plan.md`: the covers with every count, beside the mockup, how they follow a change, and a file taken
      away (AC-1 to AC-7). Only files of `music dev` that this check put there are changed or removed. → T003
      *Done when:* each was seen, with screenshots of Playlists and of each screen.
- [x] **T006** `[phone]` On Soundwave, step 5: the hearts in Favorites and a playlist with a greyed song of no duration, and in Tracks, an album, a genre and the queue
      (AC-8). It deletes Soundwave's library database, so it goes after T005. → T004, T005
      *Done when:* the screenshots show the hearts in one column, and a scan brings the library back.
- [x] **T007** `[phone]` On Soundwave, step 6: 50 playlists, and one of as many songs as `music dev` allows that share a cover, opened and scrolled (NFR-1). Delete those
      playlists when done. → T006
      *Done when:* neither stutters by eye or in `dumpsys gfxinfo`, or what was measured is written under Blocked. A debug build is slower than the release one: a doubt goes to
      `docs/pending.md`.

### Group 4 — closing

- [x] **T008** `[docs]` In `CLAUDE.md`, add `PlaylistCovers.kt` to the table of files and this spec to the current state. In `docs/pending.md`, leave for the user: how smoothly
      Playlists scrolls on a release build, and their own playlists by eye. In `docs/roadmap.md`, name this spec among those the goal does not need. → T007
      *Done when:* the three agree with the code.
- [x] **T009** `[docs]` Walk the acceptance criteria in `spec.md`, tick each box seen holding, including AC-10 by a last run of `bin/build`, `bin/test` and `bin/lint`; tick
      REQ-73 and REQ-74 in spec `002`. Set `status: Implemented` on `spec.md` and `plan.md` and `status: Done` here. → T008
      *Done when:* every box is ticked, or the open ones are in `docs/pending.md` and the spec stays `Approved`.

## Checked

On Soundwave over Wi-Fi on 2026-12-28, the debug build, with made-up silent MP3s in `music dev` and the playlists brought in with Import.

- T006 did not delete the library database: the greyed song with no duration was a path the library does not know, brought in by Import into
  Favorites and a playlist, which AC-8 describes as well.
- T007, `dumpsys gfxinfo` over six swipes each way: Playlists with 51 rows, 23 to 24% janky frames, 90th percentile 21 to 22 ms; a playlist
  of 1,000 songs that share a cover, 29 to 40%, 22 to 23 ms. A track list of the same build gave 25% and 20 ms. How it looks goes to `docs/pending.md`.

## Blocked

Anything stopped on rather than worked around. Empty is the normal state; a non-empty entry is a
decision waiting for the user.

| Task | What blocked it | Needs |
| :-- | :-- | :-- |

A permission, dependency, component or string that the spec does not list always lands here
(the plan's Surface Freeze): it is never added from inside a task.
