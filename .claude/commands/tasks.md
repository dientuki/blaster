---
description: Break an approved feature plan into tagged, verifiable tasks
argument-hint: [NNN or slug — defaults to the most recent feature]
allowed-tools: Read, Write, Glob, Grep, Bash(ls:*)
---

Derive `tasks.md` for feature **$ARGUMENTS** (if empty, the highest-numbered directory in
`docs/spec/features/`).

Talk to the user in Spanish; write the tasks in English (Article VI). Do not edit anything under
`app/`, `bin/` or `gradle/`.

## 1. Gate

Read `spec.md` and `plan.md`. Both must be `status: Approved`. If either is still `Draft`, stop
and say which: `/plan-feature` has not finished.

If `tasks.md` already exists, stop and ask before overwriting it: it may hold ticked tasks and
`Blocked` entries.

## 2. Derive the tasks

One task = one coherent change that can be finished **and verified** on its own. Follow the
plan's `Steps`; a step too big to verify on its own becomes two tasks, never a task with no
*Done when*.

- **Exactly one tag per task**: `[build]` for `bin/`, Docker and Gradle; `[app]` for code and
  resources under `app/`; `[phone]` for a check only the user can do on the phone; `[docs]` for
  prose. A task that needs two tags is scoped wrong: split it.
- **Every task gets a *Done when*** line: an observable result. A `bin/` command and its expected
  output for `[build]` and `[app]`; the exact thing to tap and see for `[phone]`. "Implemented
  correctly" is not a done condition.
- **A task runs only what proves it.** An `[app]` task asks for `bin/build` and, if it has tests,
  `bin/test --tests '<class>'` for those classes. The whole of `bin/test`, `bin/lint` and
  `bin/build` runs once when a group ends and before a merge, never in a task's *Done when*.
- **An `[app]` task owed a test carries it** (the plan's `Tests` section, Article IX): its *Done
  when* names the test and the real fixture it loads.
- **Dependencies are explicit**: `→ T001`. Code that the phone checks depends on the `[build]`
  tasks that make `bin/install` work.
- **`[P]` only where genuinely independent**: no shared file, no result needed from the other.

Prefer tasks provable with `bin/test` first, and group `[phone]` checks so the user installs once
and checks several things, rather than once per task. Each `[phone]` task names the acceptance
criteria it covers.

Group them so the groups tell the story: the build first when it changes, then the pure-Kotlin
pieces, then what depends on Android, then the phone checks and the docs.

## 3. Always include the closing tasks

- A `[docs]` task for `CLAUDE.md`: stack, layout, wrappers or current state, wherever this feature
  changed them. Stale docs are the failure this whole process exists to prevent.
- A `[docs]` task that walks the acceptance criteria in `spec.md`, ticks each box, and sets
  `status: Implemented` on `spec.md` and `plan.md` and `status: Done` on `tasks.md`.

Every acceptance criterion in `spec.md` must be reachable by some task. If one is not, the plan
missed something: say so rather than papering over it.

## 4. Write and report

Write `docs/spec/features/NNN-slug/tasks.md` from `docs/spec/features/_templates/tasks.md`,
`status: Draft`.

Report, in Spanish: the task count per tag, the critical path, which `[phone]` checks the user
will be asked to do and when, and which acceptance criterion each task covers. Then tell them the
next step is `/implement NNN`.
