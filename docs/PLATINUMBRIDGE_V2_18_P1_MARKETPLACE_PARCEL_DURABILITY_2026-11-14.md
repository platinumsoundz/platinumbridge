# V2-18 P1 — Marketplace parcel inventory-before-receipt durability

**Date:** 2026-11-14  
**Branch:** `feature/standalone-core`  
**Status:** Source fix committed; verification pending.

## Finding

The Marketplace Mailbox previously added a parcel to the online player's inventory and then committed the parcel as delivered in the marketplace ledger, without explicitly saving the player inventory between those operations.

A process stop after the ledger commit but before the next normal player-data save could therefore leave a parcel marked delivered while its inventory insertion had not reached the player's saved data.

## Fix

The delivery order is now:
1. Check the exact parcel item and available inventory capacity.
2. Attach the parcel's persistent delivery marker.
3. Add the marked item to the player's inventory.
4. Explicitly call `Player.saveData()`.
5. Only then commit the parcel as delivered in the marketplace ledger.

If the server stops after the player-data save but before the ledger receipt, the next recovery pass finds the parcel marker and commits the existing delivery rather than inserting a second item. If the inventory save does not complete, the ledger remains pending and delivery can be retried.

## Scope and safety

- No prices, fees, listings, balances, item contents or parcel retention rules changed.
- Existing parcel identity markers and mailbox recovery remain authoritative.
- The fix is local to delivery ordering; it does not claim a cross-file atomic transaction.
- Runtime crash-window acceptance and Paper inventory serialization remain unverified.

## Verification boundary

Source/documentation only. No build, compile, JUnit, CI, JAR, Paper runtime, client, MineKeep/live server, deployment, merge or release operation was performed.
