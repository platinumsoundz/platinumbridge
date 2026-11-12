# Batch 14 — Source Audit and Implementation Order

**Audit date:** 2026-11-12  
**Audited branch:** `work/batch-14-and-source-backlog-2026-11-12`  
**Audited base:** `feature/standalone-core` at `df4eee82d1bb5cf4db149472f22bf03a6f138f88`  
**Status:** Supported first source slice implemented; advanced extensions explicitly deferred. Build and runtime verification remain intentionally paused.

## Evidence reviewed

- `src/main/java/com/platinum/core/adventure/AdventureModule.java`
- `src/main/java/com/platinum/core/vehicle/VehicleModule.java`
- `src/main/java/com/platinum/menu/PlatinumMenu.java`
- `src/test/java/com/platinum/core/vehicle/RaceCourseRulesTest.java`
- Existing Batch 14 scope and the current rebaseline roadmap.

This is a source inspection only. No Gradle task, build, test execution, JAR packaging, Paper startup or MineKeep operation was performed.

## Current implementation found

### Companions — partial foundation

- Vanilla tameable entities can be registered when a player tames them.
- Ownership marker and owner UUID are stored on the entity using persistent data.
- Active/tamed counts are stored as profile statistics.
- A configured active limit is enforced at tame time.
- Owners can toggle sit/follow for entities implementing Bukkit's `Sittable` interface.
- Sneak-interact with shears releases the entity from the Platinum roster while preserving vanilla tame ownership.
- Death decrements the active count and notifies an online owner.

### Companions — gaps / risks

- There is no durable roster of entity UUIDs or stable stable/recall storage workflow.
- The profile counter is not reconciled against loaded entities after restart, unload, despawn or failed save. It can drift from reality.
- There is no duplicate-registration guard based on a stable companion identity.
- There is no rename, cosmetic, loyalty, progression, passive bonus or active ability system.
- No focused companion tests were found in the test tree.
- The current tame handler saves the profile before setting entity persistent markers; the later cancelled-event rollback relies on those markers, so the event lifecycle and failure paths need careful review.
- The current release action removes the marker after profile save but does not offer a recovery path if the entity unloads or disappears during the interaction.

### Mounts and traversal — not implemented in the audited module

- No dedicated mount ownership, summon/recall or rider validation service was found in the inspected adventure/vehicle source.
- No bounded stamina/equipment integration for mounts was found.
- No safe-dismount or blocked/unloaded terrain rules were found.
- Mount support must be land-first and limited to compatible vanilla rideable entities until platform acceptance exists.

### Vehicles — partial foundation

- The garage supports one profile-owned starter minecart.
- Deployment is restricted to an existing rail with clear space above it.
- The minecart carries a vehicle content ID and owner UUID.
- Non-owners are prevented from entering, damaging or destroying the marked minecart.
- If the owner's existing cart is found in the same world, it is reused; a cart in another world is removed.
- Checkpoint racing uses operator-placed start/checkpoint/finish marker blocks and stores race progress/results in the profile.

### Vehicles — gaps / risks

- The garage has no extensible vehicle definition/registry beyond the single starter minecart.
- There is no explicit recall command/API or safe recall state handling.
- The owner scan loops through every entity in every loaded world during deployment; replace this with a bounded, indexed ownership lookup or a bounded local scan.
- Cross-world handling currently removes the old cart rather than safely transferring/recalling it.
- There is no durability/repair, fuel/energy, passenger/cargo capacity or vehicle progression.
- Race results save to the profile before XP is granted, but the reward is not part of a durable idempotent reward transaction; review before expanding rewards.
- Course authoring/management is not present; marker blocks are read-only and manually placed.

### Nether Star menu

- Adventure and Garage destinations already exist in the menu source.
- The menu should expose only working controls. Unfinished companion, mount and vehicle actions must be hidden or labelled Coming Soon until their workflows are implemented.
- Ordinary player menu access remains separate from staff-only configuration and diagnostics permissions.

## Required implementation sequence

1. **Companion identity and roster:** stable UUID identity, bounded roster storage, duplicate prevention, owner checks, durable register/release and reconciliation behaviour. Do not count a companion as active merely because a counter says so.
2. **Stable/recall workflow:** owner-only stable and retrieve actions, safe entity lookup, full-roster handling, save-before-success and failure messages. Do not silently delete companions to enforce limits.
3. **Companion quality-of-life:** supported rename/cosmetic controls, loyalty/progression, and opt-in passive/active abilities behind independent disabled-by-default settings, cooldowns and bounded effects.
4. **Mount service:** separate owner-bound mount identity, summon/recall, passenger validation, safe dismount, movement/stamina bounds and protection against region/terrain bypass. No custom physics or chunk forcing.
5. **Vehicle registry and garage:** registry-backed definitions, profile ownership, safe deployment/recall, owner protection and bounded entity lookup. Keep minecart as the first supported vehicle.
6. **Vehicle upkeep:** only add durability/repair and fuel/energy after their costs can be saved atomically through existing profile/economy services. Unsupported passenger/cargo systems stay disabled.
7. **Race course improvements:** add safe course metadata and progression only if it does not require world mutation. Preserve existing marker compatibility.
8. **GUI integration:** wire each supported workflow into the existing Adventure/Garage pages, add action-time permission/ownership checks, and clearly gate unsupported features.
9. **Focused tests and docs:** pure rules tests for capacity, duplicate identity, ownership, cooldowns, config clamping and safe spawn/dismount decisions; add failure/recovery tests where the existing test harness allows.

## Global acceptance rules

- Profile and content services remain the authoritative ownership/persistence layer.
- Never introduce a second economy, profile store, inventory identity or permission system.
- All player-owned actions recheck ownership and capability at action time.
- Persist state before telling the player an action succeeded; restore in-memory state on failed saves.
- Bound entity scans, scheduled work, roster size, active entities and per-tick work.
- No forced chunk loads, world edits, unsafe teleports, protected-region bypass or cross-world entity deletion as a normal recall path.
- All new high-impact mechanics remain disabled by default until disposable-server acceptance.
- Keep Java as first acceptance target; expose Bedrock-safe fallback controls and do not claim parity without device tests.

## Separate unfinished work outside Batch 14

Batches 18 and 19 still require source-level audits/fixes for menu journeys, permission boundaries, persistence, economy settlement, moderation, mailbox/teleport requests, guild treasury and legacy coexistence. Their disposable-server acceptance remains paused. Batch 17's build/JAR/Paper lifecycle gate is also paused by Owner instruction.

## Exit decision

At the time of this baseline audit, Batch 14 was **not complete**. The follow-up implementation status below records which of these original gaps have since been addressed; the branch remains source-incomplete until the remaining supported scope is implemented or explicitly deferred.


## Follow-up implementation status — 2026-11-12

The original findings above were the baseline audit, not a statement that all gaps remain open. Since that audit:
- Companion content-instance identity is now registered and saved during taming; entity UUIDs are linked to profile records.
- Companion death retains a deceased roster record; profile changes now roll back in memory if the death-state save fails. Release and stable/retrieve flows also retain their rollback guards.
- Owners can rename their registered companion with a name tag renamed in an anvil. Names are stripped to plain text, limited to 32 printable characters, saved to the existing content instance, applied to the entity, and reapplied during entity reconciliation.
- Optional companion progression awards bounded XP to the nearest active, loaded, owner-bound companion when its owner defeats a non-spawner monster within the configured radius. Level/XP are stored in the same content instance, capped by validated settings, shown in the roster UI and rolled back if saving fails. The feature defaults off.
- Chunk-load reconciliation removes stale/stabled/deceased marked entities and clears Platinum markers after release; interaction/mount/death paths can restore missing entity markers from an active durable record after an interrupted registration. Legacy Platinum-marked pets without instance IDs are migrated on interaction after owner and roster-capacity checks; the migration now rolls back its in-memory roster/counter changes if the profile save fails.
- An opt-in stable/retrieve workflow and paged roster UI have been added. Retrieval uses safe loaded locations and reattaches the same roster record to the newly spawned entity.
- Registered rideable companions now have owner-only mounting and guarded safe dismount handling. Unsafe dismounts are cancelled until the rider moves onto safe, loaded ground; no automatic teleport is used, avoiding protection-boundary bypass. Safe retrieval requires a loaded, safe destination and does not force-load chunks.
- Vehicle spawning now uses a validated immutable allow-list registry. Only the starter minecart is currently registered; additional vehicle types remain unimplemented.
- Starter minecarts now store a persistent entity UUID in the owner's profile, avoid global world entity scans and refuse to create duplicates when the recorded cart is unloaded. The owner can store a nearby empty cart through the Nether Star Adventure page; the stored state is saved before entity removal and no teleport/chunk load occurs.
- Companion retrieval and starter vehicle deployment now consult the shared PropertyService; claimed chunks require the actor's existing owner/trusted/guild build rights. If the property service is unavailable while property protection is enabled, the spawn is blocked.
- Vehicle spawning now uses a validated immutable allow-list registry. Only the starter minecart is currently registered; unsupported types cannot be spawned by supplying arbitrary entity names.
- Existing garage carts can only be re-used when empty, on a nearby rail and in the owner's current world; long-distance/cross-region teleporting is disabled. Owner destruction returns the vehicle record to stored state, with in-memory rollback if the persistence update fails.
- All of these changes remain source-only and unverified at runtime because the build and server phase is paused.
