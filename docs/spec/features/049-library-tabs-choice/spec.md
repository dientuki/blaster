---
title: Library Tabs Choice
spec_version: 0.1.0
created_at: 2026-12-30
last_updated: 2026-12-30
status: Approved
---

# SPEC: Library Tabs Choice (`spec.md`)

## Context & Goal

Library has five tabs since spec `047`: Artists, Albums, Genres, Decades and Tracks. They are the same for everyone and in the same order, and Library always opens on Artists. Whoever never browses by genre or by decade still has those tabs in the way, and whoever lives in Albums has to change tab each time the app is opened.

Home already solves the same problem: a page of Settings turns its sections on and off and orders them (`023`). Once this ships, that page also holds the tabs of Library. The user does not want Settings to become more complex, so it gains no row: the row "Home screen" becomes "Home and Library", and its page has two tabs at the top, one for each, shown one at a time.

The user asked for this on 2026-12-30 and chose that shape over a page of its own for Library, and over both lists one under the other. It is not in the "Scope" of `docs/discovery.md`, so it **widens it**; that list gains "The tabs of Library shown, and their order, chosen in Settings".

Before the plan is carried out, what the screens show is written in spec `002` (REQ-2, REQ-5 and REQ-20, and its table of texts) and drawn in `docs/mockup/`, as Article XIV asks. This spec keeps how it behaves.

## Requirements

### Functional Requirements

**The page in Settings**

- [ ] **REQ-1 (One row)**: Settings must have no more rows than before. "Home and Library" must take the place of "Home screen", in Appearance, and say under it how many sections of Home and how many tabs of Library are on.
- [ ] **REQ-2 (Two tabs)**: Its page must have two tabs, Home and Library, and show the list of one at a time. It must open on Home, and keep the tab in view when the phone is turned.
- [ ] **REQ-3 (Same controls)**: The list of Library must work as that of Home does: a switch for each tab and a handle to drag it to its place. Nothing has to be confirmed.
- [ ] **REQ-4 (Home as it was)**: The list of Home must keep its rules (`023`), all its sections may still be off, and what the user had chosen must hold.

**The tabs of Library**

- [ ] **REQ-5 (Which and in which order)**: Library must show only the tabs that are on, in the order given with the handles. A tab turned off keeps its place in that order. At first the five are on, in the order of today: Artists, Albums, Genres, Decades, Tracks.
- [ ] **REQ-6 (Where it opens)**: Library must open on the first tab that is on. There is no other choice for it.
- [ ] **REQ-7 (At least one)**: The last tab that is on must not be possible to turn off: its switch is dimmed while it is the only one. It can still be moved.
- [ ] **REQ-8 (Only one)**: With a single tab on, Library must not show the row of tabs, and the list must take its room. The rest stays: title bar, search, sort, grid or list, and the bar of a scan.
- [ ] **REQ-9 (The tab in view)**: Library remembers the tab the user left (`029`). If that tab is still on, returning must show it, at its place, wherever it is now in the order. If it was turned off, Library must show the first one that is on. An artist, album, genre or decade left open in Library must stay open, and going back from it must follow the same rule.
- [ ] **REQ-10 (At once and for good)**: A change must be there the next time Library is seen, and hold after the app is closed, updated or its process ends.
- [ ] **REQ-11 (Only what is seen)**: Turning a tab off must change only the row of tabs. Its order must be as it was when it is turned on again, and grid or list goes on being one choice for all the tabs of Library (`002`, REQ-49). The tabs inside a genre or a decade must not change, and a genre or a decade must still open from anywhere else that leads to it.

### Non-Functional & Operational Requirements

- [ ] **NFR-1 (No flash)**: Library must never show, even for a moment, a tab that is off, the order at first when another was chosen, or a first tab that is not the user's.
- [ ] **NFR-2 (Another version's choice)**: A saved choice that names a tab this version does not have, or lacks one that it has, must still be read: the unknown one is ignored, and the new one is on, after the rest. A choice that cannot be read, or that leaves no tab on, counts as none.
- [ ] **NFR-3 (Upgrade)**: Installing this must keep every other choice of Settings, the folders, Favorites, the playlists and what was heard.
- [ ] **NFR-4 (Backup)**: The choice must be in Android's automatic backup, like the others of Settings (`031`).
- [ ] **NFR-5 (Larger text)**: The row of Settings, the two tabs and both lists must be readable and reachable in English and Spanish, also with the largest text of Android, in portrait and landscape.

## Android Surface Delta

None.

## User-Facing Text

These already exist: `nav_home` and `nav_library` for the two tabs; `tab_artists`, `tab_albums`, `tab_genres`, `tab_decades` and `tab_tracks` for the list; `home_drag_hint` under the list of Home; and `playlist_move_song`, what TalkBack says of a handle.

| Resource name | English | Spanish | Shown when |
| :-- | :-- | :-- | :-- |
| `settings_home_library` | `Home and Library` | `Inicio y Biblioteca` | Settings row and title of its page. Replaces `settings_home_screen` |
| `home_sections_count` | `%d section` / `%d sections` | `%d sección` / `%d secciones` | First half of the text under the row (plural). Replaces `home_sections_shown` |
| `library_tabs_count` | `%d tab` / `%d tabs` | `%d pestaña` / `%d pestañas` | Second half of the text under the row (plural) |
| `settings_home_library_summary` | `%1$s, %2$s` | `%1$s, %2$s` | Under the row: "5 sections, 4 tabs" |
| `library_drag_hint` | `Drag a tab to change its order. Library opens on the first one, and at least one stays on.` | `Arrastrá una pestaña para cambiar su orden. Biblioteca se abre en la primera, y siempre queda al menos una.` | Under the list of Library |

In Spanish, the plurals also need the form for millions, as the others have (`030`).

No new failure reaches the user: a choice that cannot be read counts as none (NFR-2), and one that cannot be saved behaves as that of Home does.

## Data Model Changes

None. The choice goes with the others in DataStore, not in Room.

## Acceptance Criteria

On the phone, everything is done on Soundwave (Article XV).

- [ ] **AC-1**: Given Settings, then it has as many rows as before, and "Home and Library" says "5 sections, 5 tabs" with everything on; when Genres is turned off, then it says "5 sections, 4 tabs".
- [ ] **AC-2**: Given the page of Home and Library, when it is opened, then it shows the list of Home; when Library is tapped, then it shows the five tabs instead; when the phone is turned, then it is still on Library.
- [ ] **AC-3**: Given Genres and Decades turned off, when Library is opened, then it shows Artists, Albums and Tracks; when Genres is turned on again, then it is back in its place, with the order it had.
- [ ] **AC-4**: Given Albums dragged to the top, when the app is closed from recents and Library is opened, then Albums is the first tab and the one in view, and no other tab or order is seen while it loads.
- [ ] **AC-5**: Given only Albums on, then its switch is dimmed and tapping it does nothing; when Library is opened, then there is no row of tabs, and search, sort and grid or list work.
- [ ] **AC-6**: Given Library left on Tracks, when Tracks is moved to the top and the user returns, then Tracks is in view at the same place; when it is turned off and the user returns, then the first tab that is on is in view, with no crash.
- [ ] **AC-7**: Given a genre open in Library, when Genres is turned off and the user returns, then the genre is still open with its three tabs; when the user goes back, then Library shows the first tab that is on.
- [ ] **AC-8**: Given sections of Home ordered and turned off in the version before, when this one is installed over it, then Home and its list are as they were, the five tabs of Library are on, and the other choices of Settings hold.
- [ ] **AC-9 (failure)**: `bin/test` passes tests of a saved choice of tabs with an unknown one, with one missing, repeated, empty, of nonsense and with all of them off, each read as NFR-2 says, and of the last tab on refusing to be turned off.
- [ ] **AC-10 (failure)**: Given only Decades on and no folders, when Library is opened, then it says there are no folders and offers Add folder, as every tab does (`002`, REQ-44).
- [ ] **AC-11**: Given the phone in Spanish with the largest text, when Settings and both lists are seen, then nothing is cut or out of reach. *On the emulator.*
- [ ] **AC-12**: `bin/build`, `bin/test` and `bin/lint` exit 0.

## Out of Scope

- **The tabs of a genre, of a decade and of Statistics.** They are few, and each belongs to its screen.
- **The sections of the bottom bar.** Home, Library, Playlists and Settings are always there.
- **Choosing the first tab apart from the order.** The first one that is on is enough; another choice would complicate Settings.
- **Hiding or moving a tab from Library itself**, such as by holding it. Nobody would find it, and Settings already does it.
- **Another way to what a hidden tab offers.** With Tracks off, the whole library is no longer shuffled from there (`034`), and the search of Library does not look for songs (`022`). Turning the tab on brings both back.
- **New tabs.** Each would come with its own spec, and be on at first (NFR-2).
