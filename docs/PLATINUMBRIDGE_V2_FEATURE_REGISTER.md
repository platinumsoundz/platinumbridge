> **Correction — 2026-12-02 (V2-01B standalone-core reconciliation, branch `feature/standalone-core` head `15ab6d21`):** the branch now registers **38 modules**, not 35 — `vitality`, `starter-kit` and `majority-sleep` were added after the 2026-11-17 count. `config.yml` still declares only 35 `core.modules.*.enabled` switches; the three new modules have no switch and default to enabled (`ModuleRegistry` defaults a missing switch to `true`). The `population` gameplay master (`core.population.enabled`) is now **true** (V1 staging), correcting the statement below that it "remains false". The **91 stable feature-ID** count (V2-02D, 21 feature-owning modules) predates the three new modules and needs a recount. See [V2-01B standalone-core reconciliation](PLATINUMBRIDGE_V2_01B_STANDALONE_RECONCILIATION_2026-12-02.md).
>
> **Current register status — 2026-11-17:** V1 is closed. The active source inventory now records 35 registered modules and **91 stable feature IDs across 21 feature-owning modules**, including the new `mobs.equipment` feature for rank-gated hostile loadouts. The original 90-ID count below is the earlier V2-02D adoption checkpoint. These counts describe source registration, not complete features. V2-02 architecture foundations are substantially source-complete; V2-03/04 and player-journey/gameplay phases remain mixed partial/source-authored work. The Owner's local Gradle clean test build passed at `c7a3d679`; Paper runtime, feature and Java/Bedrock acceptance remain open. Use [Current Project Status and V2 Roadmap](PLATINUMBRIDGE_PROJECT_STATUS_AND_V2_ROADMAP_2026-11-16.md) for the current batch-by-batch summary.

# PlatinumBridge V2 — Universal Feature Register

**Version:** V2  
**Purpose:** stable index for auditing every capability in the approved V2 catalogue against actual source and acceptance evidence.  
**Current register state:** V2-01 static source audit Parts 1–9 is consolidated. The audit inventories the active source tree, 35 registered modules, bootstrap, configuration, commands, menus, HUD, gameplay domains, persistence, integrations and lifecycle risks. V2-01B has now classified all 30 module families at an initial level and recorded confirmed source fixes. The 30-family source-row crosswalk is complete; deeper individual action/sub-feature tracing and runtime/build/Java-Bedrock acceptance remain open. V2-02C2 server-profile preset preview, V2-02C3 module resource ownership and V2-02D feature-level adoption are source-complete at the documented scope. See [V2-01B Feature Reconciliation](PLATINUMBRIDGE_V2_01B_FEATURE_RECONCILIATION_2026-11-13.md) and [V2-01B Source Package Evidence Index](PLATINUMBRIDGE_V2_01B_SOURCE_PACKAGE_EVIDENCE_2026-11-13.md) and [V2-01B Feature Crosswalk](PLATINUMBRIDGE_V2_01B_FEATURE_CROSSWALK_2026-11-13.md). V2-02C2 and V2-02C3 are complete. V2-02D is complete at module-feature scope: 90 stable feature IDs across 21 feature-owning modules, with all 35 registered module entry points reviewed. Plugin/bootstrap-owned systems remain separately documented. See [V2-02D Feature-Level Adoption](PLATINUMBRIDGE_V2_02_BATCH_D_FEATURE_LEVEL_ADOPTION_2026-11-13.md).  See [Part 1 — architecture and source inventory](PLATINUMBRIDGE_V2_01_SOURCE_AUDIT_PART_1_2026-11-12.md), [Part 2 — gameplay domains](PLATINUMBRIDGE_V2_01_SOURCE_AUDIT_PART_2_GAMEPLAY_2026-11-12.md), [Part 3 — commands/UI/permissions](PLATINUMBRIDGE_V2_01_SOURCE_AUDIT_PART_3_COMMANDS_UI_PERMISSIONS_2026-11-12.md), [Part 4 — persistence/integrations](PLATINUMBRIDGE_V2_01_SOURCE_AUDIT_PART_4_PERSISTENCE_INTEGRATIONS_2026-11-12.md) and [Part 5 — modules/configuration](PLATINUMBRIDGE_V2_01_SOURCE_AUDIT_PART_5_MODULES_CONFIGURATION_2026-11-12.md) and [Part 6 — vanilla loop reuse](PLATINUMBRIDGE_V2_01_SOURCE_AUDIT_PART_6_VANILLA_LOOPS_2026-11-12.md) and [Part 7 — NPCs, social, dungeons and travel](PLATINUMBRIDGE_V2_01_SOURCE_AUDIT_PART_7_NPC_SOCIAL_DUNGEON_TRAVEL_2026-11-12.md).

## Status definitions

- **Audit pending:** not yet individually reconciled against source, registration, configuration, UI, permissions, persistence and tests.
- **Missing:** no meaningful implementation found.
- **Partial:** a foundation exists but the complete journey is not present.
- **Implemented (unverified):** relevant source exists and is wired, but build/runtime/feature evidence is incomplete.
- **Build verified:** exact commit passed the documented clean build and automated tests.
- **Runtime verified:** exact commit passed clean Paper startup/shutdown and lifecycle checks.
- **Feature verified:** player/staff acceptance criteria passed, including important failure cases.
- **External infrastructure:** intentionally remains outside PlatinumBridge.
- **Adapter candidate:** optional integration to a specialist provider.
- **Content-pack candidate:** best supplied as data/definitions rather than core code.
- **Deferred / decision required:** requires further design or Owner decision.

A status must never be promoted based only on a class name, menu item, configuration key, README statement or successful compilation.

## Required fields for every detailed feature record

Feature ID; module; feature; source status; source paths; registration path; benchmark/reference; dependencies; configuration scope (global/module/feature/profile/world/region/player/permission/provider); implementation route (native/adapter/content pack/external/deferred); edition (undecided; do not lock features); priority; permission/capability; persistence/recovery; Java/Bedrock capability; performance limits; automated tests; manual acceptance criteria; known limitations; rollback/migration notes; evidence commit.

## Module-level register

| ID | Module / capability family | V2 catalogue coverage | Existing source baseline | V2 route | Priority | Detailed audit |
|---|---|---|---|---|---|---|
| CORE-00 | Core lifecycle, modules and profiles | Lifecycle, dependencies, readiness, presets, emergency disable | Module registry and dependency/readiness foundations exist; 35 registered modules have explicit defaults | Native | Foundation | V2-01 evidence consolidated; current bootstrap has 35 modules and 35 explicit module defaults; detailed row-level reconciliation pending |
| CORE-01 | Player identity, profiles and persistence | Profiles, privacy, schemas, migration, backups, recovery, import/export | UUID profiles and multiple hardened stores exist; full migration/restart matrix remains unverified | Native | Foundation | Pending V2-01 |
| CORE-02 | Permissions, capabilities and audit | Roles, fine-grained access, action audit and staff boundaries | Capability service, admin/moderation and audit foundations exist | Native + optional adapter | Foundation | Pending V2-01 |
| CORE-03 | Shared services and developer API | Event bus, service registry, contracts, placeholders, APIs | Several shared services and internal placeholders exist; public versioned API is a future gap | Native | Foundation | Pending V2-01 |
| CORE-04 | Configuration and diagnostics | Validation, presets, migration, dependency viewer, health and rollback | Extensive config, diagnostics and recovery foundations exist | Native | Foundation | Pending V2-01 |
| PLAYER-01 | Character, profile and progression | Levels, attributes, skills, classes, prestige, builds, ranks and leaderboards | Levels, 11 skills, professions, character-build tree, specialisations, respec/prestige foundations exist | Native | Essential | Pending V2-01 |
| COMBAT-01 | Combat and abilities | Melee/ranged, defence, abilities, magic, status, PvP and training | Combat tags/safe zones, Platinum Sword mastery, elemental and boss foundations exist; broader ability system remains partial | Native | Essential | Pending V2-01 |
| ITEM-01 | Items, equipment and crafting | Canonical identity, rarity, affixes, sockets, enchants, upgrades, repair, crafting and collections | Item identity, forge/upgrade and equipment foundations exist; broad catalogue is future scope | Native + content pack | Essential | Pending V2-01 |
| PROF-01 | Professions and gathering | Gathering/crafting jobs, nodes, resource regeneration, contracts and orders | 11 profile-backed professions and some gathering features exist; broad content loops remain partial | Native + content pack | Expansion | Pending V2-01 |
| SURV-01 | Survival and environment | Needs, injuries, illness, shelter, weather, seasons and hazards | Thirst, stamina, temperature, injuries, medical treatment, Blood Moon and Acid Rain foundations exist | Native | Essential | Pending V2-01 |
| MOB-01 | Mobs, bosses and ecology | Mob levels, elites, bosses, loot, factions, taming, bestiary and ecology | Mob behaviour/difficulty, boss phase and encounter foundations exist; full authored content/loot remains partial | Native + content pack | Essential | Pending V2-01 |
| QUEST-01 | Quests and objectives | Quest types, chains, dialogue, journals, sharing and rewards | Quest/objective and reward foundations exist; full authoring and journey audit required | Native + content pack | Essential | Pending V2-01 |
| NPC-01 | NPC framework and services | Schedules, behaviours, dialogue, shops, menu links and hub roles | Spawn village and NPC-related foundations exist; full reusable NPC system requires audit | Native or adapter | Expansion | Pending V2-01 |
| WORLD-01 | Exploration and travel | Homes, warps, TPA, RTP, discovery, Wayfinder, dimension travel | Shared safe teleport countdown, property travel and Atlas/exploration foundations exist; broad travel network incomplete | Native | Essential | Pending V2-01 |
| DUNGEON-01 | Dungeons, instances and arenas | Instances, rooms, matchmaking, bosses, checkpoints and challenges | Dungeon run/encounter coordination foundations exist; full instance lifecycle remains partial | Native + content pack | Expansion | Pending V2-01 |
| ECON-01 | Economy, shops and markets | Wallet, bank, treasury, shops, auction, escrow, mail, regional pricing | Native journalled economy, shop, marketplace, mailbox, guild bank and trade foundations exist; some flows remain gated/unverified | Native | Essential | Pending V2-01 |
| SOCIAL-01 | Parties, guilds and factions | Friends, parties, guilds, clans, towns, nations, wars and alliances | Community, guild bank/progression and party/encounter foundations exist; full social journeys need audit | Native | Expansion | Pending V2-01 |
| LAND-01 | Claims, properties and protection | Claims, trust, flags, housing, rollback and staff inspection | Property/claim and protection foundations exist; full parity and cross-plugin acceptance remain | Native + adapter | Essential | Pending V2-01 |
| SPAWN-01 | Spawn, onboarding and setup | Wizard, starter village, custom spawn, natural start, NPC hubs and tutorials | Spawn village and setup foundations exist; three-mode setup experience needs audit | Native + content pack | Essential | Pending V2-01 |
| EVENT-01 | Events and world state | Scheduled/manual events, bosses, invasions, weather, festivals and dynamic state | Event Director, Blood Moon and Acid Rain foundations exist; broad event catalogue remains partial | Native + content pack | Expansion | Pending V2-01 |
| UI-01 | Menus, HUD and accessibility | Nether Star, menus, sidebar, bars, tab, nametags, holograms, themes and accessibility | Nether Star GUI and HUD coordinator foundations exist; scoreboard/tab/nameplate/hologram parity needs audit | Native + adapter | Foundation | Pending V2-01 |
| ADMIN-01 | Admin, security and operations | Staff tools, moderation, inspection, anti-exploit, backup, rollback and monitoring | Admin, moderation, audit, diagnostics and storage hardening exist; full operations suite is partial | Native + adapter | Foundation | Pending V2-01 |
| DEV-01 | APIs, extension modules and content packs | Public API, modules, schemas, validation, webhooks and developer tools | Content definition schema and internal extension foundations exist; public API/content pack tooling needs audit | Native | Expansion | Pending V2-01 |
| PROPERTY-01 | Housing and settlement simulation | Homes, islands, towns, NPC residents, furniture and community projects | Properties, furniture and settlement/community foundations exist; simulation features remain partial | Native + content pack | Expansion | Pending V2-01 |
| WORLD-02 | World generation and lifecycle | Presets, resource worlds, resets, borders, structures and import/export | Paper world APIs and selected spawn/region features exist; full world lifecycle may remain external/adapter | Native + adapter | Optional | Pending V2-01 |
| NETWORK-01 | Multi-server and proxy support | Cross-server identity, economy, groups, events and transfers | Platform identity abstraction exists; no complete networked server layer confirmed | Adapter + native contracts | Optional | Pending V2-01 |
| RETAIN-01 | Retention and collections | Login rewards, streaks, challenges, battle passes, collections and milestones | Achievement/reward/collection foundations exist; complete retention catalogue needs audit | Native + content pack | Expansion | Pending V2-01 |
| MODE-01 | Server modes and minigame foundations | Skyblock, Prison, OneBlock, factions, arenas, minigames and creative | Reusable progression/economy/arena/world foundations exist; full mode templates are future scope | Native + content pack | Expansion | Pending V2-01 |
| INTEGRATION-01 | Specialist infrastructure adapters | Permissions, protection, NPC, proxy, metrics, Discord and platform services | Some provider abstractions exist; each adapter must be separately verified | Adapter | Optional | Pending V2-01 |

## Cross-cutting registers

V2-01 must create or reconcile detailed records for:
- Every individual feature and sub-feature in the V2 Universal Platform Plan.
- Every Minecraft activity and reward loop in the V2 Minecraft Loop Reuse Register.
- Every existing menu route, command, permission and configuration toggle.
- Every persistent store, schema, migration, transaction and reward path.
- Every third-party parity item classified as native, adapter, external infrastructure or not required.
- Every Java/Bedrock capability and limitation.
- Every server profile preset and its enabled/disabled module matrix.

## Priority definitions

- **Foundation:** required to safely host other modules.
- **Essential:** part of a coherent minimum server experience.
- **Expansion:** adds substantial gameplay depth after shared foundations are ready.
- **Optional:** niche, advanced or infrastructure-dependent capability.
- Priority does not equal implementation status or edition entitlement.

## Edition field

All current records are edition-undecided. Lite/Pro is a future commercial discussion only. Do not add feature locks, licence checks, payments or paid infrastructure as part of the register audit.

## Scope exclusions and safeguards

- The 5 Sleeves is on hold and excluded from V2 universal requirements. Existing prototype code is not a reason to expand its mechanics here.
- External hosting, Java/Bedrock proxy translation, payment processing and heavy world-editing infrastructure may remain external.
- No third-party code/JAR may be copied or bundled without provenance and licence review.
- No build, test, merge, deployment or live-server action is implied by a feature-register update.


## V2-01 initial source evidence (Part 1)

Reviewed branch head: `fb02d43b740dc8f588bd5e37e89976b6fa990445`.

- 729 tracked files; 248 main Java files; 120 JUnit test classes.
- 35 modules are registered in `Platinum.onEnable()`; a registered module is not proof that all its features are complete. The 35 registered IDs now have 35 explicit `core.modules.*.enabled` defaults; `population` is explicitly true while its separate `core.population.enabled` gameplay master remains false. *(Correction 2026-12-02: superseded at branch head `15ab6d21` — 38 modules are registered; `vitality`, `starter-kit` and `majority-sleep` have no config switch and default on; `core.population.enabled` is now `true`. See the 2026-12-02 correction banner at the top of this register and [V2-01B standalone-core reconciliation](PLATINUMBRIDGE_V2_01B_STANDALONE_RECONCILIATION_2026-12-02.md).)*
- Three top-level commands are declared in `plugin.yml`: `platinum`, `menu`, `atlas`. The `/platinum` root has a broader subcommand tree that still needs a route/permission audit.
- Module registry supports dependency ordering, cycle detection, blocked reasons, disabled-module skipping and tracked resource cleanup.
- The bootstrap still starts legacy mechanics/rewards, global event registration, command/menu listeners and teleport countdown outside the registered module lifecycle. Feature isolation is therefore not yet complete.
- World-profile fallback is `legacy`; current assignments and feature-ownership rules are empty. Native feature guards require explicit Platinum ownership.
- Profile storage has UUID identity, schema handling and backup recovery foundations. Economy has a journalled transaction provider and idempotency foundations. Full multi-store recovery and crash acceptance remain unverified.
- HUD has a current `HudModule`; older UI audits that say no central HUD owner exists need reconciliation.
- No dedicated registered module currently represents the complete NPC framework, dungeon/instance lifecycle, world-generation lifecycle, cross-server network layer or interactive setup wizard.
- The `sleeves` module remains registered but explicitly disabled in configuration. This is residual prototype code, not V2 scope approval.

Detailed evidence and caveats: [V2-01 Source Audit Part 1 — repository/module inventory](PLATINUMBRIDGE_V2_01_SOURCE_AUDIT_PART_1_2026-11-12.md) and [Part 2 — gameplay-domain matrix](PLATINUMBRIDGE_V2_01_SOURCE_AUDIT_PART_2_GAMEPLAY_2026-11-12.md), plus [Part 3 — commands, menus and permissions](PLATINUMBRIDGE_V2_01_SOURCE_AUDIT_PART_3_COMMANDS_UI_PERMISSIONS_2026-11-12.md), and [Part 4 — persistence, recovery and integrations](PLATINUMBRIDGE_V2_01_SOURCE_AUDIT_PART_4_PERSISTENCE_INTEGRATIONS_2026-11-12.md).


### V2-01 Part 3 evidence — commands, menus and permissions

- Three top-level commands are wired: `/platinum`, `/menu`, `/atlas`.
- The `/platinum` root has 31 first-argument branches; the YAML usage line documents only a subset.
- `PlatinumCommand` has no `onTabComplete` method; repository-wide completion provider check remains pending.
- Named `CapabilityService` is fail-closed for unknown capabilities; full command/menu/service permission coverage remains pending.
- The central `PlatinumMenu` is approximately 244 KB with a broad multi-page router. Action-by-action readiness and permission mapping remains pending.
- The V2-01B source cleanup removed the 5 Sleeves player-menu, developer-menu and `/platinum sleeves` command routes. The disabled prototype module, IDs and stored profile fields remain preserved; no player data was migrated or deleted.
- Evidence: [V2-01 Part 3](PLATINUMBRIDGE_V2_01_SOURCE_AUDIT_PART_3_COMMANDS_UI_PERMISSIONS_2026-11-12.md).


### V2-01 Part 4 evidence — persistence and integrations

- At least 16 named first-party stores/ledgers are present; data ownership and durability are not yet fully standardised.
- Profiles, economy and marketplace have comparatively strong source-level recovery foundations.
- Smaller Atlas discovery/reward stores and some shop/property ledgers use less uniform persistence mechanisms.
- AtlasRewardLedger has a separate balance/claim concept; audit whether this is non-fungible discovery score or a second spendable wallet.
- Platform identity and pack metadata helpers exist, but they do not prove Bedrock gameplay parity or a complete proxy/network layer.
- Specialist adapters remain incomplete/uncertain; plugin inventory/observation is not itself an adapter.
- Detailed evidence: [V2-01 Part 4](PLATINUMBRIDGE_V2_01_SOURCE_AUDIT_PART_4_PERSISTENCE_INTEGRATIONS_2026-11-12.md).


## V2-01 Part 5 — module and configuration evidence

- The historical 2026-11-12 Part 5 snapshot inspected 33 registered module classes. The current 2026-11-13 active-branch bootstrap re-count is 35; the two additional registrations require the same full dependency-vs-service-call and resource-ownership review.
- 21 modules declare dependencies; 12 currently declare none. Dependency declarations must be compared against real service calls before treating the graph as complete.
- The current configuration declares 35 module switches: 32 enabled and 3 disabled (vehicles, trade and Sleeves). Living Population's gameplay master switch remains separately disabled by default.
- Loaded modules can have their gameplay disabled independently. Adventure and mob gameplay are examples; dungeons and flight are also separately gated.
- World profile fallback is legacy; assignments and feature ownership are empty. The future setup wizard must guide explicit world ownership and show readiness separately from module state.
- High-value dependency review items: quests' broad dependency chain, movement's dependency on UI, marketplace's dependency on community, Forge's dependency on skills, and Trade's currently empty dependency declaration.
- The older gameplay feature map and some menu counts are stale relative to current source; use the current 60-page menu matrix and V2 audit parts as the source of truth.
- Detailed evidence: [V2-01 Part 5](PLATINUMBRIDGE_V2_01_SOURCE_AUDIT_PART_5_MODULES_CONFIGURATION_2026-11-12.md).


### V2-01 Part 6 evidence — vanilla loop reuse

- Event, encounter, quest, discovery and starter-village NPC foundations are present.
- Event Director declares 10 event kinds, but its domain service is deliberately separate from entity spawning, block changes and item rewards; runtime adapters need independent evidence.
- Generic encounter types include bosses, mini-bosses, hordes, dungeons, arenas and waves. Active encounters are interrupted on restart, not silently replayed.
- No dedicated Ender Dragon first-kill/repeat-event/egg-stewardship implementation was confirmed in the focused source files inspected.
- The Minecraft Loop Reuse Register now has a source-status overlay; planned vanilla loops remain approved roadmap content.
- Detailed evidence: [V2-01 Part 6](PLATINUMBRIDGE_V2_01_SOURCE_AUDIT_PART_6_VANILLA_LOOPS_2026-11-12.md).


### V2-01 Part 7 evidence — NPCs, social, dungeons and travel

- Five fixed spawn-village NPC roles route to current menus; there is no dedicated general NPC module.
- A small fixed Village Guide conversation uses the DialogueGraph foundation. Potential overlap exists between service-NPC interaction and the general villager dialogue listener; test and resolve before acceptance.
- CommunityService has durable friends, parties, guilds, treasury, mail, moderation and teleport-request foundations. Blocking/private chat and full faction/town lifecycle remain gaps.
- DungeonChallengeService is connected through QuestModule and supports gated Forgotten Crypt/Arena three-wave challenges in already-loaded terrain; it is not an isolated cloned-world instance engine.
- Shared five-second teleport countdown exists for selected Platinum-owned routes; Wayfinder unlock-and-paid-return is not confirmed.
- Detailed evidence: [V2-01 Part 7](PLATINUMBRIDGE_V2_01_SOURCE_AUDIT_PART_7_NPC_SOCIAL_DUNGEON_TRAVEL_2026-11-12.md).


## V2-01 Part 8 — Feature evidence and acceptance baselines (2026-11-12)

See [Part 8 — Feature Evidence](PLATINUMBRIDGE_V2_01_SOURCE_AUDIT_PART_8_FEATURE_EVIDENCE_2026-11-12.md). This pass maps concrete source and authored test evidence for character builds, skills, professions, item identity, mob profiles, survival, quests/dialogue, dungeon waves, Atlas bookmarks and spawn-village editing. It distinguishes implemented progression engines from incomplete gameplay breadth and records acceptance baselines for progression, professions, item/economy workflows, mobs/survival, quests/dialogue/dungeons, exploration and spawn. All statuses remain source-only/unverified; no test execution or runtime claim is made.

**Important status corrections/clarifications:** Character build and independent skill progression have coherent implemented foundations (unverified); professions, mobs, survival, quests/dialogue, dungeons and spawn remain partial; item identity and Atlas waypoint persistence are implemented only for their narrow foundation, not the complete V2 item or Wayfinder journeys. Detailed feature-level reconciliation is still in progress.


## V2-01 Part 9 — Consolidated remaining audit (2026-11-12)

See [Part 9 — Consolidated Remaining Source Audit](PLATINUMBRIDGE_V2_01_SOURCE_AUDIT_PART_9_CONSOLIDATED_REMAINING_AUDIT_2026-11-12.md). This consolidates module lifecycle/resource ownership, service dependency risks, command/menu/capability routing, persistence and transaction recovery, world ownership, Java/Bedrock and optional integrations, stale audit reconciliation, and V2-01 acceptance gates. Static audit is consolidated, but build/JUnit/Paper/Bedrock/live-server verification remains outstanding. Do not describe V2-01 as completed or release-verified.


## Owner-facing Phase 2 — Character Progression and RPG (2026-11-12)

See [Phase 2 — Character Progression and RPG Source Audit](PLATINUMBRIDGE_PHASE_2_CHARACTER_PROGRESSION_RPG_AUDIT_2026-11-12.md).

Initial source status:
- Overall XP/level engine: implemented in source, unverified.
- Independent skill engine: implemented in source, unverified; 11 default skills.
- Character build: partial; six hard-coded nodes and three hard-coded specialisations.
- Derived attributes: calculation foundation exists; full gameplay consumer wiring still needs tracing.
- Prestige: limited maximum-level award method; no repeatable player journey established.
- Gameplay awards: partial; event hooks exist, but overlapping profession/skill award paths need resolution.
- Professions: partial; 12 default professions, active-job bonus and action-based awards.
- Leaderboards: partial; four metrics, loaded profiles only, fixed skill/profession metric catalogues.
- Player UI and commands: progression, skills, character build, professions and leaderboards have source routes.

Priority audit issues: possible duplicate skill XP from overlapping event listeners; configurable skill catalogue versus hard-coded award IDs; reward-ledger readiness not declared as a module dependency; maximum-level XP policy; attribute consumers; prestige design; offline leaderboard policy.

Phase 2 is source/design work only. No build, test or runtime status is promoted.


Phase 2 follow-up source pass also traced quest/challenge XP, Event Director participation rewards, boss contribution calculations and staff XP/level adjustments. Overall XP currently has multiple transaction owners: `RewardTransactionLedger`, `ProfileRewardTransaction` and direct staff save/rollback. Define a shared reward contract or explicit ownership boundaries and acceptance tests. Boss contribution calculation alone does not prove runtime payout wiring. Phase 2 estimate updated to 20%; all evidence remains source-only/unverified.


### Phase 2 derived-stat and test coverage update (2026-11-12)

CharacterBuildService calculates health, stamina, mining speed, gathering yield, damage and defence. The character menu displays these values. No runtime consumer was found in the inspected combat, survival, profession/gathering, ability, forge or HUD source paths; continue repository-wide search before making a definitive absence claim. Design one shared character-stat provider with named units, caps, stacking rules, safe refresh lifecycle and feature/module gates.

Test source files exist for XP curves, skills, build arithmetic/respec/prestige, professions, leaderboards and reward transactions; none were run. The default profession catalogue has 12 entries, but LeaderboardService hard-codes 11 profession IDs, so its total omits at least one default profession. Derive leaderboards from authoritative active catalogues. Phase 2 estimate: 25%, source/design only.


### Phase 2 class and catalogue findings (2026-11-12)

No dedicated class/subclass/multiclass service or definition catalogue was found in the inspected source inventory. The generic content registry supports namespaced metadata/extensions but has no CLASS or SKILL_TREE content kind and does not itself implement class progression. Skill progression currently loads a configurable ID list and one shared curve, not full versioned per-skill definitions. Maximum level caps the level display while cumulative XP can continue increasing; prestige is currently a one-time maximum-level milestone. Final overflow, prestige reset/preservation and multiclass policies remain design decisions. Phase 2 estimate remains 25%.
## Owner-approved cross-cutting feature family — Founding and Bedrock-first (2026-11-16)

Add a planned cross-cutting family spanning setup, permissions, UI, persistence/recovery and spawn/world ownership. Do not inflate the existing 90 stable feature-ID count: these are planning work packages, not registered source feature IDs.

| Work package | Planned capability | Source status |
|---|---|---|
| FND-01 | Persistent shared console/in-game setup session | Partial foundation; full shared session not present |
| FND-02 | Full server founding questionnaire and review | Limited owner wizard/profile preview exists |
| FND-03 | Safe administrative Control Catalogue | Capability registry exists; complete safe catalogue not present |
| FND-04 | Isolated Test Mode | No complete isolated test data environment verified |
| FND-05 | Shared voting service | Not found |
| FND-06 | Mixed voting authority and owner approval integration | Protected owner setup approval exists; voting policy not present |
| FND-07 | Kingdom Hub founding journey | Spawn/hub foundations exist; complete founding journey not present |
| FND-08 | Bedrock-first UI and MineKeep acceptance | Cross-platform abstractions exist; complete MineKeep Bedrock acceptance remains open |

All rows remain planned/partial until source and runtime evidence are recorded. Per-feature Java/Bedrock capability, fallback and host limitations remain required fields in the register. Detailed requirements are in [the Founding and Bedrock-First Plan](PLATINUMBRIDGE_V2_FOUNDING_SETUP_TEST_MODE_AND_BEDROCK_FIRST_PLAN_2026-11-16.md).
