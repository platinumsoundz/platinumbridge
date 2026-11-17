# Batch 14 — Supported Source Completion

**Result:** Supported first source slice implemented; advanced extensions explicitly deferred  
**Date:** 2026-11-12  
**Branch:** `work/batch-14-and-source-backlog-2026-11-12`  
**Base:** `feature/standalone-core` at `df4eee82d1bb5cf4db149472f22bf03a6f138f88`  
**Verification:** OPEN — no current-head build, test execution, JAR, Paper runtime or player acceptance is claimed.

## Delivered source workflows

### Companions
- Durable profile-backed content-instance roster with stable instance identity, entity UUID/type and active/stabled/deceased state.
- Duplicate registration prevention, configurable bounded active cap and roster-derived active counts.
- Owner-only sit/follow, release, lead-based stable and paged roster retrieval.
- Retrieval spawns only at a nearby safe location in an already-loaded chunk, restores the same roster identity, and rolls back if profile persistence fails.
- Legacy Platinum-marked pets can be migrated to durable roster identity when interacted with, with save-failure rollback.
- Owner rename through an anvil-renamed name tag; saved names are applied to the entity and restored during reconciliation/retrieval.
- Optional companion XP/level progression from eligible owner monster kills. The nearest active, loaded, owner-bound companion within a bounded radius receives XP; XP/level are saved in the content instance, capped by typed config, displayed in the roster, and rolled back on save failure. Disabled by default.
- Chunk-load reconciliation cleans stale/stabled/deceased/released markers without removing vanilla-tamed ownership.

### Mounts and traversal
- Owner-only mounting of supported loaded rideable tameables through the roster.
- Server-side non-owner mount rejection.
- Unsafe dismounts are blocked until the rider is on safe, loaded ground; no automatic teleport or forced chunk load is used.

### Starter vehicle
- Validated immutable vehicle registry; only the starter minecart is registered.
- Profile-owned durable vehicle instance and entity/world identity.
- Ownership saved before entity spawn; entity identity saved before success feedback.
- No global all-world entity scan and no duplicate deployment when the recorded vehicle is unloaded.
- Owner-only boarding/protection and nearby rail reuse.
- Separate Nether Star Adventure action to store an empty minecart when the owner is within 8 blocks in the same loaded world. Stored state is saved before entity removal; no teleport or chunk load.
- Vehicle deployment and companion retrieval check the existing property claim service and require build rights inside claimed chunks. If property protection is enabled but unavailable, spawning fails closed.

## Focused source tests added

- `CompanionRosterRulesTest`
- `CompanionRosterTest` — identity, capacity, stable/deceased counts, rename, progression caps, overflow safety and reattachment.
- `MountTraversalRulesTest`
- `VehicleGarageRulesTest` — ownership, deployment, safe local storage and entity reconciliation.
- `VehicleRegistryTest`
- `ConfigSchemaTest` — bounded, disabled-by-default companion progression settings.

These tests have **not** been executed because the Owner has paused builds.

## Explicitly deferred extensions

These are not presented as completed features and remain unavailable/disabled:
- Automatic recovery of an entity that cannot be resolved: unloaded chunks and genuinely lost entities cannot be distinguished safely without chunk loading; automatic respawn could duplicate companions/vehicles. Future recovery needs a staff-reviewed, owner-confirmed, audited workflow.
- Loyalty behaviours, passive bonuses and active companion abilities: defer until gameplay feedback and the shared ability/resource/cooldown design are settled.
- Remote mount summon, custom movement, equipment, stamina and Bedrock-specific mount controls: defer until Paper/client acceptance.
- Extra vehicle types (cars/boats/aircraft), remote recall, fuel, durability, repair, cargo and passenger upgrades: defer until movement, property and economy transactions can be accepted safely.
- Interactive Bestiary and Exploration journal/map: current pages remain read-only summaries, not dead-end interactive controls.

## Safety and verification boundary

- All new gameplay features remain disabled by default pending staging acceptance.
- No Gradle build/test, JAR packaging, Paper startup, Java/Bedrock client session or MineKeep operation was performed.
- No merge, release, deployment, production config change, player-data migration or legacy-plugin removal was performed.
- Batch 17 build/JAR/Paper acceptance remains a separate gate and is paused by Owner instruction.

**Batch 14 source scope is complete for the supported first-party starter workflows above.** The deferred extensions remain future feature work, not hidden unfinished controls. See [Batch 14 Progress](BATCH_14_PROGRESS.md), [Batch 14 Source Audit](BATCH_14_SOURCE_AUDIT.md) and [Gameplay Feature Checklist Audit](GAMEPLAY_FEATURE_CHECKLIST_AUDIT_2026-11-12.md).
