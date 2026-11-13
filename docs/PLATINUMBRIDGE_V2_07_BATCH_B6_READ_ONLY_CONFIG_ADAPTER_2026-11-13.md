# V2-07B6 — Read-only Bukkit configuration snapshot adapter

**Date:** 2026-11-13  
**Status:** Read-only adapter implemented; no wizard command or GUI integration.

## Change

- Added `ServerSetupSnapshotReader`, which accepts a Bukkit `ConfigurationSection` and captures only the explicit allowlist defined by `ServerSetupSnapshot`.
- Missing keys remain absent rather than receiving invented defaults.
- Scalar values are represented as strings for the pure preview layer.
- A section at a scalar setup path is rejected.
- The adapter contains no `set`, `save`, file write or module activation operation.
- Added source tests using in-memory YAML configuration, including a before/after serialization check proving capture does not mutate the supplied configuration.

## Verification

Source tests were authored but not run. No Gradle build/test, CI, Paper runtime, Java/Bedrock client test or MineKeep acceptance occurred. No merge, release or deployment occurred.
