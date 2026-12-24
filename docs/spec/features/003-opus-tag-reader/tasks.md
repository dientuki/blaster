---
title: Opus Tag Reader — Tasks
last_updated: 2026-12-24
status: Done
---

# TASKS: Opus Tag Reader (`tasks.md`)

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

The code is in `app/src/main/java/com/dientuki/blaster/tags/` and every test in
`app/src/test/java/com/dientuki/blaster/tags/OpusTagReaderTest.kt`.

### Group 1 — the fixtures

- [x] **T001** `[app]` Cut `compilation.opus` and `second_disc.opus` into `app/src/test/resources/`:
      the first five seconds of Ogg pages of each source song, copied whole.
      *Done when:* each file decodes with no error, lasts five seconds, and its `OpusTags` packet is
      identical, byte for byte, to its original's.
- [x] **T002** `[app]` Make `r128.opus` from `compilation.opus` with `mutagen`: no cover, no genre,
      `R128_TRACK_GAIN=-2688` and `R128_ALBUM_GAIN=512`. → T001
      *Done when:* a tool other than `mutagen` lists both gains, no cover, no genre, and the
      remaining tags unchanged.

### Group 2 — the reader

- [x] **T003** `[app]` Write `SongTags.kt`, `OggPackets.kt` and `OpusTagReader.kt` for the text tags:
      every value in order, `ARTISTS` before `ARTIST`, numbers, year, compilation, and `null` for an
      unreadable file. → T001
      *Done when:* `bin/test` passes the tests that load `compilation.opus` (AC-1; 91,470 bytes
      consumed, AC-9) and `second_disc.opus` (AC-2), and the synthetic ones for `3/13`, a full date,
      lower-case names, names under a Turkish locale, empty and invalid text, and a packet ending on
      255 bytes.
- [x] **T004** `[app]` Prove the bad files: empty, not Opus, `compilation.opus` cut inside its tags,
      a declared length larger than the file, and a stream that throws `IOException`. → T003
      *Done when:* `bin/test` passes a test for each: the first four return `null` (AC-7) and the
      last lets the exception through.
- [x] **T005** `[app]` Read both R128 gains in decibels. → T002, T003
      *Done when:* `bin/test` passes the tests that read -10.5 and +2 dB from `r128.opus` (AC-6) and
      no gains from `second_disc.opus` (AC-3), and one where a value out of range counts as missing.
- [x] **T006** `[app]` Write `PictureBlock.kt` and return the cover. → T002, T003
      *Done when:* `bin/test` passes the tests where the cover of `compilation.opus` is `image/jpeg`
      with the SHA-256 in the plan (AC-4), `r128.opus` has a title and neither cover nor genres
      (AC-5), a damaged cover loses no other tag (AC-8), the front cover wins among several, and a
      link counts as no cover.
- [x] **T007** `[app]` Check the whole. → T004, T005, T006
      *Done when:* `bin/test`, `bin/lint` and `bin/build` exit 0, `grep -rn "import android"` over
      the `tags` package returns nothing (AC-11), and its files hold no comment but the format links
      and spec locators.

### Group 3 — the phone, and docs

- [x] **T008** `[phone]` Install the app as it is and play the clip; then install a temporary build
      whose clip says -20 dB in its header, and play it at the same volume. Afterwards, restore the
      clip and install the normal app. → T007
      *Done when:* the user confirms that the second sounds clearly quieter (AC-10), and `git status`
      does not list `test_clip.opus`. If both sound the same, the task goes to `## Blocked` and the
      plan is amended first.
- [x] **T009** `[docs]` Update `CLAUDE.md`: the `tags` package, the fixtures that now exist, the
      planned Room schemas still missing, and the current state. → T007
      *Done when:* it no longer says that the fixtures do not exist nor that the sources are one
      package.
- [x] **T010** `[docs]` Walk the acceptance criteria in `spec.md`, tick each box, set
      `status: Implemented` on `spec.md` and `plan.md` and `status: Done` here. → T008, T009
      *Done when:* every criterion seen holding is ticked, and any other says what it waits on.

## Blocked

Anything stopped on rather than worked around. Empty is the normal state; a non-empty entry is a
decision waiting for the user.

| Task | What blocked it | Needs |
| :-- | :-- | :-- |

A permission, dependency, component or string that the spec does not list always lands here
(the plan's Surface Freeze): it is never added from inside a task.
