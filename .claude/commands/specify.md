---
description: Create a new feature spec from a plain-language description
argument-hint: <what you want to build, in a sentence or two>
allowed-tools: Read, Write, Glob, Grep, Bash(ls:*), Bash(git log:*), AskUserQuestion
---

Create a feature spec for: **$ARGUMENTS**

You are writing the **what**, not the **how**. No code, no implementation steps, no file-by-file
plan: that is `/plan-feature`'s job. Do not edit anything under `app/`, `bin/` or `gradle/`.

Talk to the user in Spanish; write the spec in English (Article VI).

## 1. Pick the number and slug

```bash
ls docs/spec/features/
```

Take the next free `NNN` (zero-padded, `_templates` doesn't count) and a short kebab-case slug from
the description. Create `docs/spec/features/NNN-slug/`.

## 2. Ground yourself before writing

Read, in this order:

- `docs/constitution.md`
- `docs/discovery.md`: find the scope item and the "Proposed spec order" entry this delivers, and
  its "Technical notes per requirement". Those notes are decisions already taken (SAF limits on
  Android 11, `DocumentsContract` instead of `DocumentFile`, the widget's cover size…): carry them
  into the requirements, do not reopen them.
- the specs already in `docs/spec/features/`, for what exists and what they left out of scope.
- the code the feature touches, if any. **Search first.** A spec that proposes something the app
  already has is worse than no spec.

If the description falls outside the scope in `docs/discovery.md` (crossfade, anything under
"Out"), say so and ask whether the user means to widen the scope before writing anything.

If the change adds nothing the user can see or do, changes no Room schema, adds no dependency and
leaves the manifest alone, it may not need a spec at all (Article VII). Say so and stop rather than
generating ceremony.

## 3. Write `spec.md`

Copy `docs/spec/features/_templates/spec.md` and fill every section. Keep `status: Draft` and set
both dates to today.

The sections that carry the weight:

- **Android Surface Delta**: every permission, component, dependency and above-30 API call. Check
  each row against Articles II, III and IV as you write it. A storage or network permission, a
  Google Play Services dependency, or a feature that cannot work on Android 11 is not a row: stop
  and tell the user it needs a constitution amendment, or a different design.
- **User-Facing Text**: every string, failures included, with a resource name.
- **Acceptance Criteria**: verifiable on the real phone or through a `bin/` command. At least one
  must exercise a **failure** path. A criterion about a tag names the real fixture file that proves
  it (Article IX).

## 4. Mark what you don't know

Anything you had to guess becomes `[NEEDS CLARIFICATION: <the actual question>]` inline. Be
specific: "what should the widget show when nothing has played since boot?", not "unclear
behaviour".

Then use **AskUserQuestion** for the ones that genuinely change the shape of the feature, asked in
Spanish, and resolve them in the file. Leave the rest as markers: `/plan-feature` refuses to run
while any remain, which is the point.

## 5. Report

In Spanish: the path you created, a summary of the requirements, the Android Surface Delta, the
acceptance criteria, and every remaining `[NEEDS CLARIFICATION]`. Tell the user to review it and
then run `/plan-feature NNN`.

Do **not** create `plan.md` or `tasks.md`. Those come later, and creating them empty makes an agent
think it has work.
