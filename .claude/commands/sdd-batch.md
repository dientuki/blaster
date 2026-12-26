---
description: Write the specs, plans and task lists of the features of the next APK, and approve them together
argument-hint: <NNN NNN … or descriptions, in order>
allowed-tools: Read, Write, Edit, Glob, Grep, Bash, AskUserQuestion
model: opus
---

Write the spec, plan and tasks of this batch of features, on `master`: **$ARGUMENTS**

No code: `/implement-batch` writes it, in another session that knows only what these documents say. Whatever was decided
in the conversation has to be in them.

This command only orders the work. The rules of each step stay in `.claude/commands/specify.md`, `plan-feature.md` and
`tasks.md`: read the one you need and follow it, except where this file says otherwise. Talk to the user in Spanish;
everything written to the repository is English (Article VI).

Before starting, be on `master` with a clean `git status`. If it is not, stop and show the changes. A feature that already
has an approved spec and plan and a `tasks.md` is done: say so and skip it, unless it is blocked.

**A blocked feature** has a branch `feature/NNN-slug`, not merged, with an open entry under `## Blocked` in its `tasks.md`.
Read it without leaving `master`: `git show feature/NNN-slug:docs/spec/features/NNN-slug/tasks.md`, and the code of the
branch if the question needs it. Ask the user that decision together with the other questions, and write the answer in
`spec.md` or `plan.md` on `master`, as a rule and not as a note about the block. Show the change with the plans to approve.
Touch neither the branch nor `tasks.md`: `/implement-batch` merges `master` into the branch, brings the tasks in line and
removes the entry.

Each feature is the number of a spec already written, or a description in plain language.

1. If one description holds two features, or two are the same, say so. Then propose the order: what others build on goes
   first.
2. Follow `specify.md` for each one with no spec. Gather the questions of all the features and ask them together.
3. Follow `plan-feature.md` for each, in order. A plan may rely on an earlier feature of the batch that has no code yet:
   it names that feature and what it expects from it.
4. Ask for approval once, for all the plans, with a summary of each: what it does, its risks, and what you decided
   that its spec did not cover. The user may approve some and leave others out of the batch.
5. Follow `tasks.md` for each approved feature. Put in `[app]` whatever `bin/test` can prove, so that `[phone]` holds only
   what needs the phone.
6. Commit the documents of the approved features together: `[docs] plan NNN, NNN and NNN`. Then commit apart those of the
   features that were not approved, with their spec and plan as `Draft` and no `tasks.md`: `[docs] draft NNN and NNN`. A
   change that a draft made in spec `002` or the mockup goes in its commit. `git status` must end clean, or
   `/implement-batch` does not start. Running this command is the user's request for these commits. Stage files by name
   and do not push.

Then stop. Tell the user to open a new session with Sonnet, and give them the command with the numbers in order:
`/implement-batch NNN NNN …`, only with the approved ones. Name those left as drafts.
