# V2-01D — Built-in NPC action authorization crosswalk

**Date:** 2026-11-14  
**Repository:** `platinumsoundz/PlatinumBridge`  
**Branch:** `feature/standalone-core`  
**Starting commit:** `41acb22000cd3460642029a91fd6ce8787489206`  
**Scope:** static route/permission audit and regression-test authoring  
**Status:** built-in NPC action-to-capability mapping reviewed; test authored, not run.

## Confirmed source flow

- `PopulationModule` registers the built-in guide, quest and banker actions during module startup. Companion recruitment and rescue actions are registered only when the companion feature is enabled.
- The action registry is frozen after registration; actions cannot execute while registration remains open.
- `PopulationModule.executeAction` rejects disabled interactions, unknown or mismatched persisted NPC identities, and invalid live mannequin identity. Where a live runtime entity is supplied, it checks entity type, world, an eight-block interaction radius, registered population identity, role and faction.
- The module wrapper checks the general `population.interact` permission before dispatch.
- `PopulationActionRegistry.execute` then checks the NPC role, owner requirement, safe-zone/protected-target rules for world-mutating actions, and the action-specific permission. Handler exceptions and null results fail closed.
- Each `PopulationActionDefinition` enforces the stable permission convention `platinum.population.action.<actionId>`.

## Complete built-in registration inventory

The active source registers 29 built-in action definitions:

| Family | Count |
|---|---:|
| Guide information | 4 |
| Quest board and quest acceptance | 14 |
| Read-only banker balance | 1 |
| Companion recruitment | 2 |
| Companion rescue begin/claim | 8 |
| **Total** | **29** |

Static comparison found a matching `CapabilityService.standard()` capability ID and identical permission node for every registered action.

## Change

Added a source regression test that constructs all five built-in registration groups without executing their handlers, freezes the registry, and verifies every action has the matching capability ID and permission mapping. The test also pins the current 29-action baseline so future additions/removals are reviewed deliberately.

The test is authored only and has **not** been run.

## Remaining V2-01 authorization work

This closes the built-in NPC action-to-capability crosswalk only. It does not prove the complete command/menu route matrix, per-action audit logging, console/player policy, all target ownership checks, or Java/Bedrock UI parity. Those remain separate source and runtime acceptance items.

## Verification boundary

No tests, Gradle tasks, compilation, CI, JAR packaging, Paper/client sessions, MineKeep/live-server operations, deployment, merge or release were performed.

## Next source batch

Continue the V2-01 command and menu action matrix, tracing each mutating route to its service-layer permission, module/feature readiness, world ownership, confirmation, transaction and audit behaviour.
