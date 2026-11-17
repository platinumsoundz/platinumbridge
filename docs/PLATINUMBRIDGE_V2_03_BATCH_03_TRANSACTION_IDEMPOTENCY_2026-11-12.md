# V2-03C1 — Typed Transaction IDs and Idempotency Adapters

**Date:** 2026-11-12  
**Repository:** platinumsoundz/PlatinumBridge  
**Branch:** work/batch-14-and-source-backlog-2026-11-12  
**Work package:** Phase 1 / V2-03 Shared Data, Identity and Migration / sub-batch C1  
**Status:** Implemented in source; full CI verification pending

## Existing transaction baseline

- `RewardTransactionLedger` records STARTED before provider calls and transitions to COMPLETED or FAILED. Uncertain STARTED/FAILED records are not automatically replayed.
- `ProfileRewardTransaction` atomically saves a profile claim marker with XP and staged unlocks, restoring in-memory values after failed persistence.
- `EconomyJournal` is an append-only checksummed write-ahead journal. Exact duplicate entries are idempotent; conflicting reuse of a transaction ID is rejected.
- Marketplace settlement uses its own PREPARED/SETTLING/SOLD workflow and reconciles against the economy transaction ID.
- Mailbox legacy rows have deterministic fallback IDs. These mechanisms are useful but currently accept several different string forms.

## Implemented

Added `com.platinum.core.transaction.TransactionId`:
- canonical lower-case namespace and value;
- stable `namespace:value` serialization with a 128-character maximum compatible with existing ledger limits;
- random IDs for genuinely one-off operations;
- deterministic UUID-backed IDs from a stable event seed for retryable operations;
- parse/round-trip validation;
- profile-safe claim-key generation.

Additive typed overloads were added to:
- `RewardTransactionLedger` — begin, complete, fail and state lookup;
- `EconomyJournal` — contains/append and single-account/transfer entry factories;
- `ProfileRewardTransaction` — one-time profile claims.

Existing String APIs remain for compatibility.

## Idempotency rules

- Use deterministic IDs when the same real-world event may be retried (quest completion, marketplace settlement, event reward, mailbox delivery).
- The seed must include stable event identity (player/entity, action, content, cycle/season or transaction scope as appropriate).
- Never include current time, retry count or a newly generated random UUID in a deterministic retry seed.
- Use random IDs only when the operation itself is a newly created unique transaction.
- Reusing an ID with different transaction details must remain a hard conflict, not silently succeed.
- STARTED/FAILED external reward transactions still require reconciliation; an ID alone cannot prove whether a third-party side effect completed.

## Tests and acceptance

- [x] Deterministic ID is stable across retries and namespaces remain distinct.
- [x] Parse/round-trip and malformed ID validation.
- [x] Profile claim key is safe for PlayerProfile's statistic key rules.
- [x] Typed RewardTransactionLedger begin/complete/reload path.
- [x] Typed EconomyJournal append/duplicate/conflict path.
- [x] Typed ProfileRewardTransaction claim path.
- [x] Limited local JDK 21 smoke compile/run for deterministic ID, parsing and profile-safe key.
- [ ] Full Java 25 / Paper 26.1.2 CI compile, JUnit and JAR verification.
- [ ] V2-03C2: audit and test cross-store crash boundaries, reconciliation, inventory/mail delivery and marketplace settlement.
- [ ] V2-03C3: apply typed transaction IDs to additional retryable workflows after their current semantics are mapped.

No persisted transaction IDs were rewritten. No live economy, player data, mailbox, marketplace or server state was changed.
