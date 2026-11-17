# V2-16 P3 — Dedicated dungeon instance boundary audit

**Date:** 2026-11-14  
**Branch:** `feature/standalone-core`  
**Status:** Source audit complete; dedicated instance execution not implemented.

## Findings

- `DungeonRunCoordinator` owns bounded lobby/run membership and lifecycle state, but no world or room identity.
- `DungeonChallengeService` currently spawns waves around the online leader in already-loaded terrain. It deliberately does not generate worlds, edit blocks or force-load chunks.
- `WorldProfile` and its registry resolve policy for existing worlds; they are not instance allocators.
- `ManagedWorldPathRules` validates a managed child path read-only. `WorldLifecyclePreviewService` composes path and live-state previews but does not create, load, unload or delete worlds.
- V2-23 world lifecycle preflight is a useful dependency, but no bounded world executor, template copier, backup/restore or instance cleanup adapter is present.

## Safety decision

Do not label a random area in a shared survival world as a private dungeon instance. That would not isolate players, mob damage, claims, block interactions or world events. Do not create ad-hoc world folders or copy templates from the dungeon service.

## Required P3 implementation sequence

1. Define an adapter-neutral instance lease with stable instance ID, dungeon/template ID, world identity, owner run ID, capacity, expiry and lifecycle state.
2. Add a bounded allocator with unique leases, idempotent release, orphan detection and restart reconciliation.
3. Add a managed-world provider that creates or loads only explicitly approved dungeon instance worlds, using a verified immutable template and bounded asynchronous file work.
4. Add isolated entry/exit, world-border and interaction/claim policy; refuse allocation if any required adapter is unavailable.
5. Add cleanup only after all participants/entities are gone and a verified recovery policy exists; never delete an unknown or player-owned world.
6. Verify on a disposable Paper server before enabling the feature by default.

## Dependency and remaining work

P3 depends on a concrete V2-23 managed-world executor and an approved template/retention strategy. The existing read-only path/preflight helpers are insufficient to claim instance support. This audit does not block independent dungeon objective, boss or challenge source work, but those activities must continue to fail closed where an isolated world is required.

## Verification

Read-only source inspection only. No world was created, loaded, unloaded, copied, reset, deleted or modified. No build, tests, Paper runtime, Java/Bedrock acceptance, deployment, merge or release was performed.

## Superseding implementation note — 2026-11-14

This original boundary audit is historical and its statement that no instance allocator/provider exists has been superseded by the later P3-01 through P3-06 source slices. The current branch now contains a bounded lease registry, approved-template Paper provider, run routing, participant return persistence and first-party protections. The current remaining gaps are broader third-party/claim/command isolation and disposable Paper acceptance. P3-07 now supplies staff-reviewed orphan inspection, atomic quarantine that preserves world data, and absent-folder lease reconciliation. Instance mode remains disabled by default and is not runtime-certified.
