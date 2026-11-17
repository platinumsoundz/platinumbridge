# FND-04BB — Preserve storage scope in all core diagnostic fallbacks — 2026-11-16

## Additional fallback paths

`ModuleContext` was not the only optional-diagnostics boundary. `ConfigurationEngine` and `ModuleRegistry` also accepted a null diagnostic dependency. Their fallback branches could therefore log directly to the shared plugin logger or, if they later created a default collector, silently use LIVE report storage.

## Source changes

- `ConfigurationEngine` now creates a fallback `DiagnosticService` using its captured immutable storage scope and rejects a collector whose scope differs.
- `ModuleRegistry` now does the same before enforcing its unconditional TEST activation barrier. This preserves the safety contract if the barrier is ever reconsidered; it does not relax or bypass the barrier.
- The earlier `ModuleContext` fallback and mismatch guard remains in place.
- Together, module lifecycle, event-registration, configuration validation and registry diagnostics use one matching scope rather than an implicit LIVE fallback.

## Verification limits

No focused new test was added for these constructor fallback paths in this slice. Existing diagnostics and module lifecycle tests remain authored but unrun. No Test Mode registry was started; the TEST constructor still throws. This is defensive source hardening, not evidence that Test Mode can activate.