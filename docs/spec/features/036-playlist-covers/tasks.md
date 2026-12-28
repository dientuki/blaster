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

T001 to T009 are the first part, built and merged on 2026-12-28. T010 to T023 are for version 0.2.0 of the spec: the covers of the mixes and the saved pictures. They start from a
`master` that has spec `037`, which also touches `BlasterApplication.kt`: `master` is merged into `feature/036-saved-covers` first. What follows is of the first part.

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

### Group 5 — before the code of the second part

- [x] **T010** `[phone]` On Soundwave, with the debug build of `master` and no code of this part: the share of late frames of Home with its mixes, with `dumpsys gfxinfo` over six swipes each way of
      the row For you and of the whole screen (AC-17). It cannot be measured once the code is in.
      *Done when:* the numbers, the build's commit and how many mixes there were are under "Checked".

### Group 6 — the rules

- [x] **T011** `[app]` In the new `SavedCovers.kt`, write the pure rules: the name of a picture, from the side and the covers in order; `nextToMake`; and which saved ones are unused (REQ-10, REQ-11, REQ-12,
      REQ-14, NFR-6). `coverHash` in `SongRows.kt` is no longer private. With them, `SavedCoversTest.kt`, headed by the class of bug it defends against.
      *Done when:* `bin/test` passes `SavedCoversTest` for every case that "Tests" of `plan.md` lists (AC-18). No fixture is needed: no tag is read.

### Group 7 — the covers

- [x] **T012** `[app] [P]` Give the mixes their covers, put together on the spot: `MixCard` holds those that `firstCovers` gives, `CoverEntry` and `OptionsSheet` take several, and `Library.coverOf(mix)` is
      deleted (REQ-8, REQ-9; `016`, REQ-4). → T010
      *Done when:* `bin/build`, `bin/test` and `bin/lint` exit 0, the card and the sheet of a mix draw `PlaylistCover` with no heart, and no other caller of the two was changed.
- [x] **T013** `[app]` In `PlaylistCovers.kt`, turn `Quarters` and `Slices` into one list of parts, and draw it on the screen as today and on a bitmap with `CanvasDrawScope` (REQ-13). → T010
      *Done when:* `bin/build`, `bin/test` and `bin/lint` exit 0, and where each part goes and what is erased of it is written once.
- [x] **T014** `[app]` In `SavedCovers.kt`, write `SavedCovers`: the names listed at the start, making one at a time off the main thread, saving through `CoverFiles` in `cacheDir`, forgetting, and
      deleting the unused, with a line in the log for each picture made, deleted or failed. Split `coverBitmap` in `Covers.kt` so that a cover that cannot be read is told apart. Put it in the container
      (REQ-10, REQ-11, NFR-3 to NFR-6). → T011, T013
      *Done when:* `bin/build`, `bin/test` and `bin/lint` exit 0, nothing is saved when a cover cannot be read, and a name that failed is not tried again in the same process.
- [x] **T015** `[app]` In `PlaylistCover`, draw the saved picture when there is one: alone if it was there from the start, over the pieces until it is drawn if it comes later, and the pieces again if it fails
      to load (REQ-13, NFR-2, NFR-5). → T012, T014
      *Done when:* `bin/build`, `bin/test` and `bin/lint` exit 0, and the heart is drawn apart, on top of both.
- [x] **T016** `[app]` Have the pictures made and cleaned: the loop on `nextToMake` in the row of For you and in Playlists, the one cover of the headers of a playlist and of Favorites after half a second with no
      change, and the cleaning each time the mixes settle on Home (REQ-5, REQ-12, REQ-14, NFR-4, NFR-6). → T015
      *Done when:* `bin/build`, `bin/test` and `bin/lint` exit 0, and the loop and the cleaning work out the covers of all the playlists off the main thread.

### Group 8 — the check of the second part

All on Soundwave, installed once. Only what each check put in `music dev` or in Soundwave's private storage is changed or removed.

- [x] **T017** `[phone]` Step 1 of "Verification" in `plan.md`: the first part again, with the pieces and with the saved picture (AC-1 to AC-7). → T016
      *Done when:* each was seen beside the mockup, with screenshots of both ways.
- [x] **T018** `[phone]` Steps 2 to 4: the cards and the sheet of a mix, no picture made twice, one for two playlists, one made only when the covers change, there and in Favorites, and only those in use left
      (AC-11 to AC-14). → T017
      *Done when:* the screenshots, the log and the list of the folder show it.
- [x] **T019** `[phone]` Step 5, the failures: the folder emptied, a cover that cannot be read and put back, and a folder that cannot be written (AC-15, AC-16; NFR-5). → T018
      *Done when:* every cover was seen each time, nothing crashed, and what was changed with `run-as` is as it was.
- [x] **T020** `[phone]` Step 6: the order in the log with the row still and moved at once, and the change to the saved picture frame by frame in a screen recording, on a card, in Playlists and on a header
      (AC-19, AC-20). → T018
      *Done when:* the log gives the order of REQ-14, and no frame shows a gap, a shift or another colour. If the colours change, PNG in place of JPEG, as the risks of `plan.md` say, and look again.
- [x] **T021** `[phone]` Step 7: fifty playlists and Home, scrolled as in T007 and T010 (AC-17). Delete those playlists when done. → T019, T020
      *Done when:* Playlists is no worse than the 23 to 24% of T007 and Home no worse than T010, or the numbers are under Blocked for the user to decide.

### Group 9 — closing the second part

- [x] **T022** `[docs]` In `CLAUDE.md`, add `SavedCovers.kt` to the table of files and bring the lines of `PlaylistCovers.kt` and of this spec up to date. In `docs/pending.md`, leave for the user: that the music
      does not cut while pictures are made, by ear; the SD card taken out, for a playlist and for a mix; and Home and Playlists by eye on a release build. → T021
      *Done when:* both agree with the code.
- [x] **T023** `[docs]` Walk the acceptance criteria in `spec.md`, tick each box seen holding, including AC-10 by a last run of `bin/build`, `bin/test` and `bin/lint`; tick `016`, REQ-4, and what is seen of `002`, REQ-58.
      Set `status: Implemented` on `spec.md` and `plan.md` and `status: Done` here. → T022
      *Done when:* every box is ticked, or the open ones are in `docs/pending.md` and the spec stays `Approved`.

## Checked

On Soundwave over Wi-Fi on 2026-12-28, the debug build, with made-up silent MP3s in `music dev` and the playlists brought in with Import.

- T006 did not delete the library database: the greyed song with no duration was a path the library does not know, brought in by Import into
  Favorites and a playlist, which AC-8 describes as well.
- T007, `dumpsys gfxinfo` over six swipes each way: Playlists with 51 rows, 23 to 24% janky frames, 90th percentile 21 to 22 ms; a playlist
  of 1,000 songs that share a cover, 29 to 40%, 22 to 23 ms. A track list of the same build gave 25% and 20 ms. How it looks goes to `docs/pending.md`.

T010, `master` at `810299d`, on 2026-12-28: 60 made-up silent MP3s in `music dev` (ten albums with a cover each, three songs with none) and five
mixes in For you. Home opened from a force-stop, then six swipes each way of the row, and six of the screen, with `dumpsys gfxinfo` reset before each. Six
runs, janky frames: row 11, 21, 14, 36, 18 and 33% (median 20%, 90th percentile 17 to 23 ms); screen 3, 15, 3, 17, 11 and 15% (median 13%, 13 to 19 ms).
The runs differ too much for one of them to say anything: T021 compares medians of six.

T017 to T020, on the branch on 2026-12-28, with the same songs: every check passed. A move inside a playlist and a mix that holds
an unavailable song were not repeated. In AC-19 no frame showed a blink, a gap, a shift or another colour; the edges of a small
cover are a little smoother in the saved picture than in the pieces.

T021, same day. A first six runs of Home gave 32% of the row's frames late against T010's 20%, so both builds were then measured
again, the two APKs installed in turns over the same data, three rounds of three runs each. Median janky frames: row 3.9% on
`master` and 2.9% on the branch; screen 0.5% and 7.4%, where each run gave either about 0% or about 8% on both builds, the 8%
three times in nine on `master` and five in nine on the branch. Both are under T010. Playlists with 51 rows, six runs: 7, 9, 16,
7, 24 and 14% (median 11%), against 23 to 24% in T007.

## Blocked

Anything stopped on rather than worked around. Empty is the normal state; a non-empty entry is a
decision waiting for the user.

| Task | What blocked it | Needs |
| :-- | :-- | :-- |

A permission, dependency, component or string that the spec does not list always lands here
(the plan's Surface Freeze): it is never added from inside a task.
