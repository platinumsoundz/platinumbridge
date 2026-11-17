# V2-02D — Feature-Level Adoption (Initial Source Slice)

**Date:** 2026-11-13  
**Branch:** `feature/standalone-core`  
**Status:** COMPLETE at registered-module feature-adoption scope — all 35 module entry points reviewed; 21 feature-owning modules / 90 stable feature IDs adopted or migrated. The remaining 14 module entry points expose module switches or tuning values rather than additional independent runtime feature switches. Plugin/bootstrap-owned systems remain separately documented. Tests authored, not run.

## Adopted feature owners

| Owner module | Feature family | Source behaviour brought under the registry |
|---|---|---|
| `hud` | HUD core, sidebar, nameplates, health, mob tracker, boss bars, action bars, titles | Existing eight feature gates retained with readiness reasons |
| `explorer` | Atlas landmark discovery, Explorer Scope | Existing opt-in gates retained |
| `population` | Master, spawning, roaming, combat, respawning, gathering, interactions, companions | Existing PopulationFeatureFlags now derive from registry snapshots; master gate blocks child gates |
| `adventure` | Master, bestiary, pets, marketplace, progression, stable, exploration, activities | Listener, catalogue menu and timers register only for enabled feature families; existing action checks use registry snapshots |
| `vehicles` | Master, garage, racing | Listener is registered only when garage or racing is enabled |
| `shop` | Spawners, auto-sell chest | Optional listeners/tasks use registry snapshots |
| `equipment-mastery` | Item mastery, armour-set bonuses | Mastery listener and optional combat bonus use separate feature gates |
| `survival` | Thirst, stamina, temperature, injuries, food illness, world events, medical recipes, event director | Existing feature helper and medical/event-director checks use registry snapshots |
| `community` | Master, teleport requests, reports, moderation | Listener and service actions use owner/dependency readiness |
| `combat` | Safe zones, boss phases, elemental affinities | Listener/modifier behaviour uses feature registry state |
| `forge` | Master plus three currently catalogued upgrades | Upgrade availability derives from stable per-upgrade feature IDs |
| `properties` | Property master | Listener and property checks use registry state |
| `quests` | Quest master, dungeon master, arena | Dungeon listener/task is only created when the dungeon master gate is ready |
| `marketplace` | Marketplace master | Service availability uses registry state |
| `spawn-village` | Spawn-village master | Listener/task and related property checks use registry state |
| `professions` | Profession master, safe vein mining, tree felling | Profession and gathering listeners are registered independently |
| `movement-abilities` | Movement master, freerunning, double jump, air dash, combat roll, sliding, wall jump, wall run | Ability activation and input listener use independent feature gates |
| `aerial-traversal` | Flight master, enhanced Elytra control | Listener registers only when the child feature is enabled |
| `mob-profiles` | Mob master, spawn pressure, rank scaling, level scaling, packs, elite templates | Spawn/profile work is behind independent feature gates |
| `mob-behaviours` | Movement master plus six behaviour archetypes | Tick task starts only when at least one archetype is enabled |
| `trade` | Durable escrow readiness | Unverified escrow remains disabled/blocked; no automatic enablement |

## Source corrections and preserved behaviour

- Existing config paths and their declared defaults were preserved; feature IDs are additive.
- Module switches remain the responsibility of `ModuleRegistry`. The feature registry does not replace or duplicate module-level enable switches.
- Parent/child dependencies are explicit where a child cannot operate without its master (Population, Adventure, Vehicles, Community, Forge, Dungeons, Movement, Flight and Mob AI).
- Disabled optional work avoids listener/task registration where the source lifecycle permits it.
- Existing service-owned business checks now consult the shared readiness snapshot for Community, Property, Marketplace, Gathering, Combat, Forge, Survival and other migrated families.
- Trade escrow remains opt-in and blocked until its separate restart/duplication acceptance gate is completed.
- The held 5 Sleeves prototype remains outside the feature catalogue and its player-facing routes remain excluded.

## Inventory and coverage

- 35 registered modules remain the module inventory baseline.
- 21 modules currently declare one or more FeatureRegistry definitions.
- 90 stable feature IDs are declared across those owners.
- Authored source test coverage now includes a combined registration inventory test, parent/child resolution, independent toggles, blocked reasons, disabled defaults and no duplicate feature IDs.
- Fourteen registered modules have no FeatureRegistry definitions in this slice: profiles, abilities, content, items, platform, ui, audit, economy, skills, character-build, admin, sleeves, placeholders and progression-gameplay. This is an inventory statement, **not** a claim that all nested configuration switches in those modules have been proven unnecessary. Their source/config routes and any plugin/bootstrap-owned gates remain in the next audit slice.

## Remaining boundaries (not blockers to module-level V2-02D closure)

- All 35 registered module entry points have now been reviewed. The 14 without FeatureRegistry definitions currently expose module switches or numeric/tuning configuration rather than independent optional feature gates; this does not claim every nested service implementation has received runtime fault injection.
- Plugin/bootstrap-owned systems such as death recovery, VIP ender-chest and legacy mechanics do not have a first-party module owner in the 35-module registry. They remain explicitly outside this module-owned feature registry rather than being assigned to an unrelated module. A dedicated plugin-level ownership contract can be introduced if these systems are expanded.
- Placeholder configuration for not-yet-implemented movement/flight/mob features remains planned scope, not an active feature ID. Per-mob-rank, event-type and per-ability tuning values remain data-level options rather than separate feature definitions.
- Runtime action-route checks, startup/disable fault injection, Java/Bedrock acceptance and deeper nested-service resource tracing remain release verification work.

## Verification

Tests are authored but **not run**. No build, compilation, CI, JAR, Paper startup, Java/Bedrock client acceptance, MineKeep change, deployment, merge or release was performed.

## Next

V2-02D is closed at registered-module feature-adoption scope. Continue to V2-03D — persistence/recovery acceptance design and missing store-specific recovery tests.
