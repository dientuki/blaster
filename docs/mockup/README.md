# Interface mockup

`index.html` is the agreed direction for the interface so far (2026-12-24). Open it in a browser;
it needs no server. It is a sketch, not a spec: each feature spec decides its own behaviour and
text, and the UI language is still not decided. Artists, albums and covers are made up.

The editable original is private to the author:
https://claude.ai/artifact/MGGjH1s6Nc4eXLS5NKPM2K

## Decisions it shows

- Bottom bar: Player, Library, Playlists, Settings, each drawn as a button.
- Mini player (previous, pause, next) above the bottom bar, on every screen except Now playing.
- Library tabs: Artists, Albums, Genres, Tracks.
- Artists and Genres in grid are grouped by initial letter, with a cover taken from one of their
  songs. Artists show album and song counts; genres show the song count only.
- Tracks is always a list.
- Header: sort, grid/list toggle (not on Tracks) and folders. The folders screen only adds and
  removes folders.
- Rescan lives in Settings.

## Open

- What the sort button offers.

Settled by spec `002`: Tracks, sorting and Settings are in the scope of `docs/discovery.md`, and
Artists and Genres in list are rows with the same cover and text as in grid.
