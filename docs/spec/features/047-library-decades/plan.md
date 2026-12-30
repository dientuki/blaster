---
title: Library Decades — Implementation Plan
spec_version: 0.1.0
last_updated: 2026-12-30
status: Approved
---

# PLAN: Library Decades (`plan.md`)

## Approach

A decade is one more grouping of the albums, beside artists and genres, and its screen is that of a genre with other contents. What is new is a file of rules, `Decades.kt`, and a radio with an origin of its own.

**What a decade is.** `Decades.kt`, pure Kotlin, holds `class Decade(val key: String, val music: Group)`. The key is the first year as text, "1990", or `NO_DECADE`, "none". It is what is saved, compared and passed around: the argument of the screen, the key of the selection, the origin of the radio and the name of the queue. The name on screen is made from the key each time it is drawn, so it follows
the language and the year. `music` is the same `Group` artists and genres use, with the key as its name, so counts, covers, availability and `inAlbumOrder` come for free. `Library` builds `decades` with the rest and finds one with `decade(key)`.

**Its name.** `isOld(start, thisYear)` is pure and tested; `decadeTitle(key, thisYear, resources)` picks `decade_name`, `decade_name_old` or `sort_no_year`. Two digits are for the current decade and the nine before it. A decade later than the current one, from a mistaken tag such as 2093, also takes four digits: with two it would share the name of the 1990s.

**A year of 0** (REQ-4) becomes no year in `LibraryBuilder.albumOf`, the one place every year on screen comes from, by taking the first year above 0. The tag reader and the rows already saved stay as they are, so nothing is scanned again, and an album whose first song says `0000` takes the year of the next.

**The tab.** `Tab` gains `Decades` between Genres and Tracks, and each tab a third place for its order, `inDecade`. `Browser` tells today a genre from Library by whether there is a back arrow; it will take the `GridView` it belongs to (`Library`, `Genre` or `Decade`), from which it gets the orders and the choice of grid or list, and the tab it opens on.
The artists of a genre and of a decade come from one function, `artistsWithin(library, group)`, which keeps the songs of the group instead of asking for the genre's name.

**The radio** is a fifth origin, `RadioOrigin.OfDecade(key)`, in the machinery of `009`. What is particular to it, in `Radio.kt`:

- **The seed is several.** The three genres and the three songs are not averaged into one: with three genres that share little, a Rock song would have a sixth of the whole and never reach the 0.4 that counts as similar. `RadioSeed` gains `parts`, a seed for each genre, with that genre alone and neither artists nor years, and one for each song, made as that of a
  song's radio. A song is as similar as it is to the part it is most similar to. For the other origins `parts` is empty and nothing changes.
- **It never leaves the decade.** `radioGroup` takes for a decade only the songs of `decade(key)` in the library of that moment, so one whose year a scan corrected is out from the next group.
- **What is similar runs out.** It takes the similar ones as always, 5 per artist. Only when all of them went into the group, and there is room, does it fill it with the others of the decade, at random and on the same count per artist.
- **Its first song** is a random one that can sound and has one of the three genres, or any.
- In `isOwn` a decade answers no, as a song does: `OWN_MARK` keeps apart the songs of an album or an artist, and here they would all have it.

**What was heard** comes from `app.listens.songs()`, already used by smart playlists. `seedOf` takes it as a parameter with an empty list by default, so mixes and "When the queue ends" do not change. `BlasterApp.rememberRadio` already suspends. `PlaybackService.goOnWithRadio` does not, and it must take the origin **when the radio starts**, not when songs are due, which with 51 songs is much later:
it starts a `Deferred` with the seed as soon as the origin changes, apart from the job that adds songs, which each event cancels.

**The queue.** `QueueName` gains `OfDecade(key)` and `DecadeRadio(key)`, saved as `decade:1990` and `decadeRadio:1990`, and `queueTitle` writes them. `QueueKind` gains `DecadeRadio`, at the end; Room saves it by its name, as with `GenreRadio` in `033`.

**Reused**: `Group`, `Catalog`, `CoverEntry`, `SortButton`, `rememberSort`, `rememberGrid`, `rememberSelecting`, `SelectionBar`, `OptionsSheet` and its options, `albumAndSongCounts`, `likenessOf`, `withinArtistLimit`, `queue_radio`, `Found`. `Mixes.decadeMix` works out its decade with the new `decadeOf`.

**Rejected**: a decade as a genre with an invented name, since the name would be saved in one language; and asking the database for the decades, since the library is already in memory.

### Details that are easy to get wrong

- **Orders taken by position.** `Browser` unpacks `sorts` into four names; a tab in the middle would give Tracks the order of Decades and compile. Take each by its tab.
- **`first` of `SortPlace`** is the first order offered. The albums of a decade offer Name, Year and Added, in the menu's order of always, and start by Year: the enum gains `startsBy`, which is the first offered unless said.
- **"No year" by year** would have one heading, "No year": in that decade the sections are one without heading. In Library that heading stays.
- **"No year" last in both orders**: reversing the list is not enough.
- **The keys are not names.** `searchName` of the group is that of its key: search by the name on screen, or "90" would find every decade of 1900 and "no year" nothing.
- **Statistics shares `Tab` and `Tabs`** and stays with four: it lists its tabs one by one instead of `Tab.entries`, and its `when` does nothing for Decades.
- **`radioOriginOf` drops an empty value**, so "No year" needs a key with text.
- **Tabs of their own width.** `Row` with `weight` cannot do it. `Tabs` becomes a small `Layout` inside a horizontal scroll: each tab measures what its name needs, what is left over is shared, and with nothing left over they scroll. Names never wrap. The chosen one is brought into view.

## New Concepts

| Piece | What it is | In TypeScript/React |
| :-- | :-- | :-- |
| `Deferred` kept in a field | A value being worked out, that several can wait for | A `Promise` kept in a ref |
| `Layout` with `maxIntrinsicWidth` | Asks each child how wide it would like to be before placing them | Reading `scrollWidth` in a layout effect; close to `flex: 1 1 auto` |
| `BringIntoViewRequester` | Asks the scroll around a child to show it | `element.scrollIntoView()` |

## Files

Kotlin files are in `app/src/main/java/com/dientuki/blaster/`, tests in `app/src/test/java/com/dientuki/blaster/`.

| File | New / Modified | What changes |
| :-- | :-- | :-- |
| `Decades.kt` | New | `Decade`, `decadeOf(year)`, the grouping, the order, `isOld`, the title, the main genres, the songs heard most and the two years of the smart playlist |
| `Library.kt` | Modified | `decades`, `decade(key)` |
| `LibraryBuilder.kt` | Modified | A year of 0 is none |
| `Sorting.kt`, `GridChoice.kt` | Modified | `Decades`, `DecadeArtists`, `DecadeAlbums`, `DecadeTracks`, `startsBy`; `GridView.Decade`, a grid at first |
| `LibraryScreen.kt` | Modified | The tab, `Browser` by place, `DecadeScreen`, `artistsWithin`, `Tabs` |
| `CollectionOptions.kt` | Modified | `rememberDecadeOptions` |
| `Navigation.kt`, `BlasterApp.kt` | Modified | `Route.DecadeAlbums`; the radio reads what was heard |
| `Radio.kt`, `PlaybackService.kt` | Modified | `OfDecade`, `parts`; the seed as a `Deferred` |
| `QueueName.kt`, `LastQueue.kt` | Modified | The two names; `DecadeRadio` |
| `SmartRulesScreen.kt` | Modified | `RulesFor.decade(key)` |
| `SelectionBar.kt`, `StatisticsScreen.kt`, `Mixes.kt` | Modified | The count of decades; its four tabs; `decadeOf` |
| `values/strings.xml`, `values-es/strings.xml` | Modified | The texts of the spec |
| `DecadesTest.kt` | New | See Tests |
| `RadioTest.kt`, `QueueNameTest.kt`, `LastQueueTest.kt`, `SortingTest.kt`, `LibraryBuilderTest.kt`, `PlaybackQueueTest.kt` | Modified | See Tests |
| `CLAUDE.md`, `docs/pending.md` | Modified | Layout, state, what is left |

Spec `002` (REQ-90, REQ-91 and what goes with them), the mockup and the scope in `docs/discovery.md` already have the change.

## Steps

1. The texts. `bin/test` (`TranslationTest`).
2. `Decades.kt`, `Library`, the year of 0. **Provable with `bin/test`.**
3. The orders and the choice of grid. **Provable with `bin/test`.**
4. The names of the queue and its saving. **Provable with `bin/test`.** Needs 2.
5. The radio: rules, then the service. **Provable with `bin/test`.** Needs 4.
6. `Tabs` and `Browser` by place, with nothing new in sight. `bin/build`, `bin/lint`. Needs 3.
7. The tab, the screen, the options, the selection, the smart playlist. Needs 5 and 6.
8. The phone and the emulator.
9. The documents.

## Skills

None: no dependency is added.

## Surface Freeze

- **A version of either database.** No table changes.
- **Reading other tags, or reading the library again.**
- **A decade in Statistics, on Home or inside a genre**, and a heading over the decades.
- **An options button in the screen of a decade.** It comes with the header of `048`.
- **Changing the constants or the likeness of the other radios.**
- **Changing the name of the decade mix** (`016`), which always has two digits.

## Data Model

None. The kind and the name of the queue are saved as text.

## Risks

| Risk | How it fails | Mitigation |
| :-- | :-- | :-- |
| The radio leaves its decade | Silent: a song of another decade among fifty | The candidates are only those of the decade; a test that asks for groups until none is left and looks at every song |
| The origin is taken late or again | Silent: what is heard during the radio changes it | The `Deferred` starts with the radio; a test in the service that marks songs as heard in the middle |
| What was heard cannot be read | The radio would not start | It counts as nothing heard, and goes by the genres |
| The seed fails or is `null` | The radio would never go on | A `null` is not kept, so the next event tries again, as today |
| One more grouping slows the opening | A slower start with 5,941 songs | The songs are taken from `tracks`, already sorted: nothing is sorted again. The time of building the library is in the log before and after |
| Statistics' tabs change width | They no longer measure the same as one another | Accepted: it is one component |
| `DecadeRadio` read by an older APK | It cannot read the saved queue | Nothing to do: an older APK is not installed over a newer one |
| The year changes with the app open | The 1930s keep two digits until the screen is drawn again | Accepted |

An SD card taken out, a folder removed and a scan during the radio are handled where the other radios are: `canSound` and `goOnWithRadio`.

## Tests

Article IX asks for them: a wrong decade, or a song of another in the radio, shows no error.

- `DecadesTest.kt`, with its header. The years 1989, 1990, 1999 and 2000; an album whose songs have different years, whole and once; "No year" last in both orders and absent with none; the cover of the newest album that has one; the names in 2026 and in 2031, with 1920, 1930 and a year to come; the three genres with ties and with fewer; the songs heard most with ties, with one and
  with none; the rules for the 90s.
- `LibraryBuilderTest.kt`: `0000` as no year, and the year of the next song; `compilation.opus` in the 2000s and `second_disc.opus` in the 2010s, read from the real files.
- `RadioTest.kt`: every group until the end is of the decade, the similar ones first and the others after; it starts with a song of the three genres, or with any; it goes by a genre alone and by a song alone; 5 per artist; one song starts nothing; "No year"; its text there and back. Those already there pass unchanged.
- `QueueNameTest.kt` and `LastQueueTest.kt`: both names there and back, in both languages; the radio comes back as one, and as an ordinary queue when the decade is gone.
- `SortingTest.kt`: what each new place starts by and offers.
- `PlaybackQueueTest.kt`: a radio of a decade goes on inside it, from the origin it had at the start.

## Verification

```bash
bin/test
bin/lint
bin/build
bin/install
```

On Soundwave, over `adb`, with test files in `music dev`, removed at the end:

1. Albums of 1925, 1968, 1989, 1990, 1999 and 2000, one without `DATE` and one with `0000`: the tab, its order, both ways, kept after closing; the headings; going back to the same place (AC-1 to AC-3, AC-6, AC-10).
2. A compilation of 1994 and 2003 (AC-5); then the year of an album alone in its decade corrected, with the decade open (AC-8).
3. Each option, looking at the queue and its name (AC-4); the smart playlist (AC-14); two decades selected (REQ-15).
4. The radio: the first song, several groups, the log, and one with a single song (AC-11 to AC-13).
5. The search, in the tab and inside a decade (AC-9).
6. After ending the process, the queue and the radio of a decade come back with their name (REQ-13, REQ-17).

On the emulator with Android 11: Spanish with the largest text (AC-15), the light theme, and a folder out of reach (AC-7).

By the user: the whole library, on opening the app and the tab (NFR-3), and by ear what the radio brings.
