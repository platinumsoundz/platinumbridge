# FND-04AE — Reward manager LIVE-only scope contract — 2026-11-16

`RewardsManager` now has an explicit immutable-scope constructor. The existing one-argument compatibility constructor delegates to LIVE scope. The scope-aware constructor rejects TEST scope before creating `RewardTransactionLedger` or exposing any reward-provider pipeline.

`Platinum` now passes the exact `ModuleRegistry.storageScope()` value when constructing the reward manager. The normal LIVE bootstrap retains its historical ledger path and behaviour. The Test Mode bootstrap guard skips reward manager construction; the constructor rejection is defence in depth against a future accidental TEST construction.

This is intentionally a disable boundary, not a scoped reward implementation. Reward providers may perform external/plugin-owned side effects that cannot be rolled back by moving the local ledger file. No reward provider or reward transaction subsystem is marked isolated.

Tests/build were not run. No rewards, player balances, external provider state, deployment, JAR, merge or release was changed.