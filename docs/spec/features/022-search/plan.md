---
title: Search — Implementation Plan
spec_version: 0.2.0
last_updated: 2026-12-26
status: Approved
---

# PLAN: Search (`plan.md`)

## Approach

**It is built on spec `029`**, which must be merged first. From it this plan expects `Places` in `Navigation.kt`, held by
`BlasterApp.kt`: one path per section, a tap on the bar that changes section, or does nothing on the current one, and the
saved state of a screen of Library kept while the user is in another section.

`Browser`, in `LibraryScreen.kt`, draws both Library and a genre: it receives the artists, albums and songs, orders
them, cuts them into sections and hands them to `Catalog`. `SearchBar` is there too, but keeps its text to
itself. The feature is one filter between what `Browser` receives and what it orders. Headings, grid or list, marks,
options, the fast scroll and greyed music then come out right with no change, since they see a shorter list.

**The rule is pure Kotlin**, in a new `Search.kt`:

- `searchable(name)` gives a name as it is compared: accents taken off, only letters and numbers, in lower case. It uses
  the `NFKD` form of `Normalizer`, which also turns the wide letters of Japanese tags into ordinary ones.
- `queryOf(typed)` gives a `Query`, or `null` while there is nothing to search. It cuts the text at spaces and passes each
  word through `searchable`, dropping those left empty. If no word is left, the text itself, trimmed, is looked for as
  written, ignoring case. With fewer than two characters in all, it is `null`.
- `Query` says whether a name matches: every word is inside its searchable form, or the raw text inside the name.
- `List<T>.matching(query, …)` filters, keeping the order. With no query it returns the same list.

**The searchable form is made once**, with the library. `Song`, `Album` and `Group` get `searchName`, a value of their body
computed on creation, as `Album.available` is. `LibraryStore` builds them off the main thread, where ordering the names
with a `Collator` already costs much more. A letter typed then costs only 5,941 looks inside short texts, which the
screen can do by itself, with no coroutine and no moment showing old results.

**The state** lives in `Browser`, in `rememberSaveable`: the text; and *in which visit to Library* the search was opened,
or nothing. `BlasterApp` holds that visit, a number that grows when a button of the bottom bar changes the screen. The search
is open only while both agree. So leaving by the bar closes it (REQ-11), though `029` keeps the state of that screen, and
opening a result or Now playing and going back does not (REQ-10).

**Position.** The whole view keeps its scroll states, untouched, so closing the search shows it as it was. The results have
their own, one for each tab, made anew when the text or the order changes, with the same `rememberScroll`.

**The queue** comes from `sortedTracks`, the whole tab, and not from what is drawn (REQ-9). This is the one place where the
two lists part: `Catalog` gets the songs found, `play` the whole list.

**The keyboard.** `Scaffold` gives the content the height of the bottom bar as its margin, and the keyboard covers more
than that. The content gets `consumeWindowInsets(innerPadding)` and `imePadding()`: only what the bar did not already
cover is added. The bar and the mini player stay behind the keyboard, as the mockup draws it. Android 11 only
tells the height reliably with `adjustResize` in the manifest.

**Reused**: `Browser`, `SearchBar`, `Catalog`, `rememberScroll`, `EmptyText`, the hints of `Tab`, and the strings.

**Rejected**: *a query in Room, or its FTS tables*, since the screens read a `Library` in memory and the match is in the
middle of words, which FTS does not do; *`SearchBar` of Material 3*, which brings its own screen of results; *an index built
when the search opens*, which would show the whole list for a moment on going back, and move the position.

## New Concepts

| Concept | What it is | Closest equivalent |
| :-- | :-- | :-- |
| `Normalizer.Form.NFKD` | Splits a letter from its accent, and turns variants of a letter into the plain one | `text.normalize('NFKD')` |
| `imePadding`, `consumeWindowInsets` | A margin as high as the keyboard, less what a parent already left | `padding-bottom: env(keyboard-inset-height)` |
| `windowSoftInputMode` | A line of the manifest: what Android does with the app when the keyboard shows | `interactive-widget=resizes-content` in the viewport `meta` |
| `KeyboardOptions`, `KeyboardActions` | Which button the keyboard shows and what it does | `enterkeyhint="search"` and `onKeyDown` |
| `LocalSoftwareKeyboardController` | Hides the keyboard from code | `input.blur()` |

Already in the app: `rememberSaveable`, `FocusRequester`, `BackHandler`, `Normalizer`.

## Files

Kotlin files are in `app/src/main/java/com/dientuki/blaster/`.

| File | New / Modified | What changes |
| :-- | :-- | :-- |
| `Search.kt` | New | `searchable`, `Query`, `queryOf` and `matching` |
| `Library.kt` | Modified | `searchName` in `Song`, `Album` and `Group` |
| `LibraryScreen.kt` | Modified | The text and the visit in `Browser`; the filter; the scroll states of the results; the text with no results; `SearchBar` gets its text from outside; `EmptyText` also takes a text already made |
| `BlasterApp.kt` | Modified | The visit, handed to `LibraryScreen` and `GenreScreen`; the margin of the keyboard |
| `app/src/main/AndroidManifest.xml` | Modified | `windowSoftInputMode` of `MainActivity` |
| `res/values/strings.xml` | Modified | `search_nothing` |
| `app/src/test/java/com/dientuki/blaster/SearchTest.kt` | New | See Tests |
| `docs/spec/features/002-navigable-interface/spec.md` | Modified | On closing: tick what was seen holding |
| `CLAUDE.md`, `docs/pending.md` | Modified | `Search.kt`, the state of the feature, and what is left to check |

The mockup already draws all this.

## Steps

1. `Search.kt` and `SearchTest.kt`. **Provable with `bin/test`.**
2. `searchName` in `Library.kt`, with its test. **Provable with `bin/test`.**
3. `search_nothing`, `SearchBar` with its text from outside, and the filter, the results' scroll states and the text with
   no results in `Browser`. Provable with `bin/build` and `bin/lint`. **Phone.**
   - The keyboard comes up only when the search button is tapped, never on coming back: a saved flag, turned
     off once the field has asked for the focus.
   - The back arrow hides the keyboard if it is up and closes otherwise; the keyboard's own search button hides
     it. Android already does the first for the back gesture.
   - Autocorrection is off.
   - Closing empties the text.
4. The visit in `BlasterApp.kt`, and closing the search with it. It grows where the bar changes `Places`, and only
   if the tap gives other places: tapping the current section gives the same ones, and must not close the search. **Phone.**
5. `adjustResize` in the manifest, and the margin in `BlasterApp.kt`. Provable with `bin/build` and `bin/lint`. **Phone.**
6. **Phone**: the pass under Verification.
7. Tick what was seen in specs `022` and `002`; update `CLAUDE.md` and `docs/pending.md`.

Step 2 needs 1; 3 needs 2; 4 needs 3; 5 is independent, but touches the same file as 4.

All of them need spec `029` merged.

## Skills

None. The feature adds no dependency, plugin or base image. Of those vendored, `edge-to-edge` applies to step 5 and
`jetpack-compose-performance` to step 3.

## Surface Freeze

- **A permission, a dependency, a search `Activity` or a `SearchView`**: none is needed.
- **Any string beyond `search_nothing`**, such as a count of results or a suggestion.
- **A drawing or a button with no results**: the user will design that screen later.
- **A change to the Room schema**, or a column with the searchable name.
- **Making the queue from what was found**: the user decided it is the whole list.
- **Sort and grid or list while searching**: the field takes their place, and the results follow what was chosen.
- **Hiding the keyboard when the list is scrolled**: not asked for.
- **Search in the albums of an artist, Playlists or History.**
- **Remembering the last text** once the search is closed.

## Data Model

None. `searchName` is only in memory.

## Risks

| Risk | How it fails | Mitigation |
| :-- | :-- | :-- |
| The queue is made from the songs found | Silent: it plays, and stops too soon | AC-10 looks at the queue |
| A name with no letters or numbers, such as "!!!", has an empty searchable form | Silent: it is never found | The raw text is looked for; test |
| An empty word matches every name | Silent: "rock -" shows everything | Empty words are dropped; test |
| Names in Japanese or other scripts lose what is not a letter | Silent: not found | The same function treats the name and the text; test with a Japanese name |
| The saved position is applied to other results | Silent: the list opens somewhere in the middle | Results are there from the first frame, and a new text gives a new state; AC-6 |
| The search is still open after leaving by the bar and going back | Silent: Library seems to have lost music | The visit; AC-11 |
| The visit grows with a tap that changes nothing | The search closes by itself | Step 4 |
| The keyboard covers the last results | Silent: they seem not to exist | Step 5; AC-12 |
| The margin is added twice, over the bar's | An empty strip above the keyboard | `consumeWindowInsets`; AC-12 |
| `adjustResize` changes the dialog for a playlist's name | The dialog moves or is cut | It is another window; opened once in the pass |
| Filtering on each letter stalls the keyboard | Letters late | The names are ready; AC-9. If it stalls, the filter moves to `Dispatchers.Default` |
| `searchName` slows each rebuild of the library in a scan | A scan somewhat longer | Off the main thread, and small beside the ordering; seen in the pass |
| SD card out, folder removed, rotation, process ended, call | — | Greyed songs are in the list; a removed folder leaves it; text and visit are saved; a call changes nothing |

## Tests

No tag is read, so no fixture is owed. These defend against music that is there and is not found, with no error:

- `SearchTest.kt`:
  - nothing is searched with none or one character, spaces and punctuation not counted; "u2" finds "U2";
  - case and accents, in the text and in the name: "arbol" and "ÁRBOL" find "Árbol";
  - "acdc", "ac dc" and "ac/dc" find "AC/DC"; "dont" finds "Don't";
  - the middle of a word: "man" finds "Enter Sandman";
  - several words, in any order, all of them needed; a word of symbols among others is ignored;
  - only symbols: "!!!" finds "!!!", and `%%`, `""` and `**` find nothing in ordinary names;
  - a name in Japanese is found by part of it, and wide letters by ordinary ones;
  - what is found keeps the order of the list, and with no query the list is the same.
- `LibraryTest.kt`: a song, an album, an artist and a genre are each found by their own name, and a song is not found by its
  artist's.

The screen, the visit and the keyboard have no unit test: they need Android, and are checked on the phone.

## Verification

```bash
bin/test
bin/lint
bin/build
bin/install
```

All exit 0 (AC-14). Then, on the phone, with the user's library:

1. Artists: one letter, everything; two, only the matches; an artist with an accent typed without it (AC-1, AC-2).
2. A name in each tab, in grid and in list, and Albums by year: the matches keep their headings (AC-3). Text typed in
   Artists, then Albums (AC-4). A genre, and a song of another one (AC-5).
3. Albums, scrolled before the search: results, an album, back; then the close button (AC-6). The same turning the screen
   and going to another app (REQ-10).
4. Text with no match, and `%%`, `""` and `**` (AC-7).
5. Tracks: tap a song found and look at the queue (AC-10). Its options, those of an album and those of an artist (REQ-8).
6. Results, Settings, Library; results, Settings, back to Home, Library; and Library tapped
   with the search in view (AC-11). Results, Now playing from the mini player, back: the
   search is still there.
7. Results that do not fit, with the keyboard up, in portrait and landscape, to the end of the list (AC-12). The back arrow,
   the gesture and the close button with the keyboard up (AC-13). The dialog for a new playlist, once.
8. A word typed quickly in Tracks (AC-9), and a search left open during a rescan (NFR-3).
9. By the user, in `docs/pending.md`: a song of the SD card, ejected (AC-8).
