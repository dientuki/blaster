---
description: Implement planned features in a queue, one session per feature - branch, code, phone check, fixes, close, merge
argument-hint: <NNN NNN …, in order>
allowed-tools: Read, Write, Edit, Glob, Grep, Bash, Skill, Agent, ToolSearch, SendMessage, mcp__ccd_session__start_session, mcp__ccd_session_mgmt__list_sessions
model: sonnet
---

Take these planned features to `master`, in this order: **$ARGUMENTS**

This session only directs. Each feature is done in a new session of its own, on Sonnet, and the next one starts when the
one before has ended: **never two at once**, because they share the phone, the folder and `master`. The user asks for
those sessions, and for the commits, branches and local merges described here, by running this command. Nobody ever pushes
or creates a tag: a tag publishes a version.

Ask the user nothing, from the first step to the last: every decision was taken in `/sdd-batch`. What is not decided is
skipped and reported. Talk to the user in Spanish; everything written to the repository is English (Article VI).

# Part A. The session that directs

## 1. Before the queue

1. `git status` must be clean and the branch `master`. If not, stop and show the changes. The one exception is work cut
   short on the branch of a feature of this batch: its session carries it on.
2. `bin/adb devices` must show the phone. If not, stop and say so. Over Wi-Fi, warn that the queue stops if the phone locks
   by itself.
3. Read where each feature stands, on `master` and on its branch, and say it in one line per feature:

   | What is there | What to do |
   | :-- | :-- |
   | A spec or plan that is not `Approved`, or no `tasks.md` | Say so and skip it |
   | An open entry under `## Blocked` on its branch that its spec and plan on `master` do not answer | Say so and skip it |
   | A plan that needs a skipped feature | Say so and skip it |
   | Already merged | Skip it |
   | Anything else, with a branch or without | Queue it |

## 2. The queue

For each feature, load `mcp__ccd_session__start_session` with `ToolSearch` if needed and start one session:

- `initiation: "user_asked"`, `context: "fresh"`, `use_worktree: false`, `model: "claude-sonnet-5-6"`,
  `wake_when_done: true`, `name: "impl-NNN"`, title `NNN slug`.
- `prompt`: "Read `.claude/commands/implement-batch.md` and follow only its Part B for feature NNN."
- `background`: that it is one of a queue, what was merged before it in this batch, how the phone is connected, and that
  the user is away.

Then end the turn: the app continues this session when that one ends. Do not poll, and touch neither the files nor the
phone while it works.

When it ends, do not trust its report alone. Look at `git status`, at `git log` and at the feature's `tasks.md`:

- **Merged**, the tree clean and on `master`: start the next one.
- **Blocked**, committed on its branch, the tree clean and on `master`: skip the later features whose plan needs it, and
  start the next one that does not.
- **The phone was lost**: stop the queue and go to step 4.
- **Unfinished with no reason**: send it one message with `SendMessage`, to its session id, to carry on. If it ends
  unfinished again, stop the queue and go to step 4. Never clean its changes up yourself.

## 3. The checks with the phone locked

Only over USB (Article XV), and only when the queue is over, since a phone that asks for a PIN cannot be unlocked again.
If `docs/pending.md` holds such checks from this batch, start one last session, as above, on `master`: it runs `bin/build`
and `bin/install`, does those checks, ticks what it saw holding, takes it off `docs/pending.md`, and closes the specs with
nothing left. A bug goes to `docs/bugs.md`, not fixed. It commits `[docs] record the checks with the phone locked`.

## 4. The report

- Each feature, with a link to its session: merged, blocked and the decision it waits for, or skipped and why.
- The bugs that were fixed, and the new Kotlin or Android pieces with their TypeScript/React equivalent.
- What the user has to check by hand, in one numbered list, from what this batch added to `docs/pending.md`.
- If all that was queued is merged, the commands to push `master` and then, once CI passes, `bin/publish beta`. The user runs them.

The same command, run again, carries on from step 1.

# Part B. The session of one feature

You do one feature, from its branch to `master`, in the main checkout. Follow `.claude/commands/implement.md`, except
where this part says otherwise. Read Article XV before using the phone.

**The user is away: never ask, and never wait.** Do not end the turn while a command of yours is running. What you would
ask is a block:

- a change of design, of the spec, or of what the Surface Freeze forbids;
- a fixture that is missing;
- a bug still there after the attempts of B2.

**On a block**, write it under `## Blocked` in `tasks.md` with the decision it needs, commit everything on the branch as
`[app] block NNN slug`, return to `master` without merging, and go to B4.

## B1. Branch and code

1. Create `feature/NNN-slug` from `master`, or switch to it if it exists.
2. Always merge `master` into the branch, even if it was just created. Resolve a conflict by keeping what both sides do; if
   they cannot both hold, it is a block.
3. Compare the plan and the tasks with the code as it is now, since earlier features have landed. Correct names, places and
   the number of a database version yourself. If an entry under `## Blocked` is now answered by the spec or the plan,
   bring the open tasks in line with the answer and remove the entry. Carry on from the open tasks.
4. Do the `[build]`, `[app]` and `[docs]` tasks, leaving those that close the feature for the end. Each task runs only
   what proves it; the whole of `bin/test`, `bin/lint` and `bin/build` runs when a group ends (`implement.md`, step 3).
5. `bin/test`, `bin/lint` and `bin/build` must pass. Read the whole diff: only what the plan accounts for.
6. Commit: `[app] implement NNN slug`.

## B2. The check on the phone

Article XV, not the `[phone]` tag, says who does each check:

| The check | What to do |
| :-- | :-- |
| Article XV allows it and `adb` can observe it | Do it. It has to hold to merge |
| It needs something under "Never" | Do not try it: `docs/pending.md` |
| `adb` cannot observe it: how it sounds, how smooth it looks, headphones, a call | `docs/pending.md` |
| It needs the phone locked | `docs/pending.md`, marked "phone locked": the queue does them last |

1. Run `bin/install`. If Soundwave does not open its data after a feature that was left out, clear it and add the folder
   again.
2. Go through the `[phone]` tasks and the unticked acceptance criteria. Drive the phone with `screencap`, `uiautomator dump`
   and `input`, and read `bin/logcat`. Look at the result of each step: a tap that gave no error is not a check.
3. For each bug: reproduce it, find the cause, fix it, and add a test when it is one that fails in silence (Article IX).
   Run `bin/test`, `bin/lint`, `bin/build` and `bin/install`, and check again that criterion and the others the fix can
   affect. Commit each fix alone: `[app] fix …`.
4. If two attempts did not find the cause, start one `general-purpose` subagent with `model: "opus"`, and give it what you
   know, the evidence and the files. If its fix does not hold either, it is a block.
5. If the phone is lost, try `bin/adb connect` once. If it does not come back, commit what there is on the branch, return to
   `master` and go to B4, saying that the phone was lost.

## B3. Close and merge

1. Remove the test files you put on the phone.
2. Close the feature as `implement.md` says, including `/constitution`. Tick only what you saw holding. If anything went to
   `docs/pending.md`, the spec stays `Approved`. Update the current state in `CLAUDE.md`. Commit: `[docs] close NNN slug`,
   or `[docs] record the check of NNN slug` if something is left.
3. With `bin/test`, `bin/lint` and `bin/build` passing on the branch and no known bug left, merge. What is in
   `docs/pending.md` does not hold the merge.

   ```bash
   git switch master
   ```

   ```bash
   git merge --no-ff feature/NNN-slug -m "[app] merge NNN slug"
   ```

## B4. Report

End with `master` checked out and the tree clean. In Spanish, short: merged, blocked or phone lost; the commits; the real
results of the last `bin/` commands; the bugs fixed; the new Kotlin or Android pieces with their TypeScript/React
equivalent; and what was added to `docs/pending.md`.
