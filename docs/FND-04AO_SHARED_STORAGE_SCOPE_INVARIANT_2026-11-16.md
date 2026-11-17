# FND-04AO — shared storage-scope constructor invariant — 2026-11-16

`DiagnosticService` and `ModuleRegistry` are created before the rest of the bootstrap. They must not silently capture different storage scopes: otherwise modules could write into one namespace while their diagnostics/reporting are attributed to another.

`ModuleRegistry` now validates that its supplied `DiagnosticService.storageScope()` equals the exact immutable scope value passed to the registry. A mismatch is rejected during construction before any module is registered or enabled. The unconditional TEST-scope rejection still runs first and remains unchanged.

Added `ModuleRegistryDependencyTest.rejectsDiagnosticAndModuleRegistryStorageScopeMismatch`, using a TEST-scoped diagnostic collector with a LIVE registry scope. The test is authored but not run.

`Platinum.onEnable()` already creates one `TestModeStorageScope` before diagnostics and passes that same value into `ModuleRegistry`, so normal LIVE startup satisfies the invariant. This is a consistency guard, not a Test Mode activation path.