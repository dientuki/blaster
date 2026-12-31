---
title: Collection Header — Tasks
last_updated: 2026-12-30
status: Draft
---

# TASKS: Collection Header (`tasks.md`)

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

It goes after `047`: every task takes its code as done.

### Group 1 — the drawn covers

- [x] **T001** `[app]` Draw `cover_missing_album.xml` and `ic_song.xml` from the mockup, and give `Cover` its `missing`, the note unless said, for loading, none and unreadable; `CoverEntry`, `OptionsSheet` and `PlaylistCover` pass it on (REQ-14, REQ-15).
      *Done when:* the build passes, and nothing looks different yet.
- [x] **T002** `[app]` Ask for the disc for albums, artists, genres and decades in `LibraryScreen.kt`, `AlbumScreen.kt`, `AlbumInfoScreen.kt`, `HomeScreen.kt`, `StatisticsScreen.kt`, their sheets and that of a selection of them (REQ-14). → T001
      *Done when:* the build passes, and `Covers.kt`, `CoverFade.kt` and `SettingsPages.kt` have no change.

### Group 2 — rules, without screens

- [x] **T003** `[app]` Keep in `Group` the order its cover is chosen in, `coverOrder`, with a decade's newest first (REQ-8).
      *Done when:* `bin/test` passes in `LibraryTest` that of an artist with an album of their own and a compilation, and that of a genre; and in `DecadesTest`, that of a decade.
- [x] **T004** `[app]` Write `HeaderRules.kt`: the size for a place, where it settles, whether a list is short, `smallRow`, the years of some albums, and the covers that come out, with `firstCovers` (REQ-2, REQ-4 to REQ-6, REQ-8, REQ-10, NFR-5). With it, `HeaderRulesTest.kt`. → T003
      *Done when:* `bin/test` passes `HeaderRulesTest`, with every case the plan lists for it (AC-16).
- [x] **T005** `[app] [P]` In `CollectionOptions.kt`, take `songsToPlay` out of the options of an artist, a genre and a decade: the songs, their order and the name of the queue (REQ-3).
      *Done when:* the build passes, and each sheet uses it.

### Group 3 — the header upright

- [x] **T006** `[app]` Add `year_range` in both languages and write in `ShrinkingHeader.kt` the header for a given size: the large cover scaled in `graphicsLayer`, the text that fades, the three buttons, the round Play, the counts and the three covers with their times, at once with the effects off; dimmed with nothing to play, and what TalkBack reads (REQ-2, REQ-3, REQ-7 to REQ-10,
      NFR-2, NFR-3, NFR-5, NFR-6). → T004, T005
      *Done when:* the build passes, with `TranslationTest`, and the size is read only in layout and drawing.
- [x] **T007** `[app]` Write `UnderHeader`, and give `Catalog` the height of its first item and the room beyond the end, `FastScroll` its end and one entry less, and `RefreshBox` its lower place (REQ-4 to REQ-6). → T006
      *Done when:* the build passes, and Library and History pass none of the new parameters.
- [x] **T008** `[app]` Use them in `ArtistAlbumsScreen`, with the settling, the short list and the place kept, and dimmed while selecting (REQ-1, REQ-4 to REQ-7, REQ-12, NFR-4). → T007
      *Done when:* the build passes.
- [ ] **T009** `[phone]` Install, and look at an artist with many albums and one with few on Soundwave: check 1 for an artist, and `gfxinfo` while scrolling (AC-3, AC-4, NFR-1). → T008
      *Done when:* it shrinks and grows with the finger, settles, and a short list stays large; what stutters is fixed before going on.
- [x] **T010** `[app]` Use them in `Browser` for a genre and a decade: the tabs under the header, a size per tab with no motion on changing, no header while searching, and dimmed while selecting (REQ-1, REQ-6, REQ-11, REQ-12; `002`, REQ-26). → T009
      *Done when:* the build passes, and Library's own bar still slides away.

### Group 4 — landscape

- [x] **T011** `[app]` Give `TitleBar` its slot between the name and the buttons, and in landscape put there the small header, still and with its covers out, for the three screens; only the tabs slide away, and a selection leaves them as they are (REQ-12, REQ-13). → T010
      *Done when:* the build passes.

### Group 5 — verification and docs

- [ ] **T012** `[phone]` Checks 1 to 3 on Soundwave: the sizes, the tabs, the buttons and the covers of the three screens (AC-1 to AC-6, AC-14). → T011
      *Done when:* each is seen holding.
- [ ] **T013** `[phone]` Checks 4 to 6 on Soundwave: search, selection, landscape, the disc in every place, an unreadable cover, the effects off and the accessibility tree (AC-7 in English, AC-8 to AC-11, AC-13, AC-15, NFR-6); each screen beside the mockup. The test files are removed at the end. → T012
      *Done when:* each is seen holding.
- [x] **T014** `[phone]` On the emulator with Android 11: Spanish and the largest text, Android's animations off, a folder out of reach and the light theme (AC-7, AC-12, AC-13, NFR-5). → T012
      *Done when:* each is seen holding.
- [ ] **T015** `[phone]` The user: smoothness in their largest genre and decade on a release build, that no music cuts, TalkBack and the SD card (NFR-1, NFR-3, NFR-6). → T013
      *Done when:* the user confirms each; what is left goes to `docs/pending.md`.
- [x] **T016** `[docs]` In `CLAUDE.md`, the two new files in the layout and the state of `048`; what is left open, in `docs/pending.md`. → T013, T014
      *Done when:* they describe the code as it is.
- [ ] **T017** `[docs]` Walk the acceptance criteria in `spec.md` and tick each one seen holding, AC-17 with the commands; tick REQ-89, and what is complete of REQ-10, REQ-27, REQ-47, REQ-55, REQ-69, REQ-71 and REQ-91, in spec `002`; set `status: Implemented` on `spec.md` and `plan.md` and `status: Done` here. → T015, T016
      *Done when:* no box is left open, or the feature stays open with what is missing in `docs/pending.md`.

## Blocked

Anything stopped on rather than worked around. Empty is the normal state; a non-empty entry is a
decision waiting for the user.

| Task | What blocked it | Needs |
| :-- | :-- | :-- |

A permission, dependency, component or string that the spec does not list always lands here
(the plan's Surface Freeze): it is never added from inside a task.
