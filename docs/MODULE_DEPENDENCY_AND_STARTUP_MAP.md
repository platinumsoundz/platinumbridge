# PlatinumBridge Module Dependency and Startup Map

This document describes the intended dependency direction for the first-party core. It is an implementation guide, not proof that every legacy feature has already migrated.

## Dependency direction

```text
Plugin bootstrap
  ├── Configuration
  ├── Module registry + scoped lifecycle
  ├── Profile service / persistence
  │     └── progression, statistics, unlocks
  ├── Item identity
  ├── Ability engine
  ├── Combat pipeline
  ├── UI coordinator
  ├── Audit log service
  ├── Economy transaction gateway
  ├── Admin / Developer settings
  ├── Admin / Developer tools (later)
  └── Third-party adapters
        └── translate external plugin APIs into Platinum services

Gameplay modules depend on core services, not on one another's private
implementation classes wherever a stable interface can be used.
```

## Startup order

1. Load and validate configuration.
2. Create foundational services and module registry.
3. Start profile/persistence services.
4. Start item identity and gameplay engines.
5. Start UI coordinator.
6. Start integration adapters only after the services they call exist.
7. Register commands and placeholders after their dependencies are ready.
8. Accept player sessions only after profile and service readiness.

Shutdown is reverse dependency order: stop accepting new work, save/unload player state, stop gameplay modules, close UI channels, stop adapters, then release shared resources.

## Rules to avoid dependency cycles

- Profile persistence must not call the UI or combat systems.
- Ability and combat engines may read profiles through an interface but must not own profile storage.
- Item identity must not depend on economy, UI or gameplay rules.
- UI renders state and sends interaction intents; it does not own balances, XP or item rewards.
- Privileged actions and economic mutations should emit audit records; the audit service must not call back into gameplay services.
- Economy owns balances and transaction records. Reward sources request a transaction; they do not directly mutate balances.
- Third-party adapters translate external APIs/events into stable Platinum contracts. Core services must not import third-party classes.
- Admin and Developer tools call the same validated service APIs as gameplay; they must not write directly into YAML files or static maps.
- Content packs register definitions through public service contracts and may be disabled without breaking the core.

## Current module registration

| Module | Owns | Depends on |
|---|---|---|
| profiles | UUID profile cache and versioned YAML persistence | Bukkit/plugin data folder |
| abilities | ability definitions, activation gates and cooldowns | Bukkit player state |
| combat | ordered damage modifiers | Bukkit damage events |
| items | persistent Platinum item IDs | Bukkit item metadata |
| ui | action bar, title and boss bar channels | Bukkit display APIs |
| audit | queued structured audit records | plugin data folder and scheduler |
| economy | validated transactions and provider routing | audit service; optional Vault provider |
| admin | allowlisted developer settings and confirmation | audit service |

The current bootstrap registers these modules after the legacy managers. Audit starts before economy so transaction outcomes can be recorded. This is a transitional arrangement; final ordering will be enforced through explicit module dependencies before large-scale migration.

## Known transition risks

- Legacy handlers still own movement/combat behaviour and may overlap with new engines if migrated without feature switches.
- Legacy menu code still writes directly to a fixed inventory slot.
- Existing bridges are initialized before first-party modules and still need lifecycle rollback and adapter contracts.
- The current profile file store is synchronous. It must be replaced or wrapped with queued persistence before treating it as a high-population production store.
- The UI coordinator currently owns transient action bar/title/boss bar output only. Scoreboard, tab, nametag, hologram, chat, menus and inventory views remain unclaimed pending the full channel inventory and migration plan.

## Acceptance checks before the next migration

- Gradle compile and JUnit tests pass on the declared Java/Paper baseline.
- Startup logs show each module's state and failed modules do not leave listeners/tasks behind.
- A profile survives join, quit and restart in an isolated test server.
- Ability cooldowns are consistent and do not leak after quit.
- Combat modifiers preserve vanilla damage when no modifier is registered.
- UI priorities and expiry behave predictably; disabling the module removes its boss bars and scheduled task.
- No legacy handler is removed until its replacement passes behaviour parity tests.
