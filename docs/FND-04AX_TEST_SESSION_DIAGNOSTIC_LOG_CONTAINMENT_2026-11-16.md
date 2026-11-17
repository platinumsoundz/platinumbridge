# FND-04AX — Test-session diagnostics and shared-log containment — 2026-11-16

## Diagnostic logger separation

`DiagnosticService` already wrote report files under the captured scope, but its `record()` and `markRecovered()` methods still copied detailed diagnostic messages and exception types into the shared Bukkit/server logger. Under TEST scope, detailed diagnostic events and recovery notes now remain in the session-scoped report/in-memory collector and are not emitted to the shared server logger. LIVE logging is unchanged.

`Platinum.writeDiagnosticReport()` now logs only a generic message under TEST, without exposing the session directory path. A focused test verifies test diagnostic details remain in the scoped report and produce no shared logger records.

## Bootstrap shared-state boundaries

- `Platinum.onEnable()` now captures the immutable storage scope before the legacy data-directory preparation step. A future TEST scope skips the LIVE `platinum-core-v1` to `platinum-core` migration entirely; existing LIVE directories are not moved or renamed by Test Mode startup.
- The external plugin inventory and legacy adapter scan are no longer scheduled under TEST. Test Mode leaves those collections empty and emits one generic notice.
- The existing LIVE path keeps its previous migration and plugin-inventory behaviour.

## Remaining log limits

This is not a server-wide logging sandbox. Bukkit, Paper, Geyser/Floodgate, third-party plugins, direct `plugin.getLogger()` calls and host logs remain outside Platinum's diagnostic collector. The central `SERVER_LOGS_AND_EXTERNAL_DIAGNOSTICS` and `EXTERNAL_PLUGIN_AND_GENERATED_WORLD_STATE` boundaries remain UNVERIFIED. The global Test Mode activation barrier remains in place.

Tests are authored but not run. No plugin inventory scan, directory migration, live log, player/world/config data or server state was changed by this source edit.