> **Historical workflow notice — superseded 2026-11-15:** This checkpoint describes a prior branch and permission state. Do not resume on the branch named below. Current work is on `feature/standalone-core` only; no new working branches are to be created. Use [Platinum Core V1 Snapshot](PLATINUM_CORE_V1_SNAPSHOT_2026-11-15.md), [Active Work](ACTIVE_WORK.md) and [Overnight Source-Build Roadmap](OVERNIGHT_BUILD_ROADMAP_2026-11-14.md) for the current source-work order and safety gates. The historical contents below are retained for audit traceability, not as current execution instructions.

# PlatinumBridge — Autonomous Batch Workflow and Master Checkpoint

**Date:** 2026-11-12  
**Repository:** platinumsoundz/PlatinumBridge  
**Branch:** `work/batch-14-and-source-backlog-2026-11-12`  
**Starting checkpoint:** `028940b2d97b1f0245ddcc235da0acb0bb806040`  
**Work mode:** consolidated source audit and planning; documentation-only changes are permitted  
**Implementation status:** not authorised by this checkpoint  
**5 Sleeves:** excluded / on hold

## 1. Working agreement

The Owner has asked to stop requiring a separate “continue” prompt after every small task. Work should proceed in planned batches and stop at meaningful checkpoints instead.

- Use the complete V2 roadmap as the master plan; do not renumber historical batches 0–19.
- Work through related audit and planning tasks consecutively, even when they span several files or modules.
- Make routine documentation/index/checkpoint updates as part of the batch. Do not ask for approval for each small documentation edit.
- Keep a single, clear record of findings, decisions, assumptions, unresolved questions, evidence and the next action.
- When a batch is complete, move to its next dependency-ready batch without waiting for another “continue” message, unless a decision gate is reached.
- Keep proposed design choices labelled as proposals. Do not silently turn unresolved choices into approved requirements.
- Group changes into meaningful commits rather than creating a commit for every tiny note.
- Preserve source evidence and historical reports; never call a source inspection a successful build or runtime test.

## 2. Permission boundaries

### May proceed within this planning workflow
- Read and inspect repository source, configuration, tests and documentation.
- Search for missing feature implementations and trace call paths.
- Compare existing behaviour with the approved feature register.
- Draft specifications, acceptance criteria, migration plans, risk registers and batch plans.
- Update documentation, indexes and checkpoints on the active work branch.
- Record recommendations and clearly marked decisions needed from the Owner.

### Stop and request explicit approval before
- Source implementation or Gradle builds/tests **outside the current Owner-authorised batch plan**. The Owner authorised starting implementation and build verification on the active work branch on 2026-11-12; this permission is scoped to planned batches and does not include live runtime changes.
- Creating or publishing release JARs.
- Merging branches or opening a merge into another branch.
- Installing/updating the plugin on MineKeep or changing any live server/world/data.
- Adding paid services, licences, hosting, external dependencies or costs.
- Making irreversible schema/data migrations, deleting player data or changing economy balances.
- Settling a material gameplay/economy/privacy decision that the Owner has not already approved.

A request to plan, audit, document or continue batches is not permission to cross these gates. No merge is authorised by this workflow.

## 3. Batch completion and checkpoint rules

Each batch is considered complete only when its stated scope has been checked against relevant source, configuration, permissions, persistence, menus/commands, tests and documentation. Record any dimension that could not be verified as an explicit gap.

Every batch record should contain:
1. Starting branch and commit.
2. Objective and included/excluded scope.
3. Source files, services and call paths inspected.
4. Findings with evidence and confidence limits.
5. Existing behaviour versus missing/partial behaviour.
6. Dependencies, risks, privacy/permission/world boundaries.
7. Acceptance criteria and test cases needed later.
8. Decisions needed from the Owner, if any.
9. Files/docs updated and resulting commit.
10. Next dependency-ready batch.

Create a checkpoint after a coherent group of batches, at a phase boundary, or before a user decision—not after every file. Keep the active-work handover short and point to detailed audit documents.

## 4. Master phase and batch execution map

The detailed definitions and acceptance requirements remain in [PLATINUMBRIDGE_V2_PHASES_AND_BATCHES.md](PLATINUMBRIDGE_V2_PHASES_AND_BATCHES.md). This map adds the intended execution order and sub-batch structure so phases can be progressed without repeated prompting.

### Phase 0 — Scope reconciliation and source baseline
**Batches:** V2-00, V2-01

- **V2-00 (complete):** confirm product direction; reconcile scope; establish feature register, Minecraft loop register, gap register and master roadmap.
- **V2-01A:** close source/module inventory and identify all registered/unregistered services, modules and entry points.
- **V2-01B:** reconcile each feature catalogue entry against source, config, menus, commands, permissions and tests.
- **V2-01C:** trace module dependencies, lifecycle, feature toggles, listener/task/resource ownership and failure isolation.
- **V2-01D:** trace persistence stores, migrations, transactions, backups, recovery and cross-store partial failures.
- **V2-01E:** trace commands, menus, NPC routes, capability checks and player journeys.
- **V2-01F:** trace Minecraft event adapters, vanilla-loop reuse, reward ownership and anti-farming.
- **V2-01G:** close Java/Bedrock, optional adapter and compatibility evidence; record runtime-only questions for a later approved staging gate.
- **V2-01H:** reconcile documentation, dead routes, stale claims and all remaining unknowns into one final audit index.

**Current position:** V2-00 is documented as complete. V2-01 has nine source-audit parts and a consolidated static audit, but its remaining evidence gaps must stay visible; it is not release-verified. The current HUD/compass follow-up is still open: locate the protected player-tracking compass behaviour across the full source tree, then verify the pinned Paper API's display-only experience-bar support. No source change, build, test or live verification is authorised here.

### Phase 1 — Universal core architecture
**Batches:** V2-02, V2-03, V2-04

- **V2-02A:** module/feature lifecycle, registration and dependency contracts.
- **V2-02B:** disabled-feature isolation, readiness diagnostics, safe disable and recovery.
- **V2-02C:** server presets, first-run configuration and module health.
- **V2-03A:** canonical player, character, item, content, world and network identities.
- **V2-03B:** schema versions, migrations, atomic writes, bounded storage and backups.
- **V2-03C:** transaction IDs, idempotency, pending delivery, rollback and import/export.
- **V2-04A:** unified permissions/capabilities across service, command, menu and NPC entry points.
- **V2-04B:** event/API/service contracts and extension lifecycle.
- **V2-04C:** configuration validation, localization, diagnostics, sample module and developer docs.

**Phase exit:** shared foundations are stable; modules can be independently disabled without orphan listeners, tasks, menus, commands or storage.

### Phase 2 — Player journey and interface
**Batches:** V2-05, V2-06, V2-07

- **V2-05A:** first join, returning player, profile settings and privacy.
- **V2-05B:** onboarding, starter guidance, protection and offline/restart recovery.
- **V2-05C:** disabled, unavailable, locked and migration feedback.
- **V2-06A:** menu route/action audit and common navigation.
- **V2-06B:** shared ownership/priority for sidebar, action bar, boss bar, title, tab, nameplate, XP bar and compass.
- **V2-06C:** Compact, Classic, RPG, Minimal and Accessibility profiles; Java/Bedrock fallbacks.
- **V2-06D:** inventory safety, menu item movement/duplication and alternative access routes.
- **V2-07A:** server setup wizard and starter-village/custom-spawn/natural-start choices.
- **V2-07B:** safe spawn/respawn, tutorial, starter kit and information points.
- **V2-07C:** configurable NPC hubs, physical menu points, signs/commands and rollback-safe world changes.

**Phase exit:** server owners can configure a coherent first-player experience and players can find every enabled feature.

### Phase 3 — RPG, combat and items
**Batches:** V2-08, V2-09, V2-10

- **V2-08A:** progression source ownership, XP currencies, curves, caps, overflow and offline reward delivery.
- **V2-08B:** shared attributes/derived-stat provider and verified gameplay consumers.
- **V2-08C:** configurable skill trees, build points, saved builds, prerequisites and respec.
- **V2-08D:** classes, specialisations, ranks, prestige and multiclass policy.
- **V2-08E:** player progression screens, reward history, pending rewards, privacy and all-time leaderboard policy.
- **V2-09A:** shared ability registry, costs, cooldowns, targeting, input and cancellation.
- **V2-09B:** melee/ranged rules, block/parry/dodge/counter, criticals and status effects.
- **V2-09C:** combat tags, safe zones, PvP, logout, contribution, protection and training.
- **V2-10A:** canonical item IDs, metadata validation, rarity, affixes and item levels.
- **V2-10B:** enchantments, sockets, reforging, evolution, repair, durability and salvage.
- **V2-10C:** sets, binding, transmog, loadouts, recipes, stations, quality and inventory conservation.

**Phase exit:** progression, combat, equipment and rewards use shared services with clear ownership and testable balance rules.

**Owner-facing RPG workstream:** the separately named “Phase 2 — Character Progression and RPG” audit maps primarily to V2-08, with dependencies in V2-02/03/04 and follow-on integration in V2-09/10. Its last recorded estimate is 37%, based on source inspection and documentation only. Do not confuse this owner-facing label with technical V2 Phase 2.

### Phase 4 — Survival, professions, resources and creatures
**Batches:** V2-11, V2-12, V2-13

- **V2-11A:** stamina, thirst, temperature, injury, illness, contamination and fatigue as independent features.
- **V2-11B:** shelter, weather exposure, food freshness, water, treatment and seasonal effects.
- **V2-11C:** presets, balance, safe zones, persistence and disabled-module behaviour.
- **V2-12A:** profession catalogues, progression, recipes, stations and profession rewards.
- **V2-12B:** resource nodes, regeneration, regions and bounded gathering.
- **V2-12C:** crops, seasons, livestock, fishing species, bait, treasure and tournaments.
- **V2-12D:** contracts, work orders, delivery jobs, leaderboards and anti-farming.
- **V2-13A:** mob profiles, levels, variants, spawn rules and population limits.
- **V2-13B:** elite/boss phases, telegraphs, contribution, loot and payout recovery.
- **V2-13C:** bestiary, discovery, taming, hunting contracts, factions and ecology.

**Phase exit:** survival, gathering and creature systems share progression/reward foundations and remain independently configurable.

### Phase 5 — Quests, exploration, travel and repeatable content
**Batches:** V2-14, V2-15, V2-16, V2-17

- **V2-14A:** objective catalogue, quest chains, prerequisites, journals and history.
- **V2-14B:** branching dialogue, NPC services, routines, schedules, patrols and factions.
- **V2-14C:** authored content templates, quest sharing and safe party claims.
- **V2-15A:** homes, warps, TPA, back, random teleport, requests and safe landing.
- **V2-15B:** biome/region discovery, landmarks, maps, waypoints and journal.
- **V2-15C:** discover → record → unlock → pay earned currency to revisit, including Nether/End policies.
- **V2-15D:** party, guild, event and cross-world travel through one cancellation/refund/audit pipeline.
- **V2-16A:** instance creation, matchmaking, rooms, objectives, bosses and checkpoints.
- **V2-16B:** failure, revival, disconnect, restart and reward recovery.
- **V2-16C:** reusable challenges—arenas, tournaments, parkour, races, archery, fishing, treasure and puzzles.
- **V2-16D:** player-authored challenge definitions, moderation and reward limits.
- **V2-17A:** repeatable dragon/Wither/raid and structure-based content.
- **V2-17B:** public events, contribution, trophies, collections and regional progression.
- **V2-17C:** protect the main world; use isolated event spaces where needed and preserve vanilla rules where possible.

**Phase exit:** exploration and vanilla Minecraft activities become repeatable, rewarding journeys across worlds and dimensions.

### Phase 6 — Economy, ownership and community
**Batches:** V2-18, V2-19, V2-20, V2-21

- **V2-18A:** wallet, bank, treasury, transaction journal and currency sinks.
- **V2-18B:** NPC/player shops, stalls, auctions, orders, escrow, stock and pricing.
- **V2-18C:** mail, parcels, offline delivery, receipts, idempotency and reconciliation.
- **V2-19A:** parties, invitations, roles, leadership and chat.
- **V2-19B:** guild progression, treasury, storage, quests and territory.
- **V2-19C:** factions, towns/nations, diplomacy, wars, alliances and shared access control.
- **V2-20A:** claims, subdivisions, trust, flags, rent, taxes and rollback.
- **V2-20B:** homes, islands, guild HQs, upgrades and protected interactive spaces.
- **V2-20C:** residents/NPCs, settlement resources, reputation and community projects.
- **V2-21A:** friends, blocks, messages, channels, profiles, noticeboards and mail.
- **V2-21B:** reports, appeals, polls, voting, feedback and recruitment.
- **V2-21C:** optional Discord/webhooks, announcements, events and activity history.

**Phase exit:** currency, land and community systems share durable transactions, group identity, privacy and permissions.

### Phase 7 — World operations and network support
**Batches:** V2-22, V2-23, V2-24

- **V2-22A:** scheduled/manual events, registration, announcements and participation.
- **V2-22B:** contribution rewards, cancellation, restart recovery and event history.
- **V2-22C:** temporary regional/world-state changes (mobs, prices, resources, weather and NPC schedules).
- **V2-23A:** world presets, resource worlds, resets, borders and reset protection.
- **V2-23B:** structures, landmarks, event arenas and safe world import/export.
- **V2-23C:** bounded/asynchronous world operations, admin previews and confirmations.
- **V2-24A:** optional proxy identity, server selector and cross-server profile.
- **V2-24B:** currency, parties, guilds, events, leaderboards and messaging across servers.
- **V2-24C:** transfer recovery, moderation/audit and single-server fallback.

**Phase exit:** optional network scaling and world lifecycle operations are reliable without requiring external infrastructure for a single server.

### Phase 8 — Operations, developer ecosystem and release
**Batches:** V2-25, V2-26, V2-27

- **V2-25A:** staff tools, moderation, inspection, permissions and audit.
- **V2-25B:** backup/restore, rollback, diagnostics, health and performance monitoring.
- **V2-25C:** anti-exploit, compatibility reports, emergency disable and maintenance mode.
- **V2-26A:** stable versioned API, lifecycle hooks and service contracts.
- **V2-26B:** extension/content-pack schemas, validators and sample packs.
- **V2-26C:** developer diagnostics, dependency viewer, migration tools and documentation.
- **V2-27A:** decide whether Lite/Pro editions are actually wanted; no assumption of monetisation.
- **V2-27B:** Paper/Java compatibility, Java/Bedrock matrix, optional adapters and performance.
- **V2-27C:** disposable Paper build/test/acceptance, migration/release docs and candidate artefact.
- **V2-27D:** separate release approval before publication or any live-server installation.

**Phase exit:** a documented, verified and maintainable universal plugin with no accidental production deployment.

## 5. How work should flow from now on

1. Treat V2-01 Parts 1–9 as the consolidated static source baseline; carry unresolved compass/HUD and runtime evidence into their relevant later work packages rather than blocking all core architecture.
2. Complete V2-02B and V2-02C: migrate representative features, verify disabled-resource behaviour, and add readiness/dependency diagnostics.
3. Complete V2-03 and V2-04 in dependency order: shared identity/data/migration contracts, then capabilities/events/API/configuration.
4. Aim to reach **V2-05 — Player Identity, Profile and Onboarding** (technical Phase 2) during the current work session; do not mark a batch complete without its evidence and acceptance checks.
5. Continue the owner-facing RPG design workstream (V2-08) in coherent groups when dependencies permit; keep its separate 37% estimate distinct from technical phase numbering.
6. Keep a rolling idea backlog. Source implementation and CI build/test are authorised for the planned active-branch batches; live MineKeep deployment, merges, release publication, costs and destructive data changes remain separate approval gates.

## 6. Current saved checkpoint

- **Branch:** `work/batch-14-and-source-backlog-2026-11-12`
- **Last verified planning checkpoint:** `43e708b18a2499236b27aa2a11bd95619f2694cb`
- **V2-00:** documentation baseline complete.
- **V2-01:** static source audit parts 1–9 consolidated; runtime/build/Java-Bedrock acceptance remains open.
- **V2-02A:** shared FeatureRegistry implemented; focused tests authored.
- **V2-02B:** HUD and Atlas feature gates migrated; dedicated listener registration is feature-aware.
- **V2-02C1:** read-only feature readiness and module dependency-impact diagnostics added.
- **V2-02:** source implementation complete (V2-02A/B/C1); full CI verification pending. Server presets/first-run setup moved to V2-07A.
- **V2-03A:** typed IdentityKey contract and adapters implemented; limited JDK21 smoke check passed.
- **V2-03B:** reusable in-memory YAML schema migration chain implemented; tests authored.
- **V2-03C1:** typed TransactionId and adapters to reward ledger, economy journal and profile claim paths implemented; limited JDK21 smoke check passed.
- **Owner-facing RPG Phase 2:** 37% source-audit/design progress.
- **HUD:** native XP-bar overlay is only a proposal; real vanilla XP must remain untouched. Verify display-only Paper API before any implementation.
- **Compass:** Atlas private waypoints can set the compass target; landmarks currently have discovery but no confirmed navigation selector; player-finding compass path still needs a repository-wide trace.
- **5 Sleeves:** excluded and on hold.
- **Build/tests:** source implementation and CI build/test are now authorised for planned active-branch batches. V2-02A CI result is pending.
- **Live server:** no MineKeep installation or live changes.
- **Merges:** none authorised.

### Exact resume point

- Active branch: `work/batch-14-and-source-backlog-2026-11-12`.
- Latest source checkpoint: `c15b73a1cf281cbe4e696ba8864ecdd53c6e1141`.
- V2-05A–F: source implementation complete; build/automated verification and Java/Bedrock runtime acceptance remain open.
- V2-06A: menu-route and HUD ownership audit complete.
- V2-06B: shared transient-channel contract, known caller map and proposed interface preference model documented.
- **V2-06C1:** owner-scoped ACTION_BAR/TITLE request registry, bounded leases, owner cleanup, independent title feature gate and HudModule compatibility delegation implemented; known gameplay callers migrated. Four focused arbitration tests authored and HUD feature test updated. Not built or run.
- **Resume with V2-06C2:** finish the repository-wide direct display call-site scan, migrate remaining Platinum-owned direct sends, add service-level owner/expiry/cleanup tests and verify on Java 25. Do not remove legacy wrappers until all callers are accounted for.
- UI caller coverage is not yet exhaustive. Scoreboard/nameplate surfaces remain separate.
- CI is currently blocked before runner allocation: latest run `43307988921` has runner ID 0 and no job steps. Do not treat this as a compile/test result or repeatedly rerun identical workflows.
- Owner-facing RPG Phase 2 progress remains a separate workstream and is not the technical V2 phase numbering.

**Source implementation and CI build/test are authorised for planned active-branch batches. No merge, release publication, paid service, deployment or MineKeep/live-server change is authorised.**


## V2-06C2 checkpoint update — shared UI coordinator hardening

The V2-06C2 implementation slice now uses a dedicated owner-indexed transient request registry for action bars and titles. The registry supports same-owner replacement, owner-specific removal, bounded capacity, expiry pruning and restoration of the next eligible request. Focused tests cover those behaviours alongside priority/recency arbitration.

UIService now uses one per-channel feature/config gate for rendering and expiry cleanup. Quit and plugin shutdown clear only channels with active Platinum-owned requests rather than unconditionally clearing both action bars and titles. Boss-bar requests also receive the bounded owner limit. Known direct-display caller migration remains incomplete pending the rest of the Java-source scan.

**Verification remains pending:** tests are authored but have not been executed; no Java 25 build or Paper runtime acceptance has passed. Do not treat source implementation as a green build. No merge, release, paid service or MineKeep/live-server change is authorised.

**Exact resume:** continue V2-06C2 by completing the remaining repository-wide display-call inventory, migrating any remaining Platinum-owned transient sends, and running tests/build in an available Java 25 environment.


## V2-06C2 continuation — complete main-source scan and registry edge case (2026-11-12)

- Completed a line-level scan of all **262 Java files under src/main/java** on the active branch for direct transient display APIs and related coordinator calls.
- No additional Platinum-owned raw action-bar/title/boss-bar send sites were found outside the existing UIService coordinator and the migrated wrapper/delegation paths. The remaining matches are expected calls through UIService/HudModule ownership methods, not separate raw display implementations. Ordinary chat sendMessage feedback is intentionally outside this transient-channel migration.
- The scan also reconfirmed the known migrated paths in movement, aerial traversal, mob behaviour/profile, survival, boss phase and teleport countdown code. Scoreboard/sidebar/nameplate and vanilla XP surfaces remain separate and untouched.
- Fixed a boss-bar registry edge case: owner IDs longer than 64 characters are now rejected before a per-player request map is allocated; expired boss-bar requests are pruned before checking the 32-owner capacity, so stale requests cannot temporarily block a new owner.
- Added a ninth pure registry test proving expired owners release capacity for new requests. The suite now covers replacement, owner-isolated removal, capacity, expiry/fallback, priority, recency and deterministic tie-break behaviour.
- **Not yet complete:** service-level tests against MockBukkit, Java 25 Gradle build/test, Paper runtime, Java/Bedrock UX and live server acceptance. No merge, release or MineKeep changes.
- **Exact next step:** add service lifecycle tests for action-bar/title/boss-bar owner cleanup, feature toggles, expiry rendering and compatibility wrappers; then run `./gradlew --no-daemon clean test build` on a Java 25 runner.


## V2-06C2 service-test coverage added (2026-11-12)

Added six MockBukkit-backed UIService tests covering per-viewer owner isolation, cross-viewer owner cleanup, action-bar feature-toggle cleanup, boss-bar owner removal, the legacy compatibility owner and service shutdown/rejection after close. Together with the nine pure UIRequestRules tests, 15 focused UI tests are now authored. They have not yet been executed; a Java 25 Gradle build/test result is still required before acceptance.


## V2-06C2 test expansion (2026-11-12)

Expanded `UIServiceTest` to eight MockBukkit-backed tests. The added cases cover title owner isolation and real service expiry after the one-tick lease elapses and the coordinator's five-tick pass runs. Combined with nine pure `UIRequestRulesTest` cases, **17 focused UI tests are authored**. They remain unexecuted because the latest GitHub Actions job failed before allocating a runner (zero steps; no job log was available). Do not report a passing build.


## V2-06C2 boss-bar arbitration edge case (2026-11-12)

Corrected the no-arbitration path so it clears previous boss-bar owners before applying the 32-owner capacity check. This ensures the configured single-owner replacement behaviour still works when the registry had previously reached its limit. Added a MockBukkit test that fills the registry to capacity, disables arbitration, and confirms a replacement owner is accepted. **18 focused UI tests are now authored** (nine pure registry tests and nine UIService tests); none has been executed yet.


## V2-06C2 latest checkpoint and verification blocker (2026-11-12 22:26 UTC)

- Main-source audit is complete: all 262 `src/main/java/**/*.java` files were scanned for transient action-bar/title/boss-bar APIs and related ownership calls. No additional raw Platinum-owned transient send sites were identified beyond the central coordinator and already-migrated compatibility/delegation paths.
- Added registry edge-case coverage and corrected boss-bar no-arbitration replacement ordering.
- Current focused tests authored: **9 UIRequestRules tests + 9 UIService MockBukkit tests = 18**.
- Latest source commit: `3643db5be48bb81f5558542e3da2193f7467ad9f`.
- Latest CI run `43319877404` failed almost immediately. GitHub reports a completed failed job with no step list; the workflow never produced a Gradle log or artifacts. The preceding runs show the same pre-runner failure pattern. This is still an infrastructure/runner blocker, not a source compile/test result.
- V2-06C2 remains **source implemented, verification pending**. No successful Java 25 Gradle run, Paper runtime, Java/Bedrock client acceptance, merge, release or MineKeep change.
- **Exact resume:** run `./gradlew --no-daemon clean test build` in an available Java 25 environment; resolve any actual compile/test failures; then verify the Paper runtime before accepting V2-06C2.
