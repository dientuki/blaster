---
title: Section Memory and Playing in Place — Implementation Plan
spec_version: 0.2.0
last_updated: 2026-12-26
status: Approved
---

# PLAN: Section Memory and Playing in Place (`plan.md`)

## Approach

Today `BackStack` is one list with every screen visited, and a tap on the bar adds the first screen of a section to
its end. Each screen has a number, and `SaveableStateProvider` keeps its tab and scroll under that number while it is
in the list. That second half already does what this feature needs, and stays as it is. Only the list changes.

**One path per section.** `BackStack` becomes `Places`: the current section, one list of screens for each of the
four, and a fifth list, `over`, for Now playing and what is opened from it. The screen in view is the last of `over`
or, with that one empty, the last of the current section. So the highlighted button comes from where the user is, not
from the kind of screen, and `Route` loses its `section`.

| Action | Result |
| :-- | :-- |
| Open a screen | Goes to the end of `over` if there is something there or the screen is Now playing; otherwise, to the end of the current section |
| Tap a section | Nothing, if it is the current one and `over` is empty. Otherwise `over` is emptied and the section becomes current. Home and Settings are cut down to their first screen, and the one tapped gets a new first screen, at its start as today |
| Back | Takes the last of `over`; or the last of the section; or, on a first screen, goes to Home; or, on that of Home, leaves the app |

**`Places` is an immutable value**, with functions that return another one, like a reducer. It is pure Kotlin, so
`bin/test` covers all the rules. `BlasterApp` holds it in one `rememberSaveable`, and one function replaces it: it
compares the old screens with the new ones and drops the saved state of those that are gone.

**Leaving with back on Home sends the app to the background** (`moveTaskToBack`) in place of ending its screen,
which is what Android 12 does by itself. The places then live as long as the screen does: through another app, a
locked phone, a rotation and a process ended by Android, which gives them back. Closing from recents ends it, and they
go. Nothing is written to disk and nothing has to be told apart. It also makes Random and the mixes keep to
019, REQ-9, which renews them only when the app was closed from recents.

**One `MainActivity`.** The notification and the widget open it with an intent unlike the launcher's, and Android then
puts a second `MainActivity` over the first, starting on Home with nothing remembered. Both will use the
launcher's own intent, which brings the app forward as it was. Without this, REQ-4 fails with no error.

**Playing in place** is a removal: `playFrom` and `rememberRadio` stop opening Now playing. Every way of starting
music goes through one of the two.

**Swiping the mini player away** ends the minute early. `miniPlayerVisible`, in `BlasterApplication`, stays the only rule
of when it is seen: a flag, set by the swipe only with playback paused, hides it, and is cleared where the minute
starts again, so it comes back in the same cases as today. The gesture is Material's `SwipeToDismissBox`
around `MiniPlayer`, enabled only while paused; nothing is drawn behind it. Tapping and the buttons stay as they are.

**What is gone** is already handled: `Found` goes back when its screen has nothing to show. With one path per
section, that lands on the screen above, as many times as needed.

**Reused**: `Screen`, its number, `rememberSaveableStateHolder`, `Found`, `BottomBar`, and the scroll and tab states
of each screen, untouched.

**Rejected**: *Navigation Compose or Navigation 3*, a dependency for some sixty lines the app already has;
*the places in `BlasterApplication`*, which outlives a closing from recents while music plays, so it would have to
detect that closing, and loses them when Android ends the process; *`launchMode="singleTop"`*, which also avoids the
second screen but touches the manifest, and the spec has no such row.

## New Concepts

| Concept | What it is | Closest equivalent |
| :-- | :-- | :-- |
| `copy` on a `data class`, used as a reducer | Makes a new value with some fields changed; the old one is untouched | `{ ...state, section }` in a `useReducer` |
| `Map<Section, List<Screen>>` with `+` | `map + (key to value)` gives a new map with that entry replaced | `{ ...paths, [section]: list }` |
| `moveTaskToBack` | Sends the app to the background, alive | Switching tab, against closing it |
| Task and `Intent.makeMainActivity` | A task is the app's entry in recents, with its stack of activities. The intent is the one the launcher uses: with the app open, it only brings the task forward | Focusing the open tab, against `window.open` |
| `SwipeToDismissBox` | Material's container that follows the finger sideways, and either lets its content go or returns it | A swipeable list row, such as `react-swipeable` with its threshold done |

Already in the app: `rememberSaveable` with a saver of its own, `BackHandler`, `SaveableStateHolder`.

## Files

Kotlin files are in `app/src/main/java/com/dientuki/blaster/`.

| File | New / Modified | What changes |
| :-- | :-- | :-- |
| `Navigation.kt` | Modified | `Section` names its first screen; `Route` loses `section`; `Places` and its saver replace `BackStack` |
| `BlasterApp.kt` | Modified | Uses `Places`; back on Home; the bar goes to a section instead of opening a screen; playing and radio stop opening Now playing; Library and the list of playlists wait for their data; `sectionRoute` goes away; the mini player can be swiped away |
| `BlasterApplication.kt` | Modified | The flag that ends the mini player's minute early, within `miniPlayerVisible` |
| `MainActivity.kt` | Modified | The intent that opens the app as the launcher does |
| `PlaybackService.kt`, `PlayerWidget.kt` | Modified | Use that intent |
| `app/src/test/java/com/dientuki/blaster/PlacesTest.kt` | New | See Tests |
| `docs/spec/features/002-navigable-interface/spec.md` | Modified | On closing: tick what was seen holding |
| `CLAUDE.md`, `docs/pending.md` | Modified | The state of the feature, and what is left to check |

No screen file changes: they receive `navigate`, `play` and `onBack` as today. The mockup does not change.

## Steps

1. `Places` in `Navigation.kt`, beside `BackStack`, with `PlacesTest.kt`. **Provable with `bin/test`.**
2. `BlasterApp.kt` over `Places`, with back, the bar and the highlighted button; `BackStack`, `Route.section` and
   `sectionRoute` go away. Provable with `bin/build` and `bin/lint`. **Phone.**
3. `moveTaskToBack` on Home, and the launcher's intent in the notification and the widget. **Phone**: with the app open in
   an album, open it from each; `bin/adb shell dumpsys activity activities` lists one `MainActivity`.
4. Library and the list of playlists are drawn once their data is there, as a playlist and Favorites are today, so a list restored after
   Android ended the process is not measured empty and sent to its start. **Phone.**
5. `playFrom` and `rememberRadio` without Now playing. Provable with `bin/build`. **Phone.**
6. The mini player swiped away: the flag in `BlasterApplication.kt` and the gesture in `BlasterApp.kt`. Provable with
   `bin/build` and `bin/lint`. **Phone.**
7. **Phone**: the pass under Verification.
8. Tick what was seen in specs `029`, `002`, `009`, `016` and `019`; update `CLAUDE.md` and `docs/pending.md`.

Step 2 needs 1; 3 and 4 need 2; 5 and 6 are independent, but touch the same file. Spec `021`, being built, does not
touch `Navigation.kt` or `BlasterApp.kt`, but it does touch `BlasterApplication.kt`: its changes there are kept.

## Skills

None. The feature adds no dependency, plugin or base image.

## Surface Freeze

- **A navigation library**: see Approach.
- **`launchMode` or any other change to the manifest**: the intent is enough. If step 3 shows it is not, stop and amend
  the spec.
- **Saving the places in DataStore or Room**: they must be forgotten when the app is closed.
- **Scrolling to the start, or going to the first screen, when the current section is tapped**: the user decided it does
  nothing.
- **Remembering Home or Settings.**
- **A setting, a notice or an animation** on starting music or changing section.
- **Changing song with the swipe, an undo, or an icon behind the mini player**: the swipe only takes it away.
- **Stopping playback or emptying the queue on the swipe**: it only hides.
- **Keeping a search open**: leaving Library by the bottom bar closes it (`022`, REQ-11). If `022` is already built, the number
  of visits it holds in `BlasterApp.kt` stays, and grows only when a tap on the bar changes the screen in view.

## Data Model

None.

## Risks

| Risk | How it fails | Mitigation |
| :-- | :-- | :-- |
| Two screens share a number | Silent: one opens with the tab and scroll of the other | The next number is above every one in use, in all the paths; test |
| The state of a dropped screen is kept, or that of a kept one dropped | Silent: memory that grows, or a list back at its start | One function compares old and new screens; test of what each action drops |
| A second `MainActivity` over the first | Silent: the app opens on Home and the place seems lost | Step 3, checked with `dumpsys` |
| A list is drawn empty before the library is read, after Android ended the process | Silent: the right screen, at its start | Step 4 |
| The app is updated and Android hands it places saved by the old version | It closes on opening | Reading what is not understood gives the start of the app; test |
| An album and its artist are both gone | Two screens pass in a blink before Artists | Accepted, each lasts one frame; seen in AC-11 |
| A remembered album is tagged again by a scan and changes identity | The place goes up to the artist | It is NFR-1: that album no longer exists |
| Back on Home no longer ends the screen | Random and the mixes stay the same on returning | It is what 019, REQ-9 and 016, REQ-2 ask for |
| Play with the player not connected yet | Nothing happens; before, Now playing opened, empty | Only in the first instants after opening; seen in the pass |
| The mini player comes back still swiped to a side | Silent: an empty strip above the bar | Its swipe starts from its place each time it is shown, also if music starts while it is going; seen in AC-17 |
| Music starts, from headphones or the widget, during the swipe | It goes with music playing | The flag is set only while paused, and the mini player returns to its place |
| The swipe starts at the very edge of the phone | Android takes it as back | Accepted: it is the system's gesture; the swipe works from anywhere else on it |
| SD card out, folder removed, rotation, dark mode, call | — | Greyed music is still found; a removed folder is AC-11; the places survive a rotation and a change of theme; a call changes nothing |

## Tests

No tag is read, so no fixture is owed. A wrong path gives no error, only the wrong screen, so the rules are tested.

- `PlacesTest.kt` — defends against a section that forgets or mixes its place, and against screens that share a number:
  - Library keeps artist and album after going to each of the other sections, and so does Playlists;
  - back from there goes to the artist, Artists and Home, and on Home says there is nothing left;
  - tapping the current section returns the same places, on a first screen and on an inner one;
  - an album opened from Home stays in Home, and Library keeps its own; the same from a playlist;
  - what is opened from Now playing belongs to no section, back returns to Now playing and then to the screen
    before it, and tapping a section, also the one underneath, leaves it;
  - Home and Settings open on their first screen, also when tapped from Now playing;
  - numbers never repeat, after opening, going back and changing section;
  - what is saved comes back equal, and text that is not understood gives nothing.

The change to playing, the intent, `moveTaskToBack` and the swipe have no unit test: they are calls to Android, and are checked on the
phone.

## Verification

```bash
bin/test
bin/lint
bin/build
bin/install
```

On the phone, with the user's library:

1. **Places** — Library, an artist, an album, scrolled; to Settings, Home, Playlists and Now playing, returning each
   time with Library; then back three times (AC-1, AC-2). A playlist and Favorites (AC-3). Albums scrolled (AC-4).
2. **The bar** — each button from an inner screen of its own section (AC-5). An album from Home and from a playlist (AC-6).
   Go to album from Now playing (AC-7). Folders, Library, Settings (AC-8).
3. **How long** — lock, another app, a rotation, and closing from recents (AC-9). Back on Home and opening
   again (AC-10). With an album open, opening from the notification and from the widget: the album is still there.
4. **Ended by Android** — with a list scrolled in Library, Tracks, the list of playlists, a playlist and Favorites, and the music stopped: phone's home button,
   `bin/adb shell am kill com.dientuki.blaster.dev` (the debug build), and opening from recents: same screen and scroll (NFR-4).
5. **Gone and missing** — a folder removed from the list in Folders, never from the phone (AC-11; Article II). The SD card, ejected
   from Android's settings (AC-12). A scan while in Settings, with an album open in Library (NFR-3).
6. **Playing** — Play and shuffle in an album, a playlist and Favorites; the mini player and back (AC-13). A song in Tracks,
   an album, a playlist, History and Recently played; a mix; an artist's sheet; a radio (AC-14). A damaged file, a test copy
   removed afterwards, first in its album (AC-15).
7. **The swipe** — paused, to each side, and play from the widget (AC-17). Playing, and a short swipe (AC-18).
8. Returning to Library with 5,941 songs shows no stall (NFR-5). `bin/logcat` shows no crash in the pass.

AC-16 is the first three commands.
