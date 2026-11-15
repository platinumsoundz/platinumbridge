> **V2-16 P3-06 source checkpoint — 2026-11-14:** Durable participant return points now use bounded atomic YAML persistence, strict validation and verified-backup repair. Records are written before instance entry and retained until successful return; restart recovery uses the original loaded world or safe non-managed spawn. CUSTOM creature spawning is now scoped to the encounter service call. P3-01–P3-06 source slices are authored; third-party/claim/command isolation, owner-reviewed orphan recovery and disposable Paper acceptance remain open. Tests/build/runtime remain unverified. See [P3-06](PLATINUMBRIDGE_V2_16_P3_06_DURABLE_INSTANCE_RETURN_POINTS_2026-11-14.md).
> **V2-16 P3-05 checkpoint — 2026-11-14:** Added first-party world protections for block edits, buckets, explosions, fire, entity block changes and non-CUSTOM creature spawns, complementing participant-only teleport and encounter checks. Third-party plugins/admin commands are not comprehensively isolated; Paper acceptance remains open. See [P3-05](PLATINUMBRIDGE_V2_16_P3_05_MANAGED_INSTANCE_WORLD_PROTECTIONS_2026-11-14.md).
> **V2-16 P3-04 checkpoint — 2026-11-14:** Existing lobby and direct-party dungeon starts now route through the opt-in instance provider, with durable lease transitions, checked party teleports, rollback, return-location handling, death-respawn routing and participant-only teleport boundaries. Missing templates fail closed; defaults remain disabled. In-memory return maps, broader third-party isolation and disposable Paper acceptance remain open. Build/tests/runtime not verified. See [P3-04](PLATINUMBRIDGE_V2_16_P3_04_DUNGEON_RUN_INSTANCE_ROUTING_2026-11-14.md).
> **V2-16 P3-02 checkpoint — 2026-11-14:** Added durable lease storage and a state machine. All persisted leases become ORPHANED after restart, including RELEASING, and continue consuming capacity. A safe absent-world/folder reconciliation method is included; existing folders remain blocked for owner review. No Paper world provider/template copy/teleport/isolation is implemented yet. Tests authored, not run. See [P3-02](PLATINUMBRIDGE_V2_16_P3_02_DURABLE_INSTANCE_LEASE_REGISTRY_2026-11-14.md).

> **V2-16 P3-01 checkpoint — 2026-11-14:** Added an adapter-neutral lease policy for approved templates, bounded capacity/lifetime, managed world names and safe release gates. It is policy-only; no persistent registry or world executor exists. Focused tests authored but not run. See [P3-01](PLATINUMBRIDGE_V2_16_P3_01_BOUNDED_INSTANCE_LEASE_POLICY_2026-11-14.md).
> **V2-16 P7-02 checkpoint — 2026-11-14:** Added weekly Dungeon Delver (two rewarded cooperative dungeon completions) using the existing `complete_dungeon` objective and Activity Board slot. See [P7-02](PLATINUMBRIDGE_V2_16_P7_02_WEEKLY_DUNGEON_CHALLENGE_2026-11-14.md).
> **V2-16 CI note — 2026-11-14:** Recent branch CI runs fail immediately; Maven logs unavailable and cause unknown. Build/test status remains unverified.

> **V2-16 P7-02 checkpoint — 2026-11-14:** Added a weekly Dungeon Delver challenge (two rewarded cooperative dungeon completions) using the existing `complete_dungeon` quest objective and a new Activity Board slot. No instance isolation or new reward authority. Source only; verification pending. See [P7-02](PLATINUMBRIDGE_V2_16_P7_02_WEEKLY_DUNGEON_CHALLENGE_2026-11-14.md).

> **V2-16 progress snapshot — 2026-11-14:** P1/P2 lobby access and matchmaking, P4 objectives/boss/checkpoints, P5-02 durable interruption, P5-03 revival, P5-04 reconnect grace, P6-01 weekly activity challenges and P7-01 marked-race challenge are source-authored. P3 dedicated instances, durable progress continuation, broader activity types, player-created challenge governance and full build/Paper acceptance remain open. Tests/build/runtime are not verified. See [V2-16 Progress Snapshot](PLATINUMBRIDGE_V2_16_PROGRESS_SNAPSHOT_2026-11-14.md).

> **V2-18 P3 checkpoint — 2026-11-14:** Added read-only Marketplace SETTLING evidence to `/platinum recovery marketplace`, with exact payment receipt status and an audit record. No listing or payment mutation is exposed; mailbox delivery still needs separate proof. Verification pending. See [P3](PLATINUMBRIDGE_V2_18_P3_MARKETPLACE_RECOVERY_INSPECTION_2026-11-14.md).

> **V2-26 P2 checkpoint — 2026-11-14:** Added bounded, fail-isolated, namespaced data-only content-pack loading into the canonical registry before freeze. No script execution, Java class loading, signatures, dependency resolution or hot reload. Focused tests authored, not run. See [P2](PLATINUMBRIDGE_V2_26_P2_NAMESPACED_CONTENT_PACKS_2026-11-14.md).

> **V2-23 P8 checkpoint — 2026-11-14:** Export preflight now blocks active property claims and active event/encounter state, preventing a world-folder-only export from omitting external PlatinumBridge records. Focused tests authored, not run. No world executor or verified backup provider. See [P8](PLATINUMBRIDGE_V2_23_P8_EXPORT_STATE_SAFETY_2026-11-14.md).

> **V2-24 P4 checkpoint — 2026-11-14:** Added read-only network readiness to `/platinum platform` diagnostics: server ID, proxy route, durable state transport and global transaction authority. The current provider remains standalone/local-only; no actual cross-server adapter is enabled. Verification pending. See [P4](PLATINUMBRIDGE_V2_24_P4_NETWORK_READINESS_DIAGNOSTICS_2026-11-14.md).

> **V2-17 P6 checkpoint — 2026-11-14:** Added Endgame Champion boss contract and weekly Boss Hunter challenge from the committed boss-defeat event, using per-player/per-entity deduplication and the existing quest reward path. Offline replay and broader non-boss structure journeys remain open; verification pending. See [P6](PLATINUMBRIDGE_V2_17_P6_BOSS_CONTRACTS_AND_WEEKLY_HUNT_2026-11-14.md).

> **V2-19 P16 checkpoint — 2026-11-14:** Monthly town/nation tax and upkeep now persist PREPARED treasury-ledger intents before transfers and final status afterward. Duplicate transaction IDs require exact receipt proof before COMMITTED; ambiguous outcomes remain REVIEW_REQUIRED. Treasury History includes TAX and UPKEEP. No refunds or automatic journal clearing. Source only; verification pending. See `PLATINUMBRIDGE_V2_19_P16_MONTHLY_TREASURY_LEDGER_2026-11-14.md`.
> **V2-23 P7 checkpoint — 2026-11-14:** Hardened the Paper read-only world snapshot: active Event Director events and Encounter Director records now block lifecycle previews; unknown world scope fails closed. Managed world path resolution now preserves case-sensitive directory names. No executor, backup integration or transaction index exists, so destructive operations remain blocked. Tests authored, not run. See [P7](PLATINUMBRIDGE_V2_23_P7_COMPLETE_RUNTIME_SAFETY_SNAPSHOT_2026-11-14.md).
> **V2-21 P3 checkpoint — 2026-11-14:** Added private paginated block/unblock history, bounded to 1,000 events per account. See [P3](PLATINUMBRIDGE_V2_21_P3_PRIVATE_BLOCK_HISTORY_2026-11-14.md).
> **V2-19 P15 checkpoint — 2026-11-14:** Town/nation treasury operations now persist PREPARED intent before transfer and durable status afterward, with bounded member-visible history and exact receipt evidence in the Community Hub. Ambiguous outcomes stay reviewable; no automatic replay/refund. Verification pending. See [P15 — Durable Treasury History](PLATINUMBRIDGE_V2_19_P15_DURABLE_TREASURY_HISTORY_2026-11-14.md).

> **V2-03H checkpoint — 2026-11-14:** The read-only recovery queue now checks and displays exact Forge debit/refund and Guild Bank transfer receipts, distinguishing unsupported providers and failed lookups. No retry/refund or journal mutation is exposed; staff must still inspect inventory/profile state. Verification remains pending. See [V2-03H](PLATINUMBRIDGE_V2_03H_READ_ONLY_ECONOMY_RECEIPT_EVIDENCE_2026-11-14.md).

> **V2-19 P14 checkpoint — 2026-11-14:** Continuous siege presence is now enforced by binding a siege to one attacker and cancelling it on chunk exit, world change or disconnect. Restart invalidates unfinished sieges. Focused rules tests are authored but unrun. See [P14 — Continuous Siege Presence](PLATINUMBRIDGE_V2_19_P14_CONTINUOUS_SIEGE_PRESENCE_2026-11-14.md).

> **V2-19 final integration checkpoint — 2026-11-14:** P8–P12 source slices and Community Hub wiring are committed. Guild progression, shared guild item storage, faction membership/territory, town/nation governance, diplomacy and monthly settlement tax/upkeep reuse existing role, property and economy authorities. Remaining gaps are town/nation territory integration, war-to-PvP/siege/capture effects, richer treasury workflows, service/Paper integration tests and V2-24 shared-state transport before cross-server consistency. Tests authored but not run; no build/CI/runtime/Java-Bedrock/live-server/deployment/merge/release work performed; master untouched. See [V2-19 Final Integration](PLATINUMBRIDGE_V2_19_FINAL_INTEGRATION_2026-11-14.md).

> **V2-19 P12 checkpoint — 2026-11-14:** Added alliance proposal/acceptance, war declaration and peace across guilds, factions, towns and nations. Town/nation tax and monthly upkeep use native EconomyService transfers, zero-default policies, deterministic transaction IDs, hourly retries and delinquency status. Tax helper tests authored but not run. Wars remain diplomatic state and do not yet change PvP/siege/capture. Cross-server sync depends on V2-24 shared-state transport. See [V2-19 P12 Diplomacy & Economy](PLATINUMBRIDGE_V2_19_P12_DIPLOMACY_ECONOMY_2026-11-14.md).

> **V2-19 P11 checkpoint — 2026-11-14:** Added town and nation ownership, membership, invitations, succession and elected governance with deterministic tie handling. Nations contain towns, and member-town mayors vote for nation leadership. Shared owner/officer/member role policy is reused. Helper tests authored but not run. Town/nation territory integration, taxes, upkeep, diplomacy and wars remain open. See [V2-19 P11 Towns & Nations](PLATINUMBRIDGE_V2_19_P11_TOWNS_NATIONS_2026-11-14.md).

> **V2-19 P10 checkpoint — 2026-11-14:** Added durable faction membership, invites, ranks, leadership succession and player-facing Community Hub controls. Territory is integrated into existing PropertyService claims/protection, avoiding a duplicate land-claim engine. Current faction members can build; owner/officers claim and unclaim; final-member disband is blocked while territory remains. Faction-specific tests and runtime acceptance are outstanding. See [V2-19 P10 Factions & Territory](PLATINUMBRIDGE_V2_19_P10_FACTIONS_TERRITORY_2026-11-14.md).

> **V2-19 P9 checkpoint — 2026-11-14:** Added a dedicated 54-slot per-guild shared item inventory, separate from the existing money treasury, with current-member access checks, viewer-bound inventory sessions, bounded/schema-checked YAML and atomic persistence. Invalid storage fails closed; save failures attempt to return remaining items. Policy tests authored but not run. Cross-server shared storage depends on V2-24 shared-state transport. See [V2-19 P9 Guild Storage](PLATINUMBRIDGE_V2_19_P9_GUILD_STORAGE_2026-11-14.md).

> **V2-19 P8 checkpoint — 2026-11-14:** Existing guild XP, cumulative levels (1–10) and shared daily/weekly challenges were retained; added a shared level-crossing helper and post-persistence level-up notifications for online members on direct XP awards and challenge rewards. Focused tests authored but not run. Guild progression does not introduce a duplicate XP system. See [V2-19 P8 Guild Progression Milestones](PLATINUMBRIDGE_V2_19_P8_GUILD_PROGRESSION_MILESTONES_2026-11-14.md). P9 shared item storage remains separate from the existing guild treasury.

> **V2 source continuation checkpoint — 2026-11-14:** The active B1–B41 tracked source sequence remains complete, with V2-08 B21–B41 retained as V2 work. Source increments now include V2-17 P1–P5 (immutable boss event, Dragon/Wither stewardship, atomic shared ledger and idempotent vanilla landmark discovery), V2-18 P1/P2 (mailbox durability audit and marketplace durable-receipt gate), V2-19 P1–P7 (durable party/guild roles, private party/guild chat, party leadership transfer, opt-in invite expiry and guild leadership transfer with an in-game confirmation flow), V2-20 P1 (atomic property backup rotation), V2-21 P1 (persistent social blocks), V2-22 P1 (atomic Event Director backup rotation), V2-25 P1 (read-only staff recovery inspection), V2-26 P1 (public API 1.1 boss event) and V2-27 P1 (declared release compatibility snapshot). V2-23 P1–P4 source audit, read-only lifecycle preflight and managed-world path resolver are documented; V2-24 P1/P2 proxy boundary audit and standalone identity context are documented. World lifecycle execution and proxy/shared-state implementation remain open. V2-17 repeat contracts/vanilla structure journeys and V2-19's broader guild/party scope also remain open. All newly authored tests remain unrun; no build, compile, CI, JAR, Paper runtime, Java/Bedrock acceptance, live-server, deployment, merge or release verification has been performed. The V2-01B source-row gate remains complete, with 35 registered modules and 47 declared permission nodes. V2-01G adds administrative post-commit audit isolation, V2-01I extends it to native economy transfers/deposits/withdrawals, V2-01J adds native Shop purchase/sale and recovery audit records, V2-01K extends it to Property mutations and teleport/furniture actions, V2-01L adds player trade session commit/cancellation audit, V2-01M adds companion marketplace grant/recovery/refund audit, V2-01N adds quest/challenge reward audit, and V2-01O makes unique event/landmark receipts and weekly challenge progress consistent; focused tests are authored but unrun. See [V2-01B Feature Reconciliation](PLATINUMBRIDGE_V2_01B_FEATURE_RECONCILIATION_2026-11-13.md), [Source Package Evidence Index](PLATINUMBRIDGE_V2_01B_SOURCE_PACKAGE_EVIDENCE_2026-11-13.md), [Feature Crosswalk](PLATINUMBRIDGE_V2_01B_FEATURE_CROSSWALK_2026-11-13.md) and the individual V2-17 through V2-27 checkpoint documents.

# PlatinumBridge V2 — Phases and Batches

**Version:** V2  
**Approved direction:** 2026-11-12  
**Main development branch:** `feature/standalone-core` (active source line; `master` retained as legacy/reference)  
**Planning status:** Original Server Setup/source-only backlog B1–B39 is complete in source; V2-08 closeout B40 (protected transaction executor) and B41 (final source/readiness audit) are also complete. V2-08 source sequence B21–B41 is 21/21 complete (2026-11-13). V2-00 documentation baseline completed. V2-01 static source audit Parts 1–9 consolidated; V2-01C–J add capability descriptor, NPC action, command security, admin/economy/shop post-commit audit slices; full action mapping and runtime acceptance remain open. V2-02A/B/C1/C2/C3/D are source-complete at module-feature scope (21 feature owners / 85 stable IDs; all 35 registered module entry points reviewed); V2-03 source contracts and V2-03D store-recovery acceptance design are complete; V2-03E/F now add durable Forge compensation and Guild Bank user-intent receipts; read-only recovery inspection is implemented; explicit staff reconciliation actions, fault injection and runtime acceptance remain open; V2-04 foundations are implemented with configuration lifecycle and action-route authorization gaps; V2-05A–F is source complete; V2-06 remains partial; V2-07A1–A3 and owner setup B1–B20 are present with V2-07B21 guided wizard now source-complete; V2-08 P2-02/P2-03 add a canonical read-only stat provider, configurable per-skill definitions and catalogue-driven leaderboards; V2-09 P3-01 hardens ability cooldown arithmetic and caches combat modifier ordering without changing balance. Verification remains separate.

## How to use this plan

This plan adds a new universal-platform delivery structure without rewriting or renumbering historical batches 0–19. Existing batch records remain historical evidence. The V2 work packages below are the forward roadmap after the current source-only backlog and the first consolidated verification gate.

A batch may be split when it becomes too large to review or test safely. A batch may be combined with a neighbour only when dependencies and acceptance tests remain coherent. Do not start a dependent gameplay feature before its shared foundation is ready.

## Post-setup checkpoint — 2026-11-13

The original Server Setup/source-hardening sequence (B1–B39) reached 39/39 source batches. V2-08 then added B40 (protected transaction executor) and B41 (final source/readiness audit), bringing the current V2-08 source sequence to B21–B41, 21/21 complete. These are separate historical workstreams and do not complete the universal gameplay platform. The next feature-upgrade work follows the already Owner-approved V2 roadmap, not a duplicate replacement plan. The active development line remains `feature/standalone-core`; `master` is retained as the legacy/reference branch.

See [Post-setup V2 upgrade roadmap and batch rebaseline](PLATINUMBRIDGE_V2_POST_SETUP_UPGRADE_ROADMAP_2026-11-13.md) for the refreshed phase status, next sub-batches and preserved constraints. The V2-01B family-row gate is complete; deeper action-level/runtime/Java-Bedrock audit remains open. V2-07B21 guided owner setup is source-complete. V2-08 now has shared character-stat and configurable skill-definition foundations; V2-09 P3-01 adds safe cooldown and damage-pipeline source hardening. Class/multiclass rules, prestige, XP overflow and balance caps remain explicit design gates.

No build, Gradle task, JUnit test, CI job, Paper runtime, Java/Bedrock client test, merge, release, deployment or MineKeep/live-server action was performed as part of this checkpoint.

## Phase 0 — V2 scope reconciliation and current-source baseline

**Goal:** make the repository's existing documents agree with the newly approved universal direction, preserve historical evidence and establish a trustworthy feature register.

### Batch V2-00 — Direction, register and documentation baseline

**Status: COMPLETED — DOCUMENTATION ONLY (2026-11-12)**

Completed: V2 master plan, module-level feature register, phases/batches roadmap, Minecraft loop register, checkpoint, README, root roadmap, active-work handover, start guide, decision register and master gap register reconciled on the existing branch. No build/tests or runtime verification were run.

- Record the Owner-approved V2 product direction and all feature families.
- Reconcile old scope statements, especially 5 Sleeves and the earlier "finish existing source only" hold, with the new approved long-term direction.
- Preserve historical batch completion reports and release evidence.
- Build the feature register with stable IDs, source status, dependencies, configuration scope, implementation route, priority and acceptance criteria.
- Cross-link existing parity audits, feature specifications, menu audit and release readiness.
- Identify duplicate systems that must converge on one shared service.
- Record every unresolved design choice rather than silently choosing defaults.

**Exit:** the approved feature catalogue, source baseline, decisions and forward roadmap are discoverable from README and START_HERE.

### Batch V2-01 — Full source-to-feature gap audit

**Status: INITIAL FEATURE-FAMILY RECONCILIATION IN PROGRESS — Parts 1–9 consolidated; V2-01B 30-family source-row reconciliation completed (2026-11-13) with source/package, config, route, capability, persistence, test and limitation crosswalk; deeper sub-feature and runtime/build/Java-Bedrock acceptance remain open.** See [V2-01 Source Audit Part 1](PLATINUMBRIDGE_V2_01_SOURCE_AUDIT_PART_1_2026-11-12.md) and [V2-01B Feature Reconciliation](PLATINUMBRIDGE_V2_01B_FEATURE_RECONCILIATION_2026-11-13.md). Part 2 now covers the first gameplay-domain matrix across progression, abilities, combat, items, professions, survival, mobs, quests, dungeons, travel, economy, shops, social, property, spawn, events, vehicles, companions, cross-platform and developer content. Part 3 inventories the command tree, capability registry, menu page router and HUD. V2-01B has since removed the excluded 5 Sleeves player-menu, developer-menu and `/platinum sleeves` command routes while preserving the prototype module/data. Part 4 now inventories the named persistence stores, recovery mechanisms and integration/platform adapters. Part 5's 2026-11-12 snapshot mapped 33 registered modules. The 2026-11-13 active-branch recheck finds 35 registrations and 35 explicit module switches; the two additional registrations still need the same dependency/resource audit. Part 6 now compares the Minecraft Loop Reuse Register with the Event Director, Encounter Director, QuestService, DiscoveryService and SpawnVillageService. The remaining work includes dependency-vs-service-call verification, individual catalogue reconciliation, runtime event-adapter mapping, cross-store recovery, service-level permissions, Java/Bedrock and acceptance-evidence passes. See [V2-01B Source Package Evidence Index](PLATINUMBRIDGE_V2_01B_SOURCE_PACKAGE_EVIDENCE_2026-11-13.md), [Part 5](PLATINUMBRIDGE_V2_01_SOURCE_AUDIT_PART_5_MODULES_CONFIGURATION_2026-11-12.md) and [Part 6](PLATINUMBRIDGE_V2_01_SOURCE_AUDIT_PART_6_VANILLA_LOOPS_2026-11-12.md). See [Part 7](PLATINUMBRIDGE_V2_01_SOURCE_AUDIT_PART_7_NPC_SOCIAL_DUNGEON_TRAVEL_2026-11-12.md), [Part 4](PLATINUMBRIDGE_V2_01_SOURCE_AUDIT_PART_4_PERSISTENCE_INTEGRATIONS_2026-11-12.md). See [Part 3](PLATINUMBRIDGE_V2_01_SOURCE_AUDIT_PART_3_COMMANDS_UI_PERMISSIONS_2026-11-12.md). See [Part 1](PLATINUMBRIDGE_V2_01_SOURCE_AUDIT_PART_1_2026-11-12.md) and [Part 2](PLATINUMBRIDGE_V2_01_SOURCE_AUDIT_PART_2_GAMEPLAY_2026-11-12.md).

- Audit every catalogue entry against actual Java source, registration, configuration, menus, commands, permissions, persistence, tests and docs.
- Classify each as implemented-unverified, partial, missing, external infrastructure, adapter candidate, content-pack candidate or deferred.
- Identify dead menu routes, config-only features, unregistered classes, duplicate services and incomplete player journeys.
- Compare capability coverage against the historical plugin parity audit and specialist plugin benchmarks.
- Add evidence links to source paths and test classes; do not mark a feature implemented from a name alone.

### Sub-batch V2-01B — Feature-row and evidence reconciliation

**Status: COMPLETE at source-level feature-row reconciliation — 2026-11-13.** The 30 feature-register families have defensible status/evidence/limitation records; runtime and deeper sub-feature acceptance remain separate.

- Reconcile every detailed feature-register row against concrete source paths, module/feature registration, configuration defaults, player/staff menu or command route, capability checks, persistence/recovery, authored tests, known limitations and Java/Bedrock status.
- Classify each row as implemented-unverified, partial, planned, adapter/external infrastructure, deferred or unsupported.
- Distinguish a reusable foundation from a complete player-facing feature journey.
- Identify missing wiring, duplicate authorities, dead routes, config-only features and unowned resources.
- Fix confirmed source defects within the authorised scope; add focused tests as source only and mark them unrun.
- Update the feature register, source evidence map, release readiness and next-batch dependencies.

**V2-01B exit: MET.** All 30 feature-register family rows have a defensible source status and evidence/limitation crosswalk; confirmed source defects found in this pass were fixed or explicitly retained as limitations; no feature is marked complete from a class/config/menu name alone. The active inventory is 35 registered modules, 35 explicit module switches, 35 expected-default test rows and 47 declared permission nodes. See [Feature Crosswalk](PLATINUMBRIDGE_V2_01B_FEATURE_CROSSWALK_2026-11-13.md), [Source Package Index](PLATINUMBRIDGE_V2_01B_SOURCE_PACKAGE_EVIDENCE_2026-11-13.md) and [Module Dependency Recheck](PLATINUMBRIDGE_V2_01B_MODULE_DEPENDENCY_RECHECK_2026-11-13.md). The broader V2-01 audit remains open for deeper bullet/action mapping, global resource ownership, runtime event adapters, crash testing and Java/Bedrock acceptance.

**Exit:** no feature is presented as complete without traceable source evidence; all unknowns are explicitly listed.

## Phase 1 — Universal core architecture

**Goal:** make new modules safe, independent and inexpensive to add.

### Batch V2-02 — Module and feature architecture

**Status: SOURCE IMPLEMENTATION COMPLETE AT MODULE-FEATURE SCOPE — V2-02A, V2-02B, V2-02C1, V2-02C2, V2-02C3 and V2-02D are source-complete; 85 stable feature IDs across 21 feature-owning modules are registered/migrated and all 35 module entry points were reviewed. Tests/build/runtime verification pending.** See [V2-02A Feature Registry Foundation](PLATINUMBRIDGE_V2_02_BATCH_01_FEATURE_REGISTRY_2026-11-12.md), [V2-02B HUD/Atlas Feature Migration](PLATINUMBRIDGE_V2_02_BATCH_02_HUD_ATLAS_FEATURE_MIGRATION_2026-11-12.md), [V2-02C1 Module Readiness/Dependency Impact](PLATINUMBRIDGE_V2_02_BATCH_03_MODULE_READINESS_DIAGNOSTICS_2026-11-12.md), [V2-02C2 Server Profile Presets](PLATINUMBRIDGE_V2_02_BATCH_C2_SERVER_PROFILE_PRESETS_2026-11-13.md) and [V2-02C3 Module Resource Ownership](PLATINUMBRIDGE_V2_02_BATCH_C3_MODULE_RESOURCE_OWNERSHIP_2026-11-13.md).

- **V2-02A (implemented-unverified):** shared feature definitions, owner-module binding, config defaults, feature dependency resolution, cycle/missing dependency handling, immutable status snapshots and ModuleContext registration gates.
- **V2-02B (implemented-unverified):** migrated seven HUD feature gates plus Atlas landmark discovery and Explorer Scope; preserved existing config paths/defaults and used feature-gated listener registration. Full CI and disposable Paper checks remain pending.
- **V2-02C1 (implemented-unverified):** read-only module/feature readiness report and per-module dependency impact view.
- Server-profile preset definitions and read-only recommendation previews are implemented in **V2-02C2**. The interactive first-run wizard, world ownership selection and confirmed setup apply remain in **V2-07B**; spawn-mode primitives remain in V2-07A.
- Define module lifecycle, feature-level registration, dependency graph and capability contracts.
- Ensure disabled modules/features register no unnecessary listeners, tasks, menus, storage or commands.
- Add readiness reasons and dependency impact preview before disable.
- Add server-profile presets and first-run configuration wizard foundation.
- Define module health, failure isolation and emergency disable behaviour.

### Batch V2-03 — Shared data, identity and migration contracts

**Status: IN PROGRESS — V2-03A, V2-03B, V2-03C1 implemented; V2-03C2 recovery audit complete; full CI verification pending.** See the linked V2-03A, V2-03B and V2-03C2 batch records.

- **V2-03A (implemented-unverified):** typed cross-domain IdentityKey for player, content, item, content-instance, world, server and server-scoped player identities, with additive adapters to existing profile/content/item/world types.
- **V2-03B (implemented-unverified):** reusable YAML schema migration chain with contiguous N-to-N+1 steps, version validation and in-memory-only transforms. Existing stores are not migrated yet.
- **V2-03C1 (implemented-unverified):** typed TransactionId with deterministic retry IDs and additive adapters to RewardTransactionLedger, EconomyJournal and ProfileRewardTransaction.
- **V2-03C2 (audit complete):** cross-store crash/recovery audit for Marketplace, Shop, Trade, Guild Bank, Forge, Property and profile rewards. See [V2-03C2 Recovery Audit](PLATINUMBRIDGE_V2_03_BATCH_03_RECOVERY_AUDIT_2026-11-12.md).
- **V2-03C3 (implemented-unverified):** typed EconomyService overloads plus safe Shop purchase and Forge debit adoption, preserving exact existing `shop:<uuid>` and `forge:<uuid>` transaction strings. See [V2-03C3 Typed ID Adoption](PLATINUMBRIDGE_V2_03_BATCH_04_TYPED_ID_ADOPTION_2026-11-12.md).
- **V2-03C4 (test source added):** Shop purchase/sale ledger reopen and state-transition recovery tests; Marketplace ledger crash/recovery tests audited. Service-level fault injection remains open. See [V2-03C4 Recovery Tests](PLATINUMBRIDGE_V2_03_BATCH_05_RECOVERY_TESTS_2026-11-12.md).
- **V2-03C5:** minimal shared operation/reconciliation contract where justified.
- Standardise player profile, character, content identity, item identity, world identity and network identity.
- Standardise schema versioning, migrations, atomic persistence, backup/restore, file bounds and recovery.
- Define transaction and reward idempotency contracts.
- Add data export/import, backup verification and migration preview.
- Define single-server storage first and optional SQL/network adapters later.

**V2-03 phase exit (source complete, verification pending):** V2-03A/B/C1/C2/C3/C4/C5 are implemented or audited. A global transaction coordinator was rejected; store-specific recovery remains authoritative. See [V2-03C5 Architecture Decision](PLATINUMBRIDGE_V2_03_BATCH_06_TRANSACTION_ARCHITECTURE_DECISION_2026-11-12.md).

**V2-04A audit complete:** current module/feature lifecycle, CapabilityService, Bukkit event registration, public API and config validation have been inspected. See [V2-04A Platform Contract Audit](PLATINUMBRIDGE_V2_04_BATCH_01_PLATFORM_CONTRACT_AUDIT_2026-11-12.md).

### Batch V2-04 — Shared permissions, events, API and configuration
- **V2-04A (audit complete):** current module lifecycle, permissions, Bukkit events, public API and config contracts. See [V2-04A Platform Contract Audit](PLATINUMBRIDGE_V2_04_BATCH_01_PLATFORM_CONTRACT_AUDIT_2026-11-12.md).
- **V2-04B (implemented-unverified):** added 13 domain-specific admin capability IDs mapped to the existing `platinum.admin` node; updated staff command gates; verified service-boundary enforcement for moderation, spawn editing, developer settings, ability activation and Atlas. See [V2-04B Authorization Audit](PLATINUMBRIDGE_V2_04_BATCH_02_AUTHORIZATION_AUDIT_2026-11-12.md).
- **V2-04C (implemented-unverified):** registered versioned read-only `PlatinumApi` v1 through Bukkit ServicesManager; exposes immutable module/feature/progression snapshots and capability checks; preserves RewardProvider, LevelAPI and SkillsAPI. See [Public API v1](PLATINUMBRIDGE_PUBLIC_API_V1.md).
- **V2-04D (implemented-unverified):** added cancellable pre-activation and post-success ability events plus post-commit quest/challenge completion events. These use Bukkit's normal synchronous event bus; no second event system. See [Public API v1](PLATINUMBRIDGE_PUBLIC_API_V1.md).
- **V2-04E (implemented-unverified, partial):** exposed immutable typed config definitions and explicit reload policies; unknown keys default to restart-required. Added read-only change-impact preview and blocked service-owned live reload until a prepare/apply/rollback lifecycle existed. **V2-04E2 (implemented-unverified):** added the participant contract and transactional coordinator; the HUD refresh interval is the first registered service-owned path. Missing/duplicate owners fail closed, and attempted participants roll back in reverse order on apply/verification failure. Other service-owned settings remain blocked until their owners are explicitly registered. Legacy parent/child toggle policy remains separate from module feature dependencies. See [V2-04E2](PLATINUMBRIDGE_V2_04E2_SERVICE_OWNED_CONFIG_RELOAD_2026-11-15.md) and [Configuration and Feature Map](CONFIG_AND_FEATURE_MAP.md).
- **V2-04F (implemented-unverified):** public extension guide and standalone example plugin; API/event contract tests cover versioning, immutable snapshots, cancellation and committed outcomes.
- **V2-04G (implemented-unverified, central command slice):** removed the remaining direct Bukkit permission checks from PlatinumCommand; performance, feedback review suggestions and owner tester reset now use named CapabilityService IDs. This does not close the repository-wide service/listener/menu action audit. See [V2-04G](PLATINUMBRIDGE_V2_04G_COMMAND_AUTHORIZATION_CONVERGENCE_2026-11-15.md).
- Keep specialist permissions providers optional; never pretend Platinum's internal capabilities replace a mature external permissions platform unless full parity is deliberately delivered.

- Keep specialist permissions providers optional; never pretend Platinum's internal capabilities replace a mature external permissions platform unless full parity is deliberately delivered.

**Phase exit:** modules can be enabled/disabled independently; dependencies are visible; data and service contracts are stable enough for vertical gameplay slices.

## Phase 2 — Complete player journey and interface foundation

**Goal:** make every advertised feature discoverable, understandable and safe to use.

### Batch V2-05 — Player identity, profile and onboarding

**Sub-batches:** V2-05A source audit/lifecycle contract (documented); V2-05B lifecycle metadata and load outcomes (source implemented; verification pending); **V2-05C versioned idempotent onboarding progress (source implemented; verification pending)**; **V2-05D privacy preference storage (source implemented; verification pending)**; **V2-05E first-join and recovery welcome flow (source implemented; verification pending)**; **V2-05F acceptance and source closure (implemented; runtime verification pending)**. See [V2-05A audit](PLATINUMBRIDGE_V2_05_BATCH_A_PLAYER_IDENTITY_PROFILE_ONBOARDING_AUDIT_2026-11-12.md).
- Complete first join, returning player, profile settings, privacy and player-facing status.
- Add onboarding progress, starter guidance, new-player protection and return-player support.
- Ensure profile persistence, restart recovery, migration and offline-player handling.
- Provide clean disabled/unavailable/locked feedback.

### Batch V2-06 — Unified UI, HUD and accessibility

**Sub-batches:** **V2-06A menu route and UI ownership audit (documented; source-only)**; **V2-06B1 persistent interface profiles and HUD defaults (source implemented; verification pending)**; **V2-06C transient display-channel ownership and priority (source implemented; verification pending; current HudModule adapters delegate to UIService arbitration)**; **V2-06D1 reduced-motion title presentation (source implemented; verification pending)**; V2-06D accessibility, localization and Java/Bedrock fallbacks; **V2-06E1 menu access-item hand-swap protection (source implemented; verification pending)**; remaining V2-06E inventory/menu safety and acceptance.
- Finish menu route/action audit and standard navigation.
- Add shared UI ownership/priority across sidebar, action bar, boss bar, title, tab and nameplate.
- Add configurable interface profiles: Compact, Classic, RPG, Minimal and Accessibility.
- Support reduced particles/sounds, visibility controls, localization and Java/Bedrock fallbacks.
- Make Nether Star the main player hub while supporting optional NPC/sign/command access.
- Test every inventory menu for item movement, loss and duplication.
- See [V2-06A UI and route audit](PLATINUMBRIDGE_V2_06_BATCH_A_UI_ROUTE_AND_HUD_OWNERSHIP_AUDIT_2026-11-12.md).

### Batch V2-07 — Spawn and server setup

**Sub-batches:** **V2-07A1 standalone custom server spawn (source implemented; verification pending)**; **V2-07A2 explicit spawn modes (source implemented; verification pending)**; **V2-07A3 first-join and opt-in respawn routing (source implemented; verification pending)**; setup owner workflow B1–B20 source slices; **V2-07B21 guided owner setup wizard (source implemented; verification pending)**; **V2-07B22 transaction-safe onboarding progress (source implemented; verification pending); V2-07B23 player help directory (source implemented; verification pending)**; starter-kit ledger durability, information points, optional portal/server selector and reversible NPC hub templates remain. See [V2-07B22](PLATINUMBRIDGE_V2_07B22_TRANSACTION_SAFE_ONBOARDING_2026-11-15.md) and [V2-07B23](PLATINUMBRIDGE_V2_07B23_PLAYER_HELP_DIRECTORY_2026-11-15.md).

- Add first-run server-mode wizard and spawn-mode selection.
- Support starter village, custom spawn and natural survival start.
- Add safe spawn/respawn, tutorial route, starter kits, information points and optional portal/server selector.
- Add configurable NPC hub templates and menu bindings.
- Support physical menu points and non-NPC alternatives.
- Preview and confirm any block placement, schematic/template generation or world change; keep rollback.

**Phase exit:** a new server owner can select a profile, configure a spawn and present a complete first-player journey without enabling unfinished features.

## Phase 3 — RPG, combat and item progression

**Goal:** create one coherent character-to-combat-to-reward loop.

### Batch V2-08 — Character progression and attributes

**Source continuation:** V2-08 P2-02 canonical read-only CharacterStatProvider and active-catalogue leaderboard totals are implemented; V2-08 P2-03 configurable skill definitions and per-skill XP curves are implemented; **V2-08 P2-04 configurable character-build nodes and specialisations are implemented**. Gameplay consumers, deeper class/build-tree content, repeatable prestige and XP overflow remain open. See [P2-02](PLATINUMBRIDGE_V2_08_BATCH_P2_02_CHARACTER_STAT_PROVIDER_2026-11-13.md), [P2-03](PLATINUMBRIDGE_V2_08_BATCH_P2_03_CONFIGURABLE_SKILL_CATALOGUE_2026-11-13.md) and [P2-04](PLATINUMBRIDGE_V2_08_P2_04_CONFIGURABLE_CHARACTER_BUILD_CATALOGUE_2026-11-15.md).
- Complete XP/level curves, attributes, derived stats, points, caps and respec.
- Add skill-tree branches, prerequisites, passive/active unlocks and saved builds.
- Add classes, specialisations, ranks, prestige and optional multiclass rules.
- Add privacy-aware profiles, titles, biographies and progression history.
- Define catch-up/rested XP and party progression policies.

### Batch V2-09 — Shared ability and combat engine

**Source continuation:** V2-09 P3-01 hardens cooldown arithmetic and caches the ordered combat modifier pipeline; no damage balance or stat effects are enabled. See [V2-09 P3-01](PLATINUMBRIDGE_V2_09_BATCH_P3_01_COMBAT_ABILITY_SAFETY_2026-11-13.md).
- Unify ability registry, costs, cooldowns, targeting, input, feedback and cancellation.
- Complete melee/ranged combat rules, block/parry/dodge/counter, criticals and status effects.
- Add optional magic/resource model only where it has a distinct purpose.
- Complete combat tagging, safe zones, PvP rules, logout handling and contribution attribution.
- Add training/practice tools and combat telemetry.
- Ensure region, permission and protection checks are part of every ability.

### Batch V2-10 — Equipment, item identity and crafting

**Source continuation:** V2-10 P3-02 adds canonical metadata/tags to the built-in Platinum Sword and Grappling Hook while preserving legacy IDs; item balance and wider crafting systems remain open. See [V2-10 P3-02](PLATINUMBRIDGE_V2_10_BATCH_P3_02_CANONICAL_ITEM_DEFINITIONS_2026-11-13.md).
- Complete canonical item identity and metadata validation.
- Add rarity/affixes, item levels, enchantments, sockets/gems, reforging and evolution as independently configurable systems.
- Add repair, durability, salvage, binding, set bonuses, transmog and loadouts.
- Complete recipe discovery, crafting quality/queues/stations and item inspection.
- Add item-conservation tests across every inventory and transaction workflow.

**Phase exit:** character progression, combat, equipment and rewards use shared services, not parallel implementations.

## Phase 4 — Survival, professions, resources and creatures

**Goal:** make the world a repeatable source of meaningful activity.

### Batch V2-11 — Survival and environment expansion

**Source continuation:** V2-11 P4-01 clamps stored stamina before eligibility checks and fails closed on invalid values. See [V2-11 P4-01](PLATINUMBRIDGE_V2_11_BATCH_P4_01_STAMINA_SAFETY_2026-11-13.md).
- Complete configurable thirst/stamina/temperature/injuries/illness/contamination/fatigue.
- Add shelter, weather exposure, food freshness, water purification and treatment stations.
- Add seasonal effects and environmental events.
- Keep every survival mechanic independently switchable and balanced for server profiles.

### Batch V2-12 — Professions and living resources

**Source continuation:** V2-12 P4-02 replaces sorted-list active-job indices with stable identity codes and adds one-time migration from the historical 13-profession order. See [V2-12 P4-02](PLATINUMBRIDGE_V2_12_BATCH_P4_02_STABLE_PROFESSION_IDENTITY_2026-11-13.md).
- Complete gathering and crafting professions.
- Add custom nodes, resource regeneration and living resource regions.
- Add crop quality, seasons, livestock, fishing species, bait, treasure and tournaments.
- Add contracts, work orders, crafting orders, delivery jobs and profession leaderboards.
- Add bounded vein mining/tree felling and anti-farming protections.

### Batch V2-13 — Mobs, ecology, bosses and loot
- Complete mob profiles, levels, variants, spawn rules and population limits.
- Add elite mobs, boss phases, telegraphs, contribution and reward recovery.
- Add bestiary, creature discovery, taming/domestication and hunting contracts.
- Add faction/ecology reputation and dynamic population/world-state rules.
- Reuse the encounter director for dungeons, events and boss content.

**Phase exit:** gathering, survival, creature encounters and reward loops are reusable and configurable.

## Phase 5 — Quests, exploration, travel and repeatable world content

**Goal:** turn Minecraft's existing world into a progression network.

### Batch V2-14 — Quest, dialogue and NPC framework

**Source continuation:** V2-14 P5-01 now lets normal chat pass through when a guide dialogue session has expired. See [V2-14 P5-01](PLATINUMBRIDGE_V2_14_BATCH_P5_01_DIALOGUE_EXPIRY_SAFETY_2026-11-13.md).
- Complete objective types, quest chains, prerequisites, branching dialogue, journals and history.
- Add NPC services, routines, schedules, patrols, factions, shops and configurable menu links.
- Add reusable content templates and developer-authored definitions.
- Support quest sharing and party objectives with safe reward claims.

### Batch V2-15 — Exploration, discovery and Platinum Wayfinder
**Source continuation:** V2-15 P1–P6 now implement the party-travel eligibility policy, session-scoped per-member consent invitations, accept/decline service APIs, Community Groups → Party Travel UI, and integration with the shared interruptible five-second teleport countdown. Policy tests are authored but not run. Remaining verification: full tests/build, disposable Paper runtime acceptance, Java/Bedrock checks and final acceptance. Broader exploration/Wayfinder features in V2-15 remain separate outstanding work. See [V2-15 P1–P6](PLATINUMBRIDGE_V2_15_P1-P6_PARTY_TRAVEL_IMPLEMENTATION_2026-11-14.md).

**Source continuation:** V2-15 P5-01 fails closed on destination-guard errors, isolates transfer callbacks and stages/validates waypoint loads before replacing live state. See [V2-15 P5-01](PLATINUMBRIDGE_V2_15_BATCH_P5_01_TRAVEL_AND_ATLAS_SAFETY_2026-11-13.md).
- Complete homes, warps, TPA, /back, random teleport, requests and safe-landing rules.
- Add biome/region discovery, landmarks, maps, waypoints and exploration journal.
- Implement visit → record discovery → unlock destination → pay earned currency to return.
- Define separate Nether/End access, costs, progression and safe destination rules.
- Add party travel, guild hubs, event destinations and travel passes.
- Route every teleport through one shared cancellation/refund/audit pipeline.

### Batch V2-16 — Dungeons, instances and challenge activities

**Source implementation status (2026-11-14):** P1 public/private lobbies and P2 player matchmaking are implemented. P4 wave objectives and boss checkpoints are implemented. P5-01 lifecycle timestamp safety, P5-02 durable interruption (no restart auto-resume), P5-03 one checkpoint revival, and P5-04 120-second non-leader reconnect grace are source-authored. P6-01 adds weekly Fishing Trial, Marksman and Night Watch; P6-02 adds weekly Bullseye target-block hits using player-fired arrows; P6-03 adds configured checkpoint-based parkour courses and weekly Trailblazer progress; P6-04 adds configured ordered block-interaction puzzle courses and weekly Puzzle Solver progress; P6-05 adds bounded, moderated player-created data-only challenges integrated with the shared Activity Board and reward path. Activity Board capacity is expanded to show all built-in and approved community challenges. Dedicated target-range arenas/accuracy leaderboards and advanced parkour tournaments/course editing remain open. P7-01 adds the existing marked minecart race to weekly Racer; P7-02 adds weekly Dungeon Delver. These slices reuse the existing QuestService, Encounter Director and Activity Board authorities; build/tests are not certified.

**Dedicated instances (P3):** P3-01–P3-07 are source-authored: bounded lease policy and durable registry; approved-template Paper world provider; routing from public/private and direct-party starts; durable participant return points; first-party block/fire/explosion/spawn/PvP/teleport protections; common travel/claim/world-management command guards and entity protections; plus staff-reviewed orphan inspection, atomic quarantine that preserves world folders, and absent-folder lease reconciliation. Registry/provider startup supports recovery-only operation while gameplay switches remain disabled and no templates are approved. New allocation still requires an approved template. No restart auto-resume, world adoption or automatic folder deletion is allowed. Third-party plugin APIs and external claim databases are not universally sandboxed.

**Still open for source implementation:** broader activity catalogue work (tournament persistence, registration/scheduling, disconnect handling, player/staff commands and GUI, synchronized multiplayer races, dedicated target-range arenas/accuracy leaderboards, treasure-reward hunts and timed survival arenas; deterministic opening-bracket rules are now source-authored); a GUI-based challenge editor/review experience and richer authoring analytics (the safe command-based submission/moderation path is now source-authored); and any future durable objective/revival continuation model if restart-resume is explicitly designed. The current restart policy intentionally interrupts runs and suppresses rewards rather than attempting unsafe continuation.

**Acceptance:** Build/compile, focused/full automated tests, disposable Paper instance creation/entry/exit/restart/reconnect/isolation/recovery, multiplayer acceptance and Java/Bedrock regression remain owner-run verification. Instance gameplay remains disabled by default. Continue source work on `feature/standalone-core`; do not merge, release, deploy or touch the live MineKeep server without separate approval.

See [V2-16 P8-01 — Tournament Bracket Rules](PLATINUMBRIDGE_V2_16_P8_01_TOURNAMENT_BRACKET_RULES_2026-11-14.md), [V2-16 P1](PLATINUMBRIDGE_V2_16_P1_PUBLIC_PRIVATE_LOBBIES_2026-11-14.md), [P2](PLATINUMBRIDGE_V2_16_P2_PLAYER_MATCHMAKING_LOBBIES_2026-11-14.md), [P3 boundary audit](PLATINUMBRIDGE_V2_16_P3_INSTANCE_BOUNDARY_AUDIT_2026-11-14.md), [P3-07 recovery](PLATINUMBRIDGE_V2_16_P3_07_STAFF_REVIEWED_ORPHAN_RECOVERY_2026-11-14.md), [P4](PLATINUMBRIDGE_V2_16_P4_OBJECTIVES_BOSS_CHECKPOINTS_2026-11-14.md), [P5-02](PLATINUMBRIDGE_V2_16_P5_02_DURABLE_RUN_INTERRUPTION_2026-11-14.md), [P5-03](PLATINUMBRIDGE_V2_16_P5_03_CHECKPOINT_REVIVAL_2026-11-14.md), [P5-04](PLATINUMBRIDGE_V2_16_P5_04_RECONNECT_GRACE_2026-11-14.md), [P6-01](PLATINUMBRIDGE_V2_16_P6_01_ARCHERY_FISHING_CHALLENGES_2026-11-14.md), [P7-01](PLATINUMBRIDGE_V2_16_P7_01_MARKED_RACE_CHALLENGE_2026-11-14.md) and [P7-02](PLATINUMBRIDGE_V2_16_P7_02_WEEKLY_DUNGEON_CHALLENGE_2026-11-14.md).

### Batch V2-17 — Vanilla loop reuse and Endgame content
**Source continuation:** V2-17 P1 adds the immutable `PlatinumBossDefeatedEvent` and contribution snapshot, emitted only after the shared Encounter Director commits a boss defeat. V2-17 P2 adds opt-in, world-scoped Ender Dragon first-kill stewardship with durable entity receipts and read-only admin inspection; it does not touch vanilla drops or grant rewards. V2-17 P3 hardens the shared stewardship ledger with forced temporary snapshots, atomic-only promotion, fail-closed save handling and symlink-temp regression coverage. V2-17 P4 extracts the shared boss ledger and adds an independent, disabled-by-default Wither stewardship adapter plus read-only admin inspection. V2-17 P5 adds an allowlisted, idempotent vanilla advancement adapter for Nether Fortresses, Bastion Remnants, End Cities, End Gateways and Strongholds, plus a separate weekly Landmark Explorer challenge. Landmark markers and weekly challenge progress now share one profile commit; failed save/reward commits roll back all changed fields. Tests authored but not run. See [P1](PLATINUMBRIDGE_V2_17_P1_BOSS_DEFEAT_EVENT_2026-11-14.md), [P2](PLATINUMBRIDGE_V2_17_P2_DRAGON_STEWARDSHIP_2026-11-14.md), [P3](PLATINUMBRIDGE_V2_17_P3_DRAGON_LEDGER_ATOMICITY_2026-11-14.md), [P4](PLATINUMBRIDGE_V2_17_P4_WITHER_STEWARDSHIP_2026-11-14.md) and [P5](PLATINUMBRIDGE_V2_17_P5_VANILLA_LANDMARK_DISCOVERY_2026-11-14.md). Player-facing boss contracts, raid/monument/trial-chamber/ancient-city journeys and broader structure coverage remain open.
**Historical P1 note (superseded by the P1–P5 continuation above):** the immutable `PlatinumBossDefeatedEvent` is emitted only after the shared Encounter Director commits a boss defeat; existing contribution XP and bonus-loot paths remain unchanged.
- Deliver repeatable content based on dragon, Wither, raids, monuments, trial chambers, ancient cities, bastions, fortresses, strongholds, End Cities and other vanilla structures.
- Add boss contracts, public events, contribution rewards, trophies, collections and regional progression.
- Preserve vanilla mechanics where possible; use separate event instances where necessary to avoid disrupting a server's main world.
- See V2 Minecraft Loop Reuse Register for full opportunities and safety notes.

**Phase exit:** players have ongoing objectives across biomes, dimensions, structures, bosses and repeatable activities.

## Phase 6 — Economy, ownership and community

**Goal:** connect player effort to meaningful trade, ownership and social play.

### Batch V2-18 — Economy and market completion
**Source continuation:** V2-18 P1 audits the existing mailbox player-save-before-receipt ordering; V2-18 P2 now refuses new marketplace settlements unless the active provider supports durable transfer receipts, and leaves unresolved `SETTLING` listings reserved for manual review when a provider cannot prove the outcome. Rule tests authored but not run. See [P1](PLATINUMBRIDGE_V2_18_P1_MARKETPLACE_PARCEL_DURABILITY_2026-11-14.md) and [P2](PLATINUMBRIDGE_V2_18_P2_MARKETPLACE_PAYMENT_RECEIPT_GATE_2026-11-14.md).
**Source continuation:** V2-18 P1 audited Marketplace Mailbox delivery ordering and confirmed the existing markDelivered helper saves the marked player inventory before committing the parcel receipt; an attempted redundant save was removed. Runtime crash-window acceptance remains open. See [V2-18 P1](PLATINUMBRIDGE_V2_18_P1_MARKETPLACE_PARCEL_DURABILITY_2026-11-14.md).
- Complete wallet/bank/treasury, NPC and player shops, physical stalls, auctions, buy/sell orders and escrow.
- Add mail/parcels/offline delivery, stock, dynamic pricing and regional economy.
- Add transaction receipts, audit, anti-inflation sinks and safe staff reconciliation.
- Add currency sinks for travel, services, crafting, property and events.
- Every transaction must be idempotent and restart-safe.

### Batch V2-19 — Parties, guilds, factions, towns and nations
**Source continuation:** V2-19 P1 adds durable party owner/officer/member roles, owner-only rank management, officer invitations, deterministic leadership succession preserving existing ranks and Community Hub rank management. V2-19 P2 adds session-scoped private party chat and V2-19 P3 adds session-scoped private guild chat; both use bounded plain-text messages, preserve mute/compose precedence and clear state on disconnect/leave. V2-19 P4 adds owner-initiated party leadership transfer, promoting the selected member and preserving the former owner as officer. V2-19 P5 adds opt-in party invite expiry and V2-19 P6 adds opt-in guild invite expiry; both default to zero (existing non-expiring behaviour), preserve legacy invitations without timestamps and use the shared fail-safe expiry policy. V2-19 P7 adds owner-verified guild leadership transfer to an existing member, retaining the former owner as officer and preserving other ranks; the Community Hub exposes an owner-only online member picker followed by an explicit confirmation/cancel screen, with ownership and membership revalidated at confirmation. Policy tests authored but not run; build, runtime and acceptance verification remain open. See [V2-19 P1](PLATINUMBRIDGE_V2_19_P1_PARTY_OFFICER_ROLES_2026-11-14.md), [V2-19 P2](PLATINUMBRIDGE_V2_19_P2_PARTY_CHAT_2026-11-14.md), [V2-19 P3](PLATINUMBRIDGE_V2_19_P3_GUILD_CHAT_2026-11-14.md), [V2-19 P4](PLATINUMBRIDGE_V2_19_P4_PARTY_LEADERSHIP_TRANSFER_2026-11-14.md), [V2-19 P5](PLATINUMBRIDGE_V2_19_P5_PARTY_INVITE_EXPIRY_2026-11-14.md) and [V2-19 P6](PLATINUMBRIDGE_V2_19_P6_GUILD_INVITE_EXPIRY_2026-11-14.md), plus [V2-19 P7](PLATINUMBRIDGE_V2_19_P7_GUILD_LEADERSHIP_TRANSFER_2026-11-14.md).
- Complete durable parties, invitations, roles, leadership and party chat.
- Add guild/clan progression, treasury, storage, quests, territory and wars.
- Add town/nation ownership, elections, taxes, upkeep, alliances and diplomacy.
- Add cross-system access control and community reputation.
- Reuse one permission and group model where possible.

### Batch V2-20 — Land, housing and settlement simulation
**Source continuation:** V2-20 P1 hardens the property claim store's backup rotation: a valid primary is copied to a forced, validated temporary backup and atomically promoted before the primary can be replaced. A symlink-path regression test is authored but not run. See [V2-20 P1](PLATINUMBRIDGE_V2_20_P1_PROPERTY_BACKUP_ATOMICITY_2026-11-14.md).
- Complete claims, subdivisions, trust, flags, rent, taxes and rollback.
- Add properties, islands, guild HQs, settlement upgrades and functional buildings.
- Add residents/NPC populations, resource management, reputation and community projects.
- Add furniture, decorations, mailboxes, stalls and interactive spaces with protection integration.

### Batch V2-21 — Social, chat and community tools
**Source continuation:** V2-21 P1 adds persistent UUID-based social blocks, Community Hub block/unblock flows and bilateral direct-contact enforcement across friend requests, party/guild invitations, mail and teleport requests. Existing shared group membership and reporting remain intact. Policy tests authored but not run. See [V2-21 P1](PLATINUMBRIDGE_V2_21_P1_SOCIAL_BLOCKS_2026-11-14.md).
- Complete friends, blocking, private messages, channels, profiles, noticeboards and mail.
- Add moderation reports/appeals, polls, voting, suggestions, feedback and recruitment.
- Add optional Discord/webhook integrations.
- Add community events, announcements and player-facing activity history.

**Phase exit:** economic and social systems share profiles, permissions, transactions and world ownership.

## Phase 7 — World operations, events and network support

**Goal:** provide changing worlds and scalable multi-server capability without making external infrastructure mandatory.

### Batch V2-22 — Event Director and dynamic world state
**Source continuation:** V2-22 P1 hardens Event Director persistence: backup rotation now uses a forced, validated temporary backup and atomic promotion; failed rotation or unsupported atomic primary replacement aborts the save. A symlinked backup-temp regression test is authored but not run. See [V2-22 P1](PLATINUMBRIDGE_V2_22_P1_EVENT_DIRECTOR_BACKUP_ATOMICITY_2026-11-14.md).
- Complete scheduled/manual events, participation, announcements, contribution, cancellation and recovery.
- Add world bosses, invasions, weather/disaster events, supply drops, festivals, guild wars and community challenges.
- Add temporary regional changes to mobs, prices, resources, weather and NPC schedules.

### Batch V2-23 — World generation and lifecycle
**Source continuation:** V2-23 P1 audits the existing world-profile boundary and confirms it is read-only policy resolution, not world creation/reset/import/export support. V2-23 P2 adds pure read-only preflight rules for create/import/export/reset/delete, including safe path names, empty/unloaded/protected-world checks, verified-backup requirements and Owner confirmation for destructive previews. V2-23 P3 tightens managed-root/readability requirements for every operation that reads or mutates an existing world, rejects occupied exports and inconsistent snapshots. P4 adds a read-only managed-world path resolver that rejects unsafe names, symlinked roots/targets and invalid directories without creating or changing paths. No world executor is wired. See [V2-23 P1 audit](PLATINUMBRIDGE_V2_23_P1_WORLD_LIFECYCLE_SOURCE_AUDIT_2026-11-14.md), [V2-23 P2](PLATINUMBRIDGE_V2_23_P2_WORLD_LIFECYCLE_PREFLIGHT_2026-11-14.md) and [V2-23 P3](PLATINUMBRIDGE_V2_23_P3_MANAGED_ROOT_PREFLIGHT_2026-11-14.md) and [V2-23 P4](PLATINUMBRIDGE_V2_23_P4_MANAGED_WORLD_PATH_RESOLVER_2026-11-14.md).
- Add world presets, resource worlds, resets, borders, protected reset zones and world-specific policies.
- Add structure/landmark discovery, optional structure placement and event arena templates.
- Add safe import/export and optional pre-generation integration.
- Keep heavy world operations asynchronous/bounded and admin-confirmed.

### Batch V2-24 — Multi-server and proxy adapters
**Source continuation:** V2-24 P1 confirms that typed server/network-player identities exist, but runtime proxy detection, shared-state transport and cross-server transaction authority do not. V2-24 P2 adds an adapter-neutral server identity provider, standalone fallback, canonical server-scoped player IDs and plugin-level identity service; proxy transport remains unavailable. The reports record the proxy target and shared-storage decisions required before cross-server implementation. See [V2-24 P1 audit](PLATINUMBRIDGE_V2_24_P1_PROXY_BOUNDARY_SOURCE_AUDIT_2026-11-14.md) and [V2-24 P2](PLATINUMBRIDGE_V2_24_P2_SERVER_IDENTITY_CONTEXT_2026-11-14.md).
- Add optional proxy identity, server selector, cross-server profiles, currency, parties, guilds, events, leaderboards and messaging.
- Add transfer recovery and cross-server moderation/audit.
- Provide safe single-server fallback without proxy infrastructure.

**Phase exit:** events and world lifecycle are reliable, with optional network scale-out.

## Phase 8 — Administration, developer ecosystem and packaging

**Goal:** make PlatinumBridge maintainable by server owners and extensible by other developers.

### Batch V2-25 — Admin, security and operations centre
**Source continuation:** V2-25 P1 consolidates the admin-panel-gated, read-only `/platinum recovery` and `/platinum dragon status` inspection routes. They expose unresolved operation states and world-scoped dragon stewardship without retry/refund/clear mutations. Staff reconciliation actions and wider operations tooling remain open. See [V2-25 P1](PLATINUMBRIDGE_V2_25_P1_READ_ONLY_STAFF_RECOVERY_2026-11-14.md).
- Complete staff tools, moderation, inspection, audit, backup/restore, rollback and diagnostics.
- Add performance/resource monitoring, compatibility reports, emergency shutdown and maintenance mode.
- Add anti-exploit protections and optional anti-cheat/protection adapters.
- Verify permissions and audit every sensitive action.

### Batch V2-26 — Public API, extension framework and content packs
**Source continuation:** V2-26 P1 publishes the additive `PlatinumBossDefeatedEvent` and bumps the public API minor version to 1.1. Existing API v1 methods and legacy compatibility surfaces remain unchanged. Contract tests updated but not run. See [V2-26 P1](PLATINUMBRIDGE_V2_26_P1_PUBLIC_API_1_1_BOSS_EVENT_2026-11-14.md).
- Publish stable versioned APIs, lifecycle hooks, service contracts and events.
- Add extension module framework, content pack schemas, validators and sample packs.
- Allow custom NPCs, menus, items, recipes, quests, mobs, loot, skills, abilities, events and regions without core edits.
- Add developer diagnostics, dependency viewer, migration tooling and documentation.

### Batch V2-27 — Editions, compatibility and release engineering
**Source continuation:** V2-27 P1 records the declared Java 25 / Paper 26.1.2 build target, plugin metadata and exact outstanding release gates. These declarations are not runtime or Bedrock compatibility proof; release remains NOT READY. See [V2-27 P1](PLATINUMBRIDGE_V2_27_P1_RELEASE_COMPATIBILITY_SNAPSHOT_2026-11-14.md).
- Revisit Lite/Pro only after a clear commercial decision.
- If approved, define separate artefacts/modules and verifiable entitlements; do not rely on a client-side or config-only lock.
- Complete Paper version compatibility, Java/Bedrock matrix, optional adapters, performance testing, migration and release documentation.
- Build, test and verify a disposable Paper candidate before any live-server discussion.
- No payment/licensing implementation without separate approval.

**Phase exit:** a documented, testable, extensible universal platform with a release process and no accidental live deployment.

## Batch execution template

Every batch must document:
- Objective and scope.
- Exact source branch and starting commit.
- Dependencies and impacted modules.
- Files/services/config/data migrations likely to change.
- User journeys and acceptance criteria.
- Permission, region, world and platform checks.
- Persistence, restart, failure and rollback behaviour.
- Automated test cases and manual Paper acceptance steps.
- Java/Bedrock compatibility notes.
- Performance budgets and diagnostics.
- Source status, build/test evidence and unresolved risks.
- Documentation/index updates and next batch.

## Verification gates

- Source review is not a build.
- A successful build is not runtime verification.
- Runtime startup is not feature acceptance.
- Feature acceptance is not production release approval.
- Build/test execution, disposable Paper testing, JAR publication, merge, MineKeep deployment and live data changes each require their own explicit gate.
- Keep the current user instruction to continue documentation and planning on the active branch; do not run builds or tests unless separately authorised.

## Immediate forward sequence — after the original B1–B39 source backlog

1. Preserve B1–B39 as complete source history; keep their build/test/runtime verification separate.
2. Reconcile the V2 Feature Register against the consolidated V2-01 Parts 1–9 evidence without promoting source-only work to verified.
3. V2-02C2 (server-profile preset preview) and V2-02C3 (module resource ownership) are source-complete. Continue Phase 1 with V2-02D (feature-level adoption).
4. Complete V2-03D persistence/recovery acceptance design and V2-04E2 configuration lifecycle plus V2-04G action authorization coverage.
5. Close the remaining V2-05/06/07 player journey, UI/accessibility and setup-wizard slices.
6. Only then expand the gameplay verticals in V2-08 through V2-27 in dependency order.
7. Keep every new idea in the V2 Feature Register with dependencies, owner scope, acceptance criteria and evidence; do not improvise isolated systems.



### V2-01 continuation — Part 8 evidence pass (2026-11-12)

[Part 8 — Feature Evidence and Acceptance Baselines](PLATINUMBRIDGE_V2_01_SOURCE_AUDIT_PART_8_FEATURE_EVIDENCE_2026-11-12.md) now maps concrete source/test paths and acceptance baselines for character builds, independent skills, professions, item identity, mob profiles, survival, quests/dialogue, dungeon waves, Atlas bookmarks and spawn-village editing. The pass explicitly distinguishes progression engines from full gameplay loops, and wave challenges from instanced dungeons. V2-01 remains IN PROGRESS; all evidence is source-only and unverified. Remaining work is the full catalogue, lifecycle/service dependency trace, command/menu/NPC permission matrix, persistence failure review, Java/Bedrock and adapter matrix, and acceptance criteria for every feature.


### V2-01 consolidated remaining audit — Part 9 (2026-11-12)

[Part 9 — Consolidated Remaining Source Audit](PLATINUMBRIDGE_V2_01_SOURCE_AUDIT_PART_9_CONSOLIDATED_REMAINING_AUDIT_2026-11-12.md) consolidates lifecycle/resource ownership, actual service dependency risks, command/menu/capability routing, persistence/recovery, world ownership, platform/integration support and stale-document reconciliation. Static source audit is consolidated; V2-01's release/verification gates remain open. No build, JUnit, Paper/Bedrock runtime, deployment or live-server action was performed. The next phase after owner approval is disposable staging verification, not immediate feature expansion.


## Owner-facing roadmap crosswalk — Phase 2 (2026-11-12)

The new owner-facing 12-phase roadmap uses a simpler product-domain numbering. Its **Phase 2 — Character Progression and RPG** maps to the detailed technical roadmap's **V2-08 — Character progression and attributes**, with related work in V2-09 (combat/abilities) and V2-10 (equipment/item progression).

This does not renumber or replace the existing technical V2 phases/batches. The detailed technical plan's formal Phase 2 remains player identity/profile/onboarding; preserve its historical numbering and dependencies. The active owner-facing Phase 2 source/design work is tracked in [Phase 2 — Character Progression and RPG Source Audit](PLATINUMBRIDGE_PHASE_2_CHARACTER_PROGRESSION_RPG_AUDIT_2026-11-12.md).

The initial source inventory is complete for the main XP, skill, character-build, prestige, progression-award, profile-storage, UI/command and leaderboard foundations. Phase 2 is estimated at 15%; this is not implementation or verification progress. No build, tests, runtime, merge, deployment or live-server work is authorised by this documentation update.


### Phase 2 source audit continuation — reward-source mapping (2026-11-12)

The Phase 2 audit now also covers fixed starter quest rewards, daily/weekly/monthly challenge rewards, Event Director participation XP, boss contribution calculations and staff XP/level adjustments. Quest/challenge/event XP uses `ProfileRewardTransaction`; progression movement/mob rewards use `RewardTransactionLedger`; staff adjustments use direct save-and-rollback logic. A single reward contract or explicit transaction ownership rules are still required. Phase 2 estimate is 20%, source/design only.


### Phase 2 derived-stat consumer and test-source audit (2026-11-12)

The six current derived attributes are calculated and shown in the character-build menu. No gameplay consumer was found in the inspected combat, survival, profession/gathering, ability, forge or HUD source paths; perform a repository-wide trace and design a shared stat provider before implementing effects. Existing unit-test sources cover progression rules, build arithmetic/respec/prestige, professions, leaderboards and reward transactions but have not been executed. Profession leaderboard list is hard-coded to 11 IDs while the default profession catalogue has 12. Phase 2 estimate: 25%; no build/test/runtime verification.


### Phase 2 class and progression-cap audit (2026-11-12)

No dedicated class/subclass/multiclass service or content catalogue was found in the inspected source inventory. Skill catalogue configuration is currently a list of IDs with one shared XP curve. Overall and skill levels cap while cumulative XP may continue increasing; current prestige is a one-time maximum-level milestone, not a repeatable cycle. Class framework, rich skill definitions, XP overflow and prestige policy are Phase 2 design requirements. Estimate remains 25%.


## Autonomous batch execution agreement (2026-11-12)

The phase and batch definitions above remain the canonical roadmap. The Owner has adopted a consolidated workflow: progress through dependency-ready audit/planning batches without requiring a separate “continue” prompt after each small task; group documentation updates and checkpoint at meaningful gates. Detailed sub-batch sequencing, permission boundaries, current position and exact resume point are in [Autonomous Batch Workflow and Master Checkpoint](PLATINUMBRIDGE_AUTONOMOUS_BATCH_WORKFLOW_AND_CHECKPOINT_2026-11-12.md).

Routine read-only inspection and documentation may proceed as a group. Source implementation, builds/tests, packaging, releases, merges, paid services, MineKeep/live-server/world/data changes remain separate explicit approval gates.


## Current Owner execution boundary — 2026-11-13

Continue the dependency-ordered V2 source programme from V2-01 through V2-27 on `feature/standalone-core`. The current approval is source and documentation work only. Tests may be added or updated but must not be run. Do not build, compile, run CI, package a JAR, start Paper, run Java/Bedrock clients, alter MineKeep/live server state, deploy, merge or release. Keep runtime-only acceptance gates visible and continue source work wherever possible. Stop only for a genuine Owner decision or an operation that necessarily requires user verification.



### V2-19 P13 continuation — territory, treasury and war foundations (2026-11-14)

P13 extends the existing PropertyService claim model to town and nation ownership, adds member treasury deposits and leader-only withdrawals through native EconomyService, and connects formal war state to a bounded PvP damage modifier while preserving safe-zone policy. V2-24 now has adapter-neutral durable message and transaction-authority contracts, but no concrete proxy/shared-store adapter is active. Siege/capture mechanics, concrete adapter selection, integration tests and all verification gates remain open. See [V2-19 P13](PLATINUMBRIDGE_V2_19_P13_TERRITORY_TREASURY_WAR_NETWORK_FOUNDATIONS_2026-11-14.md).
P13 now also includes a persisted five-minute siege/capture path for group-owned claims. The attacker must return to the same chunk after the timer; online defenders in the chunk restart the timer. Continuous attacker-presence tracking remains open.

### Batch V2-24 — P3 durable sync contracts (2026-11-14)

P3 adds a bounded versioned network state envelope, durable at-least-once transport contract and separate global transaction-authority contract. NetworkIdentityService now reports cross-server readiness only when explicit adapters are ready. The standalone provider remains local-only; no concrete proxy or shared-state implementation is active. Proxy target and durable shared-state strategy remain Owner decisions. See [V2-24 P3](PLATINUMBRIDGE_V2_24_P3_DURABLE_SYNC_CONTRACTS_2026-11-14.md).

> **V2-16 P6-03 checkpoint — 2026-11-14:** Added disabled-by-default configured parkour courses with ordered marker checkpoints, session-safe movement rules, profile-backed best times and weekly Trailblazer progress. No terrain generation/editor or tournament system. See [P6-03](PLATINUMBRIDGE_V2_16_P6_03_CONFIGURED_PARKOUR_COURSES_2026-11-14.md).

> **V2-16 P6-04 checkpoint — 2026-11-14:** Added disabled-by-default ordered puzzle sequence courses with bounded exact marker coordinates, session reset rules and weekly Puzzle Solver progress. Owner-built blocks only; no scripts or terrain edits. See [P6-04](PLATINUMBRIDGE_V2_16_P6_04_CONFIGURED_PUZZLE_COURSES_2026-11-14.md).
