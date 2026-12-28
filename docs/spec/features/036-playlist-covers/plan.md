---
title: Playlist Covers — Implementation Plan
spec_version: 0.1.0
last_updated: 2026-12-28
status: Approved
---

# PLAN: Playlist Covers (`plan.md`)

## Approach

**Which covers.** One pure function, `firstCovers`, takes the covers of the songs in order and returns the first 4 different ones. A cover is a file
named by the hash of its picture (`007`), so two equal files are the same picture and `distinct` is the whole rule. It is lazy: it stops at the fourth, and only a
playlist with fewer than 4 is read to its end. Playlists and the playlist's screen both call it, inside a `remember`, in the place of today's `firstNotNullOfOrNull`.

**How they are drawn.** One composable, `PlaylistCover`, draws every case at both sizes, in a new file with the function. It is a square with rounded
corners that piles up the existing `Cover`, square-cornered. The first is under the others and has no mask; each of the others
is erased where it does not go, with a fade of 6% of the side, centered on the cut:

- 2: the second, as large as the square, erased at the left of the middle.
- 3: the same, and over it the third, erased above the two lines that go down from the centre at 30 degrees under the horizontal: two gradients, one after the other.
- 4: each is 53% of the side and set against its corner, so that neighbours overlap by the 6%; the second is erased at its left edge, the third at its top, the
  fourth at both.

The erasing is what `fadedEdges` does on the lock screen: a layer of its own and gradients drawn with `BlendMode.DstIn`.

**Favorites.** `PlaylistCover` takes the size of a heart, or none. With it, the heart goes last, centered; with no cover, the square is plain. It takes the place of
`HeartCover` and `PlaylistIcon`, which are deleted.

**Hearts in one column.** The heart moves because `Duration` draws nothing with no duration, and is as wide as its text otherwise. `Duration` will always take
the width of `00:00`, measured by an unseen text of the same style so that it grows with the phone's font size, with its own text at the right. Every list
uses it, so no list is touched.

**Reused**: `Cover` and `coil`, `songsAt`, `Library.songAt`, `CollectionHeader`, `ListRow`, the technique of `fadedEdges`.

**Rejected**: making one picture of the four and saving it, which has to be made again with every change, for a cover that Coil already keeps in memory; and cutting the pieces with a
`Shape`, which cannot fade.

## New Concepts

- **`Sequence`**: a lazy list; `asSequence().distinct().take(4)` reads only what it needs. Like a generator (`function*`) in TypeScript.
- **`Brush.linearGradient(start, end)` with `BlendMode.DstIn`**: a gradient between two points, used as a mask. It is `mask-image: linear-gradient(…)` in CSS. The app has the
  horizontal and vertical ones; the slanted one is new.

## Files

Kotlin files are in `app/src/main/java/com/dientuki/blaster/`, tests in `app/src/test/java/com/dientuki/blaster/`.

| File | New / Modified | What changes |
| :-- | :-- | :-- |
| `PlaylistCovers.kt` | New | `firstCovers`, `PlaylistCover` and its masks |
| `PlaylistsScreen.kt` | Modified | Both kinds of row use them; `PlaylistIcon` deleted |
| `PlaylistScreen.kt` | Modified | The header of a user's playlist |
| `FavoritesScreen.kt` | Modified | Its header; `HeartCover` deleted |
| `Components.kt` | Modified | `Duration` always keeps its place |
| `PlaylistCoversTest.kt` | New | See Tests |
| `CLAUDE.md`, `docs/pending.md`, `docs/roadmap.md` | Modified | The new file, the current state, and what is left to check |

Specs `002` and `008` and the mockup already have the change. Spec `034`, not finished when this was written, touches none of these Kotlin files: it changes
`QueueScreen.kt`, which gets the hearts through `Duration`.

## Steps

1. `firstCovers` and its tests. **Provable with `bin/test`.**
2. `PlaylistCover`. Provable with `bin/build` and `bin/lint`.
3. Playlists, a playlist and Favorites use it, and the two old drawings go. Provable with `bin/build` and `bin/lint`.
4. `Duration`. Provable with `bin/build` and `bin/lint`.
5. The phone.
6. The documents.

2 needs 1, and 3 needs 2. 4 needs nothing.

## Skills

None: no dependency is added.

## Surface Freeze

- **Anything about the time of the lock screen**: the user took it out.
- **A table or a file for the covers.** They are worked out each time.
- **Greying the covers of songs that cannot be played**: REQ-4 asks for colour.
- **Anything between the heart and the covers**, such as a shadow or a circle: the user chose none.
- **Making `Duration` wider for songs of 100 minutes or more**: see Risks.

## Data Model

None.

## Risks

| Risk | How it fails | Mitigation |
| :-- | :-- | :-- |
| The same picture taken twice | Silent: a repeated cover | Compared by file, which is named by the hash; tests with one album and with several |
| A playlist read to its end each time it is drawn | Scrolling stutters, NFR-1 | `remember` on the playlist and the library; looked at with 1,000 songs that share one cover |
| Up to three masked layers in each row of Playlists | Scrolling stutters | Coil gives each picture at the size drawn, and only the pieces with a fade have a layer; looked at with 50 playlists. In a debug build it is slower than it will be |
| The slanted masks wrong by an angle or a sign | A gap or a hard edge between covers | The first is whole under the others, so a gap cannot be seen; compared with the mockup at both sizes |
| Text of 100 minutes or more wider than its place | The heart of that song alone moves | Accepted, and said so in `002`, REQ-74 |
| The place of the duration takes room from the titles | A title goes on to its second line a little sooner | Some 7 dp for songs under 10 minutes; seen on the phone |

A removed SD card changes nothing: covers are in private storage. A scan, a rotation or a change of theme only draws the screen again.

## Tests

- `PlaylistCoversTest.kt` — defends against a cover repeated, missing or out of order, with no error anywhere: the order, the limit of 4, a picture repeated by an album and
  by another, a new one after hundreds repeated, songs with no cover, unavailable songs, songs the library does not know, and none.

No fixture is loaded: the feature reads no tag, and that a cover gets the hash of its picture is already tested with `compilation.opus` (`007`, AC-14). The drawing has no test: it is looked at.

## Verification

```bash
bin/test
bin/lint
bin/build
bin/install
```

On Soundwave, over `adb`, with songs of 5 covers or more in `music dev`:

1. Playlists with 5, 3, 2 and 1 covers, one that starts with a whole album, and one with no cover: Playlists and each screen, beside the mockup (AC-1, AC-2, AC-3, AC-7).
2. Favorites with 4, 3, 2, 1 and no covers (AC-4).
3. Move the first song to the end, take one out, go back (AC-5).
4. Take a test song's file away and scan (AC-6). Put it back or remove it afterwards.
5. End the app, delete its library database with `run-as` on Soundwave, take the test folder's songs off with it, and open Favorites and a playlist before the scan ends: greyed rows with no duration, their hearts in line with
   the others (AC-8). Tracks, an album, a genre and the queue: hearts in line.
6. Fifty playlists, and one of as many songs as `music dev` allows that share a cover: opening and scrolling (NFR-1).
