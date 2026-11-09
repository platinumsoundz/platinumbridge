# PlatinumBridge

**A modular, independent Paper Minecraft platform delivered as one plugin JAR.**

PlatinumBridge is intended to become a reusable game platform for multiple Minecraft servers. The same core codebase can power the normal Platinum survival/RPG server and a separate future **The 5 Sleeves** server. Each server uses its own profile, configuration, worlds, player data, economy and backups.

> **Current status:** planning and documentation baseline prepared. Existing code has not yet been restructured against the final architecture. No live-server changes, plugin removals, merges to the default branch or deployments are authorised by this planning work.

## Start here

1. [Project Start Guide](docs/START_HERE.md) — how to resume the project and what to do first.
2. [Master Roadmap](ROADMAP.md) — phases, gates and current status.
3. [Implementation Backlog](docs/IMPLEMENTATION_BACKLOG.md) — dependency-ordered work packages and acceptance criteria.
4. [Decision Register](docs/DECISION_REGISTER.md) — confirmed direction, constraints and unresolved technical decisions.
5. [Independent Platform Specification](docs/PLATINUMBRIDGE_INDEPENDENT_PLATFORM_SPEC.md) — complete product and architecture requirements.
6. [Development Blueprint](docs/PLATINUMBRIDGE_BLUEPRINT.md) — repository audit and delivery batches.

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

The current repository contains an existing Java plugin and mechanics/integration code. It also has both Gradle and Maven build descriptors, a Java 21 / Paper 1.20.1 Gradle target, a plugin descriptor with hard dependencies on AuraSkills and PlaceholderAPI, a Node-oriented hourly workflow, and a tracked `server/` directory plus numerous JARs under `libs/`.

These are **audit findings and readiness tasks**, not permission to delete or rewrite anything. See the [Start Guide](docs/START_HERE.md) and [Decision Register](docs/DECISION_REGISTER.md).

## Build and release

Do not treat the current build files as a confirmed release process. Phase 0 must select and verify the authoritative build, supported Paper/Java matrix, dependency policy, test server and CI checks. Do not install the artifact on MineKeep until the Owner explicitly approves a tested release.

## Planning branch

Current planning branch: `docs/platinumbridge-blueprint-2026-11-08`

The roadmap is a plan, not a claim that any listed feature is implemented.