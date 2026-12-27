---
title: Playlist Migration Tests — Tasks
last_updated: 2026-12-26
status: In Progress
---

# TASKS: Playlist Migration Tests (`tasks.md`)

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

The tests are in `app/src/test/java/com/dientuki/blaster/`. Read "Approach" in `plan.md` first: it says what was already
tried and what makes these tests hang or find no schema. Nothing needs the phone, and no Kotlin of the app changes.

### Group 1 — the build

- [x] **T001** `[build]` Add Robolectric 4.18.1 and `room-testing` (Room's version) to `gradle/libs.versions.toml` and, as
      `testImplementation`, to `app/build.gradle.kts`; there, turn on `unitTests.isIncludeAndroidResources` and add
      `schemas` to the `debug` assets. In `.github/actions/build-image/action.yml`, cache `~/.local/share/blaster/.m2` too.
      *Done when:* `bin/test`, `bin/lint` and `bin/build` exit 0, and the time of `bin/test --rerun` before the change is
      written here, for NFR-5.
      Before the change, `bin/test --rerun` took 27.9 s.
- [x] **T002** `[docs]` Add the rows of the plan's "Skills" to "Searched" in `.claude/skills/VENDORED.md`. → T001
      *Done when:* both dependencies are in a row (Article XIII).

### Group 2 — the tests

- [x] **T003** `[app]` Add `app/src/test/resources/robolectric.properties` with `sdk=30`, and write
      `PlaylistMigrationTest.kt`: the invented rows of each version, 1 to 5, and a test that takes each version to the next
      (REQ-1, REQ-3 to REQ-8, REQ-11). → T001
      *Done when:* `bin/test` passes the steps 1 to 2, 2 to 3, 3 to 4 and 4 to 5. Each asserts that every table had rows
      before, that they are equal after, and that the new tables are empty and take the rows of their version (AC-1).
      The rows include an empty playlist, one of 1,000 songs, a queue with origin and one without, and names and paths
      with accents, Japanese, quotes and emoji.
- [x] **T004** `[app]` In the same file, take versions 1, 2, 3 and 4 straight to the current one with
      `openPlaylistDatabase`, and use the result through its DAOs; and open one with no way to the current version (REQ-2,
      REQ-3, REQ-4, REQ-10). → T003
      *Done when:* `bin/test` passes them: from every version the rows are the same (AC-2); a playlist name that differs
      only in capitals is refused, a new favorite comes first, and deleting a playlist deletes its songs and no others
      (AC-3); a database of version 99 gives an error and keeps its rows (AC-6).
- [x] **T005** `[app]` In the same file, write the guard: each version up to the current one has its exported schema, its
      migration from the one before and its rows of test data (REQ-9). The current version is read from the database, never
      written as a number. → T004
      *Done when:* `bin/test` passes, and fails in these two cases, each undone afterwards, with its message copied here:
      `AutoMigration(from = 3, to = 4)` taken out, naming the step (AC-4); and `version = 6` with nothing else, saying that
      the migration and the test data are missing (AC-5). `6.json` is deleted, and `git status` shows neither
      `PlaylistDatabase.kt` nor `app/schemas/`.
      AC-4: `Version 4 has no migration from 3: A migration from 3 to 4 was required but not found`, and `Step from 3 to 4 failed`.
      AC-5: `Version 6 has no exported schema`, `Version 6 has no test data`, `Version 6 has no migration from 5`. The
      newest step is opened as the app does, since the first run after raising the version has no `6.json` among the assets.

### Group 3 — the rule and the close

- [ ] **T006** `[docs]` Amend Article VIII of `docs/constitution.md` with the text in "Steps" of `plan.md`: version 1.5.0,
      `last_amended` and a row in the Changelog, by the user's decision of 2026-12-26. Make
      `_templates/spec.md`, `_templates/plan.md`, `.claude/commands/plan-feature.md` and
      `.claude/commands/constitution.md` say that the hold is only of the library's database (NFR-6). → T005
      *Done when:* `grep -rn "on hold" CLAUDE.md docs .claude/commands`, leaving out the specs already built, shows no line
      that puts `playlists` on hold (AC-10, with T007).
- [ ] **T007** `[docs]` Update `CLAUDE.md`: Robolectric and `room-testing` in the stack, that `PlaylistMigrationTest` demands
      a migration and its data for each new version, that the debug APK carries the schemas, the constitution's version, the
      line of Article VIII, and the current state. → T006
      *Done when:* `CLAUDE.md` agrees with the constitution and with the build.
- [x] **T008** `[app]` Check the whole. → T005
      *Done when:* `bin/test`, `bin/lint` and `bin/build` exit 0 (AC-9); `git diff master -- app/schemas` is empty (AC-7);
      `bin/test --rerun` exits 0 with no network, as "Verification" of `plan.md` says (AC-8); and it takes at most 30
      seconds more than in T001 (NFR-5), with the time written here.
      `bin/test`, `bin/lint` and `bin/build` exit 0; `git diff master -- app/schemas` is empty; `bin/test --rerun` with
      `network_mode: none` exits 0; it takes 52.8 s, 24.9 s more than in T001.
- [ ] **T009** `[docs]` Walk the acceptance criteria in `spec.md`, tick each box, set `status: Implemented` on `spec.md` and
      `plan.md` and `status: Done` here. → T007, T008
      *Done when:* every criterion is ticked, or the open ones are in `docs/pending.md`.

## Blocked

Anything stopped on rather than worked around. Empty is the normal state; a non-empty entry is a
decision waiting for the user.

| Task | What blocked it | Needs |
| :-- | :-- | :-- |
| T006, T007, T009 | Claude Code auto mode denied, giving no reason, the command that would amend Article VIII in `docs/constitution.md` as `plan.md` writes it (version 1.5.0 and its Changelog row), reword the hold in `_templates/spec.md`, `_templates/plan.md`, `.claude/commands/plan-feature.md` and `.claude/commands/constitution.md`, and update `CLAUDE.md`. Nothing of it was applied. | The user allows those edits, or makes them. |

A permission, dependency, component or string that the spec does not list always lands here
(the plan's Surface Freeze): it is never added from inside a task.
