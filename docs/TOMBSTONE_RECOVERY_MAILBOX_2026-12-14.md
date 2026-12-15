# Tombstone recovery mailbox — receipt model (2026-12-14, local only)

Standalone PlatinumBridge (Platinum Survival, Paper). **Not a 5 Sleeves
product**; no Sleeves code, IDs or coupling. No merge/publish/deploy.

This is the documented next source step from
`V1_TOMBSTONE_BATCH_PROGRESS_2026-11-13.md` open item 3: *"define an
idempotent, player-owned recovery mailbox/receipt model for item delivery
and then integrate the journal with controlled inventory transfer.
Death-event and UI integration must wait until that safety boundary is
complete."* This slice builds the model + rules only; it deliberately does
**not** wire death capture, inventory transfer, menus or persistence.

## Added (pure Java, no Bukkit/Paper types)

- `src/main/java/com/platinum/core/tombstone/recovery/RecoveryDeliveryState.java`
  — `PENDING → DELIVERED → ACKNOWLEDGED`, plus terminal `REVIEW_REQUIRED`.
- `.../RecoveryMailboxReceipt.java` — immutable receipt: operation UUID
  (stable across retries), tombstone UUID, owner UUID, payload SHA-256 +
  byte length (payload itself not stored; 2 MiB bound mirrors the tombstone
  record), timestamps, state. Validation fails closed.
- `.../RecoveryDeliveryRules.java` — pure decisions:
  - deposit: `ACCEPT_NEW` / `IDEMPOTENT_RETRY` (same delivery) /
    `CONFLICT_REJECT` (operation id reused for a different delivery, or a
    new operation born non-PENDING);
  - transitions: never skip `DELIVERED`, never leave a terminal state;
  - only the receipt owner may act on it (receipts are not transferable;
    public access after the owner-protection window creates its own
    receipt for that actor under `TombstoneAccessRules`);
  - startup reconciliation: retry only a PENDING receipt whose hand-off
    provably never started; ambiguous hand-off → `REVIEW_REQUIRED`, never
    automatic replay (replay could duplicate items); DELIVERED →
    re-present acknowledgement only.
- `src/test/java/com/platinum/core/tombstone/recovery/RecoveryDeliveryRulesTest.java`
  — JUnit tests: idempotency/conflict, transition table, owner-only,
  reconciliation ambiguity, validation bounds.
- `tools/static_check.py` — JDK-free static checks (JAR-name/branch
  agreement, package/path, no Bukkit or Sleeves coupling in the model) that
  also reports local-tree completeness honestly.

## Evidence level

**Implemented (unverified).** This local copy is a partial download (111
main Java files; packages after `core/explorer`, `src/main/resources`, the
pre-existing test tree and the `gradlew` script are absent) and no JDK is
installed here, so neither compilation nor the JUnit tests have run.
Static check passes (`python3 tools/static_check.py`, 0 failures). Build
proof still needs the full repo + Java 25 + Paper 26.1.2:
`./gradlew --no-daemon clean test build` in CI or on the owner's machine.

## Next steps (in order)

1. Full-tree build/test proof (above); settle canonical branch
   (`master` vs `feature/standalone-core`) and Gradle-vs-Maven with owner.
2. Persistence adapter for receipts (schema-versioned, atomic replace,
   backup — same pattern as the tombstone repository/journal), integrated
   with `TombstoneTransactionJournal` so DELIVERY_REVIEW_REQUIRED and
   mailbox REVIEW_REQUIRED are one story, not two.
3. Controlled inventory-transfer adapter obeying these rules
   (persist PENDING → hand off → record DELIVERED → owner ack), then
   death capture, placement, protection-listener registration and UI.
4. Disposable Paper runtime acceptance (enable/disable/restart,
   crash-mid-delivery drill) before any live server.

## Receipt codec (2026-12-14, local only)

`RecoveryReceiptCodec`: schema-versioned (`PB-RCPT/1`), SHA-256-
checksummed one-line record format for receipts — the persistence
adapter's record definition, before any file/database wiring. Decode
fails closed on tamper/truncation/oversize/multi-line/unknown schema;
the receipt constructor re-validates all field bounds. No I/O, no
Bukkit/Paper, standalone (no 5 Sleeves coupling). Tests authored in
`RecoveryReceiptCodecTest` (round-trip all states, tamper/state-
escalation rejection, unknown schema); `tools/static_check.py` now
covers 6 recovery sources, 0 failures. Still implemented
(unverified): no JDK locally, compile/JUnit not run.

## Receipt store (2026-12-14, local only)

`RecoveryReceiptStore`: file-backed persistence adapter wiring
rules + codec together (next-steps item 2, minus journal
integration, which needs the absent full tree). Synchronized,
bounded (10,000 receipts / 8 MiB), persist-before-report with
in-memory rollback on write failure, temp-file + force +
re-validate + atomic replace, previous valid file kept as `.bak`;
corrupt primary recovers from backup, both corrupt fails closed
(never starts empty). Deposit/transition legality comes only from
`RecoveryDeliveryRules`; `flagForReview` is a system path that can
only move receipts towards REVIEW_REQUIRED; `reconcileAll`
persists review flags for ambiguous PENDING receipts so a later
restart cannot auto-retry them. Pure Java I/O, no Bukkit/Paper,
standalone (no 5 Sleeves coupling); callers must keep I/O off the
tick thread. Tests authored in `RecoveryReceiptStoreTest`
(persist/reload, idempotent/conflict, owner-only/no-skip,
reconcile flag persistence, backup recovery, both-corrupt and
duplicate/full fail-closed); `tools/static_check.py` now covers
8 recovery sources, 0 failures. Still implemented (unverified):
no JDK locally, compile/JUnit not run. Next: journal integration
+ controlled inventory-transfer adapter in the full tree, then
death capture/UI and disposable-Paper crash drills.

## Delivery coordinator (2026-12-14, local only)

`RecoveryDeliveryCoordinator`: the controlled delivery sequence over
the store — owner check (stranger deposits/hands off nothing),
persist PENDING before the hand-off port is called, record
DELIVERED only on a confirmed hand-off, owner acknowledgement.
Item movement stays behind a `HandOff` port
(CONFIRMED / NOT_STARTED / AMBIGUOUS) with no Bukkit/Paper types;
the Paper inventory adapter implements it later, off the tick
thread, in the full tree. Idempotent retries never re-hand-off
DELIVERED/ACKNOWLEDGED receipts; NOT_STARTED stays PENDING and
retryable; ambiguous/throwing hand-offs and DELIVERED-persist
failures flag REVIEW_REQUIRED instead of replaying (replay could
duplicate items). Deliveries serialize in-process; cross-process
locking is not claimed (one server owns the store file). Tests
authored in `RecoveryDeliveryCoordinatorTest` (happy path +
PENDING-before-hand-off, stranger, not-started retry, ambiguous
no-replay, conflict); `tools/static_check.py` now covers 10
recovery sources. Still implemented (unverified): no JDK locally,
compile/JUnit not run. Next: journal integration + Paper hand-off
adapter in the full tree, then death capture/UI and disposable
Paper crash drills.

## Journal + journal store (2026-12-14, local only)

`RecoveryJournal`: append-only checksum-chained journal
(`PB-JRNL/1` SHA-256 chain over sequence/kind/operation/from/to/
timestamp/previous checksum, genesis = 64 zeroes). Deposit and
transition entries; the from-state is derived from the journal,
never trusted from the caller; replay/restore fail closed on
sequence gaps, reordering, chain/checksum mismatch, backwards
clock, duplicate deposits and illegal transitions; bounded at
100,000 entries. Tests in `RecoveryJournalTest`.

`RecoveryJournalStore` (slice 6): file persistence adapter for the
journal — one strict canonical `PB-JRNL/1` line per entry
(exact field count, canonical UUID/enum/lowercase-hex checksum
spellings; anything else is corruption, never best-effort parsed).
Append-before-report with in-memory rollback on write failure,
using the receipt store's proven pattern (temp file, force to
disk, re-parse + whole-chain re-verify, atomic replace, previous
valid file kept as `.bak`) rather than raw append+fsync, so a
torn write can never leave a half-line as the newest evidence;
switching to true append is a full-tree decision needing crash
tests. Corrupt primary recovers from a valid backup (a corrupt
primary never overwrites the last good backup); both corrupt, a
symlink/non-regular file, >32 MiB or >100,000 entries fail closed
instead of starting an empty journal over the evidence. Reload
restores and continues the chain (sequence/checksums do not
restart); a full journal rejects appends rather than rotating
history silently. `reconcileWith(RecoveryReceiptStore)` is a
read-only divergence report (missing receipt / receipt not
journalled / state diverged, chain re-verified via replay): it
writes and flags nothing, because until coordinator wiring in the
full tree fixes the receipt-vs-journal write order either side
may legitimately be one step ahead after a crash — the caller
routes divergences to REVIEW_REQUIRED/human review.
`RecoveryReceiptStore.receipts()` (bounded snapshot) was added to
make that two-way check possible. Pure Java I/O, no Bukkit/Paper,
standalone (no 5 Sleeves coupling); callers keep I/O off the tick
thread. Tests authored in `RecoveryJournalStoreTest`
(persist/reload + chain continuation, illegal append writes
nothing, backup recovery, both-corrupt and tamper/reorder
fail-closed, canonical encode/decode, reconciliation divergences);
`tools/static_check.py` covers 14 recovery sources plus journal
store invariants. Still implemented (unverified): no JDK locally,
compile/JUnit not run, local tree partial (no gradlew/resources).
Next: Paper hand-off adapter + coordinator journal wiring (fix
write order, then reconcile divergences may auto-flag) in the
full tree, then death capture/UI and disposable-Paper crash drills.

## Coordinator journal wiring (2026-12-14, local only)

Slice 7 wires `RecoveryDeliveryCoordinator` to `RecoveryJournalStore`
(three-argument constructor; the two-argument unjournalled constructor
remains only as the legacy/migration path — production wiring must use
the journalled one). This fixes the receipt-vs-journal write order the
journal-store slice left open:

- Deposit: receipt store first, then journal DEPOSIT; the hand-off
  port is gated on both. A crash between them leaves an unjournalled
  PENDING receipt whose hand-off provably never started, so the next
  delivery / `reconcileJournal(now)` backfills the DEPOSIT entry
  before anything moves.
- Transitions (DELIVERED / REVIEW_REQUIRED / ACKNOWLEDGED): journal
  first, receipt store second. The journal append is the commit
  point; the receipt store is a projection caught up best-effort
  (`RecoveryReceiptStore.applyJournalledTransition`, package-private
  so only the coordinator can apply journal-committed transitions
  without impersonating the owner). If the journal append fails after
  a confirmed hand-off, the receipt is flagged REVIEW_REQUIRED
  instead of replaying; if neither side can record the flag, both
  failures surface.
- Divergence repair is deterministic: when one side can reach the
  other through legal transitions, the lagging side advances step by
  step (journal-ahead crash repairs the receipt with no re-hand-off;
  receipt-ahead catches the journal up). Repair runs inside
  `deliver`/`acknowledge` before any hand-off/ack, and across all
  operations in `reconcileJournal(now)`, which returns repaired count
  plus remaining divergences and is safe to re-run. Repair timestamps
  are the repair time, never a fabricated original time.
- Unrepairable, fail-closed, human review: journalled operation with
  no receipt (a re-presented receipt is also blocked — the journal
  holds no payload fingerprint to prove it is the journalled
  delivery), unjournalled non-PENDING receipt (unproven history is
  not backfilled; delivery returns REVIEW_REQUIRED and ack is
  refused), and state pairs with no legal path between them.
  Acknowledgement is idempotent once committed, never journalled
  twice. A backwards coordinator clock relative to the journal
  (`RecoveryJournal.lastAtMillis` / store delegate) is rejected
  before deposit or hand-off. Migration: legacy unjournalled
  receipts go through `reconcileAll` with the ambiguous set first;
  only their PENDING receipts backfill automatically.

Tests authored in `RecoveryJournalledDeliveryTest` (13 tests: happy
path ordering, stranger/conflict journal nothing, NOT_STARTED retry,
ambiguous review, journal-ahead DELIVERED and ACK crash repair with
no re-hand-off, receipt-ahead catch-up, PENDING backfill,
missing-receipt and unjournalled-DELIVERED blocking, backwards
clock, ack guards, reload agreement); `tools/static_check.py` covers
15 recovery sources plus coordinator wiring invariants. Still
implemented (unverified): no JDK locally, compile/JUnit not run,
local tree partial (no gradlew/resources). Next: Paper hand-off
adapter (inventory transfer behind the HandOff port) + death
capture/UI in the full tree, trading-escrow crash recovery on the
same pattern, then disposable-Paper crash drills.
