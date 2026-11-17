# Foundations-First Stabilisation and Playtest Plan — 2026-11-14

**Repository:** `platinumsoundz/PlatinumBridge`  
**Active branch:** `feature/standalone-core`  
**Status:** Strategy and source inventory checkpoint. No build, test, runtime, deployment or release has been performed by this document.

## Owner direction

The delivery strategy is now foundations-first and playtest-oriented. Do not require every V2 phase or advanced feature to be finished before producing a useful private test candidate.

The immediate goal is to make the existing implementation coherent, reviewable, safely configurable and buildable, then test a carefully selected playable slice on a disposable server. Continue adding only the main upgrades that strengthen shared foundations or materially improve that first playable experience. Keep advanced systems and optional depth documented for later.

This changes delivery priority, not product scope: the universal modular Paper platform remains the long-term direction, and the single-JAR architecture, shared services, independent feature switches and central Nether Star interface remain in force.

## 1. What already exists in source

The current branch contains a substantial implementation, not merely a blank framework. The following is a source-level inventory based on the current handover and feature checkpoint documents. It does **not** mean the features have passed a build or gameplay test.

### Shared platform and player foundations

- One-plugin Paper architecture with module registration, dependency/readiness checks, lifecycle handling and failure-isolation foundations.
- UUID-based player profiles, progression/skills, content identity and a shared Nether Star/menu/HUD framework.
- Configuration validation, feature switches, permissions/capabilities, audit and diagnostics foundations.
- Durable or backup-aware persistence/recovery work across several systems, including profiles, economy-related operations, guild/community data, events, property and dungeon run/instance records.
- Data-driven content definitions and optional namespaced data-only content packs.
- Source-level inventories covering 35 registered module entry points, 85 stable feature IDs across 21 module owners, and 47 declared permission nodes.

### Main gameplay and server systems

- Survival, stamina, temperature, injuries/treatment, environmental effects and bounded event systems.
- Progression, skills, professions, quests/challenges and reward integration.
- Combat, abilities, equipment identity, boss/encounter foundations and reward tracking.
- Economy, marketplace, mailbox, treasury, guild storage and several transaction/recovery controls.
- Parties, guilds, factions, towns/nations, diplomacy and social controls.
- Property/claims, world lifecycle preflight and safety foundations.
- Exploration, travel, dungeons, instance leases, recovery controls and multiple activity/challenge types.
- Admin diagnostics, recovery inspection, platform/network-readiness reporting and extension/content-pack foundations.

### Important limits already recorded

- Dungeon instance mode is opt-in and disabled by default; third-party plugin/claim/command isolation is not universal and Paper acceptance is outstanding.
- Cross-server readiness diagnostics exist, but the configured provider remains standalone/local; there is no verified global shared-state or transaction authority.
- World export/import/reset/delete execution is not established merely by read-only preflight and path-safety helpers.
- Several advanced activities, tournaments, synchronized multiplayer, content-pack management, cross-platform asset delivery and deeper world systems remain partial or planned.
- Tests may exist in source, but recent V2 additions are explicitly unrun. Current CI failures have not yielded usable Maven diagnostics.
- A prior successful build on an older commit is historical evidence only and does not verify the current branch.

## 2. New delivery order

### Stage A — Freeze and map the current candidate

1. Keep all work on `feature/standalone-core`; preserve `master` as legacy/reference.
2. Record the exact branch head and a clean source snapshot before verification.
3. Reconcile the active work log, feature register, configuration map, permission map, persistence map and release checklist.
4. Mark each system as:
   - Implemented (unverified)
   - Partially implemented
   - Disabled / Coming Soon
   - Planned
   - Build verified
   - Runtime verified
   - Feature verified
5. Do not use roadmap completion percentages unless they are based on weighted acceptance evidence.

**Exit:** one trustworthy inventory showing what is genuinely wired, what is partial, what is disabled and what blocks the first build.

### Stage B — Review and strengthen the shared foundations

Prioritise the systems that many modules depend on:

1. **Build and startup:** one authoritative build tool/wrapper, reproducible dependencies, correct plugin descriptor, clean bootstrap and shutdown.
2. **Module lifecycle:** dependency graph, feature readiness, independent failure handling, safe defaults and clear diagnostics.
3. **Player data:** UUID identity, profile schema/migrations, save ownership, backup/restore, restart recovery and bounded I/O.
4. **Shared contracts:** item/content IDs, progression/rewards, economy transactions, permissions/capabilities, audit and typed internal events.
5. **Configuration:** validated defaults, per-module switches, safe preview/apply rules and no accidental activation of incomplete features.
6. **Player experience:** one consistent Nether Star navigation path, working Back/Close, permission-aware pages, and no broken buttons or misleading menus.
7. **World and task safety:** bounded scheduler work, chunk/entity limits, protection boundaries and safe shutdown/restart handling.
8. **Compatibility:** confirm the actual Paper/Java target and preserve optional integrations behind adapters.

Do not build new large feature silos while these contracts are unclear. Where a foundation already exists, review and connect it rather than replacing it with a duplicate service.

### Stage C — Main playable upgrades only

Select a limited set of existing systems that can demonstrate the platform's core loop:

- Join and receive/open the Nether Star control centre.
- Load and save a player profile reliably.
- View progression, skills, status and balance.
- Use a small, safe set of survival/combat/gameplay features.
- Complete a supported objective or challenge and receive its reward exactly once.
- Use a small shop/economy flow only if transaction and item-delivery recovery are proven.
- Use basic party/community functionality only where permissions and persistence are reliable.
- Rejoin and restart without losing or duplicating important state.

Anything not ready for this slice must remain hidden, disabled or clearly labelled Coming Soon. Do not expose unfinished trading, Forge, world editing, tournament prizes, or cross-server promises merely because a screen or service exists.

### Stage D — Build and verification gate

Before asking the Owner to playtest:

1. Resolve the Gradle/Maven discrepancy and document the single authoritative command. The repository currently contains both `build.gradle` and `pom.xml`; the decision register still lists the authoritative build system as unresolved. Do not delete either file until the audit proves it safe.
2. Diagnose why current CI runs fail before producing usable logs/steps.
3. Run clean dependency resolution, compilation, test compilation, unit tests and packaging on the exact reviewed commit.
4. Inspect the produced JAR: plugin descriptor, expected classes/resources, version/name, dependency scope and absence of unintended development/server files.
5. Record checksum and retain the exact artifact and test reports.
6. Start and stop the plugin on a disposable Paper server matching the confirmed target; test fresh install, restart, disable and clean shutdown.
7. Exercise profile save/load, menu navigation, permissions, representative gameplay/reward, economy safety where enabled, and recovery after controlled failure.
8. Keep Java and Bedrock acceptance separate. A Paper build does not prove mobile/Bedrock compatibility.
9. Prepare a short playtest checklist and issue-report template for the Owner.

**Exit:** build verified, runtime verified for the stated server target, and a small set of explicitly named features feature-verified. This creates a private test candidate, not a public release.

### Stage E — Owner playtest and focused fixes

- Install only on a separate disposable/private test server.
- Do not install on or alter the live MineKeep server.
- Collect exact reproduction steps, logs, server/client versions and expected/actual results.
- Fix crashes, data loss, exploits, broken navigation and transaction defects before adding more content.
- Keep the candidate reproducible by commit SHA and JAR checksum.

## 3. Defer without losing the roadmap

The following do not block the first useful playable candidate unless a selected test feature depends on them:

- Full cross-server shared storage, global transaction authority and proxy orchestration.
- Universal third-party plugin sandboxing or claim-system compatibility.
- Complete tournament systems, synchronized multiplayer races and advanced competitive rewards.
- Full world import/export/reset/delete executors and destructive world operations.
- Large endgame/raid/structure catalogues and every dungeon/challenge variant.
- Advanced content-pack signing, dependencies, hot reload and in-game management.
- Complete Java/Bedrock custom asset parity and advanced presentation.
- Further optional professions, creature, vehicle, territory, event and economy depth.

Keep their existing specifications and checkpoints. Do not delete the roadmap; simply move them behind the first playable milestone.

## 4. Immediate blockers and cautions

| Area | Current evidence | Required next action |
|---|---|---|
| Build tool | Gradle and Maven descriptors both exist; decision T-001 remains open | Compare wrappers, dependencies, workflows and artifact naming; select one with evidence |
| CI | Recent runs fail early and available logs are missing/unusable | Repair observability and obtain a real compiler/test result |
| Tests | Many focused test sources have been added, especially across V2; recent additions are unrun | Compile and execute in controlled stages after baseline is reconciled |
| Paper runtime | Target is currently described as Paper 26.1.2 / Java 25, but current branch is not runtime-certified | Confirm host support and boot a disposable server |
| Player-facing UI | Large menu surface exists; not every route is acceptance-tested | Audit every visible destination and hide unsafe/incomplete paths |
| Persistence | Many durable stores and recovery paths exist; integration-level restart/failure coverage is incomplete | Build a store ownership and recovery drill matrix |
| Economy/items | Several transaction and receipt safeguards exist; not every flow is proven end-to-end | Test duplicate/retry/full-inventory/disconnect/restart cases before enabling risky flows |
| Compatibility | Standalone and Java-first foundations exist; Bedrock and third-party interactions vary by system | Test separately and document exact supported integrations |

### Build pipeline findings from the first read-only inspection

The first pass has found concrete coordination problems; they must be reconciled before treating CI as a reliable gate:

- Both Gradle and Maven workflows are active on `feature/standalone-core`. Maven runs on every push to the branch; Gradle has a broad push trigger but a different path filter and is not the only build path.
- Gradle names its archive `platinum-core-v1-0.1.0-test.jar`; the Gradle workflow expects that name. The weekly verification workflow instead searches for `PlatinumBridge-*.jar`, so its packaging check does not match the configured Gradle archive.
- Maven packages `platinumbridge-0.1.0-test.jar` and then renames it to `PlatinumBridge-0.1.0-test.jar` for its artifact. The two build paths therefore produce different names and are not interchangeable.
- The current plugin descriptor declares `name: platinum-core`, while the private test checklist and older handover text refer to the data-folder identity `Platinum`. This must be resolved deliberately before a test install; do not rename or migrate an existing data folder casually.
- The current workflow runs inspected for the latest documentation commits report failure with job `steps: null`; this is not compiler evidence. We cannot yet conclude that Java source compilation failed. A usable runner/job log is required.
- The Gradle and Maven descriptors both target Java 25 and Paper API 26.1.2, but that shared version number does not prove their dependency graphs, plugin metadata, resource filtering or packaged output are equivalent.

**Decision required after comparison:** select one authoritative build path and make all CI, archive naming, plugin metadata and test instructions agree. Preserve both descriptors until that comparison and any migration impact are understood.

## 5. Operating rules for this milestone

- Source review and documentation can proceed in small, focused slices.
- Do not add broad new features just to complete a phase number.
- Do not claim build, runtime or gameplay success without exact evidence.
- Do not remove existing plugins, alter production data, deploy, merge, release or change MineKeep without explicit Owner approval.
- Keep incomplete features disabled/Coming Soon and preserve rollback paths.
- Keep the Owner's next action simple: provide a verified private test artifact and a short checklist, not a months-long list of unfinished roadmap tasks.

## 6. Immediate next work package

**PB-STAB-01 — Candidate foundation and build-readiness audit**

Read-only first pass:
- capture current branch head and changed-file/source baseline;
- inspect Gradle/Maven/CI/plugin descriptor and Java/Paper target;
- inspect bootstrap/module readiness, config defaults and visible GUI routes;
- inspect profile/persistence and economy/item transaction ownership;
- reconcile the feature/permission/config/persistence indexes;
- produce a prioritized blocker list for the first clean build.

No code deletion, build execution, live-server operation or release action is implied by this audit. The build/test run itself is the next explicit gate once the baseline and safe test environment are ready.
