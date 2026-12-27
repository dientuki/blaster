---
title: Export Favorites and Playlists — Tasks
last_updated: 2026-12-26
status: In Progress
---

# TASKS: Export Favorites and Playlists (`tasks.md`)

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

The code is in `app/src/main/java/com/dientuki/blaster/`, the tests in `app/src/test/java/com/dientuki/blaster/`. No
fixture is needed: the feature reads no tag. No task is `[build]`: neither the image, nor Gradle, nor a dependency
changes. Every phone check is on Soundwave, the debug build. What Article XV leaves to the user, and what `adb` cannot
observe, goes to `docs/pending.md`.

### Group 1 — the copy, on the JVM

- [x] **T001** `[app]` Write in `ExportCopy.kt`, pure Kotlin, the text of the copy, in the format of `plan.md`, and its name for a date
      (REQ-1 to REQ-4, NFR-5, NFR-7).
      *Done when:* `bin/test` passes `ExportCopyTest`, with the header of Article IX, for: the whole text of a small copy; the
      order and an empty playlist; quotes, backslash, line break, tab, U+0001, accents, Japanese and an emoji; several
      artists; a song that is not available, and one the library does not know, with only its path; and the name (AC-7).
- [x] **T002** `[app]` In the same file, write the copy under another name, rename it at the end and delete the older ones (REQ-7, NFR-1,
      NFR-6). → T001
      *Done when:* `bin/test` passes `ExportCopyTest` where the folder cannot be made: it throws and leaves no copy (AC-5);
      and where a second copy leaves only itself.

### Group 2 — Android

- [x] **T003** `[app]` Declare the `FileProvider` in the manifest, not exported, with the authority `${applicationId}.export`, and
      `res/xml/file_paths.xml` with only `export/` of the cache. Write `ExportShare.kt`: the copy off the main thread, its
      address and the share sheet, with a grant to read. Add `Notice.ExportFailed`, its text in `BlasterApp.kt` and `export_failed`
      in `strings.xml` (REQ-5, REQ-7, NFR-2, NFR-3). Read first the vendored `android-permissions-security` and
      `android-intent-security`. → T002
      *Done when:* `bin/build`, `bin/test` and `bin/lint` exit 0; the merged manifest gains the provider and no permission; the
      Check of Article II returns nothing; `export_failed` is the only new string; and `gradle/` has no change (AC-8).
- [x] **T004** `[app]` In `ExportScreen` of `SettingsPages.kt`, make the button act; dim it with nothing to export, while Favorites, the
      playlists or `app.library` are not loaded, and while a copy is made. Count Favorites with `song_count` (REQ-6,
      REQ-8). → T003
      *Done when:* `bin/build`, `bin/test` and `bin/lint` exit 0.

### Group 3 — the phone, in one install

- [x] **T005** `[phone]` `bin/install`, then, with two favorites and two playlists, one with a song whose file is missing: → T004
      1. Export: the share sheet shows one file, `blaster-backup-` and today's date (AC-1).
      2. Read the copy with `bin/adb exec-out run-as com.dientuki.blaster.dev cat cache/export/<name>`; it is valid JSON, and holds the
         names, the titles and the order of the screens, and the missing song (AC-2).
      3. Close the sheet with music playing: the Export screen is there, with no notice, the music goes on, and Favorites and
         the playlists are the same (AC-3).
      4. With Soundwave's data cleared, the button is dimmed and does nothing (AC-6). Leave this for the end, and add the folder
         again.

      *Done when:* each is seen as the criterion says. Nothing is sent to any app.
- [ ] **T006** `[phone]` By the user: send the copy to a real app and open it there (AC-2), and export with the SD card out and a
      playlist with songs on it (AC-4). → T004
      *Done when:* the user confirms both.

### Group 4 — closing

- [x] **T007** `[docs]` Update `CLAUDE.md`: `ExportCopy.kt` and `ExportShare.kt` in the table, and the current state. Add to
      `docs/pending.md` what is left open. → T005
      *Done when:* both describe the code as it is.
- [x] **T008** `[docs]` Run `bin/build`, `bin/test` and `bin/lint` (AC-8). Walk the acceptance criteria in `spec.md` and tick each box
      seen holding, and REQ-20 of spec `002` if spec `023` holds too. With all of them ticked, set `status: Implemented` on `spec.md` and
      `plan.md` and `status: Done` here. → T006, T007
      *Done when:* every box is ticked, or what is left is in `docs/pending.md` and the spec stays `Approved`.

## Blocked

Anything stopped on rather than worked around. Empty is the normal state; a non-empty entry is a
decision waiting for the user.

| Task | What blocked it | Needs |
| :-- | :-- | :-- |

A permission, dependency, component or string that the spec does not list always lands here
(the plan's Surface Freeze): it is never added from inside a task.
