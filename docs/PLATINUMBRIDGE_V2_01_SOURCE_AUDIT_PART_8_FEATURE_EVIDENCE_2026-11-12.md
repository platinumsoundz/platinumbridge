# PlatinumBridge V2-01 — Source Audit Part 8: Feature Evidence and Acceptance Baselines

**Date:** 2026-11-12  
**Repository:** platinumsoundz/PlatinumBridge  
**Branch:** work/batch-14-and-source-backlog-2026-11-12  
**Audit type:** read-only source and test inspection  
**Verification boundary:** no Gradle build, JUnit execution, Paper runtime, Bedrock runtime or live-server test was performed.

## Purpose

This pass starts the required feature-by-feature reconciliation by checking representative verticals against concrete service, module and test source. It is not a claim that the whole V2 catalogue is now audited. Statuses below describe source evidence only.

## Evidence and status rules

- **Implemented (unverified):** the service/module path exists and has a coherent implementation, but this exact branch has not passed the required build/runtime/feature acceptance.
- **Partial:** useful foundations exist, but the promised player journey or domain coverage is incomplete.
- **Audit pending:** evidence still needs tracing across all entry points, configuration, permissions, storage, tests and lifecycle.
- A unit test file is evidence that test coverage was authored, not evidence that it currently passes.

## Feature evidence matrix

| Feature family | Concrete source evidence | Test evidence present | Source assessment | Remaining gap |
|---|---|---|---|---|
| Character build and specialisation | `core/profile/CharacterBuildService.java`; profile-backed tree nodes, prerequisites, point spending, one-time specialisation selection, derived attributes, respec snapshots and prestige | `test/core/profile/CharacterBuildServiceTest.java` | Implemented (unverified) for the current bounded build-tree system | Full class/subclass/multiclass catalogue, configurable authored trees, player-facing journey, permission/config wiring and full save/restart integration still need audit |
| Independent skills | `core/profile/SkillProgressionService.java`; per-skill XP/level curves, bounded catalogue, snapshots and profile statistic storage; `SkillProgressionModule.java` loads the configured catalogue | `test/core/profile/SkillProgressionServiceTest.java` | Implemented (unverified) as a progression engine | Audit all skill award hooks, anti-farm controls, menu/command discoverability, permissions, profile save/restart and skill-specific gameplay depth |
| Professions and gathering | `core/profession/ProfessionProgressionService.java`; 12 default professions, active-job selection, profile-backed XP and active-job bonus. `ProfessionModule.java` owns event listeners, action cooldowns and GatheringChainService | `test/core/profession/ProfessionProgressionServiceTest.java` | Partial: progression and event bridge foundations exist | Full profession catalogue/content loops, resource nodes/regeneration, contracts/orders, crafting stations, economy rewards, anti-exploit review and every award source need audit |
| Item identity | `core/item/ItemIdentityService.java`; namespaced persistent item/content IDs, separate from display name/lore | Test mapping still pending for this pass | Implemented (unverified) as an identity foundation | Need a full shared item lifecycle across affixes, sockets, enchantments, repair, crafting, shops, escrow, collections, migration and Bedrock representation |
| Mob profile and scaling | `core/mob/MobProfileModule.java`; persistent level/rank/scaling markers, spawn listener, bounded refresh and health-nameplate task | Mob-specific tests not mapped in this pass | Partial: identity/scaling foundation exists | Full archetype behaviours, ecology, faction logic, loot, bestiary, taming, population budgets and complete task/listener cleanup need audit |
| Survival and environment | `core/survival/SurvivalModule.java`; profile-backed thirst, stamina, temperature, injuries/conditions, medical items, survival actions and event contribution hooks | Multiple focused rule/store tests exist, including WaterSafety, ShelterQuality, StaminaActionCosts, SurvivalTickMath, SurvivalStatistics, EventDirector and ToxicFog rules | Partial: substantial native survival system exists | Need exact per-feature configuration gates, world/region scope, every condition's lifecycle, food/water loops, sleep/fatigue, weather exposure, death/recovery and performance bounds audited |
| Quests, achievements and challenges | `core/quest/QuestService.java`; fixed starter quest catalogue, event-driven objectives, profile-backed progress, achievements, titles and daily/weekly/monthly challenges. `QuestModule.java` registers listeners only when quests are enabled | Quest objective/prerequisite/dialogue/reward/challenge tests exist in the source tree | Partial: working starter-board foundation, not a full content-authoring platform | Branching authored campaigns, repeatability rules, quest sharing, offline progress, reset/timezone rules, full rewards and content-pack validation need audit |
| Dialogue | `core/quest/DialogueGraph.java`; graph/node/choice structure and guide dialogue in QuestService | `test/core/quest/DialogueGraphTest.java` | Partial: graph engine and a small guide flow exist | NPC-wide dialogue ownership, persistence of choices, conditions/actions, schedules, localization, menus and authoring tools are not established |
| Dungeon challenge | `core/dungeon/DungeonRunCoordinator.java`; bounded leader/party run lifecycle, waves, timeout, interrupt states. `DungeonChallengeService.java` uses two IDs (crypt/arena), existing terrain, Encounter Director and quest rewards | `test/core/dungeon/DungeonRunCoordinatorTest.java` | Partial: wave challenge activity, not instanced dungeon infrastructure | No generated/isolated instance lifecycle, room graph, reset/restore, matchmaking/queue, checkpoints, persistent run recovery or dedicated independent dungeon module |
| Exploration bookmarks | `core/explorer/AtlasWaypointStore.java`; bounded per-player/per-world bookmarks with atomic persistence helper | Atlas waypoint/persistence tests exist | Implemented (unverified) for bookmark storage only | Wayfinder discovery-to-unlock-to-paid-return journey, safe destination resolution, dimension policy and unified teleport transaction still need audit |
| Spawn village | `core/spawn/SpawnVillageService.java` and `SpawnVillageModule.java`; blueprint/edit-session ownership, idle-session task and shutdown | Spawn region/safety rule tests exist | Partial: protected editable village builder foundation | First-run wizard, three spawn modes, template library, rollback and complete NPC hub interactions remain to be audited |

## Important architecture observations

1. **Progression is not the same as gameplay breadth.** The character build, skill and profession services provide real progression calculations, but the complete set of player actions and content that award progression still needs a separate pass.
2. **Profile-backed statistics are not automatically durable.** A service writing a PlayerProfile statistic is only durable after the profile store's save, shutdown, reload and migration path is proven.
3. **Module registration and gameplay gates are separate.** SkillProgressionModule constructs a service; ProfessionModule registers listeners and has a nested `core.professions.enabled` check; QuestModule registers its listener and dungeon tick only when `core.quests.enabled` is true. The full dependency/readiness and disabled-module matrix remains open.
4. **Dungeon terminology must remain accurate.** Current Crypt/Arena activities are bounded wave challenges on already-loaded terrain. They do not yet establish an instanced dungeon engine.
5. **NPC framework scope remains larger than the current guide.** A DialogueGraph and a few spawn residents do not by themselves establish schedules, navigation, reusable behaviours, shops, jobs and authorable NPC definitions.
6. **Source tests need execution later.** Existing focused tests are useful evidence, but the current V2 audit is not authorised to run builds/tests yet.

## Acceptance baselines to carry into implementation

### Character and skill progression
- A fresh profile starts at configured values; level/XP curves are deterministic and capped.
- Invalid IDs, negative XP, overflow and duplicate awards are rejected or safely handled.
- Build points cannot be overspent; prerequisites are enforced; respec requires explicit confirmation and restores only build-owned fields.
- Progress, unlocks, selected specialisation and prestige survive save, restart and migration.
- Every award source is permission/config aware and has anti-farm limits where repeatable.

### Professions
- Every listed profession has at least one documented, real gameplay loop before being advertised.
- Gathering/crafting/combat/commerce awards are tied to successful actions, not spoofable event repetition.
- Cooldowns and anti-farm state survive reconnect/restart where needed.
- Active-job bonuses are transparent, capped and configurable.
- Disabled profession features stop listeners/tasks and cannot award XP through alternate routes.

### Items and economy-facing item workflows
- One stable identity survives rename, lore edits, anvil operations, storage, restart and migration.
- Unknown/legacy IDs fail safely; item duplication and loss are prevented across crafting, shop, marketplace, mail and trade.
- All multi-step item/currency delivery is idempotent and recoverable after interruption.
- Java and Bedrock clients see an understandable equivalent representation.

### Mobs and survival
- Scaling applies once and never compounds after chunk unload/reload.
- Platinum never overwrites another plugin's custom mob identity or presentation.
- Every optional task/listener is removed on disable and no disabled feature continues to tick.
- Survival effects are individually configurable by world/region and do not punish excluded game modes/worlds.
- Conditions, treatment, death and reconnect flows have deterministic persistence and recovery.

### Quests, dialogue and dungeons
- Quest objectives only progress from validated events; duplicate event delivery cannot double-award.
- Repeat/reset windows are explicit and timezone-safe; quest state and rewards survive restart.
- Dialogue choices are validated, permission/condition-aware and cannot route to missing actions.
- Dungeon runs enforce party ownership, capacity, timeout and safe interruption; incomplete runs never receive completion rewards.
- An instance system must isolate/reset its world or region safely before being described as instanced.

### Exploration and spawn
- Waypoints are bounded, world-aware and never bypass world border, dimension access, protection or safe landing checks.
- Paid travel debits exactly once; failure/cancellation refunds exactly once; all outcomes are audited.
- Spawn setup previews world/block changes, requires confirmation and supports rollback.
- Starter village, custom spawn and natural survival start can be selected independently and combined per world.

## Remaining V2-01 work after Part 8

- Map all catalogue entries, not only the representative verticals above.
- Trace every module dependency against actual service calls and lifecycle cleanup.
- Complete command/menu/NPC action-to-permission-to-readiness mapping.
- Audit every persistent store and every multi-store transaction for crash/restart/concurrency behaviour.
- Finish Java/Bedrock parity and optional adapter matrices.
- Add acceptance criteria and evidence links to every detailed feature row.
- Reconcile older audits and identify stale claims without deleting historical evidence.

## Conclusion

Part 8 confirms substantial reusable native foundations in progression, skills, professions, item identity, survival, mobs, quests, dialogue, dungeon waves, Atlas bookmarks and spawn-village editing. It also confirms that several large V2 promises remain partial or unverified. No feature in this document is marked build-, runtime- or feature-verified.
