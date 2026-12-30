---
title: Queue Editing — Implementation Plan
spec_version: 0.1.0
last_updated: 2026-12-30
status: Approved
---

# PLAN: Queue Editing (`plan.md`)

## Approach

Everything that changes the queue happens in the service, beside the player, as with `034`; the screens ask and draw `app.nowPlaying`.

**A new class, `QueueEditor`, holds the three edits**: take out, clear and undo. The service makes one, shared by the two players of the crossfade as `QueueEnd` is, and publishes it in
`app.queueEditor` while it lives, as `app.crossfading`. It holds two things: the last change, which can be undone, and the songs that must not come back.
Sending the edits through the `MediaController`, as moving a song does, was the alternative: `removeMediaItem` exists, but undoing has to put a song back in two orders, with the radio and the choice of the menu, and no order of
Media3 says that. Service and screens are one process.

**Taking out** is `removeMediaItem` on the ExoPlayer of the active deck, not on `QueuePlayer`, whose `removeMediaItems` takes back all that "When the queue ends" brought. ExoPlayer keeps the shuffle order of the rest by itself, and `Crossfader` already
forgets the next song it had loaded when the queue changes. The screen sends the place and the song's id: if another song is there by then, nothing is taken out.

**The songs that must not come back** are a set of paths, `takenOut`. A song enters it when it leaves a radio, or when the choice had brought it. `radioGroup` and `QueueEnd.bring` leave them out. It empties when another queue is loaded and is saved
with the last queue.

**Clearing** takes back what was brought, removes what follows, and sets the choice to Stop, which also ends a radio with `stopRadio`. With shuffle on, what follows is scattered among what was heard, and removing it piece by piece from a queue of 5,941 songs would freeze the app: instead,
everything but the current song is removed, what was heard is added back in two goes, before and after it, and the order is set.

**Undoing a clear** uses the loading in parts of `034`: everything but the current song goes, and a `QueueRest` with all that was before and after it brings it back, 1,000 songs at a time, with the order it had set at the end, then the mark of the radio and the choice. A queue that fits
in one part comes back at once. Undoing one song inserts it at its place and turn, or after the current one if that has passed.

**The offer to undo** lasts 8 seconds, counted by the editor, so that it survives turning the phone. Any other change by the user withdraws it: adding, moving, shuffling, another radio or another queue. What a radio adds by itself does not, so `addGroup` uses `QueuePlayer.bring`.

**The name** is a `QueueName`, written as text like `RadioOrigin` (`own:Iron Tide`, `radio:Pier 3`, `favorites`, `tracks`, `history`, `mix:Genre:Metal`). It travels in the `subtitle` of the `playlistMetadata` that already marks an album, a playlist and a radio. That is what `Crossfader` copies, and Android shows only its
`title` to other apps. `stopRadio` takes away the mark and leaves the name. The words of Blaster in it are put when it is drawn, in the phone's language; the names of the music are those it had when it started (REQ-10).

**What is left** is pure Kotlin, `QueueLeft.kt`, from the songs, the position and the choice. The screen counts again each second while it is seen; the length of what follows is added up only when the queue changes.

**Saving** is `Playlists.send` with no playlist chosen and a new name: it is one transaction already, and `withAdded` already leaves each song once, at its first place. Only its notice changes.

**Reused**: `QueueRest`, `orderWith`, `playOrder` and `DefaultShuffleOrder`; `Library.albumOfLast`; `NewPlaylistDialog`, `Option` and `OptionsSheet`; `TitleBar`; `SwipeToDismissBox`, as in the mini player; `Reorder`; `titleOf` of the mixes; `LastQueue`; the bench of `026`.

### Details that are easy to get wrong

- **The snackbar with a button never goes away by itself**: in Material 3 its duration is then `Indefinite`. That is wanted here, since the editor counts: `collectLatest` over `offer` closes it when the offer is gone, and replaces it when another song is taken out. It must not go through `app.notices`, whose queue
  would show the second only after the first.
- **A song undone comes back invisible**: `rememberSwipeToDismissBoxState` saves that its row was swiped away, and `LazyColumn` gives it back to a row with the same key. The state must be a plain `remember`, or be put back to `Settled` on entering, as the mini player does.
- **The keys of the rows** have the place in the player today, which changes for all those below a song taken out: they would be drawn anew instead of closing the gap. The key becomes the song's id and which time it appears.
- **Brought songs** are counted by `QueueEnd`: taking one out lowers the count, undoing raises it. Otherwise one of the user's songs would be taken for brought, and lost with the last queue.
- **A radio with few songs left**: a group being worked out is thrown away if the queue changed meanwhile. After each edit the service calls `goOnWithRadio` again; otherwise the radio could stop.
- **While a long queue loads**, parts added at the start move the place of a song taken out: `addPart` tells the editor. Clearing drops the rest, and undoing brings that back too. `NowPlaying` says how many songs are missing and how long they last, so that the total has them from the start (NFR-3): those after the part, and with shuffle on
  also those before it.
- **∞ comes from the choice, not from `NowPlaying.repeats`**: the sleep timer turns the repeat off (`041`), and REQ-8 says it must not change what is shown. It is a radio, or Repeat or Random album chosen.
- **"Continue with the album"** ends, so it has a time: the length of the album that will come counts in the time, but not in the total, until the album is in the queue. `NowPlaying` says when it was brought, so that it does not count twice.
- **With Repeat, on the last song**, "Up next" lists the queue from its start. Clearing then only sets Stop, and the songs already heard stay.
- **Undo after the last song ended**: ExoPlayer stays at the end, with the songs back in the queue; play or next goes on.

## New Concepts

| Piece | What it is | In TypeScript/React |
| :-- | :-- | :-- |
| `SnackbarHostState.showSnackbar(actionLabel = …)` | A notice with a button; it waits and returns whether it was tapped | `const result = await toast.show({ action: "Undo" })` |
| `CustomAccessibilityAction` | An action TalkBack offers in its menu for a row, for those who cannot swipe | An `aria` action with a keyboard shortcut; there is no exact one |
| `positionalThreshold` of `SwipeToDismissBox` | How far a row must go to be let go | The limit one writes in `onTouchEnd` |
| `DateFormat.getTimeFormat(context)` | Writes a time as the phone does, in 12 or 24 hours | `toLocaleTimeString()` |
| Function type with a name (`typealias PlayQueue = (List<Song>, Song, QueueName) -> Unit`) | A name for the type of a function passed to many screens. `typealias` is used already, for a list | `type PlayQueue = (songs: Song[], from: Song, name: QueueName) => void` |

## Files

Kotlin files are in `app/src/main/java/com/dientuki/blaster/`, tests in `app/src/test/java/com/dientuki/blaster/`.

| File | New / Modified | What changes |
| :-- | :-- | :-- |
| `QueueEditor.kt` | New | `QueueEditor`: take out, clear, undo, the offer, `takenOut`, and all the songs of the queue to save |
| `QueueName.kt` | New | `QueueName`, its text and its reading, pure Kotlin; and the function that writes it in the phone's language |
| `QueueLeft.kt` | New | Songs and length left, the time it ends, or that it does not, pure Kotlin |
| `QueuePlayer.kt` | Modified | Withdraws the offer on each change by the user; the rest and the exact order of a clear undone; tells the editor of a new queue and of parts added at the start; brings back the name |
| `QueueParts.kt` | Modified | `QueueRest` says which songs are missing, and may carry the order to set at the end |
| `QueueEnd.kt` | Modified | Leaves out `takenOut`; the count of brought songs when one is taken out or put back; names the radio it starts |
| `Radio.kt` | Modified | `radioGroup` gets the paths to leave out |
| `PlaybackService.kt` | Modified | Makes and publishes the editor; saves name and `takenOut`; `NowPlaying` with the name, what is missing and whether the album was brought; `addGroup` with `takenOut` and `bring` |
| `NowPlaying.kt` | Modified | Those three fields |
| `MediaConnection.kt` | Modified | The name in the marks; `playQueue`, `playRadio`, `turnIntoRadio` and `markRadio` take it; `stopRadio` leaves it |
| `BlasterApplication.kt` | Modified | `queueEditor` |
| `PlaylistDatabase.kt`, `app/schemas/com.dientuki.blaster.PlaylistDatabase/N.json` | Modified / New | The column, the table and the next version |
| `LastQueue.kt` | Modified | `SavedQueue` and `RestoredQueue` carry the name and `takenOut`; the name of an album or a radio saved before this |
| `Playlists.kt`, `AddToPlaylist.kt` | Modified | Saving the queue, with its own notice; `NewPlaylistDialog` takes a title |
| `MixCards.kt` | Modified | `MixCard` carries its name; `titleOf` serves both |
| `BlasterApp.kt` | Modified | Every start of a queue with its name; the notice with Undo |
| `LibraryScreen.kt`, `HomeScreen.kt`, `HistoryScreen.kt`, `PlaylistsScreen.kt`, `PlaylistScreen.kt`, `FavoritesScreen.kt`, `CollectionOptions.kt` | Modified | They say what the queue is made from |
| `QueueScreen.kt` | Modified | The line under the title, the button, the swipe, the keys and the action of TalkBack |
| `QueueOptions.kt` | New | The sheet of `002`, REQ-85, and its dialog |
| `Components.kt`, `SongOptions.kt` | Modified | `TitleBar` with an optional line under the title; `OptionsSheet` without a cover |
| `res/values/strings.xml`, `res/values-es/strings.xml`, `res/drawable/ic_queue_save.xml`, `ic_queue_clear.xml` | Modified / New | The texts of the spec; the icons of the mockup |
| `QueueLeftTest.kt`, `QueueNameTest.kt`, `PlaybackEditTest.kt` | New | See Tests |
| `PlaybackBench.kt`, `PlaylistMigrationTest.kt`, `LastQueueTest.kt`, `RadioTest.kt`, `QueuePartsTest.kt` | Modified | See Tests |
| `docs/spec/features/018-external-controls/spec.md`, `009-radio/spec.md`, `034-queue-controls/spec.md` | Modified | `018`, REQ-3: the name and the songs taken out are remembered; `009`: they do not come back; `034`: taking a song out is in `044` |
| `CLAUDE.md`, `docs/roadmap.md`, `docs/pending.md` | Modified | The new files, the version of the database, the state of `044`, what is left to check |

Spec `002`, `docs/discovery.md` and the mockup were changed with the spec.

## Steps

1. **The database**: the column, the table, the next version, its rows in `PlaylistMigrationTest`; `SavedQueue` and `RestoredQueue`. Run `bin/test` **twice**: the first exports the schema, too late for the test to find it. (`bin/test`)
2. **`QueueName`**, its text and its words, `titleOf` of the mixes shared, with `QueueNameTest`. (`bin/test`)
3. **`QueueLeft`**, with `QueueLeftTest`. (`bin/test`)
4. **The name in the player**: the marks, `playQueue` and the radios, `NowPlaying.name`, saved and brought back, also after `stopRadio` and a crossfade. (`bin/test`)
5. **Every screen says what it plays**: the names passed from Library, an artist, a genre, an album, a mix, History, Recently played, Favorites and a playlist. (`bin/build`, `bin/lint`)
6. **Taking out and undoing one song**: `QueueEditor`, `takenOut` in the radio and in `QueueEnd`, the hooks in `QueuePlayer`; `PlaybackEditTest` begins. (`bin/test`)
7. **Clearing and undoing it**, short, shuffled, a radio, with a choice, and while a long queue loads. (`bin/test`)
8. **What is missing while loading** in `NowPlaying`, and whether the album was brought. (`bin/test`)
9. **The texts and the two icons**, in both languages. (`bin/test`, `bin/lint`)
10. **The queue screen**: the line under the title with ∞, the keys, the swipe, the action of TalkBack. (`bin/build`, `bin/lint`)
11. **The notice with Undo**. (`bin/build`, `bin/lint`)
12. **The sheet, Clear queue and Save as playlist**. (`bin/build`, `bin/lint`; the save that fails, `bin/test`)
13. **Phone**: the pass under Verification.
14. Specs `018`, `009` and `034`, `CLAUDE.md`, the roadmap, `docs/pending.md`, and the criteria seen holding.

Step 4 needs 1 and 2; 5 needs 4; 6 needs 1; 7 needs 6; 10 needs 3, 6, 8 and 9; 11 needs 6 and 9; 12 needs 4, 7 and 9.

## Skills

None. The feature adds no dependency, plugin or base image.

## Surface Freeze

- **A `SessionCommand` or `onCustomCommand`**: the editor is in the same process.
- **`Notice` entries for taking out and clearing**: their notice has a button and follows the editor. Saving does use one.
- **A history of changes to undo**: only the last one (REQ-2).
- **A question before clearing**: Undo is there for that.
- **The name of the queue in Now playing, the widget, the lock screens or the system's card**: Out of Scope.
- **A suggested name in the dialog**: the spec asks for none.
- **The options of a song in the queue, or an X on its row**: the user left them out.
- **`fallbackToDestructiveMigration` on `PlaylistDatabase`**: it would delete Favorites and the playlists.
- **Splitting `PlaybackService`** beyond what goes in `QueueEditor`.

## Data Model

`PlaylistDatabase` goes to the version that follows the one it has then, with an `AutoMigration`: 8 from the 7 of today, or 9 if `042` arrives first.

| Table | Change | Rules |
| :-- | :-- | :-- |
| `queue_state` | `name`, text, may be null | The text of `QueueName`. Null in a last queue saved before the upgrade: its name is then worked out from `kind` and `origin` for an album or a radio, and is "Queue" for the rest (NFR-5) |
| `queue_taken_out` | New: `path`, primary key | Rewritten in the same transaction as the last queue. Empty after the upgrade |

No existing row changes. Android's backup already empties every table it does not list (`031`), so neither goes in it. `LibraryDatabase` does not change.

## Risks

| Risk | How it fails | Mitigation |
| :-- | :-- | :-- |
| A song taken out comes back | In a radio, minutes later, with no error | `takenOut` tested in `radioGroup`, in `QueueEnd` and after ending the service |
| The shuffled order changes on taking out or undoing | The queue plays in another order than the one listed | Tests that compare the whole order before and after, with shuffle on and off |
| The wrong song is taken out | The queue changed between the swipe and the order | Place and id must agree; test with the queue moved in between |
| The time shown is wrong, not absent | Nobody notices until the music ends | `QueueLeftTest`: lengths not known, greyed songs, an album to come, more than 24 hours, a queue still loading |
| A radio stops after an edit | The music ends with no error | `goOnWithRadio` after each edit; test taking out with 5 songs left |
| An edit during a crossfade | The song taken out sounds, already loaded in the other player | Test on the simulated player, with the edit before the fade and in the middle of it |
| Clearing or undoing a long shuffled queue stalls the app | The screen freezes for a second or more | Never one removal per song; the undo in parts. Timed on the phone in the log, with the user's library in Soundwave if it is there, or as many songs as there are |
| The swipe takes the gesture of moving, scrolling or Android's back | A song moved is taken out, or the app goes back | The handle takes its own gesture first, and the swipe is off while a row is moved. The back gesture starts at the very edge, where the handle is; tried on the phone |
| The name is lost | The sheet says "Queue" | Tests of the name after `stopRadio`, a crossfade and ending the service |
| `042` built before or at the same time | Both raise the version of the same database, and `042` starts queues too | One goes after the other is merged; the second takes the next version, and a smart playlist passes its name as any playlist |
| The process ends after an edit | The song is back on opening | Each edit changes the queue, and the service saves it then, not on closing |

An SD card taken out, a folder with no access and a call change nothing here: a greyed song can be taken out, and the queue goes on as `007` and `010` say.

## Tests

No tag is read, so no new real file is needed (Article IX). Playback runs on the simulated player of `026`.

- `QueueLeftTest.kt` — defends against a total or an end time that is wrong and looks right. The cases of the risk above, plus the current song's remainder, Repeat on the last song, and ∞ for a radio, Repeat and Random album.
- `QueueNameTest.kt` — defends against a queue that comes back with another name. Every kind to text and back, names with `:` and in Japanese, an unknown text, and the words in both languages.
- `PlaybackEditTest.kt` — defends against an edit that changes what sounds, or the order, with no error. Take out and undo with shuffle on and off; a greyed song; a song that is twice; an id that does not agree; before and in the middle of a crossfade; a brought song; a radio that does not bring it back, also after ending the
  service; clear and undo in a plain queue, shuffled, a radio, with Repeat and with Random album; clear while a queue loads in parts; the offer that ends in 8 seconds or with another change; the name through all of it.
- `LastQueueTest.kt` — the name and the songs taken out kept; the name of an album and of a radio saved before.
- `RadioTest.kt`, `QueuePartsTest.kt` — the paths left out; what is missing, with shuffle on and off.
- `PlaylistMigrationTest.kt` — the new version, with an awkward name and a last queue from before.
- `PlaylistsTest.kt` has no database, so the save that fails goes in `PlaybackEditTest.kt`: with the database closed, the notice shows, there is no new playlist and the queue is the same.

The screens have no tests in this project; they are seen on the phone.

## Verification

```bash
bin/test
bin/lint
bin/build
bin/install
```

On Soundwave, over `adb`, with `bin/logcat` open:

1. An album: swipe the second song under "Up next" to the left. The music goes on, the gap closes, the total goes down, the notice shows; next skips it. Swipe to the right, and slowly to the left without reaching a third: it stays (AC-1). Move a song by its handle, and scroll starting on a row.
2. Take a song out and tap Undo: it is seen, in its place (AC-2). Turn the phone with the notice up.
3. Shuffle the album, take a song out, shuffle off (AC-3).
4. Repeat the queue on an album of ten, Clear queue: the menu says Stop and the music ends with the song. Again, with Undo (AC-4). The album in Library.
5. A radio: clear it, and let the song end. Another: take a song out, force-stop, open, and go on until the log says it added songs (AC-5).
6. Three songs: the time against the phone's clock; pause a minute (AC-6). The 12-hour format changes a setting of the phone, so it is seen on the emulator.
7. A radio, Repeat and Random album: ∞. Tracks shuffled: no time and no ∞, with the whole count from the first moment (AC-7). Clear it and undo, with the time of each in the log.
8. The sheet over an album, a playlist, Favorites, an artist, a genre, a mix, Tracks, History and the radio of a song; edit, force-stop, open (AC-8).
9. A queue moved, with a song twice and two already heard: Save as playlist, and compare (AC-9). The name of an existing playlist (AC-10).
10. Songs put in `music dev`, queued and deleted from there: take a greyed one out (AC-11). Leave `music dev` as it was.
11. The screen, the sheet and the dialog beside the mockup in the theme in use, and in landscape.
12. The previous version installed first with an album's last queue, then this one over it (NFR-5).

AC-12 and AC-13 are the commands above. On the emulator with Android 11: the 12-hour format, Spanish and the other theme. By hand, for `docs/pending.md`: TalkBack, a restart of the phone, and by ear that nothing cuts.
