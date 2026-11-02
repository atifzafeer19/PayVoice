# Project Memory Index

## How to use this memory
- Treat these notes as navigation and condensed context, not as a substitute for inspecting source code.
- Read only the file relevant to the current task and verify important details against the current code.
- Keep this memory limited to this repository. Never import another project's notes.

## Files
- `PROJECT_OVERVIEW.md` — verified purpose, technology, entry points, commands, constraints.
- `ARCHITECTURE.md` — modules, data flow, boundaries, integrations, persistence.
- `DECISIONS.md` — durable decisions with rationale, date/context, and status.
- `LESSONS.md` — confirmed pitfalls, important corrections, and recurring failure modes.
- `ACTIVE_TASK.md` — concise task handoff: goal, decisions, work state, verification, blockers, and the next action.

## Current confidence
- Repository onboarding: Completed.
- Technology and run commands: High (tested and verified with Gradle 9.6 / AGP 9.5).
- Architecture: High (full MVVM + NotificationListenerService + TextToSpeech + DataStore + JSON Lines).
- Current task: Completed PayVoice implementation (all 17 tasks passed).
