> **Checkpoint supersession — 2026-11-13:** This 2026-11-12 snapshot is retained as historical evidence. The current V1 source closeout, V2 status, branch reconciliation and verification boundary are recorded in [V1 Closeout and V2 Handover](V1_CLOSEOUT_AND_V2_HANDOVER_2026-11-13.md), [Active Work](ACTIVE_WORK.md), [V2 Phases and Batches](PLATINUMBRIDGE_V2_PHASES_AND_BATCHES.md) and [Release Readiness](RELEASE_READINESS.md). The active B1–B41 tracked source sequence is complete, including V2-08 B21–B41; V1 is the initial Platinum Survival product generation, not the entire numbered batch range. The next V2 source batch is V2-01B (feature-row reconciliation); V2-02C2 follows after that gate.

# PlatinumBridge V2 — Checkpoint 2026-11-12

**Version:** V2 — Universal Modular Platform  
**Repository:** platinumsoundz/PlatinumBridge (private)  
**Active branch:** work/batch-14-and-source-backlog-2026-11-12  
**Source baseline before V2 documentation:** f564486fb6d96e4fdb195b83f73b1e13a5fbd8ab  
**V2-00 documentation completion head before final checkpoint refresh:** f95a8b58fa5ca83299e07c68c4b75965244ec1a5  
**Checkpoint purpose:** record the Owner-approved universal product direction, feature catalogue, phase/batch roadmap and vanilla-loop expansion.

## Owner-approved direction

The Owner approved the complete universal modular platform direction presented in the 2026-11-12 brainstorm. PlatinumBridge is to become one comprehensive, modular, standalone Paper gameplay plugin, with independently configurable modules and features, shared services, server profiles, optional adapters and developer-authored content packs.

The scope includes the full feature families in the V2 Universal Platform Master Plan: core foundations; character/RPG; combat/abilities/magic; equipment/items/crafting; professions/gathering; survival/environment; mobs/bosses/ecology; quests/NPCs; exploration/travel; dungeons/arenas; economy/shops/trading; social/guilds/factions; land/protection; spawn/onboarding; events/world state; UI/accessibility; administration/security/operations; developer APIs/integrations; housing/settlements; world generation/lifecycle; multi-server support; retention/collections; and server-mode foundations.

## Explicit decisions

- One plugin JAR with internally modular systems wherever practical.
- Support multiple server modes using profiles and independently configurable features.
- Native gameplay systems are preferred; optional adapters and content packs are supported.
- Modules/features must have dependencies, permissions, configuration, readiness, persistence/recovery, performance limits and acceptance criteria.
- Nether Star remains the primary player hub; NPCs, signs, commands and physical locations are optional alternate access routes.
- Spawn can be a starter village, custom spawn or natural survival start.
- Platinum Wayfinder records biome/region discovery, allows destinations to be unlocked, then permits return travel for earned in-game currency, with separate Nether/End rules and safety checks.
- Minecraft's repeatable and dead-end loops should be expanded into quests, events, bosses, collections, contracts, regional economy and community progression. See the dedicated loop register.
- The 5 Sleeves is on hold and excluded from V2 universal requirements. Preserve existing prototype safely; do not expand it in this roadmap.
- Lite/Pro is a possible future edition model only. No commercial split, payment, licensing or feature locking is approved.
- Continue on the existing active branch; do not create a new branch or merge.
- No build/test, deployment, MineKeep installation, live configuration or data changes are authorised by this checkpoint.

## Branch/source baseline

- Active branch: work/batch-14-and-source-backlog-2026-11-12.
- Parent HEAD: f564486fb6d96e4fdb195b83f73b1e13a5fbd8ab.
- Repository is private.
- This V2 checkpoint is documentation and planning work only.
- The parent source head was already marked unverified. This documentation checkpoint does not change that evidence level.
- Historical batches and their reports remain intact. V2 phases/batches are a forward plan and do not rewrite historical batch numbering.

## New V2 documents

- docs/PLATINUMBRIDGE_V2_UNIVERSAL_PLATFORM_PLAN.md — full approved direction and feature catalogue.
- docs/PLATINUMBRIDGE_V2_FEATURE_REGISTER.md — module-level source/status index and required audit fields; detailed feature audit is V2-01.
- docs/PLATINUMBRIDGE_V2_PHASES_AND_BATCHES.md — dependency-ordered phases, batches and exit criteria.
- docs/PLATINUMBRIDGE_V2_MINECRAFT_LOOP_REGISTER.md — vanilla activity reuse and repeatable endgame opportunities.
- docs/PLATINUMBRIDGE_V2_CHECKPOINT_2026-11-12.md — this checkpoint.

## Immediate next work

1. V2-00 documentation reconciliation and cross-linking is complete for the V2 master plan, feature register, phase/batch plan, loop register, README, root roadmap, active-work handover, start guide, decision register and master gap register.
2. V2-01 source-to-feature audit is the next planned batch: reconcile every catalogue entry against actual source, registration, configuration, menus, permissions, persistence, tests and docs.
3. Continue reconciling any remaining historical documents whose future-scope statements conflict with V2, preserving historical context.
4. Keep source status separate from build/runtime/feature verification.
5. Continue only on this active branch unless the Owner explicitly changes the branch instruction.

## V2-00 completion status

- [x] Full approved feature catalogue documented.
- [x] Dependency-ordered phases and 28 forward batches documented (V2-00 through V2-27).
- [x] Module-level feature register created; detailed feature-by-feature source audit remains V2-01.
- [x] Minecraft vanilla-loop reuse register documented.
- [x] README, root roadmap, active-work handover, start guide, decision register and master gap register aligned with V2.
- [x] 5 Sleeves future-scope decision superseded: on hold and excluded from universal V2 requirements.
- [x] All work kept on the existing active branch; no merge.

## Verification and safety status

- Documentation changes only.
- No Gradle build or tests run.
- No JAR packaged or published.
- No Paper runtime started.
- No MineKeep or live server changes.
- No merge, pull request merge, deployment or release.
- No live data migration or configuration change.

This checkpoint records the approved product direction and roadmap. It does not certify implementation completeness or release readiness.


## Documentation commit trail

- V2 master plan: 50200c2ee5cb9dba5e1a7d194101ef61cf103b64
- V2 phases and batches: 7287a847bbcd47f94483bab9c8cce9d18c43c62d
- V2 Minecraft loop register: 94c8c6acb98b5c76427a69abf1ed59e98ec91e25
- V2 initial checkpoint: 7e3e63a6a1443b075e989e9ee9643781d40e2296
- V2 feature register: c5440a97d74b7145695056749485f13e2545b0c4
- README, roadmap, handover, decision and source-gap reconciliation commits are on this same branch; no merge was performed.


## V2-01 audit progress — 2026-11-12

- Source audit Part 1 committed: `docs/PLATINUMBRIDGE_V2_01_SOURCE_AUDIT_PART_1_2026-11-12.md`.
- Feature register updated with source inventory evidence and audit state.
- V2-01 remains IN PROGRESS; no feature-by-feature audit completion is claimed.
- Current audit evidence baseline: 729 tracked files, 248 main Java files, 120 JUnit test classes, 33 registered modules.
- Important finding: transitional legacy bootstrap systems remain outside the module registry; full feature isolation is not yet established.
- No build/tests, Paper runtime, MineKeep changes, branch creation or merge performed.


## V2-01 gameplay-domain audit progress — 2026-11-12

- Part 2 committed: `docs/PLATINUMBRIDGE_V2_01_SOURCE_AUDIT_PART_2_GAMEPLAY_2026-11-12.md`.
- First-pass source matrix now covers RPG progression, skills, abilities, combat, items/forge, professions, survival, mobs, quests/dialogue, dungeons, exploration/travel, economy, shops/marketplace, trade/mail, community, properties, spawn, events, vehicles, companions, cross-platform and developer content.
- 120 JUnit test classes are present in the active tree; this audit did not run them.
- V2-01 remains IN PROGRESS. Command/menu/permission route mapping, detailed persistence/recovery review, Java/Bedrock matrix, individual catalogue reconciliation and stale-document cleanup remain open.


## V2-01 command/menu/permission audit progress — 2026-11-12

- Part 3 committed: `docs/PLATINUMBRIDGE_V2_01_SOURCE_AUDIT_PART_3_COMMANDS_UI_PERMISSIONS_2026-11-12.md`.
- Found three top-level commands, a broad 31-branch /platinum subcommand router, a fail-closed named capability registry, and a very large multi-page menu router.
- Found remaining 5 Sleeves menu/command routes despite the module being disabled; keep the prototype preserved but treat those player-facing routes as out of V2 scope.
- V2-01 remains IN PROGRESS; per-action command/menu audit, permission coverage, data recovery and Java/Bedrock checks remain open.


## V2-01 persistence and integration audit progress — 2026-11-12

- Part 4 committed: `docs/PLATINUMBRIDGE_V2_01_SOURCE_AUDIT_PART_4_PERSISTENCE_INTEGRATIONS_2026-11-12.md`.
- At least 16 named stores/ledgers were inventoried. Recovery maturity varies; profiles, economy and marketplace have stronger source mechanisms, while smaller stores need standardisation.
- Atlas reward ledger requires a currency-ownership decision; do not assume it is another player wallet.
- Platform metadata helpers do not establish full Bedrock/proxy compatibility.
- V2-01 remains IN PROGRESS; full store-by-store crash/restart/concurrency evidence and per-feature reconciliation remain open.


## V2-01 module/configuration audit progress — 2026-11-12

- Part 5 committed: `docs/PLATINUMBRIDGE_V2_01_SOURCE_AUDIT_PART_5_MODULES_CONFIGURATION_2026-11-12.md`.
- All 33 registered module classes were checked for declared dependencies and configuration keys.
- 21 modules declare one or more dependencies; 12 declare none. Dependency correctness against actual service calls remains an open audit item.
- Module defaults: 30 enabled, 3 disabled (vehicles, trade, sleeves). Nested feature gates further restrict readiness.
- Current world ownership is deliberately unassigned (legacy fallback, no assignments, no feature-ownership rules).
- V2-01 remains IN PROGRESS; no build/runtime or player acceptance has been claimed.


## V2-01 vanilla-loop audit progress — 2026-11-12

- Part 6 committed: `docs/PLATINUMBRIDGE_V2_01_SOURCE_AUDIT_PART_6_VANILLA_LOOPS_2026-11-12.md`.
- Minecraft Loop Reuse Register now includes a source-status overlay.
- Confirmed generic event, encounter, quest, discovery and starter-village foundations; no complete Dragon-specific loop was confirmed in the focused source review.
- Event Director domain declarations are not proof of runtime adapters; encounter restart policy currently interrupts active encounters.
- V2-01 remains IN PROGRESS; full source-tree vanilla trigger mapping and per-loop acceptance evidence remain open.


## V2-01 NPC/social/dungeon/travel audit progress — 2026-11-12

- Part 7 committed: `docs/PLATINUMBRIDGE_V2_01_SOURCE_AUDIT_PART_7_NPC_SOCIAL_DUNGEON_TRAVEL_2026-11-12.md`.
- Five fixed spawn-village service NPCs and one small Village Guide dialogue are confirmed; a reusable NPC framework is still missing.
- CommunityService includes durable friend, party, guild, mail, moderation and teleport-request foundations.
- The gated dungeon feature is a three-wave existing-terrain challenge owned by QuestModule, not a separate isolated-instance module.
- Selected Platinum-owned teleports use a five-second interruptible countdown; Wayfinder is not complete.
- V2-01 remains IN PROGRESS; no build/test/runtime or live-server action was performed.


## V2-01 progress update — Part 8 (2026-11-12)

Added [Part 8 — Feature Evidence and Acceptance Baselines](PLATINUMBRIDGE_V2_01_SOURCE_AUDIT_PART_8_FEATURE_EVIDENCE_2026-11-12.md). Source and authored test evidence is mapped for character build/specialisation, independent skills, professions/gathering, item identity, mob profile/scaling, survival/environment, quests/dialogue, dungeon wave challenges, Atlas waypoint storage and spawn-village editing. The audit records precise limitations and implementation acceptance baselines. Character build and skill progression engines have coherent foundations; several broader verticals remain partial. Dungeon wave challenges are not represented as instanced dungeons. No tests/build/runtime were run. V2-01 remains IN PROGRESS.

**Latest documentation commit at this checkpoint refresh:** `7553a9cbd1c32b45d3dac25f154d420c0346e693` (checkpoint file commit; branch head is the commit produced by this final checkpoint refresh).


## V2-01 progress update — Part 9 consolidated remaining audit (2026-11-12)

Added [Part 9 — Consolidated Remaining Source Audit](PLATINUMBRIDGE_V2_01_SOURCE_AUDIT_PART_9_CONSOLIDATED_REMAINING_AUDIT_2026-11-12.md). The remaining static audit areas are consolidated: module lifecycle and resource ownership; declared-vs-actual dependencies; command/menu/NPC permission/readiness routing; persistence and multi-store recovery; trade gating; world feature ownership; Java/Bedrock and external adapter limits; stale historical audit reconciliation; and explicit acceptance gates.

**Status:** Static source audit consolidated; build/JUnit/Paper/Bedrock/runtime and live-server verification outstanding. V2-01 is not release-verified. No build, tests, merge, deployment, migration or MineKeep change was performed.

**Latest Part 9 audit commit:** 07971e77c20a268cec23829fa2bd2e9b58750c08.


## Owner-facing Phase 2 start — Character Progression and RPG (2026-11-12)

The Owner approved starting Phase 2 from the new owner-facing roadmap. Its detailed source/design checkpoint is [Phase 2 — Character Progression and RPG Source Audit](PLATINUMBRIDGE_PHASE_2_CHARACTER_PROGRESSION_RPG_AUDIT_2026-11-12.md).

Initial source inspection confirms overall XP/levels, 11 default skills, a six-node character build tree, three specialisations, derived-stat calculations, limited prestige, ability unlocks, event-driven awards, profession progression, player UI/commands, leaderboards and profile persistence. Important gaps include overlapping skill-XP event paths, catalogue/hook mismatch, reward-ledger readiness, hard-coded build content, non-repeatable prestige, XP cap policy, derived-stat consumer tracing and online-only leaderboards.

**Phase 2 estimate:** 15% (initial source inventory and gap identification only). No source code changes, builds, tests, runtime checks, merges, deployments, MineKeep changes or live data operations were performed. The 5 Sleeves scope remains excluded.


### Phase 2 reward-source audit continuation (2026-11-12)

The Phase 2 source pass now includes quest/challenge rewards, Event Director participation rewards, boss contribution calculation and staff XP/level adjustment routes. Multiple reward transaction owners were identified and recorded for design: `RewardTransactionLedger`, `ProfileRewardTransaction` and direct staff save/rollback. Phase 2 estimate updated to 20%. No implementation or verification work was performed.


### Phase 2 derived attributes and test-source review (2026-11-12)

The character-build menu displays six calculated derived stats, but no runtime consumer was found in the inspected combat, survival, gathering/profession, ability, forge and HUD paths. A shared stat-provider and gameplay integration contract is required. Unit-test sources exist for progression, skills, builds, professions, leaderboards and reward transactions; they have not been run. The default profession catalogue contains 12 entries but the leaderboard hard-codes 11. Phase 2 estimate updated to 25%. No code, builds, tests or runtime work.


### Phase 2 class and XP-cap findings (2026-11-12)

The inspected source inventory has no dedicated class/subclass/multiclass framework. Skills use a configurable ID list and shared curve rather than rich definitions. Level caps do not yet define what happens to cumulative XP beyond the cap; current prestige is a one-time maximum-level milestone, not a repeatable cycle. These decisions are documented in the Phase 2 audit. Estimate remains 25%.


### Phase 2 reward ownership and anti-farming update (2026-11-12)

The reward-source pass confirmed overlapping Native Skills and Profession-linked skill awards for mining, farming, foraging, fishing, fighting and enchanting. It also found that Profession Hunter does not apply the general spawner-mob exclusion, and the profession block-break path does not consult the Native Skills placed-block tracker. Custom boss entities that are also Bukkit Monsters can receive three Fighting-related reward routes; vanilla boss types are handled through the separate contribution route. Quest/challenge rewards, Guild XP, achievement grants and Event Director claims were mapped as distinct reward layers with separate ownership.

The audit now records the current reward transaction owners (`RewardTransactionLedger`, `ProfileRewardTransaction`, profile autosave/session-save, direct staff save/rollback and Guild progression), plus anti-farm gaps and a proposed shared reward-source registry. See [Phase 2 — Character Progression and RPG Source Audit](PLATINUMBRIDGE_PHASE_2_CHARACTER_PROGRESSION_RPG_AUDIT_2026-11-12.md).

**Phase 2 estimate:** 30% (source inspection and documentation only). No code changes, builds, tests, runtime, merge, deployment or MineKeep/live-server changes.


### Phase 2 XP currency and derived-stat consumer update (2026-11-12)

Vehicle race completion awards vanilla Minecraft XP through Bukkit `Player.giveExp` (default 25, configurable 1–250), while Forge upgrade costs consume Platinum XP. These are separate progression currencies and player-facing messages/configuration must label them clearly.

Additional bounded inspection found that combat uses weapon, armour-set and elemental modifiers; Survival maintains its own 0–100 stamina pool; movement abilities check the separate Agility skill and charge that stamina pool; and no CharacterBuildService-derived health, stamina, damage, defence, mining-speed or gathering-yield consumer was found in the inspected paths. The full repository-wide absence of consumers is not claimed.

**Phase 2 estimate:** 32% (source inspection and documentation only). No code changes, builds, tests, runtime, merge, deployment or MineKeep/live-server changes.


### Phase 2 dungeon reward audit update (2026-11-12)

Dungeon completion pays 50 Platinum XP per online participant through `ProfileRewardTransaction` with a unique run claim key. The accepted Dungeon Delver quest adds a separate 150 Platinum XP claim. Dungeon mobs are Bukkit Monsters and can also receive ordinary hostile-mob XP plus Hunter-linked Fighting rewards. Offline participants at final completion are skipped; no pending reward or join-time recovery path was found. The direct 50 XP claim and quest progress are separate commits, so a quest-progress save failure can leave the direct reward committed without quest progress. These behaviours and acceptance cases are recorded in the Phase 2 audit.

**Phase 2 estimate:** 34% (source inspection and documentation only). No code changes, builds, tests, runtime, merge, deployment or MineKeep/live-server changes.


### Phase 2 additional reward-source and leaderboard audit (2026-11-12)

Additional inspected reward paths:

- **Guild XP:** individual quest completion attempts +10 Guild XP and challenge completion attempts +5 Guild XP, separately from Platinum XP. Built-in daily Guild Supply Drive awards 100 Guild XP; weekly Guild Monster Hunt awards 250 Guild XP. Guild challenge progress and its Guild XP are saved together in the Community store, while quest/challenge Platinum XP and achievement grants use the player profile transaction. Cross-store partial success must be deliberately handled.
- **Companion XP:** a qualifying owner monster kill awards default 5 companion XP to the nearest active, owned tameable companion within default 12 blocks. Companion XP is stored on its ContentInstance in the player profile, with in-memory rollback if profile save fails.
- **Atlas points:** landmark discovery grants default 1 Atlas point using a durable world/profile/player/discovery claim ledger. Source explicitly separates Atlas points from global currency and shared character XP. The inspected ledger has a balance read but no spend/debit API.
- **Vanilla Minecraft XP:** vehicle race completion (default 25) and Wildlife Survey completion (default 50) call Bukkit Player.giveExp, not Platinum XP. Both save their progress before granting vanilla XP, creating a potential crash gap between save and delivery. Their current messages say only XP; the currency should be named.
- **Leaderboards:** currently live-session only (only loaded profiles supplied by caller), with a persistent privacy opt-out. Skill/profession totals use hard-coded ID lists; the profession list omits the configured enchanting profession.

**Reward architecture requirement:** keep Platinum XP, skill XP, profession XP, Guild XP, achievement points, companion XP, Atlas points, vanilla Minecraft XP and spendable economy balances as explicitly named destinations. Each needs a source owner, stacking rule, transaction/retry/rollback policy, cap and module-disabled behaviour.

**Phase 2 estimate:** 34% (source inspection and documentation only; broader reward call-site closure and design remain). No code changes, builds, tests, runtime, merge, deployment or MineKeep/live-server changes.


### Phase 2 reward-provider and legacy API audit (2026-11-12)

The legacy RewardProvider/RewardsManager pipeline is still constructed at startup and shares the durable RewardTransactionLedger used by native movement/hostile-mob progression and boss rewards. It calculates a generic reward value (base 10.0 with optional step-count multipliers) for providers; this value is not intrinsically Platinum XP. Stable transaction IDs are at-most-once: STARTED/FAILED transactions are not automatically replayed, and partial provider success requires reconciliation. The compatibility overload creates a random ID per call and is unsafe for retryable sources. No first-party provider registration was found in the inspected Platinum.java bootstrap; external registration remains unverified. LevelAPI and SkillsAPI are read-only compatibility facades.

The central reward architecture should preserve the shared durable ledger while routing each explicitly named reward destination through a source registry with stable IDs, idempotency and partial-failure recovery.



### Phase 2 native quest objectives and commerce audit (2026-11-12)

QuestService's confirmed objective triggers include: breaking logs/wood/stems; killing any player-killed Bukkit Monster; catching fish; breaking ore/ancient debris; crafting; first-time biome discovery; right-clicking a Villager; leaving a bed in morning; brushing suspicious sand/gravel; discovering a vanilla buried-treasure loot chest; plus explicit dungeon completion, unique event participation and successful Platinum Mailbox message send adapters.

A single action may advance an accepted quest, matching rotating challenge(s), and a matching Guild challenge. New anti-farm gaps: the QuestService Monster objective does not exclude spawner-created mobs, and the wood objective does not check placed-block provenance. Guild Monster Hunt and Guild Supply Drive inherit these objective rules. AdventureModule and QuestService maintain separate biome discovery records.

Merchant profession receives its default 1 XP award after successful ShopService player purchases and sales. Auto-Sell Chest, player-to-player Marketplace settlement and Guild Bank transfers do not invoke that Merchant callback in inspected paths. Property claim/furniture placement and social firsts (friend, party, guild creation) grant first-time achievements; each achievement gives 10 achievement points and a cosmetic, not Platinum XP.

**Phase 2 estimate:** 36% (source inspection and documentation only). No code changes, builds, tests, runtime, merge, deployment or MineKeep/live-server changes.


### Phase 2 progression UI and catalogue audit (2026-11-12)

The current menus expose overall Platinum XP/level, individual skill progress, character build/derived attributes, professions/active job, live-session leaderboards, quests/challenges/achievements/titles. No unified reward history, activity timeline, pending reward inbox or transaction status view was found in the inspected progression screens.

Two UI/catalogue defects were confirmed:
- Handbook text says completed quests award vanilla XP, while QuestService actually commits Platinum XP.
- Profession menu has 11 slots for 12 default professions and hides the final sorted entry (Miner). Leaderboard profession totals are separately hard-coded and omit Enchanting.

Future UI should derive from active catalogues and clearly identify reward destination, source, amount, transaction status, stacked rewards, pending/offline rewards, caps and privacy controls.

**Phase 2 estimate:** 37% (source inspection and documentation only).

### HUD and Atlas compass source audit (2026-11-12)

AtlasCommand already supports `/atlas waypoint add|list|remove|compass`. The compass subcommand directly sets the player's compass target to the saved waypoint coordinates. AtlasWaypoint is private to its owner and scoped by world and world profile; AtlasWaypointStore provides bounded persistence and a 25-waypoint per-player/per-scope limit. Configured AtlasLandmark entries are used by AtlasLandmarkListener for proximity discovery and Atlas point rewards, but the inspected Atlas listener does not offer landmark compass selection.

No shared navigation target coordinator, owner arbitration, previous-target restoration, or stop-navigation flow exists in the inspected Atlas command path. The separate player-finding/player-tracking compass feature has not yet been located; the bounded filename and Atlas-path search is not sufficient to claim it is absent. Continue tracing all compass material creation, compass target writes, menus, commands and listeners before changing behaviour.

The HUD specification now proposes a client-display-only Platinum XP bar overlay. It must never change real vanilla XP, level or progress; if safe display-only behaviour cannot be verified for the pinned Paper/client versions, retain vanilla XP display and use sidebar/action-bar fallback. Add independent player preference and Java/Bedrock compatibility acceptance tests. This is a documentation/source-audit update only; no implementation, build, test or server changes.


## Autonomous batch workflow checkpoint (2026-11-12)

The Owner requested consolidated batch execution so they do not need to say “continue” after every small task or approve routine documentation edits one by one. The operating rules and full phase/batch execution map are saved in [Autonomous Batch Workflow and Master Checkpoint](PLATINUMBRIDGE_AUTONOMOUS_BATCH_WORKFLOW_AND_CHECKPOINT_2026-11-12.md).

- Routine read-only source audits, planning, specifications and grouped documentation/index/checkpoint updates may proceed across multiple dependency-ready batches.
- Stop for meaningful owner decisions and all permission gates: source implementation, Gradle/build/test, packaging, release, merge, external cost/dependency, MineKeep/live-server/world/data changes.
- V2-00 documentation baseline is complete.
- V2-01 source audit has consolidated parts 1–9; static source audit is not runtime verification and remaining evidence gaps stay open.
- Owner-facing RPG Phase 2 remains 37% (source inspection/design only).
- 5 Sleeves remains excluded/on hold.
- Current exact resume: repository-wide compass/player-tracking source trace; verify pinned Paper display-only XP-bar support; inspect HUD config and display ownership; update the relevant audit/spec/checkpoint; then continue the remaining V2-01 source gaps.
- No implementation, build, test, merge, release, deployment or MineKeep change was performed or authorised by this checkpoint.


## Build checkpoint — V2-02A Feature Registry (2026-11-12)

The Owner explicitly authorised starting implementation. The first Phase 1 source slice adds a shared feature registry beneath the existing module lifecycle:

- New `FeatureRegistry` defines feature IDs, config paths/defaults, owner modules and feature dependencies.
- Resolver reports ENABLED, DISABLED or BLOCKED and handles missing dependencies, cycles and unavailable owners.
- `PlatinumModule.features()` is an optional declaration contract.
- `ModuleRegistry` registers and resolves feature declarations and exposes immutable status snapshots.
- `ModuleContext` can query feature availability and register a listener only when the feature is enabled.
- Focused JUnit tests have been authored for defaults, overrides, module state, dependency order, disabled/missing dependencies, cycles, invalid/duplicate declarations and immutable snapshots.

**Boundary:** existing gameplay modules have not yet migrated to this registry; existing config gates remain unchanged. CI compile/test/JAR verification is pending. No runtime gameplay, player data, economy, world, MineKeep, merge or deployment changes were made.

The consolidated V2-01 static source audit (parts 1–9) is the baseline; runtime and Java/Bedrock acceptance remain open. Next batch is V2-02B, then V2-02C, continuing through V2-03 and V2-04 toward **V2-05 — Player Identity, Profile and Onboarding** as the Owner's target for this work session. The Owner-facing RPG workstream remains separately tracked at 37%; do not confuse it with technical V2 Phase 2.


## V2-02B checkpoint — HUD and Atlas feature migration (2026-11-12)

The FeatureRegistry has been applied to two representative existing modules.

- HUD declares seven independent feature gates, preserving all existing config paths/defaults and player preference overrides.
- Disabling `hud.core` skips the shared HUD listener and repeating refresh task. Individual channels check their resolved feature state.
- Explorer declares Atlas landmark discovery and Explorer Scope, both still opt-in. Their dedicated listeners are only registered when their features resolve enabled.
- Atlas waypoint storage/commands remain unchanged. Player-tracking compass behaviour is protected and still requires a full source trace. No compass or XP-bar implementation was changed.
- Added JUnit declaration tests for the HUD and Explorer features.

Full Java 25 / Paper API compile, JUnit and JAR verification remains pending. GitHub Actions runs created for the initial commit failed before the runner started (no job steps were executed); this is not a compiler/test result. A limited JDK 21 smoke compile/run of the pure FeatureRegistry passed two dependency checks, but does not replace the project build. No MineKeep, live server, world, economy, player data, merge or release changes.


## V2-02C1 checkpoint — readiness and dependency impact

Added read-only feature readiness and dependency impact diagnostics. `/platinum modules` now lists module and feature states; `/platinum modules <module-id>` shows required modules, dependent modules, and owned feature states/reasons. The existing `admin.modules` capability remains required. No live toggle/reload or config mutation was added.

V2-02C2 remains for richer readiness/health and server-profile/first-run foundations. Full CI build/test remains unverified: GitHub Actions runs have no executed job steps (runner startup failure), and limited JDK21 smoke checks are not a substitute for the pinned Java25/Paper build.


## V2-03A checkpoint — canonical identity contract (2026-11-12)

Added a typed IdentityKey contract for player, content definition, item, content instance, world, server and server-scoped player identities. Existing systems remain authoritative and receive additive adapters. No persisted identifier formats or player data were migrated. The current model remains one player profile/character per UUID; client platform detection is not the same as cross-server identity.

Unit tests were authored and a limited local JDK21 smoke compile/run passed for player/content/item/network-player serialization. Full Java25/Paper CI remains unverified because GitHub Actions jobs fail before runner steps begin. Next: V2-03B shared schema/migration contracts, then V2-03C transaction/idempotency contracts.


## V2-03B checkpoint — shared schema migration contract

Added a reusable YAML migration chain that validates contiguous schema steps and applies migrations only in memory. The store remains responsible for safe primary/backup loading and atomic persistence. Existing PlayerProfile schema version 6, economy journal record versions and other store formats have not been changed or migrated.

Unit tests were authored. Full Java25/Paper CI remains unverified because GitHub Actions jobs fail before runner steps begin. Next: V2-03C transaction/idempotency and multi-store recovery contracts.


## V2-03C1 checkpoint — typed transaction IDs

Added the shared TransactionId contract and typed overloads for the durable reward ledger, economy journal and profile-level claim transaction. Deterministic IDs are intended for retryable real-world events and must use stable seeds; random IDs are reserved for newly created unique operations. Existing string APIs and persisted IDs remain unchanged.

Unit tests were authored and a limited JDK21 smoke compile/run passed. Full Java25/Paper CI remains unverified because GitHub Actions jobs fail before runner steps begin. Next: V2-03C2 cross-store crash/recovery boundaries and reconciliation.


## V2-03C2 checkpoint — cross-store recovery audit

Completed a source audit of Marketplace, Shop, PlayerTrade, Guild Bank, Forge, Property and profile reward workflows. The systems have different recovery boundaries; no global atomic transaction can cover Bukkit inventory, profile YAML, economy provider, audit queue and third-party plugins. Preserve per-store authority and recovery.

Key follow-ups: typed transaction IDs at service call sites; stable retry IDs instead of five-second-only duplicate guards for Guild Bank; crash/fault-injection tests for inventory markers and payment/delivery boundaries; durable Forge compensation/reconciliation state. No persisted formats or live data changed.


## V2-03C3 checkpoint — typed ID adoption

EconomyService now exposes typed TransactionId overloads while preserving existing String methods. Shop purchase and Forge debit use typed IDs that serialize to their exact previous wire formats. Marketplace settlement, Shop sale and Guild Bank retain legacy String IDs because their current formats/semantics need a deliberate compatibility path. Regression tests pin the Shop/Forge wire formats. Full Java25/Paper CI remains pending.


## V2-03C4 checkpoint — recovery test coverage

Added Shop purchase/sale ledger recovery tests across reopened ledger instances, including exact item snapshots and legal/illegal state transitions. Existing Marketplace ledger tests already cover settlement and delivery restart behaviour, reservation uniqueness and backup recovery. This does not yet simulate a full server crash across economy journal, player inventory save and item PDC marker boundaries. Tests are authored but execution remains pending.


## V2-03 phase exit

Source contracts now include IdentityKey, SchemaMigration/YamlSchemaMigrationChain and TransactionId, with safe typed ID adoption at Shop purchase and Forge debit. Store-specific crash/recovery boundaries were audited; a global transaction coordinator was rejected. Shop recovery tests are authored, Marketplace recovery tests exist. Full Java25/Paper26.1.2 verification and service-level fault injection remain open. Resume at V2-04 shared permissions, events, API and configuration.


## V2-04A checkpoint — platform contract audit

Current module/feature lifecycle and resource cleanup are strong foundations. CapabilityService is a fail-closed allowlist used by command gates, but direct permission and service-specific checks remain across the codebase. Bukkit is the event bus; GuardedEventRegistrar isolates listener failures; no stable public custom domain-event catalogue exists. Public APIs are limited to RewardProvider and legacy LevelAPI/SkillsAPI facades, with no versioned root API. ConfigSchema validates allowlisted primitive values, while service-specific settings and reload lifecycle remain fragmented. Next: V2-04B authorization/capability coverage, then versioned API/events/configuration.


## V2-04B checkpoint — capability catalogue and authorization

Added 13 domain-specific administrative capability IDs mapped to the existing `platinum.admin` node. Updated command gates while preserving current permission grants and defaults. Audited service-boundary enforcement in Community moderation, SpawnVillage, DeveloperSettings and AbilityService; Atlas permission remains unchanged. Added catalogue mapping/role separation tests. Source implementation is unverified pending Java25/Paper26.1.2 CI. No live permission grants or server state changed.


## V2-04C checkpoint — versioned public API

Added API v1.0 in `com.platinum.api.PlatinumApi`, registered through Bukkit ServicesManager after module startup and unregistered before module shutdown. It returns immutable module/feature status snapshots, feature-enabled checks, named capability checks and read-only progression snapshots. Progression access is limited to self or `admin.progression.inspect`, requires an already-loaded profile and is server-thread-only; no profile I/O or mutation is exposed. Added API contract tests and public integration guide. Existing RewardProvider, LevelAPI and SkillsAPI remain available. Source implemented; build/test verification pending. Next: V2-04D stable Bukkit custom domain events.


## V2-04D checkpoint — Bukkit domain events

Added four public synchronous Bukkit events in `com.platinum.api.event`: cancellable pre-ability activation, successful ability activation, committed quest completion and committed challenge completion. Ability checks are repeated after cancellable listeners so a listener cannot leave stale permission/eligibility state. Quest/challenge events are post-commit notifications and cannot cancel or undo rewards. Added MockBukkit contract tests. No second event bus or new dependency. Source implemented; automated verification pending. Next: V2-04E typed configuration and safe reload contracts.


## V2-04E checkpoint — typed configuration and safe reload

ConfigSchema now exposes immutable typed definitions with bounds, fallback and reload policy. Current keys and unknown keys default to RESTART_REQUIRED; LIVE or SERVICE_RELOAD must be explicitly earned after a service has a safe apply contract. ConfigurationEngine compares disk candidate to active config without mutation. Generic reload refuses changed settings rather than applying a partial config while module services retain stale startup snapshots. Added contract tests. Source implemented; automated verification pending. Next: V2-04F extension guide and compatibility acceptance.


## V2-04F checkpoint — extension guide and sample

Added a standalone example extension under `examples/platinumbridge-extension`. It discovers PlatinumApi through Bukkit ServicesManager, checks the API major version, reads module status and handles ability/quest events without internal imports. Added a developer guide covering public packages, threading, event semantics, permissions, configuration restart rules and compatibility. Added MockBukkit to Maven test scope to align with Gradle's test dependencies. No runtime dependencies or deployment changes. Source/docs implemented; automated verification pending. V2-04E feature dependency consolidation remains partial: legacy path-based parent/child policy and module-ID feature dependencies remain separate for now.


## V2-05A checkpoint — Player identity/profile/onboarding audit

Completed static source inspection of IdentityKey, PlayerProfile, PlayerProfileStore, PlayerProfileService, PlayerProfileModule and the profile menu. Existing player identity is Minecraft UUID; profile schema is 6; load/save recovery includes bounded YAML, atomic replacement and backup recovery. Existing leaderboard privacy is stored as a long statistic. No explicit first-join marker, onboarding state/version, lifecycle timestamps or general profile preference contract was confirmed. See [V2-05A audit](PLATINUMBRIDGE_V2_05_BATCH_A_PLAYER_IDENTITY_PROFILE_ONBOARDING_AUDIT_2026-11-12.md). No code, build/test or live server changes. Next: V2-05B, schema-safe lifecycle metadata and a load result that distinguishes new, existing, recovered and failed profiles.


## V2-05B checkpoint — lifecycle metadata

Profile schema 7 and explicit profile load outcomes are implemented in source. Legacy schemas 0–6 remain readable. New profile lifecycle timestamps are established on successful join, saved on session transitions, and validated on load. ProfileLoadResult distinguishes NEW, PRIMARY, BACKUP and ALREADY_LOADED. Existing load(UUID) remains compatible. Storage failure never becomes a new-player event. Tests were added but not run. No rewards/onboarding UI or profile slots. Next: V2-05C versioned idempotent onboarding state.


## V2-05C checkpoint — versioned onboarding progress

Profile schema 8 now stores an onboarding version and up to 64 validated step IDs with completion timestamps. New profiles start at contract version 1; existing saves without onboarding metadata load as version 0 and remain untouched until a step is explicitly completed. Repeated completion returns false and preserves the original timestamp. No rewards or UI. Tests added but not run. Next: V2-05D profile privacy/preferences, preserving existing leaderboard privacy.


## V2-05D checkpoint — privacy preference storage

Profile schema 9 stores a profile visibility enum (PRIVATE/PUBLIC), online-status visibility and progression visibility. Defaults are PRIVATE/hidden for new and legacy profiles. Invalid visibility values fall back to PRIVATE. Existing leaderboard privacy remains a separate unchanged counter. No public display route is enabled yet; consumers must enforce the preference before exposing data. Tests added but not run.


## V2-05E checkpoint — first-join and recovery flow

The profile module now uses one shared session loader for already-online players during enable and subsequent joins. A confirmed NEW profile receives a welcome message with the /platinum route; a BACKUP recovery receives a separate one-time recovery notice. The two notices are tracked as idempotent onboarding steps. Failed storage load sends a clear error and does not create a profile or grant anything. No forced inventory changes, GUI opening, currency, XP or starter rewards. Verification pending.


## V2-05F checkpoint — player-facing privacy controls and acceptance

Added a Profile & Privacy Settings page from My Platinum Profile. PRIVATE/PUBLIC, show-online-status and show-progression controls are persisted immediately; failed saves roll all three in-memory settings back. Public exposure is not implemented; the page explicitly describes these as controls for future public profile surfaces. First join shows a welcome only for a confirmed NEW profile; backup recovery has a distinct notice; failed storage load never creates a new profile. V2-05 source work is complete for this pass, but automated tests/build, Paper runtime, Java/Bedrock UX and MineKeep acceptance are still unverified.

> **CI note:** Latest push-triggered workflow run ID `43300688258` failed within seconds with no step summaries/log artifact exposed. Cause unclassified. Source implementation is not build-verified; manual build/test remains an approval gate.


## V2-06A checkpoint — menu routes and HUD ownership audit

Static source review counted 61 MenuPage values. The six category pages (PROGRESSION_HUB, WORLD_HUB, COMMUNITY_HUB, ECONOMY_HUB, UTILITIES_HUB and DEVELOPER_HUB) are explicitly grouped with PLAYER_HUB in one dispatcher case; there is no uncovered enum page. Updated MENU_ACTION_MATRIX count and documented category routing.

HUD source currently has two overlapping display owners: HudModule owns scoreboard/sidebar/player-nameplate state plus a separate set of owner-scoped boss bars/action-bar claims; UIService owns action-bar/title entries and priority-arbitrated boss-bar requests. These separate registries do not yet form one shared arbitration contract. HudModule also conservatively avoids replacing populated main scoreboards, which protects external scoreboard ownership but means its sidebar/nameplates may be absent for players using another scoreboard. Per-player toggles currently cover sidebar, health, player nameplates and mob tracker; interface profiles, localization and accessibility settings are not yet a complete shared preference model.

No V2-06 source implementation, build, GUI/client test, Java/Bedrock test or live-server change was made. Next: V2-06B define the canonical UI channel ownership contract and menu navigation/accessibility profile model before changing display code.


> **CI status refresh (2026-11-12 20:48 UTC):** Workflow run `43301599675` failed on both attempts (the original run and one retry) within roughly 2–3 seconds of start. GitHub exposes no step summaries or job logs for either attempt, so the failure remains unclassified; it is not evidence of a Java compilation or test failure. Do not repeatedly rerun the same job. V2-05 remains source-implemented but unverified. The next meaningful verification route is a manual Gradle `clean test build` in an available Java 25 environment, with output captured, after approval.


## V2-06B checkpoint — shared UI channel contract and caller map

Added `docs/PLATINUMBRIDGE_V2_06_BATCH_B_SHARED_UI_CONTRACT_AND_CALLER_MAP_2026-11-12.md`. Confirmed that UIService and HudModule maintain separate action-bar and boss-bar registries; UIService also owns title entries. Current caller paths found include MovementAbilityModule and MobBehaviourModule using UIService action bars; SurvivalModule using UIService event boss bars while also sending direct action bars/titles; MobProfileModule using HudModule boss bars and a direct title; BossPhaseListener and AerialTraversalModule sending direct titles/action bars. UIModule constructs UIService. The inspected QuestService feedback path is chat-based. This caller inventory is useful but not exhaustive: the full repository-wide direct display call scan is a V2-06C prerequisite. The design establishes owner-scoped transient channel requests, deterministic priority/expiry/cancellation, cleanup, feature/preference enforcement, and a strict separation between transient channels and scoreboard/nameplate surfaces. Interface profiles are proposals only; no current defaults changed. No source code, config, player data, build, runtime or live server changes in this documentation batch.

**Next:** V2-06C — finish call-site inventory and implement the shared transient-channel migration in reversible steps with focused tests.


## V2-06C1 checkpoint — owner-scoped transient UI coordinator

Added pure `UIRequestRules` arbitration and four focused tests. UIService now maintains owner-scoped ACTION_BAR and TITLE requests with priority, deterministic tie-breaking, expiry, bounded owner count and explicit owner cancellation. Existing `actionBar` and `title` methods remain legacy-owner wrappers. Boss-bar arbitration remains in UIService. Added the independent `hud.titles` feature gate. HudModule's old action-bar and boss-bar maps were removed; its public compatibility methods now delegate to UIService. Migrated known transient feedback in MovementAbilityModule, MobBehaviourModule, SurvivalModule, MobProfileModule, BossPhaseListener, AerialTraversalModule and TeleportCountdownService. The full repository-wide direct-display scan is still outstanding, so V2-06C is in progress, not complete. Persistent scoreboard/nameplate surfaces remain separate and unchanged.

**Verification:** GitHub Actions run `43307988921` failed before runner allocation (`runner_id: 0`, no steps, no runner name). Earlier push runs show the same pattern. No compile/test step ran; source remains unverified. No local Gradle build, Paper runtime, Java/Bedrock client test or MineKeep change was performed.

**Next:** V2-06C2 — complete the remaining direct display call-site inventory, migrate remaining Platinum-owned transient sends, add service-level tests for owner replacement/expiry/cleanup, then verify in an available Java 25 environment.


## V2-06C2 — shared UI coordinator hardening (in progress)

- Added an owner-indexed transient request registry for action-bar/title requests. Same-owner updates replace that owner's request; owner cleanup leaves other requests intact.
- Added bounded-capacity, expiry/fallback and owner-cleanup tests. Existing priority, recency, expiry-selection and deterministic tie-break tests remain.
- UIService uses a shared channel gate for action bars, titles and boss bars. Feature-gate disable is now checked during rendering and expiry cleanup.
- Quit and plugin shutdown clear only the channels that have active Platinum-owned requests, avoiding unnecessary clearing of unrelated transient UI.
- Boss-bar owner requests are also capped at 32 per viewer.
- Caller scan is not yet exhaustive; inspected paths include UIService/HudModule and the known movement, aerial traversal, mob behaviour/profile, survival, boss phase and teleport countdown modules.
- Tests are authored but not run. Java 25 build, Paper runtime and Java/Bedrock UX remain unverified. No live server, merge or release changes.
- Resume point: finish the full Java-source display-call scan, migrate any remaining Platinum-owned direct sends, then verify.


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


## V2-06B1 checkpoint — persistent interface profiles (2026-11-12)

- Added InterfaceProfile with CLASSIC, COMPACT, RPG, MINIMAL and ACCESSIBILITY defaults for the four existing HUD surfaces.
- Player profile schema advanced from 9 to 10. Existing profiles without the new preference default to CLASSIC; invalid values warn and fall back to CLASSIC.
- Profile & Privacy menu now lets players cycle and save the interface profile. A failed save restores the prior profile in memory.
- HudModule applies the profile only when no explicit per-player HUD toggle has been saved. Explicit toggles and server feature/config gates take precedence.
- Tests were added for default/cycle, persistence round-trip and invalid-value fallback. Per Owner instruction, no tests, build or CI were run; Paper/client acceptance is also pending.
- This is a first profile/default slice, not completion of localization, accessibility effects, Java/Bedrock-specific fallbacks or all V2-06 work.
- Next source batch: continue the UI/navigation and accessibility backlog without waiting for automated runners.


## V2-06E1 checkpoint — menu access-item hand-swap protection (2026-11-13)

- Added PlayerSwapHandItemsEvent protection: if either hand contains the tagged Platinum Menu key, the F-key swap is cancelled and the player receives a short explanation.
- Extracted the hand-swap decision into MenuItemSafetyRules for focused deterministic testing.
- Added four test cases: neither hand contains the key; key in main hand; key in offhand; both hands contain a key.
- Existing click, drag, hotbar-swap, offhand-inventory-click, drop, container-move, pickup and death-drop protections remain unchanged.
- No build, tests, CI runner, Paper runtime or client test was run. Owner will perform verification after the source batches are complete.
- No merge, release, deployment or MineKeep/live-server change.


## V2-06D1 checkpoint — reduced-motion accessibility (2026-11-13)

- Extended InterfaceProfile with a reduced-motion default. Only ACCESSIBILITY enables it; CLASSIC, COMPACT, RPG and MINIMAL preserve existing title timing.
- UIService now checks the viewer's saved interface profile before rendering a title. ACCESSIBILITY uses zero fade-in and fade-out while retaining the 1.5-second title hold; other profiles retain the existing 250ms/1.5s/500ms timings.
- Updated the profile menu explanation and added a pure regression test for all five profile defaults.
- Fallback is conservative: if profile service is unavailable, existing title timing is retained.
- This does not yet implement particle/sound reduction, localization, font scaling or Java/Bedrock-specific menu layout. Those remain open in V2-06D.
- No build, tests, CI, Paper/client runtime, merge, release, deployment or MineKeep action was performed.


## V2-07A1 checkpoint — standalone custom server spawn (2026-11-13)

- Server spawn can now be saved outside the optional spawn-village editing cuboid.
- Teleport-to-spawn no longer requires the village-builder region to be configured. The builder region still restricts blueprint operations and was not widened.
- Existing `core.spawn-village.spawn-location` settings remain the storage path for backward compatibility.
- A configured spawn requires a non-blank world name and saved X coordinate; the world must resolve at runtime.
- Existing safety checks remain: already-loaded chunk only, world border, world height, passable two-block arrival space, solid non-liquid floor and hazardous-material rejection. Teleport countdown and destination recheck remain active.
- Added source-level tests for valid and invalid configured-spawn metadata.
- No build, tests, CI, Paper runtime, Java/Bedrock client test, merge, release, deployment or MineKeep action was performed.
- V2-07 remains in progress: first-run setup wizard, spawn-mode selection, first-join/respawn flow, tutorial route, starter kits, information points, portals/server selector and reviewable NPC hub templates remain open.


## V2-07A2 checkpoint — explicit spawn modes (2026-11-13)

- Added `core.spawn-village.mode` with `WORLD_SPAWN`, `CUSTOM` and `VILLAGE_HUB`.
- `WORLD_SPAWN` is the config default and uses the player's current world's vanilla spawn, preserving natural survival starts.
- `CUSTOM` uses the separately saved custom server arrival point.
- `VILLAGE_HUB` uses the same saved arrival point with hub-specific arrival feedback.
- Missing or invalid values fall back to `WORLD_SPAWN`.
- Configured-location modes retain all existing safe-destination checks and teleport countdown/revalidation.
- Added source tests for defaults, invalid values, parsing and mode routing rules.
- This is not an interactive setup wizard and does not yet hook first join or respawn events.
- No build, tests, CI, Paper runtime, Java/Bedrock client test, merge, release, deployment or MineKeep action was performed.
- V2-07 remaining: first-run setup, first-join/respawn routing, tutorial route, starter kits, information points, optional portals/server selector and reversible NPC hub templates.


## V2-07A3 checkpoint — first-join and opt-in respawn routing (2026-11-13)

- First-time players are routed to the configured safe custom arrival point when spawn mode is `CUSTOM` or `VILLAGE_HUB`. Routing is deferred one server tick; if the player is no longer online or the target is unavailable/unsafe, the original spawn remains.
- Added independent `core.spawn-village.respawn-mode`: `WORLD_DEFAULT` preserves vanilla bed/anchor/world respawns; `SERVER_SPAWN` explicitly opts into the configured custom destination.
- Respawn routing only applies when both the respawn policy opts in and the primary spawn mode uses the configured location.
- Unsafe/unavailable custom respawn points leave Bukkit's original respawn location unchanged.
- Added source tests for first-join selection and respawn policy defaults/opt-in.
- No build, tests, CI, Paper runtime, Java/Bedrock client test, merge, release, deployment or MineKeep action was performed.
- V2-07 still needs the interactive first-run wizard, tutorial route, starter kits, information points, optional portals/server selector and reversible NPC hub templates.
