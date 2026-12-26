---
title: FLAC Support — Tasks
last_updated: 2026-12-26
status: In Progress
---

# TASKS: FLAC Support (`tasks.md`)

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
`app/src/test/java/com/dientuki/blaster/`, the fixtures in `app/src/test/resources/`.

**Before T001**: the code of 012 is committed, since both features change the same files. A fault the
phone finds in 012 is fixed before T004.

The database schema is not touched, so installing T008 keeps the scanned library.

### Group 1 — documents and fixtures, before any code

- [x] **T001** `[docs] [P]` Add `info_format_flac` to the table of texts of spec `002` and raise its
      version (REQ-10, Article XIV).
      *Done when:* the table holds the row with the text `FLAC`.
- [x] **T002** `[docs] [P]` Widen the scope in `docs/discovery.md` to FLAC, noting the date and spec 013,
      and add the entry of 013 to `docs/spec/roadmap.md`.
      *Done when:* the scope names FLAC and the roadmap has its row and its section.
- [x] **T003** `[app] [P]` Make `compilation.flac` and `second_disc.flac` from the two `.opus` fixtures, as
      step 2 of the plan says. The user's library is not opened.
      *Done when:* `ffprobe` shows about five seconds of 16-bit FLAC in each; the first has `ARTISTS`
      twice, `COMPILATION=1`, no gain, and a cover with the SHA-256 that `OpusTagReaderTest` expects;
      the second has four `GENRE`, `REPLAYGAIN_TRACK_GAIN=-6.52 dB` and
      `REPLAYGAIN_ALBUM_GAIN=-7.10 dB`.

### Group 2 — the reader, provable with `bin/test`

- [x] **T004** `[app]` Move what the readers share: `parseComments` and `field` to `tags/VorbisComments.kt`,
      `toR128GainDb` to `tags/ReplayGain.kt`, and split the base64 step from `readPicture` in
      `tags/PictureBlock.kt`.
      *Done when:* `bin/test` passes with no test file changed.
- [x] **T005** `[app]` Write `tags/FlacTagReader.kt`: the walk through the blocks, `readFlacTags` and
      `readFlacComments` (REQ-2, REQ-3, REQ-5, REQ-6, REQ-9, NFR-1 to NFR-4). → T003, T004
      *Done when:* `bin/test` passes `FlacTagReaderTest`, with `compilation.flac` (AC-1),
      `second_disc.flac` (AC-2), the stream left exactly where the audio starts (AC-3) and the
      failures of AC-10; its cases for a file cut inside a dropped block, several pictures, a linked
      picture, and a stream that fails, which must throw; and `TrackGainTest`, where
      `second_disc.flac` gives a volume of about 0.27.
- [x] **T006** `[app]` Add `readFlacDurationMs` to `tags/FlacTagReader.kt` (REQ-4). → T005
      *Done when:* `bin/test` passes the cases of `FlacTagReaderTest` where `second_disc.flac` measures
      within 0.1 s of what `ffprobe` gives, also with its audio removed (AC-3); an ID3 tag in front
      changes nothing; and an unstated length gives none.

### Group 3 — the app

- [x] **T007** `[app]` Add `FLAC` to `tags/SongFormat.kt`, before `MP3`, with `info_format_flac` in
      `strings.xml` and its case in `formatName` of `SongInfoScreen.kt` (REQ-1, REQ-10). → T001, T006
      *Done when:* `bin/test` passes `SongFormatTest`, where `.flac` and `.FLAC` give the format, and
      `InfoRowsTest`, where `compilation.flac` lists its tags under their own names and a mixed album
      gives FLAC and then Opus; and `bin/build` exits 0.
- [x] **T008** `[build]` Run the whole check and install over the app on the phone. → T007
      *Done when:* `bin/test`, `bin/lint`, `bin/build` and `bin/install` exit 0, and
      `grep -rn "import android" app/src/main/java/com/dientuki/blaster/tags` returns nothing (AC-11).

### Group 4 — the phone and the docs

One install covers every check here. The fixtures are not used.

- [x] **T009** `[phone] [P]` Prepare the test files outside the repository, as step 6 of the plan says, from
      copies of the four Daft Punk FLACs of `Music-dev`: the four, `gain.flac`, `cut.flac` and
      `96khz.flac`. With them go some Opus songs, one of them a Daft Punk song converted to Opus, so
      that its album has both formats. The user copies them to a new folder on the phone and does not
      add it to Blaster yet.
      *Done when:* `ffprobe` shows 24 bits and `REPLAYGAIN_TRACK_GAIN=-6.52 dB` in `gain.flac` and
      96,000 Hz in `96khz.flac`; the originals keep their size and date; and the user confirms the
      folder is on the phone.
- [x] **T010** `[phone]` Open the updated app with `bin/logcat` running, before adding the test folder.
      Covers AC-7. → T008
      *Done when:* the library is still there and the log counts the known files as unchanged, not read.
- [ ] **T011** `[phone]` Add the test folder and let it scan; then play. Covers AC-4 and AC-8. → T009, T010
      *Done when:* the user sees its FLAC and Opus songs in Library with cover and length; a Daft Punk
      FLAC sounds clean and dragging the position bar lands where it should; an Opus and a FLAC follow
      each other in the queue; and Folders counts one unreadable file, which the log names as
      `cut.flac`.
      *Seen on 2026-12-25, all but the sound: that a FLAC sounds clean is left for the user to hear.*
- [ ] **T012** `[phone]` Play `gain.flac` and the same song without gain; open the information of a FLAC and
      of the mixed album; and queue `96khz.flac` between two songs. Covers AC-5, AC-6 and AC-9. → T011
      *Done when:* the log shows -11.52 dB for `gain.flac` and the user hears it quieter than the other;
      the song says "FLAC", with its tags under their names, and the album "FLAC, Opus"; and
      `96khz.flac` either sounds or gives "A song could not be played.", with the next song sounding
      after it. Which of the two is written down for T013.
      *Seen on 2026-12-25: `96khz.flac` plays. Left for the user to hear: that `gain.flac` is quieter.*
- [ ] **T013** `[docs]` Update `CLAUDE.md` (the files of `tags`, the fixtures, the current state, that FLAC
      is read) and `docs/pending.md`, with what the phone does with 96 kHz. → T012
      *Done when:* neither says that FLAC is still to be added, and any check still open is in
      `docs/pending.md`.
- [ ] **T014** `[docs]` Walk the acceptance criteria in `spec.md`, tick each box seen holding, and set
      `status: Implemented` on `spec.md` and `plan.md` and `status: Done` here. → T013
      *Done when:* the eleven criteria are ticked, or the ones left are named with what they lack.

After T012 the user removes the test folder from Blaster and deletes from the phone the files T009 put
there, and no others (Article II).

## Blocked

| Task | What blocked it | Needs |
| :-- | :-- | :-- |
| T008 | `bin/test`, `bin/lint` and `bin/build` exit 0 and the grep of AC-11 returns nothing; `bin/install` was not run: no phone connected to `adb` | The phone connected |

A permission, dependency, component or string that the spec does not list always lands here
(the plan's Surface Freeze): it is never added from inside a task.
