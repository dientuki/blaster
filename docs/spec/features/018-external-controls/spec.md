---
title: External Controls
spec_version: 0.3.0
created_at: 2026-12-25
last_updated: 2026-12-28
status: Approved
---

# SPEC: External Controls (`spec.md`)

## Context & Goal

The user's Xiaomi watch shows what Blaster plays, but its buttons do nothing, while with VLC and Spotify
they work. Seen on the phone on 2026-12-25: each tap reaches Xiaomi's app (`com.xiaomi.wearable`), which
names Blaster as its target, and Blaster drops it. Since version 1.11, Media3 lets only apps it trusts
control playback, and the rest may only look. An app with access to notifications, such as Xiaomi's, is
trusted, but to check it Blaster has to see that the app exists, and Android 11 hides it: the log says
`Package com.xiaomi.wearable doesn't exist`. The volume works because it does not go through Blaster.

There is a second gap. With Blaster closed, a play button outside the app starts the playback service,
which holds nothing to play, so nothing sounds. Once this ships, that play goes on with the last queue
where it was left, and opening the app shows that queue too, paused.

Neither part is in the scope of `docs/discovery.md`. Keeping the queue also **reverses a decision**: spec
`010` left it out because the user had chosen an empty player. The user chose the opposite for this spec
on 2026-12-25.

## Requirements

What the screens and the widget show belongs to spec `002` (Article XIV). The requirements here are what
lies behind it. Before any code is written, these change there:

- **REQ-17 (Initial state)**: with a remembered queue, the app opens with it, paused, and the widget shows
  its current song. There is no current song only when there is nothing to remember.
- **REQ-4 (Mini player)**: it is also there when the app opens with a remembered queue, and goes away after
  one minute, as with any paused song. It is the only way to Now playing.

Spec `010` changes too: its REQ-6 and AC-7, and the "Remembering the song" line of its Out of Scope.

### Functional Requirements

**Controls from outside**

- [ ] **REQ-1 (Watch)**: Play, pause, next and previous, sent by an app to which the user has given access
      to notifications, must do in Blaster what its own buttons do (002, REQ-14 and REQ-16). It must
      work for any such app, not only Xiaomi's.
- [ ] **REQ-2 (Unknown apps)**: An app without that access that Android does not vouch for either must
      still be unable to control playback.

**The last queue**

- [x] **REQ-3 (Remembered)**: Blaster must remember the last queue: its songs, their order, the current
      song and its position, whether it is shuffled, and whether it comes from a playlist or is a radio. Since
      spec `034`, also the choice of "When the queue ends". Only the last one is kept: starting another queue replaces it. Since
      spec `044`, also the name of the queue and the songs taken out of it.
- [x] **REQ-4 (Play with Blaster closed)**: A play that Android delivers to Blaster while it is closed,
      from headphones, a watch or another control, must start the remembered queue at its current song
      and position, without opening the app.
- [x] **REQ-5 (Opening the app)**: When the app is opened with nothing loaded, the remembered queue must be
      there, paused. It must never start to sound by itself.
- [x] **REQ-6 (The same queue)**: A remembered queue must behave as it did before: next and previous follow
      the same order, a shuffled one can be put back in order, and a radio goes on adding songs.
- [ ] **REQ-7 (Songs that are gone)**: Songs no longer in the library must be left out of the remembered
      queue. If the current one is among them, the next one left takes its place, from its beginning. A
      song whose folder is out of reach stays, and playing it does what spec `007` says (REQ-11).
- [ ] **REQ-8 (Nothing to remember)**: With no remembered queue, or with none of its songs left, the player
      must be empty, as in spec `010`, and a play from outside must do nothing. The same goes for a play whose
      queue cannot be ready in 8 seconds, as during a first scan: it is dropped, not left waiting.

### Non-Functional & Operational Requirements

- [ ] **NFR-1 (Kept)**: The remembered queue must survive closing the app, its process being killed,
      restarting the phone, and every upgrade, also one that wipes the library.
- [x] **NFR-2 (Position)**: After the process is killed while playing, the position must be at most 10
      seconds behind.
- [x] **NFR-3 (Quick)**: With the user's library of 5,942 songs, a play with Blaster closed must sound
      within 5 seconds.
- [x] **NFR-4 (No crash)**: No key from outside, whichever it is, may crash or freeze the app or leave a notification
      behind, also a minute later; this includes a play that ends in silence (REQ-8). Widened on 2026-12-27 for BUG-3.
- [x] **NFR-7 (The notification of a start)**: Android 11 demands a notification from a service it starts for a key. Until the
      music's own is there, it must be a silent one with Blaster's icon and name and nothing else. With a key that plays
      nothing it must go at once. Decided by the user on 2026-12-27.
- [ ] **NFR-5 (001 still holds)**: Playback must not go on by itself after headphones are disconnected or
      connected (001, REQ-11), except that connecting them may start music that waits for sound (`040`, REQ-4).
- [x] **NFR-6 (Followable)**: `bin/logcat` must show when a queue is restored, with its number of songs, how
      many were left out and how long it took. It must also show when a play with Blaster closed is dropped, and why.

## Android Surface Delta

| Kind | Change | Article |
| :-- | :-- | :-- |
| Permission | None | III, IV |
| Component | One broadcast receiver, `PlayButtonReceiver`, for `android.intent.action.MEDIA_BUTTON`, **not exported**: only Android can reach it, so REQ-2 holds. The manifest also gains a `<queries>` element for the apps that declare a notification listener service: Blaster may see that they exist, and nothing else | VII |
| Dependency | None | IV, X, XIII |
| Minimum API | None. Package visibility exists since API 30, the floor | IV |

Until version 0.2.0 this spec declared no receiver, because Android had been seen delivering a play to the
playback service without one. That holds only while the service is alive: when it stops, Media3 tells Android
that nobody takes the button (BUG-1).

## User-Facing Text

No new text. A failed song and a folder out of reach use the notices of specs `010` and `007`; the notification of NFR-7 uses
`app_name`.

## Data Model Changes

| Entity | Change | Nullable / default | Survives an upgrade? |
| :-- | :-- | :-- | :-- |
| The last queue, outside the library's database | New: what REQ-3 lists. Songs are kept by their address, as Favorites does (015) | Absent until something is played | Yes. If it goes in the `playlists` database, it ships a migration |

## Acceptance Criteria

- [ ] **AC-1**: Given an album playing in Blaster, when pause, play, next and previous are tapped on the
      Xiaomi watch, then each does the same as in the app, and the app, the notification and the widget
      agree.
- [ ] **AC-2**: Given the same, `bin/logcat` no longer shows `Package com.xiaomi.wearable doesn't exist`.
- [ ] **AC-3 (failure)**: Given Xiaomi's app with its access to notifications taken away in Android's
      settings, when the watch's buttons are tapped, then Blaster does not obey. With the access given
      back and Blaster restarted, it does.
- [ ] **AC-4**: Given a queue paused halfway through its third song, when the app is swiped away, its
      service has stopped, and play is pressed on the headphones, then that song goes on from there within
      5 seconds, and next goes to the fourth. *Seen with `adb`'s play key on 2026-12-27; real headphones pending.*
- [ ] **AC-5**: Given the same, when play is tapped on the watch, if it still offers it, then the same
      happens.
- [x] **AC-6**: Given the same, when the app is opened instead, then the song is there, paused, at its
      position, in the app and in the widget, and nothing sounds until play is tapped.
      *Seen on the emulator with Android 11, 2026-12-30.*
- [ ] **AC-7**: Given a shuffled album, and then a radio, when the phone is restarted and the app opened,
      then each queue has the same order as before, and the radio still adds songs.
- [x] **AC-8 (failure)**: Given a remembered queue whose current song is on the SD card, when the card is
      taken out and play is pressed on the headphones, then nothing sounds and the app does not crash;
      with the card back, play goes on with that song.
      *Seen on the emulator with Android 11, 2026-12-30.*
- [ ] **AC-9 (failure)**: Given the app just installed, opened and closed with nothing played, and its service
      stopped, when play is pressed on the headphones, then nothing sounds, the log says that the play was
      dropped, and a minute later no crash is logged and no notification stays. *As written it cannot be seen: Android
      does not hand the play to an app that never played. Seen on 2026-12-27 with no song left instead.*
- [x] **AC-12 (failure)**: Given a queue loaded and the process ended without stopping the service, when `MEDIA_PAUSE`,
      `MEDIA_NEXT`, `MEDIA_PREVIOUS`, `MEDIA_STOP`, or `MEDIA_PLAY` with no song left to resume, is sent, then nothing sounds, and
      a minute later there is no "isn't responding", no notification, and no `startForegroundService() did not then call` in
      the log. Given the same with songs left, `MEDIA_PLAY` sounds within 5 seconds. *Seen on 2026-12-28 on Soundwave with `adb`'s
      keys; "no song left" by taking the folder of the queue off Soundwave.*
- [x] **AC-13**: `bin/test` passes a test of each of those keys on a service just started.
- [x] **AC-10**: `bin/test` passes tests of REQ-7 and REQ-8: songs left out, the current one gone, and none
      left.
- [x] **AC-11**: `bin/build`, `bin/test` and `bin/lint` exit 0, and the merged release manifest gains no
      permission and one receiver, `PlayButtonReceiver`, with `exported="false"`.

## Out of Scope

- **What the watch shows.** The cover, the text and the buttons are up to Xiaomi's app and the watch.
- **Making the watch offer play with Blaster closed.** Whether Xiaomi's app sends anything then has not been
  seen. If it does not, only headphones and other controls start the remembered queue.
- **Next and previous from outside with Blaster closed.** Media3 starts the service only for play.
- **Browsing the library from a car or a watch.** It needs a media browser service, which nobody asked for.
- **The media card Android keeps after a restart.** It needs that same browser service.
- **A history between runs.** Spec `016` (REQ-14).
- **The crash with `adb shell cmd media_session dispatch`.** On Android 11 that command names no sender, and
  Media3 fails on it. It was seen only from that command, never from the watch.

## Bugs found

- **BUG-1** — **Fixed on 2026-12-27. 2026-12-25, AC-4 (REQ-4): play does nothing with Blaster closed.** Found on the phone with a debug build, twice
  out of twice.
  - Steps: play a playlist, pause it in its third song, swipe the app away from recents, wait for its service to
    stop, and press play (`bin/adb shell input keyevent MEDIA_PLAY`, not real headphones).
  - Expected: that song goes on from its position within 5 seconds. Seen: silence, also after 7 seconds, and no line
    in the log. The queue was saved: opening the app shows the song, paused, at its position.
  - Evidence: with the app open, `dumpsys media_session` names Blaster's service in `Last MediaButtonReceiver`. As
    soon as the service stops it says `Last MediaButtonReceiver: null`, so Android has nobody to give the play to.
  - Cause, read on 2026-12-26 in the source of Media3 1.11.2 and matching the evidence: below Android 12,
    `MediaSessionLegacyStub.release()` looks for a receiver of media buttons in the manifest and, if there is none,
    clears the one Android holds ("Playback resumption not supported").
  - Fix: spec 0.2.0 adds the receiver, and `plan.md` says how. REQ-8, NFR-4, AC-9 and AC-11 were unticked with it: they
    had been seen holding when no play could reach Blaster.
  - Seen fixed on 2026-12-27 on Soundwave with `bin/adb shell input keyevent MEDIA_PLAY`: an album and a shuffled
    playlist went on where they were. A debug build takes 3.8 to 5.3 seconds; built with the release settings,
    2.5 to 3.4 (NFR-3). The first measures, 5.9 seconds, led to reading the queue once: Android sends one broadcast
    for the key going down and one for it going up, and the service read the queue again.
- **BUG-2** — **2026-12-24 12:29 and 2026-12-25 02:08: a media button closed the app** (`packageName should be nonempty`). Worked
  around, not solved. Android 11 hands over an order with no sender's name, and Media3 throws before the app is asked
  (<https://github.com/androidx/media/issues/3563>, open). `UnnamedSender.kt` catches that one error, and the order is
  ignored. Seen working in Soundwave on 2026-12-25 with `bin/adb shell cmd media_session dispatch pause`: before, it
  closed the app. Remove it once Media3 handles that sender. What is left to check is in `docs/pending.md`, where this
  was until 2026-12-26.
- **BUG-3** — **Fixed on 2026-12-28. 2026-12-27: a key that is not play can freeze the app after its process ended.**
  - Steps: with a queue loaded, end the process without stopping the service (here, `bin/install` over it), and send
    `bin/adb shell input keyevent MEDIA_PAUSE`.
  - Seen: "Soundwave isn't responding" some 20 seconds later; the log says `Context.startForegroundService() did not
    then call Service.startForeground()`.
  - Cause, read in Media3 1.11.2: below Android 12, while a session is alive the media button points at the service,
    with or without a receiver in the manifest, and only `release()` moves it. A process that ends without releasing
    leaves it there, and a service started for a key that plays nothing never goes to the foreground. A play with
    nothing left to resume takes the same road (NFR-4); that was not tried. Read in the code, not reproduced: the
    build before `PlayButtonReceiver` does the same.
  - Fix: no other way was found, since Media3 1.11.2 gives no access to where the button points. The user chose the
    notification of NFR-7; `plan.md`, "A key that starts the service (BUG-3)", says how.
  - Expected: no key freezes or closes the app, whichever it is: pause, next, previous, stop, play/pause, or a play with
    nothing left to resume. Play and play/pause go on doing what REQ-4 and REQ-8 say; any other key starts no music.
  - Fixed when, after the steps above, a minute later there is no "isn't responding" and the log has no
    `startForegroundService() did not then call`, with `MEDIA_PAUSE`, `MEDIA_NEXT`, `MEDIA_PREVIOUS` and `MEDIA_STOP`, and
    with `MEDIA_PLAY` and no song left to resume; no notification stays; and a play with a queue still sounds within 5
    seconds (NFR-3).
  - Seen fixed on 2026-12-28 on Soundwave, after `bin/install` over a running app: each of those keys, and `MEDIA_PLAY` with
    no song left, waited for more than a minute with no freeze, no notification and no service left. `MEDIA_PLAY` with a
    queue sounded in about 2.3 seconds, and the buttons of the media notification still pause, play and skip.
- **BUG-4** — **Open. 2026-12-30: after a restart, play with Blaster closed does nothing.** Seen on the emulator with
  Android 11, debug build.
  - Steps: play something, pause, restart, and press play (`adb shell input keyevent MEDIA_PLAY`) without opening the
    app. It also fails after the app is opened, until something is played.
  - Seen: silence, and `ActivityManager: Unable to start service Intent { act=android.intent.action.MEDIA_BUTTON ...
    cmp=ComponentInfo{com.dientuki.blaster.dev/com.dientuki.blaster.PlaybackService} } U=0: not found`.
    `settings get secure media_button_receiver` holds `ComponentInfo{...}` around the component's name.
  - Cause, confirmed on 2026-12-31: Android's. Android 11 saves the receiver with `ComponentName.toString()`, which gives
    `ComponentInfo{...}`, and reads it back with `ComponentName.unflattenFromString()`, which takes that for part of the
    package's name. Android 12 writes it with `flattenToString()`
    (<https://android.googlesource.com/platform/frameworks/base/+/refs/heads/android11-release/services/core/java/com/android/server/media/MediaButtonReceiverHolder.java>).
  - Reproduced on 2026-12-31 on the emulator with Android 11: after the restart the log says it sends the key `to the
    restored intent ComponentInfo{ComponentInfo{...PlaybackService}}`, and then `not found`.
  - Why it stays open: no app can have a package with that name, and what Android holds changes only when an app's session
    starts playing. Blaster could be started by the restart itself, but it would have to pretend to play, so it is not done.
    Playing anything once in Blaster mends it until the next restart. Whether the phone does the same is in
    `docs/pending.md`.
- **BUG-5** — **Open. 2026-12-31: a headphones' button does nothing after Bluetooth is turned on with the music playing.**
  Seen once by the user, on the phone of record with Blaster 0.2.0-beta.6 and Shokz OpenRun Pro.
  - Steps: with the headphones on and Bluetooth off, play music on the speaker, turn Bluetooth on, wait for the music to
    move to the headphones, and press their button.
  - Seen, from 13:50:58 to 13:51:53: the music sounds in the headphones and the button does nothing. The log has no
    `MediaSessionService: Sending KeyEvent`, so Android sent no key to any app. The audio connection had dropped once
    while connecting (13:50:52) and come back 4 seconds later. After the headphones reconnected, play worked (13:52:14).
  - Not reproduced: with the same steps at 14:54 the connection did not drop, and Blaster obeyed the three keys recorded:
    pause, play and pause.
  - Cause: not known. The key is lost before Blaster, in the headphones or in Android's Bluetooth; that the dropped
    connection causes it is only a guess. The Bluetooth log of the failure had already been overwritten.
  - Next time: without reconnecting the headphones, save `bin/adb logcat -d` at once, and try the button with another
    player. Reconnecting the headphones may mend it, as it did that time.
