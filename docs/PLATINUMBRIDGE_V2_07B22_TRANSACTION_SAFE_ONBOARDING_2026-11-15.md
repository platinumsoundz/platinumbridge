# V2-07B22 — Transaction-safe player onboarding progress

**Date:** 2026-11-15  
**Branch:** feature/standalone-core  
**Status:** Source implemented; verification pending.

## Delivered

- Added an immutable onboarding snapshot containing only onboarding version and completed-step timestamps.
- Added a restore operation for the same onboarding-owned fields.
- The optional onboarding command now snapshots before completing, skipping or resuming a guide.
- If profile persistence fails, the in-memory onboarding state is restored before the failure is reported. A later autosave can no longer silently persist a change that the command reported as unsuccessful.
- Added focused service tests for restoring a prior onboarding state without disturbing completed earlier steps.

## Scope and safety

- No starter rewards, permissions, forced screens, player balances or unrelated profile counters are changed.
- The guide remains player-led and optional.
- Existing onboarding step IDs and profile schema are unchanged.

## Remaining V2-07 work

Starter-kit ledger durability review, tutorial/help route refinement, information points, optional portal/server selector and reversible NPC hub templates remain separate source tasks. Build, tests, runtime command acceptance and player journey verification remain pending.

Tests were authored but not run. No build, compile, CI, JAR, Paper runtime, MineKeep/live-server action, deployment, merge or release was performed.
