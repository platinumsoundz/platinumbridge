# PlatinumBridge — Active Work Handover

**Last updated:** 2026-11-09  
**Active branch:** `feature/standalone-core`  
**Last verified branch HEAD before this handover update:** `ad42b2323f46725c1535299c1b17fd659b126e0c`  
**Current batch:** Batch 1 — Shared platform foundations (first diagnostics tranche)  
**Release status:** Not release-ready

This is the fast-resume page for the next coding-agent session. Update it at the end of each meaningful batch/session.

**Batch 0 tracker:** [Issue #5 — Restore CI runner, generate agent index, finish repository audit](https://github.com/platinumsoundz/platinumbridge/issues/5).  
**Batch 1 tracker:** [Issue #6 — Shared platform foundations: diagnostics, lifecycle isolation and recovery](https://github.com/platinumsoundz/platinumbridge/issues/6).

## Current objective

Make the repository easy for agents to understand and navigate, make GitHub automation useful and reliable, and establish a repeatable batch workflow before expanding major gameplay systems.

## Completed in the current workflow pass

- Rewrote root `README.md` as the main project introduction and navigation page.
- Added root `AGENTS.md` with source-of-truth order, safety rules, task contract, batch coordination and evidence requirements.
- Added `docs/DEVELOPMENT_OPERATING_SYSTEM.md` with specialist agent roles, generated indexing design, parallel-work boundaries and Batches 0–8.
- Expanded `tools/project_index.py` to generate deterministic Markdown and JSON indexes, redact secret-like configuration values, and distinguish heuristic matches from verified dependencies.
- Updated `.github/workflows/project-index.yml` to check the committed index before generating review artifacts; the prior write-then-check sequence could not detect stale files.
- Updated the weekly verification workflow to retain both index formats and verify the JAR before index validation can affect that step.
- Replaced the old hourly roadmap workflow with a weekly/manual Gradle verification workflow.
- Added a pull request template and structured bug/feature issue forms.
- Updated `.gitignore` to ignore future IDE/editor state.
- Added `.github/workflows/runner-diagnostics.yml`, a minimal `ubuntu-24.04` smoke test intended to isolate hosted-runner allocation from Gradle/project failures.
- Corrected a malformed branch-protection sentence in the development operating guide.
- Removed 106 tracked generated/local files from .idea/, .gradle/ and build/ in commit c04c9ede8e1f72bc2490138203c4928d502aae03.
- Added /server/ and /libs/ ignore rules to prevent new runtime snapshots and downloaded JARs, without untracking existing files.
- Added docs/REPOSITORY_HYGIENE_AUDIT.md with tracked-tree sizes, server/world preservation findings, library provenance requirements and remaining cleanup decisions.

## Verification status and blockers

- The Project Navigation Index and Gradle build workflows have previously failed before executing steps (`runner_id=0`, zero steps, no usable logs/artifacts). This does **not** prove the index script or Java source failed; runner allocation remains the first blocker.
- The isolated runner diagnostic ran as [run 42698398428](https://github.com/platinumsoundz/platinumbridge/actions/runs/42698398428) and failed with zero steps; fetching its log returned a missing-blob response. This reproduces the hosted-runner allocation problem outside Gradle.
- The latest observed project-index run [42698753899](https://github.com/platinumsoundz/platinumbridge/actions/runs/42698753899) also failed with zero steps and no log blob. No script execution evidence exists.
- The Gradle build workflow has not yet produced a successful, evidenced clean build and JAR.
- No clean Paper runtime boot or player acceptance test is verified.
- The committed Markdown index is still a placeholder and the JSON index is not yet generated. The first successful index workflow should upload both generated files as artifacts; commit those generated outputs back to the feature branch before treating the index as current.
- The weekly schedule in the new weekly workflow only activates once that workflow exists on GitHub's default branch. It can be manually dispatched from the feature branch. Do not merge just to activate the schedule.

## Repository audit findings

- Repository is private; GitHub default branch is `master`.
- Active development branch is `feature/standalone-core`.
- GitHub reported listed branches as unprotected at audit time.
- GitHub reported repository size at approximately 276 MB.
- The initial tracked tree contained `.idea/`, generated `build/` output, `server/` and many binary JARs under `libs/`; the generated/local `.idea/`, `.gradle/` and `build/` files have now been removed from the active branch.
- `server/` remains tracked and contains three world folders with region/entity data plus Paper runtime files. No playerdata/advancements/stats paths were present in the tree listing, but world data is still preserved as potentially valuable user content.
- `libs/` remains tracked and contains 52 JARs (approximately 119 MB); their origin/licences and actual use are not yet verified. The current Gradle build does not declare them as dependencies.
- The GitHub repository size may remain high because normal commits do not purge historical Git objects.
- No historical files, server data or binary libraries were deleted or moved.
- `.gitignore` does not untrack files already committed. A provenance/data/licence audit is still required before cleanup.
- Branch protection is recommended but not configured by this work.

## Next actions — in order

1. Inspect the new runner diagnostic workflow run. If it also fails before its first step, treat this as a hosted-runner/service issue and retry later or use GitHub Actions support/status rather than changing project code blindly.
2. Once a runner starts, inspect the Markdown/JSON index artifacts, correct any script issues, and commit the generated outputs.
3. Obtain a clean Gradle `clean test build` and verified JAR with checksum.
4. Complete the per-JAR provenance/licence review and decide whether the server snapshot should be archived separately; preserve both until then.
5. Confirm whether pom.xml is intentionally retained or legacy-only.
6. Configure branch protection for master and the active development branch after CI checks are stable; create labels/milestones if the GitHub connector or repository settings expose the required actions.
7. Batch 1 has now started under explicit Owner approval. Keep implementation source-reviewed and isolated while the hosted-runner/build verification blocker remains unresolved.

## Session handover template

At the end of each session update:

- Branch and exact HEAD.
- Batch and objective.
- Files changed.
- Tests/builds run and evidence.
- Current blockers.
- Decisions needed from Owner.
- Next 3 concrete actions.


## Batch 1 — first implementation tranche (2026-11-09)

**Tracker:** [Issue #6 — Shared platform foundations](https://github.com/platinumsoundz/platinumbridge/issues/6).

### Implemented in source (not build-verified)

- Added `DiagnosticSeverity`, `DiagnosticPhase`, immutable `DiagnosticEntry` and `DiagnosticService`.
- Diagnostic collector assigns stable IDs, groups repeated conditions, tracks first/last occurrence and count, records recovery notes, redacts common secret assignments, and bounds memory to 500 unique conditions.
- Added atomic latest-report output at `plugins/Platinum/diagnostics/latest-report.txt`; report is written after startup and during orderly shutdown.
- Connected `ModuleRegistry` to diagnostics for enabled/disabled modules, blocked dependencies, isolated constructor/registration failures, failed startup, failed rollback and shutdown failures.
- Added `registerSafely` so each module is constructed and registered independently; a failed prerequisite causes dependent modules to be blocked while independent modules continue.
- Added explicit service dependencies for HUD, Economy, Shop, Admin, Progression Gameplay, Survival, Sleeves, Movement, Aerial Traversal and Forge, and ordered registration so prerequisites start first.
- Connected `ModuleContext` to diagnostics; a repeating task that throws is recorded and cancelled without cancelling unrelated module tasks. One-shot task failures and resource-cleanup failures are also recorded.
- Plugin bootstrap now starts diagnostics before configuration. Module construction is isolated; event registration, command setup and menu setup are attempted in separate guarded stages so one of those failures does not prevent the other stages from being checked.
- Added Developer-only `/platinum diagnostics` and a System Diagnostics entry in the Nether Star main menu; the command can refresh the latest report.
- Guarded the main-menu Movement and HUD entries so unavailable modules do not open screens that would dereference missing services.
- Expanded module dependency coverage and added a unit test proving a merely REGISTERED prerequisite is not considered ready.
- Added tests for diagnostic deduplication, report redaction, recovery markers and bounded collection; logger output is suppressed in the tests to avoid flooding test logs.
- Critical core bootstrap failures are recorded with stack traces in the server log and cause the plugin to disable rather than continue in unsafe state.
- Added unit tests for deduplication, report secret redaction, recovery markers and bounded collection.
- Added `docs/DIAGNOSTICS_AND_RECOVERY.md` and linked it from README.

### Remaining Batch 1 work

1. Isolate module construction/registration so one constructor failure can be reported without abandoning safe independent module construction.
2. Add fine-grained event-handler failure boundaries and runtime health checks.
3. Add typed configuration/settings registry, validation and safe reload/preview.
4. Formalise permissions/capabilities and audit integration.
5. Expand the initial diagnostics chat summary into a searchable/paginated Nether Star dashboard and add module/config deep checks.
6. Add failure-injection tests for module constructor continuation, dependency blocking, task cancellation and cleanup continuation.
7. Verify with clean Gradle build and Paper runtime tests when GitHub Actions allocates a runner. Latest build run `42703162618` failed before any steps (`runner_id=0`, empty runner name); no compiler/test output exists.

### Verification and safety

- Latest source commit at this handover update: `66624ca71358a19aa1d53d821a75e99ee60a2a67`.
- Build/test execution: **not verified**. The prior GitHub Actions runner-allocation issue remains unresolved; no successful compiler/test output exists.
- No MineKeep files, live server settings, player data, world data, production plugins or deployment state were changed.
- No merge or release was performed.
- Diagnostic report is a latest-run snapshot, not a historical archive. The admin GUI, command, event listener wrappers, configuration schema validation and broad automatic recovery policies are not implemented yet.


### Latest source and workflow check

- Latest source commit before this handover update: `5890e11358789a91a98e07e6f586896bb74d20d1` (Nether Star diagnostics access).
- Latest documentation commit before this handover update: `1b0d17d4b1082b8f01c592f0aca201eb90182081`.
- Current observed Gradle run for the implementation tranche: [run 42703162618](https://github.com/platinumsoundz/platinumbridge/actions/runs/42703162618). Job `129452942137` reports zero steps, `runner_id=0`, empty runner name. This is still runner allocation failure, not a compiler result.
- Project index workflow also failed before useful execution. Generated project index remains unverified.
- No local clone, shell/SSH, live MineKeep, server files, player data or world data were used or changed.


### Latest verification attempt

- Latest implementation commit before this handover update: `ad42b2323f46725c1535299c1b17fd659b126e0c`.
- Gradle workflow: [run 42703460783](https://github.com/platinumsoundz/platinumbridge/actions/runs/42703460783), job `129453983770`. GitHub reports `runner_id=0`, empty runner name and zero steps. No Gradle command ran; compilation and tests remain unknown.
- Project index workflow also continues to fail before useful execution. Do not interpret these workflow failures as Java or Python test failures.
