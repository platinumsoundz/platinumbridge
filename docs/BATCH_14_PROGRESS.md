# Batch 14 — Companions, Mounts, Traversal and Vehicles

**Status:** SOURCE COMPLETE for the supported first-party starter workflows; advanced extensions explicitly deferred. Build and runtime verification are intentionally paused. See [Batch 14 Completion](BATCH_14_COMPLETION.md).
**Base:** `feature/standalone-core` at `df4eee82d1bb5cf4db149472f22bf03a6f138f88`
**Working branch:** `work/batch-14-and-source-backlog-2026-11-12`

## Owner direction

Batch 14 was previously deferred. The Owner has now explicitly asked to complete Batch 14 and close the remaining unfinished source-development work before beginning a fresh batch. The earlier hold is therefore lifted for this work package.

The build remains on hold by the Owner's latest instruction. Do not run Gradle, create/package a JAR, deploy, install, restart or alter MineKeep. Keep source implementation, build verification and runtime acceptance as separate evidence states.

## Existing foundations to preserve

- `AdventureModule` already registers vanilla tameable companions with owner identity, enforces a profile-backed active cap, supports sit/follow and roster release, and records bestiary/biome/activity progress.
- `VehicleModule` already provides a profile-owned starter minecart, rail-only deployment, owner checks and marker-based checkpoint racing.
- The Nether Star Adventure/Bestiary and Garage destinations already exist.
- Existing profiles, content IDs, permission/capability services, audit, configuration validation, UI dispatch and shared encounter/quest systems are authoritative. Do not create competing profile, item, economy, UI or permission systems.

## Batch 14 implementation scope

### Companions
- Durable roster and stable storage/retrieval with duplicate prevention and bounded capacity.
- Companion identity, owner protection, rename/cosmetic controls where supported, loyalty/progression and clear player feedback.
- Passive bonuses and active abilities with explicit opt-in switches, cooldowns, bounded effects and resource costs.
- Death, despawn, chunk unload/reload, owner logout, server restart, failed saves and full-roster cases must not duplicate or silently lose companions.
- Keep vanilla taming ownership intact; Platinum roster ownership is an additional, separate identity.

### Mounts and traversal
- Server-authoritative mount ownership, summon/recall, safe mount/dismount and rider validation.
- Land-first mount support using compatible vanilla rideable entities; movement/stamina/equipment settings must be bounded and independently configurable.
- Prevent unsafe dismounts, forced entry by non-owners, duplicate mounts, protected-region bypass and movement through unloaded/blocked terrain.
- Bedrock controls must have a simple supported fallback; do not claim feature parity without device acceptance.

### Vehicles
- Extend the current garage beyond the starter minecart with a clear, extensible vehicle registry and profile ownership.
- Add safe deployment/recall, ownership protection, durability/repair, fuel or energy costs, and passenger/cargo limits where supported.
- Keep vehicle movement server-authoritative and bounded; no uncontrolled chunk loading or world edits.
- Preserve existing tracks and race markers. Add course management and race progression only where it can be implemented without unsafe world mutation.
- Any vehicle class that cannot be safely implemented or supported on the current Paper/client stack must remain clearly disabled/Coming Soon rather than exposed as a broken control.

## Cross-cutting requirements

- Recheck permissions at action time; ordinary players may use their own companion/mount/vehicle controls, while staff-only configuration remains separately gated.
- Every persisted action must be save-before-success and rollback-safe.
- Add focused tests for rules, capacity, ownership, duplicate prevention, invalid config, cooldowns, save failures and recovery.
- Bound entity scans, scheduled tasks, active entities, storage size and per-tick work.
- Keep all new high-impact mechanics disabled by default until disposable-server acceptance.
- Update the Nether Star GUI in place; keep unfinished destinations hidden or explicitly Coming Soon.
- Preserve the existing MineKeep worlds, plugins, player data and live configuration.

## Remaining source backlog to close before a fresh batch

- **Batch 17 verification gate:** build/JAR inspection and disposable Paper acceptance. This is not the next feature-development batch and remains paused by the Owner. The Nether Star path is required to remain permission-free for ordinary players; `openPlayerMenu(Player)` is shared by the command and Nether Star interaction, while staff destinations remain individually gated. Runtime acceptance belongs to Batch 17.
- **Batch 18 source work:** the enum-to-dispatch comparison now covers all 52 menu pages and the route inventory is recorded in `docs/MENU_ACTION_MATRIX.md`. Continue the action-by-action review of slot semantics, item protection, action-time permissions, role boundaries, rollback-safe settings saves and player-facing failure messages. Live GUI acceptance remains paused.
- **Batch 19 source work:** finish code-level audits/fixes for guild treasury, moderation records, mailbox/teleport requests, marketplace settlement, profile/economy reward coupling, backup recovery and legacy coexistence. Crash/restart/restore drills remain paused.

## Explicitly not included while the build is paused

- No Gradle build/test execution, JAR packaging or checksum.
- No disposable Paper startup or live client test.
- No MineKeep upload, install, restart, config change or player-data migration.
- No merge to `master`, release, legacy-plugin removal or paid infrastructure.
- No claim of build-, runtime- or feature-verified status without the relevant evidence.

## Exit conditions

Batch 14 source work is complete only when each supported companion, mount and vehicle workflow is wired through the existing services and Nether Star UI, with safe configuration, permission checks, persistence/recovery, focused tests and updated feature-gap records. Unsupported or unsafe scope must be explicitly deferred with a reason and a disabled UI state.

The broader source backlog is ready for a fresh batch only after the remaining Batch 18/19 source gaps are either fixed or explicitly dispositioned. Build and runtime acceptance remain a separate later verification phase. The current numbered roadmap already contains Batches 17–19; the next new feature batch must be chosen after this source backlog is reconciled, not assumed to be Batch 17.


## Work completed in the current continuation

**Source-only commit series; no build or runtime checks were run.**

Added pure, independently testable safety-rule classes:
- `CompanionRosterRules`: bounded roster limits, duplicate/foreign identity rejection, capacity checks and non-negative release counts.
- `MountTraversalRules`: owner-only riding, safe loaded-destination summon/dismount requirements and finite bounded speed multipliers.
- `VehicleGarageRules`: garage deployment prerequisites, owner-only vehicle use and safe recall prerequisites.

Added `CompanionRoster`, which creates durable companion content-instance records, prevents duplicate entity UUID registration, tracks active/stabled/deceased states, and enforces capacity against persisted active records. `AdventureModule` now records the companion identity before reporting registration success, stores the instance UUID on the entity, retains deceased records as history, and removes a roster record on release. Failed tame saves cancel taming; release and cancelled-event rollback restore in-memory state when saving fails. The cancellation cleanup is deferred until all tame-event listeners have finished.

Added JUnit coverage:
- `CompanionRosterRulesTest`
- `CompanionRosterTest`
- `MountTraversalRulesTest`
- `VehicleGarageRulesTest`

The existing `PlayerProfileStoreTest` already covers round-tripping content-instance metadata and profile backup recovery. The new companion tests have **not** been executed because the build is paused. The garage now resolves spawn definitions through an immutable, validated vehicle registry. The only registered definition is the supported starter minecart; future vehicle types must be explicitly allow-listed rather than selected from arbitrary entity names. Registry validation tests are source-only and unexecuted.

The starter minecart now also has a durable content-instance record containing its entity/world identity and deployment state. New vehicle ownership is saved before the world entity is spawned, so a crash cannot leave a newly created cart without a garage record. Chunk-load reconciliation removes orphaned or duplicate marked carts when the authoritative profile record says they are stored or points to a different entity; it never forces a chunk load. The garage resolves that exact entity UUID instead of scanning every entity in every loaded world; an unloaded/missing entity does not cause a duplicate to be spawned. Existing carts can only be re-used when empty, on a nearby rail and in the owner's current world; the garage does not teleport carts across long distances or protection boundaries. When the owner destroys their cart, a deferred cleanup returns the saved record to the stored state; if that save fails, the in-memory record is restored to match the last durable deployed state rather than pretending recovery succeeded. The Adventure menu now also exposes a separate store action. The owner must be within 8 blocks of their own empty minecart in the same loaded world; the garage saves the stored state before removing the entity. It never teleports the cart or loads chunks. Both companion retrieval and vehicle deployment now consult the existing property claim service and require the actor's build rights inside a claimed chunk; if property protection is enabled but unavailable, spawning fails closed. The existing menu action continues to claim/deploy the starter cart through this service.

Companion death updates now restore the previous active roster record and counter in memory if the profile save fails, preventing a failed save from silently leaving a deceased entity recorded as active.

The companion stable/retrieve workflow is now wired behind `core.adventure.pets.stable.enabled: false`: sneaking and interacting with a registered companion while holding a lead saves its stable state before removing the entity; the paged Companion Roster menu can retrieve a stabled record at a nearby safe location in an already-loaded chunk, reattach the same roster identity to the new entity UUID, and roll back the spawn if the profile save fails. A chunk-load reconciliation pass now removes leftover entities from interrupted stable/retrieve operations and clears Platinum markers from pets whose roster record was released, without removing vanilla-tamed ownership. The feature remains disabled by default until staging acceptance.

Basic land-mount support now covers registered rideable tameables: the owner can mount a loaded horse-type companion from its roster, non-owners are blocked by a server-side mount event check, and unsafe dismounts are cancelled until the rider moves onto safe, loaded ground. The dismount guard does not teleport players, so it cannot bypass nearby protected-region or plugin teleport rules. No chunk is force-loaded. This is not yet an expanded mount system: there is no mount summon from unloaded areas, custom speed progression, stamina/fuel, mount inventory or breed/gear progression.

Companion renaming is now wired through an anvil-renamed name tag; the name is saved to the durable roster, applied to the entity and restored when its identity is reconciled. The pure roster rename rule has focused validation tests (not executed).

## Explicit scope dispositions

The following are deliberately **not part of the supported first source slice** and remain disabled/unavailable rather than being exposed as unfinished controls:

- **Missing companion recovery:** no automatic respawn is attempted when an entity UUID is not currently resolvable. An unloaded chunk and genuinely lost entity cannot be distinguished safely without loading chunks; automatic respawn could duplicate a pet. A future staff-reviewed recovery action must require explicit owner confirmation and durable audit.
- **Companion loyalty/passive bonuses/active abilities:** basic level/XP progression is implemented. Loyalty behaviours, stat bonuses and active abilities are deferred until gameplay feedback and the shared ability/resource/cooldown design are settled. No hidden bonuses are applied.
- **Advanced mount traversal:** current support is owner-only mounting of a loaded registered rideable companion and safe dismount checks. Remote summon, custom movement, equipment, mount stamina and Bedrock-specific controls are deferred until client/runtime acceptance.
- **Additional vehicle types and upkeep:** the validated registry intentionally exposes only the starter minecart. Cars, boats, aircraft, fuel, durability, repair, cargo and passenger upgrades are deferred until their movement and economy transactions can be accepted safely.
- **Remote vehicle recovery/recall:** the owner can store an empty nearby cart in the same loaded world. Remote teleport/recall is deliberately unavailable to avoid chunk loads, protection bypass and vehicle duplication. A staff recovery workflow for externally lost entities remains future work.
- **Bestiary and Exploration:** existing pages remain clearly read-only summaries. Interactive journal/map content is future work; no dead clickable action is advertised.

These dispositions close the source scope of the supported starter workflows without claiming the deferred systems exist. Any expansion requires its own implementation slice and acceptance criteria.

**Completion record:** [BATCH_14_COMPLETION.md](BATCH_14_COMPLETION.md). Source tests are committed but unexecuted; all build/runtime/feature verification remains open.
