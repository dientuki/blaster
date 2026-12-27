---
title: Spanish Translation — Tasks
last_updated: 2026-12-27
status: In Progress
---

# TASKS: Spanish Translation (`tasks.md`)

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

The code is in `app/src/main/java/com/dientuki/blaster/`, the tests in `app/src/test/java/com/dientuki/blaster/`. No fixture is
needed: the feature reads no tag. Every phone check is on Soundwave, the debug build. Changing the phone's language is the
user's alone (Article XV), so those checks are together in one sitting, T010 to T012.

### Group 1 — the texts and the build

- [x] **T001** `[app]` Write `app/src/main/res/values-es/strings.xml` from the tables of `spec.md`, in the order of the English file: 164 texts
      and 5 plurals with `one`, `many` and `other`. Mark with `translatable="false"` the 16 resources that the spec lists, and `app_name` in
      `app/src/debug/res/values/strings.xml` (REQ-1 to REQ-4, REQ-6).
      *Done when:* `bin/build` and `bin/lint` exit 0, a script finds every Spanish text equal to that of the spec, and no English text
      has changed.
- [x] **T002** `[build]` In `app/build.gradle.kts`, set `localeFilters` to `en` and `es`, and make errors of lint's checks for a missing or
      left over translation, a missing plural form and placeholders that do not match (NFR-4, NFR-5, NFR-7). → T001
      *Done when:* `bin/lint` exits 0; it fails and names the text when one Spanish text is taken out, and again when one `%s` is; both
      are put back (AC-12). `aapt2 dump configurations` of the debug APK, run in the container, lists no language but English and
      Spanish. If lint lets the missing `%s` through, stop: it goes to `Blocked`.
- [ ] **T003** `[app]` Write `TranslationTest.kt`, with the header of Article IX (REQ-6, NFR-5). → T001
      *Done when:* `bin/test` passes it: the same placeholders in both languages, each form of a plural included; no text missing or left
      over; "1 canción", "2 canciones" and "1.000.000 de canciones" in Spanish of Argentina (AC-8).

### Group 2 — the names of what has no name

- [x] **T004** `[app]` Write in `Language.kt` the languages of Blaster and how to read a text in all of them. `BlasterApplication.kt` holds
      `unknownArtists` and `unnamedArtists` in both; `SongOptions.kt` leaves out the unknown artist in either (REQ-3, NFR-2). → T003
      *Done when:* `bin/test` passes the case of `TranslationTest` where unknown artist and various artists have a different name in each language
      and all are known, and `bin/build` exits 0.
- [x] **T005** `[app]` In `LibraryBuilder.kt` and `Library.kt`, make the id of the album of a song with no album use the artist of the file, and
      `artist` find the unknown one by its name in either language (NFR-2). → T004
      *Done when:* `bin/test` passes the new cases of `LibraryBuilderTest`: the same id with the names of both languages, and `artist` with both
      names. The cases there were have no change.

### Group 3 — changing the language with Blaster open

- [x] **T006** `[app]` Watch the phone's languages in `BlasterApplication.kt`, build the library again in `LibraryStore.kt`, and rename the songs
      with no artist: in `nowPlaying` with no service, and in the player's queue in `PlaybackService.kt`, with one call and only when a
      name changes. `PlaybackBench.kt` learns songs with no artist and sources that take a new item in place (REQ-5, NFR-1, NFR-2). → T005
      *Done when:* `bin/test` passes `LanguageChangeTest`, with the header of Article IX: a shuffled queue that sounds shows "Artista
      desconocido" with the same order, song and position; the same with the service stopped; and a radio of the unknown artist saved in
      English comes back as a radio. The other playback tests pass with no change.
- [x] **T007** `[app]` Create both notification channels in `Language.kt`, when the app opens and on each change, and take that of the lock screen
      out of `LockScreenNotifier.kt`. Their ids, sound and importance stay (REQ-2, REQ-5). → T006
      *Done when:* `bin/test` passes the case of `LanguageChangeTest` that reads "Reproducción" and "Pantalla de bloqueo" after the change.
- [x] **T008** `[app]` Make `PlayerWidget.kt` draw again when the language changes, with the language as the `key` of its content. Read first the
      vendored `glance-appwidget-updates-and-memory` (REQ-2, REQ-5). → T006
      *Done when:* `bin/build`, `bin/test` and `bin/lint` exit 0, and the manifest, `gradle/` and `app/schemas/` have no change. What it shows
      is seen in T010.

### Group 4 — the phone

- [ ] **T009** `[phone]` In English, over `adb`: `bin/install`, then go through the screens, play, change song and lock screen channel included. Leave
      ready what T010 needs: a playlist "Favoritos" with two songs, some Favorites, a song with no artist or album (in `Music` on the SD
      card) in a queue that plays, and Soundwave's widget, which the user adds. → T002, T007, T008
      *Done when:* every text is as before, a screenshot of Artists is kept to compare, `bin/logcat` shows no crash, and the four things are there.
- [ ] **T010** `[phone]` The user changes the phone to Spanish of Argentina with that queue playing. → T009
      1. The music goes on; the app and the widget are in Spanish, and Android's settings list "Reproducción" and "Pantalla de bloqueo"
         (AC-4). The launcher's list of widgets says "Reproductor".
      2. The song with no tags says "Artista desconocido", its options offer neither artist nor album, and it is still in the queue (AC-6).
      3. "Favoritos" is there beside Blaster's, with its songs, and another one is refused with the text of the spec (AC-7, NFR-3).
      4. Closed from recents and opened: Favorites, the playlist, History and the queue at its position (AC-5).

      *Done when:* each is seen as the criterion says, and `bin/logcat` shows no crash.
- [ ] **T011** `[phone]` With the phone still in Spanish: → T010
      1. Every screen, sheet and dialog against the tables of the spec, in portrait and landscape, with no label cut (AC-1, AC-9, NFR-6).
         Artists in the same order and under the same headings as in T009, but for the unknown one (REQ-7).
      2. The descriptions of the buttons of Now playing, in a `uiautomator dump` (AC-10).
      3. The number of songs, with the same separator in Folders and in About (AC-8).
      4. **Phone locked**, music playing and Lock screen set to Blaster: "Deslizá para desbloquear" (AC-11).

      *Done when:* each is seen as the criterion says. A text that does not fit goes to `Blocked`: the spec is changed first.
- [ ] **T012** `[phone]` The user changes the language three more times: → T011
      1. Spanish of Spain or Mexico: the same text (AC-2).
      2. French first and Spanish second in the list: Spanish (REQ-1).
      3. French alone: all in English, dates aside (AC-3).

      *Done when:* each is seen, the phone is back in the user's language, and the test song and playlist are gone.

### Group 5 — closing

- [x] **T013** `[docs]` Amend Article VI through `/constitution`, with the user's yes: the interface is in English and Spanish, and a translation lives in
      `res/values-es/`. A PATCH, with its line in the Changelog. → T008
      *Done when:* the article no longer says that the language is not decided, and `version` and `last_amended` are changed.
- [ ] **T014** `[docs]` Take "not decided yet" out of specs `002` and `023`, the spec template, `docs/mockup/README.md` and `CLAUDE.md`, and add the two languages to
      the "Scope" of `docs/discovery.md`. In `CLAUDE.md`, also `Language.kt`, where the translation lives and the current state. Add to
      `docs/pending.md` what is left open. → T012, T013
      *Done when:* `grep -rni "not decided" docs CLAUDE.md` finds nothing about the language but this feature's own files, and
      both describe the code as it is.
- [ ] **T015** `[docs]` Run `bin/build`, `bin/test` and `bin/lint` (AC-13). Walk the acceptance criteria in `spec.md` and tick each box seen holding.
      With all of them ticked, set `status: Implemented` on `spec.md` and `plan.md` and `status: Done` here. → T014
      *Done when:* every box is ticked, or what is left is in `docs/pending.md` and the spec stays `Approved`.

## Blocked

Anything stopped on rather than worked around. Empty is the normal state; a non-empty entry is a
decision waiting for the user.

| Task | What blocked it | Needs |
| :-- | :-- | :-- |
| T003 | Android 11 has no `many` plural form for Spanish (its CLDR predates it), so a million songs reads "1.000.000 canciones", not "1.000.000 de canciones" (REQ-6). `TranslationTest > counts a million songs in Spanish of Argentina` fails; every other test passes. The `many` items are in `values-es/` and newer Android would use them. | The user chooses: (a) accept it on Android 11: REQ-6 and T003 say so and the test expects "1.000.000 canciones"; or (b) amend the spec and plan to add a string per plural for the exact millions, chosen in code. |

T009 is half done: in English on Soundwave on 2026-12-27, Home, Library, Settings, playing, next and Now playing read as before,
the channels are "Playback" and "Lock screen", and no crash. What T010 needs was not left ready: see `docs/pending.md`.

A permission, dependency, component or string that the spec does not list always lands here
(the plan's Surface Freeze): it is never added from inside a task.
