# V2-18 P2 — Marketplace settlement requires provable payment receipts

**Date:** 2026-11-14  
**Branch:** `feature/standalone-core`  
**Status:** Source implementation and tests authored; verification pending.

## Finding

Marketplace settlement recovery previously interpreted a missing exact payment receipt as proof that payment had not committed. That inference is only safe when the active economy provider guarantees durable, exact transfer receipts across restart. A non-transactional provider cannot prove either outcome.

## Delivered

- New marketplace settlements are refused unless the active economy provider supports durable transfer receipts.
- During recovery, a provider without that capability leaves every `SETTLING` listing reserved for manual review; it no longer restores the listing to ACTIVE based on an unprovable absence of a receipt.
- A provider with durable receipts still uses the exact sender, recipient, amount, fee, fee-account and transaction-ID tuple:
  - exact receipt found → complete settlement;
  - exact receipt absent → restore the listing.
- The unsupported-provider warning is emitted once until durable receipt support returns.
- Added pure rule tests for provider capability gates and both recovery outcomes.

## Safety

- No balances, prices, fees, item escrow or listing state were changed by this source-only batch.
- The existing native transactional economy remains supported.
- No fallback to Vault or another provider is introduced.
- Manual review remains required if a provider cannot prove the payment outcome.

## Verification boundary

Tests were authored but not run. No build, compile, JUnit, CI, JAR, Paper runtime, client, MineKeep/live server, deployment, merge or release operation was performed.
