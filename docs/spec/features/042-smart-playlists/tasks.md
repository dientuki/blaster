---
title: Smart Playlists — Tasks
last_updated: 2026-12-29
status: In Progress
---

# TASKS: Smart Playlists (`tasks.md`)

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

Spec `002` (REQ-18, REQ-20, REQ-55, REQ-58, REQ-61, REQ-71, REQ-82, REQ-83), the mockup and `docs/discovery.md` already say what this feature changes. "Details that a step must not get wrong" in `plan.md` is part of each
task of its step.

## Tasks

The code is in `app/src/main/java/com/dientuki/blaster/`, the tests in `app/src/test/java/com/dientuki/blaster/`. There is no `[build]` task: nothing of the build changes. The only fixture is `second_disc.opus`, which exists.

### Group 1 — the rules, pure Kotlin

- [x] **T001** `[app] [P]` Add `Song.found` in `Library.kt` and `LibraryBuilder.kt`: false when a scan no longer saw the file (AC-5).
      *Done when:* `bin/test` passes `LibraryBuilderTest` with a file that is gone (`found` false) beside one whose folder is disconnected (`found` true, not available).
- [x] **T002** `[app] [P]` Add the texts of `spec.md` to `values/` and `values-es/`, with the `many` form of the Spanish plurals, and the icons that `plan.md` lists, from `docs/mockup/smart-playlists.js`.
      *Done when:* `bin/build`, `bin/test` (with `TranslationTest`) and `bin/lint` exit 0.
- [x] **T003** `[app]` Write in `SmartRules.kt` the rule, `SmartFacts` and whether a song meets the rules (REQ-2 to REQ-5, REQ-12, REQ-13). With it, `SmartRulesTest.kt`. → T001
      *Done when:* `bin/test` passes `SmartRulesTest`: every comparison just inside and just outside its limit; any of and none of with the four genres of `second_disc.opus`; never heard; no genres; no year; "Unknown artist" in both languages; a
      genre that goes and comes back; a file gone against a card out; no rules; and a song that leaves "in the last 30 days" only because the clock moves (AC-9, AC-10).
- [x] **T004** `[app]` In `SmartRules.kt`, the five orders, the limit, the four examples, `needsHeard` and when two sets of rules are the same (REQ-6, REQ-17). → T003
      *Done when:* `bin/test` passes `SmartRulesTest`: each order with its ties and the first songs its limit takes; random equal with the same number, different with another, and with no other song moved when one leaves; each example as REQ-17
      says; and the same rules in another order count as the same (AC-10).

### Group 2 — what is saved

- [x] **T005** `[app]` In `PlaylistDatabase.kt`, the three tables, their DAOs, the next version (8, unless another spec took it) and its `AutoMigration`, with the exported schema (NFR-2, NFR-5). → T004
      *Done when:* `bin/test` passes `PlaylistMigrationTest` with the rows of the new version, among them a rule with several awkward names (AC-9).
- [x] **T006** `[app] [P]` Keep the two tables of the rules in `BackupCopy.kt` (REQ-14, NFR-6). → T005
      *Done when:* `bin/test` passes `BackupCopyTest`: Room opens the restored copy and finds a smart playlist with its rules, order and limit, and nothing that was heard nor counted.
- [x] **T007** `[app] [P]` Write `SmartPlaylists.kt`, `Listens.songs()` in `Listening.kt`, and in `BlasterApplication.kt` and `BlasterApp.kt` the container's entry, the two notices with their texts and the number of the random order (REQ-1, REQ-6, REQ-8, NFR-3,
      NFR-4). With it, `SmartPlaylistsTest.kt`. → T002, T005
      *Done when:* `bin/test` passes `SmartPlaylistsTest`: a rule refused by a trigger leaves nothing saved, keeps the earlier rules and tells the caller (AC-8); a name held by either kind is refused; what was heard that throws gives no songs, never "never
      heard", and one notice, only if a rule needs it; Favorites and a listen change the songs; and the random order holds until another opening (AC-10).

### Group 3 — the copies

- [x] **T008** `[app]` Write the smart playlists in the JSON copy, in `ExportCopy.kt` and `ExportShare.kt`, and read them in `ImportFile.kt` (REQ-16). → T007
      *Done when:* `bin/test` passes `ExportCopyTest` and `ImportFileTest`: there and back with every kind of rule, order and limit; with none, the text is what it is today; a word not known leaves only that playlist out; a field missing or of the
      wrong type refuses the file.
- [x] **T009** `[app]` Bring them back in `ImportCopy.kt` and in the transaction of `CopyImport` (REQ-16). → T008
      *Done when:* `bin/test` passes `ImportCopyTest` and `ImportFileTest`: the same one adds nothing; a name held by anything else gives " (2)"; a normal playlist of the copy whose name a smart one holds is renamed; importing twice adds nothing in each
      case; and a failure halfway saves nothing.
- [x] **T010** `[app] [P]` In `PlaylistImport.kt`, give a `.m3u8` called as a smart playlist the next free name, with no question (REQ-15). → T007
      *Done when:* `bin/test` passes `PlaylistImportTest` with that case, from the picker and from another app, and the earlier ones unchanged.

### Group 4 — the screens

- [x] **T011** `[app]` Write `SmartWords.kt`, a rule in words with its red part; and let `TwoLines`, `ListRow` and `OptionsSheet` take an icon before the second line, in `Components.kt` and `SongOptions.kt` (REQ-10). → T002, T004
      *Done when:* `bin/build`, `bin/test` and `bin/lint` exit 0.
- [x] **T012** `[app]` Show a smart playlist with `PlaylistScreen.kt`: the icon beside the count, the box with its rules, no handles and no "Remove from playlist", Delete, Export and the texts for no songs and for what was heard not read; with its route in
      `Navigation.kt` and `BlasterApp.kt` (REQ-9 to REQ-12, REQ-15; `002`, REQ-83). → T007, T011
      *Done when:* `bin/build`, `bin/test` and `bin/lint` exit 0. The box opens nothing until T017.
- [x] **T013** `[app]` In `PlaylistsScreen.kt`, both kinds in one list by name with their icons and covers; in `CollectionOptions.kt`, the options of a smart one, Rename and Delete working; and in `AddToPlaylist.kt`, the names checked against both kinds
      (REQ-1, REQ-10, REQ-11; `002`, REQ-18, REQ-61). → T012
      *Done when:* `bin/build`, `bin/test` and `bin/lint` exit 0, and the sheet to add a song reads only the playlists made by hand.
- [x] **T014** `[app] [P]` Count their covers as used in `HomeScreen.kt`, and count them in Backup, with Export possible with them alone, in `SettingsPages.kt` (REQ-16; `002`, REQ-20). → T008
      *Done when:* `bin/build`, `bin/test` and `bin/lint` exit 0, and no cover is deleted while the songs of one could not be worked out.
- [x] **T015** `[app]` Write `SmartRulesScreen.kt`: the title bar, the name, the cards, the count, the songs that meet the rules, Save and the dialog to discard; with its route and `Places.replaced` in `Navigation.kt` (REQ-1, REQ-7, NFR-1; `002`, REQ-82). → T012
      *Done when:* `bin/test` passes `PlacesTest`: the rules screen gives its place to the playlist's, or is only dropped when that one is right under it, also from another section. `bin/build` and `bin/lint` exit 0.
- [x] **T016** `[app]` Write `SmartRuleSheets.kt`: what to ask, the names with their field to search, the numbers with their usual values, favorite, and order and limit (REQ-2, REQ-4, REQ-6, REQ-13). → T015
      *Done when:* `bin/build`, `bin/test` and `bin/lint` exit 0, and a name that is no longer in the library is listed and can be unticked.
- [x] **T017** `[app]` Open the rules from every place: the sheet "New" of "+" with its examples, Edit rules, the box of the playlist, and the last option of an artist and of a genre, through `LibraryScreen.kt` (REQ-17; `002`, REQ-18, REQ-55, REQ-71). → T013, T016
      *Done when:* `bin/build`, `bin/test` and `bin/lint` exit 0.

### Group 5 — Home

- [x] **T018** `[app]` Write in `HomePlaylists.kt` the order, the minimum and the limit, and the class that counts, held by `BlasterApplication.kt`; a playlist deleted loses its count in the same transaction (REQ-19 to REQ-21, REQ-27, NFR-5, NFR-8). With it, `HomePlaylistsTest.kt`. → T007
      *Done when:* `bin/test` passes `HomePlaylistsTest` with every case that "Tests" of `plan.md` lists for it (AC-23, AC-24).
- [x] **T019** `[app]` Count a use in `playAll` and `shuffleAll` of `BlasterApp.kt`, told which playlist by Playlists and by the screens of one made by hand, a smart one and Favorites (REQ-22, NFR-9). → T013, T018
      *Done when:* `bin/build`, `bin/test` and `bin/lint` exit 0, and with nothing to play nothing is counted.
- [x] **T020** `[app] [P]` Add the section `Playlists` in `HomeSections.kt`, and its text under the name in the Home screen page of `SettingsPages.kt` (REQ-26). → T002, T014
      *Done when:* `bin/test` passes `HomeSectionsTest`: a choice saved before this section keeps its order and what was off, with Playlists on and last.
- [x] **T021** `[app]` Show the section on Home: the row of cards, its order kept in `BlasterApp.kt`, the options without Export or Delete, and Rename (REQ-18, REQ-23 to REQ-25, NFR-7; `002`, REQ-58). → T017, T019, T020
      *Done when:* `bin/build`, `bin/test` and `bin/lint` exit 0; the smart ones are worked out for Home only with the section on; and no other section waits for it.

### Group 6 — the checks

One installation for all, on Soundwave, with test songs only in `music dev` (Article XV).

- [ ] **T022** `[phone]` Over `adb`, the rules and the screens: steps 1, 2, 8, 9, 10, 13, 14 and 15 of "Verification" in `plan.md` (AC-1, AC-3, AC-12, AC-13, AC-15 to AC-21). → T021
      *Done when:* each is seen, and the screenshots match the mockup, in both themes and both languages. The phone's own language and theme are not changed for it: what Soundwave cannot change by itself is seen on the emulator.
- [x] **T023** `[phone]` Over `adb`, the songs that change and the copies: steps 3 to 7 of "Verification", and then step 17 (AC-2, AC-4 to AC-7, AC-11). → T009, T010, T022
      *Done when:* each is seen, the `.m3u8` read with `run-as` has the songs of the screen in their order, and `music dev` is as it was.
- [x] **T024** `[phone]` Over `adb`, the speed: steps 11 and 12 of "Verification", with a copy of Soundwave's database kept before and put back after (NFR-1, NFR-3). → T023
      *Done when:* the log gives each count under 300 ms and no underrun, and shows no line of smart playlists with the app away. If the whole library cannot be read by Soundwave, what was measured is said and the rest goes to `docs/pending.md`.
- [x] **T025** `[phone]` On the emulator with Android 11, step 16 of "Verification" (AC-22), and then a backup and its restore, as in spec `031`, then `bin/emulator stop` (REQ-14). → T021
      *Done when:* the update keeps the choice of Home; and after the restore the smart playlist is there with its rules, order and limit, and those about what was heard start from nothing.
- [ ] **T026** `[phone]` By the user: the card taken out and put back with a smart playlist open (REQ-12); by ear, that no music cuts while rules are edited (NFR-3); and by eye, that Playlists scrolls well on a release build. → T024
      *Done when:* the user reports each, or it is left in `docs/pending.md`.

### Group 7 — closing

- [x] **T027** `[docs]` In `CLAUDE.md`, add the new files to the layout, the new version of `PlaylistDatabase` and this spec to the current state. Tick it in `docs/roadmap.md`. In `docs/pending.md`, leave what is still open. → T025, T026
      *Done when:* the three agree with the code.
- [x] **T028** `[docs]` Walk the acceptance criteria in `spec.md` and tick each box seen holding, including AC-8 to AC-10, AC-14, AC-23 and AC-24 by a last run of `bin/build`, `bin/test` and `bin/lint`, with the permissions of the merged manifest equal to those of `master`; tick
      REQ-82 and REQ-83 in spec `002`. Set `status: Implemented` on `spec.md` and `plan.md` and `status: Done` here. → T027
      *Done when:* every box is ticked, or the open ones are in `docs/pending.md` and the spec stays `Approved`.

## Blocked

Anything stopped on rather than worked around. Empty is the normal state; a non-empty entry is a
decision waiting for the user.

| Task | What blocked it | Needs |
| :-- | :-- | :-- |

A permission, dependency, component or string that the spec does not list always lands here
(the plan's Surface Freeze): it is never added from inside a task.
