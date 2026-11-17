# V2-01B — Active source package and test evidence index

**Date:** 2026-11-13  
**Repository:** `platinumsoundz/PlatinumBridge`  
**Branch:** `feature/standalone-core`  
**Source baseline:** `0e54cc30f75439c54094811a0eed83735af01091`  
**Audit type:** repository tree, bootstrap, descriptor, package and test-file inventory  
**Execution boundary:** static inspection only; no tests/builds/CI/runtime/server actions.

## Purpose and limits

This index records exact repository package paths and authored test-package evidence for the 30 feature families in the V2 register. It is a navigation and evidence index, not a substitute for reading each implementation or tracing every player/staff action. A test file's presence does not prove that it covers the full feature or passes. A package association is a navigation aid; it is not proof of a direct runtime dependency.

The active tree inventory at the source baseline contains 1,058 tracked files, 588 Java files in total, and 213 Java files under `src/test/java`. The Java total includes main and test sources. These are raw counts only.

## Active bootstrap and descriptor facts

- `src/main/java/com/platinum/Platinum.java` contains 35 `moduleRegistry.registerSafely` calls.
- The 35 registered module IDs are: `profiles`, `abilities`, `combat`, `content`, `items`, `equipment-mastery`, `platform`, `ui`, `mob-profiles`, `mob-behaviours`, `audit`, `economy`, `shop`, `skills`, `character-build`, `professions`, `hud`, `admin`, `sleeves`, `placeholders`, `progression-gameplay`, `survival`, `movement-abilities`, `aerial-traversal`, `forge`, `trade`, `spawn-village`, `community`, `properties`, `quests`, `marketplace`, `adventure`, `population`, `vehicles`, `explorer`.
- `src/main/resources/plugin.yml` declares 47 `platinum.*` permission nodes. CORE-06's 67 named capabilities are a separate count and must not be conflated with permission nodes.
- `src/main/resources/config.yml` now declares 35 explicit `core.modules.*.enabled` switches matching the 35 registered modules (32 true, 3 false: vehicles, trade and sleeves). Living Population's module switch is explicitly true for diagnostics/data access, while its separate `core.population.enabled` master gameplay gate remains false and child features remain opt-in. Each key still needs to be traced to the code that reads it and the route it actually controls.
- The central command/menu entry points and selected global listeners/services are created by the plugin bootstrap outside per-module `ModuleContext` ownership. This remains an explicit V2-01C/lifecycle audit item.
- `ModuleRegistry`, `FeatureRegistry`, `ModuleContext`, `ResourceCleanup`, `GuardedEventRegistrar` and `TaskFailureGate` are the shared lifecycle foundations. Their existence does not prove that every module uses them for every resource.

## Feature-family package map

| Feature register ID | Main source package/path families | Authored test package/path families | Static source assessment |
|---|---|---|---|
| CORE-00 | `com/platinum/Platinum.java`; `core/module`; `core/diagnostics` | `core/module`; `core/diagnostics` | Lifecycle foundation exists; direct/global resource ownership still needs per-module tracing |
| CORE-01 | `core/profile`; `core/identity`; `core/persistence`; `core/death` | `core/profile`; `core/identity`; `core/persistence`; `core/death` | UUID profiles and typed identity/schema foundations exist; full store-by-store recovery matrix remains open |
| CORE-02 | `core/security`; `core/audit`; `core/admin` | `core/security`; `core/audit`; `core/admin` | Capability/audit foundations exist; action-by-action service boundary and alternate-route mapping remains open |
| CORE-03 | `api`; `core/content`; `core/identity`; `core/transaction`; `core/pack` | `api`; `core/content`; `core/identity`; `core/transaction`; `core/pack` | Versioned API and content contracts exist; external extension lifecycle and packaging remain limited |
| CORE-04 | `config`; `core/diagnostics`; `core/setup` | `config`; `core/diagnostics`; `core/setup` | Configuration validation, preview and protected setup transaction foundations exist; complete preset and runtime rollback acceptance remains open |
| PLAYER-01 | `core/profile`; `core/profession`; `core/quest` | `core/profile`; `core/profession`; `core/quest` | Profile-backed levels/skills/build/profession foundations exist; full authored catalogue, reward ownership and player journey remain partial |
| COMBAT-01 | `core/ability`; `core/combat`; `core/encounter` | `core/ability`; `core/combat`; `core/encounter` | Combat tags, safe zones, damage modifiers, abilities and boss-phase foundations exist; full defence/magic/balance journey remains partial |
| ITEM-01 | `core/item`; `core/forge`; `core/content` | `core/item`; `core/forge`; `core/content` | Item identity, equipment mastery and forge foundations exist; item conservation across all transaction/recipe routes remains open |
| PROF-01 | `core/profession`; `core/item`; `core/population` | `core/profession`; `core/population` | Profession progression and gathering chains exist; full jobs, resource regeneration, orders and anti-farm acceptance remain partial |
| SURV-01 | `core/survival`; `core/profile` | `core/survival` | Thirst, stamina, temperature, injuries, treatment and event foundations exist; food/water/shelter/season lifecycle remains partial |
| MOB-01 | `core/mob`; `core/encounter`; `core/population` | `core/mob`; `core/encounter`; `core/population` | Mob profile/behaviour and population foundations exist; complete ecology, factions, loot and cleanup remain partial |
| QUEST-01 | `core/quest`; `core/profile`; `core/population` | `core/quest`; `core/profile`; `core/population` | Quest/objective/dialogue/reward foundations exist; full authoring, branching campaigns and offline/party recovery remain partial |
| NPC-01 | `core/population`; `core/spawn`; `core/adventure`; `core/quest` | `core/population`; `core/spawn`; `core/adventure`; `core/quest` | Spawn residents, population/NPC identity and companion foundations exist; general NPC authoring/schedules/services remain incomplete |
| WORLD-01 | `core/explorer`; `core/teleport`; `core/world` | `core/explorer`; `core/world` | Discovery, Atlas, waypoint and teleport foundations exist; full Wayfinder unlock/paid-return policy remains incomplete |
| DUNGEON-01 | `core/dungeon`; `core/encounter`; `core/quest` | `core/dungeon`; `core/encounter` | Bounded wave challenge and encounter foundations exist; no complete isolated-instance lifecycle is established |
| ECON-01 | `core/economy`; `core/shop`; `core/marketplace`; `core/trade`; `core/community` | `core/economy`; `core/shop`; `core/marketplace`; `core/trade`; `core/community` | Journal, shop, marketplace, mailbox/guild bank and gated trade foundations exist; cross-store crash/concurrency acceptance remains open |
| SOCIAL-01 | `core/community`; `core/population` | `core/community`; `core/population` | Friends/party/guild/mail/moderation foundations exist; blocking/privacy, group journeys and full chat UX remain partial |
| LAND-01 | `core/property`; `core/world` | `core/property`; `core/world` | Claim/protection/property store foundations exist; trust/flags, rollback and protection-provider acceptance remain open |
| SPAWN-01 | `core/spawn`; `core/setup`; `core/world` | `core/spawn`; `core/setup`; `core/world` | Custom spawn, spawn modes, respawn routing and protected setup transaction foundations exist; full owner wizard and world-edit acceptance remain open |
| EVENT-01 | `core/survival`; `core/encounter`; `core/population` | `core/survival`; `core/encounter`; `core/population` | Event Director and encounter foundations exist; reversible world-state and restart/reward recovery remain partial |
| UI-01 | `core/ui`; `menu`; `core/text` | `core/ui`; `menu`; `core/text` | Nether Star menu/HUD/accessibility/localization foundations exist; full route parity, inventory and Bedrock acceptance remain open |
| ADMIN-01 | `core/admin`; `core/security`; `core/audit`; `core/setup`; `core/diagnostics` | `core/admin`; `core/security`; `core/audit`; `core/setup` | Admin/moderation/capability/setup foundations exist; full operational/anti-exploit matrix remains partial |
| DEV-01 | `api`; `core/content`; `core/pack`; `core/integration` | `api`; `core/content`; `core/pack`; `core/integration` | Public API/content definitions/pack helpers exist; broader extension SDK, validators and distribution remain limited |
| PROPERTY-01 | `core/property`; `core/population`; `core/adventure` | `core/property`; `core/population`; `core/adventure` | Property/furniture/settlement/companion foundations exist; resident simulation and settlement projects remain partial |
| WORLD-02 | `core/world`; `core/spawn`; `core/explorer` | `core/world`; `core/spawn`; `core/explorer` | World profiles/ownership and selected world/spawn APIs exist; world generation/reset/import/export remain incomplete |
| NETWORK-01 | `core/platform`; `core/integration`; `core/identity` | `core/platform`; `core/integration`; `core/identity` | Platform/client identity and adapter abstractions exist; no complete proxy/multi-server transfer layer is confirmed |
| RETAIN-01 | `core/profile`; `core/quest`; `core/population` | `core/profile`; `core/quest`; `core/population` | Achievements/challenges/collections foundations exist; streaks, login rewards and reset/time policy remain partial |
| MODE-01 | `core/world`; `core/module`; `config` | `core/world`; `core/module`; `config` | Feature/world ownership foundations exist; complete server-mode preset/player journey matrix remains planned |
| INTEGRATION-01 | `core/integration`; `core/platform`; `core/pack` | `core/integration`; `core/platform`; `core/pack` | ViaVersion and platform adapter candidates exist; provider-by-provider optionality/version/failure tests remain open |

## Concrete shared source/test anchors

- Bootstrap and registration: `src/main/java/com/platinum/Platinum.java`.
- Module lifecycle: `src/main/java/com/platinum/core/module/ModuleRegistry.java`, `ModuleContext.java`, `ResourceCleanup.java`, `TaskFailureGate.java`.
- Feature gates: `src/main/java/com/platinum/core/module/FeatureRegistry.java`.
- Permission registry: `src/main/java/com/platinum/core/security/CapabilityService.java`; descriptor: `src/main/resources/plugin.yml`.
- Configuration: `src/main/java/com/platinum/config/ConfigurationEngine.java`; `src/main/resources/config.yml`.
- API: `src/main/java/com/platinum/api/PlatinumApi.java`, `src/main/java/com/platinum/api/internal/DefaultPlatinumApi.java`.
- Profile/persistence: `src/main/java/com/platinum/core/profile/PlayerProfileStore.java`, `src/main/java/com/platinum/core/persistence/YamlSchemaMigrationChain.java`.
- Setup: `src/main/java/com/platinum/core/setup` (28 main-source files and 25 test-source files in this package).
- Population: `src/main/java/com/platinum/core/population` (51 main-source files and 29 test-source files in this package).
- Adventure/companions: `src/main/java/com/platinum/core/adventure` (23 main-source files and 16 test-source files in this package).
- Menu safety: `src/main/java/com/platinum/menu` and `src/test/java/com/platinum/menu`.

## Open work that prevents V2-01B exit

1. Expand the package map into the detailed feature-register sub-feature rows; map each one to the exact implementation class/method and its owner module.
2. Trace every nested config key to its reader, default, runtime gate and menu/command feedback. Config presence alone is insufficient.
3. Map every player/staff menu, command, NPC and API route to one service method, readiness gate and capability check; identify global entry points and alternate routes.
4. Complete the resource inventory for all 35 modules plus globally owned listeners, scheduled tasks, Bukkit services and legacy managers.
5. Complete the persistence map for every store: schema/version, bounds, write strategy, backup, migration, replay/idempotency, corruption handling, restart path and cross-store partial failure.
6. Map each authored test to the behaviours it actually asserts; do not infer coverage from the test class name.
7. Record per-feature Java/Bedrock input, inventory, HUD, pack and identity constraints. No blanket Bedrock compatibility claim.
8. Keep the runtime/build/client acceptance list separate; it is intentionally not executed under the current restriction.

## V2-01B result

**Status: IN PROGRESS.** This index improves navigation and corrects the active source inventory. It does not close the detailed feature-row audit or certify any feature. The next source-only work is the detailed config/route/capability/persistence cross-reference, followed by resource ownership and vanilla-loop adapter traces.


### Additional source correction: complete module configuration defaults

The 35 registered module IDs now have 35 explicit module enable switches. `population` was the missing entry; it is explicitly true to preserve the pre-existing ModuleRegistry fallback, while the separate Living Population gameplay master switch remains false. `ModuleConfigurationTest` now lists the full 35-module set. The test was not run.


### Module-default test-set reconciliation

A static comparison of registered IDs, config keys and `ModuleConfigurationTest.EXPECTED_MODULES` found that `equipment-mastery` was the only registered/configured module missing from the expected-default test map. Added the missing true-default row. The three inventories now contain 35 IDs each; the test remains unrun.
