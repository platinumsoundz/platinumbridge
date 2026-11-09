# PlatinumBridge — Project Start Guide

This is the handover document for resuming development after a pause. Read this before changing code.

## 1. What we are building

PlatinumBridge is one Paper plugin JAR containing an internally modular platform. It is intended to power the normal Platinum survival/RPG server and a separate future The 5 Sleeves server using the same core codebase and different server profiles/content packs.

It is **not** a standalone game, separate server application or collection of independently deployed gameplay JARs.

## 2. Owner's operating rules

- Work on a dedicated feature branch; do not commit implementation directly to the default branch.
- Read the repository documentation and relevant project rules before coding.
- Keep early work read-only until the exact task is authorised.
- Use staging and test data before any production migration.
- Do not merge, deploy, install, remove or disable live plugins, or change live server configuration without explicit Owner approval.
- Ask before making any irreversible data/schema/content change.
- Report changes, tests, limitations and rollback steps in plain language.
- Do not assume a third-party plugin JAR in the repository is installed on MineKeep.
- Do not assume code/assets can be copied merely because a public repository is accessible.

## 3. Required reading order

1. This guide.
2. Root [ROADMAP.md](../ROADMAP.md).
3. [Implementation Backlog](IMPLEMENTATION_BACKLOG.md).
4. [Decision Register](DECISION_REGISTER.md).
5. [Independent Platform Specification](PLATINUMBRIDGE_INDEPENDENT_PLATFORM_SPEC.md).
6. [Development Blueprint](PLATINUMBRIDGE_BLUEPRINT.md).
7. [Phase 0 Audit Report](PHASE_0_AUDIT_REPORT.md) — verified findings, blockers and outstanding evidence.
8. [Dependency and Source Register](DEPENDENCY_AND_SOURCE_REGISTER.md) — source inventory, adapter status and local JAR inventory.
9. [Configuration and Existing Feature Map](CONFIG_AND_FEATURE_MAP.md) — actual config coverage and gameplay behaviour.
10. [Tracked Server Tree Audit](SERVER_TREE_AUDIT.md) — exact tracked server footprint and world/runtime-data risks.
11. [Current Bootstrap and Lifecycle](CURRENT_BOOTSTRAP_AND_LIFECYCLE.md) — existing startup order and safe lifecycle target.
12. [Player Data and UI Audit](PLAYER_DATA_AND_UI_AUDIT.md) — UUID-keyed data, persistence gaps, current HUD/menu ownership and proposed safe target.
13. [Integration Capability Matrix](INTEGRATION_CAPABILITY_MATRIX.md) — actual third-party API usage, placeholder adapters, reward triggers and lifecycle risks.
14. [Gameplay Feature and Module Map](GAMEPLAY_FEATURE_AND_MODULE_MAP.md) — current mechanics, command behaviour, correctness risks and future native module boundaries.
15. [Core Foundation Implementation](CORE_FOUNDATION_IMPLEMENTATION.md) — source modules now implemented for lifecycle, player profiles and ability activation.

Use the specification for product intent and architecture; use the roadmap for phase order; use the backlog for the next concrete work package; use the decision register for constraints and unresolved choices. The audit and mapping documents record evidence; they do not themselves authorise implementation.

## 4. Current repository baseline (verified from inspected source)

The source currently contains:
- Existing Java plugin entry point `com.platinum.Platinum`.
- Managers for bridges, mechanics and rewards.
- Eight mechanics handlers covering double-jump-style movement, air dash, floor slide, grapple, combat roll, sword attack, crossbow arrow handling and movement-distance counting.
- Integration adapter source for AuraSkills, CelestCombat, DecentHolograms, EconomyShopGUI, EliteMobs, EssentialsX, HereNavy, LevelledMobs, MiningBoost, EliteMobs quests, RPGTools, SimpleSurvivalRPG, SkillTree, TreeChopper, Vault and VeinMiner.
- A menu listener, basic config saver, two PlaceholderAPI expansions and a reward-provider API.
- `build.gradle` targeting Paper API 1.20.1 and Java 21.
- `pom.xml` with a separate dependency set; it is not a complete Maven project descriptor.
- `gradle.properties` containing Forge/mod-era properties that need to be classified.
- `plugin.yml` declaring AuraSkills and PlaceholderAPI as hard dependencies.
- A tracked `server/` directory, 53 files under `libs/`, and committed `build/` outputs. Provenance, licensing, source-control suitability and runtime status remain to be audited.

Important source findings are recorded in the Phase 0 report and the source register. Not every adapter is a real API integration; several are placeholders or generic Bukkit event handlers.

## 5. Phase 0 — remaining work

### Work package 0A: repository and source inventory
- Record branch, commit, tree and clean/dirty status.
- Map each source class to commands, permissions, listeners, tasks, mechanics, integrations and user-visible behaviour.
- Inventory config/resources and identify defaults, generated files and reload semantics.
- Identify persistent data, caches, file writes and external endpoints. See the [Player Data and UI Audit](PLAYER_DATA_AND_UI_AUDIT.md) for the first source-level ownership map.
- Inspect tracked `server/` and decide what is source, test fixture, runtime state or accidental repository content. Make no deletion before approval.

### Work package 0B: build and dependency baseline
- Obtain usable Gradle CI diagnostics or reproduce the build in a disposable environment.
- Compare Gradle and Maven descriptors and determine which can reproduce the existing artifact.
- Check wrapper distribution/version, Java toolchain and dependency repositories.
- Verify each local JAR's upstream source, checksum, licence, redistribution conditions and actual source usage.
- Resolve the intended Paper/Minecraft/Java target against MineKeep's supported runtime and a separate staging server. The supplied historical MineKeep log mentioned Paper 26.1.2 and Java 25; verify actual current supported versions before choosing.
- Keep both build descriptors and local JARs untouched until the audit supports a reviewed change.

### Work package 0C: architecture mapping
- Map current code to intended core services and modules.
- Identify reusable code, bugs, unsafe coupling, duplicate integrations and incomplete features.
- Map every HUD/UI writer and menu owner, including external plugin output. The source-level map is recorded in the [Player Data and UI Audit](PLAYER_DATA_AND_UI_AUDIT.md); live-server parity remains open.
- Build a feature-parity matrix from actual installed-plugin evidence, not the `libs/` folder alone.
- Map existing player data and define migration/rollback needs.
- Create a service dependency diagram and select the first vertical slice.

### Work package 0D: Phase 0 report and approval
Deliver:
1. Repository/source inventory.
2. Build/runtime report.
3. Plugin/API/dependency and licence report.
4. Data/configuration inventory and risk report.
5. HUD/UI ownership matrix.
6. Current-feature-to-native-module mapping.
7. Proposed architecture boundaries and service contracts.
8. Batch 1 implementation plan with files, tests, acceptance criteria and rollback.
9. Explicit list of unresolved Owner decisions.

Stop after producing the report. Do not start refactoring or live changes without approval.

## 6. First coding milestone after Phase 0 approval

Start with a narrow platform foundation, not a large gameplay feature:
- Correct deterministic bootstrap and lifecycle.
- Service registry/readiness and module dependency validation.
- Typed configuration schema and diagnostics.
- Minimal test harness.
- Preserve existing mechanics and integrations behind safe boundaries.
- Add no new player-facing gameplay until the first foundation tests pass.

Then build the first end-to-end vertical slice from profile → action → progression/reward → item → UI feedback → persistence → audit.

## 7. The 5 Sleeves boundary

The future `the_5_sleeves` pack is disabled by default. Its dedicated server gets its own server profile and data namespace. The normal Platinum server must not load or display Sleeves content. Use the shared item, quest, entity, combat, progression and UI engines; do not fork those engines. Preserve established canon and only add content sourced from Owner-approved canon.

## 8. Completion evidence

A work package is complete only when:
- Its code/documentation is on the intended branch.
- Build and tests are recorded with actual outcomes.
- Acceptance criteria are checked with evidence.
- Config/data migration impact is documented.
- Permissions and security have been reviewed.
- Performance risks are considered.
- Rollback/recovery is described.
- No unauthorised production action occurred.
