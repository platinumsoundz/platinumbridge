> **Current execution and handover — 2026-11-15:** Use [Platinum Core V1 Snapshot](docs/PLATINUM_CORE_V1_SNAPSHOT_2026-11-15.md) and [Overnight Source-Build Roadmap](docs/OVERNIGHT_BUILD_ROADMAP_2026-11-14.md) as the immediate execution authorities. Reliability changes are merged into `feature/standalone-core` at `807329afc82a640aad16f29045f2f2d519f61917`; GitHub Actions build/test and index workflows failed, so verification remains **UNVERIFIED**. Continue on this one branch only; do not create working branches. Owner discovery behaviour is unchanged. Next work: tombstone service/recovery tests, economy provider integration tests and safe journal maintenance design, then module dependency/persistence/test gaps. Source-only overnight work is allowed under the existing plan; build/JAR verification and all live-server/deployment/release operations remain separately gated. Historical roadmap tables below are retained as dated evidence and are not current status.

> **Current Owner-approved execution plan — 2026-11-14:** Use [Overnight Source-Build Roadmap](docs/OVERNIGHT_BUILD_ROADMAP_2026-11-14.md) as the immediate phase/batch execution authority. It supersedes older historical batch sequencing below where priorities conflict. Continue source/docs/tests in long uninterrupted sessions without routine mini-reports. The immediate next feature is Emergency Respawn and Permanent Tombstones; then review/integrate the existing survival-RPG, progression, objective/reward and player-journey source. Consolidated JAR/build verification is deferred until the Owner asks to reopen it. Minigame and dungeon expansion remain on hold; preserve their existing source. Player Vitality remains disabled until later verification. No merge, release, deployment or live-server change is authorised by this roadmap.

> **Authoritative working status — 2026-11-13:** Active development remains on `feature/standalone-core`; do not create additional working branches. `master` is retained as the legacy/reference line and is not the development target. The branch/source cleanup audit and CORE-05 through CORE-12 source/documentation pass are now closed. The pass completed the cross-store persistence/recovery matrix, permission/capability cross-reference, configuration transaction hardening, UI accessibility/localization foundation, setup preview/approval review, optional onboarding/profile transfer, API/content contract and release compatibility evidence. This is not release certification: no tests/builds/CI/JAR/Paper runtime/Java/Bedrock acceptance or server operation was performed. Release remains NOT READY. The next stage requires separate owner authorization for verification; continue to preserve the current source-only restrictions. Historical roadmap status below is retained for traceability and must not override this current status.

> **V2-01B source programme resumed — 2026-11-13:** The Owner has authorised continuing source/documentation batches from V2-01 through V2-27 without routine pauses. V2-01B source-level family-row reconciliation is COMPLETE for all 30 feature-register rows. The active branch now has 35 registered modules, 35 explicit module defaults (32 enabled, 3 disabled), 35 expected-default test rows and 47 declared permission nodes. The excluded 5 Sleeves menu/command routes have been removed while prototype source/data is preserved; the Population module default is explicit; Equipment Mastery test coverage is restored; and optional Profession money rewards now guard the Economy service. See [V2-01B Feature Reconciliation](docs/PLATINUMBRIDGE_V2_01B_FEATURE_RECONCILIATION_2026-11-13.md), [Source Package Evidence Index](docs/PLATINUMBRIDGE_V2_01B_SOURCE_PACKAGE_EVIDENCE_2026-11-13.md), [Feature Crosswalk](docs/PLATINUMBRIDGE_V2_01B_FEATURE_CROSSWALK_2026-11-13.md) and [Module Dependency Recheck](docs/PLATINUMBRIDGE_V2_01B_MODULE_DEPENDENCY_RECHECK_2026-11-13.md). **Next batch: V2-02C2 — server-profile preset model and read-only preview.** The broader V2-01 action-level/resource/runtime/Java-Bedrock audit remains open. Source-only restrictions remain: no builds, tests, CI, JAR, Paper runtime, client acceptance, server changes, deployments, merges or releases.

> **V1/V2 closeout update — 2026-11-13:** The active tracked B1–B41 source sequence is complete (41/41), including the separately tracked V2-08 B21–B41 setup work; V1 is the initial Platinum Survival product generation, not the name of the entire batch range. CORE-05 through CORE-12 are now source/documentation complete on `feature/standalone-core`. The active branch is not `master`; `master` is preserved as a legacy/reference branch. This remains a source closeout, not release certification. See [V1 Core and Expansion Readiness Track](docs/V1_CORE_AND_EXPANSION_READINESS_TRACK_2026-11-13.md), [V1 Closeout and V2 Handover](docs/V1_CLOSEOUT_AND_V2_HANDOVER_2026-11-13.md) and [Release Readiness](docs/RELEASE_READINESS.md) for current evidence and gates. Earlier 2026-11-12 status tables below are historical snapshots.

> **V2 is now the approved future-scope roadmap:** [Universal Platform Plan](docs/PLATINUMBRIDGE_V2_UNIVERSAL_PLATFORM_PLAN.md) · [Feature Register](docs/PLATINUMBRIDGE_V2_FEATURE_REGISTER.md) · [Phases and Batches](docs/PLATINUMBRIDGE_V2_PHASES_AND_BATCHES.md) · [Minecraft Loop Reuse Register](docs/PLATINUMBRIDGE_V2_MINECRAFT_LOOP_REGISTER.md) · [V2 Checkpoint](docs/PLATINUMBRIDGE_V2_CHECKPOINT_2026-11-12.md). · [Archive Review and V2 Disposition](docs/PLATINUMBRIDGE_V2_ARCHIVE_REVIEW_2026-11-13.md). The historical batch ledger and source-status tables below are retained as evidence for the existing implementation; V2 defines the forward product scope and does not rewrite historical batch numbers.

> **Current roadmap:** [Roadmap Rebaseline — 2026-11-10](docs/ROADMAP_REBASELINE_2026-11-10.md). This supersedes the earlier remaining-batch sequence in the historical phased roadmap. [Current Checkpoint](docs/CHECKPOINT_SNAPSHOT_2026-11-10.md).

# PlatinumBridge Master Roadmap

**Historical working branch at the time of this snapshot:** `master`  
**Last status review:** 2026-11-12  
**Overall status:** Batches 0–13 and 15–16 are source-complete for their documented boundaries. Batch 14 has been reopened for its supported companion/mount/starter-vehicle source slice; Batch 18/19 source audits and fixes are in progress. Batch 17 build/JAR/Paper verification is paused by the Owner. The successful clean build/test at `457b0f4` is historical baseline evidence only; the current branch head is unverified. Release not ready.  
**Source of truth for release gates:** [Release Readiness](docs/RELEASE_READINESS.md).  
**Latest handover:** [Current Checkpoint](docs/CHECKPOINT_SNAPSHOT_2026-11-10.md) · [Roadmap Rebaseline](docs/ROADMAP_REBASELINE_2026-11-10.md).

## Product goal

Deliver one standalone, universal Paper gameplay plugin JAR with internally modular systems, shared services and independently configurable features. Support multiple server styles through profiles rather than separate codebases. The V2 Universal Platform Plan is the approved long-term feature catalogue; the V2 Phases and Batches document defines future delivery order. Keep implemented features available once verified and hide or disable incomplete systems cleanly. The status tables below describe the existing source baseline, not the full V2 target.

This roadmap tracks actual code and evidence, not just design documents. A class, menu icon, config switch or successful compile alone does not make a feature complete.

## Historical source inventory (reviewed 2026-11-12; not the current work status)

| Area | Current state | Next proof required |
|---|---|---|
| Standalone plugin/bootstrap | Native modules registered; missing TradeModule construction corrected | Successful build, clean Paper boot, enable/disable smoke test |
| Player profiles | UUID-keyed profiles; schema 6 exact counters, generic owned-content IDs and unique instances; backup recovery; backup-aware delete/existence; save failures enter diagnostics | Build/test execution, full migration matrix and restart verification |
| Skills/progression | Native 11-skill catalogue plus 11 profile-backed professions; active-job selection/XP bonus; profile-backed character-build tree, specialisations, derived stats, confirmed respec/prestige; persisted cooldowns; atomic quest/challenge XP claims; privacy-aware live-session leaderboards | Build/test execution, interactive menu/HUD acceptance, offline leaderboard scaling and restart/runtime verification |
| Nether Star menu | Central menu; profession progress page; Admin & Developer combat/equipment/profession controls; profile/skills/progression | Runtime click-path, role visibility, Java/Bedrock and inventory-safety verification |
| Economy/marketplace | Native journalled balances/transfers, player receipt history, pay command, guild bank, player listings/offers, marketplace fee burn, persistent mailbox, Nether Star browse/confirm and staff analytics/reconciliation | Build/test execution, full-inventory/disconnect/restart and simultaneous purchase runtime drills; physical stalls and reserved-funds global buy-order book remain deferred |
| Survival | Thirst, stamina, temperature, injuries, medical treatment, Blood Moon and Acid Rain; elapsed-time scaling; independent mechanic toggles; diagnostics isolation; Admin GUI controls | Build/test execution, live balance, save/restart and Java/Bedrock acceptance |
| Combat/items | Platinum Sword Fighting mastery; PvP tags, configurable safe zones, elemental affinities, optional armour set bonus, boss phases/telegraphs/contribution/loot foundations | Damage ordering, safe-zone coordinates, tag reconnect/logout, boss and Java/Bedrock acceptance |
| Forge/equipment | Upgrade registry and transaction foundation; vanilla anvil/smithing progression hooks; optional armour set modifier disabled | Crash-safe transactions, repair/upgrade permissions, balance and disabled-state GUI |
| Player trading | Persistent escrow source implemented; module disabled by default pending verification | Build/test execution, restart recovery, two-player delivery and overflow acceptance |
| 5 Sleeves | Prototype/foundation only; disabled by default | Preserve isolation; no player-facing release until separately approved |
| Build/runtime | Clean Gradle build, full tests and JAR task passed at `457b0f4`; Paper boot not yet verified | Inspect/checksum JAR and complete disposable Paper lifecycle acceptance |
| Public release | Not ready | All release gates below |

## Batch completion ledger

- [x] **Batch 0 — Repository navigation and hygiene** (source/docs complete).
- [x] **Batch 1 — Diagnostics, lifecycle isolation and configuration safety** (source implementation complete).
- [x] **Batch 2 — Player journey, persistence and shared content-instance contracts** (source implementation complete).
- [x] **Batch 3 — Survival, RPG and environment systems** (source implementation complete).
- [x] **Batch 4 — Economy, shops, trading and durable transactions** (source implementation complete).
- [x] **Batch 5 — Combat, equipment, crafting, gathering and professions** (source implementation complete).
- [x] **Batch 6 — Player journey, spawn village, quests, community and property** (source implementation complete; verification pending; see [Batch 6 Completion](docs/BATCH_6_COMPLETION.md)).
- [x] **Batch 7 — World/adventure first vertical slice** (bestiary, biome discovery, tameable companions, wildlife activities, starter minecart garage and checkpoint racing; verification pending; see [Batch 7 World & Adventure](docs/BATCH_7_WORLD_ADVENTURE.md)).
- [x] **Batch 8 — Startup isolation and private-candidate preparation** (source/docs complete; build/runtime verification pending; see [Batch 8 Completion](docs/BATCH_8_COMPLETION.md)).
- [x] **Batch 9 — Configuration, readiness, spawn safety and menu audit closure** (source implementation complete; build/runtime/feature verification pending; see [Batch 9 Completion](docs/BATCH_9_COMPLETION.md)).
- [x] **Batch 10 — Unified progression, skills, professions and HUD** (source implementation complete; build/test/runtime verification pending; see [Batch 10 Completion](docs/BATCH_10_COMPLETION.md)).
- [x] **Batch 11 — Economy and player marketplace** (source implementation complete; build/test/runtime verification pending; see [Batch 11 Completion](docs/BATCH_11_COMPLETION.md)).

Batch 3 closes the survival source tranche: elapsed-time simulation math, bounded typed survival configuration, independent thirst/stamina/temperature/injury/food-illness/world-event switches, live Nether Star Admin controls, survival HUD/menu status, persistent-before-consume medical treatment, configurable bleeding and recovery, event cleanup and per-player/world diagnostics isolation. Nine focused tests were added/extended but have not been executed in a verified build. This is source completion, not runtime verification.

Batch 4 adds durable economy/shop/trade foundations and read-only reconciliation. Batch 5 adds combat tags/safe zones, elemental affinities, optional armour bonuses, boss phases/target-acquisition warnings/contribution/bonus loot, bounded optional vein mining/tree felling, and eleven profile-backed professions with Nether Star player/admin pages. Four focused Batch 5 test classes (ten test cases) are committed but unexecuted. Batch 5 source completion is not runtime verification.

**Historical work package at the time of this snapshot:** Batch 14 companion/mount/starter-vehicle source scope was complete; Batches 18 and 19 were then listed as remaining. This has since been superseded by the CORE-05 through CORE-12 closeout recorded at the top of this document and in the V1 Core and Expansion Readiness Track. Build/JAR/Paper verification remains paused.

## Current phased build plan — 2026-11-12

The 24-batch [Phased Build Roadmap](docs/PHASED_BUILD_ROADMAP.md) is historical and superseded. The current planning authority is the 28-batch [Roadmap Rebaseline](docs/ROADMAP_REBASELINE_2026-11-10.md).

- **Phase 1 — Stabilise and accept PlatinumSurvival:** Batches 17–19. Batch 17 is the build/JAR/disposable-Paper gate (currently paused); Batch 18 covers player/staff journeys; Batch 19 covers persistence, economy and legacy coexistence. Source-only work on Batches 14, 18 and 19 is being completed before verification is reopened.
- **Phase 2 — Cross-platform and migration readiness:** Batches 20–21. Java/Bedrock acceptance and legacy parity/adapters.
- **Historical Phase 3 — The 5 Sleeves:** superseded by the V2 Owner decision. The 5 Sleeves is on hold and excluded from the universal V2 roadmap; preserve existing prototype code without expanding it here.
- **Phase 4 — Scale, operations and release:** Batches 26–28. Capacity, security/operations/recovery, staged migration and release decision.

Do not treat Batch 17 as a feature-development batch. Do not start Batch 22 or a new gameplay feature batch until Batches 14 and 18/19 source work is closed or dispositioned, then Batches 17–21 are accepted. Build/runtime work remains paused until the Owner explicitly reopens it. The [Master Feature-Gap Register](docs/MASTER_FEATURE_GAP_REGISTER.md) and [Gameplay Feature Checklist Audit](docs/GAMEPLAY_FEATURE_CHECKLIST_AUDIT_2026-11-12.md) remain the feature inventory.

### Phase 1 audit follow-up

The initial review found no verified JAR or successful build. Batch 9 has closed its source-side configuration, readiness, spawn-safety and menu-audit findings. Hosted runner attempts failed before any job steps/logs were available and produced no artifacts; this is runner setup failure, not a code compile result. The remaining build/JAR and disposable-server evidence is a release gate, not a reason to block further source development. See the audit findings and common gotchas in [docs/PHASED_BUILD_ROADMAP.md](docs/PHASED_BUILD_ROADMAP.md).

## Project rules

- One deployable Paper plugin JAR; no embedded third-party gameplay plugin JARs.
- Feature modules use shared contracts and services; no isolated duplicate economies/profiles/menus.
- Nether Star is the main player control centre; commands are shortcuts or staff tools.
- Preserve and improve the existing menu designs rather than replacing them arbitrarily.
- Unfinished features must be disabled or clearly marked Coming soon; never pretend a stub works.
- Historical equipment-scope note superseded by V2: the universal roadmap includes configurable equipment and weapon systems; 5 Sleeves-specific equipment/story mechanics remain excluded.
- The 5 Sleeves is on hold and excluded from V2; preserve any existing prototype safely without expanding it.
- Continue on `feature/standalone-core`; do not create additional branches. `master` remains the legacy/reference line. No merge, release, deploy, live server change, data migration or plugin removal without explicit approval.
- Report implemented, tested, verified, blocked and planned separately. Never invent a percentage.

## Progress reporting

Use these labels:
- **Implemented:** source code exists.
- **Build verified:** clean CI build and tests pass.
- **Runtime verified:** clean Paper boot and lifecycle checks pass.
- **Feature verified:** acceptance tests for the actual player workflow pass.
- **Release ready:** all applicable gates above pass and the Owner approves.

Do not combine these labels into a misleading single completion percentage.

## Latest readiness pass — 2026-11-09

- [x] Nether Star destinations now display unavailable/Coming Soon states based on module readiness for Shop, Skills, Profile, Progression, Survival, Sleeves, Forge, Trading and developer test equipment.
- [x] Sleeve prototype grants are guarded while the Sleeve module is disabled.
- [x] Platinum Sword developer grants are guarded by both item and combat module readiness.
- [x] Explicit module enable defaults are now declared in `core.modules`; Sleeves and Trading default off.
- [x] First test archive naming/version aligned to `PlatinumBridge-0.1.0-test.jar` without changing the plugin data-folder identity.
- [x] Stale Forge mod boilerplate removed from Gradle properties.
- [x] CI workflow now avoids cancelling in-progress builds and verifies the packaged JAR descriptor/main class plus SHA-256 checksum.
- [x] Separate-server test checklist added: [docs/PRIVATE_TEST_SERVER_CHECKLIST.md](docs/PRIVATE_TEST_SERVER_CHECKLIST.md).

**Release evidence remains outstanding:** no successful clean build, packaged JAR or clean Paper boot is recorded. This does not pause source-development batches; see [Release Readiness](docs/RELEASE_READINESS.md).


## First-test hardening additions — 2026-11-09

- [x] Dependency-aware module startup gates and unit tests.
- [x] Corrected explicit config key for the movement-abilities module.
- [x] Fixed Auto-Sell Chest listener annotation and registered its break protection.
- [x] Added Auto-Sell Chest protection against explosions, fire and pistons.
- [ ] Verify the above on a real Paper 26.1.2 runtime.
- [ ] Obtain a successful Gradle compile/test/package and verified JAR artifact as separate release evidence.


## Documentation-led parity work — 2026-11-09

- Review upstream plugin documentation before designing equivalents; see [Third-Party Documentation Review](docs/THIRD_PARTY_DOCUMENTATION_REVIEW.md).
- Survival stamina action costs now include sprinting, jumping and weapon swings in source. Jump/swing costs and cooldowns are configurable; automated tests cover the shared arithmetic helper. Runtime behaviour remains unverified.
- Continue source implementation through the dependency-ordered backlog. Schedule a dedicated compile/test/fix and Paper acceptance session before issuing a test JAR.


## 2026-11-09 — Unified RPG systems foundation

- Added a native HUD module with a Platinum-owned sidebar and player overall-level nameplate teams. It skips players already assigned an external scoreboard and restores the main scoreboard on shutdown only if its own board is still active.
- Added per-player sidebar and player-nameplate toggles through the Nether Star menu. Preferences persist in player persistent data.
- Added persistent mob rank/level metadata foundation, gated behind `core.mobs.enabled` (off by default). This does not yet scale attributes or add special AI.
- Added independent configuration switches for freerunning, mountaineering, traversal, aquatic movement, flight/Elytra, gliders, weather interactions, mob ranks, movement profiles and scaling sources. Unimplemented mechanics default off.
- Added movement, mountaineering and aerial traversal specification.
- Source is uncompiled and untested; no successful build or JAR is claimed.


## RPG systems build-out — 2026-11-09

- Added HudModule: native sidebar with level, XP, balance, Agility, thirst and stamina; player overall-level teams; per-player persistent display preferences.
- Added Nether Star HUD settings page and admin RPG Systems Controls page. Admins can toggle movement families, flight, mob profiles/AI, mob nameplates and boss-bar arbitration config gates without chat commands.
- Added MobProfileModule: persistent baseline common rank and configurable mob level for hostile monsters, plus optional spawn-time level nameplates. Existing custom mob names are preserved.
- Added explicit config families for freerunning, mountaineering, advanced traversal, aquatic movement, flight/Elytra, gliders, weather, mob ranks, AI and scaling.
- The menu labels these as config gates: enabling a gate does not activate mechanics that are not yet implemented.
- All changes remain source-only and untested. Latest Gradle workflow failed before producing an artifact; no JAR is available.

## 2026-11-09 — movement, aerial and mob implementation tranche

- [x] Register first-phase freerunning ability handlers with stamina, cooldown and Agility gates (source only; unverified).
- [x] Add player-facing Nether Star Movement & Freerunning progression page (source only; unverified).
- [x] Add optional Elytra stamina upkeep without replacing vanilla glide physics (source only; unverified).
- [x] Add persistent mob level/rank metadata, optional distance/depth level scaling, one-time rank stat scaling and a capped ground-hunter pursuit burst (source only; unverified).
- [x] Add paginated admin controls for movement, flight, mob difficulty/ranks, AI archetypes, weather and scaling-source gates (source only; unverified).
- [x] Add owner-scoped boss-bar priority arbitration, expiry and restoration foundation (source only; unverified).
- [ ] Build and test all new modules on a clean Paper test server.
- [ ] Wire boss/event producers to owner-scoped boss-bar requests; finish event HUD and full player/mob nameplate coordination. Player/Survival rotating sidebar panels are now implemented in source.
- [x] Add source-only ground-hunter pursuit, agile-skirmisher dodge and spider climbing-assist behaviours behind independent disabled-by-default switches.
- [ ] Implement remaining mountaineering, traversal, aquatic, flight equipment/weather and mob special-AI mechanics.

These checkboxes mean source implementation only. They do not mean compile, runtime or gameplay verification.


## 2026-11-09 — mob movement archetype expansion

- [x] Extend the central budgeted mob scheduler with a separate agile-skirmisher dodge for skeletons and strays.
- [x] Add a spider/cave-spider climbing assist that only operates while vanilla climbing is already active and the target is above.
- [x] Give each archetype independent config values and persistent cooldowns; retain shared per-player and global scan/update caps.
- [ ] Compile, test and tune all three behaviours on a disposable Paper server. These are source implementations only; all mob movement switches remain disabled by default.


## 2026-11-09 — health display and behaviour recognition

- [x] Add player current/max HP to the Platinum sidebar and vanilla heart indicators below player names on Platinum-owned scoreboards.
- [x] Add current/max mob HP to Platinum-owned mob nameplates with a bounded 10-tick refresh.
- [x] Add nearby action-bar cues when ground-hunter, agile-skirmisher or climbing movement bursts actually trigger.
- [x] Add player HUD preference and separate admin toggles for player health, mob health and mob ability notifications.
- [ ] Compile and verify display slots, nameplate ownership, health refresh, action-bar priority and config/menu toggles on a clean Paper test server.

Source implementation only; no compile or runtime verification is claimed.


## 2026-11-09 — aerial and aquatic mob AI

- [x] Add Phantom/Vex aerial pursuit bursts with bounded 3D velocity and independent cooldown/range/force.
- [x] Add Drowned/Guardian/Elder Guardian underwater surges requiring both hunter and target to be submerged.
- [x] Reuse shared scheduler budgets and nearby action-bar feedback; keep both archetypes disabled by default.
- [ ] Compile and tune flight/water movement, targeting and action-bar readability on a clean Paper test server.

Source-only implementation; no successful compile or gameplay verification is claimed.


## 2026-11-09 — crawler AI and wall-running

- [x] Add bounded Crawler scamper behaviour for Silverfish, Endermites and Cave Spiders with independent settings and cooldown.
- [x] Implement first wall-running mechanic: sprint + airborne + adjacent wall + along-wall facing; capped movement and periodic stamina upkeep.
- [x] Add wall-running transition indicator and Nether Star admin toggle; default remains off.
- [ ] Test wall-run edge cases (corners, wall ends, ceilings, low stamina, lag and collision) and crawler movement on a disposable Paper server.
- [ ] Ceiling traversal remains a reserved switch only; no ceiling-walking mechanic is claimed.

Source-only implementation; compile and runtime verification remain outstanding.


## 2026-11-09 — expanded traversal, mob AI and event HUD

- [x] Crawler scamper bursts for Silverfish and Endermites, with independent range/force/cooldown.
- [x] First wall-running mechanic with sprint/airborne/wall-facing conditions, stamina upkeep, configurable speed and status indicator.
- [x] Expose wall-running in the Nether Star admin Flight & Mob Behaviours page.
- [x] Connect Blood Moon and Acid Rain to owner-scoped boss bars with distinct colours, progress countdowns and automatic clearing when events end.
- [ ] Test wall-running physics and event boss-bar arbitration on a clean Paper test server.
- [ ] Implement ceiling traversal, wall vaulting, ledge grabs, corner transitions and full event reward/phase systems.

All items above are source-only. No successful compile or runtime verification is claimed.


## Master feature-gap expansion — 2026-11-09

The long-term scope has been expanded following a Paper/Bedrock plugin benchmark. The detailed feature-by-feature register, current status classifications, acceptance expectations, dependencies and safety rules live in [Master Feature-Gap Register](docs/MASTER_FEATURE_GAP_REGISTER.md).

The roadmap now explicitly includes the following eventual system families:

- Core foundations: module health, profile migrations/recovery, complete Nether Star/admin centres, unified UI, Bedrock Forms adapter, platform capability registry, content-pack pipeline, localization and diagnostics.
- Character RPG: complete 11-skill progression, branching skill trees, attributes, passive perks, active abilities, specialisations, prestige/mastery, achievements, titles, collections, leaderboards and daily/weekly challenges.
- Economy: durable transaction ledger, full shop workflows, receipts, transfers, auction house, player shops, buy/sell orders, mailbox, safe trading, discounts, optional supply/demand rules, currency sinks, bounties and analytics.
- Survival/world: Zombie Hordes, Supply Drops, Blood Moon/Acid Rain phases and rewards, blizzards, heatwaves, toxic fog/plague, drought, floods, meteor showers, mob migration, shelter quality, medical stations, contamination/disease, survival history and a staff Event Director.
- Combat/encounters: elite templates, mini/world bosses, phases and telegraphs, mob families, loot tables, combat tagging, safe zones, kill records, deterministic difficulty scaling, anti-farm rules and a shared Encounter Director.
- Activities/exploration: shared objective engine, NPC dialogue, story/side quests, contracts, discoveries, treasure maps, dungeons, arenas, fishing/mining competitions, archaeology and a unified Activity Board.
- Multiplayer: friends, parties, shared XP/objectives, party chat, guilds, guild storage/achievements, reputation, duels, towns, alliances and optional wars.
- Equipment/gathering: Forge completion, armour specialisation, repair/durability, enchantment progression, gathering tools, bounded vein mining/tree felling, fishing/farming progression, refinement, crafting stations and rare materials. Existing custom melee scope remains unchanged.
- Companions: tameable pets, loyalty/levels, passive and active abilities, mounts, stables, cosmetics and Nether Star controls.
- World ownership: claims, trusted roles, container/door protection, land sale/rental, towns and anti-grief audit. Specialist rollback/region tooling remains external unless separately justified.
- Utilities/admin: homes, warps, teleport requests, kits, messaging/ignore, notifications, staff reports, item recovery, economy investigation, moderation workflows, performance dashboard, validated config editor and action audit.

### Environmental water events — explicit design requirement

Drought and Flood are now named roadmap features. Minecraft water is block-based, so these must be staged, region-scoped simulations rather than a global water-height change. The design must protect player-placed and protected blocks, record original states, use strict per-tick edit budgets, avoid loading chunks, warn players, and support pause/cancel/restart recovery. Restoration may only revert blocks that still match the event's last-applied state. If safe reversible edits cannot be guaranteed, use non-destructive visual/gameplay simulation instead. Both events remain planned and disabled until tested.

### Dependency-led build order

Stabilise shared persistence, item identity, transaction recovery, module readiness, UI and platform services first; then complete current economy/menu foundations; build the shared objective and progression engines; build the encounter/event framework; add survival/environmental events; then quests, jobs, exploration, dungeons, social systems, claims, commerce expansion, pets/mounts and advanced gathering. Detailed dependencies and acceptance rules are in the feature-gap register.

This expansion records intended future scope, not completed implementation. Existing source-only work remains unverified; no build, runtime test, JAR, merge, release or deployment is implied.


## First server test preparation — Samsung Galaxy S23+ (2026-11-09)

**Immediate target:** a private, test-only Paper build that can be installed on a disposable server and joined from the S23+ Bedrock client through MineKeep's supported Geyser/Floodgate route.

1. Confirm the actual MineKeep backend software/build and Java runtime against the repository's current Paper API `26.1.2.build.74` / Java 25 declaration.
2. Produce a successful clean test/build, packaged JAR and checksum as release evidence.
3. Validate plugin startup, default configuration, Nether Star navigation, profile persistence, economy, survival, HUD and mob systems on a disposable Paper server.
4. Confirm S23+ Bedrock connection, touch interactions, shared gameplay and reconnect persistence.
5. Verify Bedrock resource-pack delivery and custom mappings only after the host's proxy-level route is confirmed.
6. Evaluate Purpur as an additional compatibility target only after the Paper test suite passes.

Paper is the first target because it matches the active source/build direction and keeps the first compatibility matrix narrow. Purpur remains a possible later Paper-derived option; it is not required to enable Bedrock cross-play. No live MineKeep server software switch, plugin install, pack change or deployment is included in this roadmap step.

The detailed mobile test sequence is [docs/S23_BEDROCK_TEST_PLAN.md](docs/S23_BEDROCK_TEST_PLAN.md). Release gates remain documented in [docs/RELEASE_READINESS.md](docs/RELEASE_READINESS.md).


## Reconfigured master delivery plan — 2026-11-10

This section refines and supersedes the earlier broad Batch 4–8 labels. The feature-gap register remains the detailed catalogue; the batches below are the dependency-ordered implementation plan. These are planned scopes, not claims of implementation.

### Batch 4 — Economy, shops, marketplace and durable transactions
- Durable transaction journal, canonical IDs, idempotency, recovery and reconciliation.
- Harden native wallet, buy/sell, inventory delivery, rollback and receipts.
- Auto-Sell Chest ownership, stock, overflow, hopper and reclaim lifecycle.
- Spawner purchase/placement/ownership and anti-farm rules.
- Restart-safe two-player trade escrow; keep public trading disabled until verified.
- Lay foundations for player shops, auction house, mailbox/durable delivery, bank and player transfers.
- Economy monitoring: currency creation/destruction, suspicious transfers, price anomalies and audit tools.
- All routine workflows in Nether Star GUIs.

### Batch 5 — Combat, equipment, crafting, gathering and professions
- Complete the combat state/rules foundation, safe zones, combat tags and logout policy.
- Weapon mastery for approved equipment only; do not expand the melee catalogue without approval.
- Armour roles/set bonuses, durability/repair, enchantment progression and upgrade identity.
- Boss phases, attack telegraphs, elite templates, loot tables and encounter contribution.
- Gathering specialisations, safe vein mining/tree felling, refinement and specialist crafting stations.
- Profession framework and initial professions (blacksmith, engineer, chef, alchemist, hunter, farmer, miner, fisher, merchant, explorer).
- Status effects, elemental resistance/weakness and combat feedback.
- Anti-farm, anti-boost, anti-dupe and balance controls.

### Batch 6 — Player journey, spawn village, quests, community and property
- First-join onboarding, tutorial journey, player handbook, discoverability and guided starter tasks.
- **Native configurable spawn village/central hub:** exact spawn location, protected hub boundary, staged block placement from a first-party blueprint, fountain/plaza, welcome building, market street, blacksmith, adventurers' guild, notice board, stable/garage placeholder and navigation points.
- Admin preview/confirm/build/repair controls; bounded blocks-per-tick, region checks, backup/restore and no overwrite of player builds. No WorldEdit dependency; optional protection adapters only.
- Shared objective/quest engine, NPC dialogue, main/side quests, contracts, daily/weekly/monthly challenges and achievements.
- Parties, friends, guilds, ranks, guild progression, guild bank/storage, shared quests and events.
- Homes, plots, furniture, storage, visitor/build permissions and guild properties.
- Player reputation, mail/social tools, reports and moderation workflow foundations.
- Titles, cosmetics, collections, bestiary, leaderboards and achievement rewards.

### Batch 7 — World, creatures, pets, vehicles and activities
- Shared entity/content lifecycle and original collectible creature species, variants, capture/taming, ownership, storage, stats, training, moves, abilities, evolution and breeding.
- Creature habitats, migration, rarity, ecology, bestiary, competitions and tactical battles.
- Pets/companions and mount lifecycle, recall, limits, loyalty and recovery.
- Land vehicles first, then water/air craft: ownership, spawning, garages, fuel/battery, durability, repair, upgrades, passengers, storage, customisation and racing/time trials.
- Dungeons, instanced adventures, arenas, world bosses, invasions, dynamic world events, treasure maps, archaeology and exploration discoveries.
- Seasonal/world ecology features and bounded world-generation/structure content.
- Player-created events and tournaments, spectating and reward safety.

### Batch 8 — Cross-platform polish, operations and private release candidate
- Java/Bedrock capability matrix, Bedrock forms, resource-pack delivery/mappings, touch-friendly layouts and accessibility/localisation.
- Full menu/HUD/command audit; onboarding and feature availability truthfulness.
- Admin/Developer Centre completion, role matrix, reports, moderation, rollback and economy/security inspection.
- Performance budgets, lag/entity/chunk monitoring, backup/restore and disaster-recovery rehearsal.
- Migration/compatibility, staging, upgrade/rollback, operator documentation, checksums and private candidate evidence.
- Java and Bedrock acceptance tests; no MineKeep deployment without separate Owner approval.

### Cross-batch quality requirements
Every feature remains modular and independently configurable, permission-gated, auditable, bounded for performance, safe across restart and exposed through the shared GUI where player-facing. Test failure/retry/disconnect/restart paths. Unfinished features stay disabled or clearly Coming Soon. Native world editing must be region-scoped, previewable, reversible and protective of player builds. These batches do not change the release gate or authorize production changes.

**Spawn village editor acceptance requirement:** Batch 6 must include a Developer Centre Edit Mode toggle, explicit Save Changes, unsaved-change indication, bounded edit region, versioned blueprint snapshots, backups, undo/redo, preview, discard and restore controls. Saving a blueprint must be separate from rebuilding the world. Rebuild/restore requires preview, confirmation, protection validation, per-tick limits and rollback. Only authorised developers receive the dedicated capability; moderator status alone grants no structure-edit permission.


## Batch 4 implementation status — 2026-11-10

**Status: IN PROGRESS — first source slice committed.** The native economy now has a checksummed append-only write-ahead journal. Complete records are forced before success is returned; startup reconciles missing snapshot entries only when the recorded before-balance matches; conflicting records fail closed; and an interrupted final line is discarded without silently skipping complete records. Six focused tests were added but have not been executed in a verified build.

Remaining Batch 4 exit work includes snapshot backup/recovery and reconciliation tooling, crash-safe shop item delivery/compensation, Auto-Sell Chest ownership/stock/overflow/reclaim, spawner ownership/placement/anti-farm, and restart-safe player trade escrow. Public trading must remain disabled until escrow and restart recovery are implemented and verified. Automatic journal compaction is prohibited until a safe retention/idempotency horizon is designed.


### Batch 4 implementation note — Auto-Sell Chest recovery
Auto-Sell Chest payout now uses a stable idempotency key based on chest location, persisted sale sequence and eligible inventory contents. It credits the wallet before clearing stock, treats an already-committed duplicate as a successful retry, and retains stock on uncommitted failure. This closes the obvious duplicate-credit/lost-stock window for a repeated unchanged chest snapshot; Paper world-save/crash acceptance is still required before runtime verification.


### Batch 4 implementation note — shop purchase delivery
Shop purchases now write a durable PREPARED order before debit, reconcile PREPARED orders against the native economy journal, persist PAID state before delivery, and attach a temporary PDC order receipt to the delivered item. On player join, pending paid orders are delivered or receipt-reconciled; an inventory-full order remains pending rather than losing the purchase. The ledger uses atomic YAML replacement and strict state transitions. Paper crash/restart acceptance remains outstanding.


### Batch 4 checkpoint — current status
The native economy write-ahead journal, Auto-Sell Chest idempotent payout retry, and recoverable shop purchase delivery are now implemented in source. The purchase ledger stores the item snapshot and order state, reconciles an interrupted charge against the native economy journal, and uses an item receipt to prevent duplicate delivery. The Auto-Sell Chest pays before clearing and reuses the same transaction identity for an unchanged retry.

**Batch 4 is not complete yet.** Marketplace sale crash recovery, spawner destruction/anti-farm protections, and durable two-player escrow remain required. Public player trading stays disabled until escrow recovery is implemented. Tests are added but not run; no build/runtime verification is claimed.


### Batch 4 latest implementation update
The shop purchase recovery listener is wired into module lifecycle; pending paid deliveries are visually distinguished in the Nether Star Marketplace. Delivery receipts are retained until the order ledger confirms DELIVERED. Native Platinum spawners are protected from entity/block explosions, fire and piston movement, with fail-closed owner checks.

**Still outstanding:** durable two-player escrow (trade remains disabled and unreachable through the Nether Star menu), economy snapshot backup/reconciliation, safe journal and shop-ledger retention/compaction, and Paper crash/restart acceptance. Batch 4 remains in progress.


### Batch 4 implementation note — marketplace sale recovery
Marketplace sales now persist a PREPARED sale intent with original item snapshots and source slots before tagging inventory stacks and crediting the wallet. A stable transaction ID and temporary PDC receipts allow join/Marketplace recovery to distinguish committed sales from interrupted uncommitted intents and avoid removing sold quantities twice. Partial-stack reconciliation retains markers until the sale reaches a durable COMPLETE state. Per-owner pending indexes keep recovery focused on outstanding orders/sales rather than scanning all historical records. This remains source-level logic until Paper crash/restart acceptance is performed.


### Batch 4 implementation note — economy snapshot recovery
Native economy snapshots now rotate a verified primary file into `balances.yml.bak`, validate account UUIDs and balance values, preserve corrupt snapshots separately, and restore from backup without overwriting the last known-good copy. If both copies are invalid, startup fails closed. The append-only journal enforces its 64 MiB bound before accepting another record. Automatic compaction remains disabled until a safe checkpoint/idempotency retention design is proven.


### Batch 4 implementation note — persistent two-player trade escrow
Player trades now have a durable escrow ledger. Offers and original item snapshots are written before source inventory mutation; OPEN sessions are cancelled on restart and items return to their owners; COMMITTED sessions persist recipient mappings before delivery. Item-level escrow/delivery receipts and join-time/periodic recovery prevent an interrupted handoff from being silently lost or duplicated. Returned offers are excluded from later commits. Ledger writes roll back in-memory mutations on failure.

The TradeModule remains disabled by default until automated tests and Paper crash/restart acceptance are complete. No live server enablement is authorised by this source work.


### Trade activation gate
The TradeModule requires both `core.modules.trade.enabled: true` and `core.trade.escrow-verified: true`. Both default to false. The second setting must remain false until private staging tests prove restart cancellation, committed delivery, full-inventory retry, disconnect handling and no duplication. This is a source safety gate, not production enablement.


### Batch 4 latest safety checkpoint
Trade escrow ledger mutations now restore their prior in-memory state if persistence fails; transfer commits exclude offers already returned; source and delivery receipts are reconciled on owner/recipient login. The TradeModule requires both `core.modules.trade.enabled` and `core.trade.escrow-verified`, each defaulting to false.

Remaining source/release work: economy reconciliation and suspicious-transaction monitoring, safe retention/compaction for the append-only journal and YAML order/sale/trade ledgers, plus automated failure injection and Paper restart/overflow/dupe acceptance. No build or runtime success is claimed.


### Batch 4 — anomaly monitoring checkpoint
A configurable advisory monitor now records large transactions and rapid account transaction bursts to the audit log for staff review. It never blocks a committed transaction or automatically punishes an account. Trade cancellation now keeps escrow locked until the return state is durably saved and retries failed writes a bounded number of times.

Open work remains: admin reconciliation views/tools, backup-coordinated journal and ledger retention/compaction, and full failure-injection plus Paper restart/dupe/overflow acceptance. The journal currently enforces a 64 MiB hard limit and stops safely rather than silently deleting transaction history.


### Latest Batch 4 checkpoint
The economy risk-monitor thresholds and trade escrow verification gate are now covered by typed config validation and focused unit tests. A trade ledger write-failure test covers in-memory rollback. These tests remain unexecuted; source-level inspection is not a substitute for build/runtime verification.

### Batch 4 source implementation checkpoint — 2026-11-10

Batch 4's source implementation is now complete for the planned native economy, marketplace, Auto-Sell Chest, spawner and durable trade foundations. The read-only staff report is available through `/platinum economy reconcile` (requires `admin.config`); it reports native journal counts and deposit/withdrawal totals and audits the view. Shop order persistence now rolls back in-memory state when a durable write fails. Economy anomaly monitoring and trade cancellation retry/rollback protections are included.

**Retention policy:** no automatic compaction or deletion of journal/ledger history. The 64 MiB economy journal limit fails closed. This preserves replay/idempotency evidence until a coordinated checkpoint and backup-restore protocol can be proven safe; operators must back up and perform controlled maintenance before the limit is reached.

**Status distinction:** Batch 4 source implementation is complete; build/test/runtime acceptance remains pending. Tests are committed but unexecuted. Private Paper staging still needs crash/restart, overflow, disconnect, recovery and duplication acceptance. Trade remains disabled by default and must not be enabled until those checks pass. No JAR or live MineKeep deployment is claimed or authorised.


## Batch 5 implementation checkpoint — 2026-11-10

**Status: source implementation complete; build and runtime verification pending.**

The Batch 5 combat/equipment/crafting/gathering/profession tranche is now connected to the active branch: PvP combat tags and configurable safe-zone cuboids; neutral-by-default elemental damage affinities; optional full armour-set mitigation; Platinum Sword Fighting mastery; persistent boss phase transitions, target warnings, contribution XP and configurable bonus loot; native boss-rank recognition; bounded optional vein mining/tree felling; and eleven profile-backed professions surfaced from the Nether Star Skills page.

Professions receive configurable XP from relevant block gathering, mature crops, fishing, hostile kills, crafting, furnace extraction/refining, anvil repair, smithing, potion use, exploration and completed Marketplace transactions. Cooldowns and bounded reward amounts limit simple farming. The existing Forge remains the upgrade station; vanilla anvil/grindstone repair remains available. No new melee weapon catalogue is introduced.

**Deliberate safe defaults:** safe-zone coordinates are empty until configured; vein mining, tree felling and armour bonuses are disabled; boss-rank spawning is disabled; boss loot tables are empty; elemental multipliers are neutral. Combat logout defaults to retaining the remaining tag until expiry, with an optional clear-on-logout setting; no death/item-loss penalty is applied.

Focused tests have been added but not executed. There is no verified clean Gradle build, Paper staging acceptance, Java/Bedrock runtime proof or JAR. Batch 5 source implementation is not a release-readiness claim. Production and MineKeep remain untouched.


### Batch 6 continuation checkpoint — 2026-11-10

Batch 6 source work is in progress. The branch now includes the developer-only spawn editor and versioned blueprints; bounded region editing with save/undo/redo/discard/preview/confirmed air-only apply; backup and previous-version recovery; automatic unsaved-edit rollback on session end; safe configurable spawn routing; starter village layout and service NPCs; first-join handbook onboarding; three starter quests; daily/weekly/monthly UTC challenges; achievement milestones; friends, parties, guild owner/officer ranks and shared XP; collective daily/weekly guild challenges; private mail and reports; least-privilege moderator permissions and sanctions; and chunk claims, trusted builders, homes, furniture and opt-in public visits (default off).

Additional safety work validates blueprint world/footprint before apply, checks loaded chunks before block access, respects claim/build protection, prevents claims from overlapping any part of the spawn footprint, and rejects unsafe home/spawn teleport destinations. Guild-shared property access is revoked when the owner leaves the linked guild.

Pure unit tests have been added for guild XP thresholds, challenge period boundaries and moderator permission separation; they are committed but unexecuted.

The moderator workflow now includes a `platinum.moderator` parent role with opt-in warn/mute/kick/tempban/report child permissions, reason-recorded actions, persistent mutes, Paper profile time-limited bans, staff activity history, and a Nether Star report/history view. Moderator sanctions cannot target operators, administrators or developers; administrator capability is the explicit override. Moderators can select a target and sanction from the Nether Star GUI, then enter the reason privately in chat; `/platinum moderate` remains a staff shortcut.

**Batch 6 is not complete yet.** Remaining source scope includes guild bank, title unlocks/selections and cosmetic achievement rewards, and GUI/property end-to-end acceptance. Guild bank is held until the economy supports an atomic two-account transfer; separate withdraw/deposit calls are not safe enough for a crash-resilient bank. Build, runtime and feature verification remain separate. No JAR, release, merge or live MineKeep change is authorised.


## Batch 6 completion — 2026-11-10

Batch 6 source implementation is complete for its scoped player journey, configurable spawn village/editor, quests/challenges/achievements, friends/parties/guilds, mailbox/reports/moderation and property systems. Achievement title unlocks and selection are now profile-backed and exposed through the Nether Star Title Collection. Achievement cosmetic entitlements are persisted as canonical owned-content IDs.

Two deliberate deferrals preserve transaction and presentation safety:
- **Guild bank:** move to the economy transaction extension. Do not chain a withdraw and deposit; a guild bank requires one durable atomic two-account transfer with replay/recovery tests.
- **Cosmetic visuals/equipping:** move to the presentation/resource-pack batch. Current achievement rewards grant persistent collection ownership only.

The property, community, spawn editor and title GUI workflows still require disposable Paper staging acceptance. The focused Batch 6 tests are committed but not executed in a verified build. No clean build, JAR, runtime verification, merge, release or MineKeep change is claimed. See [Batch 6 Completion](docs/BATCH_6_COMPLETION.md).

**Historical checkpoint:** Batch 10 — unified progression, skills/professions and HUD — was the next package at this earlier review point and is now source-complete. The current next package is Batch 12, as shown above.


## Batch 7 source completion — 2026-11-10

Batch 7's first playable world/adventure vertical slice is implemented on `feature/standalone-core`. It adds profile-backed hostile-creature bestiary discoveries, biome exploration, registered vanilla tameable companions with owner checks, a profile-backed cap across chunk unloads and shears-based roster release, rotating Wildlife Survey activities, a profile-owned rail-bound starter minecart garage, and start/checkpoint/finish racing with persistent results and save-before-reward handling.

The Nether Star now exposes Adventure & Bestiary and Garage access. Admin & Developer → RPG Systems → Weather & Scaling Sources → Adventure & Vehicles exposes the master and individual feature switches. All new Batch 7 features default OFF pending staging acceptance.

**Scope boundary:** this is not the full future creature/ecology/vehicle vision. Custom mob models and spawn tables, pet storage/recall/loyalty/abilities, habitat migration/seasons, invasions/meteor events, free-driving cars/boats/aircraft and their physics/fuel/upgrades, course editor and race leaderboards remain planned in the [Master Feature Gap Register](docs/MASTER_FEATURE_GAP_REGISTER.md). The current vehicle is a rail-bound minecart.

**Focused test added:** `RaceCourseRulesTest` has three checkpoint-order cases. It is committed but not executed in a verified build. No clean Gradle build, full test suite, Paper boot, Java/Bedrock acceptance or JAR is claimed. No merge, release, production config change, MineKeep edit or deployment was performed.

**Batch 9 source scope complete:** Adventure/Vehicle typed validation and parent-child toggle safety; module/feature readiness diagnostics; spawn-village world-height, saved-arrival and hazardous-material checks; diagnostics permission/null hardening; 44-page static click-dispatch audit; read-only Adventure status-card click feedback. See [Batch 9 Completion](docs/BATCH_9_COMPLETION.md). Tests remain unexecuted; no verified build, JAR, disposable Paper boot or Java/Bedrock acceptance is claimed.

**Historical checkpoint:** Batch 10 was next at this earlier review point and is now source-complete. The current next package is Batch 12; see [Canonical Phased Build Roadmap](docs/PHASED_BUILD_ROADMAP.md).


## Batch 8 completion — 2026-11-10

Batch 8's source hardening and private-candidate preparation scope is complete. Legacy mechanics registration and reward-ledger construction now fail independently under diagnostics, so those failures do not suppress the unrelated native module startup path. Module wiring, feature defaults, menu/permission boundaries, persistence/recovery notes, Java/Bedrock pack tooling and the artifact workflow were reviewed and documented.

The private candidate remains **NOT VERIFIED / NOT READY TO INSTALL**. Required evidence is still a successful clean Gradle test/build/package, verified JAR and SHA-256, disposable Paper lifecycle and gameplay acceptance, Java/Bedrock device acceptance, and a proven test-server backup/restore. Automated whole-server backup orchestration is not part of the current plugin source; follow the documented operator procedure on a disposable test instance.

See [Batch 8 Completion](docs/BATCH_8_COMPLETION.md) and [Release Readiness](docs/RELEASE_READINESS.md). No merge, release, MineKeep production change or deployment was made.
