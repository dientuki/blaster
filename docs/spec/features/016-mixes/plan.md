---
title: Mixes — Implementation Plan
spec_version: 0.6.0
last_updated: 2026-12-31
status: Approved
---

# PLAN: Mixes (`plan.md`)

## Approach

Three pieces, each with its rules in pure Kotlin: counting what is heard, making the mixes, and drawing them.

**What is heard is measured in the service**, the only place that lives with the app closed and the phone locked.
A small class, `Listening`, adds up the time the current song has really been sounding, by the clock and not by the
position, so a seek adds nothing and a pause stops it. `PlaybackService` tells it when the song changes and when
sound starts or stops, from the listener it already has, and asks it again from the loop that saves the position
every 5 seconds. Each time the sum passes half the length a listening is written, and again one whole length later:
that is how a song heard twice without leaving it counts twice. `History` was the alternative, but it holds what
started, once per song, and 019 wants it so.

**Each listening is a row** in a new table of `PlaylistDatabase`, version 5. The mixes do not read them all, which
would grow for years: the database returns one line per song, with how many times and when last, and the single
rows of the last 30 days only.

**The mixes are pure functions over `Library`** in a new `Mixes.kt`, like `Radio.kt` and `HomeRows.kt`. Because you
played and Artist of the day are `startRadio` of spec `009` cut at 50, not a second idea of likeness. A mix keeps
the ids of its songs; what can be played is filtered when it is shown, so a card taken out empties it and the card
back fills it again (NFR-3).

**They live in `BlasterApp`, saved with the navigation**, as the random albums of 019, and for the same reason:
Android drops that state exactly when the app is closed from recents. No timer runs: on each entry to Home (the
screen, or the app back in front of it) the mixes older than 12 hours are dropped and made again. A renewal nobody can
see does not need to happen, and this is what makes one that falls due with Home on screen wait. While Home stays,
only mixes that are missing can be added. WorkManager or an alarm would be a second mechanism for nothing.

**The artist of the day is kept in DataStore**, name and day, since it must outlive the closing that renews the rest.
Working it out from the date alone was the alternative; it would change in the middle of the day with the library.

**Reused**: `startRadio`, `seedOf` and `unnamedArtists`; `CoverEntry`, `OptionsSheet`, `PlayOption` and `QueueOptions`;
`play` of `BlasterApp`, which already filters, ends a radio and opens Now playing; `Library.heardSongs`; `saving`; the
`settings` DataStore; the ID3 list of `Id3Genres.kt`.

**Opening a mix (REQ-17, added on 2026-12-31)** reuses the screen of a playlist. A new route of Home, `Mix`, carries the kind
of the mix, of which there is one at most, and `MixScreen` hands its songs to `PlaylistScreen` with no share, delete or handles. The
songs come from the same `mixCards` that draws the row, so the screen and the card cannot differ. The mixes are renewed only with Home
on screen, so an open mix does not change; one left with fewer than 10 songs is no longer found, and its screen closes as that of a deleted
playlist does. A screen of its own was the alternative: it would repeat the header, the rows, the swipe and the selection.

## New Concepts

| Concept | What it is | Closest equivalent |
| :-- | :-- | :-- |
| `GROUP BY` into a class that is not a table | A Room query whose rows fill a plain `data class` | A typed `groupBy` in Prisma |
| `collectLatest` over `combine`, in a composable | Runs again when either source changes, and cancels the run it was in | A `useEffect` with an `AbortController` |
| `Sequence` | A list worked out one item at a time, only as far as needed: the next artist is tried only if the first gives no mix | A generator, `function*` |
| `java.time.LocalDate` | A day with no time, for "the same all day" | `Temporal.PlainDate` |

## Files

Kotlin files are in `app/src/main/java/com/dientuki/blaster/`, tests in `app/src/test/java/com/dientuki/blaster/`.

| File | New / Modified | What changes |
| :-- | :-- | :-- |
| `PlaylistDatabase.kt` | Modified | `ListenEntity`, `ListenDao`, version 5 with its automatic migration |
| `app/schemas/com.dientuki.blaster.PlaylistDatabase/5.json` | New | The exported schema |
| `Listening.kt` | New | `Listening`, which counts, pure Kotlin; and `Listens`, which saves and reads, shaped like `History` |
| `PlaybackService.kt` | Modified | Tells `Listening` what sounds |
| `BlasterApplication.kt` | Modified | `listens`, and the artist of the day |
| `tags/Id3Genres.kt` | Modified | Whether a name is on the ID3 list, ignoring capitals, spaces and hyphens |
| `Mixes.kt` | New | The eight rules, the renewal and the choice of the artist, pure Kotlin |
| `DailyArtist.kt` | New | The artist and its day, in DataStore, shaped like `LockStyleSetting` |
| `MixCards.kt` | New | The row of cards, and the state that makes, saves and renews the mixes |
| `CollectionOptions.kt` | Modified | `rememberMixOptions`, beside those of albums and artists |
| `HomeScreen.kt` | Modified | Draws the real row, or none; loses `Mixes` and `MockOptions` |
| `BlasterApp.kt` | Modified | Holds the mixes and hands them to Home |
| `MockHome.kt` | Deleted | — |
| `res/values/strings.xml` | Modified | The three `mock_` strings go; `mix_decade` takes a number |
| `Navigation.kt` | Modified | The route `Mix` (REQ-17) |
| `PlaylistScreen.kt` | Modified | `MixScreen`, and a `PlaylistScreen` that may have no share button (REQ-17) |
| `ListeningTest.kt`, `MixesTest.kt` | New | See Tests |
| `docs/spec/features/002-navigable-interface/spec.md` | Modified | REQ-58 and `mix_decade`; REQ-92, the screen of a mix (REQ-17) |
| `CLAUDE.md`, `docs/discovery.md`, `docs/pending.md` | Modified | The new files, the version of the database, the scope, what is left to check |

The mockup already draws the row and its sheet. The screen of a mix is added to `docs/mockup/index.html`, and to its `README.md` (REQ-17).

## Steps

1. Spec `002` first (Article XIV): in REQ-58, what a mix holds is in spec `016`, one with fewer than 10 songs is not
   there, and the sentence about made-up mixes goes; `mix_decade` becomes `%02ds mix`. Add mixes and what was heard to the
   scope of `docs/discovery.md`.
2. `ListenEntity`, `ListenDao` and version 5; `Listening` and `Listens`, with `ListeningTest`. **Provable with
   `bin/test`**; the migration's code with `bin/build`, which exports `5.json`.
3. Join it to `PlaybackService` and `BlasterApplication`: song changes, the swap of a crossfade (`show`), the end of
   the queue, and the 5-second loop. A listening is logged. Provable with `bin/build`; that it counts right, on the phone.
4. The ID3 list and the six mixes that are not radios, with their tests. **Provable with `bin/test`.**
5. Because you played, Artist of the day with its choice, and the renewal, with their tests. **Provable with
   `bin/test`.**
6. `DailyArtist`, `MixCards`, `rememberMixOptions`, `HomeScreen` and `BlasterApp`; delete `MockHome.kt` and the `mock_`
   strings. How many mixes were made and in how long is logged. Provable with `bin/build` and `bin/lint`.
7. **Phone**: the pass under Verification.
8. Update `CLAUDE.md` and `docs/pending.md`, and tick the criteria seen holding.
9. REQ-17: specs `002` and `039` and the mockup first; then the route, `MixScreen` and the tap of the card. Provable with `bin/build`,
   `bin/test` and `bin/lint`; that it opens and plays nothing, on the emulator or the phone.

Step 3 needs 2; 5 needs 4; 6 needs 1, 2 and 5. Steps 2 and 4 are independent.

## Skills

None. The feature adds no dependency, plugin or base image. Of those vendored, `jetpack-compose-performance` applies to
step 6.

## Surface Freeze

- **`fallbackToDestructiveMigration` on `PlaylistDatabase`**: it would delete Favorites and the playlists.
- **`room-testing`, Robolectric or an `androidTest` directory**: they are dependencies. The migration is checked on
  the phone, as in `008`, `015`, `018` and `019`.
- **WorkManager, an alarm or a timer** for the 12 hours: the entry to Home is enough.
- **Changing `heard` or filling the new table from it**: History stays as it is, and the mixes start from nothing.
- **A new `QueueKind` for mixes**: a mix is an ordinary queue, also for `018` when it is restored.
- **A second likeness, or changing the one of `009`**: `Radio.kt` is not touched.
- **A limit, a cleaning or a button for what was heard**: the user wants it kept forever.
- **A "loading" card, a message for a missing mix, or any new string**: the row just is not there.

- **Sharing, renaming, reordering or taking songs out of a mix** (REQ-17): its screen shows and plays, no more.

## Data Model

| Database | Change | An upgrade |
| :-- | :-- | :-- |
| `PlaylistDatabase`, 4 to 5 | New table `listen`: `id`, its own number; `path`, the song's file; `at`, when it passed its half, in milliseconds | `@AutoMigration(from = 4, to = 5)`. The other tables are not touched. The hold of Article VIII does not cover it |

`LibraryDatabase` does not change, so installing this scans nothing again. In DataStore, `settings` gains the artist of the
day and its date.

## Risks

| Risk | How it fails | Mitigation |
| :-- | :-- | :-- |
| Time is credited to the wrong song at a change | Silent: skipped songs count, or heard ones do not | The change closes the account of the song that leaves before opening the next; tests; the log says each listening |
| The two players of a crossfade both count | Silent: a song counts twice, or its time goes to the next | Only the active player is heard, as in `refresh`, and the swap is a change of song. A crossfade never takes more than half a song (`017`), so the one that leaves has already passed its half |
| A song that starts again by going back to its beginning is not a change for the player | Silent: a second listening is lost | The sum goes on: one more whole length is one more listening |
| The process dies between the half and the next check | One listening is lost | At most 5 seconds. Accepted |
| Playing halves across two runs of the app | A song paused at 40% and finished tomorrow does not count | Accepted: the sum is not saved |
| Mixes made in the middle of the first scan | Silent: Never played stays all day with the first ten songs read | No mix is made while a scan is reading songs; those already there stay. On a new install the row arrives when the scan ends |
| The library is rebuilt often and each time the missing mixes are tried | Home stutters | Off the main thread, only while Home is on screen, and only the missing ones; the time is in the log |
| Years of listenings | The mixes take longer each month | One line per song from the database, and single rows of 30 days only |
| Few similar songs for the chosen artist or song | The mix is missing all day by bad luck | Others are tried, one at a time, until one reaches 10 |
| The genre list and the library write it differently, such as "Drum and Bass" | Silent: that genre never gives a mix | Accepted: capitals, spaces and hyphens are what the spec asks for |
| Two centuries share a name: 1920s and 2020s are both "20s mix" | A misleading card | Accepted: the songs are of one decade, and `002` wants "90s" |
| A mix whose songs are all of one album | Shuffle is enabled in Now playing | It is so today for any such queue (`NowPlaying.canShuffle`). Accepted |
| Ids saved for the mixes point at others after a wiped library | Another music under the same name, until closed | A wipe comes with an upgrade, and the saved state seldom survives one. Same as `019` |
| The phone's clock goes back | The mixes would last more than 12 hours | A date in the future counts as due |
| Reading or saving what was heard fails | The app would close with the music | `saving` and the log. The four mixes that need it are not made, Never played included: it would lie |
| An older APK installed over this one | It closes on opening | Never go back; `CLAUDE.md` says it |
| A mix is no longer there while its screen is open (REQ-17) | A screen with no songs | `Found` goes back to Home |
| SD card out, folder removed, rotation, call | — | Filtered when shown and again by `playQueue`; the saved state survives rotation; a call pauses, and paused time is not counted |

## Tests

No fixture is loaded: the feature reads no tag.

- `ListeningTest.kt`: defends against songs counted that were skipped, or heard and not counted. With a made-up clock:
  - just under half does not count and just over does, once;
  - a pause adds nothing, and neither does a seek past the half;
  - a song that sounds twice counts twice, also without a change of song, and so does the same song put again;
  - a change credits the time to the song that leaves;
  - with no known length it counts only on reaching its end;
  - `Listens`, over a DAO that fails, reports it and throws nothing.
- `MixesTest.kt`: defends against a mix that plays the wrong music, which nobody would notice:
  - for the eight: their rule, at most 50, none with 9 and one with 10, no song twice, none unavailable;
  - genre: one off the list is never picked, "Hip Hop" and "hip-hop" can be, and any place among a song's genres counts;
  - decade: 1989 and 1990 apart, and no song without a year;
  - Together: "Unknown artist" and "Various artists" are not a second artist;
  - Never played: at most 5 of an album, and none of an album with one song heard;
  - Not heard in a while: 90 days and a moment less, once and twice; On repeat: 30 days and a moment more, twice and three
    times, and its order;
  - Because you played: opens with its song; one of the last 12 hours when there is any, one of the last 30 different
    ones otherwise; another when the first has too few similar;
  - the artist: the same all day, another the next, never one with 4 songs; kept, with no mix, when their songs are out of
    reach; replaced when they are no longer in the library;
  - renewal: nothing changes before 12 hours, everything after, only the artist past midnight, and nothing while Home stays;
  - with no listenings to read, the four mixes that need them are missing and the rest are there.

Not tested on the JVM, for needing Android: the migration, the queries, the calls from the service, the saved state and the screen of a mix (REQ-17).
They are in the pass on the phone. The limit of 30 days is applied by the pure rule; the query only spares reading more.

## Verification

```bash
bin/test
bin/lint
bin/build
bin/install
bin/logcat
```

`bin/test` covers AC-12, AC-13 and AC-14; with `bin/lint`, `bin/build`, the `grep` and the merged manifest, AC-15.

On the phone, having noted the favorites, the playlists, the last queue and the first songs of History:

1. Install over the current version. The four are as before, and nothing is scanned again (AC-10).
2. Open Home before playing anything: it shows and scrolls at once and the row arrives. Because you played, Not heard in a
   while and On repeat are missing; Never played is there (AC-3, AC-11). Read in the log how long the mixes took.
3. Play the genre mix from its sheet: the queue holds 10 to 50 songs of that genre, none twice. Go back: the same
   cards; the same after turning the phone and visiting another app. Skip to the last song: playback stops there
   (AC-1, AC-8).
4. Open the decade mix and look at the years in Information (AC-5). Use the three options of its sheet (AC-7).
5. Play a song past its half, skip another after 20 seconds, seek a third to its end, and let two crossfade with the phone
   locked and the app closed: the log has the first and the two of the crossfade, and not the others (REQ-9, NFR-5).
6. Close the app from recents, force-stop it and open it: Because you played names one of those songs and opens with it
   (AC-2).
7. With a mix playing, close from recents and open: other mixes, the same artist of the day with half its songs theirs, and
   the same queue sounding (AC-9). The next day, another artist.
8. With songs of the SD card in a mix, eject it: they leave the mix, and it plays with no notice. Put it back: they return
   (AC-4, NFR-3).
9. Remove the folders from Blaster and open Home: no row, no crash. Add them again (AC-6). This deletes no file.
10. With music playing, tap a mix: its songs show and the music goes on. Tap a song: the mix plays from it. Go back: the same cards (AC-16).
    With the mix open, eject the card its songs are on: they leave the list, or the screen closes with fewer than 10 left (NFR-3).

On repeat needs 10 songs heard three times each, and comes with normal use. Not heard in a while cannot be seen before 90
days; until then its test stands for it. Both go to `docs/pending.md`.
