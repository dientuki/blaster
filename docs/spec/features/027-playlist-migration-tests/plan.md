---
title: Playlist Migration Tests — Implementation Plan
spec_version: 0.1.0
last_updated: 2026-12-27
status: Implemented
---

# PLAN: Playlist Migration Tests (`plan.md`)

## Approach

One new test file, two test dependencies and an amendment. No Kotlin of the app changes.

Room's own `MigrationTestHelper` creates the database of an old version from its exported schema, runs one step and
checks that the result is the schema of the next. Robolectric runs it on the computer: it gives the tests Android's
classes and a real SQLite, 3.32.2, that of Android 11. The app's `openPlaylistDatabase` is used as it is to open an
old database the way the app does, so the test cannot drift from the app.

This was tried on 2026-12-26 in a throwaway copy of the repository, with the versions below. The four steps ran, an
old database opened with `openPlaylistDatabase`, a name that differs only in capitals was refused, a database of version
99 gave `A migration from 99 to 5 was required but not found` and kept its row, and with a migration taken out the test
failed naming it (`from 3 to 4`). It also ran in a container with no network once everything was downloaded.

What was learned there and is not obvious:

- **The schemas must be assets of the `debug` source set.** `MigrationTestHelper` only reads them from the assets, and
  those of the `test` source set never reach a JVM test: AGP hands Robolectric the assets of the variant under test,
  even when they are added to the host test through `androidComponents`. The debug APK, Soundwave, so carries the JSON
  files too; the release APK does not.
- **`BlasterApplication` must not start in these tests.** It posts a loop of its own to the main thread
  (`ignoreUnnamedSenders`) that never returns in Robolectric, and the test hangs with no error. The tests declare
  `@Config(application = Application::class)`.
- **Robolectric downloads Android 11 when it runs**, about 120 MB, outside Gradle, to `~/.m2` in the container, which is
  `~/.local/share/blaster/.m2`. It stays there, so NFR-4 holds. CI only keeps `.gradle/caches`: it needs that folder
  too, or it downloads it on every run.

Writing the old databases by hand from the JSON was the alternative, with no `room-testing`. It would need Room's
internals to run a single step.

## New Concepts

| Piece | What it is | In TypeScript/React |
| :-- | :-- | :-- |
| Robolectric | Android's classes running on the computer, for tests | jsdom, which gives Jest a browser |
| `@RunWith(RobolectricTestRunner::class)`, `@Config` | Tells JUnit to run a class inside that Android, and how | `@jest-environment jsdom` at the top of a file |
| `MigrationTestHelper` | Creates an old database and runs its migrations | A helper of Prisma or Knex that migrates a test database step by step |
| JUnit `@Rule` | An object with its own set-up and cleaning around each test | `beforeEach` and `afterEach` packed together |

## Files

| File | New / Modified | What changes |
| :-- | :-- | :-- |
| `gradle/libs.versions.toml` | Modified | `robolectric = "4.18.1"`; the libraries `robolectric` and `room-testing`, the latter with Room's version |
| `app/build.gradle.kts` | Modified | Both as `testImplementation`; `unitTests.isIncludeAndroidResources = true`; `schemas` among the `debug` assets |
| `app/src/test/resources/robolectric.properties` | New | `sdk=30` |
| `.github/actions/build-image/action.yml` | Modified | The cache also keeps `~/.local/share/blaster/.m2` |
| `app/src/test/java/com/dientuki/blaster/PlaylistMigrationTest.kt` | New | The tests |
| `.claude/skills/VENDORED.md` | Modified | Rows for Robolectric and `room-testing` |
| `docs/constitution.md` | Modified | Article VIII, as written below |
| `docs/spec/features/_templates/spec.md`, `_templates/plan.md`, `.claude/commands/plan-feature.md`, `.claude/commands/constitution.md` | Modified | Where they name the hold, it is that of the library's database |
| `CLAUDE.md` | Modified | Stack, tests, the rule and the current state |

## Steps

1. Dependencies, the Gradle options, `robolectric.properties`, the CI cache and the `VENDORED.md` rows. (`bin/test`)
2. `PlaylistMigrationTest.kt`: the data and the four steps. (`bin/test`)
3. The jumps to the current version, opened as the app does, with what must still work, and the database with no way.
   (`bin/test`)
4. The guard for a version with something missing, and the two changes made on purpose. (`bin/test`)
5. The amendment of Article VIII and the documents that repeat it.

**How the test file is built.** `current` is the version of a database opened with `openPlaylistDatabase`; it is never
written as a number. A map holds, for each version, the rows of the tables it added, as SQL. A database of version *N* is
filled with the rows of every version up to *N*. To compare, the rows of each table are read before and after the
upgrade with the columns the table had before, ordered by its key; they must be equal. The steps are a loop from 1 to
`current - 1`, and a failure names the step.

**The guard (REQ-9).** For each version up to `current` it looks for the exported schema among the assets, the entry in
the map of rows, and the step from the version before. Its messages are of the form "Version 6 has no migration from 5"
and "Version 6 has no test data". KSP exports the new schema by itself when the version is raised, so what is usually
missing is the other two. Raising the version for a try leaves a `6.json` in `app/schemas/`: it is deleted when undoing.

**The amendment (NFR-6)**, to be written in Article VIII in step 5, with version 1.5.0 and its row in the Changelog. The
paragraph of the hold becomes:

> **On hold for the library's database while Blaster is in development.** Until the user declares development over,
> `LibraryDatabase` may be wiped on any upgrade: `fallbackToDestructiveMigration` is allowed there, and no migration or
> migration test is owed for it. Lifting the hold is an amendment (MINOR bump) that removes this paragraph; from then on
> the rules below apply to it in full, and its schema at that moment is version 1.
>
> `PlaylistDatabase` is not on hold: the rules below apply to it in full, from its version 1.

Its Check becomes:

> `grep -rn "fallbackToDestructiveMigration" app/src` names only `LibraryDatabase.kt`, and nothing once the hold is
> lifted; every `app/schemas/com.dientuki.blaster.PlaylistDatabase/N.json` with `N > 1` has a migration test from `N-1`,
> which `PlaylistMigrationTest` demands by itself. Once lifted, the same holds for every schema.

The rest of the article stays.

## Skills

Searched on 2026-12-26 in each vendor's GitHub organization.

| Piece | Official skill | Decision |
| :-- | :-- | :-- |
| `org.robolectric:robolectric` | None published. `robolectric/robolectric` has an `AGENTS.md`, for those who develop Robolectric itself | — |
| `androidx.room:room-testing` | github.com/android/skills: none for Room. `testing-setup`, already vendored, names Robolectric | Nothing to add. Its Hilt, JaCoCo and emulator are not followed (Article X) |

## Surface Freeze

- **No `androidTest` directory, no emulator, no new `bin/` command.** The tests run with `bin/test`.
- **No `media3-test-utils`, `mockito`, `truth` or `kotlinx-coroutines-test`.** The first is of spec `026`; the others are
  not needed: JUnit's asserts and `runBlocking` are what the other tests use.
- **No change in `PlaylistDatabase.kt`.** If a test finds that data is lost, that is a block: tell the user.
- **No change in `app/schemas/`**, not even its formatting.
- **No test of `LibraryDatabase`.** It is still on hold.

## Data Model

None. `PlaylistDatabase` stays at version 5.

## Risks

| Risk | How it fails | Mitigation |
| :-- | :-- | :-- |
| A test passes without looking | It compares two empty lists, and a lost row is never seen | The test asserts that each table had rows before the upgrade. AC-4 and AC-5 break it on purpose |
| The schemas are not found | The helper throws `Cannot find the schema file in the assets folder` | The `debug` assets, as above |
| The test hangs | The app's main-thread loop; `bin/test` never ends and says nothing | `@Config(application = Application::class)` |
| CI downloads Android on each run | Slow, and it fails when Maven Central does | The cache of step 1 |
| A test dependency reaches the APK | A bigger app, or a permission | Only `testImplementation`; `bin/build` checks the merged release manifest |

## Tests

- `app/src/test/java/com/dientuki/blaster/PlaylistMigrationTest.kt` — defends against favorites, playlists, the last queue
  or the history lost in an upgrade with no error. It reads no tag, so it loads no fixture: its old databases come from
  the real exported schemas, and its rows are invented.

Its rows include an empty playlist, one of 1,000 songs, a queue state with and without origin, and paths and names with
accents, Japanese, quotes and emoji (REQ-11).

## Verification

```bash
bin/test
bin/lint
bin/build
```

| Criterion | How |
| :-- | :-- |
| AC-1, AC-2, AC-3, AC-6 | `bin/test` |
| AC-4 | Take `AutoMigration(from = 3, to = 4)` out, run `bin/test`, read the failure, put it back |
| AC-5 | Set `version = 6`, run `bin/test`, read the failure, undo it and delete `6.json` |
| AC-7 | `git diff master -- app/schemas` is empty |
| AC-8 | With a file outside the repository that holds `services: {build: {network_mode: none}}`, `COMPOSE_FILE=compose.yaml:<that file> bin/test --rerun` exits 0 |
| AC-9 | `bin/build` and `bin/lint` |
| AC-10 | Reading the constitution and the files of step 5 |

Nothing needs the phone.
