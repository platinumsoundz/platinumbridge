# V1.6 MineKeep diagnostic report — root-cause fix

**Date:** 2026-11-17  
**Affected source:** `master` (V1 reference) and `feature/standalone-core` (V2 continuation)  
**Runtime report reviewed:** `latest-report (7).txt`, generated 2026-11-17 06:13:12 UTC.

## 1. Original report

- 84 INFO entries.
- 94 WARNING entries.
- 0 ERROR entries.
- 0 CRITICAL entries.
- 0 entries dropped by the bounded collector.

The warnings were not 94 independent gameplay failures:

1. Four feature-owner warnings appeared at startup for deliberately disabled configuration:
   - `trade-escrow`
   - `vehicles-core`
   - `vehicles-garage`
   - `vehicles-racing`

2. Ninety additional feature warnings were created during shutdown. `ModuleRegistry.disableAll()` changed successfully running modules to `DISABLED`, then the final feature-state refresh treated that normal shutdown state as a validation failure and recorded warnings. The four startup warning IDs also appeared again at shutdown and were grouped as repeated occurrences.

3. The 84 INFO entries were routine bootstrap and successful module/event-registration records. They made the file longer without identifying a fault.

## 2. Root-cause corrections

### Intentional module disablement is not a validation failure

`FeatureRegistry.resolve()` now distinguishes:
- owner module `DISABLED` → feature `DISABLED`, with no warning;
- owner missing, failed, blocked or otherwise unavailable → feature `BLOCKED`, preserving actionable validation reporting;
- owner enabled/enabling → normal dependency and configuration resolution.

This keeps intentionally disabled Trade and Vehicles features quiet without enabling them.

### Shutdown does not run failure validation

The final feature refresh in `ModuleRegistry.disableAll()` now calls `resolveFeatureStates(false)`. Shutdown state is still refreshed for snapshots, but is not emitted as a new validation warning.

### Routine INFO details are summarised, not dumped

`DiagnosticService.writeReport()` now omits INFO entries from the detailed report while retaining summary counts for INFO, WARNING, ERROR and CRITICAL. Genuine warnings/errors remain in the report. If there are no actionable entries, the report says so explicitly.

## 3. Regression coverage added

- `FeatureRegistryTest`: an intentionally disabled owner produces a DISABLED feature state, not BLOCKED.
- `DiagnosticServiceTest`: routine INFO entries are counted and omitted from detailed output; an all-INFO report produces a concise no-actionable-diagnostics summary.
- Existing blocked-owner and dependency-failure tests remain in place.

## 4. Expected next report

For the same healthy runtime/configuration, the 84 routine INFO details should no longer be expanded, and the four intentionally disabled owner states plus shutdown-only states should no longer create warnings. Any genuine startup, validation, runtime or shutdown failure will still be reported.

The exact next counts cannot be guaranteed until a new JAR is built and tested on the target server. The source fixes are committed on both branches, but no local Gradle build or MineKeep retest has yet verified them.

## 5. CI status

GitHub Actions runs for the V2 branch were marked failed before any job steps began: job metadata showed no runner name and an empty steps list. The build/test workflow therefore supplied no compilation or test result; this is not evidence of a source compilation failure. Local Termux verification remains required.
