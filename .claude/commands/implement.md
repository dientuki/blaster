---
description: Execute a feature's tasks, pausing for the checks only the user can do on the phone
argument-hint: [NNN or slug — defaults to the most recent feature]
allowed-tools: Read, Write, Edit, Glob, Grep, Bash, Skill, AskUserQuestion
---

Implement feature **$ARGUMENTS** (if empty, the highest-numbered directory in
`docs/spec/features/`).

Blaster is one Gradle module, so there are no per-service agents: you write the code yourself,
task by task, and the user is the one who checks it on the phone. Talk to the user in Spanish;
everything you write into the repository is English (Article VI).

## 1. Load

Read `docs/constitution.md`, `CLAUDE.md`, and the feature's `spec.md`, `plan.md` and `tasks.md`.
`spec.md` and `plan.md` must be `Approved`; `tasks.md` must exist. If not, stop and name the
command that has not run (`/plan-feature` or `/tasks`).

Set `tasks.md` to `status: In Progress` and mirror its task list into the session's task list so
progress is visible.

## 2. Work the tasks in order

Walk the groups in order and, inside a group, the tasks in order of their dependencies. `[P]`
only means the order does not matter.

**`[build]`, `[app]`**: write the change, then run the task's *Done when* through `bin/` and read
the real output. Tick the box in `tasks.md` only when it holds. While doing it:

- Only the files the plan names, plus what the task genuinely needs. A new class or package the
  plan did not list is reported in the final report, not slipped in.
- **The Surface Freeze holds.** A permission, dependency, manifest component or user-facing string
  that `spec.md` does not list is never added. Stop, add a row to `## Blocked` in `tasks.md`, and
  ask the user (AskUserQuestion) whether to amend the spec.
- The constitution applies line by line: no comments but the three exceptions (Article XI), no
  hardcoded text (Article VI), nothing that writes to a library folder (Article II), no
  `MediaStore` for tags (Article V), no API above 30 without a guard (Article IV).
- A test owed under Article IX loads a real fixture from `app/src/test/resources/`. If the fixture
  the plan names is not there, ask the user for the file; never fabricate one as a stand-in.
- A failing command is fixed or reported, never skipped. Do not loosen a test, a lint rule or a
  Check to make it pass.

**`[phone]`**: run `bin/build` and `bin/install` first. Then stop and give the user, in Spanish, a
numbered checklist: what to tap, what they should see or hear, and which acceptance criterion each
item proves. Offer `bin/logcat` if something fails. Tick the task only on the user's report, and
record any check that failed under `## Blocked` with what they saw.

**`[docs]`**: do them yourself, after the tasks they describe.

If the plan turns out wrong (a step impossible as written, an API that does not exist on Android
11), stop rather than improvising a new design: record it under `## Blocked` and ask the user
whether to amend `plan.md`.

## 3. After each group

Run the whole of `bin/test`, `bin/lint` and `bin/build`, and fix what fails before going on. Inside
a group each task runs only its *Done when*; where one still asks for all three, `bin/build` and
the task's own tests are enough there.

Before starting the next group, tell the user in a few lines of Spanish what you just wrote and
what new Kotlin or Android piece it uses, mapped to TypeScript/React where it helps (the plan's
`New Concepts`). The user is learning the language through this code; a group they could not
follow is a group they cannot review.

## 4. Close

When every task is ticked:

- Walk the acceptance criteria in `spec.md` and tick each one only after seeing it hold: a `bin/`
  output you ran, or a `[phone]` check the user reported. Never tick one because its task is done.
  A criterion that cannot be observed yet stays unticked, with what it is waiting on written next
  to it.
- Set `status: Implemented` on `spec.md` and `plan.md` only if every criterion is ticked;
  otherwise leave them `Approved` and say which criteria are pending. Set `tasks.md` to
  `status: Done` once every task is ticked.
- Do the `[docs]` tasks: `CLAUDE.md` wherever this feature changed the stack, layout, wrappers or
  current state.
- Run `/constitution` with no arguments and report any article the new code violates.

## 5. Report

In Spanish: what shipped, every `bin/` command actually run and its real result (a failing test is
reported as failing, with the output), the `[phone]` checks and what the user reported, what is
still blocked and why, and what you noticed along the way that was out of scope.

Do not commit unless the user asks.
