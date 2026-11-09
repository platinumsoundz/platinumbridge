# PlatinumBridge — Active Work Handover

**Last updated:** 2026-11-09  
**Active branch:** `feature/standalone-core`  
**Last recorded branch HEAD before this handover file:** `faa42d004cafd4543f7846039aa6dcc1d126a9f2`  
**Current batch:** Batch 0 — Repository and build reliability  
**Release status:** Not release-ready

This is the fast-resume page for the next coding-agent session. Update it at the end of each meaningful batch/session.

## Current objective

Make the repository easy for agents to understand and navigate, make GitHub automation useful and reliable, and establish a repeatable batch workflow before expanding major gameplay systems.

## Completed in the current workflow pass

- Rewrote root `README.md` as the main project introduction and navigation page.
- Added root `AGENTS.md` with source-of-truth order, safety rules, task contract, batch coordination and evidence requirements.
- Added `docs/DEVELOPMENT_OPERATING_SYSTEM.md` with specialist agent roles, generated indexing design, parallel-work boundaries and Batches 0–8.
- Added `tools/project_index.py`, a deterministic Python standard-library index generator for Java source/types, tests, module/service candidates, configuration keys, docs, resources and workflows.
- Added `.github/workflows/project-index.yml` to generate and upload the index.
- Replaced the old hourly roadmap workflow with a weekly/manual Gradle verification workflow.
- Added a pull request template and structured bug/feature issue forms.
- Updated `.gitignore` to ignore future IDE/editor state.

## Verification status and blockers

- The new Project Navigation Index workflow has been triggered repeatedly by branch commits, but the observed jobs report failure with zero steps and no downloadable logs. This does **not** prove the index script failed; the runner/orchestration issue remains unresolved.
- The Gradle build workflow has not yet produced a successful, evidenced clean build and JAR.
- No clean Paper runtime boot or player acceptance test is verified.
- The generated project index is currently a placeholder in the branch until a runner executes `python tools/project_index.py --write`; do not treat it as a completed source map yet.
- The weekly schedule in the new weekly workflow only activates once that workflow exists on GitHub's default branch. It can be manually dispatched from the feature branch. Do not merge just to activate the schedule.

## Repository audit findings

- Repository is private; GitHub default branch is `master`.
- Active development branch is `feature/standalone-core`.
- GitHub reported listed branches as unprotected at audit time.
- GitHub reported repository size at approximately 276 MB.
- Tracked tree includes `.idea/`, generated `build/` output, `server/` and many binary JARs under `libs/`.
- No historical files, server data or binary libraries were deleted or moved.
- `.gitignore` does not untrack files already committed. A provenance/data/licence audit is still required before cleanup.
- Branch protection is recommended but not configured by this work.

## Next actions — in order

1. Diagnose why GitHub Actions jobs are failing before their first step (runner allocation/orchestration); obtain a run with actual step logs.
2. Execute the project index generator in CI; inspect its output and fix any parser/link issues.
3. Obtain a clean Gradle `clean test build` and verified JAR with checksum.
4. Audit tracked `.idea/`, `build/`, `server/` and `libs/` for purpose, size, secrets/player data, provenance and licence; propose safe cleanup without deleting anything.
5. Configure branch protection for `master` and the active development branch after CI checks are stable.
6. Create GitHub labels and milestones for batches, domains, risk and verification status.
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
