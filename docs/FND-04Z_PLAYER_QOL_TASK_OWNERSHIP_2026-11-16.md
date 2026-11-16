# FND-04Z — Player quality-of-life delayed task ownership — 2026-11-16

`PlayerQualityOfLife` already owned and cancelled its repeating status task, but its join initialisation and post-consumption feedback callbacks were scheduled as untracked one-shot tasks. The service now tracks those delayed tasks in a concurrent set and routes both through one guarded scheduling helper.

On disable, the repeating task and all pending one-shot tasks are cancelled before listener unregistration and per-player state cleanup. Completed callbacks remove their own task handle; callbacks also recheck the service and plugin enabled state before running. A scheduler shutdown race is handled without leaving a retained task handle.

This closes the delayed-task ownership gaps inside `PlayerQualityOfLife`. Later batches also added tracked task ownership and shutdown cleanup to `PlatinumMenu`, `FeedbackCentre` and `AdaptivePerformanceService`, and transactional listener ownership to `MechanicsManager`. Quest dialogue, SpawnVillage, Community and MobProfile callbacks were rechecked and already use their owning `ModuleContext`; Marketplace join recovery and player-trade retry recovery do as well. The wider repository callback inventory is still not claimed complete.

Tests/build were not run. This is a source-only lifecycle hardening change; no live player state, deployment, JAR, merge or release was touched.

## Test Mode bootstrap status — 2026-11-16

`PlayerQualityOfLife`, `PlatinumMenu` and `FeedbackCentre` are skipped under TEST scope because their player/inventory/persistence effects are not isolated. Their task ownership changes improve shutdown reliability but do not mark those subsystems isolated. See FND-04AC and FND-04AJ for the corrected callback audit and shutdown-race hardening.
