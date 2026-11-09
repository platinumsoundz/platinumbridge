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
7. [Phase 0 Audit Report](PHASE_0_AUDIT_REPORT.md) — current verified findings, blockers and outstanding evidence.

Use the specification for product intent and architecture; use the roadmap for phase order; use the backlog for the next concrete work package; use the decision register for constraints and unresolved choices. The Phase 0 report records audit evidence and does not itself authorise implementation.

## 4. Current repository baseline (verified from planning branch)

The planning branch inspected for this handover contains:
- Existing Java plugin entry point `com.platinum.Platinum`.
- Existing managers for bridges, mechanics and rewards.
- Existing movement/combat-style mechanics including back-dash, air dash, floor slide, grapple, combat roll, attack/crossbow and step counter.
- Integration adapters for multiple plugins including AuraSkills, CelestCombat, DecentHolograms, EconomyShopGUI, EliteMobs, EssentialsX, HereNavy, LevelledMobs, MiningBoost, quests, RPGTools, SimpleSurvivalRPG, SkillTree, TreeChopper, Vault and VeinMiner.
- A menu class, configuration engine, placeholder expansions and reward-provider API.
- `build.gradle` targeting Paper API 1.20.1 and Java 21.
- `pom.xml` with a separate provided-dependency set; it is not yet established as a working build.
- `gradle.properties` containing Forge/mod-era properties that need to be checked for relevance.
- `plugin.yml` declaring AuraSkills and PlaceholderAPI as hard dependencies, contrary to the intended optional-adapter architecture.
- `.github/workflows/automated-roadmap-build.yml` currently checks Node scripts if a package manifest exists; it does not invoke Gradle or run Paper plugin tests. It is scheduled hourly.
- A tracked `server/` directory and many JARs under `libs/`. Their provenance, purpose, licence, source-control suitability and runtime status must be audited. Do not delete them as part of Phase 0.

These findings are not a complete source audit and are not a statement that every listed integration currently works.

## 5. Phase 0 — exact first work package

### Work package 0A: repository inventory (read-only)
- Record branch, commit, tree and clean/dirty status.
- Inventory source packages/classes and map each to current responsibilities.
- Inventory commands, permission nodes, event listeners, scheduled tasks and plugin hooks.
- Inventory config/resources and identify defaults, generated files and reload semantics.
- Identify persistent data, caches, file writes and external endpoints.
- Inventory `libs/` by filename, checksum, source, licence, version and actual usage.
- Inspect tracked `server/` and decide what is source, test fixture, runtime state or accidental repository content. Make no deletion before approval.
- Record all third-party feature dependencies and which ones are actually present on the live server from the supplied log/config evidence.

### Work package 0B: build and runtime baseline
- Compare Gradle and Maven descriptors and determine which one can reproduce the existing artifact.
- Check wrapper distribution/version, Java toolchain and all dependency repositories.
- Run builds in a disposable workspace only after agreeing the test environment; capture exact commands and outputs.
- Select one authoritative build path and document why. Do not delete the other build definition until owner-reviewed.
- Resolve the intended Paper/Minecraft/Java target against MineKeep's supported runtime and a separate staging server. The supplied MineKeep log reported Paper 26.1.2 and Java 25; the repository's Gradle target is Paper 1.20.1 / Java 21. Verify actual current supported versions before choosing.
- Inspect the current plugin descriptor and every optional API reference. Define how core behaves with each integration absent or incompatible.
- Inspect the hourly workflow. Propose correct Java/Gradle build, unit/integration tests, artifact upload, dependency review and roadmap status. Do not alter automation until its intended cadence and behaviour are approved.

### Work package 0C: architecture mapping
- Map current code to intended core services and modules.
- Identify reusable code, bugs, unsafe coupling, duplicate integrations and dead code.
- Map every HUD/UI writer and menu owner, including external plugin output.
- Build a feature parity matrix for the installed plugin set.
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
