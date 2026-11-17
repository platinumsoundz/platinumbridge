# FND-04AY — Isolation registry coverage and module-block contract — 2026-11-16

## Newly tracked boundaries

Expanded `TestModeIsolationRegistry.Subsystem` with two explicit entries:

- `CONTENT_DEFINITIONS_AND_CUSTOM_PACKS` — external content definitions and custom packs now resolve through the captured session scope, but the full content lifecycle and any future asset publication path still need verification.
- `MODULE_REGISTRY_AND_FEATURE_READINESS` — module enable/blocked/disabled states, feature readiness publication, dependency resolution and rollback must be verified as one coherent Test Mode activation surface.

Both start `UNVERIFIED` like every other boundary. No status was promoted by this batch.

## Lifecycle regression coverage

Added `ModuleRegistryDependencyTest.intentionallyBlockedModuleIsReportedBlockedAndItsResourcesAreRolledBack`. It registers a test module that tracks a resource and calls `ModuleContext.markBlocked()`, then verifies the registry publishes `BLOCKED` and closes the resource exactly once.

Extended `TestModeIsolationRegistryTest` to assert the new boundaries are present in the initial blocker list. Both tests are authored but not run.

The global `ModuleRegistry` TEST constructor barrier remains unconditional. No module was started in TEST scope and no activation path was added.