---
title: Settings Screen
spec_version: 0.1.0
created_at: 2026-12-25
last_updated: 2026-12-25
status: Draft
---

# SPEC: Settings Screen (`spec.md`)

## Context & Goal

Settings grew one row at a time, each brought by another spec: History, Folders, Lock screen, Crossfade with
its duration and "Off for albums", and Rescan library. They are one list with no groups, places to go mixed
with choices. The user finds the screen incomplete, on 2026-12-25.

It also leaves things unsaid. After a scan it counts the files that could not be read, but not which ones, so
the user cannot fix them. Nothing says which version is installed, though the app is installed by hand. And
Favorites and the playlists exist only inside the app: uninstalling it, or losing the key it is signed with,
loses them.

Once this ships, Settings is grouped, and holds what is decided below. The Settings screen is in the "Scope"
of `docs/discovery.md` with only its place delivered by spec `002`. **The copy of the playlists would widen
that scope**, and the theme reverses a line of "Out of Scope" in `002`.

[NEEDS CLARIFICATION: what did you miss when you called it incomplete? REQ-3 to REQ-10 are proposals: which
ones stay, and is there anything else?]

The interface belongs in spec `002` (Article XIV: REQ-20, REQ-33 and REQ-59). While this is a draft, what is
proposed for it is written here; once decided, it moves there, with the mockup, before this is approved.

## Requirements

### Functional Requirements

**The screen**

- [ ] **REQ-1 (Groups)**: The rows must be under headings: Library (Folders, Rescan library, files that could
      not be read), Playback (Crossfade), Appearance (Lock screen, theme), Playlists (copy) and About.
      [NEEDS CLARIFICATION: these groups, in this order? One screen, or one screen per group?]
- [ ] **REQ-2 (What is there stays)**: Every row of today must go on doing the same, and no choice already made
      may be lost. [NEEDS CLARIFICATION: does History stay in Settings? It is a list of music and not a
      setting; it could open from Recently played on Home, or from Playlists.]

**Files that could not be read** (proposal)

- [ ] **REQ-3 (The list)**: When a scan leaves files unread, their row must open a list with the name of each,
      its folder and the path inside it. Only those of connected folders are listed, as they are counted today.
- [ ] **REQ-4 (Up to date)**: A file that a later scan reads, or no longer finds, must leave the list. With none
      left, the row must not be there. [NEEDS CLARIFICATION: is the name enough, or must it say why it could
      not be read? The reason is not kept today.]

**A copy of Favorites and playlists** (proposal)

- [ ] **REQ-5 (Export)**: The user must be able to save Favorites and all the playlists to one file, choosing
      where with Android's own screen. It must never be written by itself.
      [NEEDS CLARIFICATION: Article II forbids writing in a library folder, and its Check forbids
      `openOutputStream` anywhere in the app, so saving to a place the user chooses needs an amendment first.
      Sharing the file to another app, through Android's share sheet, may avoid it. Which one?]
- [ ] **REQ-6 (Import)**: The user must be able to choose such a file and bring back what it holds. A song that
      is not in the library must be kept in its place, and shown once it appears.
      [NEEDS CLARIFICATION: with playlists already there, does it replace them all, or add those missing?
      What happens with two of the same name?]
- [ ] **REQ-7 (What it holds)**: [NEEDS CLARIFICATION: only Favorites and playlists, or also History and the
      choices of Settings? Songs are remembered by the path of their file, so a copy brought to another phone
      or folder would not find them: is it enough that it works on the same phone?]
      [NEEDS CLARIFICATION: it is much larger than the rest: does it deserve a spec of its own?]

**Theme** (proposal)

- [ ] **REQ-8 (Choice)**: The user must be able to choose System, the one at first, Light or Dark. It must apply
      at once and be remembered. The lock screen and the widget stay dark.
      [NEEDS CLARIFICATION: do you want it? Today the app follows the system.]

**About** (proposal)

- [ ] **REQ-9 (Version)**: Must show the name and version of the installed app.
      [NEEDS CLARIFICATION: the version has always been 0.1.0, so today it would tell no two builds apart. Must
      it also show the date of the build or its commit?]
- [ ] **REQ-10 (Library in figures)**: Must show how many songs, albums, artists and genres the library holds.
      [NEEDS CLARIFICATION: also total duration and size? Do they belong here, or is this unnecessary?]

### Non-Functional & Operational Requirements

- [ ] **NFR-1 (Upgrade)**: Installing this must keep the folders, the choices, Favorites, the playlists and
      what was heard.
- [ ] **NFR-2 (Large text)**: With the largest text size of Android, every row must be readable and reachable.
- [ ] **NFR-3 (Bad copy)**: Importing a file that is damaged, or is not a copy made by Blaster, must change
      nothing and say so. An import must be whole or not happen at all.

## Android Surface Delta

None expected. If REQ-5 shares the file through another app, the manifest gains a `FileProvider` (Article VII).

| Kind | Change | Article |
| :-- | :-- | :-- |
| Permission | None: Android's own screens give access to the one file chosen | II |
| Component | `FileProvider`, only if REQ-5 is decided by sharing | VII |
| Dependency | None | X |
| Minimum API | Nothing above API 30 | IV |

## User-Facing Text

Proposed; it moves to spec `002` once decided. Strings of today's rows do not change.

| Resource name | Text | Shown when |
| :-- | :-- | :-- |
| `settings_group_library` | `Library` | Heading |
| `settings_group_playback` | `Playback` | Heading |
| `settings_group_appearance` | `Appearance` | Heading |
| `settings_group_playlists` | `Playlists` | Heading |
| `settings_group_about` | `About` | Heading |
| `settings_unreadable` | `Files that could not be read` | Row and screen title of REQ-3 |
| `settings_export` | `Export playlists` | Row of REQ-5 |
| `settings_import` | `Import playlists` | Row of REQ-6 |
| `export_done` | `Playlists exported.` | Notice |
| `export_failed` | `The playlists could not be exported.` | Failure of REQ-5 |
| `import_done` | `Playlists imported.` | Notice |
| `import_failed` | `This file could not be imported. Nothing was changed.` | Failure of NFR-3 |
| `settings_theme` | `Theme` | Row of REQ-8 |
| `theme_system` | `System` | Choice of REQ-8 |
| `theme_light` | `Light` | Choice of REQ-8 |
| `theme_dark` | `Dark` | Choice of REQ-8 |
| `settings_version` | `Version` | Row of REQ-9 |

## Data Model Changes

None. Showing why a file could not be read (REQ-4) would add a column to the unreadable files, in the library
database, wiped on upgrade (Article VIII on hold).

## Acceptance Criteria

- [ ] **AC-1**: Given Settings, then every row is under its heading, and History, Folders, Lock screen, Crossfade
      and Rescan library do what they did.
- [ ] **AC-2**: Given choices made in the previous version, when this one is installed over it, then they hold.
- [ ] **AC-3 (failure)**: Given `broken.mp3`, a text file, in a library folder, when a scan ends, then Settings
      lists it with its folder; when it is removed by hand and a scan ends, then the row is gone.
- [ ] **AC-4**: Given Favorites and two playlists, when they are exported, one is deleted and the file is
      imported, then all are as before, in the same order.
- [ ] **AC-5 (failure)**: Given a photo chosen as the file to import, then the notice says it could not be
      imported and the playlists are unchanged.
- [ ] **AC-6**: Given Dark chosen with the system in light, then the app turns dark at once, and is dark when it is
      closed and opened.
- [ ] **AC-7**: Given About, then the version is that of the installed APK.
- [ ] **AC-8**: `bin/build`, `bin/test` and `bin/lint` exit 0, with tests of a copy read back equal to what was
      saved, and of a damaged one.

## Out of Scope

- **Choosing the UI language.** Not decided yet (Article VI).
- **What Crossfade and Lock screen do.** Specs `017` and `002`; here they only get their place.
- **A setting for each thing that has a value inside the app**, such as the sizes of the rows of Home. A row
  enters when somebody needs it (Article X).
- **Equalizer, sleep timer, playback speed.** Features of their own, each with its spec.
- **Reading Perceptor's `.m3u8` playlists.** An entry of its own in the roadmap.
