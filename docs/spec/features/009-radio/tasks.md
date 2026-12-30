---
title: Radio — Tasks
last_updated: 2026-12-30
status: In Progress
---

# TASKS: Radio (`tasks.md`)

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

The code is in `app/src/main/java/com/dientuki/blaster/`, the tests in
`app/src/test/java/com/dientuki/blaster/`. No `.opus` fixture is needed: the feature reads no tag. The
figures of likeness are in `plan.md`, "How likeness is worked out".

No database is touched, so T009 installs over the current version without a new scan.

### Group 1 — the interface, before any code (Article XIV)

- [x] **T001** `[docs]` Move the "Interface" and "User-Facing Text" of `spec.md` into spec `002`: its REQ-29,
      REQ-30, REQ-41, REQ-51, REQ-53 and REQ-55, the text table and the list of failures under it. Leave the
      "Interface" section of `spec.md` as a pointer to them. Bring `docs/mockup/README.md` up to date.
      *Done when:* spec `002` no longer says that a radio or "Similar songs" does nothing, its table holds
      `radio_nothing_similar`, its version is raised, and the README agrees.
- [x] **T002** `[docs] [P]` Add the radio to the scope of `docs/discovery.md`, and rewrite entry 009 of
      `docs/spec/roadmap.md` as decided on 2026-12-25: a queue and not a playlist, from a song, an album or
      an artist, without depending on 008.
      *Done when:* both say what `spec.md` says, and the roadmap's table gives 009 only 007 as dependency.

### Group 2 — rules, provable with `bin/test`

- [x] **T003** `[app]` In a new `Radio.kt`, with no `android.*` import, write the origin (a song, an album or an
      artist, and its text form such as `album:7`) and the likeness of a song to it: rarity and place of each
      genre, shared artists, years and the threshold (REQ-8, REQ-9, REQ-11).
      *Done when:* `bin/test` passes `RadioTest` for AC-8, and for: a rarer genre and one earlier in the file
      count more; a missing year is neutral and a close one lets no song in; an origin with no genre takes
      those that share an artist; "Unknown artist" and "Various artists" are not a shared artist; the text
      form of an artist whose name has a colon is read back whole.
- [x] **T004** `[app]` In `Radio.kt`, choose a group: up to 50 songs, the origin's own in the number of REQ-2, at
      most 5 of any other artist, none already in the queue, only available ones of the folders given, with
      the random numbers received as a parameter. Say too when a group is due (REQ-2 to REQ-5, REQ-10 to
      REQ-12). → T003
      *Done when:* `bin/test` passes `RadioTest` for: albums of 1, 11 and 100 songs (0, 6 and 25 own songs) and
      artists of 5 and 120 (4, and 20 to 25); the limit of 5; groups that never repeat a song and end when
      none is left; a group due with 5 left and not with 6; no unavailable song nor one of a folder that is
      out; an empty group when nothing is similar; and two seeds giving two lists (AC-9).
- [x] **T005** `[app]` In `Radio.kt`, order a group: each artist's songs, and the origin's own, spread evenly, with
      no two songs sharing an artist together when it can be avoided, the queue's last song included
      (REQ-10). → T004
      *Done when:* `bin/test` passes `RadioTest` for: 25 own songs among 25 others with no two together, also
      after an own song at the end of the queue; 6 own songs that do not gather at one end; and a group all
      by one artist, which comes out whole (AC-9).

### Group 3 — the player

- [x] **T006** `[app]` Mark the queue. In `MediaConnection.kt`, the radio's mark in `playlistMetadata` (its type, and
      the origin in `station`), `playRadio`, which clears the mark, sends the songs and then marks, and
      `turnIntoRadio`, which turns shuffle off and changes the songs around the current one. In
      `NowPlaying.kt`, `radio`, with `canShuffle` false during one; `PlaybackService.kt` copies the mark
      (REQ-3, REQ-6, REQ-7). → T003
      *Done when:* `bin/test` passes `NowPlayingTest`: a radio offers no shuffle, also when all its songs share
      an album, and the cases of 015 still pass. `bin/build` exits 0.
- [x] **T007** `[app]` In `PlaybackService.kt`, keep the origin while the mark is there and, when the song or the mark
      changes, add a group if one is due: worked out off the main thread, one at a time, with the folders
      asked through `LibraryFolders.connected()`, and dropped if the mark or the queue changed meanwhile. Log
      the origin, the songs added, the similar ones left and the time taken (REQ-4, REQ-5, NFR-1 to NFR-3).
      → T005, T006
      *Done when:* `bin/build` and `bin/test` exit 0.

### Group 4 — the interface

- [x] **T008** `[app]` Make the four entries work. `LocalRadio` in `Components.kt`, provided by `BlasterApp.kt`: it works
      out the first group off the main thread, then starts the radio, sets `afterQueue` to Stop and opens
      Now playing, or sends `Notice.NothingSimilar`, with `radio_nothing_similar`. It logs the time from the
      tap. Call it from `SongOptions.kt` and `CollectionOptions.kt`. In `AfterQueue.kt`, show "Similar songs"
      during a radio, turn the queue into one when it is chosen, without leaving the screen, and clear the
      mark when another entry is (REQ-1, REQ-2, REQ-6, REQ-7, REQ-11). → T001, T005, T006
      *Done when:* `bin/build`, `bin/test` and `bin/lint` exit 0; the `uses-permission` lines of the merged
      release manifest are the same as before T003; the Checks of Articles II and V return nothing; and
      `app/schemas/` has no change (AC-12).

### Group 5 — phone

- [ ] **T009** `[phone]` Install once over the current version, without uninstalling, and listen to what a radio
      brings. Claude reads the log meanwhile. → T007, T008
      1. Play song radio from Tracks: Now playing opens with that song from its beginning, within a second,
         and the queue has up to 50 more, none twice (AC-1, AC-11).
      2. The radio of an album of 11 songs or so, of an artist with more than 26 and of one with 5: the first
         song is their own, and their songs are spread in the queue, in the numbers of REQ-2. Play one
         again: the queue is another (AC-2).
      3. Radios of ten very different songs: say which songs do not belong, and which radios are too short.
         Claude adjusts the constants of `Radio.kt`, runs `bin/test` and installs again until it sounds right.

      *Done when:* the user confirms the three, and `plan.md` holds the final figures if they changed.
- [x] **T010** `[phone]` Check that it goes on, and the menu. → T009
      1. In a radio, tap next until 5 songs are left: the queue grows by up to 50, with no cut and none
         repeated (AC-3).
      2. Start another, close the app from recents and lock the phone; tap next on the lock screen past the
         first 50: the music goes on (AC-4).
      3. Moved to T015 on 2026-12-30 (AC-5).
      4. In a radio, the menu shows "Similar songs", and Shuffle and Random album are disabled. Choose "Stop"
         with more than 5 left and tap next to the end: nothing is added and the music ends. Play an album
         during a radio: only the album is in the queue, Shuffle is enabled and the menu shows "Stop"
         (AC-10).

      *Done when:* the user confirms the four.
- [x] **T011** `[phone]` Check the failures. → T009
      1. With music playing, the radio of a test song with no genre, whose artist has no other song, in a
         folder made for the test: the notice shows, and the song that sounds and the queue do not change
         (AC-6).
      2. Start a radio from a song in internal storage, eject the SD card and tap next until songs are added:
         none of the new ones is from the card. With the card still out, start another: none is either, and it
         sounds (AC-7).

      *Done when:* the user confirms the two. Only the files put there for the test are deleted (Article II).

### Group 6 — "Similar songs" waits for the end of the queue (BUG-1, 2026-12-30)

- [x] **T014** `[app]` In `QueueEnd.kt`, bring the songs similar to the last one as it brings an album, and mark the radio when the first
      of them starts. `AfterQueue.kt` only chooses; `turnIntoRadio` and `RadioActions.similar` go away. "∞" is shown while it is chosen
      (`044`, REQ-8) (REQ-6).
      *Done when:* `bin/build`, `bin/test` and `bin/lint` exit 0, with `PlaybackEndTest` covering: the queue finished first, with and
      without crossfade and shuffled; another choice made on the last song; nothing similar.
- [x] **T015** `[phone]` An album on its third song, "Similar songs": the queue does not change, its other songs sound, and on the last one
      the similar songs are listed and follow it. The same with shuffle on; and choosing Stop on the last song takes them away (AC-5). → T014
      *Done when:* it is seen on the phone. All of it can be observed over `adb`, through the queue on screen.
      *Seen on Soundwave over Wi-Fi on 2026-12-30: an album of six from its third song, then a playlist whose last song has similar
      ones outside the queue, also with shuffle on.*

### Group 7 — docs

- [x] **T012** `[docs]` Update `CLAUDE.md`: `Radio.kt` in its table, what `AfterQueue.kt` does now, and the current
      state. Add to `docs/pending.md` whatever is left open. → T008
      *Done when:* both describe the code as it is.
- [ ] **T013** `[docs]` Walk the acceptance criteria in `spec.md`, tick each box seen holding, set
      `status: Implemented` on `spec.md` and `plan.md` and `status: Done` here. → T002, T010, T011, T012
      *Done when:* no box is left open, or the feature stays open with what is missing in
      `docs/pending.md`.

T010 and T011 were closed on 2026-12-30 by the user's decision, on what the acceptance criteria already record: AC-3, AC-4,
AC-6, AC-10, and AC-7, seen on the emulator. The SD card was not ejected from the phone.

## Blocked

Anything stopped on rather than worked around. Empty is the normal state; a non-empty entry is a
decision waiting for the user.

| Task | What blocked it | Needs |
| :-- | :-- | :-- |

A permission, dependency, component or string that the spec does not list always lands here
(the plan's Surface Freeze): it is never added from inside a task.
