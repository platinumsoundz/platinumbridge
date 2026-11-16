# Adaptive Performance — Observation-Only Checkpoint

**Date:** 2026-11-16  
**Repository:** `platinumsoundz/PlatinumBridge`  
**Branch:** `feature/standalone-core`

## Owner-approved boundary

Adaptive performance work is observation-only at this stage. It may sample and report server pressure and provide a recommendation for Platinum-owned background work. It must not automatically change gameplay scheduling, NPC update budgets, vanilla rules, player content, inventories, chunks, or third-party plugin settings.

## Source changes

- Removed the automatic call that applied a reduced NPC update budget to `PopulationModule`.
- Removed the `core.performance.adaptive-background-work` configuration switch. A stale copy of that setting in an existing server configuration is ignored because the service no longer reads it.
- Kept pressure classification and the 100% / 75% / 50% workload allowance as recommendations only.
- Updated diagnostic/status wording to say explicitly that the allowance is observational and not applied.
- Clarified the notification permission description.
- Added threshold tests for normal, elevated and critical pressure and recommendation values.
- Refreshed the generated Markdown and JSON project indexes.

## Verification boundary

The tests have been authored but not executed in this session. No Gradle build, JAR, Paper runtime, MineKeep/live-server operation, deployment, merge or release was performed. The Owner's earlier successful local build applies only to its recorded source checkpoint, not these later commits.

## Remaining acceptance

1. Run the clean Gradle test/build locally on the current branch head.
2. Verify that `/performance` reports pressure and recommendations without changing NPC tick budgets.
3. Verify that no performance sampling path writes to vanilla or third-party settings.
4. Keep any future automatic adjustment as a separate opt-in design requiring explicit Owner approval and its own acceptance tests.
