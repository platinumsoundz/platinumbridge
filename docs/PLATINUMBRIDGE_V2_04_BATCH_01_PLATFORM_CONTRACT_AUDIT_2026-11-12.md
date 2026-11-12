# V2-04A — Permissions, Events, Public API and Configuration Audit

**Date:** 2026-11-12  
**Branch:** work/batch-14-and-source-backlog-2026-11-12  
**Status:** Source audit complete; implementation design follows

## 1. Module and feature lifecycle — strong foundation exists

- `PlatinumModule` declares stable IDs, dependencies and feature definitions, with explicit enable/disable lifecycle.
- `ModuleRegistry` registers modules before startup, resolves dependency order, blocks dependants of failed modules and shuts down in reverse startup order.
- `ModuleContext` scopes listeners, scheduled tasks and other AutoCloseable resources, including partial-startup rollback.
- `FeatureRegistry` owns feature definitions, config paths, dependencies and ENABLED/DISABLED/BLOCKED snapshots.
- `/platinum modules` diagnostics expose module and feature readiness/dependency impact.

**Gap:** there is no documented external module extension API or versioned compatibility contract. Current modules are first-party registrations in `Platinum.onEnable()`. Feature enablement is primarily a startup/config decision; a safe live feature reconfiguration lifecycle is not yet a general contract.

## 2. Permissions and capabilities

- `CapabilityService` provides a named allowlist and maps capability IDs to Bukkit permission nodes.
- Unknown or malformed capability IDs fail closed.
- Standard registry currently contains admin, moderator and developer capabilities (15 entries), mostly mapped to a small number of role permission nodes.
- `plugin.yml` declares admin, developer, moderator and Atlas permission nodes; moderator role expands to narrowly scoped child permissions.
- `PlatinumCommand` uses CapabilityService for staff/developer command gates.

**Gaps:**
- Many older commands, listeners and service methods still use direct `hasPermission` or their own role checks. A repository-wide authorization audit is needed before claiming uniform enforcement.
- Capability IDs do not yet cover all player-facing and staff actions.
- Menu visibility is not an authorization boundary; every mutating service action must independently enforce its permission/ownership rules.
- Optional external permission providers should remain integrations, not required dependencies.

## 3. Events and extension lifecycle

- Bukkit's native event manager is the current event bus.
- `GuardedEventRegistrar` registers annotated handlers individually, validates signatures, isolates handler errors and circuit-breaks repeatedly failing handlers.
- `ModuleContext` registers listeners under module resource ownership and feature gates.
- `EventsRegister` is a compatibility no-op because first-party listeners now belong to modules.
- No dedicated first-party public custom-event catalogue or versioned internal event bus was found in the inspected source tree.

**Design:** use Bukkit custom `Event` classes as the public event contract where an extension needs to observe Platinum domain outcomes. Do not build a second general-purpose event bus on top of Bukkit. Events must fire after authoritative commit, be immutable snapshots, document cancellation semantics, and never allow listeners to retroactively undo a completed economy/inventory transaction. Add events only for stable domain boundaries (profile loaded, level changed, reward committed, item transaction completed, module readiness changed) rather than every internal method.

## 4. Public API

- Public-facing source surface currently includes `RewardProvider`, legacy static `LevelAPI` and `SkillsAPI`, plus Bukkit service/provider integration for economy and plugin inventory.
- `RewardProvider` is an interface but the audited public API package does not contain a versioned root facade or a comprehensive service contract.
- Static LevelAPI/SkillsAPI return safe fallback values when plugin/profile data is unavailable, but do not expose availability/error status.
- No dedicated API version negotiation or compatibility policy was found.

**Design:** add a small versioned `PlatinumApi` facade with read-only service accessors first. Keep legacy static facades working as adapters. Expose capability checks, module/feature readiness, player profile/progression snapshots, economy receipt lookup (permission-gated), content/item identity and event registration through documented Bukkit-compatible types. Do not expose mutable internal PlayerProfile or storage objects.

## 5. Configuration and validation

- `ConfigurationEngine` owns default loading, validation, candidate preview, reload and save.
- `ConfigSchema` has typed allowlisted rules for BOOLEAN, INTEGER, LONG and DECIMAL, with safe in-memory fallbacks and diagnostic issues.
- Validation does not silently rewrite invalid config files.
- `previewReload()` parses the candidate and reports validation issues; `reloadValidated()` then reloads and applies known safe fallbacks.
- `FeatureTogglePolicy` defines a limited set of parent/child feature relationships.

**Gaps:**
- ConfigSchema is not a complete typed schema for all string/list/enum/map settings; many specialized services validate their own settings.
- Parent/child policy covers only selected feature groups; dependency relationships are split between FeatureRegistry and FeatureTogglePolicy.
- Reload is global, not a per-module prepare/commit/rollback lifecycle. Services that cache configuration may not all refresh safely.
- No unified config reference, generated documentation, deprecation/version migration metadata or profile-preset schema exists.

## 6. Recommended V2-04 implementation batches

- **V2-04A:** audit completed; baseline and gaps recorded.
- **V2-04B:** capability catalogue and authorization audit; service-boundary checks, command/menu parity and optional provider rules.
- **V2-04C:** versioned read-only PlatinumApi facade; preserve LevelAPI/SkillsAPI/RewardProvider compatibility.
- **V2-04D:** stable Bukkit custom domain events and extension lifecycle documentation; no duplicate event bus.
- **V2-04E:** typed config metadata/validation coverage, parent-child dependency consolidation and safe module-aware reload design.
- **V2-04F:** developer documentation, sample extension module, API compatibility tests and phase acceptance.

## Safety and scope

Do not change existing permission nodes or broaden default permissions without a compatibility review. Do not allow API consumers to mutate profile storage directly. No custom event may be fired before commit if it is documented as a committed outcome. Do not hot-reload modules until resource cleanup and rollback can be guaranteed. No live config or server state was changed.
