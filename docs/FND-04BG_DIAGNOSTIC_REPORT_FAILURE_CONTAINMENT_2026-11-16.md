# FND-04BG — Contain diagnostic-report write failures in Test Mode — 2026-11-16

`Platinum.writeDiagnosticReport()` already wrote reports to the captured session namespace and logged only a generic success message in TEST. Its failure handler still emitted the full `IOException` and stack trace to the shared server logger.

Under TEST scope, report-write failures are now recorded as a generic `DiagnosticService` error in the session report; LIVE retains its existing server-log behavior. This prevents a test namespace path or filesystem failure detail from escaping into shared logs.

No report write was triggered and no live files were touched. Tests/build/runtime were not run.