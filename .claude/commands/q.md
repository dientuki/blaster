---
description: Ask a closed question about the repo — answered by a cheap subagent in one line
argument-hint: <a yes/no or one-fact question about this repo>
allowed-tools: Agent
---

Dispatch this question to the `quick` subagent, foreground, and relay its answer verbatim:

$ARGUMENTS

If `subagent_type: "quick"` fails with `Agent type 'quick' not found` (the desktop app does not
read `.claude/agents/`), dispatch `subagent_type: "general-purpose"` with `model: "haiku"` and open
the prompt with: "Read `.claude/agents/quick.md` FIRST and follow it exactly; it is your operating
instructions." Then the question.

Add nothing. No context, no caveats, no follow-up offer. If the subagent answers
`Fuera de alcance:`, relay that line and ask whether to take it on properly.
