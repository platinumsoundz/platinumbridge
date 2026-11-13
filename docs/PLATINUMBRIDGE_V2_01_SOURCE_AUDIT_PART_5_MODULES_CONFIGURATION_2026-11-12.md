# PlatinumBridge V2-01 — Source-to-Feature Audit (Part 5: Module Dependencies and Configuration Readiness)

**Audit date:** 2026-11-12  
**Branch:** `work/batch-14-and-source-backlog-2026-11-12`  
**Source baseline:** `3a5358607ce491af02303a9a7e2807399dac5296`  
**Status:** IN PROGRESS — registered-module and configuration-readiness audit  
**Method:** Read-only inspection of all 33 registered module classes, module interface/registry, bootstrap registration and current `config.yml`. No build, tests or runtime actions were run.

## 1. Executive finding: loaded is not the same as playable

PlatinumBridge now has three separate configuration/readiness layers that must be treated distinctly:

1. **Module lifecycle:** `core.modules.<id>.enabled` decides whether the module is started by `ModuleRegistry`.
2. **Feature/gameplay switches:** feature-specific keys such as `core.adventure.enabled`, `core.mobs.enabled`, `core.dungeons.enabled`, `core.vehicles.enabled` and nested switches decide whether parts of a loaded module actually operate.
3. **World and feature ownership:** world profiles and `core.feature-ownership` determine whether PlatinumBridge is authorised to own native gameplay in a given world/feature context. Current fallback is `legacy`, assignments are empty and feature-ownership is empty.

A module can therefore be reported ENABLED while its gameplay is intentionally inactive. The player menu, command responses, setup wizard and diagnostics must not present module lifecycle state as feature readiness.

## 2. All 33 registered modules and declared dependencies

The following table is taken from the actual module classes registered by `Platinum.onEnable()`. Dependencies are the values returned by each module's `dependencies()` method, not guessed from imports.

| Module ID | Source class | Declared module dependencies | V2 family / responsibility |
|---|---|---|---|
| `profiles` | PlayerProfileModule | — | UUID identity, player profile lifecycle and persistence |
| `abilities` | AbilityModule | — | Shared ability registry and player cooldown lifecycle |
| `combat` | CombatModule | profiles | Damage modifiers, combat rules and encounter director |
| `content` | ContentModule | — | Content definitions and registry |
| `items` | ItemModule | content | Persistent Platinum item identity |
| `platform` | PlatformModule | — | Client/platform identity |
| `ui` | UIModule | — | Core menu/UI listener ownership |
| `mob-profiles` | MobProfileModule | — | Mob levels, ranks, difficulty and scaling |
| `mob-behaviours` | MobBehaviourModule | — | Special mob behaviours and bounded update work |
| `audit` | AuditModule | — | Structured audit service |
| `economy` | EconomyModule | audit | Native economy and transaction provider |
| `shop` | ShopModule | economy, items | Shop catalogue, sales and automated shop features |
| `skills` | SkillProgressionModule | — | Skill definitions and progression |
| `character-build` | CharacterBuildModule | profiles, skills | Attributes, builds, specialisations and respec |
| `professions` | ProfessionModule | profiles, skills | Profession selection, XP and action hooks |
| `hud` | HudModule | profiles, economy, skills | Sidebar, action bars, boss bars, nameplates and mob tracker |
| `admin` | AdminModule | audit | Validated admin/developer settings |
| `sleeves` | SleeveModule | profiles | Deferred 5 Sleeves prototype; out of V2 scope |
| `placeholders` | PlaceholderModule | — | Internal placeholder service |
| `progression-gameplay` | ProgressionGameplayModule | profiles, skills | Gameplay-driven XP and skill rewards |
| `survival` | SurvivalModule | profiles, items | Survival needs, injuries, medical and environmental events |
| `movement-abilities` | MovementAbilityModule | abilities, survival, profiles, ui | Movement abilities and traversal state |
| `aerial-traversal` | AerialTraversalModule | survival, profiles | Elytra/flight traversal extensions |
| `forge` | ForgeModule | profiles, economy, items, audit, skills | Equipment upgrades and forge transactions |
| `trade` | TradeModule | — | Player-to-player trade; disabled pending escrow acceptance |
| `spawn-village` | SpawnVillageModule | profiles, audit | Starter spawn village editing and safety |
| `community` | CommunityModule | profiles, audit, economy | Guilds, relationships, mail, moderation and group services |
| `properties` | PropertyModule | profiles, audit, community | Player property, claims, furniture and protection |
| `quests` | QuestModule | profiles, combat, community, properties, spawn-village | Quest/objective progression and reward journeys |
| `marketplace` | MarketplaceModule | economy, community | Player marketplace, listings, offers and delivery |
| `adventure` | AdventureModule | profiles | Bestiary, exploration, companions and rotating activities |
| `vehicles` | VehicleModule | profiles | Vehicle ownership, garage and racing; disabled |
| `explorer` | ExplorerModule | — | Atlas discovery, landmarks and waypoints |

**Count:** 33 registered modules. 21 declare at least one module dependency; 12 currently declare none.

### Dependency graph observations

- The core dependency chain is generally sensible: profiles → progression/skills → gameplay; audit → economy → community/marketplace; content → items → shops; profiles/items → survival.
- `quests` has a broad dependency set: profiles, combat, community, properties and spawn-village. Disabling any one of those modules blocks the entire Quest module under the current registry rules. This may be correct for current quest actions, but the V2 design should separate optional objective adapters from essential quest persistence so that an unrelated disabled subsystem does not remove all quest functionality.
- `marketplace` depends on `community` as well as economy. Confirm whether this is essential for every listing/transaction or only seller identity/social features.
- `movement-abilities` depends on the UI module. Gameplay activation should ideally remain possible without a presentation module; feedback can degrade gracefully when UI is disabled.
- `forge` depends on skills. Confirm whether skills are essential to every upgrade recipe or only optional mastery bonuses.
- `trade` declares no module dependencies despite its multi-party inventory/currency workflow. Before it can be enabled, explicitly confirm its actual dependencies and make the module declare them. Keep it disabled until escrow recovery acceptance.
- `explorer` and the two mob modules declare no module dependencies. Verify that all profile, content, world and scheduler interactions are either intentionally independent or expressed as service dependencies.
- Modules with no declared dependencies are not necessarily wrong: profile, content, item identity, audit, platform and UI are natural foundational modules. The list is an audit queue, not a defect list.

## 3. Current module-level defaults

The current `config.yml` sets 30 of 33 module switches to enabled and three to disabled:

| Module ID | Configured state | Meaning / note |
|---|---|---|
| `vehicles` | Disabled | Explicitly held for later acceptance |
| `sleeves` | Disabled | Prototype retained, excluded from V2 |
| `trade` | Disabled | Escrow/restart recovery not verified |
| Other 30 modules | Enabled | Loaded unless a dependency blocks them |

This is configuration state only. It does not mean every loaded module is fully playable or every feature inside it is active.

## 4. Important nested feature gates

| Module / family | Module switch | Feature/gameplay switches | Current readiness interpretation |
|---|---|---|---|
| Adventure | `core.modules.adventure.enabled: true` | `core.adventure.enabled: false`; bestiary, pets and progression subfeatures also off | Module can load while its adventure gameplay remains inactive. |
| Mobs | `mob-profiles` and `mob-behaviours` module switches are true | `core.mobs.enabled: false`; rank, scaling, elite, spawn-pressure and movement switches also off | Mob modules may register but the primary mob gameplay system is disabled. |
| Dungeons | No dedicated registered dungeon module ID | `core.dungeons.enabled: false`, arena false | Existing encounter/run helpers must not be advertised as an active dungeon service. |
| Vehicles | `core.modules.vehicles.enabled: false` | `core.vehicles.enabled: false`, garage false, racing false | Fully held behind multiple gates. |
| Trade | `core.modules.trade.enabled: false` | `core.trade.escrow-verified: false` | Must remain unavailable; do not infer safety from the existence of escrow code. |
| Forge | `core.modules.forge.enabled: true` | Forge catalogue enabled, upgrades separately gated | UI/catalogue may exist while upgrade transactions remain unavailable. |
| Shop | `core.modules.shop.enabled: true` | Spawner and auto-sell chest features have their own switches | Each automation must be assessed independently. |
| Survival | `core.modules.survival.enabled: true` | `core.survival.enabled: true`, plus per-feature switches | Broad survival feature set is enabled in config; no runtime claim. |
| Movement | Movement module enabled | `core.movement.enabled: true`; individual freerunning abilities have separate toggles/costs/cooldowns/unlocks | Strong per-ability configuration foundation; input/feature acceptance remains open. |
| Flight / aerial traversal | Aerial traversal module enabled | `core.flight.enabled: false`; elytra/glider/weather controls false | Module can load while flight extensions remain inactive. |
| Atlas | Explorer module enabled | Landmark scanning and exploration scope switches false | Storage/command surfaces may exist while active scanning is off. |
| Spawn village | Module enabled | Feature enabled, but world/region/spawn coordinates are unset/default placeholders | No actual spawn location or edit region is configured by default. |
| HUD | HUD module enabled | Sidebar, action bars, boss bars and trackers individually configurable | Config enables multiple channels; actual world/player display ownership and client parity still need acceptance. |

## 5. World ownership: safe by default, but setup is unfinished

Current defaults:
- Fallback world profile: `legacy`.
- A `legacy` and a `platinum` profile are defined.
- World assignments are empty.
- Feature-ownership rules are empty.
- Native feature guards can return false until an explicit ownership rule is configured.

This protects existing worlds from silently being taken over by PlatinumBridge, but it also means the setup wizard and world configuration documentation must explain how a server owner deliberately opts a staging/new world into Platinum ownership.

Required V2 setup flow:
1. Discover existing worlds and their current server role.
2. Ask which worlds PlatinumBridge may own.
3. Select a server profile and feature set for each world.
4. Preview all features that would become active and identify external plugin conflicts.
5. Show dependent features and any modules that would be blocked.
6. Require explicit confirmation before writing assignments.
7. Provide an export/rollback snapshot and audit entry.

No world assignments were changed during this audit.

## 6. Module lifecycle and resource ownership implications

The module interface defaults to an empty dependency list. Every dependency must be declared explicitly; Java imports or service lookups do not automatically create registry dependencies.

The registry:
- Validates module IDs and dependency identifiers.
- Orders modules using a dependency graph.
- Marks modules blocked if dependencies are missing, disabled or unavailable.
- Skips disabled modules before calling their `enable()`.
- Tracks listeners, tasks and closeable resources through `ModuleContext`.
- Rolls back tracked resources when a module fails or declares itself blocked.
- Shuts modules down in reverse startup order.

Remaining lifecycle audit:
- Verify all 33 module classes register every listener/task through ModuleContext. Some source classes also schedule Bukkit tasks directly inside event handlers; these tasks must be checked for safe cancellation/ownership.
- Check all shared services created by the bootstrap or legacy managers, including teleport countdown, reward ledger, mechanics and runtime health monitoring.
- Ensure commands, menu routes, placeholders and service accessors check module state before calling a module that did not start.
- Add feature-level readiness states, because module ENABLED alone is too coarse.
- Verify disabling a module releases boss bars, action-bar contributions, entities, scheduled tasks, cached state and any open menu actions.

## 7. Documentation conflicts and stale evidence

The current repository already contains older audit documents that overlap this work. They must be reconciled, not silently treated as current:

- `GAMEPLAY_FEATURE_AND_MODULE_MAP.md` identifies a historical ref and an older implementation baseline. Its claims about old command/menu wiring and absent HUD ownership are superseded by current branch source.
- `CONFIG_AND_FEATURE_MAP.md` contains earlier mechanic/command configuration observations. Some remain useful historical evidence, but the current module and feature gates have changed.
- `MENU_ACTION_MATRIX.md` currently maps 60 menu pages and includes later route/teleport notes. This is more current than the 52-route count in the older gameplay checklist.
- `GAMEPLAY_FEATURE_CHECKLIST_AUDIT_2026-11-12.md` contains useful owner checklist comparisons, but its menu count and several module claims need to be reconciled against current source.
- `MODULE_DEPENDENCY_AND_STARTUP_MAP.md` explicitly describes an intended dependency direction and says the module map is not proof of full migration. The current per-module dependency list above should become its canonical table after review.
- `MASTER_FEATURE_GAP_REGISTER.md` includes historical baseline details and a V2 scope notice; retain its source evidence, but point current statuses to the V2 register and current branch head.

## 8. Actions required before closing V2-01

1. Review dependency declarations against actual service calls for every module; distinguish hard dependencies from optional integrations.
2. Add explicit dependencies to modules that currently omit real hard requirements, especially trade if it consumes profiles/economy/items/community.
3. Refactor broad dependencies where they unnecessarily block otherwise independent features, especially quest and movement presentation.
4. Build a feature-readiness resolver that combines module state, feature switches, world ownership, dependencies, permissions and provider availability.
5. Add one diagnostics view showing module state and feature readiness separately, with human-readable reasons.
6. Reconcile stale module/config/menu documentation and use the 60-page menu matrix as the current source.
7. Audit commands and menu actions against module state/readiness and service-level permission checks.
8. Keep the three disabled modules gated; do not activate vehicles, trade or Sleeves.
9. Continue the full V2 catalogue reconciliation for NPCs, dungeons/instances, travel, economy, world lifecycle, cross-server, server profiles, events, and vanilla-loop reuse.
10. Define module-level and feature-level acceptance criteria before any implementation batch is approved.

**Conclusion:** PlatinumBridge has a substantial modular lifecycle foundation and 33 registered modules. The next major architecture task is not simply adding more module classes: it is making module state, feature readiness, world ownership, dependency reasons, permissions and player-facing access agree everywhere. This audit is source-only; all runtime behaviour remains unverified.


## Active-branch inventory correction — V2-01B, 2026-11-13

The 33-module count in this 2026-11-12 audit is historical. A direct re-count of `Platinum.java` on `feature/standalone-core` finds 35 registered module IDs. `config.yml` now declares 35 matching `core.modules.*.enabled` switches (32 true, 3 false); the previously missing `population` switch is explicitly true, while the separate `core.population.enabled` gameplay master remains false. See [V2-01B Source Package Evidence Index](PLATINUMBRIDGE_V2_01B_SOURCE_PACKAGE_EVIDENCE_2026-11-13.md) and [Feature Crosswalk](PLATINUMBRIDGE_V2_01B_FEATURE_CROSSWALK_2026-11-13.md). The two additional registrations relative to the historical snapshot still need a full dependency/resource audit; this note does not claim that audit is complete.
