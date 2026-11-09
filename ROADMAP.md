# PlatinumBridge Master Roadmap

**Status:** approved product direction; implementation not yet started against this roadmap.  
**Planning branch:** `docs/platinumbridge-blueprint-2026-11-08`  
**Rule:** status is evidence-based. Do not mark a phase complete from discussion, documentation alone, compilation alone or an unverified claim.

## Overall direction

Build one modular Paper plugin JAR that can serve multiple independent server profiles. First stabilise and modernise the existing PlatinumBridge code, then deliver reusable core services and complete gameplay vertical slices. Later, enable a separately isolated The 5 Sleeves content pack on its own server profile.

## Current project status

| Area | Status | Meaning |
|---|---|---|
| Product direction | Defined | One-JAR modular Paper platform |
| Core architecture | Designed | Service foundations and dependency order documented |
| Gameplay catalogue | Planned | Reference repositories and feature families mapped |
| HUD/UI architecture | Designed | Single coordinator and coexistence/migration plan documented |
| 5 Sleeves strategy | Designed | Optional, disabled-by-default content pack and isolated server profile |
| Existing source audit | Not complete | Needs full code/config/build/data review |
| Authoritative build | Unresolved | Gradle and Maven both present |
| Compatibility matrix | Unresolved | Current repository target differs from reported MineKeep runtime |
| Automated checks | Incomplete | Current workflow is Node-oriented and does not prove Paper build/test |
| Implementation | Not started against final plan | Existing code remains the baseline |
| Live deployment | Not authorised | Owner approval required |

## Phase 0 — Project audit and start readiness

**Goal:** understand exactly what exists before changing it.

- [ ] Inventory all Java source, resources, commands, permissions, listeners, tasks, integrations and mechanics.
- [ ] Map current features to the intended native modules; mark keep/refactor/replace/deprecate only with evidence.
- [ ] Inspect all configuration files, defaults, reload behaviour and generated files.
- [ ] Identify player data, storage formats, schema/versioning, backups and migration risks.
- [ ] Compare Gradle and Maven builds; select one authoritative build only after reproducibility testing.
- [ ] Inspect all files under `libs/`; identify provenance, version, licence, purpose and whether compile-only/runtime/bundled. Do not redistribute unclear or incompatible artefacts.
- [ ] Review tracked `server/` content and determine whether local server runtime/config/data should remain in source control. Do not delete it until ownership and purpose are confirmed.
- [ ] Resolve Paper/Minecraft/Java target using actual MineKeep constraints and a dedicated staging server.
- [ ] Audit plugin.yml hard/soft dependencies and every API reference to optional plugins.
- [ ] Inspect existing CI workflow; define correct Java/Gradle/Paper build, tests, artifacts and roadmap reporting.
- [ ] Create a clean reproducible build and record baseline warnings/failures.
- [ ] Define test server, test data, backup and rollback approach.
- [ ] Produce a source-to-module migration matrix and a reviewed Batch 1 plan.

**Exit gate:** source/build/config/data/dependency inventory complete; authoritative build and target runtime agreed; clean build reproducible; no production changes.

## Phase 1 — Stable platform foundation

**Goal:** establish reliable contracts before feature expansion.

- [ ] Bootstrap and deterministic lifecycle.
- [ ] Typed configuration, schemas, validation, migrations and settings registry.
- [ ] Module/service registry, dependency resolver and capability reporting.
- [ ] Scheduler/threading rules, lifecycle scopes and internal event bus.
- [ ] UUID player profile model and persistence repositories.
- [ ] Permission/context engine and security policy.
- [ ] Audit engine and sensitive-action controls.
- [ ] Diagnostics, structured logs and health states.
- [ ] Unit/integration test harness and compatibility test matrix.

**Exit gate:** optional dependencies absent/incompatible do not break core startup; clean startup/shutdown; migrations and backup/restore tests pass; permission and audit tests pass.

## Phase 2 — First complete gameplay vertical slice

**Goal:** prove the architecture end-to-end, not merely create empty framework classes.

Deliver one player journey:
1. Player profile is created or loaded.
2. A gameplay action produces a validated progression change.
3. A reward is calculated and granted once.
4. An item is created through the item registry.
5. UI/HUD communicates the result through the coordinator.
6. Data persists across restart.
7. Audit/diagnostics explain what happened.

**Exit gate:** repeatable staging test, restart recovery, no duplicate rewards, permission checks and documented acceptance evidence.

## Phase 3 — Economy and commerce vertical slice

- [ ] Wallet and currency definitions.
- [ ] Atomic transaction ledger and balance service.
- [ ] Reward-to-economy integration.
- [ ] Shop catalogue and buy/sell flows.
- [ ] Inventory delivery and transaction confirmation.
- [ ] Retry/idempotency and restart recovery.
- [ ] Staff inspection and audited adjustments.

**Exit gate:** interrupted/retried purchases cannot duplicate money or items; ledger reconciles with balances.

## Phase 4 — Unified UI/HUD and player systems

- [ ] UI/HUD coordinator and channel ownership.
- [ ] Sidebar, action bar, boss bar, title, tab, chat, nametag and hologram/display policies.
- [ ] Menu/session router, navigation, input validation and shared design tokens.
- [ ] Player preferences, presets, accessibility and localisation.
- [ ] Player profile, progression, attributes, skills and jobs.
- [ ] Player-facing profile, settings and progression screens.
- [ ] Java/Bedrock fallbacks tested on the actual supported client paths.

**Exit gate:** no competing writers on managed display channels; channel collision diagnostics and per-player preferences work; representative Java/Bedrock tests pass.

## Phase 5 — Core gameplay expansion

Deliver individually against the shared contracts:
- [ ] Gathering: mining, woodcutting, farming, fishing and resource regions.
- [ ] Items/equipment: rarities, stats, durability, enchantments, upgrades, sets and collections.
- [ ] Crafting: recipes, stations, professions, salvage, repair and reforging.
- [ ] Combat: weapons, abilities, cooldowns, defence, combat tags and PvP/PvE rules.
- [ ] Entities: scaling, elites, bosses, loot tables and encounter lifecycle.
- [ ] Quests/adventures: objectives, dialogue, campaigns, repeatables and exploration.
- [ ] Rewards/achievements: eligibility, history, anti-duplication and leaderboards.

## Phase 6 — Social, world and long-term systems

- [ ] Parties, friends, guilds, ranks and shared objectives.
- [ ] Player trading, escrow, auctions, shops and player businesses.
- [ ] Pets, companions and mounts.
- [ ] Dungeons, arenas, bounties, invasions and dynamic events.
- [ ] Housing, towns, claims, region rules and world profiles.
- [ ] Optional survival systems and seasonal content.
- [ ] Moderation, reports, staff notes, appeals and evidence handling.

## Phase 7 — Content packs and multi-server profiles

- [ ] Versioned server profile model.
- [ ] Namespaced content IDs and schema validation.
- [ ] Content pack loader, dependency manifest and preview/validation.
- [ ] Prove the loader with a harmless sample pack.
- [ ] Verify disabled-pack isolation on the normal Platinum profile.
- [ ] Verify separate configuration/data/backups/server identity.
- [ ] Test disable/re-enable without deleting pack-owned player data.
- [ ] Define pack update, rollback and removal/migration procedures.

## Phase 8 — The 5 Sleeves server content pack

Only after Phase 7 passes:
- [ ] Create a separate The 5 Sleeves staging server profile.
- [ ] Keep `the_5_sleeves` disabled by default in generic installations.
- [ ] Load canon-approved lore, tribes/factions, relics, weapons, creatures, bosses, exploration, quests and UI theme as namespaced content.
- [ ] Validate all content against established canon and approved source documents.
- [ ] Test that normal Platinum server has no Sleeves HUD, menus, commands, mobs, items, quests, recipes or announcements.
- [ ] Test dedicated server profile, progression, backups and recovery.

## Phase 9 — Migration, hardening and stable release

- [ ] Feature-parity matrix for every plugin feature actually used.
- [ ] Data import/export and reconciliation tests.
- [ ] Performance profiling and bounded resource budgets.
- [ ] Security/permission review and abuse/exploit testing.
- [ ] Backup restore and rollback rehearsal.
- [ ] Full compatibility matrix and operator documentation.
- [ ] Release candidate review and explicit Owner approval.
- [ ] Migrate/retire old plugins one at a time only after approval.

## Non-negotiable project controls

- One deployable Paper plugin JAR; no accidental move to a standalone application or server.
- Branch-based changes and staging-first testing.
- No default-branch merge, live server edit, plugin removal or deployment without explicit Owner approval.
- No copying third-party source/assets until licence and provenance are checked.
- No cross-server data sharing by default.
- No Sleeves content enabled by default.
- No feature module may bypass shared services or directly own a competing HUD channel.
- No phase is complete without acceptance evidence and a rollback path.

## Detailed documents

- [Project Start Guide](docs/START_HERE.md)
- [Implementation Backlog](docs/IMPLEMENTATION_BACKLOG.md)
- [Decision Register](docs/DECISION_REGISTER.md)
- [Independent Platform Specification](docs/PLATINUMBRIDGE_INDEPENDENT_PLATFORM_SPEC.md)
- [Development Blueprint](docs/PLATINUMBRIDGE_BLUEPRINT.md)

## Progress reporting

Use phase statuses (Not started / In progress / Blocked / Complete) with evidence links. Do not invent completion percentages. If percentages are later used, calculate them from explicitly defined, weighted acceptance items and distinguish documentation completion from working code.