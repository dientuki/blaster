---
title: Queue Editing — Tasks
last_updated: 2026-12-30
status: Draft
---

# TASKS: Queue Editing (`tasks.md`)

## Legend

| Marker | Meaning |
| :-- | :-- |
| `[build]` | The build itself: `bin/`, the Docker image, Gradle files, `gradle/libs.versions.toml`. |
| `[app]` | Kotlin and resources under `app/`, with the tests that prove them. |
| `[phone]` | A check on a running app: on the user's phone within Article XV, on the emulator where the task says so, or by the user where only the user can do it. |
| `[docs]` | Prose only: `CLAUDE.md`, `docs/`, the feature's own files. |
| `[P]` | Independent of the other `[P]` tasks in the same group: may be done in any order. |
| `→ Tnnn` | Blocked by that task. |

Exactly one tag per task. A task is one coherent change that can be finished **and verified** on
its own; a task that cannot be checked off without also doing another is scoped wrong. An `[app]`
task owed a test under Article IX includes that test: the code and the test that proves it land
together.

## Before starting

Spec `002` (REQ-15, REQ-85), the mockup and `docs/discovery.md` already say what this feature changes. "Details that are easy to get wrong" in `plan.md` is part of each task of its step. Spec `042` also raises the version of `PlaylistDatabase`: never
build both at once; the second one takes the version that follows.

## Tasks

The code is in `app/src/main/java/com/dientuki/blaster/`, the tests in `app/src/test/java/com/dientuki/blaster/`. There is no `[build]` task: nothing of the build changes. No tag is read, so no fixture is needed; playback runs on the simulated player of spec `026`.

### Group 1 — what is saved and counted

- [ ] **T001** `[app] [P]` In `PlaylistDatabase.kt`, the `name` of `queue_state`, the table `queue_taken_out`, the next version and its `AutoMigration`, with the exported schema; in `LastQueue.kt`, both in `SavedQueue` and `RestoredQueue` (REQ-5, REQ-10,
      NFR-2).
      *Done when:* `bin/test`, run twice, passes `PlaylistMigrationTest` with the rows of the new version, among them an awkward name and a last queue from before; and `LastQueueTest` with a name and songs taken out kept.
- [ ] **T002** `[app] [P]` Add the texts of `spec.md` to `values/` and `values-es/`, and the icons `ic_queue_save.xml` and `ic_queue_clear.xml` from the mockup.
      *Done when:* `bin/build`, `bin/test` (with `TranslationTest`) and `bin/lint` exit 0.
- [ ] **T003** `[app] [P]` Write in `QueueLeft.kt` the songs and the length left, the time they end, and when there is "∞" or neither (REQ-6 to REQ-8). With it, `QueueLeftTest.kt`.
      *Done when:* `bin/test` passes `QueueLeftTest`: what is left of the current song; lengths not known; greyed songs; Repeat on the last song; an album still to come; "∞" for a radio, Repeat and Random album; more than 24 hours; and songs still
      loading.
- [ ] **T004** `[app]` Write in `QueueName.kt` the name, its text, its reading and its words, sharing `titleOf` in `MixCards.kt`; and the name of an album or a radio saved before, in `LastQueue.kt` (REQ-9, NFR-5). With it, `QueueNameTest.kt`. → T001, T002
      *Done when:* `bin/test` passes `QueueNameTest`: every kind to text and back, names with `:` and in Japanese, an unknown text, and the words in both languages; and `LastQueueTest` with the album and the radio from before, and "Queue" for the rest.

### Group 2 — the player

- [ ] **T005** `[app]` Carry the name in the marks of `MediaConnection.kt`, and in `QueuePlayer.kt`, `QueueEnd.kt`, `PlaybackService.kt` and `NowPlaying.kt`; `stopRadio` leaves it (REQ-9, REQ-10). `PlaybackEditTest.kt` begins. → T004
      *Done when:* `bin/test` passes `PlaybackEditTest`: the name is the same after `stopRadio`, a crossfade, moving a song and ending the service; and it changes with another queue, with Similar songs and after Random album.
- [ ] **T006** `[app]` Write `QueueEditor.kt` with taking out one song and undoing it, published in `BlasterApplication.kt`, and its hooks in `QueuePlayer.kt` and `QueueEnd.kt` (REQ-1 to REQ-3, NFR-1). → T005
      *Done when:* `bin/test` passes `PlaybackEditTest`: with shuffle on and off, the whole order before and after; a greyed song; a song that is twice; an id that does not agree; a song already passed; before a crossfade and in the middle of it; and the
      offer that ends in 8 seconds, with another change and with another queue, but not with what a radio adds.
- [ ] **T007** `[app]` Keep the songs taken out from coming back, in `Radio.kt`, `QueueEnd.kt` and `PlaybackService.kt` (REQ-5). → T006
      *Done when:* `bin/test` passes `RadioTest` with paths left out; and `PlaybackEditTest`: a radio and a choice that do not bring a song back, also after ending the service; a radio that goes on after taking out with 5 songs left; the count of brought
      songs after undoing; and the set empty with another queue.
- [ ] **T008** `[app]` Clear the queue and undo it, in `QueueEditor.kt`, `QueueParts.kt` and `QueuePlayer.kt` (REQ-4). → T007
      *Done when:* `bin/test` passes `QueuePartsTest` with the order set at the end; and `PlaybackEditTest`: clear and undo in a plain queue, shuffled, a radio, with Repeat and with Random album; on the last song with Repeat; and while a queue loads in
      parts.
- [ ] **T009** `[app]` Say in `NowPlaying`, from `QueueParts.kt` and `PlaybackService.kt`, how many songs are still to load and how long they last, and whether the album was brought (REQ-6, NFR-3). → T003, T008
      *Done when:* `bin/test` passes `QueuePartsTest` with what is missing, with shuffle on and off; and `PlaybackEditTest`: the total is the same from the first part to the last.
- [ ] **T010** `[app]` Save the queue as a playlist, in `QueueEditor.kt` and `Playlists.kt`, with its own notice (REQ-11, REQ-12, NFR-4). → T002, T009
      *Done when:* `bin/test` passes `PlaybackEditTest`: a queue moved, with a song twice, a greyed one and two already heard, is saved in the order it sounds, that song once; and with the database closed the notice shows, there is no new playlist and the
      queue is the same (AC-9).

### Group 3 — the screens

- [ ] **T011** `[app] [P]` Pass the name from every place that starts a queue: `BlasterApp.kt`, `LibraryScreen.kt`, `HomeScreen.kt`, `HistoryScreen.kt`, `PlaylistsScreen.kt`, `PlaylistScreen.kt`, `FavoritesScreen.kt` and `CollectionOptions.kt` (REQ-9). →
      T005
      *Done when:* `bin/build`, `bin/test` and `bin/lint` exit 0, and `playQueue` and the radios have no default for the name.
- [ ] **T012** `[app] [P]` In `QueueScreen.kt` and `Components.kt`, the line under the title, counted again each second while it is seen, and the new keys of the rows (REQ-6 to REQ-8; `002`, REQ-15). → T002, T009
      *Done when:* `bin/build`, `bin/test` and `bin/lint` exit 0.
- [ ] **T013** `[app]` In `QueueScreen.kt`, swiping a song to the left and the same as an action of TalkBack (REQ-1, NFR-6; `002`, REQ-15). → T012
      *Done when:* `bin/build`, `bin/test` and `bin/lint` exit 0.
- [ ] **T014** `[app]` The notice with Undo, in `BlasterApp.kt`, following the offer of the editor and not `app.notices` (REQ-2, REQ-4). → T011, T013
      *Done when:* `bin/build`, `bin/test` and `bin/lint` exit 0.
- [ ] **T015** `[app]` Write `QueueOptions.kt`, the sheet with Save as playlist and Clear queue, its button in `QueueScreen.kt`, `OptionsSheet` without a cover in `SongOptions.kt` and the title of `NewPlaylistDialog` in `AddToPlaylist.kt` (REQ-4, REQ-11;
      `002`, REQ-85). → T010, T014
      *Done when:* `bin/build`, `bin/test` and `bin/lint` exit 0 (AC-13).

### Group 4 — on the phone, and the docs

T016 to T018 share one installation, of the debug build on Soundwave over `adb`, with `bin/logcat` open. The numbers are those of Verification in `plan.md`.

- [ ] **T016** `[phone]` Before anything else, with the previous version, leave an album as the last queue; install this one over it (check 12, NFR-5). Then taking out, undoing and clearing: checks 1 to 5. → T011, T015
      *Done when:* the sheet is headed by that album; AC-1, AC-2, AC-3, AC-4 and AC-5 are seen holding; and moving a song by its handle, scrolling and Android's back gesture take none out.
- [ ] **T017** `[phone]` The total, the time, "∞" and the names: checks 6 to 8. → T016
      *Done when:* AC-7, AC-8 and AC-6, but for the 12-hour format, are seen holding, and the log gives the time to clear Tracks shuffled and to undo it, with no stall seen.
- [ ] **T018** `[phone]` Saving, greyed songs and the look: checks 9 to 11. → T017
      *Done when:* AC-9, AC-10 and AC-11 are seen holding; the screen, the sheet and the dialog match the mockup, also in landscape; and `music dev` is as it was.
- [ ] **T019** `[phone]` On the emulator with Android 11: the 12-hour format, Spanish and the other theme. → T015
      *Done when:* the time shows as the phone writes it (AC-6), the texts are in Spanish, no text is cut, and both themes match the mockup.
- [ ] **T020** `[phone]` The user, by ear and by hand: take out and undo songs during an album, a radio and a crossfade; swipe while holding the phone as usual. → T018
      *Done when:* the user says that nothing cuts and that the swipe neither goes back nor takes out by accident. What is not checked goes to `docs/pending.md`, with TalkBack and a restart.
- [ ] **T021** `[docs]` In specs `018` (REQ-3), `009` and `034`, say what `plan.md` lists under Files. → T018
      *Done when:* the three say it and point to `044`.
- [ ] **T022** `[docs]` In `CLAUDE.md`, the new files in the layout, the version of `PlaylistDatabase`, `PlaybackEditTest` among those of the bench and the state of `044`; and `docs/roadmap.md` and `docs/pending.md`. → T019, T020
      *Done when:* each new file of `plan.md` is in the layout, and what was not checked is in `docs/pending.md`.
- [ ] **T023** `[docs]` Walk the acceptance criteria in `spec.md`, tick each one seen holding (AC-12 and AC-13 with the commands), tick REQ-85 in spec `002`, and set `status: Implemented` on `spec.md` and `plan.md` and `status: Done` here. → T021, T022
      *Done when:* every box is ticked, or its reason is under Blocked.

## Blocked

Anything stopped on rather than worked around. Empty is the normal state; a non-empty entry is a
decision waiting for the user.

| Task | What blocked it | Needs |
| :-- | :-- | :-- |

A permission, dependency, component or string that the spec does not list always lands here
(the plan's Surface Freeze): it is never added from inside a task.
