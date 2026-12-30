# Pending

Work left open, as of 2026-12-26, in one list: `docs/pendings.md` was merged into it that day. Remove a line here when
it is closed.

The full pass of 2026-12-25 checked every spec but `011` again on the phone, from a clean install of the debug build
(Soundwave), driven over `adb`. What it saw is ticked in each `spec.md`. By the user's decision it never took the SD
card out, restarted the phone or changed files outside `Music` on the card, so those checks are here.

Bugs are not listed here but in [`bugs.md`](bugs.md), with the detail in the `spec.md` of each feature.
What publishing on Google Play needs is in [`play-store.md`](play-store.md).

## Checks on the phone

Many can be done together: everything that needs the SD card out, everything that needs a restart, and one call.

### 001 Skeleton and playback

- [ ] AC-6: only the update in place was seen; the build image was not rebuilt from scratch.
- [ ] AC-7: needs the phone unplugged.
- [ ] AC-12: needs a phone call.
- [ ] REQ-11: another app starting to play; no other app was used.
- The bundled clip no longer exists since 007: the criteria that name it were checked with a real song.

### 002 Navigable interface

Checked on 2026-12-27 on Soundwave over Wi-Fi, in the light theme: the screens beside the mockup, the queue's rows, and
next in the app and the notification. T011, T013, T016, T019 and T035 stay open for what follows.

- [ ] AC-11: unlocking by pattern and by fingerprint. Swiping on Blaster's lock screen was seen to lead to the
      phone's own unlock.
- [ ] AC-12: needs a phone call.
- [ ] AC-15 and T035, **phone locked**: Blaster's lock screen with the system in the light theme and in the dark one.
      The theme is changed by the user (Article XV). Its preview in Settings was seen in the light theme.
- [ ] AC-15: the widget when the theme changes, with spec `011`. Light with no song and dark with one were seen.
- AC-5 names made-up music that 007 deleted, so it can no longer be checked as written.

### 004 Loudness measurement

Checked on 2026-12-29 and 2026-12-30. Listening was checked on Soundwave over Wi-Fi (AC-10, AC-12, AC-13, AC-14). The background measuring could
not be, because it needs the phone locked: it was checked on the emulator with Android 11 (AC-2 to AC-5, AC-7, AC-8). The test files were
made with `ffmpeg` in a subfolder of `music dev`, since removed: excerpts with no gain in the four formats, two of them cut to 60%, and the
fixtures with gains. T010 to T016 stay open for these.

- [ ] AC-2, AC-7 and AC-8, **phone locked** (USB, T012): five songs with no gain are measured within 0.5 dB of `ffmpeg`; a song whose file
      carries a gain never appears; a cut Opus and a cut FLAC are marked not measurable and not tried again. Also with Blaster's lock screen.
- [ ] AC-6, by ear and in the log, **phone locked**: music playing while others are measured has no cut.
- [ ] AC-3 and AC-4 with a real restart and the real cable (T014).
- [ ] AC-9: take the SD card out while it measures; the songs stay pending and are measured with the card back.
- [ ] Not a criterion: after the first nights, how many songs each one measured. About 11 nights of 8 hours are expected for 5,941 songs.
- NFR-1 on Android 17 (emulator, 2026-12-30): it starts and stops, but it started 23 minutes after locking, when the screen woke: Android
  holds back periodic work with the screen off. Android 11 started within 17 minutes, also after a restart. It stays so unless the user asks.
- [ ] T010, **phone locked**: a turn on Soundwave writes its start and its end in the log. Unlocked, it wrote "not measuring, unlocked".
- A phone with no screen lock at all is never locked: there, only listening measures.

### 020 Gapless albums

Checked on 2026-12-26 on Soundwave, driven over `adb`. The test music is on the computer, in
`~/blaster-gapless-test/BlasterTest020` (`gain`: one passage cut in four, with filler and album gains; `partial`,
`formats`, `cut`). Copy it into `music dev` on the SD card, add that folder to
Soundwave, rescan, and delete it afterwards.

- [ ] AC-4, REQ-1, by ear: three joins of `gain`, crossfade off, with no silence or click.
- [ ] AC-9, by ear: the same with the crossfade on and "Off for albums" on. The log side was seen.
- [ ] NFR-3, by ear: the joins of `formats`.
- [ ] AC-5, by ear: the volume of the song does not change when shuffle is turned on and the position moved.
- [ ] AC-8 and NFR-5, **phone locked**: `cut` played with the app closed from recents and the phone locked; the third
      song is heard and the log shows no crash.

### 021 Sorting

Checked on 2026-12-26 on Soundwave, driven over `adb`.

- [ ] AC-6 and NFR-3: Albums by year with the SD card taken out and put back. Songs already missing were seen greyed in
      their place.
- [ ] REQ-12: the order after a restart of the phone. Closing the app from recents was seen.
- [ ] What TalkBack says on the sort button and in its menu.

### 005 Library folders

- [ ] AC-3: the restart. Closing and opening the app was seen.
- [ ] AC-6: with Folders open, the user ejects the SD card (Article XV). Its folder shows "Unavailable" within 5 seconds;
      with the card back, it returns to "Connected" by itself.
- [ ] AC-7 and AC-12: clearing the access from Android's settings.
- [ ] AC-8: renaming with Android's Files app. Renaming with `bin/adb shell mv`, and back, was seen.
- [ ] Clean up, by the user (Article XV): remove the empty test folder from Blaster and delete `Music/BlasterTest` from the phone's internal
      storage.

### 006 Library scan

- [ ] AC-6: the SD card ejected during a scan, as in 005.
- [ ] AC-12: whether a cut is heard. The song advanced in real time while the scan ran and the lists were scrolled.
- [ ] Clean up: take `blaster-test` off Blaster's folders if it is still listed. It was deleted from the SD card on
      2026-12-26.

### 007 Library views

- [ ] AC-6: whether the scroll is smooth to the eye, on a release build. On Soundwave, which is a debug build, half the
      frames of Tracks took more than 12 to 17 ms. The list scrolled from the start to its middle, and a song there
      sounded in under a second.
- [ ] AC-7: eject the SD card while one of its songs plays, from the settings, by hand and with the phone locked.
- [ ] AC-8: with the card out, its music is greyed and does nothing; with the card back, it recovers.

### 008 Playlists

- [ ] AC-9: needs the SD card out.
- [ ] AC-2: that the keyboard does not hide Create in landscape.
- [ ] NFR-5: a playlist of 1,000 songs, dragging included.

### 009 Radio

- [ ] AC-7: needs the SD card out.
- If radios feel short, lower the threshold of `Radio.kt`.

### 010 Player

- [ ] AC-6: the widget's buttons. On a fresh install there was no mini player, but the skeleton of Player cannot be
      reached: Player is no longer a section, and Now playing opens only from a song. The criterion needs an update.
- [ ] AC-8: a call.

### 011 Widget

Checked on 2026-12-27 on Soundwave over Wi-Fi. T012 stays open for these.

- [ ] AC-6 and `002` AC-15: with no song in the widget and Soundwave closed, change the system theme; the widget changes
      with it.
- [ ] AC-2: restart the phone; the widget draws.
- [ ] AC-9 (BUG-5, BUG-6), with the next version installed: place Blaster's widget, see it draw, and tap previous, play
      and next.
- [ ] Not a criterion: by eye, that the moving title does not stutter or jump where it starts again.
- The widget added for the check was removed: add it again to use it.

### 012 MP3 support

- [ ] The release APK with MP3 (`blaster-v0.apk`) was built on 2026-12-24 and never run on a phone.

### 013 FLAC support

- [ ] T011 and T012, by ear: that a FLAC sounds clean, and that `gain.flac` is quieter than the same song without gain
      (the log shows -11.52 dB, volume 0.27). The test files are in `~/blaster-flac-test`, outside the repository.
      The phone plays a 96 kHz FLAC: it is not skipped.
- [ ] T013 and T014: close the feature once those two hold.

### 014 M4A support

- [ ] AC-5: with M4A files really downloaded from YouTube. Files made with `ffmpeg` (AAC, and a fragmented one) were
      scanned, and the AAC one plays, seeks and shares a queue with Opus, MP3 and FLAC.

### 015 Favorites

- [ ] AC-6: the restart. Closing from recents was seen.
- [ ] AC-7: needs the SD card out.
- [ ] NFR-6: 1,000 songs.

### 016 Mixes

- [ ] AC-4: needs the SD card out.
- [ ] AC-11: whether it scrolls smoothly to the eye, on a release build. On Soundwave the rows came with the opening
      and the mixes about 2 seconds later; 1 of every 5 frames was late.
- [ ] NFR-1: the restart. What was heard came through a wiped library.
- [ ] Artist of the day, seen changing from one day to the next; its test stands for it.
- [ ] On repeat needs ten songs heard three times in thirty days, so days of use; its test stands for it.
- [ ] Not heard in a while cannot appear before 90 days of use; its test stands for it (REQ-12).

### 017 Crossfade

- [ ] AC-2: by ear, that the first song fades out; and the widget. Seen: both sounded for 8 s, and the app and the
      notification showed the second.
- [ ] AC-4 and AC-7: need a restart. Turning the crossfade off and on kept its 8 s.
- [ ] AC-8: a call during a crossfade; also headphones unplugged and another app (NFR-3). Pausing and going on was seen.
- [ ] AC-10: needs the SD card out.
- [ ] REQ-7: previous during a crossfade. Next was seen.
- [ ] NFR-7: the media notification stays put during a crossfade, with the app closed.

### 018 External controls

- [ ] AC-1 and AC-2: the user saw the watch's buttons work on 2026-12-25, before the pass, and the log no longer said
      that Xiaomi's app does not exist. Repeat them with the widget in sight.
- [ ] AC-3: take the access to notifications away from Xiaomi's app: the watch must not control Blaster; give it back
      and it does.
- [ ] AC-4 with real headphones, and AC-5, play from the watch: with Blaster closed. The same with `adb`'s play key was
      seen on 2026-12-27.
- [ ] AC-6: the widget. In the app the song was there, paused, at its position.
- [ ] AC-7: the restart, and then play without opening the app. After its process ended, a shuffled playlist kept its
      order and a radio went on adding songs.
- [ ] AC-8: needs the SD card out.
- [ ] AC-9: with headphones, on a new install with nothing played: nothing of Blaster's sounds.
- [ ] REQ-8: a play during a first scan, whose queue is not ready in 8 seconds, is dropped.
- [ ] NFR-5: with the music paused, reconnecting the headphones does not make it play, **also with Blaster closed**,
      which since 2026-12-27 a play can start. Seen by the user on 2026-12-26: connecting Bluetooth headphones while a
      song plays moves the sound to them and does not stop it.
- [ ] `UnnamedSender.kt`: the watch and headset buttons with it, and Blaster, the release build, which has not been
      installed with it.
- [ ] Not a criterion: press next and pause on real headphones, wired and Bluetooth, with the phone locked and its
      screen off. `input keyevent MEDIA_NEXT` made Android end the app three times on 2026-12-26 ("Input dispatching
      timed out", `LockScreenActivity` "does not have a focused window"). It is probably an effect of `adb`: Android
      hands an injected key to the window in front even with the screen off, and a real one goes to the media session.

### 019 Home screen

- [ ] AC-1, with REQ-1 as changed on 2026-12-26: the song playing is not in Recently played; it enters when it ends or is
      left past its half; a skipped one does not. The criterion is ticked for the rule before.
- [ ] AC-7: needs the SD card out.
- [ ] AC-11: the restart. Closing from recents and ending the process were seen.
- [ ] NFR-2 and NFR-3: that Home scrolls with no stall, and that a scan does not move it.
- AC-10 is out of date since 016, which replaced the made-up mixes.

### 025 Cover fade

Checked on 2026-12-26 on Soundwave over Wi-Fi, from screen recordings. T006, T007 and T009 stay open for these.

- [ ] AC-3, **phone locked**: with Settings, Lock screen set to Blaster and the crossfade on, the two covers mix there.
      Now playing and the mini player were seen.
- [ ] AC-8 and NFR-3: with Android's animations off, the cover changes at once.
- [ ] By eye: no change blinks, and a long fade does not stutter beside the visualizer.
- [ ] NFR-4, **phone locked**: change song with the screen off; on again, the cover is that of the song that sounds.

### 026 Playback tests

Checked on 2026-12-27 on Soundwave over Wi-Fi, with the volume at zero.

- [ ] AC-9, by ear: an album, a shuffled playlist with the crossfade on and a radio sound as before.

### 028 Visualizer

Checked on 2026-12-26 on Soundwave over Wi-Fi. T006, T010, T012 and T015 stay open for these. BUG-1
and BUG-2 were closed on 2026-12-27: the user saw the bars move smoothly.

- [ ] AC-6, by ear and eye: a song with clear beats, on the speaker and then on Bluetooth, the bars neither lead nor lag.
- [ ] AC-1, **phone locked**: with Settings, Lock screen set to Blaster, the bars move there.
- [ ] AC-8, **phone locked**: screen off for a minute and on again; the music never stops, the bars come back, and the log
      shows the analysis stopping and starting once each.
- [ ] AC-9: in the dark theme the text of a row with bars reads. The light theme was seen.
- [ ] Not a criterion: if the battery matters, `bin/logcat` shows "Spectrum: not analysing" after scrolling the playing row
      out of sight. Twice it did not show, and 12 later tries did.

### 029 Section memory and playing in place

Checked on Soundwave over Wi-Fi on 2026-12-26. T008, T009 and T010 stay open for these.

- [ ] AC-9 and REQ-4: lock and unlock with an album open in Library (phone locked). Another app, turning the phone and
      closing from recents were seen.
- [ ] AC-17: play from the widget after swiping the mini player away, on both sides. No widget was on the home screen;
      a media key brought the song and the mini player back.
- [ ] T008, step 8: open Blaster from the widget with an album in view. The notification was seen; the widget's intent
      was only imitated with `am start`.
- [ ] AC-12 and NFR-2: need the SD card out.
- [ ] NFR-5: by eye, that returning to a section shows no stall.

### 022 Search

Checked on Soundwave over Wi-Fi on 2026-12-26. T006, T009 and T011 stay open for these.

- [ ] REQ-10, **phone locked**: lock and unlock with a search open. Another app, turning the phone and Now playing were
      seen.
- [ ] AC-8 and NFR-2: need the SD card out. Songs already missing were found, greyed. That the music of a removed folder
      is not found was not tried.
- [ ] AC-9 and NFR-1: by eye, that the letters appear with no delay when a word is typed quickly.

### 023 Settings screen

Checked on Soundwave over Wi-Fi on 2026-12-26. T006 stays open for this.

- [ ] AC-7 and REQ-6: with the SD card out and an unread file on it, neither the count beside Errors nor the list has it.

### 024 Export playlists

Checked on Soundwave over Wi-Fi on 2026-12-26: the share sheet, the content of the copy (read with `run-as`), closing
the sheet with music playing, and the dimmed button. Nothing was sent to any app. T006 stays open for these.

- [ ] AC-2: send the copy to a real app and open it there.
- [ ] AC-4: export with the SD card out and a playlist with songs on it. A file deleted from the card was in the copy,
      with its title, artists and album.

### 035 Import a copy

Checked on 2026-12-28 on Soundwave over Wi-Fi, with made-up songs in `music dev`: AC-1 to AC-9, 2,000 songs in 294 ms, and the
process ended with the picker open.

- [ ] AC-10: with the SD card out, import a copy whose songs are on it. They come in greyed, the notice does not count them as not
      found, and they recover when the card is back.
- [ ] NFR-7 and REQ-3: in Blaster, with the whole library, import a copy kept in Drive or sent by WhatsApp. It takes less than
      3 seconds (`bin/logcat` says the milliseconds), and Import is dimmed while it runs.

### 031 Store readiness

Checked on 2026-12-28 on Soundwave over Wi-Fi and on the emulator with Android 11 and 17.

- [ ] Not a check: whoever never chose a lock screen now gets the system's. Choose Blaster's again in Settings, Lock
      screen, if you want it.
- [ ] REQ-1, on a phone with Android 17: play from headphones and from the watch with Blaster closed.
- [ ] REQ-4, on two phones with Android 12 or later: a transfer from one to the other brings the playlists, Favorites and
      settings, and no history.

### 032 Battery saver

Checked on 2026-12-28: Shuffle in an album's options on Soundwave, and the battery saver on the emulator with Android 11.

- [ ] AC-1 to AC-5 by eye with the phone's own battery saver (Article XV), turned on and off while a song plays: Now playing
      (the bars go and come back, the cover changes with no fade) and the widget's long title (still, then moving).
      `bin/adb shell settings get global low_power` says 1 while it is on; if it says 0, the phone's saver does not tell
      Android's.

### 030 Spanish translation

The user changes the phone's language (Article XV).

- [ ] AC-1 to AC-7 and AC-9 to AC-10 (tasks T010 to T012), and AC-8's two counts, in Folders and About.
- [ ] AC-11, **phone locked**: "Deslizá para desbloquear".
- [ ] Before them, add Soundwave's widget, and put `zz-030-untagged.mp3`, a song with no tags, in `music dev` on the
      SD card (deleted from `Music` on 2026-12-27), add that folder to Soundwave and leave a paused queue that
      holds it. Left on Soundwave: the playlist "Favoritos" with two songs and two Favorites.
- [ ] After them, delete that file and the playlist "Favoritos" (tasks T012).

### 033 Genre options

Checked on 2026-12-28 on Soundwave over Wi-Fi, and on the emulator with Android 11 (no folders, and a genre with nothing
available). On Soundwave the radio of the largest genre (Rock, 2,197 of 5,941 songs) started in 179 ms.

- [ ] Not a criterion: listen to the radio of some genres of your own library, a wide one and a small one, to tell
      whether it brings other music that goes with them.

### 034 Queue controls

- [ ] NFR-2, **phone locked**: with the app closed from recents and the phone locked, the queue still goes on as
      "When the queue ends" says. Seen with the app closed and the phone unlocked.
- [ ] A restart with Repeat the queue chosen: it is still chosen. Seen after ending the process.
- [ ] By ear: nothing cuts on a drop in the queue, nor at the join with a brought album.
- [ ] REQ-11: tapping a greyed song in the queue does nothing.

### 036 Playlist covers

Checked on 2026-12-28 on Soundwave over Wi-Fi, with made-up songs in `music dev`: AC-1 to AC-10, and, with the saved pictures,
AC-1 to AC-7, AC-11 to AC-16 and AC-20.
On 2026-12-29, AC-21 and AC-22, with test songs.

- [ ] NFR-1: on a release build, by eye, that Home, Playlists and a long playlist open and scroll with no stutter. On the debug
      build the frame counts of Home and Playlists were no worse than before the pictures.
- [ ] AC-17 and NFR-4, by ear: the music does not cut while the pictures are made for the first time (after clearing Soundwave's
      cache, or with new playlists).
- [ ] AC-19 and REQ-13, by eye: that the change to the saved picture is not noticed. Frame by frame there was no blink, gap, shift
      or other colour, but the edges of a small cover are a little smoother in the saved picture than in the pieces.
- [ ] REQ-4 and REQ-8: take the SD card out; the covers of the playlists do not change, and those of the mixes are made of the
      songs each mix still holds.
- [ ] REQ-14: turn the phone on Home and on Playlists with no pictures saved; every cover is there with no wait. The order in the
      log was read on Home, upright.
- [ ] Not a criterion: your own playlists and Favorites by eye. On a red cover the red heart is hard to see.

### 037 Eye candy

Checked on 2026-12-28 on Soundwave over Wi-Fi with made-up songs in `music dev` (Now playing in both orientations, the page,
the frame counts; again that day for the new way of the comet, with covers of four squares, one colour and many), and on the emulator with Android 11 (the battery saver, the animations, the widget, Blaster's lock screen).

- [ ] AC-1 and AC-8, **phone locked**: with Settings, Lock screen set to Blaster, the comet crosses there, and with Visualizer off
      there are no bars. Seen on the emulator, in both themes.
- [ ] AC-13: Blaster's lock screen in landscape, with auto-rotate on. Seen on the emulator.
- [ ] AC-2, in the **light theme**: the glow of the tip through the cover, at 80% since 2026-12-29. That day the comet all over the
      screen was seen on Now playing in the dark theme, in both orientations; not on Blaster's lock screen.
- [ ] AC-1 and NFR-5, by eye: that the comet looks as in the sketch, over your own covers, and that the text reads with it under
      it, in both themes. Over a white part of a cover in the light theme it is grey.
- [ ] AC-1 and AC-16, by eye, over your own covers: that the way follows the colours. Straight and curved ways were seen with
      three test covers only.
- [ ] NFR-2, by eye: that the bars and the scroll do not suffer. The frame counts with the comet were as without it.
- [ ] AC-6 with the phone's own battery saver (Article XV): the comet leaves and the bars fall, and both come back.

### 038 M3U8 playlists

Checked on 2026-12-28 on Soundwave over Wi-Fi with made-up songs and playlists in `music dev`, since deleted. No exported
file was sent to another app.

- [ ] AC-9: place an exported playlist in the root of the storage that holds the music and open it with VLC.
- [ ] REQ-12 and AC-14: send a playlist through WhatsApp and mail, and open one received there.
- [ ] NFR-10 with the whole library: 2,000 entries took 340 ms with 27 songs.
- [ ] The three playlists of VLC, imported into Blaster itself.
- [ ] T013: add the widget and check that tapping it opens the one Soundwave there is (`singleTask`).

### 039 Home refresh

Checked on 2026-12-29 on Soundwave over Wi-Fi: AC-1, AC-2, AC-3, AC-7 (with a YouTube video), AC-10, AC-15, AC-18, the headphones' play key while
waiting, a wait of 15 minutes with the app closed, and swiping the mini player away while waiting (REQ-7). The log gave
400 and 800 ms from the app and the notification, only with their switches on. The user chose not to do the ones by hand.

- [ ] AC-4: vibrate and silent while music plays.
- [ ] AC-5 and AC-6: headphones and Bluetooth connected and disconnected while waiting.
- [ ] REQ-13 and AC-12: the fade on output change with real headphones, also from Android's output picker, which may announce nothing.
- [ ] AC-8: a call while waiting.
- [ ] AC-9: two days waiting.
- [ ] AC-11 from the widget: add the Soundwave widget, pause and play from it with the fades on.
- [ ] AC-11, AC-13 and AC-14, by ear: that the fades are smooth, that nothing jumps, and that nothing comes out of the speaker.
- NFR-1 on Android 17: with the app closed, the wait is lost after 10 minutes (emulator, 2026-12-29). The system stops the
  service, and turning the volume up does nothing; reopening brings the queue back paused. Android 11 is not affected. It
  stays so unless the user asks to change it.

### 041 Sleep timer

Checked on 2026-12-30 on Soundwave over Wi-Fi, in the dark theme: AC-3, AC-4, AC-8, AC-9, AC-10 and what `adb` can see of AC-1, AC-2 and
AC-5. Both lock screens were seen on the emulator with Android 11, and a time ending with the app closed and the screen off on Android 11
and 17. T009 to T012 stay open for these.

- [ ] AC-1, AC-2 and AC-5, by ear (T011): the fade at the end of a time and the level on play; with the crossfade on, that nothing of the next
      song is heard; and that nothing cuts when a choice is made, changed or turned off, also in the last seconds of a song.
- [ ] AC-6 and AC-7, **phone locked** (T012): 15 minutes with the app closed, what is left seen on both lock screens, and the artist alone on
      the card at the end. With it, NFR-1.
- [ ] AC-11: the light theme on the phone (the theme is a setting of the phone), and the sheet in Spanish there.
- Not criteria: NFR-2 (nothing works while what is left is not seen) was only read in the code; NFR-4 after a real restart.
- On Android 11 a long artist name cuts what is left off the system's card. It stays so unless the user asks.
- In Spanish, "Esta canción" beside the moon cuts the title of Now playing to "Sonando aho…" (seen on the emulator with Android 17). It
  stays so unless the user asks.

### 042 Smart playlists

Checked on 2026-12-30 on Soundwave over Wi-Fi, in the dark theme and in English, and on the emulator with Android 11 for the light theme,
Spanish, the update over the version before and Android's backup. Every criterion holds. T022 and T026 stay open for these.

- [ ] REQ-12: take the SD card out with a smart playlist open: its songs are greyed and do not play.
- [ ] NFR-3, by ear: no music cuts while rules are edited. The log showed no underrun.
- [ ] NFR-1: with the whole library, 20 smart playlists and some 100,000 listens, each count under 300 ms. Only 46 songs were read: 0 to 4 ms.
- [ ] By eye, on a release build: Playlists and Home scroll well.
- [ ] T022: the rules screen and its sheets beside `docs/mockup/playlists.html`, whose working phones did not load in the preview.
- [ ] The light theme and Spanish on the phone, and TalkBack by ear: only its labels were read, on the emulator.
- Not a criterion: in landscape with the mini player, the rules have little room and scroll. It stays so unless the user asks.

### 043 Listening statistics

Checked on 2026-12-30 on Soundwave over Wi-Fi, in the dark theme and in English, and on the emulator with Android 11 for the light theme
and Spanish. Every criterion holds. These stay open.

- [ ] REQ-10: take the SD card out, scan and put it back: the same numbers. Only the unit test covers it.
- [ ] REQ-11: after a wiped library, a song already followed stays so. Not tried.
- [ ] NFR-3, by ear: no music cuts when a scan with the whole library ends. The log showed no underrun.
- [ ] NFR-1 with the whole library: 100,000 listens over 5,941 paths took 41 to 335 ms, but the library held only 27 songs.
- [ ] By eye, on a release build: Statistics scrolls well.
- [ ] The light theme and Spanish on the phone, and TalkBack by ear: only its labels were read, on the emulator.

### 044 Queue editing

Checked on 2026-12-30 on Soundwave over Wi-Fi, in the dark theme and in English, and on the emulator with Android 11 for the 12-hour
format, Spanish and the light theme. Every criterion holds. T017 and T020 stay open for these.

- [ ] T020, by ear and by hand: take out and undo songs during an album, a radio and a crossfade, and hear that nothing cuts; swipe
      holding the phone as usual, and see that it neither goes back nor takes out by accident.
- [ ] NFR-3 and T017, with the whole library: clear Tracks shuffled and undo it, with no stall. The library held 23 songs, and no
      line of the log gives the time it takes.
- [ ] NFR-6, TalkBack: the action that takes a song out, and "∞" read aloud. Not tried.
- [ ] NFR-2 after a restart of the phone: the edited queue and its name come back. Seen only after ending the app.
- [ ] A greyed song with the SD card taken out.

### 045 Audio output

Built and merged on 2026-12-30 with no headphones connected, by the user's decision: the check of REQ-5 is still to be done, and only the user's headphones and ear can do it. Seen on Soundwave over Wi-Fi: the dimmed button with only the
speaker, and the output in the log. Seen on the emulator with Android 11, with a made-up Bluetooth output: the sheet, the lock screen, a rotation and a choice that Android does not obey. **Do the first four before publishing**: if one of the
first two fails, the choice is taken out or becomes Android's own panel, as the user decides (REQ-4).

With Bluetooth headphones connected, by day, since it sounds on the speaker. `bin/logcat` shows "Output: ..., asked ..., given ..., Android uses ...".

- [ ] REQ-5 and AC-4: with a video in another app, choose Phone speaker: only Blaster moves, the video stays on the headphones; then Automatic, and it comes back with no pause (AC-5).
- [ ] REQ-5 and AC-8: with the speaker chosen, the volume keys make the speaker louder and quieter. Not measured; Android 11 may go on changing the volume of the headphones, which would leave no way to turn the speaker down.
- [ ] REQ-5 and NFR-2: which volume the wait of `040` then reads: zero on the headphones must not stop the speaker, and zero on the speaker must make it wait. The fade in on output change too.
- [ ] REQ-5 and AC-9: with the speaker chosen, turn the headphones off: the music goes on, with no pause.
- [ ] AC-1 and T009: connect and disconnect them: the icon changes within 1 second, the sheet shows their name, and unplugged the music pauses. Also with a wired or USB output, if there is one.
- [ ] AC-6: with the headphones chosen, turn them off: the music pauses, nothing sounds on the speaker, and the choice is Automatic.
- [ ] AC-10 and T007: with the sheet open, turn the headphones off: it closes.
- [ ] AC-3: change the output from Android's own panel: the icon follows.
- [ ] AC-2: with the phone locked on Blaster's lock screen, choose the speaker: it moves with no pause and the phone stays locked.
- [ ] T010, by ear: a crossfade with the speaker chosen sounds in one place; an album without gaps and a song of each format sound as before.
- [ ] TalkBack: the name of the output and "disabled" are read on the button. Not tried.
- [ ] The name of a Bluetooth output on Android 17, where no permission is asked: without a name, "Bluetooth".
- [ ] The sheet in Spanish, seen only as texts that `TranslationTest` passes.
- Not a criterion: on the phone, with the sleep timer running, the title of Now playing is cut to "Now playi…" by the new button. The mockup has the same spacing and barely fits. It stays so unless the user asks.

## Loose ends

- [ ] Tasks: those of the pass are ticked only in `012` and `013`. The `tasks.md` of the others still show their phone
      checks and their closing task open.
- [ ] Twelve artists show in Japanese script, as the files carry them. Perceptor's side: its draft spec `179`.
