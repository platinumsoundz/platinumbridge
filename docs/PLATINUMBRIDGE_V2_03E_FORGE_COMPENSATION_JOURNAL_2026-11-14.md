# V2-03E — Durable Forge operation and compensation journal

**Date:** 2026-11-14  
**Repository:** `platinumsoundz/PlatinumBridge`  
**Branch:** `feature/standalone-core`  
**Starting commit:** `12477773555f5b76933a085acc539a1303634755`  
**Scope:** store-specific durable Forge operation/compensation state  
**Status:** source implementation and tests authored; tests not run.

## Delivered

Added `ForgeCompensationJournal` at `plugins/platinum-core/forge/operations.yml` with bounded, versioned, atomic YAML persistence and a 2,000-record cap. Terminal records are pruned oldest-first only when capacity is reached; unresolved records are never pruned.

Paid Forge upgrades now record these states:

1. `PREPARED` — durable intent saved before the economy debit.
2. `DEBITED` — the debit returned a successful result.
3. `COMMITTING` — inventory/profile mutation is beginning.
4. `COMMITTED` — inventory/profile work and success audit completed.
5. `COMPENSATION_PENDING` — rollback completed in the current session and a refund is required.
6. `REFUNDED` — the deterministic typed refund transaction succeeded.
7. `ABORTED` — the debit did not commit.
8. `MANUAL_REVIEW` — rollback or transaction state is ambiguous.

The journal stores the original and refund transaction IDs, player UUID, upgrade ID, amount, timestamps, state and a bounded diagnostic note.

## Recovery behaviour

- A corrupt, oversized or unsafe journal fails closed; Forge upgrades are disabled rather than proceeding without durable recovery state.
- Any unresolved operation blocks further Forge upgrades.
- Startup logs unresolved operation identity and state for staff reconciliation.
- The journal does **not** automatically refund, either in-session or after restart. Bukkit inventory persistence cannot be proven at the point of a rollback, and player-profile state can also be ambiguous across a crash. Compensation remains queued for staff review until the item, inventory, profile and economy receipts can be reconciled.
- If the in-session profile rollback cannot be saved, the operation enters `MANUAL_REVIEW` and no automatic refund is attempted.
- When rollback completes in-session, the operation remains `COMPENSATION_PENDING`; no credit is deposited automatically. A future staff reconciliation action must verify the original debit and player item/profile state before using the stored deterministic refund ID.
- `REFUNDED` is reserved for a confirmed staff-approved compensation whose exact economy receipt is then recorded in the Forge journal.

## Tests authored

Added `ForgeCompensationJournalTest` for:
- pending compensation surviving journal reload and retaining the exact refund ID;
- invalid state transitions and duplicate operation IDs;
- manual-review state surviving restart;
- corrupt journal fail-closed behaviour and source-file preservation.

Tests are authored only and have **not** been executed.

## Remaining

- Add an owner/staff read-only recovery view and an explicitly confirmed reconciliation action.
- Add controlled fault-injection coverage around debit, inventory mutation, profile save, refund and final journal receipt.
- Verify Bukkit inventory persistence and recovery behaviour on disposable Paper staging before enabling paid Forge upgrades broadly.
- No global transaction coordinator is introduced.

## Verification boundary

No tests/builds/compilation/CI/JAR/Paper/client/server/MineKeep/deployment/merge/release operations were performed. This source batch is unverified.
