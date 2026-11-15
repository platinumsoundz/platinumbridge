# Platinum Core V1 — Economy Journal Checkpoint and Compaction Design

**Date:** 2026-11-15  
**Status:** Design only — no journal rotation, truncation, snapshot migration or production-data operation is authorised.  
**Scope:** Native economy append-only journal and snapshot recovery.

## 1. Current behaviour and constraint

`EconomyJournal` is a checksummed, newline-delimited, append-only write-ahead journal. A complete record is forced before the transaction is reported as applied. Startup validates complete records, rejects complete corruption, and discards only an incomplete final line after all complete preceding lines have parsed successfully. The journal has a 64 MiB hard limit. `NativeEconomyProvider` maintains a bounded YAML snapshot and replays journal entries missing from that snapshot.

The journal is also more than a balance delta log:

- It is the durable recovery source after a snapshot write fails.
- Transaction IDs prevent duplicate economic mutations.
- The complete entry history supplies staff receipts and summaries.
- Transfer entries preserve all account before/after values, including fee handling.
- Recovery compares recorded before-balances and refuses to guess when state conflicts.

Therefore, deleting old journal lines merely because their balances appear in the current snapshot is unsafe. A snapshot alone must not erase idempotency or receipt history.

## 2. Immediate policy

**Do not compact the current journal format.** Continue to fail closed at the existing size limit and require an explicit maintenance/recovery procedure rather than truncating or rotating records.

No automatic deletion, age-based retention, lossy transaction-ID pruning, or best-effort rewrite is permitted.

## 3. Required format groundwork

A future journal/checkpoint format should introduce:

1. A monotonically increasing journal sequence number assigned under the same synchronization boundary as append.
2. A journal generation identifier, so records from an old and new segment cannot be mixed accidentally.
3. A checkpoint manifest containing:
   - schema version and generation;
   - highest included sequence number;
   - exact source journal byte length and SHA-256 digest;
   - snapshot byte length and SHA-256 digest;
   - account balances at the checkpoint;
   - a durable idempotency index for every transaction ID still required by policy;
   - receipt/history retention metadata and the exact coverage boundary.
4. Per-record checksums that include generation and sequence, with strict UTF-8 decoding and bounded lengths.
5. Explicit validation that sequence numbers are contiguous and transaction IDs do not conflict across retained segments.

The transaction-ID index cannot be discarded merely to reduce file size. If product policy ever permits finite idempotency retention, that is an Owner decision and requires a documented replay-risk window and migration plan. Until then, preserve all IDs.

## 4. Safe checkpoint protocol (future implementation)

The following is a proposed crash-safe sequence, not implemented:

1. Acquire the economy journal's single-writer lock. Stop accepting new journal appends while the checkpoint is prepared.
2. Force and close the current journal writer. Record its exact generation, byte length, last sequence and digest.
3. Load/validate the current snapshot and replay/validate the entire journal through the recorded last sequence. Any checksum, sequence, duplicate-ID, balance-transition or snapshot conflict aborts the checkpoint without changing the active journal.
4. Write a new checkpoint snapshot to a unique temporary file. Include balances, all transaction IDs required for deduplication, receipt/history data or an explicit retained-history index, and the exact last included sequence.
5. Force the temporary snapshot, validate it by reopening and parsing it, calculate its digest, and atomically promote it while preserving the previous known-good snapshot.
6. Write a checkpoint manifest to a separate temporary file. Include the exact snapshot digest and journal generation/sequence/digest. Force, validate and atomically promote the manifest.
7. Only after the checkpoint snapshot and manifest are both durable and independently validated may a new journal generation be created. The old journal must first be preserved as a recoverable segment; never truncate it in place.
8. Force and validate the new generation header. Atomically publish a small active-generation pointer/manifest only after the new segment is durable.
9. On startup, validate the active pointer, checkpoint, snapshot and every required segment as one consistent generation chain. If the newest generation is incomplete, recover from the previous validated checkpoint/segments. Never guess which file is authoritative.
10. Retain the previous checkpoint and journal segment until a later startup has independently validated the new generation and a separate retention policy permits cleanup.

## 5. Crash matrix that must be tested

| Failure point | Required recovery |
|---|---|
| Before snapshot temp is forced | Old snapshot and journal remain authoritative |
| After snapshot temp force, before promotion | Ignore incomplete temp; preserve old state |
| After snapshot promotion, before checkpoint manifest | Old journal remains intact and can reconcile the snapshot |
| After manifest promotion, before new journal header | Checkpoint is valid; old journal remains available |
| During new journal header write | Reject incomplete new generation and fall back to preserved old generation |
| After new header, before active pointer switch | Continue using old active generation |
| After active pointer switch | Validate new checkpoint and generation chain; fallback if any digest/sequence mismatch |
| During later cleanup | Cleanup must never remove the only validated recovery chain |

## 6. Required acceptance tests

- Restart at every crash-matrix boundary using copied disposable files.
- Snapshot and journal digest mismatch.
- Missing, oversized, symlinked, truncated and malformed checkpoint/manifest files.
- Missing or duplicated sequence numbers.
- Conflicting transaction IDs across old/new segments.
- Identical transaction replay across a checkpoint boundary.
- A transaction committed immediately before checkpoint lock acquisition.
- A transaction submitted while checkpointing is in progress.
- Fee transfers and multi-account changes across the checkpoint boundary.
- Receipt history and summary continuity before/after checkpoint.
- Recovery when the newest generation is invalid but the prior generation is intact.
- No test may mutate production player balances or live server files.

## 7. Implementation order

1. Add a read-only journal inspection report: bytes, complete record count, last sequence (once available), malformed tail status and validation outcome.
2. Add format-v3 parser/writer support behind a disabled migration gate; retain v1/v2 read compatibility.
3. Add deterministic sequence and generation tests without changing provider write behaviour.
4. Add checkpoint manifest codec and digest validation as isolated pure components.
5. Add a copy-only checkpoint/recovery simulator and crash injection tests.
6. Integrate provider checkpoint orchestration only after the simulator proves the full crash matrix.
7. Keep automatic compaction disabled until build, restart, concurrency, duplicate-transaction and recovery acceptance all pass.

## 8. Explicit non-goals

- No in-place truncation of the current journal.
- No deletion of transaction IDs or receipts.
- No automatic expiry of transaction history.
- No balance reset or migration.
- No production or live-server maintenance.
- No assumption that a valid YAML snapshot makes the journal redundant.

**Conclusion:** The current 64 MiB guard is safer than an unproven compaction routine. A future implementation must establish a verifiable checkpoint boundary and preserve an independently recoverable old journal before publishing a new generation.
