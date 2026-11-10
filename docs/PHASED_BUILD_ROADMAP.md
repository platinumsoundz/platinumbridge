# PlatinumBridge — Canonical Phased Build Roadmap

**Status:** planning baseline for the remaining build; Batch 0–8 source scope is complete, but Phase 1 verification is still open.
**Branch:** `feature/standalone-core`
**Planning baseline:** 2026-11-10
**Product target:** one modular PlatinumBridge Paper JAR; Java and Bedrock access; ordinary PlatinumSurvival first; The 5 Sleeves isolated as a separate profile/content pack.
**Scale ambition:** design and measure toward 100–300 concurrent players; this is a capacity target, not a guarantee for the current MineKeep plan or hardware.

This document is the canonical phase/batch map. The master feature-gap register remains the full feature inventory. A feature is not complete because it has a class, menu icon or config key: each slice must include persistence, permissions, recovery, player/staff UI, limits, documentation and acceptance evidence.

## 1. Overall plan

| Phase | Batches | Focus | Status |
|---|---:|---|---|
| Phase 1 — Foundation | 0–8 (9 batches) | Standalone core, shared services, initial survival/RPG/economy/gameplay, spawn/community/adventure foundations, startup hardening | Source scope complete; build/runtime/feature verification open |
| Phase 2 — PlatinumSurvival completion | 9–16 (8 batches) | Make the ordinary survival server a complete, coherent and testable experience | Planned |
| Phase 3 — The 5 Sleeves expansion | 17–20 (4 batches) | Isolated Sleeves profile, content, encounters and multiplayer/story systems | Planned |
| Phase 4 — Scale and public release | 21–23 (3 batches) | Performance, security, operations, compatibility, staged migration and growth | Planned |

**Total planning structure: 24 batches.** The batch count is a delivery structure, not a completion percentage. Phase 1 is source-complete for its written scope, but the plugin is not yet a verified test candidate. Phase 2 source work can continue while hosted build infrastructure is unavailable; no failed runner setup should stop source work, but no one may claim a successful build or issue an unverified JAR.

## 2. Phase 1 — Foundation (Batches 0–8)

| Batch | Delivered scope | Current evidence |
|---|---|---|
| 0 | Repository navigation, source-of-truth rules, generated index, hygiene and operating workflow | Source/docs complete |
| 1 | Diagnostics, isolated lifecycle, module registry, safe configuration, capabilities and audit | Source + focused tests committed; tests not verified executed |
| 2 | Player profiles, schema/migrations, backup recovery, content identity, progression and skill foundations | Source + focused tests committed; tests not verified executed |
| 3 | Survival, RPG and environment mechanics with independent controls and persistence-aware treatment | Source + focused tests committed; tests not verified executed |
| 4 | Native economy, shop, Auto-Sell Chest, transaction journals, escrow and reconciliation foundations | Source + focused tests committed; transactions remain gated pending runtime proof |
| 5 | Combat, equipment, gathering, boss foundations and eleven professions | Source + focused tests committed; tests not verified executed |
| 6 | Spawn-village editor, onboarding, quests/challenges, achievements, community, moderation, properties and claims | Source + focused tests committed; end-to-end acceptance open |
| 7 | Bestiary, biome discovery, companions, wildlife activity, starter minecart garage and checkpoint racing | Source + focused tests committed; Adventure/Vehicle features default off |
| 8 | Bootstrap/reward-ledger isolation, backup/restore procedure, cross-platform boundaries and private-candidate gates | Source/docs complete; no successful build/JAR/Paper boot recorded |

### Phase 1 audit findings to close in Batch 9

**Closed in the first Batch 9 source slice:** typed validation rules now cover Adventure and Vehicle master/sub-feature switches plus bounded pet, biome, wildlife activity and racing reward settings. Limits were cross-checked against the runtime clamps and aligned (activity interval 10–1,440 minutes, duration 5–60 minutes, target 1–100, activity reward 1–500 XP, race reward 1–250 XP). Focused tests cover malformed values, safe fallbacks and the deliberately disabled defaults. The Admin menu now blocks child toggles while their parent is off, resets child toggles on either parent transition, rolls back all values if saving fails, and shows blocked/disabled status truthfully in player menus. A static dispatch audit also confirms all 44 declared Nether Star menu pages have a corresponding click-dispatch case; this does not replace interactive click testing. These tests are committed but have not been executed in a verified build. A second source slice now rejects configured spawn-village cuboids whose Y range exceeds the loaded world's inclusive minimum/exclusive maximum height, and saved spawn teleports are revalidated against the current configured region before teleporting. Focused pure-rule tests cover world-height boundaries, and a new safety-rule test covers hazardous arrival materials; runtime teleport checks remain pending. The Developer Diagnostics menu also exposes the module registry's runtime states and the separate Adventure/Vehicle gameplay switches.

1. **No verified build or JAR exists.** The latest Gradle workflow run inspected (run 42765727337, commit `5f557d2`) ended before any job steps were reported and produced no artifacts. This is runner/infrastructure evidence, not a Java compile failure and not a successful build. The later HEAD is `5ed16c7`; it contains the Batch 8 documentation/handover commit.
2. **Configuration coverage gap.** The module registry reads `core.modules.<module>.enabled`; Adventure and Vehicle gameplay also require their separate `core.adventure.*` and `core.vehicles.*` switches. The defaults intentionally allow the modules to load while gameplay remains off, but the typed ConfigSchema currently has no explicit rules for the Adventure/Vehicle switches. Add validation, safe defaults and tests before relying on live reload/admin controls.
3. **Two layers of enablement need a clear contract.** Module enabled means the service/menu may load; feature enabled means the actual gameplay action may run. Keep those meanings separate, expose both states in diagnostics, and make Admin controls unable to turn on a feature whose dependencies/readiness gate is false.
4. **Live host compatibility remains unconfirmed.** The repository targets Java 25 and Paper API 26.1.2; confirm the actual MineKeep backend version before installation. The version configured in Gradle is not proof of the running server version.
5. **Spawn-village defaults are deliberately unconfigured.** The region and spawn world are blank. Source-side validation now rejects cuboids outside the loaded world's height and refuses saved spawn teleports outside the current region. The editor must still report “region not configured” until a disposable test world and valid bounds are supplied; test-world/editor/teleport acceptance remains open.
6. **Transaction systems remain gated.** Trade escrow, Forge upgrades, shop delivery and economy recovery require restart/crash/overflow/duplicate tests. Keep Trade and Forge unavailable until their acceptance gates pass.
7. **Cross-platform content is not deployment-ready.** Java/Bedrock pack build utilities exist, but MineKeep proxy-level Geyser/Floodgate pack and mapping delivery is not confirmed. Do not assume backend file access grants proxy access.
8. **Menu and HUD acceptance is outstanding.** Every visible click path, Back/Close action, inventory lock, permission check, scoreboard ownership and Bedrock touch layout needs a real client test.
9. **Build tooling policy.** Gradle is canonical. Maven metadata is retained as legacy compatibility metadata and must not become a second competing build path unless deliberately reconciled. The Gradle wrapper is present in the repository; hosted runner failures with no executed steps are skipped as infrastructure noise, not treated as code results.

No finding above authorises a merge, production change, MineKeep deployment, data migration or retirement of existing plugins. Preserve the staged migration rule: keep existing plugins until PlatinumBridge replacements pass parity and acceptance.

## 3. Phase 2 — Complete ordinary PlatinumSurvival (Batches 9–16)

The priority is a complete, stable ordinary survival experience before expanding The 5 Sleeves. Build shared engines once and connect multiple features to them rather than creating separate quest, reward, market, HUD or encounter systems.

### Batch 9 — Foundation audit closure and first real test candidate
**Status: IN PROGRESS — first configuration-hardening slice committed; test/build evidence still outstanding.**

- Close the Phase 1 configuration/schema gaps, including Adventure/Vehicle feature validation and module-vs-feature readiness reporting.
- Audit the Nether Star menu end-to-end: every visible slot has a working handler or honest unavailable state; consistent Back/Close/pagination; no empty pages, item movement, duplication or permission bypass.
- Complete the first clean build path: Java 25, Paper 26.1.2 baseline, wrapper validation, tests, descriptor/JAR inspection, checksum and retained reports.
- Test a disposable fresh Paper server with PlatinumBridge only; verify enable/disable/restart, commands, diagnostics, player profile save/reload, menu access and safe defaults.
- Confirm actual MineKeep Paper/Java version and proxy facts without changing the live server.
- Deliver a private test JAR only after the build and artifact gates pass; provide a short test checklist and rollback instructions.
- **Exit:** a real, traceable test JAR exists and the basic plugin lifecycle works on a disposable server. This is the first user-test handover, not public release.

### Batch 10 — Unified character progression, skills, professions and HUD
- One authoritative character-stat and derived-attribute model; skill trees, prerequisites, passive perks, active abilities, specialisations, mastery/prestige and safe respec.
- Finish all eleven skill/profession loops with anti-farm rules, balanced rewards, job selection/progression and clear player feedback.
- Complete profile, achievements, titles, collections/bestiary, player statistics and privacy controls.
- Finish the unified HUD/nameplate coordinator: overall player/mob levels, compact rotating sidebar, boss-bar/event arbitration, action-bar notifications and per-player preferences.
- Add leaderboards and daily/weekly/monthly objectives through shared services; all rewards idempotent and profile-backed.
- **Exit:** players can understand their build, progress, unlocks and next goals; all data survives restart and the HUD does not fight external scoreboard owners.

### Batch 11 — Complete economy and player marketplace
- Harden the shared currency/transaction engine, receipts, player transfers, durable mailbox delivery and staff reconciliation.
- Complete player shops/stalls, auction house, listings, search/filter, bids/buy-now, expiry, fees, settlement and recovery.
- Add buy/sell orders and bounded discounts/seasonal pricing only where the balance model supports them.
- Implement guild bank only as one durable atomic two-account transaction with restart recovery; never chain unrelated debit/credit calls.
- Add economy analytics: money creation/destruction, market volume, pricing, suspicious patterns and auditable staff tools.
- Add currency sinks and anti-scam protections; avoid unbounded inflation, item duplication and market manipulation.
- **Exit:** every money/item movement is idempotent, journalled, recoverable and tested across disconnect, full inventory, restart and simultaneous purchases.

### Batch 12 — Survival depth and world-event director
- Expand injuries, medical treatment, food/water contamination, disease, shelter quality, medical stations and survival statistics.
- Build one Event Director for Blood Moon, Acid Rain, zombie hordes, supply drops, blizzards, heatwaves, toxic fog/plague, drought, flood and meteor events.
- Add warnings, phases, opt-in regions, participation tracking, anti-AFK contribution, reward claims, pause/cancel and cleanup.
- For drought/flood/meteor and other terrain-affecting events, use bounded region edits, original-state journals, protection checks, chunk-safe queues, emergency restore and restart recovery; prefer non-destructive simulation when restoration cannot be guaranteed.
- **Exit:** events can be scheduled, previewed, started/stopped and recovered without damaging player builds or overwhelming the server.

### Batch 13 — Combat, mobs, crafting and encounter director
- Complete deterministic mob difficulty composition across world, biome, depth, event, player and party scaling with strict caps.
- Finish mob archetypes, elite templates, custom abilities, pack behaviour, migration/spawn pressure, loot tables and anti-farm/anti-boost logic.
- Build one Encounter Director shared by bosses, mini-bosses, dungeons, arenas, hordes and waves; include readable telegraphs, contribution, cleanup and duplicate-safe rewards.
- Complete combat tags, safe zones, damage ordering, equipment identity, Forge safety gates and balanced Platinum Sword progression.
- Expand gathering, crafting, refining, repair, enchanting and profession interactions; no unapproved melee weapon catalogue.
- **Exit:** combat is predictable, counterable, balanced and resistant to farming/duping; boss/elite mechanics respect entity and tick budgets.

### Batch 14 — Companions, mounts, traversal and vehicles
- Expand pets with storage/recall, loyalty, abilities, cosmetic presentation, ownership, active limits and safe death/restart recovery.
- Add mounts and traversal families: freerunning, climbing, aquatic traversal, gliding, parachutes, hang gliders, grapples/ziplines and weather/thermal flight where supported.
- Expand the current rail minecart into controlled vehicle types only after a shared vehicle ownership, physics, fuel, repair, upgrade, storage and anti-grief contract exists.
- Add garage, vehicle collection, permissions, retrieval, destruction recovery, races, course editor and leaderboards.
- Keep movement and vehicles optional, stamina/equipment/progression linked, and disabled when client/platform support is missing.
- **Exit:** owned companions/vehicles cannot be duplicated, stolen or stranded; movement and physics remain within server performance budgets.

### Batch 15 — Quests, exploration, dungeons and activity content
- One objective/quest engine for kill, gather, craft, deliver, visit, survive, fish, mine, interact and event objectives.
- NPC dialogue, branching quests, story chapters, side quests, repeatable contracts, treasure maps and discovery chains.
- Dungeons, arenas, wave challenges, fishing/mining competitions, archaeology/excavation, structures and exploration rewards.
- One Activity Board connecting quests, challenges, jobs, bounties, events, guild goals and dungeon queues.
- Add party/lobby/instance lifecycle, timeout, disconnect handling, cleanup, rewards and replay safety.
- **Exit:** all activities share the same objective, party, encounter, reward and history services; no bespoke reward loopholes.

### Batch 16 — Social, land, services, administration and integration
- Complete friends, parties, guild ranks/roles, guild progression/challenges, guild bank integration, mailbox and report/moderation workflows.
- Complete claims, trusted builders, homes, warps, furniture, public visits, spawn protection and rollback boundaries.
- Add server utilities such as kits, teleport requests, homes/warps, player help, announcements, voting/reward adapters and service integrations where approved.
- Finish least-privilege admin/moderator/developer controls, audit history, feature readiness, safe config editing, diagnostics and operational dashboards.
- Finish all Nether Star/player/admin UI routes and cross-platform capability fallbacks.
- **Exit:** the ordinary PlatinumSurvival feature set is coherent, documented, permission-safe and ready for a full private beta pass.

## 4. Phase 3 — The 5 Sleeves expansion (Batches 17–20)

The Sleeves experience remains isolated from ordinary PlatinumSurvival. It must not silently alter normal player profiles, economy, worlds, items or balance. It is enabled only on an explicitly selected profile/world/content pack.

### Batch 17 — Profile isolation and content-pack framework
- Separate server profile selection, worlds, player progression, inventories, economy rules, permissions, backups and content enablement.
- Shared account identity may be reused, but game-mode data and progression remain separately namespaced.
- Versioned canonical content definitions and Java/Bedrock asset outputs; compatibility matrix and graceful vanilla fallbacks.
- Staff-only preview, validation, rollback and audit for content packs.
- **Exit:** normal Platinum and Sleeves can run side-by-side without data or feature leakage.

### Batch 18 — Sleeve ownership, modules and combat gameplay
- Complete approved Sleeve ownership/equip progression and the memory-card-like module/ability system.
- Implement the approved scanner and relic-tech progression gates; no ability is granted before its Sleeve/module ownership requirements are met.
- Support the approved combat loop and equipment rules through canonical item identity, cooldowns, ammo/resource accounting and server authority.
- Preserve the approved canon and existing weapon-scope restrictions.
- **Exit:** the Sleeves core loop is playable, save-safe and isolated from ordinary survival.

### Batch 19 — Unique creatures, bosses, environments and vehicles
- Add authored creature definitions, spawn/ecology rules, rarity, collection/ownership and custom presentation through the shared content pipeline.
- Add world encounters, bosses, hazards, relic sites, exploration and event mechanics specific to the Sleeves profile.
- Add approved vehicles/traversal and module interactions using shared vehicle/content services.
- Ensure all custom Java/Bedrock assets have versioned manifests and tested fallbacks.
- **Exit:** the Sleeves world has distinctive content without introducing uncontrolled entities, terrain damage or client incompatibility.

### Batch 20 — Sleeves story, multiplayer and full profile acceptance
- Add story/mission chains, dialogue/cutscenes where technically supported, team objectives, cooperative encounters and competitive activities.
- Complete team/profile progression, rewards, matchmaking/party rules and recovery from disconnects.
- Run a separate Sleeves acceptance matrix covering save isolation, balance, exploits, performance and Java/Bedrock presentation.
- **Exit:** Sleeves can be enabled as a separate tested experience while standard Platinum remains unchanged when the profile is off.

## 5. Phase 4 — Scale, operations and public release (Batches 21–23)

### Batch 21 — Performance, security and exploit resistance
- Profile CPU/tick time, memory, entity counts, scheduled tasks, disk I/O, database/file contention and network-facing workflows.
- Load-test representative survival, events, shops, auctions, bosses, pets, vehicles, claims and Bedrock sessions.
- Set budgets, sampling/scan caps, back-pressure, bounded queues, caching and graceful degradation.
- Security review for permissions, inventory manipulation, packet/input abuse, dupe paths, economy exploits, griefing, command injection and data corruption.
- Measure toward 100–300 concurrent players against actual MineKeep resource limits; document bottlenecks and required hosting changes rather than promising unsupported capacity.
- **Exit:** performance and abuse tests meet agreed measured budgets, or the hosting/feature scope is adjusted before release.

### Batch 22 — Compatibility, operations, backup and migration readiness
- Verify exact Paper/Java and Geyser/Floodgate versions, Java and Bedrock clients, resource-pack delivery, mapping version and supported host capabilities.
- Produce full feature-parity matrix against every installed legacy plugin; keep specialist infrastructure where replacement parity is not proven.
- Complete versioned data migrations, dry-run reports, backup verification, restore rehearsal, rollback, monitoring, alerting and incident runbooks.
- Add stable config upgrade path, admin diagnostics, support bundle, changelog, operator handbook and release signing/checksum process.
- **Exit:** operators can upgrade, diagnose, restore and roll back without losing player/world/economy data.

### Batch 23 — Private beta, staged migration and public launch
- Run a private beta with selected players; collect reproducible bug reports and fix critical/high issues.
- Migrate one feature family at a time only after parity, backup, rollback and owner approval; do not uninstall legacy plugins prematurely.
- Publish versioned releases, documentation, changelogs, known limitations and support/feedback process.
- Plan community launch, onboarding, rules, moderation, events, content cadence and capacity monitoring.
- Obtain explicit Owner approval separately for public release, production installation, data migration and retirement of each legacy plugin.
- **Exit:** public release is approved only after all evidence gates pass and a tested rollback path exists.

## 6. Cross-cutting requirements for every batch

Every batch must include, where relevant:
- One shared service instead of duplicated profiles, economy, inventory, quest, event, reward, content, vehicle or HUD logic.
- Persistent state, schema versioning, bounded storage, backup/recovery and restart/disconnect handling.
- Permissions checked both when opening a screen and when executing the action; least-privilege roles and audit records.
- Config defaults, typed validation, safe reload, independent sub-feature toggles and honest readiness status.
- Nether Star player UI and a separate staff UI; commands are optional shortcuts/staff tools, not the normal player journey.
- Java/Bedrock support declaration, input/UI fallback and resource-pack compatibility notes.
- Tick/entity/chunk/disk budgets, bounded queues, anti-farm and anti-duplication protections.
- Automated tests added with the code, then executed when build infrastructure is available; source work continues when runners fail before executing steps.
- A short batch handover listing implemented, tested, build-verified, runtime-verified, deferred and next dependencies.

## 7. Common gotchas to check continuously

- Module loaded does not mean its gameplay feature is enabled or ready; do not collapse the two states.
- Paper API version, Minecraft protocol, Java runtime, MineKeep backend and Geyser versions must be checked independently.
- Never perform Bukkit world/entity/inventory operations asynchronously unless the API explicitly permits it.
- Never load chunks just to run background scans, events, pets or vehicles; cap work per tick.
- Treat GUI inventories and all client input as untrusted; validate item identity, slot, owner, permission, state and transaction at click time.
- Persist before granting rewards or consuming valuable items; use idempotency keys and recovery journals.
- Never delete transaction history or idempotency keys without a coordinated backup/checkpoint/replay design.
- World edits need ownership/protection checks, original-state journals, bounded queues and emergency restoration.
- Scoreboards, boss bars, action bars and nameplates need ownership/priority arbitration and cleanup on quit/world change/disable.
- Bedrock UI and custom content need actual client testing; Geyser does not automatically translate every Java pack/model or plugin GUI.
- A feature toggle must disable listeners, tasks, recipes, menus and rewards consistently, not merely hide a menu button.
- A successful compile is not runtime proof; a clean boot is not feature proof; a test JAR is not public-release approval.

## 8. Safety and release boundaries

- Work only on `feature/standalone-core` until separately approved.
- Keep `master`, the live MineKeep server, production configuration and player data unchanged.
- Do not remove existing plugins until their PlatinumBridge replacements pass a documented parity matrix and staging acceptance.
- No merge, release, public publication, deployment, data migration or production plugin removal without explicit Owner approval.
- Report source implementation, automated test execution, build verification, runtime verification and feature acceptance separately.
