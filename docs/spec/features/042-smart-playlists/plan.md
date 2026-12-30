---
title: Smart Playlists — Implementation Plan
spec_version: 0.3.0
last_updated: 2026-12-29
status: Approved
---

# PLAN: Smart Playlists (`plan.md`)

## Approach

A smart playlist is saved as its rules, never as its songs. The songs are worked out from what Blaster already has in memory, each time they are looked at.

1. **The rules.** `SmartRules.kt`, pure Kotlin, holds what a rule is, whether a song meets it, the orders, the limit and the four examples. Everything it needs comes in one value, `SmartFacts`: the library, the
   paths of Favorites, what was heard by path, the time and the number that decides the random order. The same function serves the saved ones and the one being edited, so the count and the playlist cannot disagree.
2. **What is saved.** Two tables of their own in `PlaylistDatabase`, and `SmartPlaylists.kt`, held by `BlasterApplication` as `Playlists` is. It has the saved rules, always in memory, and their songs, worked out
   only while a screen looks at them.
3. **The screens.** The rules screen and its sheets are new. The playlist itself is `PlaylistScreen`, which gains the icon and the box with the rules and loses, for this kind, the handles.
4. **The copies.** The JSON copy gains a field, and the backup keeps two more tables.
5. **Home.** A third table counts the uses of any playlist. `HomePlaylists.kt` holds the rules of the section, pure Kotlin, and the count; the section itself is one more `HomeSection`, so its switch, its handle and its place are those that exist.

**Reused**:

- `PlaylistScreen`, `CollectionHeader`, `rememberPlaylistOptions`, `DeleteDialog`, `NameDialog`, `OptionsSheet`, `Option`, `ListRow`, `EmptyText`, `PlaylistCover`, `firstCovers`, `SavePictures`.
- `Library.tracks`, already in order of name; `songsIn` for the date added; `queryOf` and `matching` for the field to search; `albumAndSongCounts` stays as it is.
- `Listens` and the query `ListenDao.songs()`, which already gives the times and the last time of each path.
- `checkName`, `sameName`, `freeName`, `sortedByName`, `saving()` and the notices.
- `sharePlaylist` for the `.m3u8`; `copyText`, `readCopy` and `CopyImport` for the JSON.
- `playAll` and `shuffleAll` with `QueueKind.Playlist`. The queue is a copy of the songs, which is all REQ-9 asks.
- `HomeSections`, which already puts a section it did not know on and last; `CoverEntry` and the row of the mixes for the cards.
- The way Home keeps its random albums: a value saved with the screen's state, not in the database.

**Rejected**:

- *A column "smart" in the `playlist` table.* Every place that reads that table (Add to playlist, the imports, the copy, the covers) would have to remember to leave them out, and one that forgot would let a song be added by hand.
- *Rules turned into SQL.* The library and what was heard are in two databases, and the first may be wiped. With 5,941 songs in memory a filter takes milliseconds.
- *Saving the songs found.* They would be old by the next day.
- *Counting uses from what was heard.* A song heard does not say which playlist it came from.
- *Working them out all the time.* Nobody looks at them while music plays with the phone locked.

## New Concepts

- **`AnnotatedString`**: one text with parts in another colour, for "is not" in red. Like `<span>`s inside a `<p>`.
- **`SingleChoiceSegmentedButtonRow`** (Material 3): options side by side of which one is chosen. A group of `<input type="radio">` drawn as joined buttons.
- **`FilterChip`** (Material 3): the usual values to tap. A toggle `<button aria-pressed>`.
- **A `flow` that emits the time every minute**: a `setInterval` that exists only while someone is subscribed.
- **`BackHandler(enabled = …)`**: catches Back only when there are changes. `useBlocker` of React Router. The app already uses `BackHandler`, never with a condition.

`combine`, `StateFlow`, `WhileSubscribed`, `@Relation`, `AutoMigration` and `rememberSaveable` are already in use.

## Files

In `app/src/main/java/com/dientuki/blaster/` unless a path is given.

| File | New / Modified | What changes |
| :-- | :-- | :-- |
| `SmartRules.kt` | New | Pure Kotlin: the rule, `SmartFacts`, which songs meet the rules, the orders, the limit, the examples and when two sets of rules are the same |
| `SmartPlaylists.kt` | New | The rows to rules and back, the saved ones, their songs while they are looked at, and the actions: save, rename, delete |
| `HomePlaylists.kt` | New | What a playlist is to the count (its kind and id), the order, the minimum and the limit, pure Kotlin; the class that counts; and the row of Home |
| `SmartRulesScreen.kt` | New | `002`, REQ-82: the screen, its count, the songs that meet the rules and the dialog to discard |
| `SmartRuleSheets.kt` | New | The sheets: what to ask, names, numbers, favorite, order and limit; and "New", that of "+" |
| `SmartWords.kt` | New | A rule in words, with its red part, for the cards and for the box of the playlist |
| `PlaylistDatabase.kt` | Modified | Three entities, `SmartDao`, `PlaylistUseDao`, version 8 and its `AutoMigration` |
| `app/schemas/com.dientuki.blaster.PlaylistDatabase/8.json` | New | Exported by Room |
| `Listening.kt` | Modified | `Listens.songs()`: times and last time alone, or `null` if they cannot be read |
| `Library.kt`, `LibraryBuilder.kt` | Modified | `Song.found`: false when a scan no longer saw the file |
| `HomeSections.kt` | Modified | The section `Playlists`, and the text some section has under its name |
| `BlasterApplication.kt` | Modified | `smartPlaylists`, `playlistUses`, two notices, and what the imports now take |
| `Navigation.kt` | Modified | The routes `SmartPlaylist` and `SmartRules`, and `Places.replaced` |
| `BlasterApp.kt` | Modified | The two routes, the number of the random order, the texts of the notices, the order of Home's playlists, and the count on playing one |
| `PlaylistsScreen.kt` | Modified | Both kinds in one list, their icons, and the sheet of "+" |
| `PlaylistScreen.kt` | Modified | The icon beside the count, the box with the rules, Delete apart from the actions by hand; `SmartPlaylistScreen` |
| `CollectionOptions.kt` | Modified | `ChosenPlaylist` says its kind; Edit rules; Export and Delete optional; New smart playlist in the options of an artist and of a genre |
| `LibraryScreen.kt` | Modified | Passes on what that last option does; `CoverEntry` takes the heart and the icon before the second line |
| `Components.kt`, `SongOptions.kt` | Modified | `TwoLines`, `ListRow` and `OptionsSheet` take an icon before the second line |
| `AddToPlaylist.kt` | Modified | The name is checked against both kinds; `RenamePlaylistDialog` takes a name, not a `Playlist` |
| `HomeScreen.kt` | Modified | The section, its options and its dialog to rename; the covers of the smart ones count as used |
| `ExportCopy.kt`, `ExportShare.kt`, `ImportFile.kt`, `ImportCopy.kt` | Modified | The smart playlists in the JSON copy |
| `PlaylistImport.kt` | Modified | A name held by a smart playlist |
| `SettingsPages.kt` | Modified | Backup counts them, and Export is possible with them alone; Home screen shows the text under Playlists |
| `BackupCopy.kt` | Modified | The two tables are kept |
| `app/src/main/res/drawable/ic_smart.xml`, `ic_hand.xml`, `ic_genre.xml`, `ic_calendar.xml`, `ic_clock.xml`, `ic_times.xml`, `ic_minus.xml` | New | The icons of the mockup that do not exist yet, from `docs/mockup/smart-playlists.js` |
| `app/src/main/res/values/strings.xml`, `values-es/strings.xml` | Modified | The strings of the spec |
| `app/src/test/java/com/dientuki/blaster/SmartRulesTest.kt`, `SmartPlaylistsTest.kt`, `HomePlaylistsTest.kt` | New | See Tests |
| `PlaylistMigrationTest.kt`, `BackupCopyTest.kt`, `ExportCopyTest.kt`, `ImportFileTest.kt`, `ImportCopyTest.kt`, `PlaylistImportTest.kt`, `PlacesTest.kt`, `LibraryBuilderTest.kt`, `HomeSectionsTest.kt` | Modified | See Tests |
| `CLAUDE.md`, `docs/pending.md`, `docs/roadmap.md` | Modified | The new files, the state and what is left to check |

## Steps

1. `Song.found`, and `SmartRules.kt`, with their tests. **`bin/test`** (REQ-2 to REQ-6, REQ-13, REQ-17; AC-9, AC-10)
2. The three tables, their DAOs, version 8, its test data, and the two tables of the rules in `BackupCopy.kt`. **`bin/test`** (REQ-14, NFR-2, NFR-5, NFR-6; AC-9)
3. `SmartPlaylists.kt`, `Listens.songs()`, the container and the notices, with their tests. **`bin/test`** (REQ-1, REQ-8, NFR-4; AC-8)
4. The JSON copy, there and back, and the name held by a smart playlist in both imports. **`bin/test`** (REQ-15, REQ-16)
5. The strings, the icons, `SmartWords.kt`, the icon before the second line, and the playlist's own screen with its route. **`bin/build`**
6. Playlists: one list, the options, the sheet of "+", and the names checked against both kinds; Home's covers; Backup's count. **`bin/build`, `bin/test`** (REQ-10, REQ-11)
7. The rules screen, with its sheets, its count, its dialog, `Places.replaced`, and the ways in: "+", the examples, Edit rules, the box, an artist and a genre. **`bin/build`, `bin/test`, phone** (REQ-7; AC-1, AC-3, AC-12, AC-13)
8. `HomePlaylists.kt` with its tests, and the count from every place that plays a playlist. **`bin/test`** (REQ-19 to REQ-22, REQ-27, NFR-8, NFR-9; AC-23, AC-24)
9. The section on Home with its options, and its row in Settings. **`bin/build`, `bin/test`, phone** (REQ-18, REQ-23 to REQ-26, NFR-7; AC-15 to AC-22)
10. The whole pass on the phone, and `bin/lint`. **Phone** (AC-2, AC-4 to AC-7, AC-11, AC-14, NFR-1, NFR-3)
11. `CLAUDE.md`, `docs/pending.md` and `docs/roadmap.md`.

Details that a step must not get wrong:

**Rules (step 1)**

- "The last N days" are N times 24 hours back from now, as in the mixes, not calendar days. Exactly N days ago is still in. A date after now, which a changed clock leaves, is in too.
- The year is that of the song's album (`Library.album`), as in the Decade mix. A song whose album has no year meets none of the three comparisons.
- A song with no genres meets "is none of" and never "is any of". Names are compared as written, minding capitals: "Metal" and "metal" are two genres in Library too.
- "Unknown artist" is the same artist in both languages (`030`): any name of `unknownArtists` in a rule stands for all of them.
- A song whose file a scan no longer found (`Song.found` false) meets nothing: Library keeps it greyed, and AC-5 wants it out. A song of a folder out of reach still has `found` true, so it is in and greyed (REQ-12).
- Never heard is 0 times and no last time: it meets "fewer than 1", "never" and "not in the last N days"; it does not meet "more than 0" nor "in the last N days".
- Every order falls back on the name. "Most heard first" is by times and then by the last time, newest first. "Longest unheard first" starts with those never heard.
- Random is an order by a number made from the path and the number of this opening, mixed well, and not a `shuffled()`: a song that comes in or goes out must not move the others. The limit is taken after ordering.
- Rules, order and limit are compared as sets: two playlists with the same rules in another order are the same.
- `needsHeard` is true with a rule on times or last heard, or with one of the two orders by them.
- With no rules, nothing is found.

**Tables (step 2)**

- What a rule asks, how it compares and the order are enums saved by name.
- A rule with several genres is several rows with the same `place`, one for each name. No separator is needed, so no name can break it.
- The version is the one that follows whatever `PlaylistDatabase` has then: 8, unless `043` arrives first.

**Saved ones (step 3)**

- A rename or a delete that fails says `playlist_save_failed`, as today; saving the rules, `smart_save_failed`.
- Saving is one transaction: the name is checked against both tables, the row is written and the rules replace the earlier ones. Editing one that is no longer there fails and is told.
- The saved rules are read from the start of the process, as the playlists are, because the checks of a name need them. Their songs use `WhileSubscribed()`: with no screen looking there is no library held, no query and no minute.
- What was heard and could not be read is `null`, never an empty list. A smart playlist that `needsHeard` then has no songs worked out (`null`): its row has no count, its options to play and export are dimmed, and its screen says `smart_heard_failed`. The notice
  goes out once per failure, and only if a saved one or the one being edited needs it. Coming back to the screen reads again.
- The number of the random order is a `rememberSaveable` in `BlasterApp`, beside `randomRow`, and is handed to `SmartPlaylists`. Pulling down in Home does not change it.
- The log says how many playlists, how many songs and the milliseconds, never a name.

**Copies (step 4)**

- The field is `smartPlaylists`, after `playlists`, and is left out with none, so that such a copy is byte for byte what it is today. `format` stays 1. The words of the rules in the file are written out in the code, not taken from the names of the enums.
- A rule with a word that this Blaster does not know leaves its playlist out, counted in the log: without that rule it would find other songs. A field missing or of the wrong type refuses the file, as with a song.
- First the normal playlists are joined and named, then the smart ones. For a smart one, the names tried are its own, then " (2)", " (3)"…: at the first that a smart one holds with the same rules, order and limit, nothing is added; at the first free one, it is added.
- A normal playlist of the copy whose name is held by a smart one takes the first of those names that no smart one holds, as today with "Favorites".
- A `.m3u8` with the name of a smart playlist, which is what sharing one and bringing it back gives, takes the next free name with no question: there is nothing to join. The names are read again inside the transaction.

**Screens (steps 5 to 7)**

- The keys of the list in Playlists tell the kind: a normal one and a smart one may have the same id. `SavePictures` needs its covers in the very order of the rows.
- While the songs are not worked out yet, a smart row shows its name and icon with no count, and never "0 songs".
- "Smart playlist" and "Made by hand" are what the icons say aloud.
- The routes carry a text: `SmartPlaylist` its id; `SmartRules` one of `new`, `edit:7`, `genre:Metal`, `artist:…`, `example:…`. Only the first `:` separates. From Library, the rules open in Playlists, as the question of an import does.
- The rules being edited and those it opened with are both `rememberSaveable`. Turning the phone, another section and a process ended in the background keep them; going to another section is not closing, and asks nothing.
- Save changes the rules screen for the playlist's: `Places.replaced` puts it in the place of that screen, found by its number, or only drops the screen if the playlist is right under it. Back never returns to the rules.
- From an artist or a genre the name starts as theirs, as in the mockup. If it is taken, the field says so.
- A new rule starts as in the mockup: year after 2000, added in the last 30 days, heard more than 5 times, last heard not in the last 90 days, Favorite Yes. Days go from 1 and times from 0. The usual values are those of the mockup.
- The names ticked before come first and do not move while ticking. One that is no longer in the library is listed too, with 0 songs, or it could not be unticked.
- The count is worked out off the main thread, and a newer change cancels the one before it.
- Only the words before the name are red: the text of the string is split at its `%s`.
- Spanish plurals need their `many` form, or lint fails.

**Home (steps 8 and 9)**

- One use is counted where the queue is handed to the player (`playAll` and `shuffleAll` of `BlasterApp`), only when there was something to play. The playlist is told by its kind and its id, since one made by hand and a smart one may have the same id.
  Favorites is a kind by itself.
- Counting is launched apart from playing: it neither delays the music nor can stop it (NFR-8, NFR-9).
- Deleting a playlist deletes its count in the same transaction.
- What is kept while Home is in sight is the order of all of them, not the ten that show: one that goes away leaves its place to the next. It is a `rememberSaveable` in `BlasterApp`, worked out again on entering Home and on refreshing, as the mixes are; turning the
  phone is not entering.
- The minimum of 3 is of those with songs, before the limit of 10. A song out of reach counts as a song. A smart one whose songs could not be worked out (`null`) is shown and counted, with no song count.
- Until the count, both kinds and Favorites are read, the section is not there and the others are: none waits for it. The songs of the smart ones are worked out for Home only with the section on.
- A count that cannot be read is taken as no uses at all, so they go by name.
- The section is added at the end of the enum. A saved choice that lacks it puts it on and last by itself (`023`, NFR-3).
- The screen of a playlist opened from Home stays in Home. Edit rules opens in Playlists, as from everywhere.

## Skills

The feature adds no dependency. `jetpack-compose-performance`, already vendored, is read before steps 6, 7 and 9.

## Surface Freeze

- **WorkManager or an alarm** to refresh the songs: nobody sees them until a screen opens.
- **An index on `listen`**: only if the times in the log ask for it, and then in this same version.
- **A playlist in the widget, a smart one in the mixes or as a radio, or Playlists itself in order of use**: no requirement.
- **The count in the backup or in the JSON copy**: it tells what was heard (NFR-6).
- **"Any of the rules", groups of rules, or more things to ask**: the user left them out.
- **"Turn into a normal playlist"**: exporting and importing its `.m3u8` gives it.
- **Strings**: only those of the spec.

## Data Model

`PlaylistDatabase` goes from version 7 to 8, with an `AutoMigration` that adds three empty tables. No existing row changes.

| Table | Columns |
| :-- | :-- |
| `smart_playlist` | `id`; `name`, unique ignoring case, as in `playlist`; `sort`; `size`, 0 for no limit |
| `smart_rule` | `playlistId`, deleted with its playlist; `place` of the rule; `turn` of the value in it; `thing`; `comparison`; `value`: a name, a number in digits, or empty. The first three are the key |
| `playlist_use` | `kind` and `playlistId`, the key together; `times`; `latest` |

A name is unique inside each table by its index, and between both by the check in the transaction. `PlaylistMigrationTest` gets version 8 and its rows. `LibraryDatabase` does not change.

## Risks

| Risk | How it fails | Mitigation |
| :-- | :-- | :-- |
| What was heard fails to be read and passes for "never heard" | Silent: every song in "Not heard in a while" | `null` apart from empty, with a test of a source that throws |
| The two tables missing from what the backup keeps | Silent: a new phone with no smart playlists | `BackupCopyTest` opens the restored copy and finds one with its rules |
| A comparison wrong by one at its limit | Silent: a song too many or too few | A test just inside and just outside each limit |
| A file deleted from the card stays in the playlist, greyed | Silent: AC-5 never holds | `Song.found`, with a test beside that of a card that is out |
| Home deletes the saved covers of the smart ones | Silent: they are made again on each visit | They count as used; if some could not be worked out, nothing is deleted that time |
| A copy imported again adds "(3)", "(4)"… | The list fills up | The names are tried in order until the same rules are found; tests that import twice |
| Songs worked out while nobody looks | Silent: battery | `WhileSubscribed()`, and the log shows no line with the app away |
| The count of one kind goes to the other, with the same id | Silent: an order that makes no sense | The kind is in the key, with a test |
| The count goes along in the backup | Silent: what was heard leaves the phone | It is not among the tables kept, and `BackupCopyTest` finds it empty |
| Home works out smart playlists it does not show | Silent: battery | Only with the section on, checked in the log |
| The list changes under the finger | A tap plays another song | The tap carries the song, not its place in the list |
| Process ended, or phone turned, with the rules half made | Changes lost | `rememberSaveable`, checked with `am kill` |

**One limit that stays.** When the library is wiped and scanned from nothing, `019`, REQ-6, dates each song by its file, because it is a first scan. A playlist with a rule or an order by date added may then change. AC-7 holds
for every other rule.

## Tests

- `SmartRulesTest.kt`, on the JVM, defends against a song that comes in or stays out with no error. Every comparison inside and outside its limit; the four genres of `second_disc.opus`, read by our reader; never heard; no genres; no year;
  the unknown artist in both languages; a name that is gone and comes back; a file gone against a card out; a song that leaves "in the last 30 days" because the clock moves; each order with its ties and its limit; random equal with the same number, different with
  another, and still in order when a song leaves; the four examples.
- `SmartPlaylistsTest.kt`, on Robolectric, defends against rules saved by half and against a failure that passes for "never heard". A trigger that refuses a rule: nothing is saved, the earlier rules stay and the caller is told (AC-8); a name held by either kind;
  what was heard that throws; Favorites and a listen that change the songs; the random order that holds until another opening.
- `HomePlaylistsTest.kt`, on Robolectric for the count, defends against an order that is wrong with no error. The order and its ties; those never used; the limit of 10; the minimum of 3 with and without empty ones; the same id in both kinds; a deleted one; one that
  goes away while Home is in sight; a count that cannot be read, and one that cannot be saved. `HomeSectionsTest.kt`: a choice saved before this section.
- `PlaylistMigrationTest.kt`: version 8, with a rule of several awkward names. `BackupCopyTest.kt`: both tables in the restored copy.
- `ExportCopyTest.kt`, `ImportFileTest.kt`, `ImportCopyTest.kt`: there and back with every rule; a copy with none, unchanged; an unknown word; a damaged rule; the names and importing twice.
- `PlaylistImportTest.kt`: a `.m3u8` called as a smart playlist. `PlacesTest.kt`: the rules screen replaced. `LibraryBuilderTest.kt`: `found`.
- `TranslationTest.kt` already covers the new strings.

The screens get no test: what fails there is seen. No tag is read that was not read before, so no new fixture is owed (Article IX).

## Verification

```bash
bin/test
bin/lint
bin/build
bin/install
```

Then the Check of Article II, and the merged manifest equal to that of `master` (the Android surface is empty).

On the phone, on Soundwave, with test songs in `music dev`:

1. Songs with "Metal; Live", "Metal" and "Punk": a playlist of Metal and none of Live holds the second alone, and the count said 1 before saving (AC-1).
2. The brain, the hand, and nothing on Favorites, in the list, the sheet and the screen. The eight options. Add to playlist does not list it. TalkBack's words through the accessibility tree (AC-3).
3. "Never" with three songs: play it past the half of the first. It leaves the list, the queue keeps the three and the music goes on (AC-2).
4. Add a song that meets the rules and scan (AC-4). Take out every song of the genre and scan: no song meets the rules, and the box still says them. Put them back and scan (AC-5).
5. Export, and read the text with `run-as` in `cache/export/playlists/`: same songs, same order. Import it back: a normal playlist, "… (2)" (AC-6, REQ-15).
6. With Soundwave stopped, delete its `library` database with `run-as`, never `playlists`; open and let it scan from nothing: the same songs, with rules on genre, times and Favorites (AC-7).
7. Export a copy, delete the playlist, import, and import again (AC-11). Export with no favorites and only a smart playlist.
8. The rules: close with no change, with a change by the button and by Back; Keep editing and Discard. Turn the phone, go to another section and come back, and `am kill` in between (AC-12).
9. From an artist, from a genre and from each example (AC-13).
10. Random: the same after turning the phone and after leaving and coming back; another after closing Soundwave from the recent apps.
11. With the whole library read by Soundwave and 20 smart playlists: the milliseconds in `bin/logcat`, under 300 for a count, and no jank opening Playlists. For five years of what was heard, about 100,000 made-up rows in Soundwave's own database, after keeping a
    copy of it to put back (NFR-1).
12. With music playing, edit rules and open Playlists: no underrun in the log (NFR-3).
13. Light and dark beside the mockup, landscape, and the phone's language in both.
14. Home: Favorites and two playlists show the section; delete one and it goes (AC-15). Play A once and B twice, with Shuffle and by tapping a song; enter Home again (AC-16). Open, Play next and Add to queue change nothing (AC-17). Play from the options on Home: nothing
    moves until it is entered again or refreshed (AC-18). Open one and go back (AC-19). The options of the three kinds (AC-20).
15. Settings, Home screen: Playlists off, to the top, and on; with fewer than 3 playlists too (AC-21).
16. Install the version of `master` with one section off and another order, and this one over it (AC-22). This goes first, on the emulator: on Soundwave an older version cannot open the newer database.
17. Take out of `music dev` every file put there.

`bin/test` covers AC-8, AC-9 and AC-10, and the four commands AC-14. The card taken out (REQ-12), Android's backup on another phone (REQ-14, on the emulator) and, by ear, that no music cuts go to `docs/pending.md` if they are not
checked: the card is never unmounted from here (Article XV).
