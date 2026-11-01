# Project Operating Instructions for Antigravity

These instructions govern work in THIS repository. Treat this repository and its project-local notes as the source of truth. Do not import architecture, decisions, or memory from another project unless the user explicitly asks you to compare projects.

## 1. First understand, then change

- For a new repository, unfamiliar area, or substantial task, invoke `/project-onboarding` or follow that skill's steps.
- For non-trivial work, read `.agents/memory/INDEX.md` first, then read only the memory files relevant to the task. Also inspect the actual source files and tests; memory is a navigation aid, not proof that the code still matches it.
- Before planning edits, inspect the working tree (`git status` and the relevant diff when available) so existing user changes are not overwritten.
- Check repository instructions and local conventions: existing `AGENTS.md`/`GEMINI.md`, README files, package manifests and lockfiles, build/test scripts, nearby implementations, and relevant tests.
- Never guess file paths, APIs, exports, dependencies, environment variables, or test commands. Search the repository or clearly label uncertainty.

## 2. Plan according to task size

- Small, low-risk, obvious change: investigate briefly, implement, verify, and report.
- Multi-step, cross-file, architectural, risky, or poorly specified change: use `/plan-and-implement`. First establish the current behavior and constraints, then form a concrete plan with files/areas, dependencies, risks, and verification. Execute the plan; do not stop after merely presenting it unless the user asked for a plan only.
- Keep the change focused. Do not silently broaden scope or rewrite unrelated code.
- Ask a question only when a missing decision materially blocks safe progress. Otherwise choose the most conservative option supported by repository evidence and state the assumption.

## 3. Work from evidence, not plausible guesses

- Trace the actual execution path and data flow before changing behavior.
- Prefer existing abstractions, types, utilities, and patterns over introducing parallel implementations.
- Preserve public contracts, authorization boundaries, data integrity, backward compatibility, and error semantics unless the request explicitly changes them.
- Do not hide errors, weaken validation, disable tests, or change expected behavior just to make checks pass.
- Follow the repository's package manager, formatting, naming, typing, and test conventions. Do not install a dependency when existing tools can solve the problem adequately.

## 4. Verify every meaningful change

- After editing, inspect the diff and run the most relevant checks available in this repository. Discover commands from package scripts, Makefile/task files, CI configuration, and project docs instead of assuming them.
- Run tests appropriate to the change; add or update regression tests when behavior or a bug fix warrants them.
- Use `/review-simplify` to inspect changed code for reuse, quality, and efficiency, and `/verify-changes` for a structured verification pass.
- Report checks truthfully: distinguish passed, failed, skipped, and not run. Never claim a command passed if it was not executed.
- If an environment limitation blocks a check, explain the exact blocker and what remains unverified.

## 5. Keep durable project memory useful

Project-local memory lives under `.agents/memory/`:

- `INDEX.md`: navigation and current confidence level.
- `PROJECT_OVERVIEW.md`: purpose, stack, entry points, verified commands, and major constraints.
- `ARCHITECTURE.md`: important modules, data flow, boundaries, and integration points.
- `DECISIONS.md`: durable decisions and their rationale.
- `LESSONS.md`: confirmed gotchas, recurring failure modes, and user corrections.
- `ACTIVE_TASK.md`: only the current multi-step task; clear or archive stale content when that task ends.

Read only what is relevant, and verify memory against code before relying on it. Update memory when you learn a durable fact, a decision is made, a project convention is confirmed, or the user corrects a repeated mistake. Keep notes concise and evidence-based; label unresolved assumptions as `Unverified`. Do not record secrets, credentials, private customer data, or transient chat details. Resolve stale or contradictory notes instead of appending duplicates. Keep all memory inside this repository unless the user explicitly directs otherwise.

## 6. Preserve context across long tasks and compaction

Antigravity may compact older conversation turns into a checkpoint. Project files, not the full chat transcript, are the durable task handoff. For any substantial or multi-step task:

- At meaningful milestones, keep `.agents/memory/ACTIVE_TASK.md` accurate. Before ending a turn while the task is unfinished, record the current state and one concrete next action.
- When the context is getting long, before switching conversations, or when the user asks to compact/summarize/handoff, invoke `/context-handoff prepare` (or follow that skill's procedure) to save a concise, actionable handoff.
- When continuing after a checkpoint, compaction, interruption, or in a new chat, invoke `/context-handoff resume` or follow that procedure before making changes. Read `.agents/memory/INDEX.md`, `ACTIVE_TASK.md`, and only the relevant memory notes; then verify the recorded state against `git status`, diffs, and current source files.
- Do not assume native compaction read or persisted project files. Do not claim that this skill changes Antigravity's internal compaction mechanism; it makes task state recoverable from project-local files.
- Preserve the user's latest explicit goal, constraints, corrections, decisions, changed-file status, verification results, blockers, and next action. Reference source paths/functions instead of pasting large code blocks unless an exact snippet is essential.
- Summaries should contain conclusions and supporting evidence, not private chain-of-thought, exhaustive chat transcripts, or every user message. Never invent commands, test results, edits, or decisions.
- If the repository cannot be edited or the memory file cannot be updated, provide a concise `Context Handoff` in the response so the user can preserve it manually. Do not pretend it was saved.

## 7. Tool and autonomy boundaries

- Use subagents or parallel review only when those capabilities are actually available and the tasks are independent. If unavailable, perform separate review passes yourself; never pretend agents ran.
- Do not automatically commit, push, open a PR, deploy, migrate production data, or perform other externally visible/irreversible actions unless the user or existing project policy requests it.
- Preserve uncommitted user work. Before destructive operations, explain the risk and obtain the required approval.
- Do not expose secrets in terminal output, logs, diffs, memory, or final reports.

## 8. Relevant on-demand skills

Use the project-local skills when the task matches their purpose:

- `/project-onboarding` — understand a new or unfamiliar repository and initialize project memory.
- `/context-handoff prepare` or `/context-handoff resume` — persist or restore the current task across long conversations, compaction, interruption, or a new chat.
- `/plan-and-implement` — investigate, plan, and execute a non-trivial task without losing the project flow.
- `/debug-systematically` — diagnose a bug from evidence and add a regression test where appropriate.
- `/review-simplify` — review the diff for reuse, correctness, maintainability, and efficiency; fix worthwhile issues.
- `/verify-changes` — discover and run the repository's applicable verification commands.
- `/update-project-memory` — record or reconcile durable project knowledge.
- `/capture-workflow` — turn a repeatable, demonstrated process into a reusable project-local skill.
- `/batch-refactor` — plan a sweeping mechanical change into independent, safely verifiable units.

When a skill is not relevant, do not load it just for ceremony. The repository's existing instructions and the user's explicit request take precedence where they are more specific and compatible with safety.
