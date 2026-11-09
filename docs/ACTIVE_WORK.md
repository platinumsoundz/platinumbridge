# PlatinumBridge — Active Work Handover

**Last updated:** 2026-11-09  
**Active branch:** `feature/standalone-core`  
**Verified HEAD before this handover update:** `209111ad4d0bf1dff74dd73123093a8e42aeded8`  
**Current work:** Batch 1 — shared foundations / diagnostics  
**Release status:** Not release-ready

## Owner rules

- Work on `feature/standalone-core`; GitHub is the source of truth.
- Do not merge, release, deploy, alter the live MineKeep server, migrate data or change production settings without explicit approval.
- No local clone or SSH workflow is required.
- Report source implementation, build verification and runtime verification separately.
- Failed hosted CI runners are not a development gate. Do not repeatedly retry or wait on them; continue source review, documentation and implementation. Build/runtime evidence is tracked separately.
- Preserve the tracked `server/` snapshot and `libs/` binaries unless a verified backup and separate Owner decision authorise a change.
- Routine gameplay actions should use the Nether Star GUI, not require chat commands.

## Batch 0 — COMPLETE

Repository navigation, operating guidance, index outputs and audit dispositions are committed on this feature branch. Build execution and runtime acceptance are separate verification items, not Batch 0 gates.

Completed:
- Root README and `AGENTS.md` establish project navigation, source-of-truth order, safety boundaries and agent task rules.
- `docs/DEVELOPMENT_OPERATING_SYSTEM.md` defines agent roles, indexing, parallel-work boundaries and batches 0–8.
- `docs/generated/PROJECT_INDEX.md` and `PROJECT_INDEX.json` inventory 115 main Java files, 31 test Java files, 48 Markdown documents, resources, workflows, config keys and 52 reference JAR names.
- `tools/project_index.py` generates/checks both indexes deterministically. It is path/filename-based, not a Java parser or dependency graph.
- Weekly/manual Gradle verification and project-index workflows are defined; their source has been reviewed, but successful execution is not claimed.
- PR template and structured bug/feature issue forms are present.
- Removed 106 generated/local files from `.idea/`, `.gradle/` and `build/`; ignore rules prevent new local server/library snapshots without untracking existing assets.
- Repository hygiene and dependency registers now reflect the active branch's actual Gradle metadata.

Retained by design:
- `server/`: 182 tracked files including three world folders. Preserve because it may contain valuable builds/state; archive only after a verified backup and Owner decision.
- `libs/`: 52 JARs plus two non-JAR files. Not declared as Gradle dependencies or packaged. Upstream, licence and live-server provenance remain unverified; do not bundle or redistribute.
- `pom.xml`: retained as legacy compatibility metadata. Gradle is canonical; checked workflows invoke Gradle, not Maven.
- No Git history rewrite or fresh-repository migration.

Evidence boundary:
- Index entries are navigation hints inferred from paths/filenames; they do not prove Java declarations, registration, dependencies or runtime.
- No current JAR is build-verified; no clean Paper boot or player acceptance test is verified.
- No MineKeep files, live settings, player data or world data were changed.
- No merge, release or deployment was performed.

## Batch 1 — shared foundations / diagnostics

**Tracker:** [Issue #6](https://github.com/platinumsoundz/platinumbridge/issues/6).

Implemented in source (not build-verified):
- Diagnostic severity, phase, immutable entry and collector services.
- Unique IDs, repeated-condition grouping, first/last occurrence, repeat counts, recovery notes, common secret redaction and bounded collection.
- Atomic latest report at `plugins/Platinum/diagnostics/latest-report.txt`.
- Module startup/dependency/shutdown diagnostics and safe registration; failed prerequisites block dependants while independent modules continue.
- Task failure recording and cancellation for a repeating task that throws, without cancelling unrelated tasks.
- Separate guarded bootstrap stages for modules, events, commands and menus.
- Developer diagnostics command and Nether Star menu entry.
- Unit tests for dependency readiness, diagnostic grouping, redaction, recovery markers and bounded collection.

Remaining Batch 1:
1. Fine-grained event-handler failure boundaries and runtime health checks.
2. Typed configuration/settings registry, validation and safe reload/preview.
3. Permissions/capabilities and audit integration.
4. Searchable/paginated Nether Star diagnostics dashboard and deeper module/config checks.
5. Failure-injection tests for constructor continuation, dependency blocking, task cancellation and cleanup continuation.
6. Continue source review; record build/runtime evidence separately.

## Next actions

1. Continue Batch 1 in coherent, reviewable commits.
2. Keep shared content/entity contracts aligned before expanding creatures and vehicles.
3. Update this handover and roadmap after each substantial batch.
