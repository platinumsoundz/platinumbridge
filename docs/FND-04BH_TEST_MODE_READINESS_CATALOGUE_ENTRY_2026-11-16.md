# FND-04BH — Expose Test Mode readiness safely in the control catalogue — 2026-11-16

The read-only setup catalogue already showed capability, module and feature status, but it did not tell an owner why Test Mode remained unavailable.

`ServerSetupControlCatalogue.build()` now adds a synthetic `testmode.isolation` entry in the safe `diagnostics` category. It reports a CRITICAL/BLOCKED status and the count of source-defined isolation boundaries still unverified. Its description explicitly says that the inventory is not yet connected to a durable owner-reviewed assessment workflow and that no mode switch is exposed.

The entry does not expose permission nodes, player data, exception text or execution actions. It is a fresh source-inventory baseline, not persisted assessment progress; all boundaries remain unverified.

Extended `ServerSetupControlCatalogueTest` to assert the safe entry is present and redacted. Test authored but not run. The global `ModuleRegistry` TEST activation barrier remains unchanged.