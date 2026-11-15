# Tombstone service claim/restart harness

**Date:** 2026-11-15  
**Branch:** `feature/standalone-core`  
**Status:** Source implemented; tests authored, not executed.

## Scope

This increment exercises the actual service-level death-drop capture and claim paths against a Bukkit player inventory and durable storage. It tests both successful delivery and partial/uncertain insertion.

## Implementation

- The Bukkit `PlayerDeathEvent` handler delegates to the package-private `captureDeath` method; the handler and tests share the same filtering, durable-save and drop-clearing logic.
- The capture path persists the UUID-owned tombstone before clearing the supplied death-drop list. If the save fails, the list remains untouched.
- The package-private claim-by-ID seam resolves the same in-memory record used by the player-facing service.
- The success test captures two stacks, claims them into a MockBukkit player inventory, restarts the service and checks the durable completed receipt.
- The partial-delivery test captures the same way, inserts one stack and reports the other as leftover, then verifies the pending claim remains locked after restart, is not publicly listed, refuses another open and is never replayed.
- Production inventory delivery still delegates directly to `PlayerInventory.addItem`; the injection point is package-private and exists for deterministic failure tests.

## Safety boundary

Claim intent remains durable before source removal; source removal is durable before delivery; final receipt is durable after delivery. Partial or ambiguous delivery remains pending for manual review and is never automatically retried.

## Still outstanding

- A true Paper `PlayerDeathEvent` integration test and full death-event ordering acceptance.
- Physical chest/sign placement and protection acceptance.
- Disconnect and competing-player timing on a disposable Paper server.
- Third-party protection compatibility.
- Synchronous storage-impact measurement.
- Build and automated test execution, followed by disposable Paper acceptance.

No build, test execution, JAR, CI run, Paper server, MineKeep/live-server change, deployment, merge or release was performed.