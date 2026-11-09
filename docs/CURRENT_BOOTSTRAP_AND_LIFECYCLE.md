# PlatinumBridge — Bootstrap and Lifecycle

**Status:** Batch 1 bootstrap and lifecycle safety implementation is present in source. Automated tests are added; build/runtime verification remains separate.

## Current startup flow

1. Paper calls `Platinum.onEnable()`.
2. The plugin creates its bounded diagnostic collector and capability registry.
3. `ConfigurationEngine` loads the default configuration and validates safety-critical typed settings.
4. Core mechanics/reward services are constructed.
5. `ModuleRegistry` independently constructs/registers modules, validates dependency declarations, detects dependency cycles and enables modules in dependency order.
6. Each module receives a `ModuleContext` that owns listeners, scheduled tasks and closeable resources.
7. Periodic runtime health monitoring starts if its scheduler setup is available.
8. Independent event, command and menu bootstrap stages execute through `BootstrapStageRunner`; one failed stage does not skip the next.
9. Listener methods are individually registered by `GuardedEventRegistrar`.
10. The diagnostic snapshot is written after startup and during orderly shutdown.

## Failure and recovery behaviour

- A module constructor or dependency declaration failure marks only that module failed.
- Missing, disabled, failed or cyclic prerequisites block dependent modules.
- A module enable failure triggers rollback; independent modules continue.
- Resource cleanup runs in reverse registration order and continues after individual failures.
- A failed repeating task is cancelled; other module tasks remain scheduled.
- An event-handler failure is recorded independently. Three consecutive failures disable only that handler.
- A failed optional health-monitor setup is recorded and does not abort gameplay module startup.
- A failure that prevents core invariants from being established is CRITICAL and disables the plugin.

## Configuration lifecycle

- Initial load uses `saveDefaultConfig()`, then typed validation.
- Validation checks an explicit allowlist of critical settings and replaces invalid values in memory with safe fallbacks.
- `previewReload()` parses and validates the candidate YAML without changing active settings.
- `reloadValidated()` parses the candidate YAML before reloading the active configuration.
- Malformed YAML is rejected and leaves the active configuration unchanged.
- Invalid known values are reported and corrected in memory. Validation itself does not write the file; a later explicit save may persist the corrected in-memory values.
- Reload does not restart modules or promise that every runtime service dynamically adopts every setting. Module-specific reload hooks remain explicit.

## Listener and task ownership

- Use `ModuleContext.registerListener` for module-owned listeners.
- Use `ModuleContext.runTaskTimer` and `runTaskLater` for module-owned tasks.
- Track every closeable resource with `ModuleContext.track`.
- Avoid direct unowned scheduler tasks or listener registrations inside modules.
- Use `GuardedEventRegistrar` for top-level command/menu listeners.

## Permissions and audit

- Named capabilities are registered centrally and map to the existing `platinum.admin` and `platinum.developer` permission nodes.
- Unknown capability IDs deny access.
- Developer settings are typed, code-registered and validated; confirmation-required changes expire after 30 seconds.
- Privileged setting changes and denied capability requests are audited when the audit service is available.
- Audit queue and persistence failures are recorded in diagnostics.

## Test and release boundary

Unit tests cover diagnostic collection/search, module dependency/cycle logic, circuit-breaker behaviour, bootstrap-stage continuation, configuration validation and capability mapping. They are committed but not reported as executed in a verified build.

No JAR, clean Paper boot, Java/Bedrock player test, merge, release or live MineKeep change is implied by this source implementation.
