# V2-23 P1 — World lifecycle source boundary audit

**Date:** 2026-11-14  
**Branch:** `feature/standalone-core`  
**Status:** Focused source audit complete; lifecycle implementation remains open.

## Scope inspected

- `WorldProfile`, `WorldProfileConfiguration`, `WorldProfileRegistry` and `WorldProfileContextResolver`.
- Current `core.world-profiles` configuration.
- Existing world-scoped feature ownership contracts.

## Findings

- World profiles are immutable policy labels for already-existing worlds; the registry resolves a profile from an explicitly configured world name.
- Unassigned worlds default to the `legacy` profile. The checked-in configuration defines `legacy` and `platinum`, with an empty assignment map.
- The profile parser and resolver are read-only. They do not create, unload, delete, reset, import, export, pre-generate or mutate worlds.
- Feature ownership is a policy decision, not a world lifecycle manager.
- The current world-profile foundation must not be represented as resource-world, reset or world-import support.

## Safe implementation sequence

1. Add an immutable world-operation plan and read-only preview before any world mutation.
2. Introduce stable world identity and explicit ownership/operation state, separate from display names.
3. Add bounded, asynchronous creation/import/export work with progress and cancellation.
4. Require operator permission, exact target confirmation and a fresh safety recheck immediately before applying.
5. Refuse reset/delete while players, claims, active events, protected spawn regions or unresolved transactions depend on the world.
6. Preserve a recoverable snapshot and write an audit record before a destructive operation; never silently delete source worlds or player data.
7. Keep all lifecycle operations disabled by default until disposable-server acceptance.

## Decisions and acceptance gates

- A world reset/delete policy and the exact eligible world classes need Owner approval before destructive execution is implemented.
- The first source slice can remain read-only and build operation previews without choosing a reset policy.
- Runtime acceptance must prove that operations do not run blocking file work on the server tick thread, do not force-load unbounded chunks and can recover after interruption.

## Verification

This is a source audit only. No world was created, unloaded, reset, imported, exported or modified. No build, tests, CI, JAR, Paper runtime, MineKeep/live-server, deployment, merge or release operation was performed.
