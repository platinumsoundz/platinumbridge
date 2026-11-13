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

1. **ProfessionModule → EconomyModule:** `awardMoney` calls `plugin.getEconomyModule().service().deposit(...)`, but `economy` is not declared as a module dependency. This appears intended to be optional money payout; when Economy is disabled, `EconomyModule.service()` throws and the existing catch logs a warning. It does not disable the whole Profession module, but it should gain a clean availability guard so disabled optional currency rewards are silently skipped rather than logged as payout failures.
2. **HudModule → SurvivalModule:** Survival is not a declared dependency, but HUD treats it as optional and checks null/feature availability before showing thirst/stamina. This is a deliberate optional cross-module integration; preserve the guard.
3. **AdventureModule → EconomyModule:** Companion marketplace checks for an economy module/service and returns unavailable/review states when missing. Economy is optional to the rest of Adventure; do not make it a hard dependency.
4. **AdventureModule → SpawnVillageModule / PropertyModule:** These services protect companion attack/deployment. Calls are config-gated and fail closed when protection services are unavailable. They are safety integrations, not reasons to silently bypass protection.
5. **PopulationModule → SpawnVillageModule / PropertyModule:** Spawn-village and property checks are optional service lookups with conservative fallback/denial paths. Verify these paths remain fail-closed when a provider is disabled or unavailable.
6. **VehicleModule → PropertyModule:** Vehicle deployment uses property protection when the feature gate is enabled; an unavailable property service blocks deployment. The property dependency is not declared, so the optional/fail-closed contract should remain explicit.
7. **QuestModule → profiles/combat/community/properties/spawn-village**, **MarketplaceModule → economy/community**, **CommunityModule → profiles/audit/economy**, **PropertyModule → profiles/audit/community**, **ForgeModule → profiles/economy/items/audit/skills**, and **ShopModule → economy/items** are declared in their module contracts and should remain the source-of-truth dependency edges.

## Resource ownership observations

- Direct calls to `ModuleContext.registerListener`, `runTaskTimer` and `runTaskLater` are present across the modules listed above; module contexts are the intended cleanup boundary.
- A module class with no direct context registration may still own services/repositories or register callbacks through a shared service. Do not classify it as resource-free from this syntactic scan.
- The root command, main menu, selected global listeners, API service registration, tombstone service and other bootstrap-created objects remain outside a single module's direct context and need a separate global-resource ownership map.
- The scan does not yet prove that every Bukkit task/listener is registered through ModuleContext. Static references to direct Bukkit registration and helper wrappers must be traced in the next lifecycle pass.

## Required follow-up / source-only correction

- Add an explicit Economy availability guard to the Profession money-reward path, preserving profession XP and non-money rewards when Economy is disabled.
- Add a focused pure test for the guard's enabled/disabled behaviour; author only, do not execute.
- Keep Adventure/Population/Vehicle protection lookups fail-closed.
- Trace every module's transitive service calls and every helper-created task/listener to the actual owning context.
- Reconcile the global bootstrap resources separately from module-owned resources.

## Result

**Static inventory complete for 35 registered module classes.** The direct dependency list and obvious optional cross-service calls are recorded. Resource ownership and transitive dependency proof remain open; no module is certified fully isolated by this scan.
