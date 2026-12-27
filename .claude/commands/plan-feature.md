---
description: Turn a feature spec into its implementation plan and approve both
argument-hint: [NNN or slug — defaults to the most recent feature]
allowed-tools: Read, Write, Edit, Glob, Grep, Bash(ls:*), Bash(grep:*), AskUserQuestion
---

Write the implementation plan for feature **$ARGUMENTS** (if empty, use the highest-numbered
directory in `docs/spec/features/`).

Talk to the user in Spanish; write the plan in English (Article VI). Do not edit anything under
`app/`, `bin/` or `gradle/`: this command plans, it does not implement.

## 1. Gate

Read `docs/spec/features/NNN-*/spec.md`.

```bash
grep -n "NEEDS CLARIFICATION" docs/spec/features/NNN-*/spec.md
```

**If anything matches, stop.** Print the open questions and tell the user to resolve them in
`spec.md` first. Planning around an unanswered question means the implementation answers it
instead, silently. This gate is the whole reason the markers exist.

Stop too if `spec.md` still carries the template blockquote or a `<placeholder>`, or if a row of
its `## Android Surface Delta` breaks Articles II, III or IV: name the row and the article.

## 2. Ground yourself

Read `docs/constitution.md`, `CLAUDE.md`, the spec's entry in `docs/discovery.md` (its "Technical
notes per requirement" are decisions, not suggestions), and the `plan.md` of the specs this one
builds on.

Then read the real code the feature will touch. The plan's job is to name what already exists and
must be **reused**: a DAO, a composable, the playback service, the tag reader. A plan that quietly
introduces a second way to do something the app already does is the most common way a codebase
gets worse.

If `app/` does not exist yet, this is the feature that creates it: the plan says so in `Approach`
and lists the skeleton (Gradle files, `bin/` wrappers, the Docker image) under `Files`.

## 3. Write `plan.md`

From `docs/spec/features/_templates/plan.md`, into `docs/spec/features/NNN-slug/plan.md`. Fill
every section:

- **Approach**: the shape of the solution and, where a real alternative existed, why this one.
- **New Concepts**: every Kotlin, Compose or Android piece the app has not used before, with its
  TypeScript/React equivalent. Skip nothing here; the user reviews the plan to learn what the code
  will do.
- **Files** and **Steps**: concrete paths, ordered steps, each small enough to be one task. Mark
  which steps are provable with `bin/test` alone and which need the phone.
- **Skills**: for every dependency, plugin or base image the feature adds, search the vendor's own
  GitHub organization and docs for an official agent skill (Article XIII). Record what you found,
  read each one's `SKILL.md` and scripts, and decide: vendor it (a step, before the code that uses
  the piece) or leave it out with the reason. Existing rows in `.claude/skills/VENDORED.md` are
  not searched again.
- **Surface Freeze**: what an implementer will be tempted to add (a permission, a library, a
  string) and must not.
- **Data Model**: the Room change and what an upgrade does to existing rows, honouring that
  Article VIII is on hold for the library's database only.
- **Risks**: concrete, the silent ones first.
- **Tests**: which units are owed a test under Article IX, with the real fixture each one loads.
  A tag the feature reads with no fixture available is a risk to report, not a test to fake.
- **Verification**: the `bin/` commands and the manual pass on the phone. Every acceptance
  criterion in `spec.md` must be reachable from it.

## 4. Close

Ask the user, in Spanish, whether to approve. On a yes, set `status: Approved` on `spec.md` (this
is the freeze) and on `plan.md`, and update `last_updated` on both. On a no, leave both as
`Draft` and apply what they asked for.

Report, in Spanish: the files the plan creates or touches, the order of the steps, the new
concepts, the risks, and **anything you had to decide that the spec did not cover**. That last
list is what the user most needs to see. Then tell them the next step is `/tasks NNN`.

Do **not** create `tasks.md`. It comes from `/tasks`, and creating it early makes an agent think
it has work.
