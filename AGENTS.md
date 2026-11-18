# PlatinumBridge — Agent Instructions

These instructions apply to every AI agent, coding assistant and human contributor working in this repository.

## 1. First read

Before changing anything, read:

1. `README.md`
2. `docs/ACTIVE_WORK.md`
3. `docs/START_HERE.md`
4. `docs/DEVELOPMENT_OPERATING_SYSTEM.md`
5. `docs/RELEASE_READINESS.md`
6. `ROADMAP.md`
7. `docs/DECISION_REGISTER.md`

Then read the relevant feature specification, source files, tests and configuration. Do not read every document indiscriminately; use the index and task scope to navigate.

## 2. Source-of-truth hierarchy

When sources disagree, use this order:

1. Explicit latest Owner decision in the conversation or approved decision record.
2. Current source code, tests and current branch configuration.
3. `docs/RELEASE_READINESS.md` for evidence and current verification state.
4. `docs/DECISION_REGISTER.md` for settled architecture/product decisions.
5. `ROADMAP.md` and `docs/IMPLEMENTATION_BACKLOG.md` for priorities.
6. Feature specifications and the master feature-gap register.
7. Historical audits and old implementation notes.

Historical documents are evidence, not automatically current instructions. Flag contradictions and reconcile them rather than silently choosing whichever is convenient.

## 3. Branch and approval safety

- The only active development branch is `feature/standalone-core-v2`; commit all approved V2 work directly to it. `feature/standalone-core` is frozen as the historical V1/backup reference; do not develop on it.
- Do not create temporary, feature, repair, batch or overnight working branches. Do not open PRs merely to merge work back into the same active line.
- Never commit directly to `master`.
- Do not merge branches or pull requests, create public releases, deploy, install on MineKeep, change production settings, modify live data, remove existing plugins or perform migrations without explicit Owner approval.
- Do not force-push, rewrite history or delete branches. Do not create replacement branches to work around a blocked commit; stop and report the blocker.
- Do not make paid services, external accounts or new infrastructure a prerequisite without explicit approval.
- GitHub is the source of truth. Do not require the Owner to clone the repository, use SSH or install development tools.

## 4. Task contract

Every implementation batch must begin with a short internal plan containing:

- Objective and user-visible outcome.
- Included and explicitly excluded scope.
- Dependencies and affected modules/services.
- Expected source, test, config and documentation changes.
- Persistence/schema/content migration impact.
- Permission, security, economy/transaction and exploit risks.
- Performance and scheduling impact.
- Java/Bedrock compatibility considerations.
- Automated and manual acceptance criteria.
- Rollback or disable strategy.

If a task conflicts with an approved decision or requires an unapproved destructive change, stop that part and report the decision needed.

## 5. Implementation rules

- Prefer cohesive vertical slices over disconnected scaffolding.
- Reuse shared services and stable contracts; do not duplicate profiles, economy, item identity, UI, permissions, audit or persistence logic.
- Keep modules independently configurable and report readiness clearly.
- Keep optional integrations behind adapters; core features must degrade safely if an adapter is absent.
- Keep player actions in the Nether Star GUI; commands are optional shortcuts or staff/diagnostic tools.
- Preserve existing menu designs and established player journeys unless redesign is explicitly in scope.
- Unfinished destinations must be hidden, disabled or clearly marked Coming Soon.
- Use stable namespaced content IDs; never use display names as persistent identity.
- Use UUID for player identity.
- Persistent state needs schema versioning, validation, migration strategy, bounded I/O and recovery tests.
- Currency, rewards, purchases, sales and trades require idempotency and transaction safety.
- Do not perform blocking file/database/network operations on the server tick thread.
- Bound entity scans, scheduled work, queues and caches. Every repeating task must have a clear owner and shutdown path.
- Add tests for normal behaviour, invalid input, permissions, retries, persistence/restart and failure recovery as relevant.
- Do not add third-party gameplay dependencies or copy upstream code/assets/JARs without verified licence and provenance.

## 6. Batch size and coordination

- Group systems that share foundations and can be tested together.
- Keep unrelated risky systems in separate batches.
- Identify shared-file ownership before parallel work. Only one agent/batch may edit a shared contract, bootstrap, central menu registry, build file or shared persistence model at a time.
- Parallel agents may research, audit or implement isolated modules only when interfaces and file ownership are agreed first.
- Integrate in dependency order; do not allow multiple agents to independently invent competing APIs.
- Each batch ends with a consolidated review, tests, index/documentation refresh and handover.

## 7. Verification and honesty

Use these exact evidence levels:

- **Planned:** no confirmed implementation.
- **Implemented (unverified):** source exists; build/runtime/feature proof is outstanding.
- **Code reviewed:** relevant logic and integration have been inspected.
- **Build verified:** clean CI build, tests and packaging succeeded.
- **Runtime verified:** clean enable/disable and restart on the stated target runtime.
- **Feature verified:** acceptance tests prove the stated workflow and important failure paths.
- **Release ready:** all release gates and Owner approvals are satisfied.

Never infer a successful build from existing `build/` files, a previous JAR, IDE output or a workflow that failed before executing steps. Cite the exact run/commit and test result.

## 8. Required handover

At the end of each batch report:

1. Branch and exact commit SHA.
2. What changed and why.
3. Files/modules changed.
4. Tests run and exact outcomes.
5. Build/runtime/feature evidence level.
6. Known limitations and risks.
7. Config/data changes and rollback/disable method.
8. Docs/index/roadmap updates.
9. Recommended next batch and its dependencies.

Do not claim completion if required acceptance criteria remain unverified.


## 9. Extended unattended source-build sessions

The Owner may explicitly start a long session using the [Overnight Source-Build Roadmap](docs/OVERNIGHT_BUILD_ROADMAP_2026-11-14.md). When asked to run that roadmap:

- Work through all ready, approved batches in dependency order without asking for confirmation after each batch and without routine mini-reports.
- Commit coherent V2 checkpoints on `feature/standalone-core-v2`; do not create a branch per batch.
- Keep a session ledger and update the active work log, relevant specifications, roadmap and generated indexes.
- If one batch needs an unresolved Owner decision, mark it blocked and continue with independent safe work. Do not invent consequential policy.
- Stop only when a safety/approval boundary is reached, a shared dependency blocks all remaining work, or no approved batch can progress.
- Source-build sessions are source/docs/tests authoring only unless the Owner explicitly reopens another gate. Do not run the consolidated JAR build, deploy, merge, publish, change MineKeep/live servers or modify live data under this standing instruction.
- Do not claim authored tests were executed. Keep Player Vitality disabled until its separate build and disposable-Paper acceptance gate passes.
- Send one consolidated final report at the end, not progress reports between batches.
