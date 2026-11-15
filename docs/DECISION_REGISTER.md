# PlatinumBridge Decision Register

This register separates confirmed product direction from technical choices that still require evidence or Owner confirmation. Update it when a decision changes; do not silently reinterpret old decisions.

> **Current V2 direction:** [Universal Platform Plan](PLATINUMBRIDGE_V2_UNIVERSAL_PLATFORM_PLAN.md) · [Feature Register](PLATINUMBRIDGE_V2_FEATURE_REGISTER.md) · [Phases and Batches](PLATINUMBRIDGE_V2_PHASES_AND_BATCHES.md) · [Minecraft Loop Reuse Register](PLATINUMBRIDGE_V2_MINECRAFT_LOOP_REGISTER.md) · [V2 Checkpoint](PLATINUMBRIDGE_V2_CHECKPOINT_2026-11-12.md). D-018 through D-028 supersede conflicting earlier future-scope decisions.

## A. Confirmed product direction

| ID | Decision | Status |
|---|---|---|
| D-001 | PlatinumBridge is one deployable Paper plugin JAR with modular internals. | Confirmed |
| D-002 | It is a Minecraft plugin, not a standalone game/server application. | Confirmed |
| D-003 | Core gameplay and administration systems should become native PlatinumBridge modules where deliberately brought into scope. | Confirmed |
| D-004 | Third-party plugins are references/adapters during migration; do not remove them before feature parity and approval. | Confirmed |
| D-005 | Build modularly around shared services and stable interfaces; avoid disconnected feature silos. | Confirmed |
| D-006 | Admin Mode and Developer Mode are separate experiences with fine-grained permissions. | Confirmed |
| D-007 | Gameplay variables and content should be easy to find, validate, preview and change in-game where safe. | Confirmed |
| D-008 | One central UI/HUD coordinator owns managed display channels; modules submit requests/contributions rather than writing competing output. | Confirmed |
| D-009 | HUD/UI design must account for current plugin output, limited screen space, priority, context, expiry, accessibility and Java/Bedrock differences. | Confirmed |
| D-010 | One shared UI/menu framework should serve all modules. | Confirmed |
| D-011 | Data-driven content packs should separate reusable engines from server/universe-specific content. | Confirmed |
| D-012 | The 5 Sleeves is a separate optional content pack/server profile, disabled by default on normal installations. | Confirmed |
| D-013 | The same compatible PlatinumBridge JAR/codebase is intended to power normal Platinum and a separate future 5 Sleeves server. | Confirmed |
| D-014 | Server profiles, worlds, economy, progression, backups and secrets are isolated by default; cross-server sharing is future opt-in. | Confirmed |
| D-015 | 5 Sleeves canon must be preserved and validated against Owner-approved source material. | Confirmed |
| D-016 | Development is branch-based and staging-first. No merge, live changes, plugin retirement or deployment without explicit Owner approval. | Confirmed |
| D-017 | One tested batch at a time with acceptance evidence, known limitations and rollback notes. | Confirmed |

## B. Architecture rules

- Modules depend on versioned service contracts, not each other's private classes or storage tables.
- Bootstrap validates dependencies and cycles before enabling modules.
- Optional integration failures must not crash unrelated core features.
- UUID is the primary player identity; usernames are mutable display metadata.
- Economy/reward/trade flows require transaction IDs and idempotency.
- Persistent state belongs in repositories with schema migrations and tested backup/restore.
- No blocking database/file I/O on the server tick thread.
- Permissions are capability-scoped; Developer does not automatically get economy/player-data/security powers.
- Content IDs are stable and namespaced; display names are translatable and may change.
- Disabled content packs are not loaded into normal player-facing surfaces; pack-owned saved data is dormant, not deleted.
- Configuration changes, player-data edits and destructive operations are distinct audited actions.
- UI/HUD channels have one coordinator/renderer, not last-writer-wins.

## C. Technical decisions still open

| ID | Decision required | Evidence required / decision gate |
|---|---|---|
| T-001 | Authoritative build system (Gradle or Maven). | Reproducible clean build, dependency comparison, wrapper and packaging audit. |
| T-002 | Target Paper/Minecraft/Java matrix. | MineKeep support, staging server and plugin API compatibility tests. |
| T-003 | Storage implementation (SQLite first, PostgreSQL-ready or existing service). | Data inventory, concurrency/backup requirements and hosting constraints. |
| T-004 | Exact module boundaries and public service API versioning. | Existing source map and first vertical-slice design. |
| T-005 | Safe reload policy per subsystem. | Lifecycle tests; restart-only for risky registries/world/content changes unless proven safe. |
| T-006 | Resource-pack delivery strategy. | Client support, Bedrock/Geyser path, hosting and asset/licence constraints. |
| T-007 | UI/HUD channel renderer implementations and per-client fallbacks. | Actual plugin configs, Java/Bedrock screenshots and staging prototypes. |
| T-008 | Whether any existing external APIs remain as long-term compatibility adapters. | Feature parity, maintenance and licensing review. |
| T-009 | Content-pack file format and signing/trust model. | Threat model, schema validation and pack-loader prototype. |
| T-010 | Multi-server identity/connectivity and any shared progression. | Separate-server operation first; explicit use case and security model before networking. |
| T-011 | Exact production migration and release process. | Staging proof, rollback rehearsal and Owner approval. |
| T-012 | Repository hygiene for tracked server runtime files and bundled JARs. | Provenance, purpose, licence and source-control review. |

## D. Constraints and non-decisions

- Paper is the intended server platform. Do not pivot to Forge/Fabric mod or standalone application without an explicit new decision.
- MineKeep's reported Paper 26.1.2 / Java 25 environment is evidence from a supplied startup log, not a permanent compatibility promise.
- The current Gradle Paper 1.20.1 / Java 21 target is not approved as the final target.
- The current Maven descriptor is not assumed to be authoritative or even reproducible.
- The presence of a JAR in `libs/` does not prove it is installed, used, licensed for redistribution or suitable to bundle.
- Public GitHub availability does not grant permission to copy code or assets. Check licence and provenance before reuse.
- The current workflow's hourly schedule is not automatically endorsed as the desired long-term cadence.
- No phase percentage should be reported without weighted acceptance criteria and evidence.
- No feature is considered complete merely because its GUI or class exists.

## E. Change control

For any decision change, record: ID, previous decision, new decision, reason, evidence, affected docs/modules/data, migration impact, approval and date. If a new decision conflicts with an earlier confirmed direction, stop and ask the Owner rather than silently choosing.
## F. First private test candidate decisions (2026-11-09)

| ID | Decision | Status |
|---|---|---|
| D-018 | The immediate milestone is a reliable private test candidate, not completion of every roadmap system. | Confirmed |
| D-019 | The Nether Star is the primary player control centre; routine player workflows should not require chat commands. | Confirmed |
| D-020 | Preserve and improve existing menu layouts. Do not replace them with unrelated menu systems. | Confirmed |
| D-021 | Implemented features should be exposed only after verification; incomplete features must be disabled or visibly marked Coming soon. | Confirmed |
| D-022 | Public player trading remains disabled until escrow is durable and restart recovery is tested. | Confirmed |
| D-023 | Forge blueprints remain disabled until transaction crash recovery and menu/permission tests pass. | Confirmed |
| D-024 | Platinum Sword and Sleeve prototype remain the only approved custom-equipment test scope; no new melee catalogue yet. | Confirmed |
| D-025 | Owner will test a private candidate on a separate server; do not deploy to MineKeep or ask Owner to set up a local clone/IDE. | Confirmed |
| D-026 | A private test handover, public release and production deployment are separate approval gates. | Confirmed |



## C. V2 Owner decisions — 2026-11-12 (supersede conflicting future-scope entries)

| ID | Decision | Status |
|---|---|---|
| D-018 | PlatinumBridge's approved long-term direction is a universal modular Paper gameplay platform for multiple Minecraft server styles, delivered as one plugin with shared services and independently configurable modules/features. | Confirmed |
| D-019 | The V2 Universal Platform Plan is the approved feature catalogue; the V2 Phases and Batches document is the forward delivery plan. Historical batches remain unchanged as implementation evidence. | Confirmed |
| D-020 | The 5 Sleeves is on hold and excluded from the universal V2 requirements. Existing prototype code may be preserved safely but is not to be expanded under this roadmap unless separately reopened. | Confirmed |
| D-021 | Prefer native gameplay systems, with optional adapters for specialist providers and content packs for developer-authored content. External infrastructure should remain external where appropriate. | Confirmed |
| D-022 | Support server profiles for Survival, SMP, RPG/MMO, towns/nations, factions, hardcore/seasonal, prison, skyblock/OneBlock, creative, minigames and custom hybrids. Profiles are presets, not separate codebases. | Confirmed |
| D-023 | Modules/features must support dependency-aware enable/disable, permissions, readiness reasons, safe persistence/recovery, performance budgets and acceptance criteria. Disabled features should not leave unnecessary listeners, tasks, menus or dead actions. | Confirmed |
| D-024 | Nether Star remains the primary player hub; NPCs, signs, commands and physical locations are optional alternative access methods. Spawn may be a starter village, custom build or natural survival start. | Confirmed |
| D-025 | Platinum Wayfinder is an approved roadmap concept: record discovered regions/biomes, allow destinations to be unlocked, then allow return travel for earned in-game currency, with distinct Nether/End progression and safety rules. | Confirmed |
| D-026 | Reuse Minecraft's vanilla structures, bosses, resources and collection loops for repeatable quests, events, contracts, progression and community activities while preserving vanilla behaviour by default. | Confirmed |
| D-027 | Lite/Pro is only a possible future edition model. Commercial split, licensing, payments and feature locks remain undecided and are not authorised for implementation. Essential survival and basic RPG should not be paywalled. | Confirmed direction; commercial details deferred |
| D-028 | Continue V2 documentation and planning on the existing active branch. No merge, deployment, MineKeep installation, live configuration/data change or release is authorised by the V2 checkpoint. | Confirmed |

**Supersession note:** D-012 through D-015 above record an earlier plan to include The 5 Sleeves as an optional profile/content pack. That future-scope decision is superseded by D-020. Historical records are retained for traceability; do not treat them as current V2 scope.


## G. Owner operating decisions — 2026-11-15

| ID | Decision | Status |
|---|---|---|
| D-029 | PlatinumBridge has one active development branch: `feature/standalone-core`. Do not create temporary feature, repair, batch or overnight branches; commit coherent approved checkpoints directly to the active branch. | Confirmed |
| D-030 | Preserve first-player owner discovery. The first logged-in/saved player may become owner under the existing resolver, and the owner can later set or change an explicit owner UUID in configuration. Do not alter this behaviour as part of the reliability repair queue. | Confirmed |
| D-031 | Overnight autonomous development may proceed through ready, approved source/test-authoring/documentation batches in dependency order, with coherent commits and one consolidated report. Build/JAR verification, live MineKeep/server operations, deployment, release, data migrations and paid services remain separately gated. | Confirmed |

