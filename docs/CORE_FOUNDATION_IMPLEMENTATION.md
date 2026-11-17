# PlatinumBridge Core Foundation — Implemented Code

**Branch:** `docs/fresh-server-gradle-foundation`
**Status:** Initial source implementation committed; full Gradle compile and runtime verification still pending.
**Compatibility target currently configured:** Paper API 1.20.1, Java 21.

## What is now in source

### Module lifecycle
Package: `com.platinum.core.module`

- `PlatinumModule` defines a stable module ID and enable/disable lifecycle.
- `ModuleRegistry` registers modules, starts them in order and stops them in reverse order.
- Individual module failures are isolated; a failed module's startup is rolled back without preventing independent modules from starting.
- `ModuleContext` tracks Bukkit listeners, scheduled tasks and closeable resources, cleaning them up in reverse registration order.
- Each module can be disabled through `core.modules.<id>.enabled` in config.
- Module snapshots expose ID, display name, lifecycle state and last startup/cleanup error. Admins can inspect them with `/platinum modules`.
- Module IDs are normalised with `Locale.ROOT` for predictable case handling.

### Player profiles
Package: `com.platinum.core.profile`

- UUID-keyed profile model with Platinum-owned XP, level, unlocked abilities and named statistics.
- Versioned YAML storage in the plugin data folder under `profiles/<uuid>.yml`.
- Atomic file replacement where supported, UUID mismatch checks and invalid-YAML rejection.
- Main-thread profile service with explicit load, save, unload and shutdown-save operations.
- Session module loads online players and handles join/quit lifecycle.

**Ownership boundary:** The new profile does not claim balances, LuckPerms ranks, AuraSkills progression or other external plugin values. Those remain with their current authoritative systems until a deliberate migration is designed.

**Known first-pass limitation:** File I/O is synchronous and intended for the initial foundation. A queued/asynchronous persistence adapter is required before high-volume production use. Save failures are logged; a future durability layer should add retry queues and backups.

### Ability engine
Package: `com.platinum.core.ability`

- Stable ability IDs, permission gates, requirements predicates and action callbacks.
- One activation entry point with consistent result codes.
- Per-player/per-ability monotonic cooldown tracking.
- Cooldowns are cleared on player quit.
- Ability definitions can be registered incrementally while legacy handlers remain in place.
- JUnit 5 tests now cover profile invariants and ability-definition validation; execution is still pending a working CI run.

The existing movement listeners have not yet been migrated to this service. This is intentional: the new engine is introduced alongside the legacy implementation so behaviour can be ported one mechanic at a time.

### Movement ability migration
Package: `com.platinum.core.ability`

- Added an opt-in `MovementAbilityModule` that registers double-jump, air-dash, combat-roll and floor-slide with the shared `AbilityService`.
- The migration uses the existing movement configuration values and AuraSkills agility placeholder, with safe fallback values if the placeholder is unavailable.
- Sneak input is arbitrated centrally: sprint + grounded selects floor-slide; sprint + airborne selects combat-roll; airborne without sprint selects air-dash. This removes the old competing-listener overlap when the migration is enabled.
- `mechanics.ability-engine-movement.enabled` defaults to `false`. With the default, the four legacy handlers remain active. When explicitly enabled, the new module owns double-jump, air-dash, combat-roll and floor-slide, and those four legacy listeners are skipped; grapple and other mechanics are unchanged.
- Individual legacy switches for double-jump, air-dash, combat-roll and floor-slide are still respected inside the migrated module.
- This is a controlled migration slice, not a claim that every movement mechanic has been ported. Wall-run and grapple migration remain future work.

### Combat engine
Package: `com.platinum.core.combat`

- Structured combat context and ordered modifier interface.
- Central damage pipeline validates modifier outputs and isolates individual modifier failures.
- Event adapter resolves direct attackers and projectile shooters, then applies registered modifiers at one controlled event priority.
- No legacy damage rule has been migrated into this pipeline yet, avoiding accidental double application.

### Item identity and canonical item factory
Package: `com.platinum.core.item`

- Stable item IDs stored in Bukkit PersistentDataContainer metadata.
- Display names and lore are presentation only, not identity.
- `PlatinumItemFactory` now creates canonical Grappling Hook and Platinum Sword stacks with stable IDs: `utility.grappling_hook` and `weapon.platinum_sword`.
- The factory preserves the existing visible names so the new items remain recognisable to players and legacy integrations.
- `ItemModule.factory()` exposes the factory after module startup.
- GrappleHandler and AttackHandler now prefer persistent item IDs and retain exact legacy display-name fallbacks (`§bGrappling Hook` and `§6Platinum Sword`) so previously distributed items continue to work.
- The factory preserves those original visible names and the sword's original gold colour.
- No new command grants these items yet; this avoids exposing an unreviewed item-grant route before permissions and audit behaviour are connected.

### UI coordinator
Package: `com.platinum.core.ui`

- Central action-bar, title and boss-bar service.
- Per-player channel ownership with priority arbitration and expiry.
- Player quit and module shutdown cleanup.
- Scoreboard, tab, nametag, hologram, chat and inventory menus remain outside this first pass until their existing owners are fully mapped.

### Audit logging
Package: `com.platinum.core.audit`

- Structured records for actor, actor UUID, action ID, target, outcome and details.
- Queued JSON Lines output, UTC daily files and periodic flush.
- Bounded queue, validated action IDs, JSON control-character escaping and orderly shutdown flush.
- Intended as the audit foundation for privileged Admin/Developer actions and economy transactions; those tools are not yet wired to it.

### Bridge and integration diagnostics

- BridgeManager now records each adapter's startup state, implementation class and last failure.
- A bridge that fails during initialisation receives a best-effort `disable()` cleanup attempt to release partially registered resources.
- Shutdown records STOPPED or STOP_FAILED outcomes instead of silently losing adapter status.
- Admins can inspect bridge health with `/platinum bridges`.
- PlaceholderAPI expansion lifecycle remains separately managed and still needs explicit reload/unregister handling.

### Reward transaction ledger
Package: `com.platinum.manager`

- Added a durable YAML ledger at `reward-transactions.yml`, written using temporary-file replacement and URL-safe encoded transaction keys.
- Reward distribution now has an overload accepting a caller-supplied stable transaction ID. Repeated IDs are rejected across restarts.
- A transaction is persisted as `STARTED` before any reward provider runs, then changed to `COMPLETED` or `FAILED`.
- Provider failures are isolated at the transaction boundary and logged with the number of providers that completed before the failure.
- Reward attempts are written to the existing audit service when available.
- If the ledger cannot load or save, reward distribution is disabled rather than proceeding without duplicate protection.
- Added read-only ledger state counts and reward-provider registration snapshots.
- Provider diagnostics track invocation, eligibility, success and failure counts plus the last outcome/error; a provider exception is attributed to its provider before the transaction is marked failed.
- `/platinum rewards inspect <transaction-id>` performs a read-only lookup of a transaction's current state.
- `/platinum rewards` displays ledger availability, transaction counts and registered provider identifiers/classes to Admin users; it never replays or mutates transactions.
- Reward providers receive a backward-compatible default diagnostic ID based on their implementation class name; implementations may override it.
- The legacy three-argument distribution method remains source-compatible, but generates a fresh ID and therefore does not deduplicate caller retries. Retry-capable event handlers must migrate to the stable-ID overload.
- `STARTED` and `FAILED` transactions are not automatically replayed. An external provider may have applied a reward before the plugin crashed or threw an exception; operators must reconcile those cases manually.
- This is an at-most-once safety gate, not a fully atomic cross-plugin transaction. Existing bridge providers still need individual idempotency support for true end-to-end exactly-once delivery.

### Economy transaction gateway
Package: `com.platinum.core.economy`

- Provider contract and a Vault adapter using the currently registered Vault service.
- Validated positive monetary amounts with two-decimal precision and a maximum transaction limit.
- Deposit/withdraw gateway, balance lookup, provider selection and session-scoped idempotency keys.
- Successful transactions emit audit records.
- The gateway does not migrate or replace existing balance ownership. Vault is selected only when it is present and has a registered economy provider.
- Important limitation: idempotency keys are currently held in memory. Durable transaction journals and crash recovery must be implemented before using this gateway for high-value or production-critical transactions.

### In-game control panel

Package: `com.platinum.command`

- `/platinum` now opens a Bukkit inventory control panel instead of being an unassigned command.
- Admin Mode and Developer Mode are separate entry points with separate permission checks.
- The Admin page currently reports the implemented service foundations and clearly states that legacy balances have not been migrated.
- The Developer page lists registered typed settings.
- `/platinum setting <setting-id> <value>` exposes only registered numeric controls; arbitrary config paths cannot be written.
- Registered movement tuning controls are `movement.double-jump.base-height` (0.1–3.0), `movement.air-dash.multiplier` (0.1–5.0) and `movement.combat-roll.multiplier` (0.1–5.0). Each requires confirmation and persists to config; failed config writes roll back the in-memory value.
- `/platinum confirm` and `/platinum cancel` are developer-permission-gated subcommands for the existing 30-second, one-use confirmation workflow.
- Admin Mode can list online players and inspect loaded Platinum-owned XP, level, unlocked abilities and statistic counts. It does not expose Vault balances or third-party skill values as if Platinum owned them.
- `/platinum xp <online-player> <add|set> <amount>` supports staff XP adjustments with input bounds, save-to-profile and audit records.
- `/platinum level <online-player> set <1-1000000>` changes the separately stored Platinum level; it does not silently recalculate XP.
- `/platinum ability <online-player> <unlock|revoke> <ability-id>` changes a normalized Platinum ability ID in the profile.
- These edits are restricted to online players because offline profile editing needs a separate safe load/save workflow. Profile mutations are rolled back in memory if their save fails.
- `/platinum rewards` provides a read-only Admin diagnostic view of reward providers and durable transaction state counts.
- The online-player inventory now has previous/next pagination controls (36 players per page).
- The inventory click handler rechecks admin permission while the panel is open.
- Inventory clicks are cancelled and routed only when the top inventory belongs to this panel; player inventory clicks are not intercepted.
- This is an initial control surface, not the finished admin GUI. Cash edits, broader live gameplay controls, paginated diagnostics and a fully interactive inventory-based settings editor still need implementation.

### Admin and Developer settings foundation
Package: `com.platinum.core.admin`

- Typed, code-registered setting definitions; arbitrary config paths cannot be written through this service.
- Type and value validation before applying a setting.
- `platinum.developer` permission gate and short-lived, one-use confirmation for settings marked sensitive.
- Successful and failed changes are sent to the audit log.
- This is the service foundation only; the in-game admin/developer panel, player cash/XP tools, and command routing still need implementation.

## Module dependency map

See [Module Dependency and Startup Map](MODULE_DEPENDENCY_AND_STARTUP_MAP.md) for startup order, dependency direction, cycle-avoidance rules and acceptance checks.

## Bootstrap changes

- `Platinum` now creates MechanicsManager before RewardsManager and BridgeManager, so reward providers have their dependencies available during bridge initialization.
- The new profile and ability modules are registered during startup.
- `EventsRegister` no longer creates a second MechanicsManager, avoiding duplicate mechanics listeners.
- Command binding checks for missing plugin.yml declarations instead of dereferencing null.
- Existing bridge adapters and legacy mechanics are retained.

## Current safety / verification limits

- No live MineKeep configuration, world data or installed plugins were changed.
- No legacy mechanics have been deleted or silently replaced.
- No Gradle build has yet been confirmed successful. The GitHub workflow has repeatedly reported a failed job with no readable step list or logs; do not treat source commits or test files as proof of compilation.
- The profile store is synchronous and is not yet production-hardened for large populations.
- The new modules are the foundation, not completion of every planned feature. Movement, combat, weapons, economy, quests, pets, parties, guilds, HUD channels and Admin/Developer GUI still require implementation and parity testing.

## Next implementation sequence

1. Add module diagnostics and typed configuration access.
2. Build a persistence abstraction and migration/backup support.
3. Complete controlled movement migration (including wall-run/grapple decisions), then validate both legacy and AbilityService modes on an isolated Paper test server.
4. Migrate the Platinum Sword, Grappling Hook and crossbow through the new item/combat services.
5. Build the central UI/HUD coordinator and replace unsafe fixed-slot menu behaviour.
6. Add economy/reward transaction ownership and idempotency.
7. Implement Admin and Developer Mode with permissions, validation and audit logs.
8. Wire Admin and Developer actions through the audit service, with explicit permission nodes and confirmation for dangerous changes.
10. Complete integrations and optional content modules, including The 5 Sleeves pack.

**Approval boundary:** Source changes in this document are limited to the new first-party core foundation and safe bootstrap ordering. Production deployment and merging remain separate approvals.
