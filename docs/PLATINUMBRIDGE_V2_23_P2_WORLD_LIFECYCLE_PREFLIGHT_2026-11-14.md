# V2-23 P2 — Read-only world lifecycle preflight rules

**Date:** 2026-11-14  
**Branch:** `feature/standalone-core`  
**Status:** Source policy implemented; runtime integration and verification pending.

## Delivered

- Added a pure, read-only `WorldLifecycleRules` preview model for CREATE, IMPORT, EXPORT, RESET and DELETE.
- World names must be safe 1–64 character path segments; path separators and traversal strings fail closed.
- Import previews require a non-existing target and a readable source within the approved managed root.
- Export previews require an existing, unloaded world with no unresolved transactions.
- Reset/delete previews require an existing unloaded world, zero online players, zero active claims, zero active events/encounters, zero unresolved transactions, an unprotected target and a verified recoverable backup.
- Destructive previews explicitly require Owner confirmation.
- Invalid/missing snapshots and negative state counts fail closed.
- Added pure tests for create/import conflicts, destructive safety gates, import/export boundaries and invalid names.

## Boundaries

- This is a policy/preview foundation only. It is not wired to a command or world executor.
- It does not create, unload, reset, delete, import, export, pre-generate or otherwise mutate worlds.
- No default reset/delete policy has been enabled. The Owner decision gate remains in place before any destructive executor is added.

## Next V2-23 work

- Add a read-only admin preview surface backed by live loaded-world/player/claim/event/transaction snapshots.
- Add a separate, bounded asynchronous executor only after disposable Paper acceptance and explicit reset/delete policy approval.
- Add verified backup/restore, cancellation, progress, recovery after interruption and protected-world policy.
- Add resource-world presets, borders, structure templates and controlled discovery journeys.

## Verification

Tests authored but not run. No Gradle build, compilation, test execution, CI, JAR, Paper runtime, world operation, MineKeep/live-server, deployment, merge or release operation was performed.
