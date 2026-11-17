# V2-01B — Active module dependency and resource-registration recheck

**Date:** 2026-11-13  
**Branch:** `feature/standalone-core`  
**Method:** static source inspection of all 35 bootstrap-registered module classes and their declared `dependencies()` plus direct `ModuleContext` resource calls.  
**Verification:** no builds, tests, CI or runtime/server operations.

## Exact registration and declared dependency inventory

The 35 rows below were matched from `Platinum.java` registrations to the concrete module class path. An empty dependency list means the class uses the interface default or explicitly declares an empty list; it does not prove the module has no runtime service interactions.

| Module ID | Concrete module class | Declared dependencies | Direct ModuleContext resource calls found |
|---|---|---|---|
| profiles | `core/profile/PlayerProfileModule.java` | none | listener, timer |
| abilities | `core/ability/AbilityModule.java` | none | listener |
| combat | `core/combat/CombatModule.java` | profiles, ui | timer, listener |
| content | `core/content/ContentModule.java` | none | none |
| items | `core/item/ItemModule.java` | content | none |
| equipment-mastery | `core/item/EquipmentMasteryModule.java` | profiles, items | listener |
| platform | `core/platform/PlatformModule.java` | none | none |
| ui | `core/ui/UIModule.java` | none | listener |
| mob-profiles | `core/mob/MobProfileModule.java` | ui, hud | listener, delayed task, timer |
| mob-behaviours | `core/mob/MobBehaviourModule.java` | ui | timer |
| audit | `core/audit/AuditModule.java` | none | none |
| economy | `core/economy/EconomyModule.java` | audit | none |
| shop | `core/shop/ShopModule.java` | economy, items | listener, timer |
| skills | `core/profile/SkillProgressionModule.java` | none | none |
| character-build | `core/profile/CharacterBuildModule.java` | profiles, skills | none |
| professions | `core/profession/ProfessionModule.java` | profiles, skills | listener |
| hud | `core/ui/HudModule.java` | profiles, economy, skills, ui | listener, timer |
| admin | `core/admin/AdminModule.java` | audit | none |
| sleeves | `core/sleeve/SleeveModule.java` | profiles | listener |
| placeholders | `core/text/PlaceholderModule.java` | none | none |
| progression-gameplay | `core/profile/ProgressionGameplayModule.java` | profiles, skills | listener |
| survival | `core/survival/SurvivalModule.java` | profiles, items, ui | listener, timer |
| movement-abilities | `core/ability/MovementAbilityModule.java` | abilities, survival, profiles, ui | listener |
| aerial-traversal | `core/ability/AerialTraversalModule.java` | survival, profiles, ui | listener |
| forge | `core/forge/ForgeModule.java` | profiles, economy, items, audit, skills | none |
| trade | `core/trade/TradeModule.java` | none | listener, timer |
| spawn-village | `core/spawn/SpawnVillageModule.java` | profiles, audit | listener, timer |
| community | `core/community/CommunityModule.java` | profiles, audit, economy | listener |
| properties | `core/property/PropertyModule.java` | profiles, audit, community | listener |
| quests | `core/quest/QuestModule.java` | profiles, combat, community, properties, spawn-village | listener, timer |
| marketplace | `core/marketplace/MarketplaceModule.java` | economy, community | listener, timer |
| adventure | `core/adventure/AdventureModule.java` | profiles | listener, timer |
| population | `core/population/PopulationModule.java` | none | listener, timer |
| vehicles | `core/vehicle/VehicleModule.java` | profiles | listener |
| explorer | `core/explorer/ExplorerModule.java` | none | none |

## Cross-module service-call observations

These are the highest-value places where the declared dependency graph and runtime service access need to be read together:

1. **ProfessionModule → EconomyModule:** `payProfessionReward` uses the optional economy service, but `economy` is not a hard module dependency because profession XP must continue when currency is unavailable. Added an explicit `ModuleState.ENABLED` guard before accessing `EconomyModule.service()`. Disabled/failed/blocked Economy now skips only the optional money payout; profession XP and linked skill XP remain available. Added `ProfessionModuleTest` source for enabled/disabled/failed/blocked/null state handling (not run).
2. **HudModule → SurvivalModule:** Survival is not a declared dependency, but HUD treats it as optional and checks null/feature availability before showing thirst/stamina. This is a deliberate optional cross-module integration; preserve the guard.
3. **AdventureModule → EconomyModule:** Companion marketplace checks for an economy module/service and returns unavailable/review states when missing. Economy is optional to the rest of Adventure; do not make it a hard dependency.
4. **AdventureModule → SpawnVillageModule / PropertyModule:** These services protect companion attack/deployment. Calls are config-gated and fail closed when protection services are unavailable. They are safety integrations, not reasons to silently bypass protection.
5. **PopulationModule → SpawnVillageModule / PropertyModule:** Spawn-village and property checks are optional service lookups with conservative fallback/denial paths. Verify these paths remain fail-closed when a provider is disabled or unavailable.
6. **VehicleModule → PropertyModule:** Vehicle deployment uses property protection when the feature gate is enabled; an unavailable property service blocks deployment. The property dependency is not declared, so the optional/fail-closed contract should remain explicit.
7. **QuestModule → profiles/combat/community/properties/spawn-village**, **MarketplaceModule → economy/community**, **CommunityModule → profiles/audit/economy**, **PropertyModule → profiles/audit/community**, **ForgeModule → profiles/economy/items/audit/skills**, and **ShopModule → economy/items** are declared in their module contracts and should remain the source-of-truth dependency edges.
8. **PopulationBuiltInActions → QuestModule / EconomyModule / AdventureModule:** these are optional NPC actions. They check the corresponding gameplay config gates, attempt the service lookup inside a guarded action and return a denied/failed result when the service is unavailable. They are not hard Population module dependencies; preserve the action-level failure response and never dispatch an unguarded console command.

## Resource ownership observations

- Direct calls to `ModuleContext.registerListener`, `runTaskTimer` and `runTaskLater` are present across the modules listed above; module contexts are the intended cleanup boundary.
- A module class with no direct context registration may still own services/repositories or register callbacks through a shared service. Do not classify it as resource-free from this syntactic scan.
- The root command, main menu, selected global listeners, API service registration, tombstone service and other bootstrap-created objects remain outside a single module's direct context and need a separate global-resource ownership map.
- The scan does not yet prove that every Bukkit task/listener is registered through ModuleContext. Static references to direct Bukkit registration and helper wrappers must be traced in the next lifecycle pass.

## Required follow-up / source-only correction

- Keep the Profession → Economy optional-service guard and its source test in place; do not convert Economy into a hard Profession dependency.
- Keep Adventure/Population/Vehicle protection lookups fail-closed.
- Trace every module's transitive service calls and every helper-created task/listener to the actual owning context.
- Reconcile the global bootstrap resources separately from module-owned resources.

## Result

**Static inventory complete for 35 registered module classes.** The direct dependency list and obvious optional cross-service calls are recorded. Resource ownership and transitive dependency proof remain open; no module is certified fully isolated by this scan.


## Source correction completed — optional profession money payout

Changed:
- `src/main/java/com/platinum/core/profession/ProfessionModule.java` — skips only currency payout unless the Economy module is explicitly ENABLED.
- `src/test/java/com/platinum/core/profession/ProfessionModuleTest.java` — authored state-gate test for ENABLED, DISABLED, FAILED, BLOCKED and null states.

The test was not executed. No build or runtime operation was performed.


### Additional optional action review

`PopulationBuiltInActions` was inspected separately from `PopulationModule`. Its quest-board/acceptance and banker-balance actions wrap service lookups in runtime guards and return safe denied/failed results when Quest/Economy is disabled or unavailable. Companion actions similarly guard the optional Adventure service. These calls do not justify hard dependencies for the whole Population module; they are action-level optional integrations.
