---
title: Library Decades — Tasks
last_updated: 2026-12-30
status: In Progress
---

# TASKS: Library Decades (`tasks.md`)

## Legend

| Marker | Meaning |
| :-- | :-- |
| `[app]` | Kotlin and resources under `app/`, with the tests that prove them. |
| `[phone]` | A check on the phone or the emulator. Claude drives Soundwave over `adb` within Article XV; what only the user can do says so. |
| `[docs]` | Prose only: `CLAUDE.md`, `docs/`, the feature's own files. |
| `[P]` | Independent of the other `[P]` tasks in the same group: may be done in any order. |
| `→ Tnnn` | Blocked by that task. |

"Check n" is that number in the Verification of `plan.md`. "The build passes" means that `bin/test`, `bin/lint` and `bin/build` exit 0.

## Tasks

### Group 1 — rules, without screens

- [x] **T001** `[app] [P]` Add the texts of `spec.md` to `values/strings.xml` and `values-es/strings.xml`, with the Spanish plural's form for millions (REQ-5, REQ-11, REQ-16).
      *Done when:* the build passes, with `TranslationTest`.
- [x] **T002** `[app]` Write `Decades.kt`: `Decade` and its key, `decadeOf`, the grouping, the order with "No year" last, `isOld` and the title, the cover, the three main genres, the songs heard most and the years of the smart playlist. `Library.kt` gains `decades` and `decade(key)`; `Mixes.kt` uses `decadeOf` (REQ-1 to REQ-3, REQ-5 to REQ-7, REQ-14). With it, `DecadesTest.kt`. → T001
      *Done when:* `bin/test` passes `DecadesTest`, with every case the plan lists for it, and `MixesTest` unchanged.
- [x] **T003** `[app] [P]` In `LibraryBuilder.kt`, a year of 0 is none and the album takes the next song's (REQ-4).
      *Done when:* `bin/test` passes in `LibraryBuilderTest` a `0000` alone and one followed by a song with a year.
- [x] **T004** `[app]` Test the decade of the real files: `compilation.opus` in the 2000s and `second_disc.opus` in the 2010s, read by the tag reader and built into a library (AC-16). → T002, T003
      *Done when:* `bin/test` passes it in `LibraryBuilderTest`.
- [x] **T005** `[app] [P]` In `Sorting.kt`, the places `Decades`, `DecadeArtists`, `DecadeAlbums` and `DecadeTracks`, with `startsBy`; in `GridChoice.kt`, `GridView.Decade`, a grid at first (REQ-7, REQ-9).
      *Done when:* `bin/test` passes in `SortingTest` what each new place offers and starts by, with those of before unchanged.

### Group 2 — the queue and the radio

- [x] **T006** `[app]` In `Radio.kt`, `RadioOrigin.OfDecade` and its text; in `QueueName.kt`, `OfDecade` and `DecadeRadio` with their titles; in `LastQueue.kt`, `QueueKind.DecadeRadio` at the end, saved and brought back (REQ-13, REQ-17). Until T007, its seed is `null`. → T002
      *Done when:* `bin/test` passes in `QueueNameTest` both names there and back, "No year" included, in both languages, and in `LastQueueTest` a decade's radio that comes back as one, and as an ordinary queue when the decade is gone; `app/schemas/` has no change.
- [x] **T007** `[app]` In `Radio.kt`, the radio of a decade: `parts` in the seed, what was heard as a parameter that is empty by default, the first song, the songs of the decade alone, and the others once the similar ones have all gone in (REQ-13). → T006
      *Done when:* `bin/test` passes in `RadioTest` every case the plan lists for it, asking for groups until none is left, and those of before unchanged.
- [x] **T008** `[app]` In `BlasterApp.kt` and `PlaybackService.kt`, give the seed what was heard; in the service it is a `Deferred` started as soon as the origin changes, apart from the job that adds songs, and a `null` is not kept (REQ-13). → T007
      *Done when:* `bin/test` passes in `PlaybackQueueTest` a decade's radio that goes on inside it, from the origin it had at the start though other songs are marked as heard in the middle; the other playback tests pass unchanged.

### Group 3 — screens

- [x] **T009** `[app]` In `LibraryScreen.kt`, `Tabs` as a `Layout` that scrolls, each tab as wide as its name and the rest shared, with the chosen one in view (NFR-5; `002`, REQ-5).
      *Done when:* the build passes.
- [x] **T010** `[app]` In `LibraryScreen.kt`, `Browser` takes the `GridView` it belongs to and the tab it opens on, takes each order by its tab and not by position, and uses `artistsWithin` for the artists of a genre. Nothing new is seen. → T005, T009
      *Done when:* the build passes, and `Browser` no longer uses `onBack` to tell where it is.
- [x] **T011** `[app]` Add `Tab.Decades` and what it asks for: its entries, order, search by the name on screen, fast scroll and selection in `LibraryScreen.kt`; its count in `SelectionBar.kt`; and the four tabs of always in `StatisticsScreen.kt` (REQ-6, REQ-7, REQ-15, REQ-16, NFR-2). → T002, T010
      *Done when:* the build passes, and `StatisticsScreen.kt` does not use `Tab.entries`.
- [x] **T012** `[app]` Add `Route.DecadeAlbums` and `DecadeScreen`, on Albums by year, "No year" with no headings, and its queues named by the decade (REQ-8 to REQ-10, REQ-17, NFR-1, NFR-4). → T006, T011
      *Done when:* the build passes, with a decade's route saved and restored in `PlacesTest`.
- [x] **T013** `[app]` In `CollectionOptions.kt`, `rememberDecadeOptions`, in the order of the decade's Albums; in `SmartRulesScreen.kt`, `RulesFor.decade`, absent for "No year" (REQ-11, REQ-12, REQ-14; `002`, REQ-91). → T008, T012
      *Done when:* the build passes.

### Group 4 — verification and docs

- [ ] **T014** `[phone]` Install, with the test files in `music dev`, and do checks 1 to 3 on Soundwave (AC-1 to AC-6, AC-8, AC-10, AC-14). → T013
      *Done when:* each is seen holding.
- [ ] **T015** `[phone]` Checks 4 to 6 on Soundwave: the radio, the search, and the queue after the process ends (AC-9, AC-11 to AC-13, REQ-17); each screen beside the mockup. The test files are removed at the end. → T014
      *Done when:* each is seen holding, and the log shows the radio's groups.
- [ ] **T016** `[phone]` On the emulator with Android 11: Spanish with the largest text, the light theme and a folder out of reach (AC-7, AC-15). → T014
      *Done when:* each is seen holding.
- [ ] **T017** `[phone]` The user: opening the app and the tab with the whole library, and by ear what a decade's radio brings (NFR-3). → T015
      *Done when:* the user confirms each; what is left goes to `docs/pending.md`.
- [ ] **T018** `[docs]` In `CLAUDE.md`, `Decades.kt` in the layout and the state of `047`; what is left open, in `docs/pending.md`. → T015, T016
      *Done when:* they describe the code as it is.
- [ ] **T019** `[docs]` Walk the acceptance criteria in `spec.md` and tick each one seen holding, AC-17 with the commands; tick REQ-90 and REQ-91 in spec `002`, except what it says of the header of `048`; set `status: Implemented` on `spec.md` and `plan.md` and `status: Done` here. → T017, T018
      *Done when:* no box is left open, or the feature stays open with what is missing in `docs/pending.md`.

## Blocked

Anything stopped on rather than worked around. Empty is the normal state; a non-empty entry is a
decision waiting for the user.

| Task | What blocked it | Needs |
| :-- | :-- | :-- |

A permission, dependency, component or string that the spec does not list always lands here
(the plan's Surface Freeze): it is never added from inside a task.
