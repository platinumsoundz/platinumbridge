> **Current project status — 2026-11-18:** Platinum Core V1 is closed and frozen; V2 is the active universal-platform programme on `feature/standalone-core-v2`. `feature/standalone-core` is retained as a frozen historical/backup reference.  The Owner's local `clean test build` passed at source checkpoint `c7a3d679` (57 seconds). This confirms compilation, tests and JAR assembly at that checkpoint, not Paper runtime, Java/Bedrock acceptance or release readiness. The current V2 status, completed source slices and remaining roadmap are in the [Current Project Status and V2 Roadmap](docs/PLATINUMBRIDGE_PROJECT_STATUS_AND_V2_ROADMAP_2026-11-16.md). Older dated notes below are historical unless explicitly refreshed.

# PlatinumBridge

<p align="center">
  <strong>A modular Minecraft Paper platform for Platinum Survival</strong><br/>
  One plugin. Shared systems. Consistent player experience.
</p>

<p align="center">
  <img alt="Platform" src="https://img.shields.io/badge/platform-Paper-2E8B57"/>
  <img alt="Language" src="https://img.shields.io/badge/language-Java%2025-orange"/>
  <img alt="Status" src="https://img.shields.io/badge/status-in%20development-yellow"/>
  <img alt="Release" src="https://img.shields.io/badge/release-not%20ready-lightgrey"/>
  <img alt="Repository" src="https://img.shields.io/badge/repository-private-blue"/>
</p>

PlatinumBridge is a **universal modular Minecraft Paper gameplay platform**. Its V2 direction is one maintainable plugin with shared player data, progression, economy, content identities, permissions and a central in-game control centre, configurable for Survival, SMP, RPG/MMO, towns, factions, hardcore, prison, skyblock, minigames and custom server styles.

The intended delivery is **one plugin JAR with internally separated modules**. This is an active development project, not a published or production-ready release. The Owner-approved V2 product catalogue, phased roadmap and Minecraft loop register are the current future-scope source of truth: [V2 Universal Platform Plan](docs/PLATINUMBRIDGE_V2_UNIVERSAL_PLATFORM_PLAN.md), [V2 Feature Register](docs/PLATINUMBRIDGE_V2_FEATURE_REGISTER.md), [V2 Phases and Batches](docs/PLATINUMBRIDGE_V2_PHASES_AND_BATCHES.md), [V2 Minecraft Loop Reuse Register](docs/PLATINUMBRIDGE_V2_MINECRAFT_LOOP_REGISTER.md), and [V2 Checkpoint](docs/PLATINUMBRIDGE_V2_CHECKPOINT_2026-11-12.md).

> **Historical baseline (2026-11-13; superseded by the current status document):** The tracked B1–B41 source sequence is complete (41/41), and the focused CORE-05 through CORE-12 source/documentation pass is now closed on `feature/standalone-core`. `master` is preserved as the legacy/reference branch; it is not the active development target. The CORE pass adds the persistence/recovery matrix, permission cross-reference, configuration hardening, UI localization foundation, setup approval review, optional onboarding/profile transfer, API/content contract and release compatibility evidence. V2-01B's 30-family source-row reconciliation is now complete, with the 35-module/config/test inventory and source/route/capability/persistence crosswalk recorded in [V2-01B Feature Reconciliation](docs/PLATINUMBRIDGE_V2_01B_FEATURE_RECONCILIATION_2026-11-13.md), [Feature Crosswalk](docs/PLATINUMBRIDGE_V2_01B_FEATURE_CROSSWALK_2026-11-13.md) and [Module Dependency Recheck](docs/PLATINUMBRIDGE_V2_01B_MODULE_DEPENDENCY_RECHECK_2026-11-13.md). V2-02C2 (server-profile preset preview) and V2-02C3 (module resource ownership) are source-complete; V2-02D module-feature adoption is source-complete (90 stable feature IDs across 21 module owners; all 35 module entry points reviewed). V2-03D store-recovery acceptance design is complete, with durable Forge compensation and Guild Bank request-receipt gaps explicitly tracked. This is still **not release certification**: builds, tests, CI, JAR inspection, Paper startup, persistence drills and Java/Bedrock acceptance have not been run. Release status remains NOT READY. See [V1 Core and Expansion Readiness Track](docs/V1_CORE_AND_EXPANSION_READINESS_TRACK_2026-11-13.md), [V1 Closeout and V2 Handover](docs/V1_CLOSEOUT_AND_V2_HANDOVER_2026-11-13.md), [Active Work](docs/ACTIVE_WORK.md) and [Release Readiness](docs/RELEASE_READINESS.md).

---

## Project at a glance

| Area | Direction |
|---|---|
| Server platform | Paper |
| Build | Gradle |
| Language/runtime target | Java 25 (target compatibility must be confirmed against the actual host before release) |
| Delivery | One PlatinumBridge plugin JAR |
| Primary player interface | Nether Star menu and shared GUI framework |
| Development source of truth | Private GitHub repository |
| Main development branch | `feature/standalone-core-v2` (active); `feature/standalone-core` frozen as V1/backup; `master` retained as legacy/reference |
| First target | Platinum Survival |
| Deferred scope | The 5 Sleeves is on hold and excluded from the V2 universal roadmap |
| Client support | Java first, Bedrock through the host's Geyser/Floodgate route and platform-specific presentation where required |

## V2 product direction

PlatinumBridge is being expanded from its existing Platinum Survival foundation into a universal modular platform. The full approved feature catalogue and future phases are documented in the four V2 documents linked above. The V2 roadmap does not claim those features already exist. The 5 Sleeves is on hold and excluded from this universal scope.

## What is being built

The current source and roadmap cover these major areas:

- **Core platform:** module lifecycle, shared services, configuration, permissions, audit and diagnostics. See [Diagnostics and Recovery](docs/DIAGNOSTICS_AND_RECOVERY.md) for failure isolation and consolidated reports.
- **Player identity and progression:** UUID-based profiles, levels, skills, unlocks and player records.
- **Economy and commerce:** native currency, catalogues, shops, selling, transactions and future trading.
- **Survival:** thirst, stamina, temperature, injuries, medical items and world events.
- **Combat and equipment:** combat foundations, canonical item identity, equipment and upgrade paths.
- **Mobs and encounters:** behaviour profiles, difficulty, bosses and reward handling.
- **World and adventure:** quests, exploration, dungeons, player properties and world activities.
- **Future expansion:** original collectible creatures, creature battles, vehicles, professions, competitions and richer world systems.
- **Cross-platform presentation:** capability-aware Java/Bedrock menus, resource packs and content mappings.

The roadmap is broader than the current implementation. A feature appearing in a document or menu is not proof that it is ready to use.

## Start here\n\n- **[Finalised V2 Position and Next Work Checkpoint](docs/PLATINUMBRIDGE_FINALIZED_V2_POSITION_AND_NEXT_WORK_2026-11-16.md)** — agreed current position, fixed decisions and dependency-aware next-work sequence.


- **[Current Project Status and V2 Roadmap](docs/PLATINUMBRIDGE_PROJECT_STATUS_AND_V2_ROADMAP_2026-11-16.md)** — current V1 closeout, V2 progress and remaining work.

- [V1 Core and Expansion Readiness Track](docs/V1_CORE_AND_EXPANSION_READINESS_TRACK_2026-11-13.md) — current CORE-05 through CORE-12 source closeout and verification gates.
- [CORE-05 to CORE-12 Source Closeout](docs/CORE_05_TO_12_SOURCE_CLOSEOUT_2026-11-13.md) — one-page summary of completed source slices and remaining verification gates.
- [CORE-05–12 closeout](docs/CORE_05_PERSISTENCE_RECOVERY_MATRIX_2026-11-13.md) — persistence/recovery matrix; the linked readiness track contains the remaining core reports.

- [Ecosystem alignment](docs/ECOSYSTEM_ALIGNMENT_AND_ROADMAP.md) — SmartHub remains optional; PlatinumBridge is independently owned and operated.

0. **[V1 Closeout and V2 Handover](docs/V1_CLOSEOUT_AND_V2_HANDOVER_2026-11-13.md)** — V1 source closeout, branch reconciliation, current V2 implementation and the first V2 audit gate.

Read these in order when joining the project or starting a new development task:

1. **[Agent and contributor instructions](AGENTS.md)** — mandatory working rules, branch safety and task workflow.
2. **[Active Work Handover](docs/ACTIVE_WORK.md)** — exact current batch, blockers and next actions.
3. **[Project Start Guide](docs/START_HERE.md)** — current project direction and handover.
4. **[Development Operating System](docs/DEVELOPMENT_OPERATING_SYSTEM.md)** — batch planning, agent roles, indexing and quality gates.
5. **[Release Readiness](docs/RELEASE_READINESS.md)** — evidence-based implementation and release status.
6. **[Master Roadmap](ROADMAP.md)** — phases, priorities and milestones.
7. **[Implementation Backlog](docs/IMPLEMENTATION_BACKLOG.md)** — dependency-ordered work packages.
8. **[Master Feature-Gap Register](docs/MASTER_FEATURE_GAP_REGISTER.md)** — complete planned feature scope.
9. **[Decision Register](docs/DECISION_REGISTER.md)** — confirmed decisions and unresolved technical choices.
10. **[Standalone Architecture](docs/STANDALONE_ARCHITECTURE.md)** — module and service architecture.
11. **[Configuration and Feature Map](docs/CONFIG_AND_FEATURE_MAP.md)** — current configuration and code ownership.
12. **[Cross-platform Bedrock Architecture](docs/CROSS_PLATFORM_BEDROCK_ARCHITECTURE.md)** — Java/Bedrock capability and resource-pack strategy.
13. **[Content Definition Schema](docs/CONTENT_DEFINITION_SCHEMA.md)** — canonical IDs, YAML definitions, platform assets and extension references.
13. **[Repository Hygiene Audit](docs/REPOSITORY_HYGIENE_AUDIT.md)** — tracked generated files removed, server/library preservation and remaining cleanup decisions.

For a specific task, read the relevant feature specification and tests as well. Prefer current source and Release Readiness over older historical audit notes.

## Agent navigation index

The project includes a deterministic source index generator for coding agents:

```bash
python tools/project_index.py --write
python tools/project_index.py --check
```

The Project Navigation Index workflow checks that the committed index is current, then generates and uploads Markdown and machine-readable JSON indexes as GitHub Actions artifacts for review. It lists source files, test files, configuration keys, documentation, resources and workflows while deliberately excluding generated build output, IDE state, server runtime files and binary libraries. Secret-like configuration values are redacted. It is a navigation aid, not proof that a class is registered or a feature works.

## Development workflow

PlatinumBridge is developed in coordinated, dependency-aware batches:

1. **Orient:** read the agent instructions, current status, relevant architecture and feature entries.
2. **Plan:** identify dependencies, files, data/config changes, risks and acceptance criteria.
3. **Build:** implement a coherent vertical slice on the approved development branch.
4. **Verify:** run the clean Gradle build and relevant automated tests; inspect failure paths.
5. **Review:** check security, performance, permissions, persistence, Java/Bedrock behaviour and regression risks.
6. **Record:** update feature status, indexes, docs, test evidence and known limitations.
7. **Hand over:** report commits, changed areas, verification results and the next batch.

Large batches are welcome when systems share foundations and can be tested together. Avoid mixing unrelated high-risk changes into one unreviewable batch. Keep each batch independently understandable and reversible.

## Build and verification

The repository's intended CI build uses the Gradle wrapper:

```bash
./gradlew --no-daemon clean test build
```

The CI workflow is expected to compile, run tests, package the plugin, verify key JAR contents and publish diagnostics/artifacts.

A successful source compile is only one verification level:

| Evidence label | Meaning |
|---|---|
| Implemented | Relevant source exists and is connected to the current architecture. |
| Code reviewed | Logic, dependencies and failure handling have been inspected. |
| Build verified | A clean compile/test/package passed at a recorded commit; record whether verification was owner-run locally or in CI. |
| Runtime verified | Plugin enabled/disabled cleanly on the target Paper runtime. |
| Feature verified | The player/staff workflow and important edge cases passed acceptance tests. |
| Release ready | All release gates and Owner approvals are satisfied. |

Never describe a feature or JAR as tested, working or release-ready without the corresponding evidence.

## Safety and change control

- Work on `feature/standalone-core-v2`; keep `feature/standalone-core` frozen as the historical V1/backup reference.
- Do not merge, publish, deploy, install on MineKeep, alter production settings, modify live player data or remove existing plugins without explicit Owner approval.
- Use GitHub as the source of truth; the Owner should not need a local clone or development environment for normal work.
- Do not introduce third-party gameplay-plugin dependencies into the core JAR.
- Do not copy, bundle or redistribute third-party code, assets or JARs without verified provenance and licence rights.
- Keep optional integrations isolated behind adapters. Their failure must not disable unrelated core gameplay.
- Preserve player-facing actions in the Nether Star GUI. Commands are optional shortcuts or staff/diagnostic tools.
- Keep incomplete features disabled or clearly marked Coming Soon.
- Treat player data, transactions, migrations, economy, permissions and server-world changes as high-risk.
- Never delete historical assets, libraries, data or configuration merely to tidy the repository. Audit first.
- No unexpected paid services or infrastructure should be introduced.

## Repository structure

```text
.
├── .github/
│   └── workflows/       # CI and repository automation
├── docs/                # Architecture, roadmap, audits and specifications
├── libs/                # Historical/reference artefacts; audit provenance before reuse
├── src/
│   ├── main/java/       # Plugin and native module source
│   ├── main/resources/  # Plugin metadata and default configuration
│   └── test/java/       # Automated tests
├── tools/               # Development and indexing utilities
├── AGENTS.md            # Instructions for coding agents
├── ROADMAP.md
├── build.gradle
└── README.md
```

Some legacy/runtime folders may still exist in the repository. Their presence does not make them part of the distributable plugin. See the repository hygiene audit in the Development Operating System before moving or removing anything.

## First private test milestone

The first candidate should contain a coherent, usable slice of the current systems, not every future feature. It must have:

- a successful clean build and verified JAR checksum;
- a clean boot and shutdown on a separate fresh Paper server;
- a working Nether Star menu with no dead-end actions;
- verified profiles, progression, survival, events, core mobs, economy and essential GUI paths;
- permission and inventory-safety checks;
- persistence and restart checks for stateful systems;
- clearly disabled unfinished features;
- a documented Java/Bedrock test matrix and known limitations.

The live MineKeep server is not the first test environment.

## Contributing and agent handover

Before starting work, agents must read [AGENTS.md](AGENTS.md). Every task should state its objective, dependencies, allowed scope, acceptance criteria and files likely to change. Every handover must identify the exact branch and commit, tests run, results, unresolved risks and whether documentation/indexes were refreshed.

---

**PlatinumBridge is built in deliberate stages: reliable foundations first, complete player journeys next, major world and content expansion after that.**


## Expanded feature roadmap

The remaining work has been reconfigured after a completeness review:
- **Batch 4:** durable economy, shops, marketplace and trading.
- **Batch 5:** combat, equipment, crafting, gathering and professions.
- **Batch 6:** onboarding, native spawn village, quests, achievements, guilds, community and housing.
- **Batch 7:** world adventures, original collectible creatures, pets, ecology, vehicles and events.
- **Batch 8:** Java/Bedrock, accessibility, administration, security, backup/restore and private release candidate.

PlatinumBridge can build a custom spawn village using Paper's native block API and a first-party structure blueprint; WorldEdit is not required. This feature is planned, not currently implemented. It will require staff preview/confirmation, a safe empty footprint, bounded placement, protection checks and rollback. See [Master Roadmap](ROADMAP.md) and [Master Feature-Gap Register](docs/MASTER_FEATURE_GAP_REGISTER.md).
## Bedrock-first founding and setup direction

PlatinumBridge V2 now has an owner-approved planning workstream for a unified console/in-game setup assistant, safe administrative Control Catalogue, isolated Test Mode, future mixed-authority founding votes and a Kingdom Hub founding journey. The initial server remains solo-owner with collaborative founding disabled.

**Bedrock mobile/touch/controller playability is a core requirement.** The current MineKeep-managed Geyser/Floodgate route is a hosting constraint, not an assumed backend API. Prefer vanilla-compatible server-authoritative gameplay and chat/command fallbacks; treat forms, custom Bedrock packs/mappings and proxy-dependent features as conditional until proven on MineKeep. See [the detailed Founding, Setup, Test Mode and Bedrock-First Plan](docs/PLATINUMBRIDGE_V2_FOUNDING_SETUP_TEST_MODE_AND_BEDROCK_FIRST_PLAN_2026-11-16.md).
