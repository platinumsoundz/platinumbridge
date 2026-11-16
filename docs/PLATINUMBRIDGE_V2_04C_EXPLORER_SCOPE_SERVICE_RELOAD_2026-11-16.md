# V2-04C — Transactional Explorer Scope configuration reload

**Date:** 2026-11-16  
**Branch:** `feature/standalone-core`  
**Status:** Source implemented; verification pending.

## Delivered

The following settings now have typed bounds and an explicit `SERVICE_RELOAD` policy:

| Setting | Type | Accepted range | Default |
|---|---|---:|---:|
| `core.explorer.scope.maximum-range` | Decimal | 1–64 blocks | 24 |
| `core.explorer.scope.cooldown-ms` | Long | 250–10,000 ms | 1,200 |

`ExplorerModule` is now the single registered owner for these paths when its Scope listener is active. It prepares an immutable settings snapshot without changing runtime state, applies the snapshot after validated config activation, verifies the applied value and restores the previous snapshot if the overall config transaction rolls back.

The listener reads one immutable volatile settings snapshot per interaction, avoiding a mixed range/cooldown pair during reload. If the Explorer module or Scope listener is unavailable, no participant is registered and the service-owned change remains blocked by the configuration engine.

The complete current `SERVICE_RELOAD` schema inventory is now exactly three paths: `core.hud.update-interval-ticks` (owned by `HudModule`) plus the two Explorer Scope paths above (owned by `ExplorerModule`). The configuration schema test asserts this complete set, so adding a service-reloadable key requires an accompanying owner and test update.

## Safety

- No module hot-reload or listener re-registration is attempted.
- No config file is rewritten by preview or validation.
- No setting is applied unless the configuration engine validates the exact candidate and completes its transaction.
- Unknown and unowned settings remain restart-required.

## Verification

Focused policy, bounds, snapshot and capability tests were authored but not run. No Gradle build, Paper runtime, MineKeep, deployment, merge or release was performed.
