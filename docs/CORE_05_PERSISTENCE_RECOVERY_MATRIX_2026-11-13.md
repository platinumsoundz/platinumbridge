# CORE-05 — Cross-Store Persistence and Recovery Matrix

**Date:** 2026-11-13  
**Branch:** `feature/standalone-core`  
**Status:** Source audit and targeted hardening complete; runtime/fault-injection acceptance pending.

## Purpose

This core establishes what each durable store owns, how it commits, what backup or journal protects it, and what happens when recovery is ambiguous. PlatinumBridge does not have one global database transaction: Bukkit inventories/world blocks, profile YAML, native economy, optional providers and external plugins cannot be committed atomically together.

The rule is therefore: **each store remains authoritative; persist intent before irreversible side effects; use stable operation IDs; reconcile from receipts; never replay an ambiguous delivery automatically.**

## Store-by-store matrix

| Store / flow | Authoritative state and safeguards | Corruption / interruption policy | Remaining acceptance |
|---|---|---|---|
| Player profiles | Per-player UUID YAML; schema version 10; 16 MiB cap; primary plus `.bak`; UUID/schema validation; onboarding/preferences/content ownership in the profile. Temporary snapshot is forced before atomic replacement; the previous valid profile is copied, forced and validated as backup before primary replacement. | Load known-good backup when primary is missing/invalid; preserve damaged primary; reject unsupported newer schema and unsafe paths. Save fails closed when atomic replacement is unavailable. | Restart, backup restoration, concurrent session and full profile round-trip checks. Synchronous file I/O remains main-thread-bound. |
| Native economy | Append-only checksummed write-ahead journal; 64 MiB bound; transaction-ID deduplication; complete newline-terminated record is forced before the transaction is reported applied. | Incomplete trailing record is repaired; complete checksum/format corruption fails closed. Duplicate ID with different details is rejected. | Fault injection at journal append and account-balance application; verify exact balance reconstruction and journal-capacity operations. |
| Marketplace | 64 MiB bounded YAML state machine with primary/backup, validation, atomic writes and bounded listing/offer/parcel/receipt counts. Settlement references the native economy transaction ID. | Startup restores only a validated backup. Listing settlement, parcel and receipt states are reconciled against economy receipts and delivery markers. Atomic move unavailable now fails closed. | Crash points around payment, listing finalisation, parcel inventory save and delivery marker; duplicate insertion must remain a manual-review case if evidence is ambiguous. |
| Shop orders and sales | Separate bounded, backup-aware ledgers; prepared purchase snapshot precedes debit; economy journal receipt reconciles paid orders; sales retain source-stack markers and staged state. | Backup recovery preserves damaged primary. Ambiguous inventory state is not guessed. Atomic replacement unavailable now fails closed. | Crash points for provider outage, slot movement, partial removal, inventory save and offline recovery. |
| Player trade | Escrow ledger records offers and committed session before recipient inventory changes; pending delivery and source cleanup are reconciled on login/periodic recovery. Current trade path does not move currency. | Escrow remains authoritative until each delivery/return state is confirmed; do not auto-duplicate item delivery. | Crash injection around commit, both recipient deliveries, cancellation and offline return. |
| Guild Bank | Native economy multi-account transfer and journal are authoritative for currency movement. | Current time-window-derived request identity is not a durable intent receipt across reconnects; an old delayed retry can become a new request after the window. | Add durable request/receipt identity before claiming reconnect-safe retry semantics. |
| Forge | Current workflow snapshots inventory and Platinum XP, applies debit/material/item/XP changes and attempts rollback/refund on failure. | A refund is a new transaction, not a rollback; refund can fail independently. No global atomicity is claimed. | Add durable Forge operation state and staff reconciliation before expanding or enabling risky flows. |
| Community | `community.yml` uses validated primary/backup YAML, 16 MiB cap, bounded no-follow reads/copies/writes and atomic replacement. | Loads validated backup when primary is damaged; both invalid means fail closed. Restore and normal saves fail closed if atomic move is unavailable. | Restart and corruption acceptance. |
| Properties | Strict primary/backup YAML, 16 MiB cap, cached snapshot, damaged-primary preservation and validation before rotating backup. Temporary file is now forced before atomic replacement. | Invalid primary uses last known-good backup; corrupt primary is retained for inspection. Save fails closed without atomic replacement. | Restart, corrupt-primary, backup-only and furniture rollback acceptance. |
| Population identity / inventory / life state | Separate bounded schema-versioned YAML stores with backup-aware validation, stable NPC UUIDs and bounded record/item counts. Identity snapshot is now forced before atomic replacement; inventory/life-state stores already force temporary snapshots and require atomic move. | Primary/backup corruption does not silently create empty NPC data. Unsupported schema or unsafe paths fail closed. | Restart and entity/world boundary fault injection; validate stale/ambiguous entity identities remain deferred for review. |
| Population resource extraction | Bounded backup-protected transaction journal records block-to-NPC-inventory transfer intent and state. Journal and backup writes are forced; replacement requires atomic move. | Unresolved transactions remain available for chunk-load reconciliation; ambiguous world/inventory states require manual review, not blind replay. | Crash points before/after block extraction and inventory receipt; loaded-chunk reconciliation acceptance. |
| Tombstones | Per-record YAML with schema validation, backup, size/aggregate bounds, durable pending-claim payload and permanent retention. Chest/sign is visual only; YAML is item authority. | Owner-only 10 minutes, public thereafter; no expiry. Ambiguous claim is locked for manual review and never auto-replayed. Atomic replacement unavailable fails closed. | Restart and interrupted-claim acceptance, including real Bukkit inventory delivery and marker lifecycle. |
| Protected server setup | Versioned single-transaction journal, file lock, bounded record, phase transition validation, plan/snapshot fingerprints, backup filename and SHA-256 evidence. Config backup and rollback recovery are separate durable steps. | Non-terminal journal is never silently discarded; recovery assessment compares recorded hashes with live config. Atomic replacement is required. | Disposable-server crash injection at every phase; verify restore and owner approval boundaries. |
| Audit log | Bounded JSONL segments (64 MiB each, up to 32 per UTC day), capped/redacted fields, forced append, caught-write rollback and incomplete-tail repair. | Complete malformed/checksum-like records fail closed; incomplete final line is repaired. Audit module reports storage unavailable rather than silently replacing history. | Important limitation: service queues records and flushes every 20 ticks; sudden process/power loss can lose queued-but-unflushed records. `record()` means queued, not synchronously durable. |

## Targeted source hardening completed in this pass

- Profile YAML snapshots now use a forced `FileChannel` write before atomic replacement; non-atomic fallback was removed.
- Property YAML snapshots now use a forced `FileChannel` write before atomic replacement; non-atomic fallback was removed.
- Living Population identity snapshots now use a forced `FileChannel` write before atomic replacement; non-atomic fallback was removed.
- Community save and backup restore no longer fall back to a non-atomic move.
- Marketplace save and backup restore no longer fall back to a non-atomic move.
- Shop ledger replacement no longer falls back to a non-atomic move.
- Living Population identity replacement no longer falls back to a non-atomic move.
- Existing extraction and protected-setup journals already fail closed when atomic replacement is unavailable; they were retained.
- Existing inventory and NPC life-state snapshots already force their temporary files and require atomic replacement.
- No persisted schema, filename, transaction ID or existing player data format was changed.

## Recovery vocabulary

Use these states consistently in flow-specific journals where applicable:

- `PREPARED`: validated intent and payload are durable; irreversible side effect has not been confirmed.
- `COMMITTED`: authoritative payment/ownership/store mutation is confirmed by its receipt.
- `DELIVERY_PENDING`: primary effect committed, recipient-side delivery is not yet confirmed.
- `DELIVERED`: delivery receipt/marker is durable and verified.
- `COMPENSATION_PENDING`: primary effect committed but a separate compensating transaction remains due.
- `MANUAL_REVIEW`: evidence is ambiguous or contradictory; automatic retry/replay is prohibited.

This is shared vocabulary, not a mandate to replace store-specific schemas with one generic journal.

## Explicit limitations

1. No cross-store exactly-once guarantee is claimed for Bukkit inventory/world state plus YAML/economy state.
2. External economy providers may not expose durable lookup by transaction ID. If lookup is unavailable, recovery must fail closed and show the limitation.
3. A compensation/refund is a new transaction and can fail independently.
4. The audit logger is intentionally batched; it is not a synchronous write-through compliance ledger.
5. A backup is not proof of semantic correctness unless the store validates schema, identity and record invariants.
6. Source inspection and authored tests are not runtime proof. No build, test, CI, Paper boot or server operation was performed for this core.

## CORE-05 exit status

**Source matrix complete; targeted unsafe atomic fallbacks removed; known recovery gaps explicitly recorded.** The remaining items above are acceptance/fault-injection work or separate flow-specific improvements, not a reason to invent a global transaction layer. CORE-05 is therefore ready to move to CORE-06 while remaining **Implemented (unverified)** until the owner-authorised verification stage.


## 2026-11-15 follow-up — shared no-follow persistence hardening

A second source-only pass introduced SafeFileIO for bounded regular-file reads, forced writes and backup copies. It was applied to AtomicConfigStore, CommunityStore, ModerationStore, MarketplaceLedger, PropertyDataStore, ShopLedgerPersistence, AtlasYamlPersistence, SpawnVillageBlueprintStorage, PopulationExtractionJournal, Population NPC inventory/life/identity repositories, dungeon lease/return/run stores, GuildBankRequestJournal, ForgeCompensationJournal and RewardTransactionLedger. Setup approval/audit readers and writers were tightened to open files without following the final path component; AuditLogStorage append, rollback and tail-repair channels now also use NOFOLLOW_LINKS. PlayerProfileStore has separate bounded no-follow reads and copies. Tombstone storage continues to use its dedicated no-follow helper.

SafeFileIO rejects non-regular paths, symlinked path components, oversized snapshots and source/destination aliases (including hard links); read/copy operations verify the source size did not change while processing. Focused tests cover bounded read/write/copy, symlink and hard-link rejection, and directory rejection. Per-store recovery tests remain in place. This extends source-level coverage but does not replace process-crash, filesystem fault-injection, service-level transaction or Paper runtime acceptance. All tests remain unexecuted while the GitHub runner cannot expose a job step.
