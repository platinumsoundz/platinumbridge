# V2-18 P1 — Marketplace parcel delivery durability audit

**Date:** 2026-11-14  
**Branch:** `feature/standalone-core`  
**Status:** Source audit complete; no additional runtime fix required in this slice.

## Finding and correction

A first-pass review of `MarketplaceService.deliverMailbox` suggested that the player inventory was not explicitly saved before the mailbox ledger marked a parcel delivered. A deeper read of the existing `markDelivered` helper confirmed that it already calls `Player.saveData()` before `ledger.markParcelDelivered(...)`, then removes the temporary delivery marker.

The attempted extra save directly before `markDelivered` was therefore redundant and has been removed. The existing durable ordering remains:

1. Check exact parcel identity and inventory capacity.
2. Attach the persistent delivery marker and insert the item.
3. `markDelivered` explicitly saves player data.
4. Only after the player save succeeds does it commit the mailbox receipt.
5. It then removes the temporary marker from the in-memory inventory.

If the server stops after the player-data save but before the ledger receipt, the next recovery pass finds the marker and commits the existing delivery rather than inserting a second item. If the player save fails, the ledger remains pending.

## Result

- No lasting change to marketplace delivery behaviour is required.
- No prices, fees, listings, balances, item contents or parcel retention rules changed.
- Existing parcel identity markers and mailbox recovery remain authoritative.
- Runtime crash-window acceptance and Paper inventory serialization remain unverified.

## Verification boundary

Source/documentation review only. No build, compile, JUnit, CI, JAR, Paper runtime, client, MineKeep/live server, deployment, merge or release operation was performed.
