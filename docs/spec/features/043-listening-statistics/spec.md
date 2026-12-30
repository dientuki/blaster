---
title: Listening Statistics
spec_version: 0.2.0
created_at: 2026-12-29
last_updated: 2026-12-29
status: Approved
---

# SPEC: Listening Statistics (`spec.md`)

## Context & Goal

Blaster has kept each time a song was heard since `016`, only to make mixes. History shows the last songs, once each. The user cannot see what they listened to most this month, which
artist, nor which genre, although the data is already on the phone.

Once this ships, a screen shows what was heard most in a period. Nothing leaves the phone: other services give this in exchange for knowing what one listens to.

The user decided on 2026-12-29 to widen the "Scope" of `docs/discovery.md` with it. `docs/roadmap.md` puts it after publishing.

## Requirements

"Heard" means what `016`, REQ-9, says: half of the song has sounded. A song repeated counts each time. What is marked as decided was decided by the user on 2026-12-29.

### Functional Requirements

**What is counted**

- [x] **REQ-1 (Period)**: The user must be able to choose a month, a year or all time, and to go back to any month or year since the first time a song was heard. It must open in the current month.
- [x] **REQ-2 (Total)**: For the period, it must show how many times songs were heard. It must show no time: how long each one sounded is not kept. Decided.
- [x] **REQ-3 (Most heard)**: It must list the artists, albums, genres and songs heard most in the period, most first, up to 50 of each. Between two heard as often, the one heard last goes first.
- [x] **REQ-4 (Several values)**: A song with several artists or genres must count once for each of them. So their counts add up to more than the total, and no percentage may be shown.
- [x] **REQ-5 (Open and play)**: Tapping an artist, an album or a genre must open its screen, and tapping a song must play it, as History does.
- [x] **REQ-6 (List or chart)**: The top of the screen must be a list or a chart, as the user chooses, and the choice must be kept after the app is closed. Changing it must change neither the period nor the tab. Decided.
- [x] **REQ-7 (With nothing)**: With nothing heard in the period, the screen must say so.
- [x] **REQ-8 (Up to date)**: What is heard must show the next time the screen is opened, at the latest.

**Files that move or go away**

- [x] **REQ-9 (A file that moved)**: The times a song was heard must follow it when its file is moved or renamed. Once a scan has ended, if the path of what was heard is lost and the library has a song, available at that
      moment, with the same title, the same artists and the same album, those times must count for that song, added to its own. If several match, one with the same file name goes first, and the same one must be
      chosen every time, as in `035`, REQ-8. Decided.
- [x] **REQ-10 (When a path is lost)**: A path is lost when a scan of its folder no longer finds the file, or when its folder is not among the user's. A card that is out or a folder out of reach does not lose any: its
      songs must not be given to others.
      *Seen on the emulator with Android 11, 2026-12-30.*
- [ ] **REQ-11 (It stays followed)**: A song already followed must stay so after a wiped or rescanned library. One whose library was wiped before a scan could see the change cannot be followed: only the path of what was heard is
      kept, and the library is where its title, artists and album come from.
- [x] **REQ-12 (Only what was heard)**: Following must reach what the mixes (`016`) read, since it is the same record. Favorites, the playlists, the last queue and History must not change.
- [x] **REQ-13 (Songs that are gone)**: A song heard that cannot be played and was not found elsewhere must be greyed among the songs, and must count in the total. While it is in Library, greyed, it must count for its
      artists, album and genres too. Otherwise it must count for none of them, and with nothing known of it, it must be shown by its file name.

### Non-Functional & Operational Requirements

- [ ] **NFR-1 (Fast)**: With 100,000 times heard and 5,941 songs, changing the period must show its lists within 500 ms, without stutter.
- [x] **NFR-2 (Private)**: Nothing may leave the phone (Article III), and it stays out of Android's backup, as what was heard does today (`031`).
- [ ] **NFR-3 (Playback first)**: Opening it, or following songs after a scan, must cut no music.
- [x] **NFR-4 (Failure)**: If what was heard cannot be read, the screen must say so. It must not look like having heard nothing. If following a song cannot be saved, nothing must be lost and it must be tried again after the
      next scan.
- [x] **NFR-5 (Dates)**: Months and years must follow the phone's calendar and time zone.
- [x] **NFR-6 (No time lost)**: Following must neither drop nor repeat any time a song was heard: the total of every period must be the same before and after.

## Interface

What the screen shows is in spec `002`, REQ-84, with what changed for it in REQ-20, and in `docs/mockup/settings.html`, where it works, as Article XIV asks. The user chose it on 2026-12-29: from three sketches, the one page of the
first, the tabs and bars of the second and, in a chart, the months of the third. It is reached only from Settings: a row in Home adds nothing, and History is another thing, what was heard before.

## Android Surface Delta

None. No permission, component, dependency or call above API 30. The columns and the bars need no library (Article X).

## User-Facing Text

Artists, Albums, Genres, Tracks and "Show as list" use texts that exist (`tab_artists`, `tab_albums`, `tab_genres`, `tab_tracks`, `action_show_list`). The names of the months come from the phone's language.

| Resource name | English | Spanish | Shown when |
| :-- | :-- | :-- | :-- |
| `stats_title` | `Statistics` | `Estadísticas` | Settings row and screen title |
| `stats_this_month` | `%,d time heard this month` / `%,d times heard this month` | `%,d vez escuchada este mes` / `%,d veces escuchadas este mes` | Settings, under Statistics (plural) |
| `stats_show_chart` | `Show as chart` | `Ver como gráfico` | Spoken: the button, while in list |
| `stats_month` | `Month` | `Mes` | Period |
| `stats_year` | `Year` | `Año` | Period |
| `stats_all` | `All time` | `Siempre` | Period, and button of the chart |
| `stats_by_year` | `By year` | `Por año` | Chart with All time, in place of the year |
| `stats_earlier` | `Earlier` | `Anterior` | Spoken: arrow to the period before |
| `stats_later` | `Later` | `Siguiente` | Spoken: arrow to the period after |
| `stats_heard` | `%,d time heard` / `%,d times heard` | `%,d vez escuchada` / `%,d veces escuchadas` | Total of the period (plural) |
| `stats_times` | `%,d time` / `%,d times` | `%,d vez` / `%,d veces` | Spoken: the number of a row and of a column (plural) |
| `stats_empty` | `Nothing heard in this period.` | `No escuchaste nada en este período.` | REQ-7 |
| `stats_failed` | `What you have heard could not be read.` | `No se pudo leer lo que escuchaste.` | Failure of NFR-4 |

`smart_heard_failed` of `042` has the same words as `stats_failed`: whichever is built second uses the text of the first.

## Data Model Changes

No new entity and no new field. What is kept of each time a song was heard stays as it is: its path and its moment. Following a song (REQ-9) changes that path, in the `playlists` database.

## Acceptance Criteria

On the phone, everything is done on Soundwave, with test songs in `music dev` (Article XV).

- [x] **AC-1**: Given a song heard three times and another once, when Statistics opens, then the first is above the second with a longer bar, and the total is 4.
- [x] **AC-2**: Given a song with two artists and three genres heard once, then each of the five has 1, and the total is 1.
- [x] **AC-3**: When an artist, an album and a genre of the lists are tapped, then the screen of each opens; when a song is tapped, then it plays.
- [x] **AC-4**: Given a song heard twice, when its file is moved to another folder of `music dev` and renamed, and the scan ends, then the song has its 2 times under its own title and can be played, and the total has not changed.
- [x] **AC-5 (failure)**: Given a song heard and then taken out of `music dev`, when it is scanned, then the song is greyed, does nothing when tapped, and the total has not changed.
- [x] **AC-6**: Given a new install, when Statistics opens, then it says that nothing was heard, and Settings says nothing under its row.
- [x] **AC-7**: Given a month and the Genres tab chosen, when the button at the right of the title is tapped, then the top changes, its icon too, and the month and the tab are the same. After the app is force-stopped, the top is as it was left.
- [x] **AC-8**: Given the chart, when a month is tapped, then the lists are of that month; when it is tapped again, of the whole year; and when a year is tapped in All time, its months show.
- [x] **AC-9 (failure)**: `bin/test` passes a test in which reading what was heard fails: the caller is told, and does not get an empty list; and one in which saving a followed song fails: what was heard is as it was.
- [x] **AC-10**: `bin/test` passes tests of the first and last moment of each period, in more than one time zone; of ties; and of the counts of a song with the four genres of `second_disc.opus`.
- [x] **AC-11**: `bin/test` passes tests of following: a path lost and found by its data, two that match, one with another album, a folder out of reach, a song with times of its own, and one that is not found; and that the total of each period does not change.
- [x] **AC-12**: Given the screen as a list and as a chart, scrolled and not, in both themes, then it is as in the mockup.
- [x] **AC-13**: `bin/build`, `bin/test` and `bin/lint` exit 0.

## Out of Scope

- **Sending it to a service**, such as Last.fm. Article III: there is no network.
- **How long was listened.** By the user's decision, REQ-2.
- **Clearing what was heard.** The user decided on 2026-12-25 that it is kept forever (`016`, REQ-14).
- **Following a moved file in Favorites, the playlists or History.** Import a copy (`035`) puts the first two right.
- **Following a song whose tags changed at the same time as its path.** Nothing tells it is the same one.
- **A yearly summary to share as a picture.** It can come later, over these same numbers.
- **What was heard in other players.** Blaster does not know it.
- **Bringing it to another phone.** It is out of the copies by decision (`024`, `031`).
