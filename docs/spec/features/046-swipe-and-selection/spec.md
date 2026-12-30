---
title: Swipe and Selection
spec_version: 0.1.0
created_at: 2026-12-30
last_updated: 2026-12-30
status: Approved
---

# SPEC: Swipe and Selection (`spec.md`)

## Context & Goal

Marking a song as a favorite takes three steps: its options button, the heart, and closing the sheet. Taking one out of a playlist takes as many. And everything is done one by one: to send six songs, or three albums, to a
playlist, the user opens six sheets, or three. `008` left "Marking several songs at once in a list" for later, because it needs a way of selecting in every list.

Once this ships, a song swiped to the right goes to Favorites, one swiped to the left leaves the playlist it is in, as it already leaves the queue (`044`), and holding a song, an album, an artist or a genre starts a
selection. What is selected is played, queued, made a favorite or sent to a playlist at once, from the bottom sheet the user already knows.

The user asked for it on 2026-12-30. It widens the "Scope" of `docs/discovery.md`, which gains "Swiping a song to Favorites or out of a playlist, and acting on several songs, albums, artists or genres at once".

## Requirements

What the screens show is in spec `002`, as Article XIV asks: REQ-87 (swiping a song) and REQ-88 (selecting), and what changes in REQ-15, REQ-32, REQ-53, REQ-55, REQ-57, REQ-60, REQ-71 and REQ-84. `docs/mockup/library.html` draws it, under
"Swipe and selection". This spec says how it behaves.

The user chose the design on 2026-12-30, on sketches that worked. A bar of actions at the bottom, and a sheet always half open, were left out; so were Play radio, Go to artist and Go to album for several.

### Where each gesture is

| Screen | Swipe to the right | Swipe to the left | Selecting |
| :-- | :-- | :-- | :-- |
| Library, Tracks, and its search | To Favorites | Nothing | Yes |
| A genre, Tracks, and its search | To Favorites | Nothing | Yes |
| An album | To Favorites | Nothing | Yes |
| A playlist | To Favorites | Out of the playlist | Yes, with "Remove from playlist" |
| Favorites | Nothing: all are favorites | Out of Favorites | Yes |
| A smart playlist | To Favorites | Nothing: its rules choose its songs | Yes |
| The queue, songs that follow | To Favorites | Out of the queue (`044`) | No |
| The queue, current song | To Favorites | Nothing | No |
| History, as a list | To Favorites | Nothing | Yes |
| History, as a grid | Nothing | Nothing | Yes |
| Statistics, Tracks | To Favorites | Nothing | Yes |
| The songs that meet the rules, while editing a smart playlist | To Favorites | Nothing | No |
| Library, Artists, Albums and Genres, and their search | Nothing | Nothing | Yes |
| The albums of an artist or of a genre | Nothing | Nothing | Yes |
| Statistics, Artists, Albums and Genres | Nothing | Nothing | No |
| Home, Playlists, Now playing and the lock screens | Nothing new | Nothing new | No |

### Functional Requirements

**Swiping**

- [ ] **REQ-1 (To Favorites)**: Where the table says so, swiping a song to the right must add it to Favorites, as its heart does (`015`, REQ-1), and leave it in its place in the list.
- [ ] **REQ-2 (Already a favorite)**: A song that is already in Favorites must not move when swiped to the right, and must stay in Favorites.
- [ ] **REQ-3 (Out of a playlist)**: In a playlist made by hand, swiping a song to the left must take it out of that playlist; in Favorites, out of Favorites. It must work on a greyed song too. The music files, the other playlists and the
      queue must not change.
- [ ] **REQ-4 (Undo)**: After REQ-1 and REQ-3 a notice must offer to undo the change for a few seconds. Undoing REQ-3 must put the song back in the place it had. Only the last change can be undone.
- [ ] **REQ-5 (Greyed)**: A song that cannot be played must not move when swiped to the right, as it has no options (`002`, REQ-51).

**Selecting**

- [ ] **REQ-6 (Start)**: Where the table says so, holding an entry must start a selection with it. From then on tapping an entry must select it or take it out of the selection, and must neither play nor open it. Swiping and dragging to reorder must do
      nothing meanwhile.
- [ ] **REQ-7 (One kind)**: A selection must hold entries of one list only: songs, albums, artists or genres, never mixed. The tabs cannot be changed while it lasts.
- [ ] **REQ-8 (Select all)**: One button must select every entry of the list that can be selected or, when all are, none. In a search it must take the results only.
- [ ] **REQ-9 (End)**: The selection must end when it is cancelled, on going back, when its last entry is taken out, when the screen is left for another section, and after an action of REQ-11 or "Remove from playlist". Closing the sheet, or that of Add to
      playlist, with nothing done must keep it. Going back must end the selection and nothing else: a search stays open.
- [ ] **REQ-10 (Greyed)**: An entry that cannot be played must not be selectable, except a song in Favorites or in a playlist, so that it can be taken out. The actions of REQ-11 must leave it out, and be dimmed when nothing selected can be played.
- [ ] **REQ-11 (Actions)**: The selection must offer Play, Shuffle, Play next, Add to queue and Add to playlist, each doing with all its songs what it does with those of an album (`002`, REQ-53). It has no radio, Go to artist, Go to album, Information nor New smart playlist, also with
      one entry selected.
- [ ] **REQ-12 (Which songs and in which order)**: The songs of a selection must be in the order of the list in view, not in that in which they were selected; those of an album in its order, of an artist album by album, and of a genre in the order chosen for its songs, as
      their own options take them. A song that is in more than one of the entries must be taken once.
- [ ] **REQ-13 (Favorites)**: The heart must be marked only when all the songs of the selection are in Favorites. Tapping it unmarked must add the ones missing, and tapping it marked must take them all out, as with an album (`015`, REQ-2). It is there for artists and genres too. A notice
      must offer to undo it, and undoing must leave Favorites as it was, order included. The selection goes on, except in Favorites, where its songs are gone.
- [ ] **REQ-14 (Out of the playlist)**: In a playlist made by hand, the selection must also offer "Remove from playlist", which takes all of them out, with a notice to undo it that puts each back in its place.
- [ ] **REQ-15 (Count and length)**: The sheet must say how many entries are selected and how long their songs last in all; for albums, artists and genres, how many songs too. A song with no known length counts as a song and adds nothing to the length.
- [ ] **REQ-16 (Name of the queue)**: A queue played from a selection must be called "Queue" (`044`, REQ-9), since it is no longer the album or the playlist it came from.

### Non-Functional & Operational Requirements

- [ ] **NFR-1 (No cut)**: Nothing here may cut or change what sounds, except Play and Shuffle, which start another queue.
- [ ] **NFR-2 (All or nothing)**: A change to Favorites or to a playlist must be saved whole or not at all. If it cannot be saved, a notice must say so, and the list, the hearts and the selection must show what is really saved.
- [ ] **NFR-3 (A long list)**: With the 5,941 songs of the user's library, selecting all must show at once, the list must go on scrolling without stutter, and every action must take all of them, without freezing the app.
- [ ] **NFR-4 (The gestures of the phone)**: Scrolling the list must not start a swipe or a selection, dragging a handle must not swipe, and Android's back gesture, from the edge of the screen, must still go back.
- [ ] **NFR-5 (The list changes)**: The selection must survive scrolling, turning the phone, locking it and coming back from another app. If a scan takes an entry away, or its folder is out of reach, it must leave the selection, except what REQ-10 allows, and
      the rest must stay.
- [ ] **NFR-6 (Without the gestures)**: Swiping and starting a selection must also be possible with TalkBack, as actions of the row, and it must say whether an entry is selected.

## Android Surface Delta

None.

## User-Facing Text

These already exist: `option_add_to_favorites`, also behind a song swiped to the right; `queue_remove`, behind one swiped to the left; `queue_undo`, in the notices; `playlist_remove_song`; `option_…` and `action_shuffle` for the actions; `song_count` and `album_count`;
`sleep_minutes_short` and `queue_length_hours` for the length; `favorites_save_failed` and `playlist_save_failed` for a change that cannot be saved.

| Resource name | English | Spanish | Shown when |
| :-- | :-- | :-- | :-- |
| `artist_count` | `%,d artist` / `%,d artists` | `%,d artista` / `%,d artistas` | Artists selected (plural) |
| `genre_count` | `%,d genre` / `%,d genres` | `%,d género` / `%,d géneros` | Genres selected (plural) |
| `favorites_added` | `Added to favorites.` | `Se agregó a favoritos.` | Notice of REQ-1 and REQ-13 |
| `favorites_removed` | `Removed from favorites.` | `Se quitó de favoritos.` | Notice of REQ-3 and REQ-13 |
| `playlist_song_removed` | `Removed from the playlist.` | `Se quitó de la lista.` | Notice of REQ-3 and REQ-14 |
| `selection_start` | `Select` | `Seleccionar` | Spoken: the action of NFR-6 that starts a selection |
| `selection_cancel` | `Cancel selection` | `Cancelar la selección` | Spoken: the X |
| `selection_all` | `Select all` | `Seleccionar todo` | Spoken: the button of REQ-8 |
| `selection_options` | `Options of the selection` | `Opciones de la selección` | Spoken: the button that opens the sheet |

In Spanish, the plurals also need the form for millions, as the others have (`030`).

## Data Model Changes

None.

## Acceptance Criteria

On the phone, everything is done on Soundwave (Article XV).

- [x] **AC-1**: Given a song that is not a favorite, when it is swiped to the right in Tracks, then its heart shows, a notice offers Undo and the song is first in Favorites; when Undo is tapped, then neither holds.
- [x] **AC-2**: The swipe to the right adds to Favorites in each screen of the table that says so, and the row does not move in those that do not.
- [x] **AC-3**: Given a favorite, when it is swiped to the right, then the row does not move and it is still a favorite.
- [x] **AC-4**: Given a playlist of five songs, when the third is swiped to the left, then it leaves; when Undo is tapped, then it is third again. The same in Favorites. In Tracks and in a smart playlist, the row does not move to the left.
- [x] **AC-5**: Given Tracks, when a song is held and two more are tapped, then the bar says "3 songs", nothing plays, and the sheet shows a cover made of theirs, "3 songs" and the sum of their lengths.
- [x] **AC-6**: Given those three songs, selected from the bottom to the top, when Play is tapped, then the queue has those three in the order of the list, it is called "Queue", and the selection ends. Shuffle, Play next, Add to queue and Add to
      playlist act on the same three.
- [x] **AC-7**: Given two artists with an album in common, when both are selected, then the songs of that album are counted, and added to the queue, once.
- [x] **AC-8**: Given two albums, one of them whole in Favorites, then the heart of the selection is not marked; when it is tapped, then the songs of both are in Favorites, each once; when it is undone, then Favorites is as it was, in the same order.
- [x] **AC-9**: Given a playlist, when two of its songs are selected and removed, then both leave; when Undo is tapped, then each is back in its place.
- [x] **AC-10**: Given a search in Tracks, when a song is held and Select all is tapped, then only the results are selected; on going back, the selection ends and the search is still there.
- [x] **AC-11**: Holding an album, an artist or a genre in Library selects it, and its options button opens the sheet it had before. Holding an album in Home, or a playlist, still opens its sheet.
- [x] **AC-12 (failure)**: Given a playlist whose files in `music dev` were deleted, when a greyed song is selected alone, then Play, Shuffle, Play next, Add to queue and Add to playlist are dimmed and "Remove from playlist" takes it out. In Tracks, a greyed song is neither
      selected nor swiped.
- [x] **AC-13 (failure)**: `bin/test` passes a test in which saving the change to Favorites, or to a playlist, fails for several songs: nothing is changed and the notice is asked for.
- [x] **AC-14**: `bin/test` passes tests of the order of the songs of a selection, of a song in two entries, of the count and length with songs of unknown length, of Select all with greyed entries and with a search, of an entry that goes away, and of undoing in
      Favorites and in a playlist with the order kept.
- [x] **AC-15**: Given all of Tracks selected, when Add to queue is tapped, then the app does not freeze and the queue has all of them.
- [x] **AC-16**: `bin/build`, `bin/test` and `bin/lint` exit 0.

## Out of Scope

- **Swiping an album, an artist or a genre.** One gesture by accident would add dozens of songs. The heart of the selection does it on purpose.
- **Swiping in a grid or in Home.** A grid has no row to move, and the rows of Home already scroll sideways.
- **Selecting in the queue.** Its rows are already dragged and swiped. "Clear queue" and `044` cover emptying it.
- **Selecting playlists.** Nobody asked to act on several.
- **A radio, Go to artist or Go to album from several.** By the user's decision on 2026-12-30.
- **Taking a song out of History or of Statistics.** They say what was heard.
- **Choosing in Settings what each swipe does.** Not asked for.
