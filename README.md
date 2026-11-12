# PlatinumBridge

**A modular, independent Paper Minecraft platform delivered as one plugin JAR.**

PlatinumBridge is intended to become a reusable game platform for multiple Minecraft servers. The same core codebase can power the normal Platinum survival/RPG server and a separate future **The 5 Sleeves** server. Each server uses its own profile, configuration, worlds, player data, economy and backups.

> **Current status:** planning and build-foundation preparation. Existing code has not yet been restructured against the final architecture. No live-server changes, plugin removals, merges to the default branch or deployments are authorised by this work.

## Start here

1. [Project Start Guide](docs/START_HERE.md) — how to resume the project and what to do first.
2. [Master Roadmap](ROADMAP.md) — phases, batches and current status.
3. [Implementation Backlog](docs/IMPLEMENTATION_BACKLOG.md) — dependency-ordered work packages and acceptance criteria.
4. [Decision Register](docs/DECISION_REGISTER.md) — confirmed direction, constraints and unresolved technical decisions.
5. [Independent Platform Specification](docs/PLATINUMBRIDGE_INDEPENDENT_PLATFORM_SPEC.md) — complete product and architecture requirements.
6. [Development Blueprint](docs/PLATINUMBRIDGE_BLUEPRINT.md) — repository audit and delivery batches.
7. [Build and Fresh Server Plan](docs/BUILD_AND_FRESH_SERVER_PLAN.md) — intended Gradle pipeline, dependency policy and clean Paper test-server setup.
8. [Batch 1B Build Validation](docs/BATCH_1B_BUILD_VALIDATION.md) — current Gradle/Paper/Java baseline, validation evidence required and acceptance criteria.
9. [IntelliJ Setup](docs/INTELLIJ_SETUP.md) — how to clone the GitHub repository and open/build it in IntelliJ IDEA.
10. [Phase 0 Audit Report](docs/PHASE_0_AUDIT_REPORT.md) — current source/build findings and blockers.
11. [Dependency and Source Register](docs/DEPENDENCY_AND_SOURCE_REGISTER.md) — local JAR inventory and direct API usage.
12. [Configuration and Feature Map](docs/CONFIG_AND_FEATURE_MAP.md) — existing config and gameplay coverage.
13. [Tracked Server Tree Audit](docs/SERVER_TREE_AUDIT.md) — checked-in server/world data footprint.
14. [Current Bootstrap and Lifecycle](docs/CURRENT_BOOTSTRAP_AND_LIFECYCLE.md) — startup order and lifecycle risks.

## Product decisions at a glance

- One deployable Paper plugin JAR; internally modular, service-oriented and lifecycle-managed.
- Core gameplay systems belong to PlatinumBridge; third-party gameplay plugins are optional migration references/adapters, not permanent requirements.
- A central UI/HUD coordinator owns managed display channels to prevent plugins/modules fighting for screen space.
- Admin Mode handles routine administration. Developer Mode exposes controlled technical and content tools with strict permissions and audit.
- All important gameplay settings are discoverable, typed, validated and editable through a shared settings registry.
- Data-driven content packs provide server-specific identities and content without forking core mechanics.
- The 5 Sleeves content pack is disabled by default and used only on its separately profiled server unless explicitly enabled by the Owner.
- Server profiles and player/economy data are isolated by default. Cross-server sharing is future opt-in work.
- Build, test and stage before any production migration. Owner approval is required before merge, live changes, plugin retirement or deployment.

## Repository notes

The default-branch audit recorded an older Gradle configuration targeting Paper API 1.20.1 and Java 21. The current build-foundation branch has since moved to Paper API `26.1.2.build.+` and Java 25, while retaining the Gradle 9.6.1 wrapper. These are observed branch configurations, not a verified compatibility promise. The repository also retains a Maven descriptor, local JARs under `libs/`, and tracked server material; none should be removed or rewritten as part of build validation.

Gradle is the **intended authoritative build path**, pending a reproducible build and dependency audit. The Maven descriptor is retained because it declares a different dependency set and has not been proven redundant. See [Batch 1B Build Validation](docs/BATCH_1B_BUILD_VALIDATION.md) for the current branch baseline and the evidence required before source repairs.

## Build and release

A dedicated Gradle Paper build workflow has been added on the build-foundation branch. It runs the Gradle wrapper to compile, test and package the plugin, and attempts to preserve diagnostics and artifacts. A green workflow is not yet a production release: the Paper/Java target, dependencies, tests and fresh-server integration still need verification.

Do not install the artifact on MineKeep until the Owner explicitly approves a tested release.

## Planning and development branches

- Planning baseline: `docs/platinumbridge-blueprint-2026-11-08`
- Build-foundation work: `docs/fresh-server-gradle-foundation`
