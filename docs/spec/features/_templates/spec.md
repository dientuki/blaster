---
title: <Feature Name>
spec_version: 0.1.0
created_at: <YYYY-MM-DD>
last_updated: <YYYY-MM-DD>
status: Draft            # Draft | Approved | Implemented | Superseded
---

# SPEC: <Feature Name> (`spec.md`)

> Template. A feature directory is `docs/spec/features/NNN-slug/{spec.md, plan.md, tasks.md}`;
> `/specify` creates only `spec.md`.
> Delete this blockquote and every `<placeholder>` before setting `status: Approved`.

## Context & Goal

Why this exists. What is missing or awkward today, what the user is trying to do, and what the
phone does once this ships. Two or three paragraphs of prose, no bullet lists here.

Name the item of `docs/discovery.md` this delivers (its "Scope"). A
feature outside that scope says so here, plainly, so the user decides on purpose to widen it.

## Requirements

### Functional Requirements

- [ ] **REQ-1 (<Short Name>)**: Must <observable behaviour, in the user's or the app's terms>.
- [ ] **REQ-2 (<Short Name>)**: Must <…>.

### Non-Functional & Operational Requirements

- [ ] **NFR-1 (<Short Name>)**: Must <constraint on speed, battery, failure mode, a removed SD
      card, a revoked folder permission, an upgrade, …>.

Requirements describe **what**, never **how**. "Must show an album once even when its tracks
carry two `ALBUMARTIST` values" is a requirement; "must group by `album_id` in the DAO" is a plan
step and belongs in `plan.md`.

Mark anything undecided as `[NEEDS CLARIFICATION: <the actual question>]`. `/plan-feature` refuses
to run while any of those remain.

## Android Surface Delta

What this feature adds to the app's footprint on the phone. Each row is checked against the
constitution before the spec is approved, and is frozen once it is.

| Kind | Change | Article |
| :-- | :-- | :-- |
| Permission | `<android.permission.…>` added / removed | III, IV |
| Component | `<service / receiver / activity / provider>` added / changed | VII |
| Dependency | `<group:artifact>` added / removed, and why the platform is not enough | IV, X, XIII |
| Minimum API | Any call above API 30, and what an Android 11 phone does instead | IV |

Write **"None."** if the manifest and `gradle/libs.versions.toml` are untouched. A permission
that touches storage or the network is not a row here: it is a constitution amendment first
(Articles II and III).

## User-Facing Text

Every string the user sees: screen text, notifications, the widget, error messages. Each one
becomes a resource in `res/values/strings.xml` (Article VI). The UI language is not decided yet,
so write the text in English.

| Resource name | Text | Shown when |
| :-- | :-- | :-- |
| `<snake_case_name>` | `<text>` | <condition> |

Every failure the user can see has a row here: a feature that only words the happy path leaves
the implementer to invent the rest.

## Data Model Changes

Room entities, columns, relations and indexes.

| Entity | Change | Nullable / default | Survives an upgrade? |
| :-- | :-- | :-- | :-- |

Write **"None."** if the schema is untouched. While Article VIII is on hold for the library's
database, the last column may say "wiped (Article VIII on hold)" for that one; a change to `PlaylistDatabase`, and every
change once the hold is lifted, names its migration.

## Acceptance Criteria

Verifiable from outside the code. Each line is something a person can do on the phone and watch
happen, or a `bin/` command with an expected output. "Works correctly" is not an acceptance
criterion.

- [ ] **AC-1**: Given <state>, when <action on the phone>, then <observable result>.
- [ ] **AC-2**: `bin/test` passes a test that loads `<fixture>.opus` and reads <expected values>.

At least one criterion must exercise a **failure** path: a malformed file, a removed SD card, a
revoked folder, playback interrupted by a call. Features that only prove the happy path are how
silent failures reach the phone (Article IX).

## Out of Scope

What a reader might reasonably assume is included, and is not, with the reason. This section is
what stops an implementer from helpfully expanding the feature.

- **<Thing>.** <Why it is deliberately excluded and, if known, which later spec would take it.>
