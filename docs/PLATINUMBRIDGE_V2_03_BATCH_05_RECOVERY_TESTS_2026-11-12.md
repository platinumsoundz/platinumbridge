# V2-03C4 — Shop Purchase/Sale Ledger Recovery Tests

**Date:** 2026-11-12  
**Branch:** work/batch-14-and-source-backlog-2026-11-12  
**Status:** Test source added; execution pending

## Added tests

Added `ShopTransactionRecoveryTest` to exercise durable purchase and sale ledger state across independent ledger instances (simulated restart):

- Purchase PREPARED intent retains owner, exact transaction ID, price and item snapshot after reopen.
- Purchase can progress PREPARED -> PAID -> DELIVERED, with each state visible after reopening the file.
- Purchase ledger rejects skipping PAID and retains the original PREPARED state.
- Sale PREPARED intent retains exact transaction ID and source inventory snapshot (slot, original stack amount, amount to remove).
- Sale can progress PREPARED -> APPLIED -> COMPLETE across reopen.
- Sale ledger rejects COMPLETE before APPLIED and retains PREPARED state.

Existing MarketplaceLedgerTest already covers durable SETTLING reservation, payment/settlement receipts, parcel creation, one-reservation-only concurrency, corruption/backup recovery and delivery state across restart. These tests were inspected and retained.

## Coverage boundary

These are persistence/state-machine tests, not a full Bukkit server crash simulator. They do not yet inject a crash between EconomyService journal commit, player inventory save, PDC marker persistence and ledger state transition. Full service-level fault injection remains open for Marketplace, Shop, Trade, Forge and profile rewards.

## Acceptance

- [x] Shop purchase ledger state survives reopen.
- [x] Shop sale ledger state and exact inventory snapshot survive reopen.
- [x] Illegal state transitions are rejected without losing the previous state.
- [x] Existing Marketplace ledger recovery tests audited.
- [ ] Execute new and existing tests on pinned Java 25 / Paper 26.1.2.
- [ ] Add service-level fault injection for inventory/economy cross-store crash windows.
- [ ] Add Trade escrow and Forge compensation restart/failure tests.

No runtime, economy, inventory, live server or persisted user data was modified.
