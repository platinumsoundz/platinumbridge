# V1 Living Population and Companions — Progress

**Date:** 2026-11-13  
**Branch:** `feature/standalone-core` (working branch; no merge or deployment)  
**Specification:** [V1 Living Population and Companion System](V1_LIVING_POPULATION_AND_COMPANIONS_SPEC_2026-11-13.md)

## Work started

- Owner-approved feature scope and acceptance requirements recorded.
- Ten delivery batches defined: LP-01–LP-07 and CP-01–CP-03.
- Existing companion source audited before changing behaviour.

## Existing source findings

- `AdventureModule` already provides partial tameable-companion support: ownership markers, saved roster registration, name tags, sit/follow toggle, stable/retrieve methods and progression hooks.
- `core.adventure.pets` is disabled by default; `maximum-per-player` currently defaults to 3. Stable and progression are independently disabled.
- Companion death currently marks the roster record `DECEASED`; no recoverable automatic respawn cycle has been implemented.
- `MobProfileModule` has vanilla monster profiles/nameplates and pack identity, but it is not the requested faction-based Living Population system.
- No dedicated NPC identity, faction, gathering, persistent inventory or Living Population framework was found in the inspected source.

## LP-01 technical feasibility findings

Reviewed the configured Paper API generation (`26.1.2.build.74-stable`) and its public API documentation.

- Paper exposes `LivingEntity`/NPC-related interfaces and normal entity spawning, but the public API does not expose a general-purpose factory for creating a true server-side `Player` NPC with player skin and full player rendering.
- Paper's `Mob#setTarget(LivingEntity)` can direct a mob at a living entity, and `EntityTargetEvent#setTarget` can replace its target. This provides a possible route for mobs to attack a server-side NPC entity, but natural target selection and combat behaviour still require a runtime prototype.
- A packet-only player illusion would not be a sufficient server-side combat entity.
- Therefore LP-01 must compare: (a) native living entity plus controlled player-like presentation, and (b) an optional, explicitly versioned disguise/NPC adapter. No NMS or third-party dependency has been selected.
- Exact player-skin rendering, vanilla mob targeting, tab-list exclusion, damage attribution, drops and persistence must be proven together before selecting the production representation.

## LP-01 candidate discovered: Paper Mannequin

The Paper 26.1.2 API exposes `org.bukkit.entity.Mannequin` as a damageable `LivingEntity`, with a configurable `ResolvableProfile` skin, equipment, visible name/description, and an immovable toggle. It is not a `Player` or `Mob`, so it should not occupy a player slot or appear as a real online player. This is a promising native visual/entity candidate for the requested player-like NPC.

Paper's `Mob#setTarget(LivingEntity)` accepts a living entity, so hostile mobs can potentially be directed at a mannequin. However, the API signatures alone do not prove that vanilla pathfinding/melee attacks work correctly against a mannequin, nor that it can be moved with reliable collision-aware AI. Those are the decisive LP-01 runtime tests.

**Provisional direction:** prototype a Paper Mannequin as the visible/player-skin entity, with Platinum-owned movement/behaviour logic and controlled mob targeting. Do not select it for production until a disposable Paper test proves damage, attack animations/knockback, pathfinding, nameplate, equipment, death/loot, chunk persistence and no player-list/slot impact. If any critical requirement fails, evaluate an explicitly versioned adapter rather than silently falling back to a packet-only illusion.

## Delivery plan (10 batches)

| Batch | Scope | Status |
|---|---|---|
| LP-01 | Entity representation, appearance, nametag and mob-targeting feasibility | Source complete: native Paper Mannequin adapter and public-API target assignment; runtime proof deferred |
| LP-02 | Stable NPC identities, roles, factions and persistence | Source complete: identity model, bounded YAML repository, transactional directory and module lifecycle |
| LP-03 | Friendly/neutral solo roaming and hostile group patrols | Partial: faction relations, daily routines, stable patrol-group model, safe loaded-waypoint planner, bounded routine/patrol persistence, validated behaviour directory and conservative physics-based Mannequin steering; route scheduling, obstacle detours and live AI loop remain open |
| LP-04 | Combat, defeat and respawn | Partial: durable life-state model/storage, role/faction/safe-zone combat policy, opt-in defeat capture, safe loaded-home respawn coordinator and explicitly gated primary-thread respawn task; crash-window exact-once proof and active combat integration remain open |
| LP-05 | Resource gathering, inventories and hostile loot | Partial: durable bounded NPC inventories, receipt-backed idempotent deposits, natural-resource block extraction journal, crash reconciliation and safe block restoration; scheduled gather selection and hostile loot transfer remain open |
| CP-01 | Companion ownership, recovery and respawning | Source complete: stable owner-bound roster, delayed safe recovery, health/equipment/horse-inventory snapshots and duplicate-drop prevention; runtime proof deferred |
| CP-02 | Acquisition catalogue, recruitment/rescue and menus | Partial: four-family catalogue, evidence-gated quest/achievement/exploration/event grants, live friendly-NPC wolf/horse recruitment actions, trusted proof ledger, journalled in-game currency marketplace and owner-scoped read-only purchase history; a distinct rescue gameplay trigger remains open |
| CP-03 | Follow/stay/defend/attack/stable management | Source complete: owner-scoped roster/menu and command controls, summon/stable/rename/release, persistent FOLLOW/STAY/DEFEND stances, owner-defence response, and explicit line-of-sight hostile attack commands guarded by safe-zone and property-claim checks; runtime acceptance deferred |
| LP-06 | Safe NPC interactions and registered actions | Partial: bounded frozen action registry, four read-only friendly guide services and an owner-bound right-click service menu; transactional quest/recruitment/banking handlers remain open |
| LP-07 | Configuration, permissions, performance and acceptance | Partial: independent master/child gates including respawning, bounded runtime limits with startup warnings for invalid values, shared tick budget, declared permission nodes and a read-only `/platinum population status` report; live metrics and final acceptance remain open |

## Verification and safety

- LP-07 continuation: `PopulationRuntimeLimits.from(section, warning)` now reports every out-of-range configured numeric limit and safely substitutes its documented default. PopulationModule routes those warnings to the plugin logger. Missing values remain quiet and use defaults. Test source covers invalid values and warning count; not executed.
- LP-04 continuation: due-respawn lookup now returns a rotating bounded page rather than copying the full life-state directory each pass; unresolved early records cannot permanently starve later due NPCs. The coordinator processes no more than the configured per-tick update cap, and a primary-thread repeating task is registered only when the separate `respawning` child feature is enabled. It continues to defer unloaded/unsafe home areas and manual-review states; exact-once entity/chunk persistence remains unproven.
- CP-02 continuation: added a read-only purchase-history query scoped to the requesting owner and capped at 21 newest records, plus a menu view showing status, Platinum price, UTC update time and purchase receipt ID. It does not expose other players' transactions or offer mutation/refund controls.
- Added `PopulationExtractionRecord` and `PopulationExtractionJournal`: each natural-resource extraction receives a stable transaction UUID and a durable PREPARED → BLOCK_REMOVED → INVENTORY_COMMITTED → COMPLETE lifecycle, with ABORTED and REVIEW_REQUIRED paths. The journal is bounded (20,000 records / 8 MiB), schema-versioned, backup-protected, symlink/path checked and uses forced temporary writes plus mandatory atomic replacement.
- Added schema-v2 NPC inventory deposit receipts. A transaction receipt is saved in the same durable inventory snapshot as the accepted item payload, so a retry after a crash detects the existing receipt instead of granting the items twice. Legacy schema-v1 inventory files remain readable.
- Added `PopulationResourceExtractionService`: validates the live registered NPC identity, role/faction markers, proximity, loaded chunk, schedule window, resource classifier, tile-entity exclusion, safe-zone/claim checks, cooldown and complete inventory capacity before removing a block. It never force-loads chunks, drops resources into the world, or grants player rewards.
- Extraction stores the original block data and full drop payload before changing the world. After block removal, it commits the items and receipt together, then advances the journal. On recovery, a missing receipt causes an idempotent deposit if the block is still removed; if the inventory cannot accept the whole payload, the original block is restored rather than losing the resource. Changed or ambiguous block states remain in REVIEW_REQUIRED and are never replayed automatically.
- Added `PopulationExtractionRecoveryListener` and bounded startup reconciliation for already-loaded chunks. Chunk-load recovery is registered when gathering is enabled or unresolved extraction records exist; no chunk is force-loaded. Added focused extraction record and journal test source; tests have not been executed.
- Wired the public `PopulationModule.extractResource` entry point behind the gathering feature flag, applying the module's gather cooldown and existing Spawn Village/property-claim checks. It rejects incomplete caller inputs before invoking the resource classifier.

- Added `PopulationNpcIdentity`, a UUID-based immutable identity model with role, stable faction ID, display name and home world/block anchor.
- Added a version-1 map codec with strict validation for required fields, UUIDs, role values, namespaced world keys, faction IDs and integer coordinates.
- Added focused JUnit test source for identity validation, repository backup recovery/corruption handling and directory mutation persistence. Tests have not been executed.
- Added `PopulationNpcRepository` with an 8 MiB file bound, 5,000-identity cap, symlink/unsafe-path rejection, primary/backup recovery, schema checks, duplicate detection, temporary writes and atomic replacement where supported.
- Added `PopulationNpcDirectory`, which requires an explicit load and persists each registration/update/removal before publishing the in-memory change.
- Added `PopulationModule` and registered it in Platinum bootstrap. It loads the durable identity directory but deliberately does not spawn entities or schedule AI yet.
- LP-02 source scope is complete. Build/runtime verification is intentionally excluded under the Owner's source-only instruction.
- Extended `CompanionRoster` with a recoverable state, recovery timestamp and last-known home anchor while retaining the stable content-instance UUID and progression.
- Companion defeat now records a configurable recovery deadline (default 60 seconds) and last-known world/block location. A bounded periodic task attempts recovery only for online owners, at an already-loaded and safe home area, with property protection checked and no chunk force-loading.
- Recovery creates a replacement tameable entity, restores owner/name/roster markers, persists the new entity reference and rolls back the new entity and in-memory record if the profile save fails. Offline owners and unavailable/unsafe/unloaded home areas remain pending rather than spawning elsewhere.
- Added `CompanionRecoverySnapshot` using Paper's NBT item-stack codec with a strict 64 KiB serialized-size cap. It captures equipment, horse inventory and the last pre-lethal health fraction; restores those values to the replacement companion; and removes only matching captured quantities from death drops after the owner profile save succeeds. Unmatched drops remain untouched.
- Added a lethal-damage listener to record the companion's health immediately before the final hit. Older roster records without snapshots recover with a conservative 50% health fallback.
- `CompanionRoster.reattach` now clears recovery snapshot and home metadata only after the replacement entity has been restored. If profile saving fails, the old recoverable record is restored and the spawned replacement is removed.
- CP-01 source scope is complete. This is source completion only: recovery, equipment fidelity and item de-duplication have not been runtime-tested.
- Added `MannequinPopulationEntityAdapter` using the Paper API: spawns a damageable `Mannequin` living entity, applies a supplied player skin profile or Paper's default profile, shows a role-coloured nameplate/description, tags stable NPC identity/role/faction in PDC, and exposes safe identity lookup plus `Mob#setTarget` assignment.
- The adapter is wired into the dormant `PopulationModule`. Because Mannequin is a `LivingEntity`, not a `Player`, it does not become a real online player or consume a player slot/tab-list entry. The adapter assigns vanilla mobs' targets through the public `Mob#setTarget(LivingEntity)` API. LP-01 source scope is complete; actual pathfinding/attack behaviour remains an explicitly deferred runtime proof. No NMS or third-party dependency was introduced.
- Added `PopulationFactionRelations`: symmetric, explicit faction alliances/hostilities with neutral-by-default cross-faction behaviour. This is reusable by Living Population, guards, companions and future V2 faction/settlement systems.
- Added `PopulationBehaviourRules`: shared role restrictions (hostiles patrol; friendly/neutral inhabitants remain solo), schedule-action permissions, and attack/assist decisions that fail closed in safe zones or against protected targets.
- Added `PopulationSchedule`: validated non-overlapping Minecraft-day routine windows for roam, patrol, guard, gather, trade, assist, rest and return-home actions. This can later drive service NPC schedules without tying those services to the population entity implementation.
- Added `PopulationPatrolGroup`: stable leader/member/faction/route data model with bounded group size and route length. It enforces the owner rule that a patrol group has multiple unique members and one leader.
- Added `PopulationBehaviourRepository`: schema-versioned, bounded, backup-protected and fail-closed persistence for per-NPC daily schedules and stable patrol routes. It validates declared counts, route coordinates, unique IDs and size limits; writes through a forced temporary file and mandatory atomic replacement.
- Added `PopulationBehaviourDirectory`: loads only after NPC identities, validates schedule actions against NPC roles and patrol membership against the identity directory, and persists schedule/patrol mutations before publishing them in memory. Supports read-only snapshots and per-NPC patrol lookup.
- Wired the behaviour repository/directory into the dormant `PopulationModule`; schedule and patrol data now load at module startup, but no NPCs are spawned and no AI is scheduled.
- Added `PopulationRoamingPlanner`: selects a safe waypoint only in an already-loaded chunk, inside the world border, on a solid floor with clear feet/head space, and accepted by an injected region/claim predicate. It never loads chunks and does not itself move entities.
- Added `PopulationMannequinMovementAdapter`: applies short-range physics steering to Paper Mannequins without teleporting. It checks the destination, next movement step, loaded chunk, world border, region predicate, floor support and feet/head clearance; it can attempt a small grounded step-up, and stops at unsafe gaps or blocked/two-block obstacles. It deliberately does not claim full pathfinding or obstacle detours.
- Started LP-04 with `PopulationNpcLifeState`: stable ACTIVE, RESPAWN_PENDING and RECOVERY_REVIEW states, bounded respawn deadlines, death location/cause, overflow-safe deadline calculation and explicit manual-review state that is never automatically respawned.
- Added `PopulationNpcLifeRepository`: bounded, schema-versioned, backup-protected persistence with strict field validation, forced temporary writes and mandatory atomic replacement.
- Added `PopulationNpcLifeDirectory`: requires NPC identities to load first, refuses orphan life-state records, persists defeat/review/activation transitions before publishing them, caps respawn delays at seven days and exposes only due RESPAWN_PENDING records to a future coordinator.
- Wired the life-state repository/directory into the dormant `PopulationModule`.
- Added `PopulationNpcCombatPolicy`: hostile-only player attacks, explicit faction hostility for NPC-vs-NPC attacks, friendly-only player assistance, safe-zone/protected-target blocks, mob-target eligibility for NPCs, and no default player XP/quest/currency rewards or carried-inventory drops.
- Added `PopulationNpcDefeatListener`: when `core.population.enabled` is explicitly enabled, captures tagged Mannequin deaths into durable life state, clears vanilla XP/drops, and blocks automatic respawn if the stable NPC ID or persistence is invalid. Respawn delay is bounded to seven days (default 60 seconds).
- Added opt-in `core.population.enabled: false` and `core.population.respawn-delay-seconds: 60` defaults. The listener is not registered while the feature remains disabled.
- Added `PopulationRespawnPlanner`: selects a safe home-area spawn only in already-loaded chunks, inside the world border and caller-approved region, with solid support, clear space, no nearby players and no nearby living-entity crowding. Proximity checks refuse to inspect a radius if any intersecting chunk is unloaded.
- Added `PopulationNpcRespawnCoordinator` and `PopulationRespawnTickResult`. The coordinator processes only due durable life states and spends from the shared per-tick budget; it waits for the home search area to be already loaded, searches for the same stable NPC UUID before spawning, moves ambiguous duplicate/mismatched entities to manual review, and only creates a new Mannequin at a safe home point.
- If the life-state save fails after a new entity is spawned, the coordinator removes that entity and leaves the durable respawn pending. If a matching entity is already present after a restart while the life state is pending, it reconciles the state instead of spawning another.
- Added a separate `respawning` child feature gate, default off, and exposed the coordinator through `PopulationModule.tickRespawns`. No automatic task is scheduled and no live NPC is spawned by this source change.
- Important durability boundary: Bukkit entity/chunk persistence and the YAML life-state file are separate stores, so this coordinator does not claim atomic exactly-once spawning across every power-loss window. Runtime acceptance must cover the interval between marking ACTIVE and the entity chunk being saved; unresolved or conflicting states must remain reviewable rather than silently duplicated.
- Added `PopulationActionContext`, `PopulationActionDefinition`, `PopulationActionHandler`, `PopulationActionResult` and `PopulationActionRegistry` as the LP-06 action framework. It requires player UUID actors (no console actor), stable permission-to-action mapping, role allowlists, optional owner checks, safe-zone/protected-target blocks for world mutations, unique bounded registration and explicit freeze before execution. It never dispatches commands or impersonates console; permission and handler failures return fail-closed results.
- Added `PopulationBuiltInActions` with four read-only friendly guide services: welcome, quests, exploration and dungeons. These return bounded plain guidance only; they do not issue rewards, modify the world or execute commands.
- Wired the frozen action registry into `PopulationModule`. Its public execution path requires the interactions child feature to be enabled and confirms the supplied NPC identity exactly matches the durable directory record before dispatch.
- Added `PopulationInteractionMenu`, a right-click listener for registered Mannequins. It cancels default interaction, verifies the runtime role/faction markers against the durable identity, requires the stable interact permission, and opens an owner-bound service menu showing only actions allowed for that NPC role and the player's action permissions.
- Added trusted friendly-NPC recruitment actions for wolf and horse companions. The action context now carries the live entity UUID; `PopulationModule.executeAction` resolves it without loading chunks and revalidates the entity's stable NPC UUID, role and faction markers against the durable directory before dispatch.
- Recruitment requires the NPC to be FRIENDLY, the player to pass both the base interaction permission and the action-specific permission, and the Adventure/pets features to be enabled. The server creates a stable evidence reference from the NPC UUID and catalogue family, records it in the player's profile, and grants a STABLED companion through the existing idempotent acquisition service. It does not capture, remove or transform the NPC.
- Made trusted recruitment/rescue evidence issuance retry-safe: an already-persisted proof is accepted as valid on retry without another profile write. This allows a failed companion-grant save to be retried without inventing new proof or duplicating ownership.
- Menu clicks are cancelled, bound to the player who opened the menu, and revalidate the durable NPC identity before dispatch. Current services are read-only guidance only; no commands, rewards, inventory changes or world mutations are available through the menu.
- The interactions feature flag remains off by default; no listener or menu is registered unless explicitly enabled.
- Added `PopulationRuntimeLimits` for world/chunk population caps, per-tick work, spawn radius, respawn delay, gathering cooldown and movement speed; all values are bounded and invalid values fall back to safe defaults when read from config.
- Added `PopulationTickBudget` to share a fixed per-server-tick operation allowance across future spawn, movement, combat and gathering loops. Repeated requests in the same tick cannot refill the budget.
- Added stable `PopulationPermissions` IDs for view, interact, manage, spawn, remove, debug and admin operations.
- Declared the population permission nodes in `plugin.yml`, including default-allowed read-only guide actions and operator-only management/diagnostics permissions.
- Added `/platinum population status`, gated by `platinum.population.debug`, to report stored identity/schedule/patrol/inventory counts, pending/review respawns, remaining tick allowance and each feature gate. The output explicitly distinguishes stored identity counts from live loaded-entity counts and makes no changes.
- Updated `PopulationModule` diagnostics to read one immutable life-state snapshot for the report.
- Added `PopulationFeatureFlags` with independent spawning, roaming, combat, gathering, interaction and companion switches. The master population switch overrides all child switches; every child defaults off.
- Wired runtime limits, feature flags and the tick budget into `PopulationModule`; the defeat listener registers only when both the master gate and combat child gate are enabled.
- Added source tests for combat decisions, life-state transitions, persistence, inventory record/deposit behaviour, catalogue/acquisition rules, stabled roster acquisition, action-registry safety, feature gates, runtime limits and tick budgets. They have not been executed.
- Started LP-05 with `PopulationNpcInventoryRecord`, a defensive serialized item snapshot bounded to 64 slots and 64 KiB.
- Added `PopulationNpcInventoryRepository` with a 32 MiB file bound, 5,000-inventory cap, schema/count checks, malformed-item rejection, backup recovery, forced temporary writes and mandatory atomic replacement.
- Added `PopulationNpcInventoryDirectory`, which validates stable NPC identity references and persists replacements/deposits before publishing them. Resource deposits merge compatible stacks into the 36 carried slots, preserve six equipment slots, return leftovers, and do not report accepted quantities until persistence succeeds.
- Added `PopulationNpcEquipmentAdapter` with a fixed 42-slot layout: 36 carried slots, four armour slots, main hand and offhand. It binds snapshots to the supplied stable NPC UUID.
- Added `PopulationGatheringRules`: only scheduled GATHER actions may gather allowlisted natural resources; protected regions, safe zones, tile entities, full inventories and cooldowns block the action. Gathering never grants nearby players XP/quest/currency rewards.
- Started CP-02 with `CompanionCatalogueEntry`, `CompanionCatalogue` and explicit `CompanionAcquisitionSource` values: recruitment, rescue, marketplace, achievement, quest, exploration and event. The initial catalogue is wolf/protector, cat/pet, horse/mount and parrot/scout.
- Marketplace prices remain unset for every initial entry. Added an explicit disabled-by-default in-game currency marketplace configuration; an owner must enable it and set a positive price for each family. No real-money purchase path is introduced.
- Added `CompanionAcquisitionRules` to reject unsupported sources, duplicate catalogue ownership, ownership-cap overflow and unconfirmed/underfunded marketplace purchases.
- Added package-scoped `CompanionRoster.registerOwned` to create a durable STABLED ownership record only through the acquisition service for approved non-marketplace routes, without capturing or spawning a wild creature. Duplicate catalogue ownership is rejected; marketplace calls are blocked until the transactional purchase coordinator exists.
- Added `CompanionAcquisitionEvidence`, a bounded stable proof reference, and `CompanionAcquisitionVerifier` so each source must be checked against authoritative server-owned state.
- Added `ProfileCompanionAcquisitionVerifier` for the existing achievement flags, completed quest flags, discovered biome flags and event-participation completion. Recruitment/rescue use a separate trusted evidence authority rather than trusting player-provided strings.
- Added `CompanionAcquisitionEvidenceAuthority`, which persists one-use recruitment/rescue proof markers to the owner's existing profile and rolls back the in-memory marker if saving fails. Its issuance API is explicitly for trusted server handlers only.
- Added `CompanionAcquisitionService` to enforce ownership caps, duplicate prevention, proof validation and a single persisted idempotency claim per source/reference. If profile persistence fails, it removes the newly staged companion and clears the claim marker.
- Wired the evidence-gated acquisition service into `AdventureModule`.
- Added `CompanionPurchaseRecord` with a strict purchase state machine: PREPARED, DEBITED, GRANTED, REFUNDED, ABORTED and REVIEW_REQUIRED. Each purchase pins the owner, catalogue ID, price, economy provider and deterministic debit/refund transaction IDs.
- Added `CompanionPurchaseJournal`, an 8 MiB / 20,000-record bounded YAML journal with schema validation, primary/backup recovery, corrupt-primary preservation, symlink checks, forced temporary writes and mandatory atomic replacement. Every state transition is persisted before becoming visible.
- Added `CompanionMarketplaceService`. It journals before debiting, uses the existing native `EconomyService` idempotency journal for withdrawal/refund, writes a purchase UUID into the owned companion record, blocks repeat purchases while an earlier purchase is unresolved, and never blindly refunds an ambiguous profile-save outcome.
- Recovery runs when the owner next joins after a server restart and the profile has been loaded. It confirms the pinned economy provider and debit receipt, marks an already-persisted purchase as granted, or issues the same idempotent refund transaction if no companion record exists. Purchases created in the current runtime are deliberately not reconciled against a possibly stale in-memory profile; they wait for a fresh server runtime.
- Added `CompanionRoster.registerMarketplaceOwned` to create a STABLED, owner-bound companion record linked to the purchase ID; it never spawns an entity.
- Added a two-step purchase confirmation to the companion catalogue menu. Prices are displayed in Platinum in-game currency only; no external payment or real-money flow exists. The listing remains hidden if the marketplace, economy or purchase journal is unavailable.
- Added source tests for purchase-state transitions, journal reload/idempotency and purchase-bound roster ownership. Tests have not been executed.
- Added source tests for proof verification, one-use rescue/recruitment grants, idempotency, duplicate prevention and profile-save rollback. Tests have not been executed.
- Removed automatic Platinum companion registration from vanilla `EntityTameEvent`; ordinary vanilla taming is left untouched and no longer counts as a Platinum companion acquisition.
- Set the initial active companion limit to one (`core.adventure.pets.maximum-per-player: 1`); stable ownership remains separate from the single active slot.
- Added `CompanionRosterSummary` and roster listing/inspection APIs; unknown persisted states are presented as DECEASED rather than active.
- Added `CompanionManagementRules` for summon/stable/rename/release/progression state gates.
- Added AdventureModule APIs to list/inspect, summon, stable, rename and release an owned companion. Stable/release/rename operations preserve the owner-bound roster and use profile-save rollback handling.
- Added `/platinum companions` catalogue access and `/platinum companions roster|inspect|summon|stable|rename|release` commands. Release requires the explicit `confirm` argument; commands resolve only the caller's own profile and entity references without force-loading chunks.
- Extended `CompanionCatalogueMenu` with a paged My Companions roster, owner-bound inspect/manage pages, summon/stable actions, a two-step release confirmation, and a rename instruction. All inventory clicks are cancelled and every menu is bound to the opening player's UUID.
- Added persistent `CompanionStance` values FOLLOW, STAY and DEFEND. New companions default to FOLLOW; invalid saved values fail closed to STAY. Stance changes require an active companion and are saved to the owner's existing profile.
- Added `/platinum companions stance <id> follow|stay|defend` and menu controls for Defend Me and Follow. STAY remains available through the existing sneak-interaction sit/follow control.
- Added owner-defence response: when a hostile mob successfully damages its owner, nearby loaded active companions in DEFEND stance that are valid Bukkit mobs target that hostile. Cancelled damage events do not trigger retaliation; no chunk loading or arbitrary player targeting is used.
- Added source tests for stance defaults, active-state restrictions, summary persistence and fail-closed handling of invalid stored stance values. Tests have not been executed.
- Existing sneak-interaction controls remain for sit/follow, name-tag rename, lead-to-stable and shears-to-release. Added explicit `/platinum companions attack <instance-uuid>` and an Attack Target button to the active companion details menu. The command ray-traces only hostile mobs within 16 blocks and line of sight, validates the caller's own active companion UUID/owner marker, and refuses targets in the configured Spawn Village safe region or property claims where the owner cannot build. Claim-service failures fail closed. Attack is a one-shot target order; FOLLOW/STAY/DEFEND remain the persistent stances.
- Wired the inventory directory into the dormant `PopulationModule`. No block is mined, no inventory is automatically mutated from the world, and no hostile loot is dropped yet; those require a crash-safe extraction/loot transaction.
- No respawn entity is spawned yet: a transactional spawn/reconciliation coordinator is still required to prevent duplicate NPCs across crash windows.
- Exposed the movement adapter from the dormant `PopulationModule`. No repeating task or entity movement is enabled until a bounded runtime coordinator can own schedules, patrol route cursors, region checks and per-tick budgets.
- Added source-only JUnit coverage for faction relation defaults/symmetry/conflicts, role/routine/safe-zone policy, schedule windows/overlaps, patrol-group constraints, behaviour repository round-trip, role-checked behaviour directory persistence, NPC life-state transitions/deadlines, life-state repository round-trip, life-state directory due-state handling and companion snapshot metadata lifecycle. None of these tests have been executed.
- LP-03 is now partially implemented at source level. A real movement controller is still open: Paper Mannequin is a `LivingEntity`, not a `Mob`, so it has no public `Pathfinder` API. The planner deliberately does not pretend that a route target is proof of actual pathfinding. The dormant population module still spawns no NPCs.
- No NPC spawn loop, entity movement adapter, combat policy, death/loot handler or chunk reconciliation is active yet; those belong to later batches.
- Per the Owner's source-only instruction: do not run builds, compilation, tests, CI or server operations. Batch completion is judged by finished source implementation; verification remains a separate activity.
- No MineKeep configuration, live server, deployment, paid dependency or external plugin has been changed or installed.
- Existing companion defaults remain unchanged.
- No fake-player implementation is being claimed as complete.

## Next work

1. Finish LP-03 by addressing the remaining Paper Mannequin navigation limitation and final acceptance. The current movement adapter is conservative local physics steering, not full pathfinding; add obstacle detours only if they remain within loaded-chunk and protection constraints.
2. Finish LP-04 by closing the remaining world-chunk/life-state commit window with an explicit durable spawn receipt or manual-review protocol, then add startup/chunk-load reconciliation and a safely gated runtime task.
3. Continue LP-05 with a journalled resource extraction/loot transfer that cannot duplicate or lose blocks/items across crashes. Do not enable direct block breaking or death drops before that transaction is complete.
4. Finish CP-02 by designing a distinct rescue event/encounter trigger and adding a read-only purchase receipt/history view. Marketplace remains disabled until an owner explicitly enables it and configures prices.
5. Finish CP-03 with final acceptance contracts and any missing stable/defend interaction polish, preserving the one-active rule.
5. Continue LP-06 by adding safe dialogue/menu invocation and then transactional services (banker, quest giver, recruiter) through the same action registry.
6. Finish LP-07 with structured configuration validation warnings, live loaded-entity/performance metrics and final acceptance contracts.
3. Continue CP-02 acquisition catalogue/recruitment and CP-03 menu command integration using the existing content, economy, permission and UI services rather than duplicate systems.
4. Continue source-only implementation; do not execute builds, tests, CI or server operations.

## V2 features worth sharing with this V1 work

The approved V2 plan identifies direct overlap rather than unrelated scope to pull forward:

- **NPC framework (NPC-01):** schedules, routines, patrols, guards, trading routes, service roles and optional menu links. The new schedule and patrol models are intentionally generic so future merchants, bankers, stable masters, guides and quest NPCs can reuse them.
- **Mobs/factions/ecology (MOB-01):** faction hostility, territory and reputation. The explicit faction relation model is a shared base; territory ownership and reputation rewards remain later work because they need claim, profile and reward-service integration.
- **Professions/gathering (PROF-01):** gather routines and resource loops. The schedule supports a bounded GATHER action, but real resource collection must use the existing profession/item/protection services and is not duplicated here.
- **Settlement simulation (WORLD/settlement):** persistent residents, guards and population activity. Stable NPC identities, group membership, home anchors and routines are reusable, while settlement construction/upgrades and regional resource economies remain deferred.
- **Creature collection/progression:** existing companion roster/progression and bestiary foundations are reused; no separate creature XP, currency or reward system is being introduced.

Only reusable foundations are being implemented now. V2 service actions, faction reputation, territory control, settlement economy, quest rewards and marketplace integrations remain in their own future batches so we do not create duplicate systems or bypass existing permission/protection/transaction services.
