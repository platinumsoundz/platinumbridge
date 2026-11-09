# PlatinumBridge Diagnostics and Recovery

**Status:** First implementation tranche — source implemented, build/runtime verification outstanding.  
**Owner direction:** collect multiple independent failures in one pass; isolate a failed subsystem where safe; never hide an exception or continue through unsafe state.

## Goals

PlatinumBridge diagnostics must turn a noisy, one-error-at-a-time startup experience into a bounded, de-duplicated report. The system records which subsystem failed, when it failed, how often it repeated, whether recovery was recorded, and whether other systems could continue.

Diagnostics are a core platform service, not an optional third-party plugin.

## Safety rules

1. **Continue independent work, not unsafe dependent work.** A failed module is rolled back and marked failed. Modules that require it are marked blocked. Unrelated modules continue initialising.
2. **Never swallow an exception silently.** A new failure is logged with its stack trace and receives a stable diagnostic ID. Reports contain sanitised summaries.
3. **Never fake success.** A failed save, transaction, permission check or data migration remains failed. Do not retry non-idempotent operations automatically.
4. **Isolate repeating tasks.** A repeating task registered through ModuleContext is cancelled if it throws, and the failure is recorded against its owning module. Other module tasks continue.
5. **Keep diagnostics bounded.** At most 500 unique conditions are retained in memory per plugin run. Repeated identical conditions increment an occurrence counter instead of creating console spam.
6. **Protect secrets.** Diagnostic summaries redact common password, token, secret, API-key and authorization assignments. Full stack traces go to the normal server logger, not the exported summary.
7. **Preserve a critical stop.** If core bootstrap cannot safely construct the platform or establish required invariants, PlatinumBridge records a CRITICAL diagnostic and disables itself rather than running in a corrupt state.

## Severity

| Severity | Meaning | Default response |
|---|---|---|
| INFO | Normal disabled/diagnostic state | Continue |
| WARNING | Optional capability unavailable or cleanup issue | Continue where safe |
| ERROR | A module, task, event, command or menu path failed | Isolate affected component; continue independent setup |
| CRITICAL | Core bootstrap or integrity failure | Stop unsafe plugin startup |

## Diagnostic identity and grouping

Each unique condition receives an ID such as `PB-SHOP-0001`. The collector groups entries by severity, subsystem, lifecycle phase, exception type and sanitised message. It stores first/last occurrence, count, recovery status and a concise recovery note.

The collector caps memory at 500 unique entries. If the cap is exceeded, the oldest entries are removed and the omitted count is reported. This avoids unbounded memory use during repeated runtime failures.

## Current implementation

- `DiagnosticService`: thread-safe bounded collector, stable IDs, deduplication, severity, phase, occurrence count, recovery marker, common secret redaction and report writer.
- `DiagnosticEntry`, `DiagnosticSeverity`, `DiagnosticPhase`: immutable diagnostic data and controlled categories.
- `ModuleRegistry`: records disabled modules, blocked dependencies, startup failures, rollback failures and shutdown failures. Existing module-level isolation remains in place.
- `ModuleContext`: guarded repeating/one-shot tasks record runtime failures; a failed repeating task is cancelled. Resource cleanup failures are collected while remaining resources continue closing.
- `Platinum` bootstrap: diagnostics starts before configuration. Independent event, command and menu setup blocks are attempted separately. Unsafe core bootstrap failure is recorded as CRITICAL.
- Report output: `plugins/Platinum/diagnostics/latest-report.txt`, written after startup and during orderly shutdown.

## Not yet implemented

- Fine-grained per-listener event-handler boundaries. Bukkit listener exceptions outside ModuleContext task wrappers still rely on the server logger until those handlers are individually guarded or routed through a shared event adapter.
- Per-listener event-handler failure boundaries. Bukkit listener exceptions outside ModuleContext task wrappers still rely on the server logger until those handlers are individually guarded or routed through a shared event adapter.
- Full configuration schema validation and per-key diagnostics.
- Deep read/write storage checks and dependency-cycle validation.
- A full searchable/paginated Nether Star diagnostic dashboard; the current menu entry provides a concise chat summary, and the staff command provides the recent list.
- Live report refresh/rotation and historical report retention. The current report file is a latest-run snapshot and is overwritten on the next write.
- Automated recovery policies beyond cancelling a repeating task that throws and rolling back a failed module.
- Cross-platform Java/Bedrock diagnostic presentation and performance profiling.

## Acceptance tests

1. Two identical failures produce one ID and increment its occurrence count.
2. More than 500 unique conditions never grow the in-memory collector beyond its cap; the dropped count increases.
3. Exported reports redact common secret assignments and contain no raw secret value.
4. Recovery markers are retained in the report.
5. A module startup exception rolls back that module and independent modules still initialise.
6. A required dependent is blocked with a reason when its prerequisite fails.
7. A failing repeating task is cancelled and other module tasks continue.
8. A failed cleanup resource is recorded and later resources still close.
9. A critical bootstrap failure produces a report and disables the plugin.
10. Clean startup, shutdown and restart preserve the expected report and do not duplicate registrations.

## Rollback and operational impact

This tranche adds no configuration migration and does not change player data, world data, economy balances or item formats. If diagnostics causes an issue, revert the diagnostics integration commits on the development branch; do not remove the original module isolation. The standalone collector is only wired into the plugin bootstrap and module lifecycle.

No live MineKeep deployment is authorised or implied.
