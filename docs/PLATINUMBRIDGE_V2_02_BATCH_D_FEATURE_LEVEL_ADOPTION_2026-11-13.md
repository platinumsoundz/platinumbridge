# V2-02D — Feature-Level Adoption (Initial Source Slice)

**Date:** 2026-11-13  
**Branch:** `feature/standalone-core`  
**Status:** IN PROGRESS — 21 feature-owning modules / 85 stable feature IDs adopted or migrated in this source slice. Remaining module and bootstrap-owned gates still require audit. Tests authored, not run.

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
- 85 stable feature IDs are declared across those owners.
- Authored source test coverage now includes a combined registration inventory test, parent/child resolution, independent toggles, blocked reasons, disabled defaults and no duplicate feature IDs.
- Fourteen registered modules have no FeatureRegistry definitions in this slice: profiles, abilities, content, items, platform, ui, audit, economy, skills, character-build, admin, sleeves, placeholders and progression-gameplay. This is an inventory statement, **not** a claim that all nested configuration switches in those modules have been proven unnecessary. Their source/config routes and any plugin/bootstrap-owned gates remain in the next audit slice.

## Remaining work before V2-02D can close

1. Inspect the fourteen remaining module owners for hidden independent config gates and either adopt them or record why they are module-level/service-owned only.
2. Audit plugin/bootstrap-owned optional systems (death recovery, VIP features and any legacy mechanics switches) so they are not silently omitted or assigned to the wrong module.
3. Complete disabled-action route checks for every new feature ID, especially service APIs reachable outside their primary listener.
4. Reconcile dynamic sub-switches such as individual mob ranks, event types, Forge catalogue growth and per-ability tuning values.
5. Author any missing tests and update the feature crosswalk; do not run tests/builds under the current restriction.

## Verification

Tests are authored but **not run**. No build, compilation, CI, JAR, Paper startup, Java/Bedrock client acceptance, MineKeep change, deployment, merge or release was performed.

## Next

Continue V2-02D with the remaining 14 module owners and plugin/bootstrap-owned feature gates. Then proceed to V2-03D persistence/recovery acceptance design.
