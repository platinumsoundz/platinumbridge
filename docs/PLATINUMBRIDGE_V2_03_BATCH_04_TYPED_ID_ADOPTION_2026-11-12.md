# V2-03C3 — Typed Transaction ID Adoption at Safe Call Sites

**Date:** 2026-11-12  
**Branch:** work/batch-14-and-source-backlog-2026-11-12  
**Status:** Source implementation complete for compatible call sites; full CI pending

## Implemented

Added typed overloads to `EconomyService` for deposit, withdraw, multi-account transfer, processed-transaction lookup and exact processed-transfer lookup. Each delegates to the existing String API using `TransactionId.toString()`, retaining the original validation and provider behaviour.

Adopted typed IDs at two safe call sites:

1. **Shop purchase:** `new TransactionId("shop", orderId)` serializes exactly as `shop:<existing-order-uuid>`, preserving the order ledger/economy journal key.
2. **Forge debit:** `TransactionId.random("forge")` serializes exactly as `forge:<uuid>`, matching the existing format. The separate refund retains its existing `:refund` String path.

Added a regression test pinning both wire formats.

## Deliberately not migrated

- **Marketplace settlement:** existing ID is `marketplace:settle:<listing-id>`, a multi-colon format not represented by the current typed key. Do not rewrite active/persisted settlement IDs.
- **Shop sale:** existing ID is `market:sell:<sale-id>`; preserve until a compatible legacy-ID representation or explicit migration exists.
- **Guild Bank:** existing ID is a bare deterministic UUID with a five-second window. It cannot be represented as a namespaced key without changing persisted identity; retry semantics need a separate durable request/receipt design.
- Existing reward-ledger, profile claim and economy journal String APIs remain supported.

## Compatibility and safety

No transaction ID already written to disk is rewritten. The two adopted call sites produce the exact same text as before. Marketplace recovery and Shop sale recovery continue to read their current IDs. No economy balances, inventories, profile data or server state were touched.

## Acceptance

- [x] EconomyService typed overloads delegate to the original String paths.
- [x] Shop purchase retains exact `shop:<uuid>` wire format.
- [x] Forge debit retains exact `forge:<uuid>` wire format.
- [x] Regression test added for both wire formats.
- [ ] Full Java 25 / Paper 26.1.2 compile, JUnit and JAR verification.
- [ ] Add fault-injection tests for Shop, Forge and Marketplace crash boundaries.
- [ ] Decide a safe legacy representation before adopting typed IDs at Marketplace, Shop sale or Guild Bank call sites.
