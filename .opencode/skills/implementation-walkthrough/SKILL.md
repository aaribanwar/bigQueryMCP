---
name: implementation-walkthrough
description: Explain recent implementation work from repo evidence for understanding, handoff, and team communication.
license: MIT
compatibility: opencode
metadata:
  audience: developers
  workflow: handoff
---

## What I do

- Explain what changed
- Explain why it changed
- Describe how it works now
- Focus on the most important files
- Separate evidence from inference
- Call out risks, gaps, and open questions

## When to use me

Use this when the user wants to:
- understand recent implementation work
- prepare handoff notes
- document changes
- explain the work to teammates

Default to the most recent meaningful implementation scope, such as the current uncommitted changes, the latest commit, or the current branch diff, unless the user specifies a different range.

## Rules

- Use repo evidence first: file contents, diffs, commit history, test results, logs, and relevant command output
- Do not present guesses as facts
- Mark unclear points as inferred or unverified
- Focus on behavior-changing work, not every touched file
- Keep the explanation concise and practical

## Output

Provide:
1. Goal
2. Evidence used
3. What changed
4. How it works now
5. Important files
6. Risks or open questions
7. Confirmed vs inferred
8. Reusable notes for docs, PRs, or team updates
