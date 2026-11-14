# V2-01J — Native shop purchase and sale audit coverage

**Date:** 2026-11-14  
**Branch:** feature/standalone-core  
**Status:** Source implemented; verification pending.

## Delivered

- Successful native shop purchases now emit a post-commit audit record with order ID, economy transaction ID, product and price.
- Paid purchases whose item delivery is pending are audited as PENDING_DELIVERY rather than reported as completed delivery.
- Successful native shop sales now emit a post-commit audit record with sale ID, economy transaction ID, product, quantity and amount.
- Paid sales requiring inventory reconciliation are audited as PENDING_RECONCILIATION.
- Login recovery of pending paid deliveries and sales emits a separate recovery audit when the recovery state transition completes.
- All shop audit writes use PostCommitAudit. A rejected queue or thrown writer is logged separately and cannot change the committed purchase/sale result.
- EconomyService remains the authoritative payment audit; ShopService adds the product/order/inventory context.

## Safety

- No audit failure retries a payment, duplicates a delivery, changes an inventory stack or reverses a committed sale.
- No audit is emitted for a rejected/failed payment.
- Existing durable order/sale ledgers, receipt markers, transaction IDs and recovery state transitions remain authoritative.

## Verification

Existing PostCommitAudit tests cover writer rejection and exceptions; no shop runtime integration tests were run. No Gradle build, compilation, test execution, CI, JAR, Paper runtime, shop transaction, MineKeep/live-server, deployment, merge or release operation was performed.

## Remaining V2-01 work

Full Marketplace/Economy/Shop/Property/Trade/Companion/Quest mutation route parity, service-level audit integration tests, NPC/sign/menu command parity, module/feature/world ownership checks and runtime storage/concurrency acceptance remain open.
