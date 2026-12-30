---
title: Search
spec_version: 0.5.0
created_at: 2026-12-25
last_updated: 2026-12-26
status: Approved
---

# SPEC: Search (`spec.md`)

## Context & Goal

With 5,941 songs, the only way to reach one is to scroll to it, with the letters of the fast scroll as the
only help. An artist, album or song remembered by part of its name cannot be found quickly.

The search button, the field that takes the place of the title and its close button are already in Library and
in a genre, and do nothing with what is typed. Once this ships, the user types a few letters and the view they are
in shows only what matches: artists in Artists, albums in Albums, genres in Genres and songs in Tracks.

**This widens the scope** of `docs/discovery.md`, which did not list search; specs `002` and `007` left it
out for that reason. The user asked for this spec on 2026-12-25, and took the decisions below on 2026-12-26.

The interface is in spec `002` (Article XIV): REQ-67, which is new, and REQ-5. It is drawn in
`docs/mockup/library.html`, under "Search".

It is built after spec `029`, whose navigation it relies on: Library remembers its place, and back goes up the section.

## Requirements

### Functional Requirements

- [x] **REQ-1 (Interface)**: The search button, the field, the ways to close it, the view while searching and the
      text when nothing is found must be as spec `002` says (REQ-5 and REQ-67), in Library and in a genre.

**What is found**

- [x] **REQ-2 (From two letters)**: Nothing must be searched before two characters are typed, those that REQ-5
      ignores not counted: until then the view shows everything, as it did. From the second on, results must change
      as the user types, with no button to press. Decided by the user on 2026-12-26, so that a name such as "U2" can be found.
- [x] **REQ-3 (The view decides)**: The search must be of what the current tab lists, by its name only: artists
      by name in Artists, albums by title in Albums, genres by name in Genres, songs by title in Tracks.
- [x] **REQ-4 (Inside a genre)**: In a genre's screen, only that genre's artists, albums or songs must be
      searched, by the tab.
- [x] **REQ-5 (Forgiving)**: Upper and lower case, accents, punctuation and spaces must not matter: "arbol" finds
      "Árbol", and "acdc", "ac dc" and "ac/dc" all find "AC/DC". Decided by the user on 2026-12-26. Text with
      no letter or number, such as "!!!", must be looked for as written, from two characters too.
- [x] **REQ-6 (Anywhere in the name)**: The text must match in any part of the name: "man" finds "Enter Sandman".
      Decided by the user on 2026-12-26. As spaces do not matter, it may also match across two words.
- [x] **REQ-7 (Several words)**: With several words, all must be found in the name, in any order.

**The results**

- [x] **REQ-8 (They act)**: A result must do what it does in the view with no search, and have the same options
      (`002`, REQ-51, REQ-53, REQ-55).
- [x] **REQ-9 (The queue)**: Tapping a song found, or Play in its options, must do the same as with no search: the queue
      is the whole list of that tab, in its order, starting at that song, and not only the songs found.
      Decided by the user on 2026-12-26.
- [x] **REQ-10 (Coming back)**: Opening a result, or Now playing, and going back must show the search, with the same text,
      tab, results and position, and the keyboard down. So must turning the screen, another app and a locked phone.
      *Seen on the emulator with Android 11, 2026-12-30.*
- [x] **REQ-11 (Leaving Library)**: Leaving by a button of the bottom bar must close the search: the place that
      Library remembers (`002`, REQ-65) is kept without it, so the whole tab shows when the user returns. Tapping
      Library while in Library does nothing, and must not close it. Decided by the user on 2026-12-26.

### Non-Functional & Operational Requirements

- [ ] **NFR-1 (Quick)**: With the user's 5,941 songs, results must follow the typing without a visible stall in
      the keyboard.
- [ ] **NFR-2 (Missing music)**: Music that cannot be played must be found too, greyed, and behave as `002`,
      REQ-43 says. That of a removed folder must not be found.
- [x] **NFR-3 (Scans)**: Results must follow a scan that changes the library, without losing the text.
- [x] **NFR-4 (Offline)**: Only the library on the phone is searched (Article III).
- [x] **NFR-5 (Keyboard)**: With the keyboard up, in portrait, every result must be reachable by scrolling, and
      the last one must not stay behind the keyboard. In landscape the keyboard leaves no room for results: they are seen
      once it is lowered. Changed by the user on 2026-12-26, after seeing it on the phone.

## Android Surface Delta

| Kind | Change | Article |
| :-- | :-- | :-- |
| Component | `MainActivity` gains `android:windowSoftInputMode="adjustResize"`, so that Android tells the app how much the keyboard covers (NFR-5). It exists since API 3 and is what the vendored `edge-to-edge` skill asks for | VII |

No permission and no dependency.

## User-Facing Text

In spec `002`, with its other strings. Six of them are already in `strings.xml`: `action_search`,
`action_close_search`, `search_artists`, `search_albums`, `search_genres` and `search_tracks`. One is new:

| Resource name | Text | Shown when |
| :-- | :-- | :-- |
| `search_nothing` | `Nothing found for “%s”.` | No result, with the text typed |

With no folders or no songs, Library shows what it shows today (`002`, REQ-44), also with the search open.

## Data Model Changes

None.

## Acceptance Criteria

- [x] **AC-1**: Given an artist with an accent in their name, when it is typed in Artists in lower case and without the
      accent, then that artist is shown.
- [x] **AC-2**: Given Artists, when one character is typed, then every artist is still shown; with the second,
      only the matching ones.
- [x] **AC-3**: Given each of Artists, Albums, Genres and Tracks, when part of a name of that tab is typed, then only
      its matches are shown, in the grid or list and in the order that tab was in, under their own headings.
- [x] **AC-4**: Given text typed in Artists, when Albums is tapped, then the text stays and the albums that match are
      shown.
- [x] **AC-5**: Given a genre's screen, when a song of another genre is typed, then it is not found.
- [x] **AC-6**: Given results in Albums, scrolled, when an album is opened and the user goes back, then the text, the
      results and the position are as they were and the keyboard is down; when the close button is tapped, then the whole
      view returns, where it was before the search.
- [x] **AC-7 (failure)**: Given text that matches nothing, then the view says so, with that text; given
      `%%`, `""` or `**`, then the app does not close and says the same, unless a name holds them.
- [x] **AC-8 (failure)**: Given a song on the SD card, when the card is taken out and the song is searched, then
      it is greyed and tapping it does nothing.
      *Seen on the emulator with Android 11, 2026-12-30.*
- [ ] **AC-9**: Given the whole library, when a word is typed quickly, then the letters appear with no delay.
- [x] **AC-10**: Given a song found in Tracks, when it is tapped, then it plays, and the queue goes on with the songs that
      follow it in the whole of Tracks.
- [x] **AC-11**: Given results, when the user taps Settings and then Library, then the whole tab is shown and there
      is no search; the same when the user goes back from Settings, which leads to Home, and then taps Library. When
      Library is tapped with the search in view, then nothing changes.
- [x] **AC-12**: Given more results than fit, with the keyboard up, in portrait, when the list is
      scrolled to its end, then the last result is whole above the keyboard. In landscape, this is asked with the keyboard
      down.
- [x] **AC-13**: Given the keyboard up, when the back arrow is tapped, or the back gesture made, then only the keyboard
      goes; the second time the search closes. The close button closes it at once.
- [x] **AC-14**: `bin/build`, `bin/test` and `bin/lint` exit 0, with tests of the two-character start, accents,
      case, punctuation and spaces, the middle of a word, several words and text with only symbols.

## Out of Scope

- **One search over everything at once**, with artists, albums and songs together. The user chose to search the
  view they are in.
- **The final look of the screen with no results.** For now it is text; the user will work on it in spec `002` later.
- **Search in Home, Playlists, Settings and the albums of an artist.** Not asked for.
- **Finding a song by its artist or album.** Each view searches its own names.
- **A name of one character**, such as "X": it is reached by scrolling.
- **Letters that are not an accent over another**, such as "ø", "ß" or "æ": they are found typed as they are.
- **The last searches.** Before two characters the view shows as always.
- **Correcting typing mistakes**, such as "metalica". It needs another kind of search; nobody has asked for it.
- **Voice search, and searching from outside the app.** Nobody has asked for them.
- **Searching other tags**, such as the composer or the label, and the names of files.
- **Filters, and changing the order while searching.** The results keep the order of the view (spec `021`).
