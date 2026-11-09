# PlatinumBridge Development Operating System

**Purpose:** make coding agents faster and more reliable by giving them a compact, navigable model of the project and a repeatable large-batch workflow.

This is an internal engineering operating guide. It is not a player-facing feature specification.

## 1. Operating principles

1. GitHub branch source is authoritative; generated files and old server snapshots are not automatically current.
2. Agents should discover before they design: inspect the index, relevant source, tests, configs and call sites before creating new abstractions.
3. Build coherent vertical slices in dependency order.
4. One owner per shared contract or high-conflict file at a time.
5. Automate repeatable checks; reserve human/Owner review for product decisions and risky changes.
6. Evidence, not confidence, determines status.
7. No live server operations or merge/release without explicit Owner approval.

## 2. Agent roles

| Role | Main responsibility | Default permissions |
|---|---|---|
| Project Navigator / Indexer | Find relevant code, map dependencies, identify stale docs and duplicate concepts | Read-only; generate reports |
| Architect / Batch Planner | Define interfaces, dependencies, acceptance and file ownership | Read-only; propose plans |
| Implementation Agent | Implement one assigned vertical slice | Feature branch only |
| Test / QA Agent | Add/run tests, reproduce defects, verify acceptance | Test changes; no release |
| Security / Performance Reviewer | Review permissions, exploits, transactions, thread use, task budgets and resource growth | Read-only review; propose fixes |
| Cross-platform Reviewer | Check Java/Bedrock capabilities, menus, inputs and pack mapping | Read-only review; propose fixes |
| Release / Documentation Agent | Assemble evidence, update status, release checklist and handover | No merge, publish or deploy |

These are responsibilities, not a requirement to run seven separate paid agents. A single orchestrator can invoke specialised review passes. Parallel implementation is reserved for isolated work packages.

## 3. Agent navigation and indexing

The project index should be generated from the repository rather than maintained as a second source of truth.

### Required index sections

- Repository map: important roots, build files, workflows and resource directories.
- Java source map: package, class, file and apparent module.
- Test map: test class, target package and coverage gaps.
- Configuration map: keys, defaults, owning code and validation status.
- Module/service dependency map: required/optional dependencies and public contracts.
- Content map: namespaced IDs, content kinds and registries.
- Persistence map: repositories, schemas, migrations and data owners.
- UI map: menu destinations, handlers, permissions and disabled/Coming Soon states.
- Workflow map: triggers, jobs, artifacts and required checks.
- Decision/spec map: authoritative document for each domain.

### Index maintenance

- Regenerate after source, test, configuration, workflow or architecture changes.
- Generate both a deterministic machine-readable JSON index and a concise Markdown view.
- Redact secret-like configuration values; index key names and heuristic source references only.
- Include repository-relative paths and symbol names; do not copy whole source files into the index.
- Mark inferred relationships as inferred. Do not claim call-graph certainty from filename matching.
- Exclude generated output, IDE state, runtime server files and binary libraries from the source index.
- CI must check the committed index before generating review artifacts; writing the index before checking it would make the stale-index check meaningless. Agents should refresh and commit both generated outputs in the same batch as relevant changes.
- Do not add a vector database or external indexing service until repository-native search and generated maps prove insufficient.

## 4. Recommended batch strategy

A batch is a coherent, reviewable delivery unit. A batch may include several features when they share contracts, data models or acceptance tests.

### Batch 0 — Repository and build reliability

- Establish authoritative build and runtime baseline.
- Audit tracked files, large binaries, server snapshots and licences.
- Repair CI diagnostics and artifact verification.
- Add agent instructions, generated project index, PR/issue templates and task labels.
- Establish status/evidence reporting.

**Exit:** clean CI build produces test reports and a verified JAR; repo hygiene risks are documented; agents can navigate the project quickly.

### Batch 1 — Shared platform contracts

- Module lifecycle and readiness.
- Typed configuration/settings registry.
- Permissions/capabilities and audit.
- Scheduler/task ownership and internal events.
- Content and item identity contracts.
- Player profile repository and schema migration.
- Unified UI/menu routing and action registration.

**Exit:** contract tests, module dependency tests, config validation and profile migration/restart tests pass.

### Batch 2 — First complete player journey

Build as one integrated vertical slice:

Profile → player action → progression/skill → reward → item/content identity → GUI/HUD feedback → persistence → audit.

**Exit:** one or more representative player journeys work end-to-end, including restart and failure handling.

### Batch 3 — Current survival and RPG systems

- Thirst, stamina, temperature, injuries and medical treatment.
- Movement abilities and combat stamina.
- Mob profiles, behaviour and encounter scaling.
- Blood Moon, Acid Rain and event lifecycle.
- Player progression, skills, unlocks and status UI.

**Exit:** event lifecycle, balance boundaries, permission and persistence tests; bounded entity/task budgets.

### Batch 4 — Economy, shops and trading

- Durable ledger and idempotent transactions.
- Shop buy/sell, quantity and confirmation.
- Item delivery rollback and receipts/history.
- Auto-Sell Chest and spawner safety.
- Durable trade escrow and restart recovery.
- Admin economy controls and audit.

**Exit:** retry, disconnect, inventory-full, concurrent operation and restart tests prove no duplicated or lost currency/items. Do not expose unfinished transactions.

### Batch 5 — Combat, equipment and progression depth

- Combat resolution and damage ordering.
- Existing approved equipment identities.
- Forge/upgrade transactions.
- Skill trees, attributes, perks and specialisations.
- Boss/elite encounters and rewards.

**Exit:** exploit, identity, balance, transaction and acceptance checks pass. Do not expand the melee catalogue without approval.

### Batch 6 — World, social and adventure

- Quests/objectives and reusable encounter director.
- Parties, guild/community and social progression.
- Claims/property/housing and protection boundaries.
- Dungeons, instances, exploration and world activities.
- Gathering, professions and production.

**Exit:** permissions, persistence, recovery and multiplayer interaction tests pass.

### Batch 7 — Vehicles and creature ecosystem

- Shared entity/content framework first.
- Original creature species, variants, capture, ownership, storage, stats, training, moves, evolution and tactical battles.
- Vehicle definitions, ownership, spawning, passenger model, controls, durability, fuel/energy, storage and garages.
- Racing, creature competitions, rewards and economy integration.
- Java/Bedrock presentation capability matrix.

**Exit:** identity/persistence, ownership, exploit, chunk/unload, performance and client compatibility tests pass. Start with limited land vehicles and tactical creature battles before expanding into aircraft, breeding or real-time combat.

### Batch 8 — Cross-platform assets and release candidate

- Java and Bedrock pack pipelines and mappings.
- Mobile-friendly menus/forms and input paths.
- Capability-based fallbacks for unsupported assets.
- Full staging test matrix, backup/restore, upgrade and rollback rehearsal.
- Private test candidate and Owner handover.

**Exit:** successful build, clean staging boot, acceptance evidence, checksum and approved installation plan.

Batches may be split or combined after dependency review. Do not delay the first useful test candidate until all future systems are complete.

## 5. Parallel work model

Parallelise research, tests and isolated implementation, not shared foundations.

**Safe to parallelise when interfaces are fixed:**
- Separate feature-spec audits.
- Independent test suites.
- Isolated content catalogues.
- Documentation and source inventory.
- Read-only security/performance review.

**Serialize:**
- Bootstrap and module registration.
- Core service interfaces.
- Player profile schema and persistence.
- Economy transaction engine.
- Shared item/content identity.
- Main menu/UI routing.
- Build files and shared configuration schema.

Each task receives explicit file ownership. The integrator resolves changes and runs the full suite before a batch is marked complete.

## 6. GitHub automation plan

### Keep / improve

- **Pull-request CI:** run clean Gradle tests/build, JAR inspection and checksum on relevant pushes and pull requests.
- **Project index check:** regenerate/validate source and test maps; fail if the checked-in index is stale.
- **PR template:** require objective, scope, dependencies, risks, tests, data/config changes and rollback.
- **Issue templates:** bug report, feature proposal, technical debt and batch task.
- **Labels:** priority, domain, batch, risk, status and verification level.
- **Dependency/security review:** use Gradle dependency reporting and GitHub dependency/security features where supported; do not auto-upgrade dependencies without review.
- **Artifact retention:** retain test JAR, checksum, test reports and build logs for a defined period.

### Avoid

- Hourly builds that provide no new evidence.
- Workflows that run on every unrelated branch without a purpose.
- Automated commits to the active branch without review.
- AI bots with broad repository write permissions.
- Automatic merging, releases, deployment or live-server actions.
- External paid AI indexing/agent infrastructure before proving a need.

### Suggested triggers

- Pull request to the active development branch: full build, tests, index check and static checks.
- Push to active development branch: same checks, artifact on success.
- Manual dispatch: full diagnostic build and report.
- Weekly scheduled maintenance: dependency/security report and stale-document/index scan only.

The existing Gradle workflow is the main build gate. The old hourly roadmap workflow should be retired or repurposed so it does not duplicate work or create noise.

## 7. Repository hygiene audit

The current repository tree contains IDE state, generated build output, a server directory and many binary JARs under `libs/`. Some of these are historical reference material and may have provenance value.

Before moving or deleting any of them:

1. List tracked paths, sizes and history.
2. Identify whether each binary is a reference, runtime dependency, build dependency or accidental copy.
3. Record version, origin, licence and redistribution status.
4. Check whether server files contain worlds, player data, secrets or private configuration.
5. Decide whether to retain, archive outside Git, or remove only after explicit approval.
6. Update `.gitignore` for future generated/local files after the audit.

Do not assume that adding a path to `.gitignore` removes files already tracked by Git.


### Current repository audit snapshot (2026-11-09)

- Repository visibility: private.
- Default branch: `master`.
- Active development branch: `feature/standalone-core`.
- GitHub reported the listed branches as unprotected at the time of review.
- Repository size reported by GitHub: approximately 276 MB.
- The tracked tree includes `.idea/`, generated `build/` output, a `server/` directory and many binary JARs under `libs/`.
- `.gitignore` now excludes future IDE/editor state, but adding ignore rules does not untrack files already committed.
- The contents of `server/` and `libs/` need a provenance, data-sensitivity, dependency and licence audit before any removal or archival.
- The active branch must remain the working branch. Do not change the default branch or apply branch rules that block the current workflow until the required CI checks have produced reliable successful runs.
- New Project Navigation Index workflow attempts have also failed with zero reported steps and no downloadable job logs. This is consistent with a runner/orchestration failure, not evidence that the index script itself failed; the script remains unverified until a runner executes it.
- GitHub scheduled workflows run from the default branch. The new weekly workflow is available for manual dispatch from the feature branch, but its weekly schedule will not take effect until that workflow is present on the default branch. Do not merge merely to activate the schedule.

**Recommended GitHub settings after CI is reliable:** protect `master` from direct pushes; require pull requests for changes to `master`; protect the active development branch from force-push/deletion; require the successful Gradle and index checks on pull requests; retain Owner review for merges. These are recommendations only; repository protection settings have not been changed by this audit.

### Cleanup completed and preservation decisions

- Removed tracked .idea/, .gradle/ and build/ generated/local files from the active feature branch (106 files, approximately 1.1 MB of blob content). The old build folder contained stale classes and an old JAR; it is not a valid current build artifact.
- Added root ignore rules for /server/ and /libs/ to prevent new local server snapshots and downloaded JARs. Existing tracked content remains in Git.
- Kept server/ because it contains Paper runtime files and three world folders with region/entity data.
- Kept libs/ because its 52 JARs have not yet had a complete provenance, usage and licence review. Current Gradle build metadata does not declare them as dependencies.
- Kept pom.xml pending confirmation that no contributor or automation still relies on the Maven descriptor.
- See [Repository Hygiene Audit](REPOSITORY_HYGIENE_AUDIT.md) for the full inventory and remaining decisions.

## 8. Batch handover format

Every batch report must include:

- Batch ID and objective.
- Branch and exact commit.
- Source modules and files changed.
- Acceptance criteria and results.
- Build/test report and artifact location.
- Evidence level per feature.
- Performance/security review findings.
- Data/config/schema impact and rollback.
- Java/Bedrock status.
- Documentation/index updates.
- Remaining work and next dependency-ready batch.

## 9. Current recommended order

1. Repository hygiene and workflow audit.
2. Reliable Gradle CI and verified test artifact.
3. Agent instructions and generated project index.
4. Dependency-aware batch planning.
5. Complete the current player-facing vertical slice.
6. Expand the current survival/RPG/economy systems.
7. Introduce vehicles and collectible creatures on the shared content/entity foundation.
