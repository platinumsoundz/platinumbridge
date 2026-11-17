# V2-01B — Feature-row reconciliation and source fixes

**Date:** 2026-11-13  
**Repository:** `platinumsoundz/PlatinumBridge`  
**Active development branch:** `feature/standalone-core`  
**Reference branch:** `master` (preserved; not the development target)  
**Audit type:** static source, configuration, documentation and test-source review  
**Verification boundary:** no Gradle build, test execution, CI, Paper runtime, Java/Bedrock client, live server or deployment was run.

## 1. Purpose and current result

The active-branch package/test navigation evidence is recorded in [V2-01B Source Package Evidence Index](PLATINUMBRIDGE_V2_01B_SOURCE_PACKAGE_EVIDENCE_2026-11-13.md), and the family-level source/configuration/route/persistence/test anchors are cross-referenced in [V2-01B Feature Crosswalk](PLATINUMBRIDGE_V2_01B_FEATURE_CROSSWALK_2026-11-13.md). This is an index only; it does not replace the remaining detailed sub-feature audit.

V2-01B is the first required V2 task. It reconciles what is actually implemented before adding more feature families. This first pass uses the existing V2-01 Parts 1–9, the Phase 2 progression audit, the current source and configuration, and targeted reinspection of affected code.

This is the **source-level V2-01B row reconciliation** for the 30 feature-register families. Each family now has a defensible source status, owner-module/package evidence, configuration gate, player/staff route, capability boundary, durable-state/test anchors and explicit limitation in the [Feature Crosswalk](PLATINUMBRIDGE_V2_01B_FEATURE_CROSSWALK_2026-11-13.md). The 206 detailed product-plan bullets remain a finer-grained implementation backlog to be refined in the relevant V2 feature batches; they are not misrepresented as completed features.

## 2. Confirmed source fixes made in this pass

1. **Duplicate skill XP from overlapping profession hooks removed.** Mining, farming, foraging, fishing, hunter kills and enchanting now award their profession XP without awarding the same skill XP a second time. The native progression event path remains the authoritative skill award path. Alchemist potion actions retain their linked Alchemy skill reward because that is a separate action from brewing-stand Alchemy XP.
2. **Optional reward-ledger startup failure now fails closed.** Progression gameplay no longer dereferences a null RewardsManager if its optional bootstrap ledger failed to initialise. Movement and hostile-mob Platinum XP rewards are skipped safely, with one clear diagnostic rather than an event-handler exception or repeated log spam.
3. **Mob profile dependency graph corrected.** MobProfileModule now declares both UI and HUD dependencies because its tracker update path calls the HUD module. HUD does not depend on mob profiles, so this does not create a dependency cycle.
4. **Profession leaderboard reconciled.** Enchanting is now included in the profession total. A focused source test covers all 12 default professions.
5. **Profession menu reconciled.** The current 12-profession catalogue now has 12 display slots, so the final sorted profession is no longer silently hidden.
6. **Player-facing XP wording corrected.** The Handbook now says completed quests award Platinum XP, matching the actual reward transaction path rather than calling it vanilla Minecraft XP.
7. **Configurable skill-catalogue mismatch is fail-closed.** ProgressionGameplayModule now checks that a configured skill reward hook exists in the active skill catalogue, disables a missing/failed hook after the first occurrence and records one diagnostic instead of producing repeated errors during play.
8. **Forge tier overflow corrected.** `ForgeUpgradeDefinition` now rejects `Integer.MAX_VALUE` as a source tier before the `+1` transition can overflow into a negative target tier. The missing boundary test from the default branch was restored and expanded to cover negative currency/XP and empty ingredients.
9. **Player-facing XP currency clarified.** Vehicle race rewards now explicitly say "vanilla Minecraft XP" so they are not confused with Platinum XP or skill XP.
10. **Paper packaging cleanup.** Removed the unused Forge `META-INF/mods.toml` template from the Paper plugin resources. The tracked generated `.gradle/` and `build/` outputs are not present on the current working line; `.gitignore` excludes them.
11. **Excluded 5 Sleeves player and command routes removed.** Removed the player-facing Sleeve Collection category, Sleeve loadout screen/actions, profile Sleeve counters, developer-menu prototype grant, and `/platinum sleeves` developer command/status/give route. Removed the corresponding category availability branch and updated its source test. The Sleeve module, prototype implementation, IDs and persisted profile fields remain preserved but are no longer exposed through the universal menu or command surface. This is a route cleanup only; no player data migration or deletion was made.
12. **Population module default made explicit.** The active bootstrap registers 35 modules, but `core.modules` contained only 34 explicit switches. `ModuleRegistry` defaults missing switches to `true`, so the runtime default was already enabled; the missing `core.modules.population.enabled: true` entry and matching `ModuleConfigurationTest` row now make that behaviour explicit and keep the registered-module/default test inventory complete. The separate `core.population.enabled: false` master gate and child feature gates still keep Living Population gameplay opt-in. No runtime behaviour change is intended.

All source changes above are committed to the existing working line. Authored tests remain unrun.

## 3. Initial 30-family source classification

Statuses describe source evidence only. "Implemented-unverified" means a connected source path exists, not that the whole advertised V2 journey is complete.

| ID | Initial source status | Main evidence | Main gap / next acceptance |
|---|---|---|---|
| CORE-00 | Implemented-unverified foundation | `core/module/ModuleRegistry.java`, `ModuleContext.java`, `Platinum.java`; 35 registrations | Audit every direct listener/task/service and prove shutdown/disable ownership |
| CORE-01 | Partial | `core/profile/PlayerProfileStore.java`, profile module and UUID-backed profile services | Full schema migration, restart, corruption, privacy, import/export and backup matrix |
| CORE-02 | Implemented-unverified foundation | `core/security/CapabilityService.java`, admin and audit modules | Every command/menu/NPC/service action needs a capability and failure-path mapping |
| CORE-03 | Partial | Internal shared services, content and placeholder foundations | Stable versioned public API, extension lifecycle and compatibility contract |
| CORE-04 | Partial | `config/ConfigurationEngine.java`, diagnostics, setup transaction services | Service-owned reload/rollback contracts, complete health/dependency explanation |
| PLAYER-01 | Partial | Progression, skills, character build, professions, leaderboard and reward paths | Reward-source ownership, full player journey, catalogue parity, caps, stat consumers and persistence |
| COMBAT-01 | Partial | Combat module/service/rules, abilities, movement and boss-phase source | Full ability/defence/magic/PvP catalogue, balance, configuration and combat acceptance |
| ITEM-01 | Partial | Item identity, item/content registries and Forge transactions | Canonical identity through crafting, affixes, repair, trade, mail, shop, collections and Bedrock |
| PROF-01 | Partial | Profession progression, ProfessionModule and gathering chain | Complete job loops, resource regeneration, contracts/orders, anti-farm and every award source |
| SURV-01 | Partial | SurvivalModule, ShelterQuality, SurvivalStatistics and environmental events | Full condition lifecycle, world/region gates, death/recovery, food/water/sleep and performance |
| MOB-01 | Partial | MobProfileModule, MobBehaviourModule, encounter and boss services | Complete archetypes, ecology, loot, faction, bestiary, population and cleanup acceptance |
| QUEST-01 | Partial | QuestModule, QuestService, DialogueGraph, achievement/challenge paths | Authored campaigns, reset rules, sharing/offline progress and reward recovery |
| NPC-01 | Partial | SpawnVillageService service residents and QuestService dialogue graph | Reusable NPC registry, schedules, authoring, persistent choices and interaction-route arbitration |
| WORLD-01 | Partial | Explorer/Atlas, waypoints, discovery and teleport countdown | Complete Wayfinder unlock/return journey, dimension policy and safe travel coverage |
| DUNGEON-01 | Partial | DungeonRunCoordinator and DungeonChallengeService | Dedicated lifecycle, instances/rooms, queue, checkpoints and restart/offline participant recovery |
| ECON-01 | Implemented-unverified foundation | Economy journal, shop, marketplace, mailbox, guild bank and trade source | End-to-end crash/concurrency/dupe tests; trade remains gated until escrow acceptance |
| SOCIAL-01 | Partial | CommunityService friends, parties, guilds, mail, reports and moderation | Blocking/privacy, messaging, party UX, full guild/faction/town journeys and recovery |
| LAND-01 | Partial | Property module, claim/protection and property store | Trust/flags, rollback, staff inspection and optional protection adapter acceptance |
| SPAWN-01 | Partial | SpawnVillageModule/service and protected setup transaction | First-run wizard, all spawn/respawn modes, preview/import/export and rollback journey |
| EVENT-01 | Implemented-unverified foundation | Event Director, Encounter Director, event store and reward hooks | Full reversible world-state policy, reward recovery, content breadth and restart acceptance |
| UI-01 | Partial | Nether Star menu, UIModule, HUD coordinator and NPC routes | Route parity, accessibility/localization, channel ownership, inventory safety and Bedrock UX |
| ADMIN-01 | Partial | Capability, audit, diagnostics, moderation and protected setup | Complete per-action permission matrix, operational recovery and anti-exploit coverage |
| DEV-01 | Partial | Content definitions, feature registry and internal API foundations | Stable public API, extension contracts, content-pack validation and distribution |
| PROPERTY-01 | Partial | Property/furniture/settlement foundations | Full settlement simulation, residents, projects and lifecycle |
| WORLD-02 | Partial | World profile/feature ownership and selected spawn/world APIs | World generation, reset, import/export, resource-world lifecycle and rollback |
| NETWORK-01 | Deferred / adapter architecture | Platform identity and integration abstractions | No complete proxy/multi-server identity, economy, party or transfer layer confirmed |
| RETAIN-01 | Partial | Achievements, rewards, collections and rotating challenges | Full streaks, login rewards, milestones, collection journeys and time/reset policy |
| MODE-01 | Planned / partial foundations | Shared modules and world ownership foundations | Actual server-mode preset matrices and mode-specific player journeys are not yet implemented |
| INTEGRATION-01 | Adapter candidates | LegacyIntegrationRegistry, PlatformModule and ViaVersion adapter | Each provider needs independent optionality, version checks, failure isolation and tests |

## 4. Cross-cutting findings still open

### 4.1 Module ownership and dependencies

- 35 modules are registered. The module registry orders declared dependencies, detects cycles, blocks unavailable dependencies and cleans resources registered through ModuleContext.
- The lifecycle contract does not automatically own resources created outside ModuleContext. Every module still needs a resource inventory.
- Several services and root command/menu listeners are created outside module ownership and need explicit global lifecycle treatment.
- A declared module dependency must match actual service calls. The mob-to-HUD dependency was one confirmed mismatch and has now been corrected.
- Trade remains blocked pending escrow acceptance. Module enabled state must never be presented as playable readiness.

### 4.2 Reward and progression ownership

- Native skill awards and profession XP are distinct currencies. The duplicate skill routes listed in Phase 2 have now been corrected in the profession event hooks.
- Reward ledger availability is an optional bootstrap service, not a registered module. Progression event handlers now fail closed if it is absent, but a future shared service/readiness contract is still needed.
- Dungeon completion still needs an explicit policy for offline participants and partial success between the direct Platinum XP reward and quest progress.
- Reward history, pending reward inbox, source attribution and cross-store transaction reconciliation remain future work.
- Platinum XP, skill XP, profession XP, guild XP, achievement points, vanilla Minecraft XP and spendable currency must remain visibly distinct.

### 4.3 Player access and permission

- Normal player feature access should be Nether Star-first; commands are optional shortcuts.
- Staff/owner actions remain capability-gated.
- The full command/menu/NPC/sign/action matrix is not complete.
- 5 Sleeves-specific UI residue remains a cleanup task; do not extend the prototype or include it in universal V2 scope.

### 4.4 Persistence and runtime safety

- Profiles, economy, marketplace and setup have stronger source-level durability than several smaller discovery/reward/property stores.
- Every store needs schema, bounded size, corruption, backup, migration, restart, concurrency and recovery evidence.
- Main-thread file I/O and serialization budgets remain to be traced.
- Java/Bedrock support must be declared per feature; the platform abstraction is not a blanket compatibility claim.

## 5. Branch consolidation findings

- PR #3 and #4 are already merged into their historical parent branches; PR #10 was already merged into `feature/standalone-core`.
- PR #1's short ecosystem boundary note has been integrated into `docs/ECOSYSTEM_ALIGNMENT_AND_ROADMAP.md`.
- The current source already contains more developed versions of the key PR #7 fixes (community protected-target handling, profile backup safety and sale-ledger persistence). This pass additionally fixed the duplicate skill path and HUD dependency. PR #7's unapproved VIP permission attachment and extra woodcutter catalogue expansion were not imported.
- PR #8's world-profile, feature-ownership, Atlas and Explorer foundations are already present in newer form on the current working line; the old branch's bootstrap, command and ModuleContext versions are older and were not imported wholesale.
- PR #9's generated `.gradle/` and `build/` artifacts are not present on the current working line; the unused Forge `mods.toml` template has been removed. Its older README/workflow snapshot was not imported.
- PR #2 is an older ecosystem delivery proposal superseded by the current V2 Universal Platform Plan and current owner operating rules.
- These old PRs are being reconciled into the one current development line; their historical branches are not a reason to create new development branches.

## 6. Exact next implementation sequence

1. V2-01B family-level source reconciliation is complete for all 30 feature-register rows; the crosswalk and supporting evidence documents are linked above.
2. Continue the remaining V2-01 overall audit items—global resource ownership, exact per-action readiness/permission tracing, nested config readers, event adapters and detailed Minecraft-loop mapping—as tracked follow-up work.
3. Start **V2-02C2 — Server-profile preset model and read-only preview**. It is a read-only foundation slice and does not require builds, tests or live-server operations.

### V2-02C2 preview acceptance

The initial preset catalogue will cover Survival/SMP, RPG, Town, Hardcore, Prison, Skyblock/OneBlock, Creative, Minigame and Custom. The preview must show all proposed module/feature changes, dependencies, world ownership assumptions, player-menu effects, unsupported capabilities and safe defaults. It is read-only; applying a preset is a separate later, explicitly approved setup operation.

## 7. Verification and approval boundary

- Source fixes and documentation updates are committed to the current working line.
- Tests have been authored/updated but **not run**.
- No Gradle build, CI, Paper server, Java client, Bedrock client or live MineKeep operation was run.
- No live configuration, world, player data, permission, release or deployment was changed.
- No paid service, licence, Lite/Pro split or payment feature is authorised.


## 8. Active-branch inventory recheck — 2026-11-13

This section supersedes the earlier 33-module count in the first-pass inventory. It was re-counted directly from the active branch bootstrap and descriptor at commit `0e54cc30f75439c54094811a0eed83735af01091`.

- **Active branch:** `feature/standalone-core`; the audited source head is `0e54cc30f75439c54094811a0eed83735af01091`.
- **Tracked tree inventory:** 1,058 files; 588 Java files; 213 Java files under the test source tree. These are inventory counts only, not quality or coverage scores.
- **Registered modules:** 35 `registerSafely` registrations in `src/main/java/com/platinum/Platinum.java`, not 33. The exact IDs are: `profiles`, `abilities`, `combat`, `content`, `items`, `equipment-mastery`, `platform`, `ui`, `mob-profiles`, `mob-behaviours`, `audit`, `economy`, `shop`, `skills`, `character-build`, `professions`, `hud`, `admin`, `sleeves`, `placeholders`, `progression-gameplay`, `survival`, `movement-abilities`, `aerial-traversal`, `forge`, `trade`, `spawn-village`, `community`, `properties`, `quests`, `marketplace`, `adventure`, `population`, `vehicles`, `explorer`.
- **Permission descriptor:** 47 `platinum.*` permission nodes are declared in `src/main/resources/plugin.yml`. This is a node count, not a count of capability IDs or protected actions; CORE-06's separate 67 named capability inventory remains a different measure.
- **Bootstrap boundary:** the module registry is created and populated in `Platinum.java`; the root command, central menu and selected global services/listeners are also registered outside module-owned startup. The earlier resource-ownership finding therefore remains open; 35 registrations do not prove complete isolation.
- **Configuration:** `src/main/resources/config.yml` contains module switches plus independent gameplay families. A key's presence/default is not proof that every advertised feature is wired to it.

The count correction is a documentation reconciliation only. No source, test, configuration, build, CI or server state was changed in this recheck.

## 9. Current execution boundary

The Owner's current instruction is to continue the V2 source batches on `feature/standalone-core` through V2-27 without routine pauses. The current verification restriction remains in force: source and documentation edits only; tests may be authored but must not be executed; no build, compilation, CI, JAR packaging, Paper runtime, Java/Bedrock client run, MineKeep/live-server operation, deployment, merge or release. Stop only for a genuine Owner decision or a verification that cannot be replaced by source-level work.

V2-01B is **COMPLETE at the feature-register family-row level**. Exact nested sub-feature/action tracing, global-resource ownership, vanilla-loop event-adapter mapping, runtime fault injection and Java/Bedrock acceptance remain explicitly open in the broader V2-01 audit. These are not silently claimed complete and will be continued through the relevant V2 implementation batches.


## 10. V2-01B source correction — excluded Sleeve menu and command routes

The active menu and root command source no longer expose the held 5 Sleeves prototype through player-facing, developer-menu or `/platinum sleeves` command routes. The preserved prototype module and stored profile fields remain in source for historical continuity, but the universal menu and command surface no longer present or grant those items. This aligns the code with the Owner-approved V2 scope boundary (5 Sleeves on hold and excluded). The focused menu-availability test source was updated accordingly and remains unrun.

Changed source/test files:
- `src/main/java/com/platinum/menu/PlatinumMenu.java`
- `src/main/java/com/platinum/command/PlatinumCommand.java`
- `src/main/java/com/platinum/menu/CategoryMenuAvailability.java`
- `src/test/java/com/platinum/menu/CategoryMenuAvailabilityTest.java`

No build, compilation, test execution, CI, server or data operation was performed. Static source inspection only.


## 11. V2-01B source correction — explicit Population module default

A direct comparison of `Platinum.java` registrations, `ModuleRegistry` configuration lookup, `config.yml` and `ModuleConfigurationTest` found that the active bootstrap registers `population`, but `core.modules.population.enabled` was absent. Since `ModuleRegistry` defaults a missing switch to true, the effective runtime default was true but was not explicit or covered by the configuration-default test. Added the explicit true switch and matching expected-default test entry. The independent `core.population.enabled` master feature gate remains false by default, with all child population feature flags also opt-in. Tests remain unrun.

Changed files:
- `src/main/resources/config.yml`
- `src/test/java/com/platinum/config/ModuleConfigurationTest.java`

This is a configuration clarity/test-coverage correction; no module enablement behaviour was intentionally changed.


## 12. Existing cross-cutting evidence incorporated into V2-01B

The 35-module declared dependency/resource-call inventory is now recorded in [V2-01B Module Dependency Recheck](PLATINUMBRIDGE_V2_01B_MODULE_DEPENDENCY_RECHECK_2026-11-13.md). It distinguishes hard dependencies from optional fail-closed service lookups and records the remaining global-resource ownership work.

The following active-branch documents are now treated as supporting evidence for the corresponding V2-01B dimensions. They provide cross-cutting matrices; they do not automatically complete every feature-family row.

- **Commands, menu actions and capabilities:** [CORE-06 Permission and Capability Matrix](CORE_06_PERMISSION_CAPABILITY_MATRIX_2026-11-13.md) and [Menu Action Matrix](MENU_ACTION_MATRIX.md). CORE-06 records 67 named capabilities mapped across 47 descriptor nodes, with action-boundary checks and population NPC action authorization. The menu matrix has been refreshed against the active source and now records 64 current pages with the excluded Sleeve route removed. Remaining per-feature route-to-service/readiness trace is open.
- **Persistence and recovery:** [CORE-05 Cross-Store Persistence and Recovery Matrix](CORE_05_PERSISTENCE_RECOVERY_MATRIX_2026-11-13.md). This records store ownership, bounds, atomic/backup/journal strategies and unresolved crash/concurrency limitations. Exact row-to-store mapping and runtime fault injection remain open.
- **UI/accessibility/localization:** [CORE-08 UI Ownership, Inventory Safety, Accessibility and Localization](CORE_08_UI_ACCESSIBILITY_LOCALIZATION_2026-11-13.md). This records shared channel ownership and the current inventory/accessibility foundation; full translation and client acceptance remain open.
- **Configuration transaction safety:** [CORE-07 Configuration Transaction Policy](CORE_07_CONFIGURATION_TRANSACTION_POLICY_2026-11-13.md). The source index separately records current module switches and notes that each nested gameplay key still needs its reader/route mapping.
- **API/content and compatibility:** [CORE-11 Public API and Content Extension Contract](CORE_11_PUBLIC_API_CONTENT_EXTENSION_CONTRACT_2026-11-13.md) and [CORE-12 Release Evidence and Compatibility Matrix](CORE_12_RELEASE_EVIDENCE_COMPATIBILITY_MATRIX_2026-11-13.md). These are contract/release evidence, not proof of third-party or Java/Bedrock runtime acceptance.

V2-01B is **COMPLETE at the feature-register family-row level**. Exact nested sub-feature/action tracing, global-resource ownership, vanilla-loop event-adapter mapping, runtime fault injection and Java/Bedrock acceptance remain explicitly open in the broader V2-01 audit. These are not silently claimed complete and will be continued through the relevant V2 implementation batches.


## 13. Feature crosswalk added

The 30-family crosswalk is now recorded in [V2-01B Feature Crosswalk](PLATINUMBRIDGE_V2_01B_FEATURE_CROSSWALK_2026-11-13.md). It maps owning modules, main configuration gates, player/staff entry routes, primary durable state and representative authored tests, with a conservative source status and explicit remaining boundary for every family. It is a family-level map; exact nested feature/action tracing and test assertion review remain open.


## 14. V2-01B source correction — full module-default test coverage

A static set comparison between the 35 bootstrap registration IDs, 35 explicit `core.modules.*.enabled` keys and `ModuleConfigurationTest.EXPECTED_MODULES` found one remaining mismatch: `equipment-mastery` was registered and configured but absent from the test's expected-default map. Added `Map.entry("equipment-mastery", true)`. The authored configuration-default test now has an expected row for every registered module. This is static source reconciliation only; the test was not run.


## 15. V2-01B source correction — optional profession economy service

The 35-module dependency recheck found that `ProfessionModule` calls the Economy service for optional money rewards without declaring Economy as a hard dependency. Adding a hard dependency would disable profession XP when Economy is intentionally off, so the source now checks that the Economy module is ENABLED before attempting the currency payout. Profession XP and linked skill XP continue independently. Added `ProfessionModuleTest` source for the state gate; not run.

See [V2-01B Module Dependency Recheck](PLATINUMBRIDGE_V2_01B_MODULE_DEPENDENCY_RECHECK_2026-11-13.md).


## 16. V2-01B source-level completion checkpoint — 2026-11-13

**Status: COMPLETE — source-level feature-row reconciliation.**

The V2-01B exit gate is met at the feature-register family-row level. All 30 rows have a conservative status and cross-reference to source/package, module registration, configuration, player/staff route, capability boundary, durable state, representative authored tests and known limitations. The pass corrected the active branch/inventory baseline, removed the excluded 5 Sleeves menu/command routes while preserving prototype data, completed the 35-module config/test inventory and guarded optional Profession money payouts when Economy is disabled.

**Next batch: V2-02C2 — Server-profile preset model and read-only preview.** The broader V2-01 audit remains open for deeper bullet-level/action-level mapping, global resource ownership, event-adapter tracing and runtime/Java/Bedrock acceptance. Tests/builds/server operations remain unrun/unauthorised.
