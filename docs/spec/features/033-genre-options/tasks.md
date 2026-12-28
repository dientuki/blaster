---
title: Genre Options and Titles — Tasks
last_updated: 2026-12-28
status: Draft
---

# TASKS: Genre Options and Titles (`tasks.md`)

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

Spec `002` (REQ-70, REQ-71), spec `009`, the mockup and `docs/discovery.md` already say what this feature changes. `ShuffleOption` comes from spec
`032`. **If it is not on `master`, that is not a block**: write it here, shared with the artist's sheet.

## Tasks

The code is in `app/src/main/java/com/dientuki/blaster/`, the tests in `app/src/test/java/com/dientuki/blaster/`. No fixture is needed: the feature reads
no tag.

### Group 1 — the radio of a genre

- [ ] **T001** `[app]` In `Radio.kt`, add `RadioOrigin.OfGenre`: its text, its seed without the genre itself and with the five that weigh most of the rest, its own songs, and
      the limit of 5 per artist over the whole group, as "Approach" of `plan.md` says (REQ-2, REQ-3, REQ-4, REQ-5, NFR-2).
      *Done when:* `bin/test` passes `RadioTest` for every case that "Tests" of `plan.md` lists for it, and the tests that were there pass unchanged (AC-7).
- [ ] **T002** `[app]` In `LastQueue.kt`, add `QueueKind.GenreRadio` at the end, saved with the genre's name and brought back (REQ-6). → T001
      *Done when:* `bin/test` passes `LastQueueTest` for a genre radio brought back through a library read again, and as an ordinary queue when the genre is
      gone; `app/schemas/` has no change.

### Group 2 — the screens

- [ ] **T003** `[app]` In `CollectionOptions.kt`, write `rememberGenreOptions`, with `option_play_genre_radio` in English and Spanish, and give it to each genre of the
      Genres tab in `LibraryScreen.kt`, by its button and by holding it (REQ-1; `002`, REQ-71). → T001, T002
      *Done when:* `bin/build`, `bin/test` and `bin/lint` exit 0, its songs follow the order of `SortPlace.GenreTracks`, and the screen of a genre has no
      options button.
- [ ] **T004** `[app] [P]` Head Home, in its two places, with `nav_home` and Library with `nav_library` (`002`, REQ-70).
      *Done when:* `bin/build` and `bin/lint` exit 0, and Now playing, the lock screen, About and the widget keep `app_name`.

### Group 3 — the check

- [ ] **T005** `[phone]` On Soundwave, the six steps of "Verification" in `plan.md` (AC-1 to AC-6, NFR-1). Take away any file added to `music dev` when done, and leave the
      order of the lists and the folders as they were. → T003, T004
      *Done when:* each was seen, with screenshots or the log, and the radio's line in the log gives less than a second.

### Group 4 — closing

- [ ] **T006** `[docs]` Update the current state in `CLAUDE.md`, and what its table says of `Radio.kt`. In `docs/pending.md`, leave for the user: listening to the radio of some
      genres of their own library, a wide one and a small one, to tell whether it brings other music that goes with them; and its time with the largest
      genre. → T005
      *Done when:* both agree with the code.
- [ ] **T007** `[docs]` Walk the acceptance criteria in `spec.md`, tick each box seen holding, including AC-8 by a last run of `bin/build`, `bin/test` and `bin/lint`; tick
      REQ-70 and REQ-71 in spec `002`. Set `status: Implemented` on `spec.md` and `plan.md` and `status: Done` here. → T006
      *Done when:* every box is ticked, or the open ones are in `docs/pending.md` and the spec stays `Approved`.

## Blocked

Anything stopped on rather than worked around. Empty is the normal state; a non-empty entry is a
decision waiting for the user.

| Task | What blocked it | Needs |
| :-- | :-- | :-- |

A permission, dependency, component or string that the spec does not list always lands here
(the plan's Surface Freeze): it is never added from inside a task.
