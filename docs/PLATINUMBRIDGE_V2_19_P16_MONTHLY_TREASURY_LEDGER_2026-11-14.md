# V2-19 P16 — Monthly tax and upkeep treasury ledger

**Date:** 2026-11-14  
**Branch:** `feature/standalone-core`  
**Status:** Source implementation complete; verification pending.

## Delivered

- Monthly town/nation tax now persists a PREPARED treasury-history entry before each member-to-treasury transfer.
- Monthly upkeep now persists a PREPARED entry before each treasury-to-upkeep-sink transfer.
- Entries use the existing deterministic period transaction IDs and include exact sender, recipient, amount, group and action.
- Final statuses are COMMITTED, FAILED or REVIEW_REQUIRED. Provider exceptions and null/ambiguous outcomes remain reviewable.
- A duplicate transaction ID is no longer automatically treated as proof of payment. The active economy provider must confirm the exact sender, recipient, amount, fee policy and transaction ID before it is classified COMMITTED.
- Failed intent persistence prevents the transfer from starting.
- A repeated monthly run reuses the same deterministic intent only when every stored field matches and a durable receipt lookup completes. A proven existing receipt is reconciled as COMMITTED; a completed negative lookup permits retry with the same transaction ID. Lookup failure blocks retry.
- Failed final history persistence leaves the PREPARED entry available for later reconciliation.
- Member-visible Treasury History now includes TAX and UPKEEP entries as well as manual DEPOSIT/WITHDRAW activity. System upkeep entries may have no player actor.

## Safety

- EconomyService remains the sole balance authority.
- Deterministic IDs preserve idempotent monthly retry behaviour.
- No automatic refunds, compensating transfers or journal clearing were added.
- Receipt evidence proves the economy transfer only; it does not prove other world/profile side effects.

## Verification

Source and documentation only. No build, compilation, JUnit, CI, JAR, Paper runtime, Java/Bedrock client, MineKeep/live server, deployment, merge or release operation was performed.
