> **Superseded planning note (2026-11-10):** Use [ROADMAP_REBASELINE_2026-11-10.md](ROADMAP_REBASELINE_2026-11-10.md) for the current remaining phases and batches. The plan below is retained as historical planning context; its older verification statements and 'Batch 16 next' status are no longer current. The current build/test checkpoint is [CHECKPOINT_SNAPSHOT_2026-11-10.md](CHECKPOINT_SNAPSHOT_2026-11-10.md).\n\n# PlatinumBridge — Canonical Phased Build Roadmap

**Status:** Batches 0–13 and 15 source implementation scopes are complete for their documented boundaries. Batch 14 (companions and vehicles) is ON HOLD by Owner decision and deferred to a later feature phase. Batch 16 is next. Build, test, runtime and feature verification remain open.
**Branch:** `feature/standalone-core`
**Planning baseline:** 2026-11-10
**Product target:** one modular PlatinumBridge Paper JAR; Java and Bedrock access; ordinary PlatinumSurvival first; The 5 Sleeves isolated as a separate profile/content pack.
**Scale ambition:** design and measure toward 100–300 concurrent players; this is a capacity target, not a guarantee for the current MineKeep plan or hardware.

This document is the canonical phase/batch map. The master feature-gap register remains the full feature inventory. A feature is not complete because it has a class, menu icon or config key: each slice must include persistence, permissions, recovery, player/staff UI, limits, documentation and acceptance evidence.

## 1. Overall plan

| Phase | Batches | Focus | Status |
|---|---:|---|---|
| Phase 1 — Foundation | 0–8 (9 batches) | Standalone core, shared services, initial survival/RPG/economy/gameplay, spawn/community/adventure foundations, startup hardening | Source scope complete; build/runtime/feature verification open |
| Phase 2 — PlatinumSurvival completion | 9–16 (8 batches) | Make the ordinary survival server a complete, coherent and testable experience | Source scopes complete through Batch 13 and 15; Batch 14 deferred/on hold; Batch 16 next; verification gates remain open |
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

### Phase 1 audit findings — Batch 9 source closure

Batch 9 has closed the source-side configuration, readiness, spawn-safety and menu-audit findings. The details and evidence boundary are recorded in [Batch 9 Completion](BATCH_9_COMPLETION.md).

1. **Build and JAR remain unverified.** The latest inspected Gradle workflow attempt (run 42767991967) failed before any job steps were available and produced no artifact. This is runner infrastructure failure, not a compiler result. Continue source work independently; do not claim a clean build or issue an unverified JAR.
2. **Adventure/Vehicle configuration coverage is closed in source.** Typed validation, bounded values, safe disabled defaults, parent/child policy and focused tests are committed. Tests remain unexecuted.
3. **Module and feature readiness are now distinct in diagnostics.** Module lifecycle state and Adventure/Vehicle gameplay switches are shown separately; Admin controls cannot enable child switches while their parent is off.
4. **Live host compatibility remains unconfirmed.** The repository targets Java 25 and Paper API 26.1.2; confirm the actual MineKeep backend/proxy version before installation.
5. **Spawn-village source safety is closed for this audit slice.** Cuboids are checked against world height; saved arrival points are revalidated against the current region and hazardous blocks. The region remains deliberately unconfigured until a disposable test world is supplied; runtime editor/teleport acceptance remains open.
6. **Transaction systems remain gated.** Trade escrow, Forge upgrades, shop delivery and economy recovery require restart/crash/overflow/duplicate tests. Keep Trade and Forge unavailable until their acceptance gates pass.
7. **Cross-platform content is not deployment-ready.** Java/Bedrock pack build utilities exist, but MineKeep proxy-level Geyser/Floodgate pack and mapping delivery is not confirmed.
8. **Menu source audit is complete; interactive acceptance is not.** All 44 declared pages have central click-dispatch cases. Diagnostics permissions/null handling and Adventure status-card feedback were hardened. Every visible path, Back/Close action, inventory lock, permission revocation and Bedrock touch layout still needs real client testing.
9. **Build tooling policy.** Gradle is canonical. Maven metadata remains legacy compatibility metadata. Hosted runner failures with no executed steps are skipped as infrastructure noise, not treated as code results.

No finding above authorises a merge, production change, MineKeep deployment, data migration or retirement of existing plugins. Preserve the staged migration rule: keep existing plugins until PlatinumBridge replacements pass parity and acceptance.

## 3. Phase 2 — Complete ordinary PlatinumSurvival (Batches 9–16)

The priority is a complete, stable ordinary survival experience before expanding The 5 Sleeves. Build shared engines once and connect multiple features to them rather than creating separate quest, reward, market, HUD or encounter systems.

### Batch 9 — Foundation audit closure and first real test candidate
**Status: SOURCE COMPLETE — all scoped source audits and hardening are committed; test/build/runtime candidate gate remains open. See [Batch 9 Completion](BATCH_9_COMPLETION.md).**

- **Source delivered:** Adventure/Vehicle typed validation and parent/child toggle policy; separate module/feature readiness diagnostics; spawn-village world-height, saved-destination and hazardous-block checks; focused regression tests; 44-page static click-dispatch audit; diagnostics permission/null hardening; clear Adventure status-card click feedback.
- **Build gate still open:** Java 25, Paper 26.1.2 baseline, wrapper validation, full tests, descriptor/JAR inspection, checksum and retained reports.
- **Runtime gate still open:** disposable fresh Paper server with PlatinumBridge only; enable/disable/restart, commands, diagnostics, player profile save/reload, menu access and safe defaults.
- Confirm actual MineKeep Paper/Java version and proxy facts without changing the live server.
- Deliver a private test JAR only after the build and artifact gates pass; provide a short test checklist and rollback instructions.
- **Source exit:** achieved. **Test-candidate exit:** still requires a real, traceable JAR and basic lifecycle acceptance on a disposable server. This is the first user-test handover, not public release.

### Batch 10 — Unified character progression, skills, professions and HUD
**Status: SOURCE COMPLETE — build, test, interactive and runtime verification remain open. See [Batch 10 Completion](BATCH_10_COMPLETION.md) and [Batch 10 Progress](BATCH_10_PROGRESS.md).**
- Profile-backed character build tree, prerequisites, points, three specialisations, derived attributes, confirmed respec and idempotent prestige; Nether Star UI and save-failure rollback.
- Active profession/job selection, matching-action XP bonus, confirmed reset, profile-backed cooldown timestamps and linked skill/profession rollback. Static source audit covers all 11 skills and all 11 professions.
- Achievements, titles, cosmetic collection and profile statistics are connected to the player journey. Live-session leaderboards rank overall XP, achievement points, combined skill levels and profession levels; players can opt out through a persisted privacy setting. Current standings include loaded profiles only.
- Quest and daily/weekly/monthly challenge claims use one atomic profile reward helper for claim marker, Platinum XP/level and staged achievement unlocks; duplicate claims are rejected and failed saves roll back for retry.
- Unified HUD source includes rotating Player/Survival sidebar, conservative scoreboard coexistence/cleanup, owner-scoped boss bars, priority-arbitrated action bars and a per-player nearest-hostile Mob Tracker Bar preference. Persisted mob rank/level nameplates restore on startup. Bukkit custom entity names remain world-visible.
- Static Nether Star audit: 48/48 declared pages have central dispatch cases. Focused tests cover leaderboard privacy/ranking, reward idempotency/rollback/overflow and profile persistence of cooldown/privacy settings.
- **Verification remains open:** focused tests have not been verified as executed; latest Maven and Gradle runs failed before steps/logs were available and produced no artifact. Interactive Java/Bedrock menu/HUD acceptance, clean build/JAR/checksum and disposable Paper lifecycle/restart acceptance are still required.
- **Exit:** source implementation delivered; do not treat this as a verified test candidate or release.

### Batch 11 — Complete economy and player marketplace
- Harden the shared currency/transaction engine, receipts, player transfers, durable mailbox delivery and staff reconciliation.
- Complete player shops/stalls, auction house, listings, search/filter, bids/buy-now, expiry, fees, settlement and recovery.
- Add buy/sell orders and bounded discounts/seasonal pricing only where the balance model supports them.
- Implement guild bank only as one durable atomic two-account transaction with restart recovery; never chain unrelated debit/credit calls.
- Add economy analytics: money creation/destruction, market volume, pricing, suspicious patterns and auditable staff tools.
- Add currency sinks and anti-scam protections; avoid unbounded inflation, item duplication and market manipulation.
- **Exit:** every money/item movement is idempotent, journalled, recoverable and tested across disconnect, full inventory, restart and simultaneous purchases.

### Batch 11 — Complete economy and player marketplace
**Status: SOURCE COMPLETE — build, test execution, JAR, Paper runtime and Java/Bedrock acceptance remain open. See [Batch 11 Completion](BATCH_11_COMPLETION.md).**

- Native economy now supports checksummed atomic multi-account transfers, optional fee-account credits or atomic fee destruction, idempotent transaction IDs and restart reconciliation across every affected account.
- Player receipts/history are exposed from the immutable journal. Staff economy analytics report deposits, withdrawals, transfers, transfer volume and fees destroyed; advisory risk signals continue through audit.
- Added /platinum pay, guild-bank deposits/withdrawals through one atomic transfer, owner/officer withdrawal checks and a zero-balance requirement before final guild disband.
- Player marketplace source includes durable item listings, search/category filters, buy-now, buyer offers, seller accept/decline, expiry, fee destruction, sale receipts, mailbox delivery, recovery and capacity limits.
- Nether Star marketplace browse/confirm UI and /platinum market player workflows are connected. Staff /platinum market analytics|reconcile provides read-only sales/pricing summaries and pending-settlement recovery.
- Item removal and mailbox delivery save player data before the corresponding ledger transition; marketplace ledger mutations are rollback-safe, forced to disk, atomically replaced, backed up and size-bounded.
- Focused test source covers journal transfers/fee burns/history, analytics, listing settlement, buyer offers, cancellation returns, duplicate/simultaneous reservations, backup recovery and mailbox idempotency. Tests are committed but have not been verified as executed.
- **Deliberate boundaries:** physical in-world stalls and a separate reserved-funds global buy-order book are deferred; fixed-price listings and buyer offers provide the first sell/bid workflow. Seasonal/supply-demand price modifiers are deferred until safe market data exists. General item trading remains separately disabled pending its own escrow acceptance.
- **Verification remains open:** latest Gradle/Maven workflow attempts failed before job steps/logs were exposed and produced no artifact. No clean build, JAR/checksum, disposable Paper boot, full-inventory/disconnect/restart runtime drill, Java/Bedrock acceptance or MineKeep compatibility is claimed.

### Batch 12 — Survival depth and world-event director
**Status: SOURCE COMPLETE — build/test/runtime acceptance not verified. See [Batch 12 Progress](BATCH_12_PROGRESS.md) and [Batch 12 Completion](BATCH_12_COMPLETION.md).**

- **Event Director:** ten declared event kinds, bounded/non-overlapping regions, preview/schedule/start/pause/resume/cancel, phase lifecycle, capped anti-AFK contributions, one-time rewards, validated state restore and atomic backed-up YAML persistence. Staff commands and Nether Star master toggle; player nearby/status/claim commands.
- **Five source adapters:** Zombie Horde (loaded-chunk-only capped waves, tagged mobs, in-region kill contribution and cleanup); Blizzard (regional cooling/campfire counterplay); Heatwave (temperature/thirst pressure and water objective); Toxic Fog (intensity-scaled infection, roof mitigation and milk countermeasure); Supply Drop (bounded tagged items, region-restricted pickup, expiry and restart duplicate protection).
- **Event HUD:** regional owner-scoped boss bar shows type, phase, remaining active time and contribution.
- **Survival depth:** profile-backed survival history; shelter scoring for roof, enclosure, insulation, heat and nearby water with player feedback; biome-based natural water risk tagging, safe-water identification and campfire boiling; food illness/infection progression and Activated Charcoal; owner-bound Medical Stations with five-second cancellable treatment and save-before-consume supply handling.
- **Safety boundary:** Event Director and new event types remain off by default. Drought, Flood and Meteor Shower remain unavailable until reversible world-change journalling, protection/claim checks, loaded-chunk queues, strict per-tick budgets and emergency/restart restoration exist. No terrain-changing event adapter is enabled.
- **Verification remains open:** focused test sources are committed but unexecuted; latest Gradle/Maven runs failed before job steps were exposed. No clean build, JAR/checksum, Paper boot, Java/Bedrock acceptance or MineKeep compatibility is claimed.
- **Exit:** source scope delivered; acceptance and release verification remain separate gates.


### Batch 13 — Combat, mobs, crafting and encounter director
**Status: SOURCE COMPLETE — build, test execution, JAR, Paper runtime and Java/Bedrock acceptance remain open. See [Batch 13 Progress](BATCH_13_PROGRESS.md) and [Batch 13 Completion](BATCH_13_COMPLETION.md).**
- Complete deterministic mob difficulty composition across world, biome, depth, event, player and party scaling with strict caps.
- Finish mob archetypes, elite templates, custom abilities, pack behaviour, migration/spawn pressure, loot tables and anti-farm/anti-boost logic.
- Build one Encounter Director shared by bosses, mini-bosses, dungeons, arenas, hordes and waves; include readable telegraphs, contribution, cleanup and duplicate-safe rewards.
- Complete combat tags, safe zones, damage ordering, equipment identity, Forge safety gates and balanced Platinum Sword progression.
- Expand gathering, crafting, refining, repair, enchanting and profession interactions; no unapproved melee weapon catalogue.
- **Exit:** combat is predictable, counterable, balanced and resistant to farming/duping; boss/elite mechanics respect entity and tick budgets.

### Batch 14 — Companions, mounts, traversal and vehicles
**Status: ON HOLD — deferred to a later feature phase by Owner decision (2026-11-10). Do not begin implementation until the Owner explicitly brings this scope back into the active roadmap.**
- Expand pets with storage/recall, loyalty, abilities, cosmetic presentation, ownership, active limits and safe death/restart recovery.
- Add mounts and traversal families: freerunning, climbing, aquatic traversal, gliding, parachutes, hang gliders, grapples/ziplines and weather/thermal flight where supported.
- Expand the current rail minecart into controlled vehicle types only after a shared vehicle ownership, physics, fuel, repair, upgrade, storage and anti-grief contract exists.
- Add garage, vehicle collection, permissions, retrieval, destruction recovery, races, course editor and leaderboards.
- Keep movement and vehicles optional, stamina/equipment/progression linked, and disabled when client/platform support is missing.
- **Exit:** owned companions/vehicles cannot be duplicated, stolen or stranded; movement and physics remain within server performance budgets.

### Batch 15 — Quests, exploration, dungeons and activity content
**Status: SOURCE COMPLETE — initial shared activity engine and wave-challenge scope delivered. Verification remains open. See [BATCH_15_PROGRESS.md](BATCH_15_PROGRESS.md) and [BATCH_15_COMPLETION.md](BATCH_15_COMPLETION.md).**
- Shared profile-backed objective handling now covers kill, gather, craft, mailbox delivery, biome visit, sleeping, fishing, mining, villager interaction, archaeology, buried treasure, event participation and dungeon completion.
- The Activity Board exposes 13 quests, 10 rotating personal contracts, active profession/job status, event and guild-goal linkage, and Crypt/Arena entry points.
- Added a branching dialogue graph and starter Village Guide conversation; a prerequisite chain links biome exploration → archaeology → buried treasure → dungeon completion.
- Added bounded three-wave Forgotten Crypt and Arena Trial sessions using nearby online party members, the shared Encounter Director and idempotent profile rewards. Run lifecycle includes timeout, death/disconnect handling, cleanup and restart interruption.
- Dungeon/Arena switches default off. Wave sessions use safe already-loaded terrain only; no custom room generation, separate copied world, block edits or chunk generation. Competition progress is personal rotating contracts, not a ranked tournament. Full authored story chapters and custom map items remain future content expansion.
- Focused tests are committed but unexecuted. No clean build, JAR, Paper boot or Java/Bedrock acceptance is claimed.
- **Exit:** source scope achieved for this initial activity engine. Full runtime and gameplay acceptance remain open.

### Batch 16 — Social, land, services, administration and integration
**Status: IN PROGRESS — first social, property and service integration slice committed; see [BATCH_16_PROGRESS.md](BATCH_16_PROGRESS.md).**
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
