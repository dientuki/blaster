---
title: <Feature Name> — Implementation Plan
spec_version: 0.1.0
last_updated: <YYYY-MM-DD>
status: Draft            # Draft | Approved | Implemented
---

# PLAN: <Feature Name> (`plan.md`)

> Template. Blaster is one Gradle module, so there is one plan per feature: the brief whoever
> implements it reads after `spec.md`. It names files, reuse, order, tests and risk; it never
> restates the requirements, which live in `spec.md` and are read-only once approved.
> Delete this blockquote and every `<placeholder>` before `status: Approved`.

## Approach

The shape of the solution in prose: which existing class or screen this extends, what the new
piece is, and, where a real alternative existed, why this one and not that one.

Name what is being **reused**, with its path. A plan that adds a second way to do something the
app already does is a plan with a bug in it (Article X).

## New Concepts

The Kotlin, Compose or Android pieces this feature introduces for the first time in the codebase
(a `MediaSessionService`, a Room `@Relation`, a `Flow` collected in a composable…), each in one
line with its closest TypeScript/React equivalent when there is one. The user is learning Kotlin
through these specs; a concept the code depends on and nobody named is one they cannot review.

Write **"None."** if everything used already exists in the app.

## Files

| File | New / Modified | What changes |
| :-- | :-- | :-- |
| `app/src/main/…` | New | <one line> |

List the files known up front. An implementer may touch a file not listed, but a new class or
package that is not listed means the plan missed something: report it.

## Steps

Ordered, each one small enough to become a task in `tasks.md`. Mark the ones that can be proven
in isolation (pure Kotlin, `bin/test`) and the ones that need the phone.

1. <Step, naming the file and the change.>
2. <…>

## Skills

For every dependency, plugin or base image in the spec's `## Android Surface Delta`, the vendor's
official agent skill (Article XIII): vendored in this feature, left out and why, or none published.
Vendoring one is a step above, done before the code that uses the piece.

| Piece | Official skill | Decision |
| :-- | :-- | :-- |
| `<group:artifact>` | `<org/repo path>` or none published | <vendored / left out: reason> |

Write **"None."** if the feature adds no dependency.

## Surface Freeze

The `## Android Surface Delta` and `## User-Facing Text` in `spec.md` are frozen as of
`status: Approved`. Record here anything an implementer will be tempted to add and must not:

- **<Permission, dependency or string>** — <why it looks needed from inside the code and is not,
  or which spec would take it.>

A permission, dependency or component that turns out to be needed mid-flight means: stop, amend
`spec.md`, re-approve. Never add it from inside the implementation (Articles III, IV, VII).

## Data Model

The Room entities and DAOs this feature adds or changes, and what happens to existing rows on an
upgrade. While Article VIII is on hold for the library's database, say
"database wiped on upgrade (Article VIII on hold)" for that one. For `PlaylistDatabase`, and for every database once
lifted, name the migration and its test. Write **"None."** if the schema is untouched.

## Risks

The failure modes specific to this feature and how the plan defends against each. Be concrete
about the *silent* ones, the failures that produce no error and no crash (Article IX).

| Risk | How it fails | Mitigation |
| :-- | :-- | :-- |
| <e.g. R128 gain read as unsigned> | <loud tracks, no error anywhere> | <test with a real fixture carrying a negative gain> |

Android-specific ones to consider every time: the process killed in the background, a removed SD
card, a revoked folder permission, a configuration change (rotation, dark mode), an incoming call.

## Tests

Which units are owed a test under Article IX and which are not, and why. Name the test files and
the real `.opus` fixtures they load from `app/src/test/resources/`.

- `app/src/test/…Test.kt` — defends against <the specific silent failure>, with `<fixture>.opus`.

"No tests" with a reason is a valid outcome; "no tests" with no reason is an omission.

## Verification

How the feature is proven end to end. Everything through `bin/` (Article I). This section is the
source for the `[verify]` tasks in `tasks.md`.

```bash
bin/test
bin/lint
bin/build
bin/install
```

Then the manual pass on the phone: what to tap, what to see, what `bin/logcat` should show. Every
acceptance criterion in `spec.md` must be reachable from this section; if one is not, one of the
two documents is incomplete.
