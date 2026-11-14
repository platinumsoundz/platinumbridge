# V2-18 P3 — Read-only marketplace settlement recovery inspection

**Date:** 2026-11-14  
**Branch:** `feature/standalone-core`  
**Status:** Read-only service and staff command integration complete; verification pending.

## Delivered

- Added a read-only `MarketplaceService.recoveryEvidence()` snapshot for listings still in `SETTLING`.
- Each entry reports listing ID, seller, buyer, gross amount, fee, deterministic transaction ID and exact payment-receipt evidence.
- Receipt status distinguishes FOUND, NOT FOUND, UNSUPPORTED and LOOKUP FAILED.
- Added `marketplace` to the admin-gated `/platinum recovery` scopes; `all` includes Forge, Guild Bank and Marketplace.
- Successful queue inspection is recorded in the existing audit service.
- The inspection reads the ledger and economy receipt provider only. It does not reconcile or change listing state, deliver items, refund money or clear a journal.

## Safety

- Marketplace's existing automatic recovery policy remains unchanged.
- If the active provider cannot prove durable receipts, listings remain reserved for manual review.
- Exact payment receipt evidence proves the transfer only; it does not prove that the buyer's mailbox parcel was durably delivered.
- No new staff mutation or retry action was added.

## Verification

Source and documentation only. No build, compilation, tests, CI, JAR, Paper runtime, MineKeep/live server, deployment, merge or release operation was performed.
