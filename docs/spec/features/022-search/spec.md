---
title: Search
spec_version: 0.2.0
created_at: 2026-12-25
last_updated: 2026-12-25
status: Draft
---

# SPEC: Search (`spec.md`)

## Context & Goal

With 5,941 songs, the only way to reach one is to scroll to it, with the letters of the fast scroll as the
only help. An artist, album or song remembered by part of its name cannot be found quickly.

Once this ships, the user taps a search button in Library, types a few letters, and the view they are in shows
only what matches: artists in Artists, albums in Albums, genres in Genres and songs in Tracks.

**This widens the scope** of `docs/discovery.md`, which does not list search; specs `002` and `007` left it
out for that reason. The user asked for this spec on 2026-12-25. The "Scope" gains it when this is approved.

The interface belongs in spec `002` (Article XIV). While this is a draft, what is proposed for it is written
here; once decided, it moves there before this is approved. It is drawn in `docs/mockup/index.html`, under
"Search".

## Requirements

### Functional Requirements

**Opening and closing**

- [ ] **REQ-1 (Where it opens)**: The title bar of Library, and that of a genre's screen, must have a search
      button where the folders button was. The folders button goes: Folders opens from Settings only, which
      changes `002`, REQ-19.
- [ ] **REQ-2 (The field)**: The button must turn the title bar into the back arrow, a text field and a close
      button, with the keyboard up. The tabs stay. The empty field must say what it searches: "Search artists",
      "Search albums", "Search genres" or "Search songs".
- [ ] **REQ-3 (Close)**: The close button must be there whether or not something is typed, and must close the
      search, leaving the view as it was before. Back and the back arrow must first hide the keyboard if it is
      up, and otherwise do the same.
      [NEEDS CLARIFICATION: does the back arrow stay, being a second way to do what the close button does? Without
      it, the app's icon takes its place.]

**What is found**

- [ ] **REQ-4 (From three letters)**: Nothing must be searched before three characters are typed: until then the
      view shows everything, as it did. From the third on, results must change as the user types, with no button
      to press.
- [ ] **REQ-5 (The view decides)**: The search must be of what the current tab lists, by its name only: artists
      by name in Artists, albums by title in Albums, genres by name in Genres, songs by title in Tracks.
- [ ] **REQ-6 (Inside a genre)**: In a genre's screen, only that genre's artists, albums or songs must be
      searched, by the tab.
- [ ] **REQ-7 (Changing tab)**: [NEEDS CLARIFICATION: with a search open, does changing tab keep the text and
      search the new tab with it, empty the field, or close the search?]
- [ ] **REQ-8 (Forgiving)**: Case and accents must not matter: "arbol" finds "Árbol".
      [NEEDS CLARIFICATION: do punctuation and spaces matter: must "acdc" find "AC/DC"?]
- [ ] **REQ-9 (Where it matches)**: The text must match at the start of any word: "sand" finds "Enter
      Sandman". [NEEDS CLARIFICATION: also in the middle of a word, so "man" finds it too?]
- [ ] **REQ-10 (Several words)**: With several words, all must be found in the name, in any order.

**The results**

- [ ] **REQ-11 (The same view)**: The results must be the view with only what matches: the same grid or list,
      order, letter headings and marks. Entries with no match, and their headings, must not be there.
- [ ] **REQ-12 (They act)**: A result must act as in the view, and have the same options (`002`, REQ-51,
      REQ-53, REQ-55).
- [ ] **REQ-13 (The queue)**: Tapping a song must do what it does in that view.
      [NEEDS CLARIFICATION: what is the queue: only the songs found, from that one on, or the whole list?]
- [ ] **REQ-14 (Coming back)**: Opening a result and going back must show the search, with the same text,
      results and position.
      [NEEDS CLARIFICATION: after leaving Library with a search open, is it still open on return?]
- [ ] **REQ-15 (Nothing found)**: The view must say that nothing matches, with the text typed.

### Non-Functional & Operational Requirements

- [ ] **NFR-1 (Quick)**: With the user's 5,941 songs, results must follow the typing without a visible stall in
      the keyboard.
- [ ] **NFR-2 (Missing music)**: Music that cannot be played must be found too, greyed, and behave as `002`,
      REQ-43 says. That of a removed folder must not be found.
- [ ] **NFR-3 (Scans)**: Results must follow a scan that changes the library, without losing the text.
- [ ] **NFR-4 (Offline)**: Only the library on the phone is searched (Article III).
- [ ] **NFR-5 (Keyboard)**: With the keyboard up, in portrait and landscape, the results must be reachable by
      scrolling.

## Android Surface Delta

None.

## User-Facing Text

Proposed; it moves to spec `002` once decided.

| Resource name | Text | Shown when |
| :-- | :-- | :-- |
| `action_search` | `Search` | Spoken: search button |
| `search_hint_artists` | `Search artists` | Field with nothing typed, in Artists |
| `search_hint_albums` | `Search albums` | The same, in Albums |
| `search_hint_genres` | `Search genres` | The same, in Genres |
| `search_hint_songs` | `Search songs` | The same, in Tracks |
| `search_close` | `Close search` | Spoken: close button |
| `search_nothing` | `Nothing found for “%s”.` | No result |

With no folders or no songs, Library shows what it shows today (`002`, REQ-44).

## Data Model Changes

None.

## Acceptance Criteria

- [ ] **AC-1**: Given Árbol in the library, when "arbol" is typed in Artists, then only that artist is shown.
- [ ] **AC-2**: Given Artists, when two characters are typed, then every artist is still shown; with the third,
      only the matching ones.
- [ ] **AC-3**: Given each of Artists, Albums, Genres and Tracks, when a name of that tab is typed, then only
      its matches are shown, in the grid or list that tab was in.
- [ ] **AC-4**: Given a genre's screen, when a song of another genre is typed, then it is not found.
- [ ] **AC-5**: Given results, when an album is opened and the user goes back, then the text and the results are
      as they were; when the close button is tapped, then the whole view returns.
- [ ] **AC-6 (failure)**: Given text that matches nothing, then the view says so, with that text; given
      symbols such as `%`, `"` or `*`, then nothing crashes and they are looked for as written.
- [ ] **AC-7 (failure)**: Given a song on the SD card, when the card is taken out and the song is searched, then
      it is greyed and tapping it does nothing.
- [ ] **AC-8**: Given the whole library, when a word is typed quickly, then the letters appear with no delay.
- [ ] **AC-9**: `bin/build`, `bin/test` and `bin/lint` exit 0, with tests of the three-character start, accents,
      case, several words and text with symbols.

## Out of Scope

- **One search over everything at once**, with artists, albums and songs together. The user chose to search the
  view they are in.
- **Search in Home, Playlists, Settings and the albums of an artist.** Not asked for.
- **Finding a song by its artist or album.** Each view searches its own names.
- **The last searches.** Before three characters the view shows as always.
- **Correcting typing mistakes**, such as "metalica". It needs another kind of search; nobody has asked for it.
- **Voice search, and searching from outside the app.** Nobody has asked for them.
- **Searching other tags**, such as the composer or the label, and the names of files.
- **Filters and sorting of the results.** Sorting the views is spec `021`.
