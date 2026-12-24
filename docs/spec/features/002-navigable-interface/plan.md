---
title: Navigable Interface — Implementation Plan
spec_version: 0.1.0
last_updated: 2026-12-24
status: Approved
---

# PLAN: Navigable Interface (`plan.md`)

## Approach

**One state, one player.** `PlaybackService` stays the only owner of playback. It gains a queue and
publishes what is happening (queue, index, playing or not) as one `NowPlaying` value held by a new
`BlasterApplication`, the application-level container Article X describes. The app, the lock screen
and the widget all draw from that value, and the media notification draws from the same player, so
they cannot disagree (REQ-16). They send orders through a `MediaController`, as `MainActivity`
already does. The value starts at "Dark Lighthouse", paused, and returns there when the service is
destroyed, which gives REQ-17 without storing anything.

**Music behind a plain model.** `Library` is pure Kotlin over a list of albums: it derives artists,
genres, tracks, counts, letter groups and the albums of an artist. `MockMusic` builds its content
from `strings.xml`. The screens know only the model, so later specs replace `MockMusic` and leave
the screens alone.

**Navigation by hand.** The spec adds no navigation library. A back stack is a list of screens in
saved state, and Compose's own `SaveableStateHolder` keeps each entry's tab, view mode and scroll.
Bottom bar buttons push a screen like any other link, so Back always returns to where the user was.
A Library opened from the bar starts on Artists; the earlier one keeps its tab.

**One grid for both views.** Grid and list are the same `LazyVerticalGrid`, with one column in
list. `docs/discovery.md` suggests `LazyColumn` for the list; one component avoids drawing every
view twice.

**Lock screen.** When the screen turns off while the clip plays, or the clip starts with the screen
off, the service posts a notification with a full-screen intent. Android 11 then opens
`LockScreenActivity` over the keyguard without lighting the screen. The activity cancels the
notification as soon as it shows, and closes itself when the phone is unlocked, when it is shown on
a phone that is not locked, or when it leaves the screen with nothing playing.

**Widget buttons differ from the discovery notes.** `docs/discovery.md` asks for media button
intents sent to the service. Media3 1.11.2 accepts only *play* that way when the service is not
running: its `MediaButtonReceiver` drops previous and next, because a service started in the
foreground that does not end up playing crashes the app. The buttons instead run a Glance callback
that connects a `MediaController`, sends the order and holds the connection for three seconds, long
enough for the service to reach the foreground. This works for all three buttons with the app
closed.

**Reused**: `PlaybackService.kt` (session, notification, focus, noisy, wake mode),
`MainActivity.kt`'s connection, extracted so both activities share it, `Util.shouldShowPlayButton`
and `Util.handlePlayPauseButtonAction` from `PlayerScreen.kt`, `res/raw/test_clip.opus`,
`ic_notification.xml`, and the strings of 001.

### Versions

| Piece | Version | Why |
| :-- | :-- | :-- |
| `androidx.glance:glance-appwidget` | 1.2.0 | Latest stable on 2026-12-24; 1.3.0 is alpha |

Coroutines, `lifecycle-runtime-compose` and `androidx.core` are used directly but already arrive
through Compose and `activity-compose`; they are not declared.

## New Concepts

| Concept | What it is | Closest equivalent |
| :-- | :-- | :-- |
| `Application` class | Object created once per process, before any screen | Module-level singleton |
| `data class`, `enum class` | Value types with equality and `copy` | A readonly object type; a union of literals |
| `StateFlow` | An observable current value | A store with `subscribe` (Zustand) |
| `collectAsState` | Reads a `StateFlow` in a composable | `useSyncExternalStore` |
| Coroutine, `suspend`, `CoroutineScope` | Async code tied to a lifetime | `async` function, cancelled with its owner |
| `suspendCancellableCoroutine` | Turns a callback API into `suspend` | `new Promise(resolve => …)` |
| `LaunchedEffect` | Runs a coroutine while a composable is shown | `useEffect` with an async body |
| `LifecycleStartEffect` | Setup and cleanup when the screen shows and hides | `useEffect` on `visibilitychange` |
| `rememberSaveable`, `SaveableStateHolder` | State that survives rotation, kept per screen | `useState` backed by `sessionStorage` |
| `BackHandler` | Intercepts the back gesture | `popstate` listener |
| `Scaffold`, `LazyVerticalGrid` | Page frame with bars; virtualized grid | Layout component; `react-window` |
| `CompositionLocal` | A value available to the whole tree | React context |
| `ForwardingPlayer` | Wraps the player to change some orders | A `Proxy` |
| `MediaSession.Callback` | Decides what the session does with an order | A server-side request handler |
| Glance `GlanceAppWidget`, `ActionCallback` | A widget drawn by the launcher, and its tap handler | Server-rendered HTML with a form action |
| `BroadcastReceiver` | Receives system events such as "screen off" | `window.addEventListener` |
| Full-screen intent | A notification that may open a screen while locked | None |
| Keyguard | The system's lock screen | None |
| Plurals, vector drawables | Counted texts; SVG-like images | ICU plurals; inline SVG |

## Files

All Kotlin files are in `app/src/main/java/com/dientuki/blaster/`.

| File | New / Modified | What changes |
| :-- | :-- | :-- |
| `gradle/libs.versions.toml`, `app/build.gradle.kts` | Modified | `glance-appwidget` |
| `app/src/main/AndroidManifest.xml` | Modified | Application class, dark window theme, two permissions, lock screen activity, widget receiver |
| `res/values/strings.xml` | Modified | The spec's strings and the `mock_` names; `clip_title` removed |
| `res/drawable/ic_*.xml` | New | The mockup's icons, one vector each |
| `res/drawable/cover_*.xml` | New | The mockup's six covers; eight albums share them |
| `res/drawable/widget_background.xml`, `widget_button.xml` | New | Rounded shapes for Android 11 |
| `res/xml/player_widget_info.xml` | New | Widget size and description |
| `Library.kt` | New | `Song`, `Album`, `Playlist`, `Folder`, and `Library` with its derivations; no Android import |
| `MockMusic.kt` | New | Builds the made-up library from resources |
| `NowPlaying.kt` | New | Queue, index and playing |
| `BlasterApplication.kt` | New | Holds the library and the `NowPlaying` flow |
| `QueuePlayer.kt` | New | `ForwardingPlayer` with the previous and next of REQ-14 |
| `PlaybackService.kt` | Modified | Queue, resolving songs to the clip, publishing `NowPlaying`, widget and lock screen updates |
| `MediaConnection.kt` | New | Connecting a `MediaController`: for composables and for the widget |
| `MainActivity.kt` | Modified | Only edge-to-edge, theme and `BlasterApp` |
| `Theme.kt` | New | The mockup's colours and text sizes |
| `Navigation.kt` | New | `Screen` and the back stack |
| `BlasterApp.kt` | New | Scaffold, bottom bar, mini player, current screen |
| `Components.kt` | New | Cover, icon button, song row, header, position bar, transport buttons |
| `LibraryScreen.kt` | New | Tabs, grid or list, albums of an artist or genre |
| `AlbumScreen.kt` | New | Album detail |
| `NowPlayingScreen.kt`, `QueueScreen.kt` | New | Player section |
| `PlaylistsScreen.kt`, `FoldersScreen.kt`, `SettingsScreen.kt` | New | The remaining sections |
| `LockScreenActivity.kt`, `LockScreenNotifier.kt` | New | The lock screen, and the notification that opens it |
| `PlayerWidget.kt` | New | Widget, receiver and button callback |
| `PlayerScreen.kt` | Deleted | Replaced by `NowPlayingScreen.kt` |
| `app/src/test/java/com/dientuki/blaster/LibraryTest.kt` | New | See Tests |
| `docs/discovery.md`, `docs/spec/roadmap.md`, `CLAUDE.md`, `docs/mockup/README.md` | Modified | Widened scope, renumbered roadmap, current state, closed open points |

## Steps

1. Write `Library.kt` and `LibraryTest.kt`. **Provable with `bin/test` alone.**
2. Add the strings, icons, covers, `MockMusic.kt`, `NowPlaying.kt` and `BlasterApplication.kt`.
   `clip_title` stays until step 3. Provable with `bin/build` and `bin/lint`.
3. Give `PlaybackService` its queue: `QueuePlayer`, a session callback that turns a song id into the
   clip with that song's title and artists, the published `NowPlaying` and its reset. Write
   `MediaConnection.kt` and move `MainActivity` to it. Remove `clip_title`. Provable with
   `bin/build` as far as compiling.
4. Write `Theme.kt`, `Components.kt`, `Navigation.kt` and `BlasterApp.kt`, with the bottom bar, the
   mini player and the dark window theme.
5. Write `LibraryScreen.kt` and `AlbumScreen.kt`.
6. Write `NowPlayingScreen.kt` and `QueueScreen.kt`; delete `PlayerScreen.kt`.
7. Write `PlaylistsScreen.kt`, `FoldersScreen.kt` and `SettingsScreen.kt`.
8. Check the app on the **phone**, before the two pieces outside it.
9. Write `LockScreenNotifier.kt` and `LockScreenActivity.kt`, with the two permissions.
10. Check the lock screen on the **phone**, calls included.
11. Add Glance and write `PlayerWidget.kt`, its receiver and resources. `bin/build` proves that no
    network permission came with it.
12. Check the widget on the **phone**.
13. Update the documents and walk the acceptance criteria.

## Skills

| Piece | Official skill | Decision |
| :-- | :-- | :-- |
| `androidx.glance:glance-appwidget` | `android/skills`: `glance-appwidget-updates-and-memory`, `glance-canonical-layouts` | Already vendored and in `VENDORED.md`; not searched again |
| Navigation | `android/skills`: `navigation-3` | Stays left out: no navigation library is added |

From the first Glance skill come the in-memory bitmap, the explicit update after each change and
the callback with no constructor parameters. Not followed: its DataStore state, since the process
already holds it, and its `glance-material3`, `FileProvider` and WorkManager worker. The canonical
layouts have no player, so none is copied. `edge-to-edge` guides the insets and
`android-intent-security` the new components.

## Surface Freeze

- **`navigation-compose`, `navigation3`, `material-icons-*`, Coil** — excluded by the spec.
- **`glance-material3`, `glance-preview`, DataStore, WorkManager, `kotlinx-coroutines-guava`** —
  the skills and tutorials add them; nothing here needs them declared.
- **`ACCESS_NETWORK_STATE`** — WorkManager declares it. It stays removed.
- **Asking for `POST_NOTIFICATIONS` on screen** — it is only declared.
- **`DISABLE_KEYGUARD`, `SYSTEM_ALERT_WINDOW`, `READ_PHONE_STATE`, `turnScreenOn`** — tutorials on
  lock screens use them. The full-screen intent and `showWhenLocked` are enough, and audio focus
  covers calls.
- **A "not available yet" message** — inert controls do nothing, by the user's decision.
- **A cover in the media notification** — the spec does not ask for it.
- **Extra strings** — an empty state or an error has no case here.

## Data Model

None. WorkManager keeps a small database of its own; it is not part of Blaster's schema.

## Risks

| Risk | How it fails | Mitigation |
| :-- | :-- | :-- |
| Widget update skipped while Glance has an open session | Silent: the widget shows the previous song | The widget collects the `NowPlaying` flow inside its content, and the service also calls `updateAll` on each change |
| The system kills the process while playing | Silent: the widget keeps showing pause | Not detectable at that moment. The next tap or update starts from the initial state and corrects it |
| Widget callback releases its connection too early | Silent: play does nothing with the app closed | Connection held three seconds; AC-14 |
| Controller used outside the main thread | Glance runs callbacks on a background thread; Media3 throws and Glance only logs it | The callback switches to the main thread; `bin/logcat` in AC-13 |
| A song sent without a session callback | The queue is rejected with no visible error | The callback resolves ids; AC-7 |
| Screen off before the keyguard locks | The lock screen appears on an unlocked phone | It closes itself when shown on an unlocked phone |
| The full-screen intent fires only for a new notification | Silent: the second lock shows nothing | The notification is cancelled each time the activity shows; AC-10 is done twice |
| Phone maker blocks screens over the lock | Silent: only the system's media card shows | Seen in step 10. Some makers have a per-app "show on lock screen" setting; the fix is that setting, not code |
| Blaster's lock screen over a call | The call cannot be answered | It is posted only while really playing, which a call interrupts; AC-12 |
| Unlocking leaves the activity on top | The user lands on it instead of their screen | It closes on the system's "user present" event, in its own task, out of recents |
| WorkManager without `ACCESS_NETWORK_STATE` | A security exception at start | No work here depends on the network; `bin/logcat` in step 12 |
| Rounded corners ignored by Glance on Android 11 | Square widget | Background and cover corners are drawn, not requested |
| Rotation or process death | The user returns to the first screen | The back stack is in saved state |

## Tests

- `app/src/test/java/com/dientuki/blaster/LibraryTest.kt` — defends against music that disappears
  or appears twice with no error: an artist missing the compilations they are on, "Various artists"
  listed as an artist, a song with two artists shown under only one, a wrong count, an accented
  name out of order. It builds a small library in the test.

No `.opus` fixture is loaded because this feature reads no tag. The rest is wiring to Android,
Media3 and Glance, checked on the phone.

## Verification

```bash
bin/test
bin/lint
bin/build
bin/install
```

`bin/logcat` runs during every pass on the phone and must show no crash or security exception.

| Criterion | How |
| :-- | :-- |
| AC-1 | The commands above; read the `uses-permission` lines of the merged release manifest that `bin/build` leaves |
| AC-2, AC-3, AC-15 | **Phone** (step 8): open the app and walk every screen beside `docs/mockup/index.html`; repeat with the system in light theme |
| AC-4, AC-5, AC-6 | **Phone** (step 8): scroll, go in and back; open Marea Baja; use the toggle. `LibraryTest` covers the counts |
| AC-7, AC-9 | **Phone** (step 8): play "Pier 3", open the queue; tap every inert control |
| AC-8 | **Phone**: app and notification in step 8, widget in step 12 |
| AC-10, AC-11 | **Phone** (step 10): lock and turn on, twice; use the four controls; unlock by swipe, then by fingerprint |
| AC-12 | **Phone** (step 10): receive a call with the phone locked and the clip playing |
| AC-13, AC-14 | **Phone** (step 12): pause from the app, play from the widget; swipe the app away paused, then play from the widget |

In step 8, also repeat the background playback and swipe-away checks of 001 (its AC-9 and AC-15),
since the service changes (NFR-8).
