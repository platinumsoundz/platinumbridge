# PlatinumBridge — Active Work Handover

**Last updated:** 2026-11-09  
**Active branch:** `feature/standalone-core`  
**Current work:** Batch 2 — complete player journey and shared data contracts
**Release status:** Not release-ready
**Last verified source HEAD before this handover update:** `72304e15d6412a9e94af9e28d8d2b283b4e68a67`

## Owner rules

- Work on `feature/standalone-core`; GitHub is the source of truth.
- Do not merge, release, deploy, alter the live MineKeep server, migrate data or change production settings without explicit approval.
- No local clone or SSH workflow is required.
- Report source implementation, automated test execution, build verification and runtime verification separately.
- Continue source review and implementation independently of hosted build automation; do not wait on it or make it a development plan dependency.
- Preserve the tracked `server/` snapshot and `libs/` binaries unless a verified backup and separate Owner decision authorise a change.
- Routine gameplay actions should use the Nether Star GUI, not require chat commands.

## Batch 0 — COMPLETE

Repository navigation, agent operating guidance, generated indexes and repository hygiene dispositions are complete on this branch.

- README and `AGENTS.md` establish project navigation, source-of-truth order, safety boundaries and agent task rules.
- Development operating guide defines agent roles, indexing, parallel-work boundaries and the batch sequence.
- Markdown and JSON project indexes inventory source/test files, configuration keys, resources, workflows and retained reference JAR names.
- Deterministic index generator and project-index workflow are committed.
- PR template and structured issue forms are present.
- Removed 106 generated/local files from `.idea/`, `.gradle/` and `build/`.
- Preserved `server/` world data and `libs/` reference binaries. Gradle is canonical; `pom.xml` remains legacy metadata.

## Batch 1 — COMPLETE (source implementation)

**Tracker:** [Issue #6](https://github.com/platinumsoundz/platinumbridge/issues/6).

### Implemented

- Bounded, de-duplicated diagnostics with stable IDs, severities, phases, timestamps, recovery notes, redaction, report writing, search and pagination.
- Isolated bootstrap stage runner: a failed independent stage does not prevent later stages from running.
- Module registry catches constructor, dependency declaration, startup, rollback and shutdown failures; detects dependency cycles and blocks affected modules/dependants.
- Module resource scopes isolate task and cleanup failures.
- Per-listener event registration boundaries. Three consecutive failures disable only the affected handler; successful calls reset the failure counter.
- Periodic runtime health monitoring for module-state transitions, data-folder writability and configuration validation.
- Typed safety-critical configuration schema with range/type validation and safe in-memory fallbacks.
- Safe config reload: malformed YAML is rejected before active config reload; validation itself does not write invalid values back to disk; a later explicit save may persist corrected in-memory values.
- Named capability registry for admin/developer operations; unknown capabilities fail closed.
- Developer setting changes use typed allowlists, validation, confirmation and audit reporting.
- Audit queue overflow and write/flush failures feed into diagnostics; failed writes retain queued records.
- Nether Star diagnostics dashboard has clickable details, pagination and search via `/platinum diagnostics search <words> [page]`.
- Configuration commands provide permission-gated validation, read-only preview and controlled reload.

### Tests added (16 focused test cases; not executed in a verified build)

- Diagnostic grouping/redaction/recovery/bounds/search.
- Module dependency readiness and cycle detection.
- Event handler circuit-breaker reset/threshold.
- Independent bootstrap-stage continuation after injected failure.
- Config schema validation/fallback.
- Capability mapping and fail-closed behaviour.

### Evidence boundary

Batch 1 source implementation and test additions are committed. The tests have not been run in a verified build, and no clean Paper boot or player acceptance test is claimed. Runtime testing remains a separate verification step; it does not hold up the next source-development batch.

## Batch 2 — next

1. Complete the profile → action → progression/skill → reward → item identity → GUI/HUD → persistence/audit journey.
2. Check every profile repository and write path for atomicity, rollback, schema versioning and restart safety.
3. Establish shared content/entity identity contracts before expanding creatures and vehicles.
4. Keep all player-facing actions accessible through the Nether Star menu and gate unavailable destinations.

## Preserved data and release boundary

- `server/`: 182 tracked files including three world folders. Preserve until a verified backup and separate Owner decision.
- `libs/`: 52 JARs plus two non-JAR files. Not declared as Gradle dependencies or packaged. Provenance/licences remain unverified; do not bundle or redistribute.
- `pom.xml`: retained as legacy compatibility metadata.
- No Git history rewrite, live MineKeep change, player/world data change, merge, release or deployment has occurred.
