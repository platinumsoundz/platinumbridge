# PlatinumBridge — Active Work Handover

**Last updated:** 2026-11-09  
**Active branch:** `feature/standalone-core`  
**Last verified branch HEAD before this handover update:** `b7b1e5ec8e34a4822379484d24a07e6d6087ed66`  
**Current batch:** Batch 0 — Repository and build reliability  
**Release status:** Not release-ready

This is the fast-resume page for the next coding-agent session. Update it at the end of each meaningful batch/session.

**Batch 0 tracker:** [Issue #5 — Restore CI runner, generate agent index, finish repository audit](https://github.com/platinumsoundz/platinumbridge/issues/5).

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
7. Begin Batch 1 shared platform contracts only after the build baseline is understood.

## Session handover template

At the end of each session update:

- Branch and exact HEAD.
- Batch and objective.
- Files changed.
- Tests/builds run and evidence.
- Current blockers.
- Decisions needed from Owner.
- Next 3 concrete actions.
