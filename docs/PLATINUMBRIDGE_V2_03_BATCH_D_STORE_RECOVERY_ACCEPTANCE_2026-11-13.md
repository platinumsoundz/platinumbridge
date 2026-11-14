# V2-03D — Store-Specific Recovery Acceptance Matrix

**Date:** 2026-11-13  
**Branch:** `feature/standalone-core`  
**Status:** Acceptance design and source-test inventory complete; Forge compensation identity hardened. Runtime fault injection and several durable-operation gaps remain release blockers.

## Recovery contract

Each store remains authoritative for its own state. A successful recovery decision must be based on that store's durable receipt, not on a GUI, audit message, in-memory flag or a different store's state. No global transaction coordinator is introduced. When evidence is missing or contradictory, the operation remains pending/manual review rather than repeating payment or item delivery.

## Store acceptance matrix

| Store / flow | Authoritative evidence | Existing authored source coverage | Required acceptance not yet proven |
|---|---|---|---|
| Player profiles / Platinum XP | Profile YAML, validated primary/backup, UUID/schema, profile claim markers | `PlayerProfileStoreTest`: corrupt/oversized/symlink recovery, backup origin, import/export, lifecycle timestamps, onboarding, profile persistence | Service-level crash between profile save and Bukkit player/inventory state; pinned-runtime execution |
| Native economy | Append-only `EconomyJournal`, exact transaction ID and account before/after balances | `EconomyJournalTest`: ordered append/reopen, typed IDs, idempotency, conflicting reuse, incomplete tail, checksum corruption, atomic multi-account transfer, fee burn, symlink/path checks | Provider adapter acceptance, disk-full/force failure, crash around journal append and provider balance visibility |
| Marketplace | `MarketplaceLedger` state plus exact native-economy journal transaction and parcel/PDC delivery marker | `MarketplaceLedgerTest` covers reservation/settlement receipts, one-reservation constraints, backup/corruption, parcel state and restart; source audit in V2-03C2 | Service-level crash at payment commit, player inventory save, parcel receipt and marker removal; external provider capability fallback |
| Shop purchase and sale | `ShopOrderLedger` / `ShopSaleLedger`, exact economy receipt and item PDC markers | `ShopTransactionRecoveryTest` covers PREPARED/PAID/DELIVERED and PREPARED/APPLIED/COMPLETE transitions across reopen, exact sale snapshot and illegal transition rejection; `ShopLedgerPersistenceTest` covers backup/atomic storage | Full Bukkit inventory-save crash matrix, provider outage, slot movement/metadata drift and online/offline reconciliation |
| Player trade escrow | `trade/escrow.yml` offer/session state and item escrow/delivery PDC markers | `TradeEscrowLedgerTest` (in `PlayerTradeConfigTest.java`) covers restart cancellation/return, committed delivery routing, failed writes, return-before-commit, backup/corruption and symlink paths | Live inventory save/marker crash matrix for both participants, close/quit/rejoin and server disable during dual delivery |
| Guild Bank | Native economy's atomic multi-account journal transfer plus exact durable Guild Bank request receipt | `GuildBankServiceTest` retains legacy identity coverage; `GuildBankRequestJournalTest` covers durable intent/receipt state, reconnect persistence, manual review and corrupt-store fail-closed behaviour | Source now has durable user intent across both menu and command paths, confirmation/receipt screens and exact economy receipt reconciliation. Provider fault injection and explicit staff compensation/reconciliation actions remain open; a read-only `/platinum recovery` queue is now implemented |
| Forge upgrade | Economy debit/refund transaction IDs, player profile XP and item/inventory snapshot | `ForgeTransactionIdentityTest` and `ForgeCompensationJournalTest` cover typed refund identity and durable state transitions | Durable PREPARED/DEBITED/COMMITTING/COMPENSATION_PENDING/COMMITTED/REFUNDED/MANUAL_REVIEW journal is now source-implemented. Staff reconciliation UI and runtime inventory-save/fault-injection acceptance remain open |
| Properties / claims / furniture | Property YAML primary/backup plus claim/furniture records | `PropertyDataStoreTest` covers corrupt/missing/oversized/symlinked primary and backup recovery; source rollback audit covers furniture placement | Bukkit world/entity/inventory crash windows, claim protection provider acceptance and chunk unload/reload |
| Community / guild / mailbox / moderation | Community YAML store and moderation store, message identity and durable mailbox records | `CommunityStoreTest`, `ModerationStoreTest`, `MailboxMessageIdentityTest`, `MailboxPageRulesTest` cover backup/corruption, symlink paths, stable legacy IDs and paging | Service-level crash between message write and sender/recipient feedback; concurrent mailbox mutation and live moderation integration |
| Profile reward / quests / achievements | Profile claim marker and XP/unlock state in the profile save | `ProfileRewardTransactionTest` covers duplicate claims, typed stable claim keys, persistence failure rollback and progression overflow | External staged side-effect acceptance and restart test around profile save plus external unlock |
| Guild/community transfer compensation | Economy journal receipt and Community state | Community and economy store tests cover their individual durable boundaries | No cross-store atomicity; add per-operation reconciliation only where a real cross-store flow exists |

## Source change in this batch

Forge refund identity now uses a typed deterministic `TransactionId` derived from the original Forge operation ID (`forge-refund` namespace), rather than constructing an untyped string suffix. This makes a retry of the same in-memory Forge operation use the same compensation key and avoids a conflicting refund identity.

This is **not** a substitute for a durable Forge operation journal. The unresolved journal gap is explicitly retained above.

## Acceptance procedure (not executed)

1. Run unit/store tests against the pinned Java 25 toolchain.
2. Run deterministic fault-injection tests after every durable state transition.
3. Restart the test server between PREPARED, payment, item mutation, player save and receipt transitions.
4. Verify exact economy transaction lookup before any recovery retry.
5. Verify duplicate delivery is impossible when marker state and inventory save disagree; ambiguous evidence must enter manual review.
6. Verify backup restoration never overwrites a known-good backup with corrupt or oversized primary data.
7. Verify provider capability fallback is fail-closed and never fabricates a payment receipt.
8. Only after these pass, perform controlled Paper 26.1.2 staging tests with disposable accounts/worlds.

## Exit status

- [x] Store authority and recovery boundaries documented.
- [x] Existing profile, economy, marketplace, shop, trade, property, community/mail and reward test source inventory reviewed.
- [x] Guild Bank retry-identity limitation made explicit.
- [x] Forge refund transaction ID made typed and deterministic; source test authored.
- [x] Durable Forge operation/compensation journal (source implemented; manual recovery remains).
- [x] Durable Guild Bank user-intent receipt across reconnect/retry (source implemented; provider fault injection remains).
- [x] Read-only exact debit/refund/transfer receipt evidence for staff inspection (V2-03H); no financial mutation is exposed.
- [ ] Service-level Bukkit inventory/world fault injection.
- [ ] Execute tests/build and controlled staging verification (not authorised under current source-only restriction).

**V2-03D status:** acceptance design and the two identified durable-operation source follow-ups are complete. Runtime fault injection, staff reconciliation actions and pinned-runtime verification remain open. V2-03H now exposes exact economy receipt evidence in the read-only staff queue, but does not execute compensation or retries. V2-03 source architecture remains store-specific; no global transaction coordinator is proposed.

No tests were run. No build, compilation, CI, JAR, live server, player inventory, economy balance, MineKeep data, deployment, merge or release was changed.
