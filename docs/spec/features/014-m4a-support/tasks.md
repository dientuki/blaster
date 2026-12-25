---
title: M4A Support — Tasks
last_updated: 2026-12-24
status: In Progress
---

# TASKS: M4A Support (`tasks.md`)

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

012 is committed. 013 is being built in this same working copy and changes the same files: it is
finished and committed before T001. It already moved ReplayGain to `tags/ReplayGain.kt`.

The database schema is not touched, so installing T011 keeps the scanned library.

### Group 1 — documents and fixtures, before any code

- [x] **T001** `[docs] [P]` Change spec `002` as REQ-12 says: `info_format_m4a` in the table of texts and
      the names of an M4A's tags in REQ-52; raise its version (Article XIV).
      *Done when:* spec `002` holds the text and says how an M4A's tags are named.
- [x] **T002** `[docs] [P]` Widen the scope in `docs/discovery.md` to M4A, noting the date and spec 014, and
      add the entry of 014 to `docs/spec/roadmap.md`.
      *Done when:* the scope names M4A and the four codecs, and the roadmap has its row and its section.
- [x] **T003** `[app] [P]` Make `compilation.m4a`, `second_disc.m4a`, `fragmented.m4a` and `lossless.m4a`,
      as step 2 of the plan says, from the two `.opus` fixtures. The user's library is not opened.
      *Done when:* `ffprobe` shows about five seconds in each, ALAC in `lossless.m4a` and AAC in the
      others; `compilation.m4a` has two `ARTISTS` and a cover with the SHA-256 that
      `OpusTagReaderTest` expects; `second_disc.m4a` has four genres, disc 2 and gains of `-6.52 dB`
      and `-7.10 dB`; and `fragmented.m4a` has `moof` boxes, a title, an artist and no cover.

### Group 2 — the reader, provable with `bin/test`

- [x] **T004** `[app]` Move the grouping of fields by name and the MusicBrainz names from
      `tags/Mp3TagReader.kt` to `tags/TagFields.kt`. → T003
      *Done when:* `bin/test` passes with no test file changed.
- [x] **T005** `[app]` Write `tags/Mp4Boxes.kt`, the walker that never reads `mdat`, and `skipsM4a` in
      `tags/Mp4Audio.kt`, from `stsd` and `esds` (REQ-1, REQ-2, NFR-1, NFR-2, NFR-3). → T003
      *Done when:* `bin/test` passes `Mp4AudioTest`: `compilation.m4a` and `fragmented.m4a` are not
      skipped and `lossless.m4a` is; synthetic AAC, MP3, Opus and FLAC are accepted and another codec
      and a protected entry are not; `moov` after `mdat` and 64-bit sizes are walked; an empty file, a
      text file and a box longer than the file are not reported as sound; and a stream that fails
      throws.
- [x] **T006** `[app]` Add `readM4aDurationMs` to `tags/Mp4Audio.kt`, whole and fragmented files (REQ-9).
      → T005
      *Done when:* `bin/test` passes `Mp4AudioTest`: `fragmented.m4a` and `compilation.m4a` measure
      within 0.1 s of what `ffprobe` gives (AC-3), and a synthetic `mehd` case gives its length.
- [x] **T007** `[app]` Write `tags/M4aTagReader.kt`: `readM4aTags`, `readM4aComments`, the atom names,
      every `data` box, the cover and ReplayGain less 5 dB (REQ-3 to REQ-6, REQ-8, REQ-11, NFR-4).
      → T004, T006
      *Done when:* `bin/test` passes `M4aTagReaderTest`, with `compilation.m4a` (AC-1),
      `second_disc.m4a` (AC-2), `fragmented.m4a` (the tags of AC-3) and the failures of AC-10; a test
      with a recording stream shows that codec, tags and length take no byte of the audio (AC-4); and
      `TrackGainTest`, where `second_disc.m4a` gives a volume of about 0.27.
- [x] **T008** `[app]` Read `gnre` in `tags/M4aTagReader.kt`, with a genre by its number in
      `tags/Id3Genres.kt`; it counts from 1 (REQ-7). → T007
      *Done when:* `bin/test` passes a synthetic case where `gnre` 18 gives "Rock" and a number outside
      the list gives no crash.

### Group 3 — the app

- [x] **T009** `[app]` Add `M4A`, before `MP3`, and `skips` to `tags/SongFormat.kt`; in
      `LibraryScanner.kt` log an ignored file and call `loseTrack`; add `info_format_m4a` and the case
      in `formatName` of `SongInfoScreen.kt` (REQ-1, REQ-2, REQ-12, NFR-5). → T001, T008
      *Done when:* `bin/test` passes `SongFormatTest`, where `.m4a` and `.M4A` are known, and
      `InfoRowsTest`, where `compilation.m4a` lists its track under `TRACKNUMBER`; and `bin/build`
      and `bin/lint` exit 0.
- [x] **T010** `[app]` Turn on `FLAG_READ_MFRA_FOR_SEEK_MAP` in `sources()` of `PlaybackService.kt`
      (REQ-10). → T009
      *Done when:* `bin/build` and `bin/lint` exit 0. What it does is seen in T015.
- [ ] **T011** `[build]` Run the whole check and install over the app on the phone. → T010
      *Done when:* `bin/test`, `bin/lint`, `bin/build` and `bin/install` exit 0, and
      `grep -rn "import android" app/src/main/java/com/dientuki/blaster/tags` returns nothing (AC-11).

### Group 4 — the phone

The fixtures are not used here, except a copy of `lossless.m4a`.

- [ ] **T012** `[phone]` Prepare the test files outside the repository, as step 8 of the plan says. The
      user supplies a few M4A files downloaded from YouTube videos; the copies are made from those,
      and the originals are only read. → T003
      *Done when:* the folder holds the downloads, a fragmented copy, a copy with
      `replaygain_track_gain`, a copy of `lossless.m4a`, `broken.m4a` (a text file), MP3, Opus and FLAC
      audio in three `.m4a` files, and a few `.opus` songs; and the user has copied it to the phone.
- [ ] **T013** `[phone]` Open the updated app with `bin/logcat` running, before adding the test folder.
      Covers AC-7. → T011
      *Done when:* the library is still there and the log counts the known songs as unchanged, not read.
- [ ] **T014** `[phone]` Add the test folder and let it scan. Covers AC-8, AC-9 and the listing of AC-5 and
      AC-12. → T012, T013
      *Done when:* the user sees the downloads, the MP3, Opus and FLAC `.m4a` files and the `.opus` songs
      in Library with length; the ALAC copy is not there and the log names it as ignored; and Folders
      counts one unreadable file, which the log names as `broken.m4a`.
- [ ] **T015** `[phone]` Play them. Covers AC-5 and AC-12. → T014
      *Done when:* a download, the fragmented copy and each of the MP3, Opus and FLAC `.m4a` files
      play, and dragging the position bar lands where it should; and an Opus and an M4A follow each
      other in the queue.
- [ ] **T016** `[phone]` Open the information of an M4A, and play the copy with a gain. Covers AC-6 and
      REQ-11. → T014
      *Done when:* the format says "M4A" with the track number, if any, under `TRACKNUMBER`; and the
      `BlasterPlayback` line in `bin/logcat` shows the file's gain less 5 dB.

### Group 5 — docs

- [x] **T017** `[docs]` Update `CLAUDE.md` (the files of `tags`, the fixtures, the current state, that M4A
      is read) and `docs/pending.md`. → T011
      *Done when:* both name M4A, and any check still open is in `docs/pending.md`.
- [ ] **T018** `[docs]` Walk the acceptance criteria in `spec.md`, tick each box seen holding, and set
      `status: Implemented` on `spec.md` and `plan.md` and `status: Done` here. → T015, T016, T017
      *Done when:* the twelve criteria are ticked, or the ones left are named with what they lack.

## Blocked

| Task | What blocked it | Needs |
| :-- | :-- | :-- |
| T011 | On 2026-12-24 `bin/adb devices` listed no phone, so `bin/install` was not run. `bin/test`, `bin/lint`, `bin/build` and the `import android` grep hold. | The phone connected |
| T012 | No test files yet | A few M4A files the user downloads from YouTube videos |

A permission, dependency, component or string that the spec does not list always lands here
(the plan's Surface Freeze): it is never added from inside a task.
