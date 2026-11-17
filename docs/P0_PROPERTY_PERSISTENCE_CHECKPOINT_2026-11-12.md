# P0 Source Hardening — Property Persistence Checkpoint

**Date:** 2026-11-12  
**Branch:** `work/batch-14-and-source-backlog-2026-11-12`  
**Scope:** First source-only implementation slice under the pre-build consolidation plan.

## Finding

The existing player profile store already had strict YAML parsing, last-known-good backup recovery and regression tests. The property claim store did not use the same safety standard: it loaded through Bukkit's permissive `YamlConfiguration.loadConfiguration(file)` helper. A malformed existing property file could therefore be interpreted as an empty configuration and later overwritten by a normal property save. The store also did not recover a missing primary file from its existing `.bak` copy.

Property claims protect player builds and ownership, so silently losing that information is unacceptable.

## Source change

Added `PropertyDataStore` and connected `PropertyService` to it.

- Strictly parses the primary YAML file.
- Recovers from the last known-good `.bak` when the primary is missing or malformed.
- Fails closed when existing primary data is malformed and no valid backup is available; it does not quietly return an empty claim list.
- When saving after backup recovery, preserves the known-good backup rather than replacing it with the damaged primary.
- Archives a malformed primary to a timestamped `.corrupt-*` file before replacing it with recovered data.
- Uses a temporary file and atomic replacement where supported.
- Keeps the existing property service API and claim format unchanged.

## Additional property furniture correction

The menu called the furniture placement method correctly, but the service also required the player to be physically standing inside a claim before it checked the target block. This rejected a legitimate placement when the player stood outside/on the edge and aimed at a block inside their own or trusted claim. Placement now validates the target block's claim and the actor's build permission, without requiring the player's feet to be inside the same claim. A focused pure-rule test covers claimed/unclaimed and permitted/denied target cases. This does not weaken claim protection: the target location must still be claimed and the actor must still have build rights.

## Regression coverage added

`PropertyDataStoreTest` covers:
1. Missing primary / valid backup recovery.
2. Malformed primary recovery without mutating either file during load.
3. Saving after recovery while preserving the good backup and archiving the damaged primary.
4. Fail-closed behaviour when malformed primary data has no backup.
5. Normal backup rotation after loading a valid primary.
6. Furniture placement is based on target-claim ownership/build permission, not the player's standing location.

## Evidence boundary

- Source and regression test files are committed.
- Tests have **not** been executed; the build hold remains active.
- This is a focused P0 persistence hardening fix, not proof that all property workflows are correct.
- Furniture item conservation on spawn/removal failure, claim protection integrations, multi-world edge cases, permissions and GUI journeys still require further static review and later disposable Paper acceptance.
- No live property data, MineKeep configuration, player data or server files were changed.

## Next P0 checks

1. Review furniture placement/removal and item conservation under failure.
2. Review claim protection coverage for all relevant block/entity/world interactions and third-party protection coexistence.
3. Verify every main-menu route has a real action or a clearly disabled explanation.
4. Reconcile module state, parent/child feature toggles, command permissions and player-visible readiness.
5. Complete HUD ownership/cleanup and profile save-failure handling review.
6. Continue storage/recovery review across guild, marketplace, mailbox, trade, economy and exploration data stores.
