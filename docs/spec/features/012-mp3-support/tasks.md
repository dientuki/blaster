---
title: MP3 Support — Tasks
last_updated: 2026-12-24
status: In Progress
---

# TASKS: MP3 Support (`tasks.md`)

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

The database schema is not touched, so installing T010 keeps the scanned library.

### Group 1 — documents and fixtures, before any code

- [x] **T001** `[docs]` Change spec `002` as REQ-11 says: REQ-52, REQ-54 and the table of texts, with
      `library_no_songs` and `info_format_mp3`; raise its version (Article XIV).
      *Done when:* spec `002` says how an MP3's tags are named and that a mixed album lists each format
      once, and its table holds both texts.
- [x] **T002** `[docs] [P]` Widen the scope in `docs/discovery.md` to MP3, noting the date and spec 012, and
      add the entry of 012 to `docs/spec/roadmap.md`.
      *Done when:* the scope names MP3 and the roadmap has its row and its section.
- [x] **T003** `[app] [P]` Make `compilation.mp3`, `second_disc.mp3` and `id3v24.mp3`, as step 2 of the plan
      says, from the two `.opus` fixtures. The user's library is not opened.
      *Done when:* `ffprobe` shows about five seconds of MP3 in each; `ARTISTS=Hagi/Furukawa Nobuo` in
      the first; `REPLAYGAIN_TRACK_GAIN=-6.52 dB` and one genre in the second; two artists, two genres,
      an album gain and no cover in the third, which is ID3v2.4; and the cover of `compilation.mp3` has
      the SHA-256 that `OpusTagReaderTest` expects.

### Group 2 — the reader, provable with `bin/test`

- [x] **T004** `[app]` Move what both readers share: the byte helpers to `tags/Bytes.kt`, `toSongTags` to
      `tags/SongTags.kt`, given the cover and the gains, and rename `OpusComments` to `FileComments`.
      *Done when:* `bin/test` passes with no test file changed.
- [x] **T005** `[app]` Write `tags/MpegFrames.kt`: the search for two Layer III frames in a row within 64 KB,
      and `readMp3DurationMs` with `Xing`, `VBRI` and constant rate (REQ-8, NFR-2). → T003, T004
      *Done when:* `bin/test` passes `Mp3DurationTest`: `second_disc.mp3` measures within 0.1 s of what
      `ffprobe` gives, without reading the whole file (AC-4); synthetic files with `VBRI` and with a
      constant rate give their length; and text gives none.
- [x] **T006** `[app]` Write `tags/Id3Tag.kt` and `tags/Mp3TagReader.kt`: frames to the names of Opus, every
      encoding, cover, and ReplayGain less 5 dB (REQ-2 to REQ-5, REQ-7, REQ-10, NFR-1, NFR-3, NFR-4).
      → T005
      *Done when:* `bin/test` passes `Mp3TagReaderTest`, with `compilation.mp3` (AC-1), `second_disc.mp3`
      (AC-2), `id3v24.mp3` (AC-3) and the failures of AC-11; its synthetic cases for encodings, old
      iTunes sizes, unsynchronisation, extended headers, a `TXXX` repeating a standard frame, and a
      stream that fails, which must throw; and `TrackGainTest`, where `second_disc.mp3` gives a volume
      of about 0.27.
- [x] **T007** `[app]` Write `tags/Id3Genres.kt` and use it for the genres (REQ-6). → T006
      *Done when:* `bin/test` passes the cases of AC-5 in `Mp3TagReaderTest`, and the list has 192 names.

### Group 3 — the app

- [x] **T008** `[app]` Write `tags/SongFormat.kt` and use it in `FolderFiles.kt` and `LibraryScanner.kt`;
      change `library_no_songs` (REQ-1, NFR-5). → T001, T007
      *Done when:* `bin/test` passes a test where `.mp3`, `.MP3` and `.opus` give their format and `.txt`
      none; `bin/build` exits 0; and neither of the two files names Opus.
- [x] **T009** `[app]` Use `SongFormat` in `SongInfoScreen.kt` and `AlbumInfoScreen.kt`, carry the formats in
      `InfoRows.kt`, and add `info_format_mp3` (REQ-11). → T008
      *Done when:* `bin/test` passes `InfoRowsTest`: `compilation.mp3` lists its track under
      `TRACKNUMBER`, `PERCEPTOR_*` tags keep their name, and an album with both formats gives each once;
      `bin/build` and `bin/lint` exit 0.
- [x] **T010** `[build]` Run the whole check and install over the app on the phone. → T009
      *Done when:* `bin/test`, `bin/lint`, `bin/build` and `bin/install` exit 0, and
      `grep -rn "import android" app/src/main/java/com/dientuki/blaster/tags` returns nothing (AC-12).

### Group 4 — the phone and the docs

The user prepares one test folder with: some MP3s, one of them with ReplayGain; an album with
both MP3 and Opus songs; and `broken.mp3`, a text file renamed. The fixtures are not used here.

- [x] **T011** `[phone]` Open the updated app with `bin/logcat` running, before adding the test folder.
      Covers AC-9. → T010
      *Done when:* the library is still there and the log counts the Opus files as unchanged, not read.
- [ ] **T012** `[phone]` Add the test folder and let it scan. Covers AC-6 and AC-10. → T011
      *Done when:* the user sees its MP3 and Opus songs in Library with cover and length; an MP3 plays and
      dragging the position bar lands where it should; an Opus and an MP3 follow each other in the
      queue; and Folders counts one unreadable file, which the log names as `broken.mp3`.
- [ ] **T013** `[phone]` Play the MP3 with ReplayGain, and open the information of an MP3 and of the mixed
      album. Covers AC-7 and AC-8. → T012
      *Done when:* the log shows the gain that Information lists, less 5 dB; the song says "MP3" with its
      number under `TRACKNUMBER`; and the album says "MP3, Opus".
- [x] **T014** `[docs]` Update `CLAUDE.md` (the files of `tags`, the fixtures, the current state, that MP3 is
      read) and `docs/pending.md`. → T010
      *Done when:* neither says that only Opus is read, and any check still open is in `docs/pending.md`.
- [ ] **T015** `[docs]` Walk the acceptance criteria in `spec.md`, tick each box seen holding, and set
      `status: Implemented` on `spec.md` and `plan.md` and `status: Done` here. → T011, T012, T013, T014
      *Done when:* the twelve criteria are ticked, or the ones left are named with what they lack.

## Blocked

| Task | What blocked it | Needs |
| :-- | :-- | :-- |

A permission, dependency, component or string that the spec does not list always lands here
(the plan's Surface Freeze): it is never added from inside a task.
