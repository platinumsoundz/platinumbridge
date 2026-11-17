# FND-04AM — Diagnostic report session scoping — 2026-11-16

`DiagnosticService` previously wrote every generated report to the shared LIVE path `diagnostics/latest-report.txt`. That would mix Test Mode diagnostics with the normal server's report if a future test-scoped bootstrap were introduced.

The service now accepts one immutable `TestModeStorageScope` and resolves its report through `TestModeStoragePaths`. LIVE retains the historical report path. TEST reports are written under `test-<session-uuid>/diagnostics/latest-report.txt`. The collector exposes its captured scope so dependent services can verify they share the same boundary.

Report writing now also rejects a symbolic-link scope root, report directory, destination or temporary file. Existing atomic-replacement and fail-closed behaviour remains.

`Platinum.onEnable()` now captures one explicit LIVE scope before constructing diagnostics and passes that exact scope instance into `ModuleRegistry`. LIVE remains the only selectable scope; there is no config flag or user command that can select TEST. The registry's unconditional TEST rejection remains in place.

`RuntimeHealthMonitor` is explicitly LIVE-only: it validates the shared LIVE configuration and plugin data-folder health, so it now rejects a diagnostic collector with TEST scope and is skipped by bootstrap for TEST scope. Test Mode receives its own diagnostic report path, but the runtime health monitor is not activated until its observations can be session-scoped.

Added `DiagnosticServiceTest.writesTestModeReportsOnlyInsideTheSelectedSessionNamespace`, which verifies the test report is written to its session directory and no LIVE report is created. The test is authored but not run.

**Not isolated by this batch:** server console logs, Bukkit/server logs, the shared `config.yml`, setup transaction journal/backup inspection, and external plugin/server diagnostics. The diagnostic collector's in-memory events and report file are scoped; this does not claim the entire observability pipeline is isolated.

No Test Mode activation, module enablement, live player/world changes, build, CI, deployment, JAR, merge or release was performed.