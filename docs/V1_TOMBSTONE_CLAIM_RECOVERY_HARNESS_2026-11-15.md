# Tombstone service claim/restart harness

**Date:** 2026-11-15  
**Branch:** `feature/standalone-core`  
**Status:** Source implemented; tests authored, not executed.

## Scope

This increment closes one narrow gap in the Tombstone Recovery verification harness: it exercises the actual service claim sequence against a Bukkit player inventory and a durable storage directory, including a deliberately partial inventory insertion.

## Implementation

- Added a package-private inventory-adder injection point to `TombstoneService`.
- The production constructor still delegates to `PlayerInventory.addItem`; no runtime policy or configuration default changes.
- Exposed the existing claim operation at package scope so tests in the same package exercise the production transaction rather than a duplicate test implementation.
- Added a successful claim/restart case proving the inventory receives both stacks and the restarted service reads a completed, non-pending receipt.
- Added a partial-delivery/restart case proving the delivered stack is not replayed, the pending payload remains available for manual review, public listing excludes it, and a second open is refused.

## Safety boundary

The service continues to persist claim intent before source removal, persist source removal before delivery, and persist the final receipt after delivery. Any partial or ambiguous delivery remains pending and is never automatically retried. The new tests do not change this policy.

## Still outstanding

- Actual `PlayerDeathEvent` capture and normal death-to-tombstone integration test.
- Physical chest/sign placement and protection acceptance.
- Disconnect and competing-player timing on a disposable Paper server.
- Third-party protection compatibility.
- Synchronous storage-impact measurement.
- Build and automated test execution, followed by disposable Paper acceptance.

No build, test execution, JAR, CI run, Paper server, MineKeep/live-server change, deployment, merge or release was performed.