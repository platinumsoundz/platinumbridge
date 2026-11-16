# FND-04Y — Global bootstrap scope guards — 2026-11-16

## Changes

The main plugin bootstrap now explicitly treats several services outside `ModuleRegistry` as LIVE-only:

- Legacy `MechanicsManager` listener registration and `RewardsManager` provider/transaction ledger startup are skipped for TEST scope.
- Legacy `ProgressionService` and `ProgressionUnlockService` construction is skipped for TEST scope.
- The global events stage skips legacy events, TombstoneService registration and TeleportCountdownService registration for TEST scope.
- The menus stage skips Feedback Centre, PlayerQualityOfLife and PlatinumMenu construction/registration for TEST scope. These surfaces can read or mutate player state, inventories, feedback records and scheduled UI state.

Each skipped stage emits a clear warning explaining the unisolated boundary. LIVE bootstrap behaviour is unchanged.

## Why this is not activation

`ModuleRegistry` still rejects TEST scope during construction, before these branches can be reached. The guards are defence in depth for a future reviewed activation path; they do not bypass or weaken the unconditional barrier. This batch does not create a selector or permit a TEST runtime.

The command dispatch allow-list from FND-04X remains in place. Menus, listeners and direct service APIs are separate interaction surfaces, so their bootstrap is skipped rather than relying on command restrictions.

## Remaining work

- Review all progression modules and their dependencies before any TEST scope can be passed to ModuleRegistry.
- Continue auditing global event listeners, menu callbacks, scheduled tasks and direct Bukkit/player-data APIs.
- Complete durable owner-controlled mode selection, evidence-backed subsystem assessment and a tested activation/exit workflow before changing the registry barrier.
- Ensure the setup wizard control plane is owner-only and cannot apply server configuration while a test session is active.

## Verification

Focused command-policy tests were added but not executed. These bootstrap branches were source-edited only; no build, tests, CI, runtime, Paper, Bedrock or MineKeep verification was performed. No deployment, merge, release or live-server change was made.