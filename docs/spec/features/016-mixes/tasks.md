---
title: Mixes — Tasks
last_updated: 2026-12-31
status: In Progress
---

# TASKS: Mixes (`tasks.md`)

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
fixture is needed: the feature reads no tag. No task is `[build]`: neither the image, nor Gradle, nor a dependency changes.

`bin/install` installs the debug build, `com.dientuki.blaster.dev`, which shares no data with `com.dientuki.blaster`.
Every phone check is about the debug build.

### Group 1 — before the code

- [x] **T001** `[docs]` In spec `002`, say in REQ-58 that what a mix holds is in spec `016` and that one with fewer than 10
      songs is not there, take out the sentence about made-up mixes, and make `mix_decade` `%02ds mix`. Add the mixes and the
      record of what was heard to the scope of `docs/discovery.md`.
      *Done when:* `002` no longer calls any mix made-up, its version is raised, and `docs/discovery.md` lists both.
- [x] **T002** `[phone]` Before the upgrade, write down what it must not touch (AC-10). The debug build with spec `019` must be
      the one installed; Claude installs it if it is not.
      1. Two favorites, a playlist with songs in a known order, a last queue and the first songs of History are there, and
         the user writes them down or takes screenshots.

      *Done when:* the user confirms it.

### Group 2 — what is heard

- [x] **T003** `[app]` In a new `Listening.kt`, write the class that adds up the time a song has sounded and says when it
      counts as heard: at half its length, and again one whole length later (REQ-9).
      *Done when:* `bin/test` passes `ListeningTest` (AC-13) for: just under and just over half, once; a pause; a seek past
      the half; the same song twice, with and without a change; the time credited to the song that leaves; and a song with
      no known length, which counts only at its end.
- [x] **T004** `[app]` In `PlaylistDatabase.kt`, add `ListenEntity`, `ListenDao` and version 5 with its automatic migration; in
      `Listening.kt`, add `Listens`, which saves each listening and reads one line per song and the rows of the last 30 days
      (REQ-9, REQ-14, NFR-1, NFR-6). → T003
      *Done when:* `bin/test` passes `ListeningTest` over a DAO that fails to save and to read, which reports it and throws
      nothing; `bin/build` exports `PlaylistDatabase/5.json`, which differs from `4.json` only in the table `listen`; and
      that database has no destructive migration.
- [x] **T005** `[app]` Create `listens` in `BlasterApplication.kt`, and tell `Listening` from `PlaybackService.kt` of each change of
      song, the swap of a crossfade, what starts and stops sounding and the end of the queue, checking also in the loop of
      5 seconds; write each listening to the log (REQ-9, NFR-5). → T004
      *Done when:* `bin/build`, `bin/test` and `bin/lint` exit 0, and only the active player of a crossfade is listened to.

### Group 3 — the rules of the mixes

- [x] **T006** `[app]` Add to `tags/Id3Genres.kt` whether a name is on the ID3 list, and write in a new `Mixes.kt` the genre, the
      decade, Together, Never played, Not heard in a while and On repeat (REQ-1, REQ-3, REQ-5, REQ-6, REQ-8, REQ-11 to
      REQ-13). → T004
      *Done when:* `bin/test` passes `MixesTest` for the six: the cases the plan lists for each, 9 and 10 songs, the limit
      of 50, no song twice and none unavailable; and `tags/` still imports nothing from Android.
- [x] **T007** `[app]` Add to `Mixes.kt` Because you played and Artist of the day, over `startRadio` of `Radio.kt`, which does not
      change, with the choice of the artist (REQ-7, REQ-10). → T006
      *Done when:* `bin/test` passes `MixesTest` (AC-12) for both: the minimum, the limit of 50 and no unavailable song; the song
      that opens, the 12 hours, the last 30 songs and another when the first gives too few; the artist through a day and
      the next, with 4 songs and with 5, out of reach and gone from the library; and the four mixes that need listenings,
      missing when there are none to read.
- [x] **T008** `[app]` Add to `Mixes.kt` which mixes are kept on entering Home and while it stays (REQ-2). → T007
      *Done when:* `bin/test` passes `MixesTest` (AC-14) for: nothing changed before 12 hours, everything after, only the
      artist past midnight, everything with a clock gone back, and nothing while Home stays.

### Group 4 — the screen

- [x] **T009** `[app]` In a new `DailyArtist.kt`, keep the artist and its day in DataStore; in a new `MixCards.kt`, make, save and
      renew the mixes, held in `BlasterApp.kt` by `rememberSaveable`, off the main thread and never while a scan is reading
      songs, and write to the log how many were made and in how long (REQ-2, REQ-7, NFR-2). → T005, T008
      *Done when:* `bin/build`, `bin/test` and `bin/lint` exit 0, and there is no timer, alarm or worker for the 12 hours.
- [x] **T010** `[app]` Draw the real row in `MixCards.kt`, with its covers, its tap and `rememberMixOptions` in
      `CollectionOptions.kt`; use it in `HomeScreen.kt`, with no row when there is no mix; delete `MockHome.kt` and the `mock_`
      strings, and give `mix_decade` its number (REQ-1, REQ-3, REQ-4, REQ-15, REQ-16, NFR-3). → T001, T009
      *Done when:* `bin/build`, `bin/test` and `bin/lint` exit 0; `grep -rn "mock_" app/src/main` returns nothing; the merged
      release manifest gains no permission (AC-15); and `strings.xml` gains no string.

### Group 5 — the phone

- [ ] **T011** `[phone]` With the SD card in, install over T002 with `bin/install` and, before playing anything, check the
      upgrade and Home. → T002, T010
      1. Favorites, the playlist, the last queue and History are those of T002, and nothing is scanned again (AC-10).
      2. Home shows and scrolls at once, and For you is there or arrives after. Claude reads in the log how long the mixes
         took (AC-11).
      3. Because you played, Not heard in a while and On repeat are missing; Never played is there (AC-3).

      *Done when:* the user confirms each check.
- [ ] **T012** `[phone]` Check the mixes, in the same install. → T011
      1. Tap the genre mix: Now playing opens, and the queue has 10 to 50 songs, none twice, all of the genre of the card.
         Go to the last song and let it end: playback stops (AC-1).
      2. Go back to Home, turn the phone, visit another app: the cards are the same, and the queue was that of the card
         (AC-8).
      3. Tap the decade mix: every song has a year of that decade in Information (AC-5).
      4. In the sheet of a mix, use Play next, Add to queue and Add to playlist: its songs go where each says, in the
         mix's order (AC-7).

      *Done when:* the user confirms each check.
- [ ] **T013** `[phone]` Check what counts as heard and the renewal, in the same install. Claude reads the log. → T012
      1. Play a song past its half; skip another after 20 seconds; take a third to near its end with the bar; with
         Crossfade on, let two songs follow each other with the phone locked and the app closed from recents. The log has the
         first and the last two, once each, and not the others (REQ-9, NFR-5).
      2. Close the app from recents, force-stop it and open it: Because you played names a song heard before and opens
         with it (AC-2).
      3. With a mix playing, close the app from recents and open it: the mixes are others, Artist of the day still holds
         mostly the same artist, and the queue and the song go on as they were (AC-9).
      4. The next day, Artist of the day holds another artist (REQ-7).

      *Done when:* the user confirms each check.
- [ ] **T014** `[phone]` Check the failures, in the same install. → T012
      1. With songs of the SD card in a mix, eject it from Android's settings: the mix holds none of them and plays with no
         notice, or goes away if fewer than 10 are left. Put it back: they return (AC-4, NFR-3).
      2. Take the folders out of Blaster, which deletes no file, and open Home: For you is not there and nothing crashes.
         Add them again (AC-6).

      *Done when:* the user confirms both.
- [ ] **T015** `[phone]` Check that what was heard outlives a wiped library (NFR-1). Claude installs a throwaway build with the
      version of `LibraryDatabase` raised by one, then undoes that change with its exported schema and installs the real
      build again. Each install scans everything again, about 8 minutes. If T014 of spec `019` is still open, the same pass
      closes it. → T013, T014
      1. While the first scan reads songs, For you is not there; when it ends, it arrives.
      2. Because you played names a song heard before the wipe, and Favorites, the playlists, the last queue and History
         are as before.

      *Done when:* the user confirms both, and `git status` shows nothing left of the throwaway build.

### Group 6 — closing

- [x] **T016** `[docs]` Update `CLAUDE.md`: the new files in the table, `MockHome.kt` out of it, version 5 of `PlaylistDatabase` and
      that no older APK may be installed over it, and the current state. Add to `docs/pending.md` what is left open here,
      On repeat and Not heard in a while included: the first needs days of use, and the second 90. → T010
      *Done when:* both describe the code as it is.
- [ ] **T017** `[docs]` Walk the acceptance criteria in `spec.md`, tick each box seen holding, set `status: Implemented` on
      `spec.md` and `plan.md` and `status: Done` here. → T011, T012, T013, T014, T015, T016
      *Done when:* every box is ticked, AC-12 to AC-15 by a last run of `bin/build`, `bin/test` and `bin/lint`.

### Group 7 — opening a mix (spec 0.6.0, 2026-12-31)

- [x] **T018** `[docs]` Write REQ-17 and AC-16 in `spec.md` and take "Opening a mix to see its songs" out of its Out of Scope; in spec `002`, change
      REQ-58 and add REQ-92; correct AC-3 of spec `039`; and draw the screen in `docs/mockup/index.html`, with its line in the `README.md` there.
      *Done when:* no spec says that tapping a mix plays it, and the mockup shows the screen.
- [x] **T019** `[app]` Add the route `Mix` in `Navigation.kt` and `MixScreen` in `PlaylistScreen.kt`, over `PlaylistScreen` with no share button; open it
      from the card in `HomeScreen.kt` and draw it in `BlasterApp.kt` (REQ-17). → T018
      *Done when:* `bin/build`, `bin/test` and `bin/lint` exit 0, and `strings.xml` gains no string.
- [x] **T020** `[app]` See it on the emulator with Android 11, `bin/emulator start 30`, with 14 made-up songs (AC-16). → T019
      *Done when:* with music playing, tapping a mix shows its songs and the music goes on; tapping one plays the mix from it; back shows the same
      cards; and the log has no crash.
- [x] **T021** `[phone]` On Soundwave, over `adb` (Article XV). It was not done with T020: the phone was not connected. → T019
      1. The three checks of T020, with the user's music (AC-16).
      2. The screen in the dark theme and in Spanish.
      3. With a mix open, its songs out of reach leave the list, or the screen closes with fewer than 10 left (NFR-3). With the SD card, only
         the user can do it.

      *Done when:* the three are seen holding.
      *Seen on 2026-12-31: 1 on Soundwave over Wi-Fi, debug build. 2 and 3 on the emulator with Android 11, as Article XV keeps the phone's
      theme and language as they are; in 3 the files were deleted and the app entered again: with 12 songs left the list showed 12, with 9 the
      screen closed. The SD card is left in `docs/pending.md`.*
- [x] **T022** `[docs]` Update the state of `016` in `CLAUDE.md`, and leave in `docs/pending.md` what T021 could not check. → T021
      *Done when:* both describe the code as it is.

In T012, the mixes are played from their sheet since T019: tapping the card opens them.

## Blocked

Anything stopped on rather than worked around. Empty is the normal state; a non-empty entry is a
decision waiting for the user.

| Task | What blocked it | Needs |
| :-- | :-- | :-- |

A permission, dependency, component or string that the spec does not list always lands here
(the plan's Surface Freeze): it is never added from inside a task.
