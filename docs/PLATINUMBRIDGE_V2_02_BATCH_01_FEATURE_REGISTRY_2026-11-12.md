# V2-02A — Shared Feature Registry Foundation

**Date:** 2026-11-12  
**Repository:** platinumsoundz/PlatinumBridge  
**Branch:** work/batch-14-and-source-backlog-2026-11-12  
**Work package:** Phase 1 / V2-02 Module and Feature Architecture / sub-batch A  
**Status:** Implemented in source; CI verification pending  
**Scope:** shared feature declarations, resolution and module-context access

## Purpose

PlatinumBridge already has a module lifecycle registry with dependency ordering, cycle detection, startup rollback, tracked resource cleanup and module-level configuration. The missing foundation is a consistent contract for smaller independently switchable features inside a module.

A module can remain available while one of its optional features is disabled or blocked. This separates module readiness from feature readiness and avoids forcing every gameplay toggle into a separate module.

## Implemented source changes

- Added `FeatureRegistry` with immutable feature definitions and immutable resolution snapshots.
- Each feature definition has a stable ID, full configuration path, default-enabled value and optional feature dependencies.
- Registration is atomic per module declaration. Invalid IDs, invalid config paths and duplicate feature IDs are rejected without partially registering that module's feature list.
- Resolution checks owner-module state, configuration, missing feature dependencies and dependency cycles.
- Feature dependencies resolve independently of registration order.
- A module in `ENABLING` may query its own feature state during startup, allowing it to avoid registering listeners for disabled features. A module that subsequently fails is reflected as blocked on the next resolution.
- `PlatinumModule.features()` provides an optional declaration point; existing modules remain source-compatible through an empty default.
- `ModuleRegistry` registers declarations, resolves feature snapshots during module startup and after startup/shutdown, and exposes immutable snapshots plus `isFeatureEnabled`.
- `ModuleContext.isFeatureEnabled` and `registerFeatureListener` provide modules with a shared gate. The listener helper returns an empty Optional and registers no listener when the feature is unavailable.
- Added focused unit tests for defaults, explicit config, owner module availability, startup-time resolution, dependency ordering, disabled/missing dependencies, cycles, invalid/duplicate declarations, atomic registration and immutable snapshots.

## Important scope boundary

This is the shared foundation, not the complete migration of every existing nested config switch. No current gameplay module has yet migrated all of its feature declarations through this registry. Existing configuration gates and module-specific safety checks remain authoritative until each module is migrated in a dedicated follow-up batch. Do not delete or rename existing config keys as part of this foundation.

## Acceptance and remaining work

- [x] Shared feature definition and availability model.
- [x] Owner-module availability and dependency checks.
- [x] Independent config defaults and explicit overrides.
- [x] Dependency ordering and cycle/missing-dependency handling.
- [x] Module and ModuleContext integration points.
- [x] Unit tests authored.
- [ ] CI compile, test and JAR verification (initial GitHub Actions runs failed before runner startup; no compiler/test steps executed).
- [x] Limited JDK 21 smoke compile/run of the standalone FeatureRegistry and two dependency-resolution scenarios; this is not a substitute for the required Java 25 project build.
- [ ] Migrate representative existing features and prove disabled features register no listeners/tasks.
- [ ] Add dependency impact/readiness diagnostics and operator-facing feature status.
- [ ] Validate per-world/profile/player override semantics in the later configuration batch.

## Safety

No gameplay module was switched on or off by this change. No existing config values were changed. No player data, economy, worlds or MineKeep server state was touched. No branch merge or deployment was performed.
