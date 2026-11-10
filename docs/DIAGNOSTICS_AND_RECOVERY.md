# PlatinumBridge Diagnostics and Recovery

**Status:** Batch 1 source implementation complete; automated tests added; build and Paper runtime verification remain separate evidence items.  
**Owner direction:** collect independent failures in one pass, isolate unsafe components, continue safe independent work, and never hide exceptions or fake recovery.

## Operating rules

1. Continue independent work, not unsafe dependent work. A failed module is rolled back and marked failed; dependants are blocked; unrelated modules continue.
2. Every caught failure receives a diagnostic ID and a server-log stack trace. Reports contain sanitised summaries.
3. Never automatically retry non-idempotent saves, transactions or migrations.
4. A failing repeating task is cancelled without cancelling unrelated module tasks. A one-shot failure is recorded.
5. Listener methods are registered individually. A failing handler does not prevent other handlers from registering or running. Three consecutive failures disable only that handler; a successful call resets its consecutive-failure counter.
6. Keep diagnostics bounded to 500 unique conditions per plugin run. Repeated conditions increment occurrence counts.
7. Redact common password, token, secret, API-key and authorization assignments in diagnostic summaries. Full exception traces remain in the normal server log.
8. If a core invariant cannot be established safely, record CRITICAL and disable the plugin. Optional health-monitor or UI setup failures do not abort unrelated bootstrap stages.

## Severity

| Severity | Meaning | Default response |
|---|---|---|
| INFO | Normal startup, disabled state or recovery | Continue |
| WARNING | Optional capability unavailable or recoverable cleanup issue | Continue where safe |
| ERROR | A module, task, event handler, command or menu path failed | Isolate affected component; continue independent work |
| CRITICAL | Core integrity, persistence or repeated handler failure | Stop/disable the affected unsafe component |

## Implemented source

### Collection and reports

- `DiagnosticService`: thread-safe collector, stable IDs, grouping, first/last occurrence, repeat counts, recovery markers, bounded memory, redaction and atomic report writing.
- `DiagnosticEntry`, `DiagnosticSeverity`, `DiagnosticPhase`: immutable diagnostic data and controlled categories.
- Latest report: `plugins/Platinum/diagnostics/latest-report.txt`; written after startup and during orderly shutdown. A manual report refresh is available through the staff diagnostics command.
- Search API supports case-insensitive query, severity filtering, newest-first ordering, bounded pagination and lookup by diagnostic ID.

### Startup and module recovery

- `BootstrapStageRunner` executes independent bootstrap stages and records a failed stage without skipping later stages.
- `ModuleRegistry` isolates module constructor, dependency declaration, enable, rollback and shutdown failures.
- Dependency graph preflight detects cycles. Affected modules are blocked before startup; dependants are then blocked through normal readiness checks.
- `ModuleContext` owns listeners, tasks and closeable resources. Cleanup continues after an individual resource fails.

### Event and task boundaries

- `GuardedEventRegistrar` discovers annotated listener methods and registers each independently through Bukkit's event executor.
- Each handler has its own consecutive-failure circuit breaker. At three consecutive failures the handler is disabled and a CRITICAL recovery diagnostic is recorded; other handlers remain registered.
- Module repeating tasks are cancelled after their own failure; unrelated tasks continue.
- Command and Nether Star menu listener registration use the same guarded event path.

### Runtime health

- `RuntimeHealthMonitor` checks module state transitions and plugin data-folder writability.
- It periodically revalidates the safety-critical configuration schema. Invalid values receive a safe in-memory fallback and a diagnostic.
- The monitor is low-frequency and self-isolates its own check failures.

### Configuration and capabilities

- `ConfigSchema` validates an explicit typed allowlist of safety-critical module, progression, HUD, movement and mechanic settings.
- Invalid types/ranges are replaced in memory with documented safe defaults. Validation itself does not write the YAML file; a later explicit save may persist the corrected in-memory values.
- `ConfigurationEngine.reloadValidated()` parses the candidate YAML before reloading. Malformed YAML is rejected and leaves the active configuration unchanged.
- `CapabilityService` maps named admin/developer capabilities to existing Bukkit permission nodes. Unknown capability IDs fail closed.
- Developer settings remain code-registered, typed and validator-backed; sensitive changes require confirmation and all changes/failures are audited.

### Audit integration and operator UI

- Audit queue overflow and persistence/flush failures are reported to diagnostics; queued records are retained when a write fails.
- Developer-setting changes and denied capability requests are audited where the audit service is available.
- The Nether Star System Diagnostics entry opens a searchable, paginated dashboard with clickable detail pages.
- `/platinum diagnostics search <words> [page]` filters the same dashboard; `/platinum diagnostics <page>` navigates unfiltered results; `/platinum diagnostics report` refreshes the saved report.
- `/platinum debug` is the short console-friendly overview. `/platinum debug help` lists the available sections.
- `/platinum debug core` checks plugin lifecycle, server/API and Java versions, command bindings and menu-service initialisation.
- `/platinum debug modules [page]` lists module states and their recorded last errors, 10 lines per page.
- `/platinum debug integrations [page]` lists installed external plugins and enabled/disabled state, 10 lines per page. This is a presence check, not proof of compatibility or safe coexistence.
- `/platinum debug errors [page]` lists the retained diagnostic collector entries, 10 lines per page, with severity counts and recovery markers. It includes all retained entries (up to the collector's 500-entry bound).
- `/platinum debug storage` checks data-folder existence/writability and whether the latest diagnostic report exists. It does not write test files or prove that every store can save and reload.
- `/platinum debug all [page]` combines core, modules, installed plugins, recorded diagnostics and storage checks into 10-line pages. Use the page number shown in the output to continue.
- `/platinum debug test menu` and `/platinum debug test commands` remain available. Console cannot render a player's inventory or verify per-player permissions.
- Debug commands are read-only and available to console. Player use requires `developer.diagnostics`. Admin module/health/config actions remain separately permission-gated. Configuration commands do not install or deploy anything.
- Status labels describe the scope actually checked. Runtime gameplay, GUI rendering, individual player permission outcomes, deep persistence round-trips, integration compatibility and performance under load still require dedicated tests. The collector reports only conditions that code has detected and recorded; it cannot promise to find every latent bug.

## Automated test coverage added

**16 focused test cases were added or extended in this batch.**

- Diagnostic grouping, secret redaction, recovery markers, bounded storage, search and pagination.
- One-shot repeating-task failure isolation and reverse-order cleanup continuation after a resource failure.
- Dependency readiness and dependency-cycle detection.
- Handler circuit-breaker threshold and reset behaviour.
- Independent bootstrap stage continuation after an injected failure.
- Configuration type/range fallback behaviour.
- Capability mapping, duplicate registration and unknown-capability denial.

**Evidence status:** tests are committed but have not been executed in a verified build in this handover. No Paper runtime or player acceptance test is claimed.

## Remaining future hardening (not Batch 1 completion gates)

- Expand the typed configuration schema to cover every gameplay key and add per-setting reload policies, preview/apply/cancel and migration support.
- Add explicit deep storage read/write probes, persistence latency metrics and audit backlog thresholds.
- Add optional integration capability adapters and cross-platform diagnostics presentation.
- Add long-term report rotation/history and an operator export workflow.
- Run the unit suite, clean build, disposable Paper boot and deliberate failure-injection acceptance when a test environment is available.

## Safety and rollback

This work adds no player-data migration and changes no economy balances, world data or live MineKeep configuration. All changes remain on the development branch. No merge, release, deployment or live-server operation is authorised or implied.
