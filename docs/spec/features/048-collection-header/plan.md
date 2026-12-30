---
title: Collection Header — Implementation Plan
spec_version: 0.1.0
last_updated: 2026-12-30
status: Approved
---

# PLAN: Collection Header (`plan.md`)

## Approach

**What it expects from `047`**, which goes first: `Browser` takes the `GridView` it belongs to and draws the screen of a decade; `Decade` holds its `music` (`Group`), its three main genres and its order; `rememberDecadeOptions`, `QueueName.OfDecade` and `artistsWithin` exist.

**The size is a function of the list's place, not a state of its own.** The alternative was Material's `exitUntilCollapsedScrollBehavior`, which keeps an offset beside the list. It was left out: the offset and the list can disagree (fast scroll, a tab changed, a place restored, a scan), and REQ-6 would be a list of repairs. As in the mockup, the list begins with an empty item as tall as what
the header loses, 88 dp. With the first item in view, how far it has gone up says how small the header is; with any other, it is small. Growing only at the top (REQ-5), a size per tab, the places kept and the fast scroll (REQ-6) follow from that with no code.

**How it is laid out.** `UnderHeader`, a `Layout` in the new `ShrinkingHeader.kt`, takes three pieces: the header, the tabs (none for an artist) and the list. The list starts where the **small** header and the tabs end; header and tabs are drawn over it, on the background's colour. So the headings, which stick to the top of the list, stay right under the tabs, and nothing in the list is measured again
while the header shrinks. The place is read inside `Layout` and `graphicsLayer`, never in a composable's body, so scrolling recomposes nothing (NFR-1).

**A list too short to shrink it whole** (REQ-6) has to be known before it moves. The list is laid out 88 dp taller than what is seen, with 88 dp more of empty end: at its top it has then composed everything that would be seen with the small header, and if its last entry ends inside, it is short. A short list has the empty item at 0 dp and starts 88 dp lower, under the large header, which stays. At the top both look
the same, so changing from one to the other is not seen. It is decided only with the list at its top, and kept with its place.

**The header** is one composable with the size as a lambda. Its large cover is always laid out at 132 dp and made smaller in `graphicsLayer`, corners included: laid out at each size, Coil would load it again at every step. The three others are 48 dp from the start, under it, and move with `translationX`.

**Which covers.** `Library.groups` already sorts the albums to choose the cover; `Group` will keep that order (`coverOrder`), and a decade gives its own, newest first. `firstCovers` (`036`), over one song of each album with a picture, gives up to four that do not look alike: the first is the large cover and the rest are those that come out.

**What fits.** `smallRow` is a pure function: given the width, that of the counts and those of Play with and without its word, it answers how many covers and whether Play keeps the word. It tries in this order: three covers and the word; three and a round Play; two, one, none. The widths come from `rememberTextMeasurer`. So Spanish has it round and English does not on the phone of record, without asking for the language, and
the largest text gives up covers (NFR-5). In the large header Play always has its word.

**The same songs as the options** (REQ-3). What Play and Shuffle take leaves `rememberArtistOptions`, `rememberGenreOptions` and `rememberDecadeOptions` for one function each, `songsToPlay`, with the order and the name of the queue; the sheet and the header call it.

**In landscape** there is no `UnderHeader`: `TitleBar` gains a slot between the name and the buttons, with the small header still and its covers out, and only the tabs collapse, with the `enterAlwaysScrollBehavior` and the `collapsedBy` Library already uses.

**The two drawn covers.** `Cover` gains `missing`, the drawing for what has no picture, the note unless said, used for all three moments: loading, none and unreadable (REQ-15). `CoverEntry`, `OptionsSheet` and `PlaylistCover` pass it on. The disc is `cover_missing_album.xml`.

**Reused**: `Catalog`, `TitleBar`, `Tabs`, `Cover`, `firstCovers`, `RefreshBox`, `rememberScroll`, `effects`, `ic_album`, `album_count`, `song_count`.

### Details that are easy to get wrong

- **The first item is always there.** In these screens the list begins with it in portrait, short, and landscape, where only its height changes. If it came and went, turning the phone would move the list one entry. `Catalog` takes that height as a parameter; without it, it stays as today, for Library and History. With it, a section without heading does not add its own "top".
- **`labelAt` counts from the first section**: with the new item, `FastScroll` asks for one less. Its handle must end where the list is seen to end, not 88 dp below.
- **The refresh animation** would come out under the header: `RefreshBox` takes how much lower to draw it.
- **Changing tab or coming back must not animate** the covers. Their progress is an `Animatable` remembered by tab and born at its final value; it only animates when the size changes by scrolling.
- **Settling.** When the list stops with the header halfway, it scrolls to the nearer end. Not while a finger is on it, and not if a new gesture starts.
- **A selection starting while the tabs are away in landscape** must leave them away. Today Library shows its bar whole when selecting: that stays for Library alone.
- **A search has a list and a place of its own** (`results`), with no header and no empty item with height; the other place is not touched, so closing it brings back the size (REQ-11).
- **A song's look.** `firstCovers` tells pictures apart by `song.look`, which a song without its own picture lacks: give it the song the album took its cover from.
- **Dimmed is not disabled for TalkBack**: with nothing to play, or while selecting, the buttons are also `enabled = false`.
- **An artist seen inside a genre** is another `Group`; its screen always uses that of `library.artist(name)`.

## New Concepts

| Piece | What it is | In TypeScript/React |
| :-- | :-- | :-- |
| A `Layout` that reads the scroll while placing | Moves its children with no new render | Changing a CSS variable from a scroll listener, with no `setState` |
| `graphicsLayer { }` with a lambda | Scale, move and fade when drawing | `transform` and `opacity`, which do not trigger layout |
| `derivedStateOf` | A value that notifies only when its result changes: "is it small yet?" | A selector with memo |
| `Animatable` per cover | A number animated by hand, that can jump | A spring of `framer-motion`, with `set` and `start` |
| `rememberTextMeasurer` | The width of a text before drawing it | `canvas.measureText` |

## Files

Kotlin files are in `app/src/main/java/com/dientuki/blaster/`, tests in `app/src/test/java/com/dientuki/blaster/`.

| File | New / Modified | What changes |
| :-- | :-- | :-- |
| `HeaderRules.kt` | New | Pure Kotlin: the size for a place, where it settles, whether a list is short, `smallRow`, the years of some albums, the covers that come out |
| `ShrinkingHeader.kt` | New | `UnderHeader`, the header in both sizes, the one of the title bar, the covers, the counts and the round Play |
| `Library.kt`, `Decades.kt` | Modified | `coverOrder` |
| `LibraryScreen.kt` | Modified | `Browser` and `ArtistAlbumsScreen` with the header; `Catalog`, `RefreshBox` and `CoverEntry` |
| `FastScroll.kt` | Modified | Where the handle ends |
| `CollectionOptions.kt`, `SongOptions.kt` | Modified | `songsToPlay`; the disc in the sheets of albums, artists, genres and decades, and of a selection of them |
| `Components.kt`, `PlaylistCovers.kt` | Modified | `missing`; the slot of `TitleBar` |
| `AlbumScreen.kt`, `AlbumInfoScreen.kt`, `HomeScreen.kt`, `StatisticsScreen.kt` | Modified | The disc for albums, artists and genres |
| `drawable/cover_missing_album.xml`, `drawable/ic_song.xml` | New | The disc and the small note, from the mockup |
| `values/strings.xml`, `values-es/strings.xml` | Modified | `year_range` |
| `HeaderRulesTest.kt` | New | See Tests |
| `CLAUDE.md`, `docs/pending.md` | Modified | Layout, state, what is left |

`Covers.kt` (widget and lock screen), `CoverFade.kt` and `SettingsPages.kt` keep the note and do not change. Spec `002`, the mockup and the scope in `docs/discovery.md` already have the change.

The sizes are those of `docs/mockup/header.css`: 144 and 56 dp of header, cover of 132 and 48 with corners of 10 and 8, 22 dp between covers with an edge of 2 in the background's colour, buttons of 40 at 12 from the bottom and 8 apart, text at 160 that is gone before halfway (`1 − 2.2 × size`). Covers out: 240 ms each, 35 ms one after another, `cubic-bezier(.2,.8,.2,1)`; back: 90 ms. Counts: 240 ms after 70, and 90.

## Steps

1. The disc, and `missing` wherever it goes. `bin/build`, `bin/lint`. Needs nothing of `047` but its screens.
2. `HeaderRules.kt`, `coverOrder`. **Provable with `bin/test`.**
3. `songsToPlay`. `bin/build`.
4. The header, still, in both sizes. Needs 2 and 3.
5. `UnderHeader` and `Catalog`, first in the screen of an artist, which has no tabs; seen on the phone before going on.
6. `Browser`: a genre and a decade, with tabs, search and selection. Needs 5.
7. Landscape. Needs 6.
8. The phone and the emulator.
9. The documents.

## Skills

None is new. Of those vendored, read `jetpack-compose-performance` before step 5: reading the scroll late, stable parameters, measuring on a release build.

## Surface Freeze

- **A dependency for the animation or a shared element between screens.** Compose has what is needed.
- **The headers of an album, a playlist and Favorites**, and `CollectionHeader`.
- **Library's own bar.**
- **A switch in Eye candy**, search in the screen of an artist, a heart in the header.
- **The note** in the widget, both lock screens, Now playing and the lists of songs.

## Data Model

None.

## Risks

| Risk | How it fails | Mitigation |
| :-- | :-- | :-- |
| Something is read in a body and each step recomposes the grid | It stutters, only with many albums | Reads inside `Layout` and `graphicsLayer`; `dumpsys gfxinfo` on the phone; by hand on a release build |
| "Short" flips back and forth | The header trembles at the top | It is worked out from the same height in both modes, and only with the list at its top; tested around the limit |
| An entry of another height near the limit | A list barely longer is taken for the other case | The last entry is measured, not estimated |
| Touches on the header reach the list behind | A tap opens an album not seen | Behind there is only the empty item; checked on the phone |
| Text so large that the large header does not fit in 144 dp (Android 14 or later) | The last line lies over the buttons | The last line is left out if it does not fit |
| The place of a genre kept by the earlier version | The list is one entry off, once | Accepted: it lasts until the process ends |
| A drawing changes for a playlist or a song | A disc where a note goes | The note is what comes unless the disc is asked for; AC-9 goes through every place |

A folder out of reach and a scan in the middle change `Group`, and with it counts, line and covers; the list keeps its place by the keys of its entries, as today.

## Tests

`HeaderRulesTest.kt`, with its header (Article IX: a header half shrunk, or with the wrong covers, gives no error):

- The size at the top, halfway, at 88 dp and further; where it settles on each side of the half; a list that fits, one a little longer, one exactly at the limit and a long one.
- The covers with none, one, two and many albums, with two that look alike, with some without a picture, and for an artist with an album of their own and a compilation.
- The years with none, one, several, and with albums without a year.
- `smallRow`: English and Spanish at the width of the phone of record with 2,196 songs, and with less and less room.

The three genres of a decade, with ties and with fewer, are tested by `DecadesTest` (`047`). `LibraryTest.kt` gains `coverOrder`.

## Verification

```bash
bin/test
bin/lint
bin/build
bin/install
```

On Soundwave, over `adb`, with screen recordings for what moves, and test files in `music dev`, removed at the end:

1. An artist, a genre and a decade: large, small, up a little, to the top, let go halfway; both tabs; Home and back; the fast scroll (AC-1, AC-3 to AC-5).
2. Play, Shuffle and the options on every tab, against the options of the entry (AC-2).
3. A genre with one album and one with three; an artist with a compilation; a short list (AC-6, AC-14, REQ-6).
4. Search and selection (AC-8); landscape, both ways (AC-15).
5. An album with no cover in every place of AC-9, and an artist and a genre with only that one (AC-10); a cover deleted from the app's storage with `run-as` (AC-11).
6. Use eye candy off (AC-13); `gfxinfo` while scrolling (NFR-1); the accessibility tree (NFR-6).

On the emulator with Android 11: Spanish and the largest text (AC-7, NFR-5), Android's animations off (AC-13), a folder out of reach (AC-12), the light theme.

By the user: smoothness with their largest genre and decade on a release build, that no music cuts, TalkBack, and the SD card.
