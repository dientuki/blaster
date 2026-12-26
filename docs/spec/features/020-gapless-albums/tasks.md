---
title: Gapless Albums — Tasks
last_updated: 2026-12-26
status: In Progress
---

# TASKS: Gapless Albums (`tasks.md`)

## Legend

| Marker | Meaning |
| :-- | :-- |
| `[build]` | The build itself: `bin/`, the Docker image, Gradle files, `gradle/libs.versions.toml`. |
| `[app]` | Kotlin and resources under `app/`, with the tests that prove them. |
| `[phone]` | A check only the user can do on the phone: install, tap, look, listen. Claude prepares it (`bin/build`, `bin/install`) and states exactly what to check; the user reports the result. |
| `[docs]` | Prose only: `CLAUDE.md`, `docs/`, the feature's own files. |
| `[P]` | Independent of the other `[P]` tasks in the same group: may be done in any order. |
| `→ Tnnn` | Blocked by that task. |

Exactly one tag per task. A task is one coherent change that can be finished **and verified** on
its own; a task that cannot be checked off without also doing another is scoped wrong. An `[app]`
task owed a test under Article IX includes that test: the code and the test that proves it land
together.

## Tasks

The code is in `app/src/main/java/com/dientuki/blaster/`, the tests in
`app/src/test/java/com/dientuki/blaster/`. No task is `[build]`: neither the image, nor Gradle, nor a dependency
changes. `bin/install` installs the debug build, `com.dientuki.blaster.dev`, and every phone check is about it.

The two halves do not depend on each other: the **end of an Opus song** is T001 and T003 to T005, and the
**album gain** T006 and T007. If T001 leaves the first for later, the second goes on: T008
and T012 then wait only for T007, and T009 is left for later.

### Group 1 — before any code

- [x] **T001** `[phone]` Measure how many of the user's Opus songs declare filler. The number decides; nobody is asked.
      1. The phone is connected, with the SD card in.
      2. Claude reads, with `bin/adb exec-out`, the last 128 KB of about 300 `.opus` songs picked at random over many
         albums. It only reads: nothing is written, moved or deleted on the phone.
      3. Claude reports how many declare filler, the smallest, middle and largest, and which albums they are in.

      *Done when:* the numbers are written here. With at least 5% declaring filler, T003 to T005 are built. With fewer,
      T003 to T005 and T009 stay open, with AC-1, AC-2, AC-4 and AC-7 to AC-9, and go to `docs/pending.md` with the
      numbers. That is not a block: the album gain is built and merged, and the specs stay `Approved`.

      Measured on 2026-12-26: 5,945 songs in 440 albums, sample of 300. 21 declare filler (7%), none is unknown, the
      other 279 declare 0. Smallest 8, middle 648, largest 669 samples (13.9 ms). One each in 21 albums, among them
      *Yoake no Ashioto* (solua), *Idea* (eufonius), *NOIR blanc dans* (Yuki Kajiura), *Best of the Beast* (Iron Maiden)
      and seven by The Seatbelts. Both halves are built. The fixture of T003 is from `01 Yoake no Ashioto.opus`.
- [x] **T002** `[docs]` Point specs `010` (REQ-1 and "Levelling by album") and `017` (REQ-9 and "Gapless playback") to
      spec `020` (REQ-9). If T001 leaves the Opus half for later, "Gapless playback" in `017` stays. → T001
      *Done when:* neither spec says anything `020` contradicts, and their `last_updated` is that day's.

### Group 2 — pure Kotlin

- [x] **T003** `[app]` Add the fixture `app/src/test/resources/real_end.opus`: the header pages of a song that declares
      filler and its last seconds, copied page by page so its end is the original. The song comes from T001.
      The original is only read. → T001
      *Done when:* the file is a few seconds long, `ffmpeg` decodes it, and the filler it declares, counted with
      `ffmpeg` and not with Blaster's code, is written in the commit message.
- [x] **T004** `[app]` In `tags/OpusDuration.kt`, write `readOpusFiller`, sharing with the length the search of pages
      (REQ-1, REQ-2, REQ-3). → T003
      *Done when:* `bin/test` passes `OpusDurationTest`: `real_end.opus` gives the number of T003; `compilation.opus`,
      `second_disc.opus` and `r128.opus` give 0; a copy cut short, one with no end mark and one whose end would
      remove its whole last page give `null`; one with a packet split between its last two pages is counted right;
      and the lengths tested before are the same (AC-1, AC-2).
- [x] **T006** `[app]` Give `Song` an `albumGainDb` in `Library.kt`, filled in `LibraryBuilder.kt` only when every song of
      the album has one; write `gainOf` in `TrackGain.kt`; and take `albumInOrder` out of `Crossfader.kt` into
      `MediaConnection.kt`, used by both (REQ-4, REQ-5, REQ-6, REQ-8). → T002
      *Done when:* `bin/test` passes `LibraryBuilderTest`, where one song without album gain, also an unavailable one,
      leaves its album without, and songs with no album never get it; and `TrackGainTest`, where `r128.opus` gives
      volume 1 in its album in order and about 0.30 shuffled or in a playlist, and a song of another album keeps its
      track gain (AC-3). `CrossfadeTest` passes unchanged.

### Group 3 — playback

- [x] **T005** `[app]` Write `OpusEndExtractor.kt`, which reads the end of the file before Media3 does and adds the filler
      to the `Format`, and use it in `sources()` of `PlaybackService.kt`; log what each Opus file declares (REQ-1,
      NFR-4, NFR-6). → T004
      *Done when:* `bin/build`, `bin/test` and `bin/lint` exit 0, and only Media3's Ogg reader is wrapped.
- [x] **T007** `[app]` Make `TrackGainProcessor.kt` level by `gainOf`, keep its choice while the same `periodUid` sounds,
      and log the gain as "album" or "track"; give each player of `deck()` its own answer to which album is in
      order (REQ-4, REQ-7, NFR-2, NFR-6). → T006
      *Done when:* `bin/build`, `bin/test` and `bin/lint` exit 0, and `git diff` shows no change of this feature in
      `app/schemas/`, the manifest or `gradle/`.

### Group 4 — the phone, in one install

- [x] **T008** `[phone]` Prepare the test music and install. Claude makes copies on the computer, outside the repository: an
      album whose files all carry an album gain different from their track gains; the same album, under another name,
      with one file without it; and an Opus file cut short. The user chooses the new folder on the phone for them.
      Then `bin/install`. → T005, T007
      *Done when:* Blaster lists the test albums after a scan, and the log names no crash. The library that was there
      is the same.
- [ ] **T009** `[phone]` Check the joins, with the crossfade off and `bin/logcat` running. → T008
      1. An Opus album that runs on and declares filler, from its detail: listen to three joins. No silence or click
         that the record does not have, and the log shows the filler of each song (AC-4).
      2. Move an Opus song to its last second: it ends, the next one starts, and the position never passes the
         length (AC-7).
      3. An MP3, a FLAC and an M4A in one queue play and join as before (NFR-3).
      4. Crossfade on and "Off for albums" on: the album joins as in 1, and two songs of a playlist crossfade (AC-9).

      *Done when:* the user confirms the four.
- [ ] **T010** `[phone]` Check the album gain, in the same install. → T008
      1. The test album with every album gain, in order: the log says "album" for each song. Halfway through one, turn
         shuffle on and then move the position: its volume does not change, and the next song says "track" (AC-5).
      2. The one with a file without album gain, in order: the log says "track" for all that have it (AC-6).
      3. The first one with the crossfade on and "Off for albums" off: each song keeps its level while both sound (NFR-2).

      *Done when:* the user confirms what is heard, and Claude the log.
- [ ] **T011** `[phone]` Check the failure, in the same install: a queue with a good song, the Opus cut short and another good
      one, with the app closed from recents and the phone locked (AC-8, NFR-5). → T008
      *Done when:* the third song is heard and the log shows no crash. Then the user removes the test folder from
      Blaster, and Claude deletes from the phone only the files of T008.

### Group 5 — docs

- [x] **T012** `[docs]` Update `CLAUDE.md`: `OpusEndExtractor.kt` in the table, what `TrackGain.kt` and the fixtures now
      hold, and the state of the feature; and add its open checks to `docs/pending.md`. → T005, T007
      *Done when:* both describe the code as it is, and say that the album gain changes nothing heard until files
      carry one or spec `004` is built.
- [ ] **T013** `[docs]` Run `bin/build`, `bin/test` and `bin/lint`, and compare the merged release manifest (AC-10). Walk the
      acceptance criteria in `spec.md`, tick each box seen holding, set `status: Implemented` on `spec.md` and
      `plan.md` and `status: Done` here, and take the feature out of `docs/pending.md`. → T009, T010, T011, T012
      *Done when:* every box is ticked, or what is left is in "Blocked" and the feature stays open.

## Check of 2026-12-26

Over `adb`, on Wi-Fi. The test files went in `Music/BlasterTest020`, inside the folder Blaster already had, so no folder
was added; they, and the test playlist, were removed afterwards. Copies stay on the computer, in
`~/blaster-gapless-test/`.

- **T009**: the position stays within the length (AC-7); MP3, FLAC and M4A play in one queue; the crossfade joins as
  REQ-6 of spec `017` says. Open: listening to the joins.
- **T010**: the log shows what AC-5, AC-6 and NFR-2 ask, also after the app was stopped and the album queue came back.
  Open: hearing the levels.
- **T011**: with the phone unlocked, the queue played past the cut file. Open: the phone locked.

## Blocked

| Task | What blocked it | Needs |
| :-- | :-- | :-- |

A permission, dependency, component or string that the spec does not list always lands here
(the plan's Surface Freeze): it is never added from inside a task.
