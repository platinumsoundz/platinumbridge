# PlatinumBridge V2 — Post-setup upgrade roadmap and batch rebaseline

**Date:** 2026-11-13  
**Repository:** `platinumsoundz/PlatinumBridge`  
**Active branch:** `work/batch-14-and-source-backlog-2026-11-12`  
**Purpose:** activate the already Owner-approved V2 universal-platform roadmap after completion of the original source-only setup backlog.

## 1. What has just finished

The original Server Setup/source-hardening sequence B1–B39 is complete in source (39/39). Two additional V2-08 closeout batches were then tracked: **B40 — protected transaction executor** and **B41 — final source/readiness audit**. The current V2-08 source sequence is **B21–B41, 21/21 complete**. Across the active tracked source sequence, **B1–B41, 41/41 batches are complete**. These are separate historical workstreams; none completes the wider PlatinumBridge gameplay platform.

- B29's original blocker was resolved by B40's production source integration.
- B38 defensive category-menu routing is implemented.
- B39 focused category-routing tests are authored.
- B40 connects the owner apply workflow, journal and recovery.
- B41 audits the result and moves remaining operational hardening into V2-25/V2-27.
- Codec, journal and coordinator tests are also authored.
- No builds, Gradle tasks, tests, CI, Paper runtime, Java/Bedrock client checks, merge, release or deployment were run.
- The owner will perform the consolidated verification pass separately.

## 2. Authoritative roadmap — not a replacement plan

The Owner-approved [V2 Universal Platform Plan](PLATINUMBRIDGE_V2_UNIVERSAL_PLATFORM_PLAN.md) and [V2 Phases and Batches](PLATINUMBRIDGE_V2_PHASES_AND_BATCHES.md) remain the product and delivery authorities. This document re-baselines their status and adds the next concrete source batches; it does not create a competing roadmap or renumber historical work.

The target remains one universal, standalone, modular Paper plugin with shared services and independently configurable features. It must support different server profiles rather than being limited to one survival server.

### Product rules carried into every batch

1. The Nether Star control centre is the primary route for normal player features. Every ordinary player feature must be available without OP or staff-rank permissions. Commands are optional shortcuts, not the only way to use a player feature.
2. Staff, moderator, developer and owner actions remain separately capability-gated. Costly, destructive or irreversible actions require a clear confirmation and audit record.
3. Prefer native PlatinumBridge gameplay systems. Specialist infrastructure can remain external with optional adapters; do not add hard dependencies on overlapping gameplay plugins.
4. Every module and sub-feature needs independent controls, dependency/readiness explanations, safe defaults, permissions, persistence/recovery, performance limits and documentation.
5. Keep one authoritative profile, progression, economy, item identity, quest/objective, encounter, party, teleport and UI/HUD service where the domains overlap.
6. Java and Bedrock use the same authoritative server-side gameplay rules, with platform-appropriate input and presentation. A feature is not advertised as Bedrock-supported until it is tested.
7. The 5 Sleeves remains on hold and is excluded from the universal V2 roadmap. Preserve its prototype safely; do not expand its story, equipment, lore or profile.
8. Companion/mount/vehicle expansion from the older Batch 14 remains deferred until the Owner explicitly reactivates it. Long-term catalogue entries do not authorise starting that deferred work.
9. Lite/Pro remains undecided. No payments, licensing, feature locks or paid services without a separate Owner decision.
10. No live-server configuration, world, permission, player-data, MineKeep, merge, release or deployment changes are authorised by this roadmap.

## 3. Current V2 phase status

| Technical phase | Batches | Current status |
|---|---|---|
| Phase 0 — Scope and source baseline | V2-00–01 | V2-00 documentation baseline complete. V2-01 static source audit Parts 1–9 consolidated; individual feature-register row reconciliation and all runtime acceptance remain open. |
| Phase 1 — Universal core architecture | V2-02–04 | Partially implemented in source. V2-02A/B/C1 exist; V2-03 source contracts are complete; V2-04 has capability/API/event foundations, while configuration lifecycle and full action-route authorization remain partial. |
| Phase 2 — Player journey and interface | V2-05–07 | Substantial source work exists. V2-05A–F source complete; V2-06 has UI coordinator, interface-profile, reduced-motion and menu-safety slices with remaining UI/accessibility/Bedrock acceptance; V2-07A1–A3 spawn slices exist, while the full first-run wizard remains open. |
| Phase 3 — RPG, combat and items | V2-08–10 | Substantial foundations exist; full player journeys and shared engines remain incomplete. |
| Phase 4 — Survival, professions and creatures | V2-11–13 | Survival, profession, mob and event foundations exist; complete configurable loops and content remain. |
| Phase 5 — Quests, exploration and repeatable content | V2-14–17 | Quest, dialogue, Atlas, encounter and wave-challenge foundations exist; complete NPC, Wayfinder, instance and vanilla-loop journeys remain. |
| Phase 6 — Economy, ownership and community | V2-18–21 | Economy, marketplace, guild, party, property and community foundations exist; trade remains gated and complete social/land journeys remain. |
| Phase 7 — World operations and network | V2-22–24 | Event foundations exist; reversible world lifecycle, dynamic world systems and optional network adapters remain. |
| Phase 8 — Operations, developer ecosystem and release | V2-25–27 | Admin/diagnostics/API/content foundations exist; complete operations, public extension tooling, compatibility and release verification remain. |

**Do not assign one overall V2 completion percentage yet.** The feature register still needs individual row-level reconciliation and evidence links. A module class, menu item, config key or source file is not proof that a feature is complete.

## 4. Full V2 phases and batches

### Phase 0 — Scope reconciliation and current-source baseline

- **V2-00 — Direction, register and documentation baseline:** complete.
- **V2-01 — Full source-to-feature gap audit:** static audit consolidated in Parts 1–9; feature-by-feature register reconciliation, Java/Bedrock acceptance and runtime evidence remain open.

### Phase 1 — Universal core architecture

- **V2-02 — Module and feature architecture:** feature registry, feature-level registration, dependency graph, readiness diagnostics, module health, emergency disable and server-profile preset foundation.
- **V2-03 — Shared data, identity and migration contracts:** typed identities, schema migration, transaction IDs, store-specific recovery, import/export and recovery evidence. Source design/implementation is recorded complete; verification remains open.
- **V2-04 — Shared permissions, events, API and configuration:** complete action-level authorization, shared event/API contracts, safe configuration policies, migration and extension contracts.

### Phase 2 — Complete player journey and interface foundation

- **V2-05 — Player identity, profile and onboarding:** UUID profile lifecycle, recovery, onboarding progress, privacy and first-join/return flow. Source work A–F is complete; acceptance remains open.
- **V2-06 — Unified UI, HUD and accessibility:** menu-route completeness, one transient display owner, sidebar/bossbar/action-bar/title/tab/nameplate ownership, interface profiles, reduced motion, localization, accessible navigation, inventory safety and Java/Bedrock fallbacks.
- **V2-07 — Spawn and server setup:** interactive server-profile wizard, starter village/custom/natural spawn choices, world ownership, safe first-join/respawn, tutorial/help, optional information points and reviewable hub templates.

### Phase 3 — RPG, combat and item progression

- **V2-08 — Character progression and attributes:** XP/level curves, attributes and derived stats, skill-tree branches, prerequisites, active/passive unlocks, builds, classes/specialisations, prestige, respec, profiles and progression history.
- **V2-09 — Shared ability and combat engine:** one ability registry, costs/cooldowns/targeting/input/feedback/cancellation; melee/ranged defence and counterplay; status effects; optional magic only where it has a distinct purpose; combat tags, safe zones, PvP rules and training tools.
- **V2-10 — Equipment, item identity and crafting:** canonical item identity, rarity/affixes, equipment stats, enchantments, sockets/gems, upgrades, repair, salvage, set bonuses, transmog, loadouts, recipe discovery, crafting stations and item-conservation tests.

### Phase 4 — Survival, professions, resources and creatures

- **V2-11 — Survival and environment expansion:** independently configurable thirst, stamina, temperature, fatigue, injuries, illness, contamination, shelter, food/water safety, treatment, seasons and reversible environmental events.
- **V2-12 — Professions and living resources:** complete gathering/crafting professions, resource nodes and regeneration, crops/livestock/fishing, contracts, work orders, delivery jobs and anti-farming controls.
- **V2-13 — Mobs, ecology, bosses and loot:** mob profiles and spawn limits, elites, bosses, telegraphs, contribution/reward recovery, bestiary, creature discovery, taming and ecology.

### Phase 5 — Quests, exploration, travel and repeatable world content

- **V2-14 — Quest, dialogue and NPC framework:** objective types, quest chains, prerequisites, branching dialogue, journals, NPC services/schedules/routines and authored content templates.
- **V2-15 — Exploration, discovery and Platinum Wayfinder:** homes, warps, TPA, /back, random teleport, discovery, landmarks, waypoints, unlockable return destinations and paid safe travel through one shared teleport pipeline.
- **V2-16 — Dungeons, instances and challenge activities:** public/private instances, matchmaking, rooms, checkpoints, bosses, disconnect/restart recovery, arenas, tournaments, parkour, races, puzzles and player-created challenges.
- **V2-17 — Vanilla loop reuse and endgame content:** repeatable activities using dragon, Wither, raids, monuments, trial chambers, ancient cities, bastions, fortresses, strongholds, End Cities and other vanilla structures.

### Phase 6 — Economy, ownership and community

- **V2-18 — Economy and market completion:** wallets/banks/treasury, shops/stalls, auctions, buy/sell orders, escrow, mail/parcels, regional pricing, receipts, sinks and reconciliation.
- **V2-19 — Parties, guilds, factions, towns and nations:** durable parties, invitations/roles/chat, guild progression/treasury/storage/territory, wars, towns/nations, elections, taxes, alliances and diplomacy.
- **V2-20 — Land, housing and settlement simulation:** claims/subdivisions/trust/flags, rent/upkeep, properties/islands/guild HQs, settlement upgrades, residents, furniture, stalls and protected interactive spaces.
- **V2-21 — Social, chat and community tools:** friends, blocking, private messages, channels, noticeboards, mail, moderation reports/appeals, polls, suggestions, feedback, recruitment and optional Discord/webhooks.

### Phase 7 — World operations, events and network support

- **V2-22 — Event Director and dynamic world state:** scheduled/manual events, participation, announcements, contribution, cancellation/recovery, bosses, invasions, festivals, guild wars and temporary regional changes.
- **V2-23 — World generation and lifecycle:** world presets, resource worlds, resets, borders, protected reset zones, structures, import/export and bounded admin-confirmed world operations.
- **V2-24 — Multi-server and proxy adapters:** optional proxy identity, selectors, cross-server profiles/currency/parties/guilds/events, transfer recovery and single-server fallback.

### Phase 8 — Administration, developer ecosystem and packaging

- **V2-25 — Admin, security and operations centre:** staff tools, moderation, inspection, audit, backup/restore, rollback, diagnostics, performance monitoring, emergency shutdown, maintenance mode and optional specialist adapters.
- **V2-26 — Public API, extension framework and content packs:** stable versioned APIs, lifecycle hooks, schemas, validators, sample packs and authored NPCs/menus/items/recipes/quests/mobs/loot/skills/abilities/events/regions.
- **V2-27 — Editions, compatibility and release engineering:** revisit Lite/Pro only after a separate commercial decision; complete Paper compatibility, Java/Bedrock matrix, adapters, performance, migration, documentation and disposable-server verification.

## 5. New dependency-ordered sub-batches

The following sub-batches make the next work executable without replacing the 28-batch V2 structure.

| New sub-batch | Parent | Objective | Why it comes here |
|---|---|---|---|
| **V2-02C2** | V2-02 | Server-profile preset model and read-only preset preview. Define Survival/SMP/RPG/Town/Hardcore/Prison/Skyblock/Creative/Minigame/custom profiles as data; show module/feature dependencies and changes without applying them. | Builds on the existing feature registry and C1 readiness report. |
| **V2-02C3** | V2-02 | Audit all 33 registered modules for listener/task/service/resource ownership, startup failure cleanup, shutdown and dependency correctness. Close global-resource escape paths or document their true owner. | The static audit found no complete proof that every module resource is tracked. |
| **V2-02D** | V2-02 | Complete feature-level adoption: stable IDs, independent gates, readiness reasons, dependency impact, disabled-action routing and no unnecessary registration/work when disabled. | Makes the modular promise real across all modules, not only the migrated feature set. |
| **V2-03D** | V2-03 | Store-by-store persistence/recovery acceptance matrix and missing recovery tests for profiles, economy, marketplace, shop, trade, guild bank, Forge, property, mail and rewards. | Reuses existing typed identity/transaction contracts while preserving store-specific authorities. |
| **V2-04E2** | V2-04 | Service-owned configuration reload contracts: prepare/apply/rollback, exact affected paths, runtime verification and restart-required fallback. Keep B29's setup-only reload allowlist separate. | General config reload remains intentionally blocked; B29 does not make all settings hot-reloadable. |
| **V2-04G** | V2-04 | Complete command/menu/listener/service authorization matrix. Verify every ordinary player action works without OP/staff permissions and every staff mutation is enforced in its owning service. | Current audits cover foundations and selected paths, not every action. |
| **V2-06C3** | V2-06 | Finish one UI/HUD ownership model across transient channels and persistent surfaces without taking over external scoreboards or other plugin UI. | The existing coordinator covers key transient channels; full surface ownership and external coexistence remain. |
| **V2-06D2** | V2-06 | Complete accessibility/localization settings, reduced visual effects, readable feedback and explicit Java/Bedrock fallback per route. | Current reduced-motion slice is only a first accessibility slice. |
| **V2-06E2** | V2-06 | Complete inventory/menu safety audit: every click, drag, hotbar/offhand swap, close, death, disconnect and reopen path; ensure no item loss/duplication and no dead-end route. | B39 adds focused category availability tests; full interactive acceptance remains separate. |
| **V2-07B1** | V2-07 | First-run server setup wizard: choose profile, world ownership and spawn mode; preview module/feature changes, dependencies and player journey; require explicit confirmation before any write. | A1–A3 supply spawn primitives; wizard is still missing. |
| **V2-07B2** | V2-07 | Optional first-player journey: tutorial/help, information points, optional starter-kit policy and configurable hub/NPC templates with non-NPC alternatives. | Completes onboarding without forcing inventory changes or a specific hub layout. |
| **V2-07B3** | V2-07 | Setup export/import, profile comparison, backup/restore and safe rollback of owner-selected presets. | Makes server-profile management maintainable and reversible. |

These are planning definitions, not permission to bypass the existing verification gate or perform live-server actions.

## 6. Gameplay upgrade priorities after the foundations

Once V2-02 through V2-07 are dependency-ready, implement gameplay in coherent vertical slices:

1. **Character progression:** overall XP/levels, attributes, derived-stat consumers, branching skills, classes/specialisations, builds, prestige and clear player feedback.
2. **Movement and combat abilities:** speed/jump modifiers, enemy boosts, stamina costs/depletion, double jump, dash/roll/grapple and combat counterplay. Each must have obvious, testable effects during development, then balanced configurable defaults. All abilities need cooldowns, permission/progression checks, cancellation and region safety.
3. **Equipment and crafting:** one canonical item-instance lifecycle across rewards, shops, Forge, trade, mail, durability and collections.
4. **Survival:** optional thirst/stamina/temperature/injury/illness/medical systems with independent switches and recovery.
5. **Professions and resource loops:** each advertised profession needs a complete gather/process/craft/contract/reward journey.
6. **Mobs and encounters:** archetypes, elites, boss phases, telegraphs, loot, contribution and cleanup.
7. **Quests, NPCs and travel:** one objective engine and one safe teleport pipeline; complete Wayfinder discovery/unlock/pay/return.
8. **Dungeons and vanilla endgame loops:** full instance recovery and repeatable content around vanilla structures.
9. **Economy, social and ownership:** close the trade escrow gate, finish guild/party/social journeys and land/settlement safety.
10. **World operations, admin and developer ecosystem:** reversible events/world lifecycle, adapters, public content authoring and operational tooling.

## 7. Status and execution rules

- Source implementation, build verification, unit-test verification, Paper runtime verification, Java/Bedrock feature acceptance and release readiness are separate statuses.
- The current source-only workflow continues to author source and documentation without running builds/tests/CI. Do not silently start those verification tasks.
- Tests may be authored as part of a batch, but they must be labelled **authored, not run** until the Owner performs the consolidated verification pass.
- Do not create a JAR, publish an artifact, merge, release, deploy, install on MineKeep, alter live config/world/player data or pay for services without separate explicit approval.
- Keep the existing branch and GitHub as the source of truth.
- Every batch updates the V2 Feature Register, phase plan, evidence record and next checkpoint.
- A feature only becomes complete after its player/staff journey, configuration, permissions, persistence/recovery, performance, Java/Bedrock behaviour and acceptance evidence are all addressed.

## 8. Immediate next batch

**V2-02C2 — Server-profile preset model and read-only preset preview.**

Start by reconciling the existing module/feature registry, profile concepts and current config defaults. Define the profile schema and preview output without changing live configuration or enabling modules. The output must show every proposed module/feature change, dependency impact, world-ownership assumptions, player-facing menu effects and any unavailable/unsupported capability. Applying a preset remains a separate confirmed operation in V2-07.

This is the safest next step because it turns the existing modular architecture into something server owners can understand before the larger gameplay upgrades begin.
