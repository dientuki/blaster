---
title: External Controls — Implementation Plan
spec_version: 0.3.0
last_updated: 2026-12-27
status: Approved
---

# PLAN: External Controls (`plan.md`)

## Approach

Two parts that share nothing but the playback service. The watch goes first and is checked on the phone by
itself, so that it does not wait for the queue.

**The watch is a manifest change.** Media3 decides whether an app may control playback in
`isTrustedForMediaControl`: it looks the app up, and then checks that it has access to notifications. On
Android 11 the first step fails, because Blaster cannot see the app. A `<queries>` element naming the action
`android.service.notification.NotificationListenerService` makes visible every app that declares such a
service, whatever the watch's brand. The alternative, accepting every app in `onConnect`, is also a few lines,
but it would undo the protection for all of them (REQ-2). Naming only `com.xiaomi.wearable` would leave the next
watch out.

**The last queue lives beside Favorites and playlists**, in `PlaylistDatabase`, which goes to version 3 with
two tables: the songs of the queue, and one row with everything else. Songs are kept by path and found again
with `Library.songAt`, as in Favorites. The position has its own row because it is written every 5 seconds,
and a queue may hold thousands of songs. DataStore was the alternative: it rewrites its whole file each time.

**Ids are never saved.** A song's id and an album's id are row numbers of the library, and a wiped library
hands out others. That matters for a radio, whose origin is one of them (`RadioOrigin`): it is saved as the path
of the song, the path of a song of the album, or the artist's name, and turned back into an origin on
restoring. If it is no longer found, the queue comes back as an ordinary one.

**`LastQueue`, held by `BlasterApplication`, saves and restores.** The rules (what is left out, which song takes
the place of a missing one, in which order) are pure functions over the saved queue and a way to find songs.
Saves run in the application's scope, one after another, so the last one survives the service being destroyed.

**One way into the player.** The service, when created, restores the queue into an empty player, without
preparing it: nothing sounds, no file is opened and no notification appears. A play that arrives before that
goes through `onPlaybackResumption`, Media3's own callback for this case, which waits for the same restored
queue and hands it over; Media3 loads it and plays. Loading a queue makes ExoPlayer shuffle it again, so
`QueuePlayer`, which already looks after the shuffle order, puts the saved order back in its `setMediaItems`.
Both paths go through there.

**The play button with Blaster closed (BUG-1, added on 2026-12-26).** When the session is released, Media3 leaves
Android a receiver to call only if the manifest declares one for `ACTION_MEDIA_BUTTON`. So one is declared:
`PlayButtonReceiver`, a subclass of Media3's `MediaButtonReceiver`.

Media3's own class cannot be used as it is. It starts the service with `startForegroundService`, and Android ends an app
whose service does not reach the foreground within seconds. Media3 gets there only once the player has something to play,
so with no queue, or while a scan is being waited for, the app would crash (REQ-8, NFR-4). The subclass finds out first:

1. `onReceive` calls `goAsync()` and, in the application's scope, awaits `lastQueue.restored()` for 8 seconds at most.
   Android gives a receiver 10. When the process has just started, `showLastQueue` is already reading, and both share
   that read.
2. With a queue, it calls `handleIntentAndMaybeStartTheService`, which ignores everything but a play and starts the
   service. From there on nothing changes: `onPlaybackResumption` loads the queue.
3. With none, or out of time, it logs why and starts nothing.
4. `finish()` is always called, also after an error.

Media3 recommends `shouldStartForegroundService` instead of overriding `onReceive`, but that one answers at once, on the
main thread, and the queue is in Room. `handleIntentAndMaybeStartTheService` exists for whoever overrides `onReceive`.

Added on 2026-12-27, for NFR-3: the receiver acts only on the key going down, hands the queue it read to the service
(`LastQueue.handOver`, until something is saved), and the service keeps that one read for both its own restore and
`onPlaybackResumption`.

The receiver is `exported="false"`. Exported, any app could send it a play, against REQ-2; Android itself reaches it
either way. Media3's documentation shows it exported: if the play does not arrive, look here first, and do not export it
without amending the spec.

**A key that starts the service (BUG-3, added on 2026-12-27).** Below Android 12, while a session is alive Media3 points the
button at the service through `PendingIntent.getForegroundService`, and only `release()` moves it to `PlayButtonReceiver`. After
a process that ended without releasing, any key starts the service, which then has to call `startForeground` within seconds;
stopping it without having called it also ends the app. Media3 offers no way to change that target. So `PlaybackService`
overrides `onStartCommand` and keeps the promise itself. Media3 does the same in its private `stopSelfSafely`.

1. A field, `settled`, is `false` until a player of this service leaves `STATE_IDLE` for the first time, or until a play is
   handed to Media3. Once `true`, or for an intent that is not `ACTION_MEDIA_BUTTON` with a key, `onStartCommand` only calls `super`: the buttons of the
   notification arrive there too, and must go on as today.
2. While `false`, every key calls `startForeground` first, with the notification of NFR-7: `DEFAULT_CHANNEL_ID`,
   `ic_notification`, `app_name` as the title, silent. Its id is Media3's own, `DEFAULT_NOTIFICATION_ID`, so the music's
   replaces it in place. It keeps the latest `startId`.
3. If a key is already being answered, that is all: Android sends one start for the key going down and one for it going up.
4. Otherwise a coroutine answers it. For play, play/pause and the headset hook going down, it waits for `lastRead`, 8 seconds
   at most. With a queue it sets `settled` and calls `super.onStartCommand`, and `onPlaybackResumption` goes on as today.
5. For any other key, no queue, or out of time, it logs why, calls `stopForeground(STOP_FOREGROUND_REMOVE)` and
   `stopSelf(startId)` with the latest one. **Never `stopSelf()` without it**: a start still on its way would be left
   without its `startForeground`, which is this same bug. If the app is open, Android keeps the service.
6. `onStartCommand` returns `START_NOT_STICKY` on this road.

The wait of 8 seconds and its two log lines are already in `PlayButtonReceiver`; they move to one function in
`LastQueue.kt`, used by both.

**`nowPlaying` stays the only state everything draws from** (002, REQ-16). Today it is `null` whenever the
service is not alive. Now the application fills it with the remembered queue when the process starts, which is
what lets the widget show it after a restart, and the service leaves it paused, not `null`, when destroyed.

**Reused**: `PlaylistDatabase` and its automatic migration; `Library.songAt`; `QueuePlayer`,
`Player.playOrder`, `Player.radio` and `playlistMetadata`; `mediaItem(song)` and the publisher in
`PlaybackService`; `LibraryFolders.connected()`; `LibraryScanner.status`; `connectController`.

## New Concepts

| Concept | What it is | Closest equivalent |
| :-- | :-- | :-- |
| `<queries>` in the manifest | Which other apps this one may see exist; since Android 11 the rest are hidden | An allow-list, such as `connect-src` in a Content Security Policy |
| `MediaSession.Callback.onPlaybackResumption` | Media3 asks what to play when a play arrives and nothing is loaded | A lazy loader called on the first request |
| `SettableFuture` (Guava) | A future finished by hand; it joins a coroutine to Media3, which knows only futures | `new Promise(resolve => …)`, with `resolve` kept |
| `async` started once and awaited by several | The queue is read once, whoever asks | Keeping a promise in a variable and `await`ing it in two places |
| `BroadcastReceiver` and `goAsync()` | A class Android wakes up for one event, even with the app closed; `goAsync` asks for a few more seconds | A webhook handler, or `event.waitUntil(promise)` in a service worker |
| Foreground service start | Whoever starts one promises to show its notification within seconds, or Android ends the app | — |
| `Mutex` | Saves and reads of the queue take turns | An `async-mutex` |

## Files

Kotlin files are in `app/src/main/java/com/dientuki/blaster/`, tests in `app/src/test/java/com/dientuki/blaster/`.

| File | New / Modified | What changes |
| :-- | :-- | :-- |
| `docs/spec/features/002-navigable-interface/spec.md` | Modified | REQ-17 and REQ-4, as spec 018 says; REQ-24 and REQ-40 only where they repeat REQ-17 |
| `docs/spec/features/010-player/spec.md` | Modified | REQ-6, AC-7 and the "Remembering the song" line, pointing to 018 |
| `docs/discovery.md`, `docs/spec/roadmap.md` | Modified | The scope and the entry of 018 |
| `app/src/main/AndroidManifest.xml` | Modified | `<queries>`; the receiver `PlayButtonReceiver`, not exported |
| `PlayButtonReceiver.kt` | New | Starts the service for a play with Blaster closed, only if there is a queue |
| `PlaylistDatabase.kt` | Modified | `QueueSongEntity`, `QueueStateEntity`, `QueueDao`, version 3 |
| `app/schemas/com.dientuki.blaster.PlaylistDatabase/3.json` | New | The exported schema |
| `LastQueue.kt` | New | The saved queue, the rules as pure functions, and the `LastQueue` class |
| `QueuePlayer.kt` | Modified | Puts a saved shuffle order back when a queue is loaded |
| `PlaybackService.kt` | Modified | Restores on creation, `onPlaybackResumption`, saves the queue and the position, leaves `nowPlaying` paused |
| `BlasterApplication.kt` | Modified | Holds `LastQueue`, fills `nowPlaying` when the process starts, shows the mini player again when a queue is restored |
| `PlayerWidget.kt` | Modified | A button waits for the queue to be loaded before acting |
| `Components.kt`, `NowPlayingScreen.kt`, `LockScreenActivity.kt` | Modified | `PositionBar` takes the song's own length while the player does not know it |
| `PlaybackService.kt`, `LastQueue.kt`, `PlayButtonReceiver.kt` | Modified | BUG-3: `onStartCommand`, and the wait for the queue shared by both |
| `PlaybackKeysTest.kt` | New | BUG-3; see Tests |
| `PlaybackBench.kt` | Modified | Starting the service with a key |
| `LastQueueTest.kt` | New | See Tests |
| `CLAUDE.md`, `docs/pending.md` | Modified | The new file, the current state, what is left to check |

## Steps

**Before step 1**, spec `008` is committed: it is being built on `PlaylistDatabase.kt`, `BlasterApplication.kt`,
spec `002`, the roadmap and `docs/discovery.md`. Its version 2 of the database must be closed before a version 3.

1. Change specs `002` and `010`, `docs/discovery.md` and the roadmap (Article XIV). No drawn screen changes, so
   the mockup stays.
2. Add `<queries>` to the manifest. Provable with `bin/build` and `bin/lint`.
3. **Phone**: install, and check the watch (AC-1, AC-2, AC-3). If it fails, stop here: the rest does not
   depend on it, but the cause would not be the one the spec names.
4. `LastQueue.kt`, the pure part, with its tests. **Provable with `bin/test`.**
5. `PlaylistDatabase.kt` version 3 and the `LastQueue` class in `BlasterApplication`. The class is **provable
   with `bin/test`**, over a fake DAO; the migration's code with `bin/build`, which exports `3.json`.
6. Save from `PlaybackService`: the queue when it changes, and the position on every pause, seek and change of
   song, every 5 seconds while it plays, and on destruction. Provable with `bin/build`.
7. Restore: the order in `QueuePlayer`, the load on creation, `onPlaybackResumption`, and the log line of
   NFR-6. Provable with `bin/build`.
8. Show it: `nowPlaying` at process start and after the service, the mini player, `PositionBar`, the widget's
   buttons. Provable with `bin/build` and `bin/lint`.
9. **Phone**: the pass under Verification.
10. **BUG-1**: `PlayButtonReceiver.kt` and its entry in the manifest. Provable with `bin/build` and `bin/lint`; then
    checks 4 and 5 of the pass on the phone again.
11. Update `CLAUDE.md` and `docs/pending.md`, and tick the criteria seen holding.

12. **BUG-3**: `onStartCommand` in `PlaybackService.kt`, with `PlaybackKeysTest`. **Provable with `bin/test`**; then check 11 of
    the pass on the phone.

Step 5 needs 4; 6 and 7 need 5; 8 needs 7. Steps 2 and 3 need nothing of the rest.

## Skills

No new one: the feature adds no dependency, plugin or base image. Of those vendored, `android-permissions-security`
applies to step 2, `android-intent-security` and `anr-audit-and-fix` to step 10, the second also to steps 6 and 7, and `glance-appwidget-updates-and-memory` to step 8.

## Surface Freeze

- **`QUERY_ALL_PACKAGES`**: it would also make the watch work, by showing Blaster every app. It is a permission.
- **Overriding `onConnect` to accept everybody**: REQ-2 forbids it.
- **Media3's `MediaButtonReceiver` as it is, or an exported receiver**: the first crashes with no queue, the second
  breaks REQ-2. A second receiver for the same action is also out: Media3 throws if it finds two.
- **`MediaLibraryService` or a browser service**: out of scope.
- **A string for the notification of NFR-7**: the user chose the name alone.
- **Reflection, or cancelling Media3's `PendingIntent`**: the first breaks with any update, the second loses play.
- **`kotlinx-coroutines-guava`**: it turns a coroutine into a future in one line; `SettableFuture` is already
  there.
- **Preparing the restored queue**: it would show its length by itself, but it opens files, raises the "folder out
  of reach" notice on opening the app, and puts up a notification.
- **A setting to turn this off, a "resume?" question, a notice of songs left out, or any string**: the spec has
  none.
- **`fallbackToDestructiveMigration` on `PlaylistDatabase`**: it would delete Favorites and the playlists.
- **Keeping `history` too**: spec `016`.

## Data Model

`PlaylistDatabase`, file `playlists`, from version 2 to 3, with `@AutoMigration(from = 2, to = 3)`. Two tables
are added; `favorite`, `playlist` and `playlist_song` are not touched.

| Table | Columns | Rules |
| :-- | :-- | :-- |
| `queue_song` | `place`, `path`, `turn` | Primary key `place`, its position in the queue as it was made. `turn` is its position in the order it plays. The same path may appear twice |
| `queue_state` | `id`, `place`, `positionMs`, `shuffled`, `kind`, `origin` | One row. `place` is the current song. `kind` is ordinary, playlist, or one of the three radios; `origin` is a path or an artist's name, only for a radio |

A new queue replaces both tables in one transaction. The library's database does not change, so installing this
costs no scan. The hold of Article VIII does not cover this database: the migration is owed.

## Risks

| Risk | How it fails | Mitigation |
| :-- | :-- | :-- |
| Saved ids point at other songs after a wiped library | Silent: a radio goes on from something else | Only paths and names are saved; test |
| The library is read halfway through a first scan | Silent: most of the queue is left out, and saved like that | While a scan runs and songs are missing, opening waits for its end. A restored queue is not saved until it plays or changes |
| ExoPlayer shuffles again on loading | Silent: next plays another song | The order is put back in `QueuePlayer`, whoever loads the queue; AC-7 |
| The queue is restored over a song the user just tapped | The chosen song stops | It is loaded only into a player that is still empty |
| The last position is written after the scope of the service is cancelled | Silent: it resumes further back | Saves run in the application's scope, and the position is read before releasing the player |
| A queue of thousands of songs saved at each change | The interface stutters | Written off the main thread, and only when its songs or their order change; the position is one row |
| The library takes long to load with the app closed | Android ends the service, or more than 5 seconds pass | Media3 already puts up its own notification while it waits (seen on 2026-12-25). NFR-6 logs the time. If it is over 5 seconds, stop and tell the user |
| The process stays alive for hours with the service gone | The mini player stays hidden, and nothing else leads to Now playing | Restoring starts its minute again |
| The widget's next acts before the queue is loaded | Silent: the tap is lost | It waits for the queue, 5 seconds at most |
| The current song is at its end when saved | Play jumps to the next song or does nothing | A finished song is saved at its beginning |
| A play reaches the service with nothing to load | Android ends the app some seconds later: "did not then call Service.startForeground()" | `PlayButtonReceiver` starts it only with a queue; AC-9 waits a minute |
| The queue is read twice, by the receiver and by the service | It takes more than 5 seconds (NFR-3) | NFR-6 logs each read. If it is over 5 seconds, hand the service the queue already read |
| Headphones or a car that send play when they connect | It sounds by itself (NFR-5). Since step 10, also with Blaster closed | Android does not tell that play from a tap. Look at it with the user's own headphones and report it |
| Xiaomi's service is not exported | `<queries>` does not match it | Step 3, before anything else is built |
| Older APK installed over this one | It closes on opening: it does not know version 3 | Never go back to an older build; `CLAUDE.md` says it |
| The key going up arrives once the play is handed over | It would stop the service and cut the music | `settled` is set before handing it over; test |
| `settled` never set, or set too soon | The buttons of the media notification do nothing, or the freeze comes back | It follows `STATE_IDLE` of both players; tests of both sides |
| A song that cannot be opened after a play from outside | The notification of NFR-7 stays | Media3 replaces it or removes it when the player fails; test with a folder out of reach |
| SD card out, folder removed, call, rotation | — | A song out of reach stays in the queue and pauses with the notice of 007; the rest does not change |

## Tests

- `LastQueueTest.kt`: defends against a queue that comes back with songs missing, out of order or at another
  song, with no error anywhere. No Room and no `Player`:
  - everything found: same songs, current song, position and order, plain and shuffled;
  - songs gone: left out, with the place and the order of the rest closed up, also when shuffled;
  - the current one gone: the next in the order it plays, from its beginning; if none follows, the first;
  - a song out of reach stays; one whose file is gone from a connected folder does not;
  - the same song twice in the queue;
  - none left, and nothing saved: no queue (REQ-8);
  - the origin of the three radios, through a library whose ids have changed, and one no longer found;
  - with a fake DAO: a save and the read after it take turns, and a restored queue with songs missing is not
    saved until it plays or changes.

- `PlaybackKeysTest.kt`, on `PlaybackBench`: defends against a key that freezes the app some seconds later, with nothing wrong
  before. On a service just created, with a saved queue: pause, next, previous and stop each call `startForeground`, remove the
  notification and stop the service, and nothing sounds; play sounds, and the key going up right after does not stop it; play with no
  queue, and with one not ready in 8 seconds, ends like pause; play with the folder out of reach leaves no notification of NFR-7. With a
  song loaded and paused, next from the notification still goes to the next song.

No fixture is loaded: the feature reads no tag. Not tested on the JVM, for needing Android: the trust check, the
migration, the shuffle order inside ExoPlayer, `onPlaybackResumption` and `PlayButtonReceiver`, which holds no rule of its own. They are in the pass on the phone.

## Verification

```bash
bin/test
bin/lint
bin/build
bin/install
bin/logcat
```

`bin/test` covers AC-10. For AC-11, the `uses-permission` lines of the merged release manifest are the same as
before, and it has the `<queries>` element and one receiver for `MEDIA_BUTTON`, with `exported="false"`.

On the phone, after step 2:

1. Play an album; pause, play, next and previous on the watch. The log no longer says that Xiaomi's app does not
   exist (AC-1, AC-2).
2. Take the access to notifications away from Xiaomi's app, force-stop Blaster, play and try the watch; give it
   back, force-stop Blaster and try again (AC-3).

After step 8, having noted the favorites and playlists there are:

3. Install over the current version: they are all there (migration).
4. With the app's data cleared, open it, close it without playing anything, wait for the service to end and press play on
   the headphones. Nothing sounds, the log says that the play was dropped, and a minute later no crash is logged and no
   notification stays (AC-9). Opening it matters: Android calls Blaster only after it has had a session.
5. Pause an album halfway through its third song, swipe the app away, wait for the service to end, and press play
   on the headphones; then next. The log has the time and the number of songs (AC-4, NFR-3, NFR-6). The same
   from the watch, if it offers play (AC-5).
6. The same, opening the app instead: Now playing and the mini player show the song at its position, and so does
   the widget, also after closing the app. Nothing sounds. Try the widget's next with the app closed (AC-6).
7. A shuffled album: note the next five songs, restart the phone, and compare. Then play the headphones without
   opening the app. The same with a radio, going on until it adds songs (AC-7).
8. The current song on the SD card: eject it from Android's settings, press play on the headphones, insert it, and
   play (AC-8).
9. Play for a minute and kill the process with `bin/adb shell am crash com.dientuki.blaster`: the position is at
   most 10 seconds behind (NFR-2).
10. Disconnect and connect the headphones: nothing sounds (NFR-5).

11. BUG-3, on Soundwave (AC-12). Pause an album in its third song and run `bin/install`, which ends the process without
    stopping the service; `Last MediaButtonReceiver` in `bin/adb shell dumpsys media_session` names the service. Send
    `bin/adb shell input keyevent MEDIA_PAUSE` and wait a minute. The same with `MEDIA_NEXT`, `MEDIA_PREVIOUS` and
    `MEDIA_STOP`, repeating `bin/install` and opening the app before each. The same with `MEDIA_PLAY`: it sounds within 5
    seconds. Last, with the folder taken off Soundwave, so that no song is left: silence, no notification, no crash.

NFR-1's wiped library is checked with a throwaway build that raises the version of `LibraryDatabase`: once the
scan ends, the queue is there on the next opening.
