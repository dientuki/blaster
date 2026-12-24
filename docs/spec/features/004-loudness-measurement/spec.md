---
title: Loudness Measurement
spec_version: 0.1.0
created_at: 2026-12-24
last_updated: 2026-12-24
status: Draft
---

# SPEC: Loudness Measurement (`spec.md`)

## Context & Goal

Albums are recorded at different levels, so mixed listening means reaching for the volume. In eight
songs of the user's library measured on 2026-12-24, the loudest and the quietest were almost 10 dB
apart. The Opus standard answers this with the R128 gains, which the 003 reader returns, but none of
the library's 5,941 files carried them: Perceptor does not write them.

This spec makes Blaster measure the songs that lack them. Measuring means decoding a whole song. It
took 1.8 seconds per song on average on one core of the user's laptop, about 3 hours for the
library, and a phone will need longer. So it happens out of sight, while the phone is locked and
charging, over as many nights as it takes. The files are never touched: the results live in
Blaster's database.

`docs/discovery.md` lists honouring the R128 gains a file carries, not calculating them. By the
user's decision on 2026-12-24 this **widens the scope**, and that document now lists it. Also by the
user's decision, it only measures: 010 is the spec that levels the volume with the gains. It needs
the library in Room (006) and real music playing (010), so it is built after them.

## Requirements

### Functional Requirements

- [ ] **REQ-1 (What is measured)**: Every available song in the library whose file has no
      `R128_TRACK_GAIN` must end up measured, whatever folder it came from. A song whose file
      carries that tag is never measured, and the tag is what counts.
- [ ] **REQ-2 (When)**: Background measuring must run only while the phone is both locked and
      charging. It must start by itself, without opening the app, also after a reboot.
- [ ] **REQ-3 (Stopping)**: Unlocking or unplugging the phone must stop it. It carries on by itself
      the next time both conditions hold, without measuring again the songs already done.
- [ ] **REQ-4 (While music plays)**: It must keep measuring while Blaster is playing music, as long
      as the phone is locked and charging.
- [ ] **REQ-5 (Result)**: Each song must get its loudness by the EBU R128 standard, over the whole
      song, and the track gain that follows from it, with the same meaning as `R128_TRACK_GAIN` in
      RFC 7845. An album gain must be available once all the album's songs are measured.
- [ ] **REQ-6 (Changed files)**: When the scan finds that a file changed, its measurement must be
      discarded and the song measured again if it still lacks the tag.
- [ ] **REQ-7 (Invisible)**: It must show nothing: no screen, no setting, no notification.
- [ ] **REQ-8 (Learning while listening)**: A song without a gain that is played from beginning to
      end must be measured from that playback, with no second decoding, whether or not the phone is
      locked or charging. Pausing does not spoil the measurement; a song that was skipped or
      sought through is left for the background.

### Non-Functional & Operational Requirements

- [ ] **NFR-1 (Prompt start)**: It must start within 20 minutes of the phone being locked and
      charging. Android wakes a closed app only at intervals, so an instant start is not promised.
- [ ] **NFR-2 (Prompt stop)**: It must stop within 5 seconds of the phone being unlocked or
      unplugged, losing at most the song in progress.
- [ ] **NFR-3 (Playback first)**: Measuring must never cause a cut or a stutter in the music.
- [ ] **NFR-4 (System limits)**: Android may end the work at any moment. Each result must be saved
      as soon as its song is done.
- [ ] **NFR-5 (Bad files)**: A song that cannot be decoded to the end must be marked as not
      measurable, skipped, and tried again only if its file changes. It must not hold up the rest.
- [ ] **NFR-6 (Removed card)**: A song that becomes unavailable while waiting or being measured must
      be left pending, not marked as failed, and must keep any result it already has.
- [ ] **NFR-7 (Read-only)**: No result is ever written to a music file (Article II).
- [ ] **NFR-8 (Followable)**: Each song measured, skipped or failed, and each start and stop, must
      leave a line in `bin/logcat`, since nothing shows on screen.

## Android Surface Delta

| Kind | Change | Article |
| :-- | :-- | :-- |
| Permission | None new. `WAKE_LOCK` (001) and `RECEIVE_BOOT_COMPLETED` (002) are already there | III, IV |
| Component | None of our own. The work runs in the components WorkManager already merges in through Glance (002) | VII |
| Dependency | `androidx.work:work-runtime-ktx` declared directly: Glance already brings WorkManager into the APK, and it is what survives a closed app and a reboot. Its `ACCESS_NETWORK_STATE` stays removed | III, IV, X, XIII |
| Minimum API | None above 30 | IV |

The loudness calculation adds no library: it is written in pure Kotlin so it can be tested on the
JVM.

## User-Facing Text

None (REQ-7). A song that cannot be measured is not an error the user has to act on.

## Data Model Changes

| Entity | Change | Nullable / default | Survives an upgrade? |
| :-- | :-- | :-- | :-- |
| `track` (created by 006) | Gains read from the file, track and album | Nullable | Wiped (Article VIII on hold) |
| `track` | Measured result, with what the album gain needs | Nullable | Wiped (Article VIII on hold) |
| `track` | Measuring state: pending, measured, not measurable | Pending | Wiped (Article VIII on hold) |

While the hold lasts, wiping the database means measuring the whole library again.

## Acceptance Criteria

- [ ] **AC-1**: `bin/test` passes tests with the reference signals of EBU Tech 3341: a stereo 1 kHz
      tone at -23 dBFS measures -23 LUFS within 0.1, and stays there with quieter passages before
      and after it.
- [ ] **AC-2**: Given five songs without gains, when the phone is locked and charging for long enough,
      then `bin/logcat` shows a track gain for each, within 0.5 dB of what `ffmpeg` calculates for
      the same files on the computer.
- [ ] **AC-3**: Given the app swiped away, when the phone is locked and plugged in, then measuring
      starts within 20 minutes; the same holds after a reboot, without opening the app.
- [ ] **AC-4**: Given measuring in progress, when the phone is unlocked, and in a second try
      unplugged, then the log shows it stopping within 5 seconds; when both conditions hold again,
      then it continues with the songs left and repeats none.
- [ ] **AC-5**: Given the phone unlocked and charging, or locked and not charging, when 30 minutes
      pass, then nothing is measured in the background.
- [ ] **AC-6**: Given music playing with the phone locked and charging, when several songs are
      measured, then no cut is heard.
- [ ] **AC-7**: Given `r128.opus` (003), whose file carries `R128_TRACK_GAIN`, in the library,
      when all the others are measured, then the log never shows that song being measured.
- [ ] **AC-8 (failure)**: Given a song whose file is cut short or damaged, when its turn comes, then
      the log marks it as not measurable, the next song is measured, and it is not tried again the
      next night.
- [ ] **AC-9 (failure)**: Given measuring in progress on the SD card, when the card is taken out,
      then the app does not crash and those songs stay pending; with the card back, they are
      measured.
- [ ] **AC-10**: Given a song without a gain, when it is heard to the end with the phone
      unplugged, then the log shows it measured; when another is skipped halfway, then it is not.
- [ ] **AC-11**: `bin/build`, `bin/test` and `bin/lint` exit 0, and the merged release manifest gains
      no permission.

## Out of Scope

- **Adjusting the volume with the gains.** The user wants this spec to measure only. 010 takes
  it, for the gains in the files and the measured ones alike.
- **Writing the gains into the files.** Article II: the music is read-only.
- **Measuring in Perceptor.** It would do it once, on the server, for every player. If it ever writes
  the tags, REQ-1 already makes Blaster use them and stop measuring those songs.
- **Showing progress or an on/off switch.** The user chose to keep it invisible; adding either means
  changing spec 002 first (Article XIV).
- **Measuring on battery or with the phone in use**, apart from REQ-8.
- **Other formats.** Blaster plays Opus only.
