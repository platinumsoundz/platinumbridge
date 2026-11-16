# FND-04BI — Prevent convenience constructors from silently selecting LIVE — 2026-11-16

## Bypass found

Several scope-aware services had compatibility constructors that unconditionally defaulted to LIVE. A caller holding the `Platinum` plugin instance could therefore construct a second `ModuleRegistry`, `ConfigurationEngine`, `AuditLogService`, `RewardsManager` or `TombstoneService` with LIVE scope even if the plugin's captured scope were TEST. `MechanicsManager` also relied on the registry being present before its `init()` guard.

## Source safeguards

- Added `Platinum.storageScope()` as a read-only accessor for the immutable captured scope; it fails closed before bootstrap captures that scope.
- The default `ModuleRegistry`, `ConfigurationEngine` and `AuditLogService` constructors now derive scope from a `Platinum` plugin instance, while non-Platinum compatibility callers retain LIVE defaults.
- The one-argument `RewardsManager` and `TombstoneService` constructors now derive scope from their Platinum instance, so their existing TEST rejection cannot be bypassed by choosing the convenience constructor.
- `MechanicsManager` now rejects TEST scope at construction as well as retaining its existing `init()` guard.
- Explicit scope constructors remain unchanged. `Platinum` continues to pass its captured registry scope explicitly at bootstrap.

## Limits

This prevents accidental/default-constructor LIVE bypasses for these first-party services. It does not sandbox third-party plugins that construct arbitrary path-only stores, use direct filesystem APIs, reflection, or other plugins' APIs. `EXTERNAL_API_AND_DIRECT_PLUGIN_CALLERS` remains UNVERIFIED and the global ModuleRegistry TEST barrier remains in place.

No tests/build/runtime were run.