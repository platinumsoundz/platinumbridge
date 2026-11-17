# V2-03C2 — Cross-Store Recovery and Crash-Boundary Audit

**Date:** 2026-11-12  
**Branch:** work/batch-14-and-source-backlog-2026-11-12  
**Status:** Source audit complete for the listed flows; no persisted format changed

## Recovery principle

PlatinumBridge has several durable stores and transaction patterns. They should not be collapsed into one global file or pretend that Bukkit inventory, profile YAML, economy providers and external plugins can participate in one database transaction. Keep each store authoritative, use stable operation identity, persist intent before irreversible work, and provide explicit recovery/reconciliation for each boundary.

## Audited flows

| Flow | Existing safeguards | Remaining concern / follow-up |
|---|---|---|
| Marketplace purchase | Listing enters SETTLING with buyer, amount, fee and economy transaction ID; atomic economy transfer; recovery checks whether the exact transfer committed before completing or restoring listing | Adopt typed transaction ID at call site; add crash-point tests for intent, payment commit, listing completion and parcel delivery |
| Marketplace parcel delivery | Item is tagged, inserted, player data saved, then durable parcel marked delivered; marker can reconcile restart boundary | Verify save failure and marker-removal ordering with fault-injection tests; protect against duplicate insertion under partial inventory save |
| Shop purchase | Durable PREPARED order and item snapshot before debit; economy journal lookup recovers paid order; marked item and delivery state reconcile | Typed IDs at call sites; tests for each payment/delivery/save boundary and provider outage |
| Shop sale | Durable sale snapshot, exact source-stack markers, economy credit, inventory removal and staged state; join recovery reconciles journal against inventory markers | Test slot movement, partial stack removal, changed item metadata, save failure and offline recovery; keep manual-review path for ambiguous inventory |
| Player trade | Escrow ledger records offers and committed session before either recipient inventory changes; pending delivery and source cleanup recover on login/periodic pass | No currency transfer in current trade path; add crash injection around commit, both recipient deliveries, cancellation and offline return |
| Guild Bank | Uses native economy's atomic multi-account transfer; transaction ID is deterministic within a five-second click window | Window-based ID is not a durable user-intent ID. A delayed/replayed request after the window can be a new transfer. Add explicit request/receipt ID for retry across reconnects |
| Forge upgrade | Snapshots inventory and Platinum XP; debits currency; applies ingredients, item tier and XP; attempts rollback and separate refund on failure | Multi-store compensation is not atomic. A refund can fail after rollback; add durable Forge operation state and staff reconciliation before expanding the feature |
| Property claim/trust/home | Mutates a copied YAML document and saves through property store; furniture placement has entity/inventory rollback | Property operations are not economy transactions in inspected paths. Test save failure and furniture crash windows; avoid adding transaction framework where no cross-store effect exists |
| Quest/profile reward | Claim marker, Platinum XP and staged unlock use one profile save with in-memory rollback | Use stable typed transaction IDs for retryable reward sources; distinguish staged side effects that live outside the profile |

## Cross-cutting findings

1. **Intent-before-effect is already a strong pattern** in marketplace, shop and trade. Preserve it.
2. **Economy journal is an authoritative payment receipt** for native economy transactions. Recovery should query the same transaction ID and exact transfer details rather than infer payment from a UI state.
3. **External economy providers may not offer the same durability guarantees.** Recovery must expose provider capability and fail closed when transaction lookup is unavailable; never assume a provider can answer whether an old operation committed.
4. **Inventory delivery uses PDC markers and player saves.** A marker is useful evidence, but the exact sequence of inventory insertion, player save, durable ledger receipt and marker removal must be tested for crash/restart and partial-save cases.
5. **A compensation is not a rollback.** Forge refunds, refunds in future marketplace flows, and external provider reversals are new transactions and can fail independently. They require a durable compensation state and reconciliation.
6. **A stable ID is only useful if the caller reuses it on retry.** Random IDs are suitable for creating a new unique operation, not for retrying an uncertain operation. Time-window IDs are only a short duplicate-click guard.
7. **Cross-store work is not globally atomic.** Use explicit state machines and per-flow recovery rather than a generic coordinator that claims to atomically commit player inventory, profile YAML, economy, audit and third-party plugins.

## Required shared transaction lifecycle

Recommended common vocabulary (not a forced shared storage schema):

- `PREPARED`: durable intent and immutable operation snapshot exist; no irreversible effect is assumed.
- `APPLIED`: primary effect has committed and can be verified by its authoritative store.
- `DELIVERY_PENDING`: payment/ownership change committed, but recipient-side delivery is not yet confirmed.
- `COMPLETED`: all required effects and receipts are confirmed.
- `CANCELLED`: operation was safely abandoned before the primary effect.
- `COMPENSATION_PENDING`: primary effect committed, later work failed, and a compensating operation remains due.
- `MANUAL_REVIEW`: evidence is contradictory or an external provider cannot confirm outcome; do not retry blindly.

Not every flow needs every state. Existing enums and on-disk formats should remain unchanged until a dedicated migration plan and compatibility fixtures exist.

## Implementation sequence

- V2-03C3: add typed TransactionId adapters at selected call sites without changing stored string IDs; begin with EconomyService, Marketplace, Shop and Guild Bank.
- V2-03C4: add fault-injection/recovery tests around Marketplace, Shop, Trade, Forge and ProfileRewardTransaction.
- V2-03C5: introduce a small shared operation/reconciliation contract only where it removes duplicated unsafe logic; keep store-specific recovery handlers.
- Later: expose admin-only pending/reconciliation reports, safe retry controls and audit receipts.

## Acceptance gates

- [x] Marketplace settlement/payment and delivery boundaries inspected.
- [x] Shop purchase and sale boundaries inspected.
- [x] Player trade escrow and delivery boundaries inspected.
- [x] Guild Bank and Forge cross-store patterns inspected.
- [x] Property save and furniture rollback boundaries inspected.
- [ ] Typed ID adoption at service call sites.
- [ ] Fault-injection tests for crash points and recovery.
- [ ] Full Java 25 / Paper 26.1.2 compile, test and packaged JAR verification.

No live data, server, player inventory, economy balance, MineKeep installation or persisted format was changed.
