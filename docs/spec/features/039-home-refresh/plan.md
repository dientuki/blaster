---
title: Home Refresh — Implementation Plan
spec_version: 0.1.0
last_updated: 2026-12-29
status: Approved
---

# PLAN: Home Refresh (`plan.md`)

## Approach

The gesture does three things, each with what the app already has: it asks `LibraryScanner` for a scan, picks Random again, and asks for the mixes to
be made again. Nothing joins them afterwards, which is what REQ-6 wants.

**The gesture is Library's.** Its `PullToRefreshBox`, with its colours and the second its animation lasts, comes out of `LibraryScreen` as `RefreshBox`, and
both screens use it. In Home it wraps the whole screen, so that the finger may start anywhere, the title included. With songs, the column that scrolls already
fills the screen. With none, the title is outside what scrolls, so the column around it gets `scrollable`, which only hands the drag on.

**The bar is `ScanBar`**, no longer private. In Home the title scrolls away with the rows, and the bar must stay (002, REQ-78), so it is drawn over them,
at the bottom of the title, and goes up with it until the top of the screen, where it stops. Being over them and not among them, it moves no row when it comes and goes.
Making Home's title slide as Library's does was the alternative: it would change how Home scrolls, which nobody asked for.

**Random** is `randomAlbums`, which gains the albums it may not take: on a refresh, those of the row. `BlasterApp` keeps them, saved beside the row, because
`randomAlbums` also runs each time the library changes, to fill the places left free: without them, a row of two would fill up with the repeated ones at the next change. They are
replaced at each refresh by those of the row at that moment, so an album can come back two refreshes later. When there is no other, row and list stay as they were.

**The mixes** are made in `RenewMixes`, from the one flow that decides when. It gains a fourth source, whether a refresh was asked for. When it was:

- it does not wait for a scan that is reading, as the rest does;
- it starts from no mixes, so that all eight are made and the 12 hours start again. The old ones stay on screen until the new ones are there;
- it tells `makeMixes` to take another artist of the day.

Today that flow drops what it is making when something changes (`collectLatest`). While a scan reads, the library changes every two seconds, so a refresh could be dropped
over and over and never arrive. It becomes `conflate` and `collect`: each making ends, and then the newest state is looked at. As they go one by
one, an older making can never write over the refresh. A coroutine of its own for the refresh was the alternative, and would need a lock for exactly that.

**The artist.** `makeMixes` already puts the current artist last among the candidates, for the day after. A refresh only skips the rule that keeps the one of
today. `DailyArtist` is saved as always, so it lasts until midnight or the next refresh.

**From the first card.** Random is wrapped in `key` with a count of refreshes, and For you in `key` with the moment its mixes were made: when that changes, the row starts anew. A scan changes
neither, so it moves nothing (`019`, NFR-3).

**Reused**: `LibraryScanner.request`, which already ignores a second request; `ScanBar`; `EmptyLibrary`; `randomAlbums`; `makeMixes`, `stillGood` and `DailyArtistSetting`.

## New Concepts

| Concept | What it is | Closest equivalent |
| :-- | :-- | :-- |
| `Modifier.scrollable` | Listens to a drag without moving anything; here it lets the box around it notice the pull | An `onTouchMove` that only calls the parent |

Used before, but worth recalling: `snapshotFlow` turns a Compose state into a `Flow` (a store's `subscribe`); `conflate` keeps only the newest value while the last is
being worked on, unlike `collectLatest`, which aborts the work; `key(x) { }` throws the state away when `x` changes, as React's `key`.

## Files

Kotlin files are in `app/src/main/java/com/dientuki/blaster/`, tests in `app/src/test/java/com/dientuki/blaster/`.

| File | New / Modified | What changes |
| :-- | :-- | :-- |
| `HomeRows.kt` | Modified | `randomAlbums` leaves out the albums of the row before a refresh |
| `Mixes.kt` | Modified | `MixSources` says whether another artist is wanted; `stillGood` whether a refresh was asked for; the joining of kept and made mixes comes here from `MixCards.kt`, to be tested |
| `MixCards.kt` | Modified | `RenewMixes` and `renewed` take the refresh; `conflate` in place of `collectLatest` |
| `LibraryScreen.kt` | Modified | `RefreshBox` comes out of the screen; `ScanBar` stops being private |
| `HomeScreen.kt` | Modified | `RefreshBox` around everything, the bar, and the `key` of the two rows |
| `BlasterApp.kt` | Modified | What a refresh does, handed to Home; the request, kept until the mixes are made; the albums Random may not repeat |
| `MixesTest.kt`, `HomeRowsTest.kt` | Modified | See Tests |
| `CLAUDE.md`, `docs/pending.md` | Modified | The current state, and what is left to check |

Specs `002`, `006`, `016` and `019`, and the mockup, already have the change.

## Steps

1. The rules of the refresh in `Mixes.kt` and `HomeRows.kt`, with their tests. **Provable with `bin/test`.**
2. `RefreshBox` and `ScanBar` taken out of `LibraryScreen`, with Library the same as before. Provable with `bin/build` and `bin/lint`; that it is the same, on the phone.
3. `RenewMixes`, `BlasterApp` and `HomeScreen`: the gesture, the bar and the rows. Provable with `bin/build` and `bin/lint`.
4. The phone, and the emulator for a folder out of reach.
5. The documents.

3 needs 1 and 2, which are independent.

## Skills

None: no dependency is added. `PullToRefreshBox` is of Material 3, already in use. `jetpack-compose-performance`, vendored, applies to step 3.

## Surface Freeze

- **A string**, such as "Updating…" or "No new songs": the spec has none.
- **Another way to scan, or a scan that forces unchanged files to be read**: `request()` is the same for all.
- **Making the mixes again when the scan ends**, so that the new songs go in: REQ-6 says no.
- **Filling Random up to 5 with the albums it had**: the user wants few rather than repeated (REQ-5).
- **A history of every album Random has shown**: only the row just before counts.
- **Refreshing For you and Random from Library.**
- **Changing the constants of `Mixes.kt`, or the second the animation lasts in Library.**

## Data Model

None. The artist of the day stays in DataStore, as it is.

## Risks

| Risk | How it fails | Mitigation |
| :-- | :-- | :-- |
| The library changes every 2 seconds during a scan and stops the making of the mixes | Silent: For you never changes while a scan reads | `conflate`: a making always ends. Checked on the phone with a long scan (AC-4) |
| A making that had begun before the refresh ends after it | Silent: the old mixes come back | They go one by one, in the same flow |
| The request is dropped before being served, by a rotation or by leaving Home | Silent: only Random changes | It is saved with the mixes and dropped only when they are ready; coming back to Home serves it |
| The artist is chosen but not saved | Silent: another one the same day after closing the app | It is saved before the mixes are shown, as today; AC-5 |
| `conflate` changes when the mixes are renewed without a refresh | Silent: they change with Home on screen | The rule is still `stillGood`; the tests of `016` pass unchanged but for the new argument, and AC-8 is looked at |
| A refresh in the first scan of a library | Mixes made with the few songs read, until the next renewal | Accepted: it follows from REQ-6, and another refresh fixes it |
| A library change fills Random with the albums it had | Silent: a repeated album appears seconds after the refresh | The albums it may not take are saved and passed each time; a test |
| A second pull while the mixes are being made | It makes them once, not twice | Accepted: making them takes less than the animation |
| `key` around a row loses its place at the wrong moment | For you or Random jump to the start after a scan or a rotation | Neither a scan nor a rotation changes the key; both are looked at on the phone |
| The pull is taken by a row that scrolls sideways | Nothing happens when pulling on it | Tried on each row on the phone |
| `RefreshBox` changes Library | The pull or its search behaves otherwise | Library is looked at after step 2: its tabs, a genre and with no folders |

A removed SD card and a revoked folder: `makeMixes` and `randomAlbums` already take only what can be played. A call does not touch any of this.

## Tests

- `MixesTest.kt`, in the header it has. With a refresh, no mix is kept before 12 hours nor with Home on screen, and the joined set carries the moment of the refresh; without one,
  it carries the old moment. The artist is another in every one of many seeds when there is another with enough songs, the same when there is only one, and the one a refresh chose is kept by
  a later renewal of the day.

- `HomeRowsTest.kt`, in the header it has. A refresh repeats no album of the row, in many seeds; with seven albums it leaves two, which stay two when the library changes, and an
  album new to the library fills a place; with no other, the row stays.

No fixture is loaded: the feature reads no tag.

## Verification

```bash
bin/test
bin/lint
bin/build
bin/install
```

On Soundwave, over `adb`, with `bin/logcat` open:

1. Library as before: pull in each tab and in a genre.
2. Home: pull from the title, from a row and from the space between two. The animation comes and goes, and the log says `Scan started` (AC-1).
3. With For you and Random scrolled to the side, pull: others, none of Random repeated, from the first card, and tapping a mix plays what its card says. The log line `Mixes: made` gives the time, with
   the user's library (AC-3, NFR-1, NFR-2).
4. A new album in `music dev`, pull, and touch nothing: first in Recently added (AC-2).
5. Some hundreds of copies of a test song in `music dev`, pull: For you and Random change with the bar in sight, and stay the same when it goes; scroll meanwhile, and the bar stays at the
   top (AC-4). Other copies, close the app and open it: the bar with no gesture (AC-7). All of it is deleted at the end.
6. The artist: note it, pull, see another; close from recents, open, the same one (AC-5).
7. A mix playing, with its queue noted, and pull: the same song goes on and the same queue (AC-6).
8. After a pull, Library, the phone turned, and back: the same rows (AC-8).
9. Every section off, and pull (AC-9). The sections are put back.

On the emulator with Android 11, which starts empty: with no folders, pull (AC-11); with a folder that has no songs, pull (AC-9); with two folders of songs, one renamed over
`bin/emulator adb shell` so that it is out of reach, pull (AC-10).

By the user: that the gesture feels like Library's, and that the music does not cut.
