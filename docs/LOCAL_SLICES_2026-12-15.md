# PlatinumBridge local slices — 2026-12-15 (local only)

Standalone Platinum Survival Paper plugin. Not a 5 Sleeves product; no
Sleeves content or coupling in any new source (enforced by
`tools/static_check.py`). No push/merge/deploy. All four slices are pure
Java models + authored JUnit tests: Paper wiring (death listener, inventory
hand-off, entity spawning, menu routes) stays in the full tree because this
local copy is partial (130 main Java files, no resources, no `gradlew`) and
has no JDK, so nothing here is compile-, build- or runtime-verified.

Evidence level for everything below: **Implemented (unverified)**.
`python3 tools/static_check.py` passes with 0 failures (171 checks).

## 1. Tombstone death capture + journalled transfer prep

`src/main/java/com/platinum/core/tombstone/capture/`

- `DeathCaptureRequest` — immutable death snapshot descriptor (UUIDs,
  ordinary vs emergency-respawn cause, keep-inventory, eligible stacks
  ≤256, payload SHA-256/≤2 MiB, namespaced world key, block coords).
  Emergency confirmation is meaningless for ordinary deaths and rejected.
- `DeathCaptureRules` — ordered plan: snapshot → persist record → journal
  intent → suppress vanilla drops → place marker or expose recovery route
  → reconcile on restart. Failed persistence leaves vanilla drops intact
  (spec safety rule 3); no safe marker means durable recovery storage,
  never discarded items (rule 8); unconfirmed Emergency Respawn causes no
  death; keep-inventory is never changed as a side effect.
  `maySuppressVanillaDrops` is the single gate the death listener checks.
- `TombstoneTransferRules` — bridges the 10-minute owner window
  (`TombstoneAccessRules`) and the recovery mailbox: access → capacity
  simulation → persist PENDING receipt → journal deposit → hand-off →
  record DELIVERED → update remainder → acknowledgement. Partial retrieval
  leaves the remainder; public access creates the actor's own receipt;
  the tombstone may be marked retrieved only after confirmed full
  delivery; interrupted transfers reconcile like mailbox deliveries
  (ambiguous hand-off → review, never replay).

Still open (full tree): death-event capture incl. armour/offhand snapshot,
placement planner integration, block/sign placement + protection listener
registration, read-only info UI, physical retrieval, lifecycle wiring,
disposable-Paper crash drills.

## 2. Trading escrow crash recovery

`src/main/java/com/platinum/core/trade/escrow/`

- `TradeEscrowState` / `TradeEscrowRecord` — durable escrow record with
  per-offer fingerprints, offer version, per-side confirmed version and
  delivery/return evidence. Currency offers are rejected outright until
  atomic two-account transfer exists. State/evidence consistency is
  validated in the constructor (e.g. COMMITTED requires both deliveries).
- `TradeEscrowRules` — persist-before-removal gate; any offer change bumps
  the version and resets both confirmations; stale-version confirmations
  are rejected; commit requires both confirmations of the current version
  plus simulated capacity both ways; restart reconciliation returns OPEN
  escrows to owners (never auto-commits) and sends ambiguous
  COMMITTING/RETURNING escrows to REVIEW_REQUIRED instead of replaying or
  blindly returning.
- `TradeEscrowJournal` — append-only SHA-256 checksum-chained phase
  journal (escrow persisted, offer changed, confirmed, commit/return
  intent, delivered/returned, review). Commit intent is illegal evidence
  unless both sides confirmed the current version; replay fails closed on
  gaps, reordering, tamper or backwards clock.
- `TradeEscrowCodec` — `PB-TESC/1` checksummed one-line record format,
  fail-closed decode.

Still open (full tree): file persistence adapter for record+journal,
wiring into the trade module/GUI, disconnect/shutdown return paths,
two-player + crash acceptance. Trading remains disabled for public use.

## 3. Living Population feasibility slice (LP-01/LP-02 prep)

`src/main/java/com/platinum/core/population/`

- `PopulationNpc` — identity record enforcing the owner-approved shape:
  hostile NPCs must carry a group id, friendly/neutral must be solo;
  namespaced faction/world ids; bounded inventory; respawn state/time
  consistency. No player-slot/tab-list identity exists in the model.
- `PopulationRules` — spawn/respawn decisions (delay, population cap →
  hibernate, group cap, safe+loaded location only, not in view/combat);
  defeat loot exists in exactly one place (hostile drops clear the
  record, friendly/neutral preserve); real gathering only (obtained
  resource + tool + window budget + capacity); companion record with
  recoverable defeat (no permanent-loss state) and owner/cap/location
  summon gate, one active companion initially.
- `PopulationFeasibility` — LP-01 evidence gate: packet-only illusion is
  REJECTED by specification regardless of evidence; Mannequin/native/
  adapter candidates stay PROTOTYPE_ONLY until all nine critical criteria
  (skin, nametag, mob targeting, damage/knockback, pathfinding,
  equipment, death/loot, chunk persistence, no slot/tab) are proven
  together on disposable Paper; READY_FOR_LP02 still is not production
  selection, and a versioned adapter still needs owner review.

Still open: the actual LP-01 disposable-Paper prototype (Mannequin
targeting/pathfinding/knockback proof), persistence, AI, menus.

## 4. V2-01B reconciliation prep

`src/main/java/com/platinum/core/reconciliation/`

- `FeatureEvidenceRecord` — one traceable feature row using the AGENTS.md
  evidence levels, with source/config/route/capability/persistence/test/
  acceptance/gap fields (explicit `n/a: <reason>` counts as traced; gaps
  must be recorded, `none` when there are none).
- `ReconciliationRules` — missing-trace detection, claim-inflation
  problems, effective-level downgrade (build/runtime/owner-approval
  references cap the claim; never upgrades), duplicate detection, and the
  exit summary gating V2-02C2 (`mayStartV202C2`).
- `V201bFamilyCatalogue` — the documented family classification as seed
  rows. **Finding:** the V2-01B document's prose says 30 feature families
  but its table lists 29 rows; the catalogue encodes the 29 traceable
  rows, flags `hasCountDiscrepancy()`, and does not invent a thirtieth.
  Identifying the missing family or correcting the prose is a V2-01B
  exit item. Seed rows summarise as 0/29 complete, exit not met.

Still open: filling exact sub-feature evidence per row in the full tree,
resource-ownership audit, permission matrix, persistence matrix.

## Tests authored (not run)

26 JUnit tests across 4 new test classes (7 death-capture/transfer,
7 trade escrow, 6 population, 6 reconciliation). No JDK is installed in
this environment (`java: command not found`), the local tree is partial
and `gradlew` is absent, so compilation and JUnit execution remain
outstanding: full repo + Java 25 + Paper 26.1.2,
`./gradlew --no-daemon clean test build`, then disposable Paper runtime
and crash drills before any live server.

## 5. Trade escrow file store (added later 2026-12-15)

`TradeEscrowStore` — file persistence adapter for escrow records
(PB-TESC/1 lines, atomic replace + `.bak`, persist-before-report with
rollback, corrupt-primary backup recovery, bounded 10,000/8 MiB,
symlinks refused). Insert is OPEN-only with idempotent retry /
conflict rejection; updates cannot rewrite history (identity, offer
version, clock, delivery/return evidence, state path; terminal
immutable). `reconcileAll` persists REVIEW_REQUIRED for ambiguous
COMMITTING/RETURNING escrows and only reports OPEN-return /
projection actions. 6 authored JUnit tests
(`TradeEscrowStoreTest`), not run — no JDK here. Still open: journal
persistence adapter, trade GUI/inventory wiring, crash drills;
trading remains disabled for public use.

## 6. Trade escrow journal file store (added later 2026-12-15)

`TradeEscrowJournalStore` — file persistence adapter for the phase
journal (`PB-TESC-JRNL/1` lines, atomic replace + `.bak`,
append-before-report with rollback incl. illegal-phase attempts,
whole-chain + phase-order re-verification on load — commit intent
without both confirmations is corrupt evidence — bounded
100k/32 MiB, symlinks refused). Read-only `reconcileWith` against
`TradeEscrowStore` reports MISSING_RECORD / RECORD_NOT_JOURNALLED /
STATE_DIVERGED; a record lagging the journal by the one
crash-interrupted write (intent journalled, record not yet updated)
is consistent, never a divergence, and nothing is auto-repaired or
replayed. 6 authored JUnit tests (`TradeEscrowJournalStoreTest`),
not run — no JDK here. Still open: trade GUI/inventory wiring,
disconnect/shutdown paths, crash drills; trading remains disabled
for public use.

## 7. Trade escrow coordinator (added later 2026-12-15)

`TradeEscrowCoordinator` — wires `TradeEscrowStore` +
`TradeEscrowJournalStore` into one journal-first protocol (the escrow
analogue of the tombstone recovery coordinator): every transition
journals its phase before persisting the record projection, so a crash
leaves the record lagging the journal by exactly one recoverable step,
never claiming a hand-off the journal did not authorise.
`mayRemoveFromInventory` is the single GUI gate (persisted OPEN +
journalled deposit). Retries are idempotent (open, confirm, begin
commit/return, delivery/return reports). `reconcileOnStartup` catches up
one-step lag (second hand-off, review flag), routes ambiguous
intent-without-projection and unjournalled records to REVIEW_REQUIRED
(never replay, never blind return), reports journal-only trades as
review-only, and reports OPEN escrows for return to owners without
auto-committing. `TradeEscrowJournalStore.reconcileWith` now also treats
an OPEN record lagging a REVIEW_FLAGGED phase as consistent crash lag.
9 authored JUnit tests (`TradeEscrowCoordinatorTest`), not run — no JDK
here (`java: command not found`), partial tree, no `gradlew`;
`tools/static_check.py` 203 ok / 0 failures. Still open: trade
GUI/inventory adapter calling the coordinator, disconnect/shutdown
paths, disposable-Paper crash drills; trading remains disabled for
public use.

## 8. Operator review queue (added later 2026-12-15)

`OperatorReviewQueue` (`core/review/`) — one bounded (max 200, overflow
counted), deterministic, read-only queue over tombstone recovery receipts
+ trade escrows: REVIEW_REQUIRED (ambiguous) first, then conflicting
duplicate ids, stuck in-flight (≥30 min: PENDING/DELIVERED/OPEN/
COMMITTING/RETURNING), and future-timestamp clock skew; terminal and
fresh in-flight records excluded as healthy; exact duplicates counted
once. Every entry's only action is HUMAN_REVIEW_ONLY — it never
delivers, returns, replays or mutates; resolution stays with the owning
coordinator plus a human. 6 authored JUnit tests
(`OperatorReviewQueueTest`), not run — no JDK here
(`java: command not found`), partial tree, no `gradlew`;
`tools/static_check.py` passes 0 failures. Still open: wiring into an
operator menu/command in the full tree, disposable-Paper crash drills;
trading remains disabled for public use.

## 9. Operator review resolution rules + ledger (added later 2026-12-15)

`OperatorReviewResolution` + `OperatorReviewResolutionLedger`
(`core/review/`) — how a human resolves a queue entry without ever
replaying an ambiguous hand-off. Approving an evidence-based proposal
(CONFIRM_APPLIED_FROM_EVIDENCE / RETURN_TO_OWNER_FROM_EVIDENCE) only
authorises the owning coordinator to record that outcome;
`REPLAY_HANDOFF` is a named proposal kind that is always refused
(`mayAutoReplay` is enforced false in the `Outcome` constructor).
AMBIGUOUS entries require an evidence SHA-256 fingerprint and
four-eyes approval (approver ≠ proposer); CONFLICT and CLOCK_SKEW
entries cannot be settled by hand-off evidence (escalate/keep only);
stale expected-state, proposals older than 15 minutes, and timestamps
beyond 60 s clock skew fail closed. Rejecting a proposal leaves the
entry in review and does not consume its exactly-once slot. The ledger
makes the first approved evidence resolution terminal: exact retries
are idempotent no-ops, a different resolution conflicts with the
original standing, and every decision (including refusals) appends to
a bounded, never-evicted, SHA-256 hash-chained audit — a full audit
fails closed rather than permitting unaudited approvals. 9 authored
JUnit tests (`OperatorReviewResolutionTest`), not run — no JDK here
(`java: command not found`), partial tree, no `gradlew`;
`tools/static_check.py` 227 ok / 0 failures. Still open: ledger
file-persistence adapter (same atomic + `.bak` pattern as the other
stores), operator menu/command wiring in the full tree,
disposable-Paper crash drills; trading remains disabled for public use.

## 10. Operator review resolution ledger persistence (added later 2026-12-15)

`OperatorReviewResolutionLedgerStore` (`core/review/`) — file
persistence for the resolution ledger, following the recovery/escrow
journal-store pattern: one strict canonical `PB-ORRL/1` line per audit
entry, append-before-report with in-memory rollback on write failure
(so `coordinatorMustApply` is only reported once the approval is
durable, and an unpersisted approval consumes neither audit nor the
exactly-once slot), temp-file force + re-parse + atomic replace with
the previous valid file kept as `.bak`, symlink/non-regular and
32 MiB / audit-cap bounds failing closed. Loading re-verifies the
whole hash chain and, via the new `OperatorReviewResolutionLedger.restore`,
the decision semantics derivable from the audit — a forged approved
`REPLAY_HANDOFF`, a terminal without evidence, a second terminal or
any non-conflict entry after resolution, and the never-audited
idempotent/audit-full outcomes are refused even with correctly
recomputed hashes (four-eyes is enforced at resolve time before
persisting; severity is not stored in the audit). A corrupt, missing,
truncated or rolled-back primary recovers the newer `.bak`; a primary
and backup that diverge fail closed rather than choosing a history.
9 authored JUnit tests (`OperatorReviewResolutionLedgerStoreTest`),
not run — no JDK here (`java: command not found`), partial tree, no
`gradlew`; `tools/static_check.py` 239 ok / 0 failures. Still open:
operator menu/command wiring in the full tree, disposable-Paper
crash drills; trading remains disabled for public use.

## 11. Unified startup reconciliation (added later 2026-12-15)

`OperatorStartupReconciliation` (`core/review/`) — one fixed-order,
fail-fast startup pass over every ambiguous-outcome store: tombstone
recovery journal/receipt reconciliation, then trade escrow
journal/record reconciliation (OPEN reported for return, never
auto-committed), then the operator queue rebuilt from reconciled
snapshots, cross-checked against the persisted resolution ledger.
Queue entries with an approved terminal resolution become pending
coordinator applications (record the decided outcome, never replay);
resolutions against a moved state are stale; resolutions with no
matching record are orphaned and never applied blindly; resolutions
whose record left the queue count as closed; the rest await a human.
The report enforces `mayAutoReplay=false` and an honest
`requiresOperatorAttention` matching its contents, and makes no
server-open policy decision. 6 authored JUnit tests
(`OperatorStartupReconciliationTest`), not run — no JDK here
(`java: command not found`), partial tree, no `gradlew`;
`tools/static_check.py` 250 ok / 0 failures. Still open: wiring into
plugin bootstrap + operator menu/command in the full tree,
disposable-Paper crash drills; trading remains disabled for public use.

## 12. Operator review report view model (added later 2026-12-15)

`OperatorReviewReport` (`core/review/`) — read-only bounded view model
over the startup reconciliation report, so the full-tree operator
menu/command wiring has nothing left to decide: headline (attention
required or not, never-auto-replay stated), awaiting-human counts by
severity with queue-overflow noted, pending applications labelled
"record decided outcome only, never replay", stale and orphaned
resolutions labelled never-apply-blindly, closed/divergence/healthy
counts. Output capped at 64 lines / 200 chars per line with omissions
counted (never silently dropped) and control characters stripped so a
hostile state string cannot forge report lines; `mayAutoReplay` is
enforced false in the view. It mutates, delivers, returns and replays
nothing, and carries no player names or item contents. 6 authored
JUnit tests (`OperatorReviewReportTest`), not run — no JDK here
(`java: command not found`), partial tree, no `gradlew`;
`tools/static_check.py` 259 ok / 0 failures. Still open: operator
menu/command + bootstrap wiring in the full tree, disposable-Paper
crash drills; trading remains disabled for public use.

## 13. Operator review escalation plan (added later 2026-12-15)

`OperatorReviewEscalation` (`core/review/`) — plan-only urgency view
over the startup reconciliation report, so menu/command/notification
wiring has no thresholds left to invent: ambiguous/conflict/clock-skew
entries and pending/stale/orphaned resolutions escalate immediately at
any age; merely stuck entries watch → remind at 4h → escalate at 24h,
with due-in times. Deterministic ordering (level, severity, oldest
first), bounded at 200 items with omissions counted. It sends no
notification (`sendsNotification` enforced false), mutates, delivers,
returns and replays nothing (`mayAutoReplay` enforced false, every item
HUMAN_REVIEW_ONLY). 6 authored JUnit tests
(`OperatorReviewEscalationTest`), not run — no JDK here
(`java: command not found`), partial tree, no `gradlew`;
`tools/static_check.py` 268 ok / 0 failures. Still open: operator
menu/command + bootstrap + any notification channel wiring in the full
tree, disposable-Paper crash drills; trading remains disabled for
public use.

## 14. Operator review acknowledgement (added later 2026-12-15)

`OperatorReviewAcknowledgement` (`core/review/`) — bounded "seen,
handling it" acks over the escalation plan so two operators do not
chase the same entry: an ack quiets the reminder only, never resolves
the entry (`resolvesEntry` enforced false), never replays
(`mayAutoReplay` enforced false), and the item resurfaces at its
original level when the ack expires. Lifetime caps by urgency
(escalate-now 1h, remind 24h, watch 4h) so ambiguous hand-offs cannot
be snoozed away; duplicate acks and future-dated acks beyond 60s skew
fail closed; acks for items no longer in the plan are reported stale,
never silently kept; output bounded at 200 with omissions counted and
next ack expiry surfaced. 6 authored JUnit tests
(`OperatorReviewAcknowledgementTest`), not run — no JDK here
(`java: command not found`), partial tree, no `gradlew`;
`tools/static_check.py` 277 ok / 0 failures. Still open:
operator menu/command + bootstrap + ack persistence wiring in the
full tree, disposable-Paper crash drills; trading remains disabled
for public use.

## 15. Operator review acknowledgement persistence (added later 2026-12-15)

`OperatorReviewAcknowledgementStore` (`core/review/`) — file persistence
for the slice-14 acks so a restart does not make two operators chase the
same entry: strict canonical `PB-ORACK/1` lines, bounded 200/1 MiB,
symlinks refused, persist-before-report with in-memory rollback (temp +
force + re-parse compare + atomic replace, previous valid file as
`.bak`). `acknowledge` validates through
`OperatorReviewAcknowledgement.view` itself (item in current plan,
urgency lifetime cap, clock skew) and refuses duplicate live acks,
already-expired and stale-item acks; only the acking operator may
release early (absent release is an idempotent no-op); `pruneExpired`
drops expired acks durably. Loading prunes expired acks and fails
closed on corrupt/duplicate/over-24h/future-dated/non-canonical
records; corrupt or missing primary recovers a valid `.bak`, both
corrupt throws. Acks are current state, not audit history, so a valid
primary wins over the backup — worst case a released ack reappears
until its bounded expiry, which only quiets a reminder and still
resolves/replays nothing. 7 authored JUnit tests
(`OperatorReviewAcknowledgementStoreTest`), not run — no JDK here
(`java: command not found`), partial tree, no `gradlew`;
`tools/static_check.py` 287 ok / 0 failures. Still open:
operator menu/command + bootstrap wiring in the full tree,
disposable-Paper crash drills; trading remains disabled for
public use.

## 16. Operator review application plan (added later 2026-12-15)

`OperatorReviewApplicationPlan` (`core/review/`) — plan-only steps for
the startup report's pending coordinator applications, so bootstrap/
menu wiring has no safety decision left to invent: each pending
evidence-based resolution becomes one `RECORD_DECIDED_OUTCOME_ONLY`
step (record the decided outcome via the owning coordinator, never
re-run the hand-off; `mayAutoReplay` and `executesApplication`
enforced false), stale resolutions block as `STALE_STATE` and
orphaned ones as `ORPHANED_NO_RECORD`, never steps. Duplicate or
doubly-classified entries and negative/future-dated (beyond 60 s
skew) approval times fail closed; approvals older than 24 h are
flagged overdue, not dropped; output bounded at 200 with omissions
counted. `checkPrecondition` re-checks a step against the record's
live state immediately before recording — only an exact state match
is `READY_TO_RECORD`, a moved or missing record blocks back to human
review. 7 authored JUnit tests
(`OperatorReviewApplicationPlanTest`), not run — no JDK here
(`java: command not found`, no `/usr/lib/jvm`), partial tree, no
`gradlew`; `tools/static_check.py` 296 ok / 0 failures. Still open:
operator menu/command + bootstrap wiring in the full tree,
disposable-Paper crash drills; trading remains disabled for public
use.

## 17. Operator review application verification (added later 2026-12-15)

`OperatorReviewApplicationVerification` (`core/review/`) — read-only
post-application check over the slice-16 plan, so bootstrap/menu
wiring cannot mistake "asked the coordinator to record" for "closed":
a step is `CLOSED_CONFIRMED` only when the record is off the queue
AND its state moved on from the approved-against state; still-queued,
record-missing (disappearance is not proof), state-unchanged-off-queue
and not-observed findings all stay `HUMAN_REVIEW_ONLY`, and blocked/
omitted plan items keep operator attention required. Duplicate,
non-step or future-dated (beyond 60 s skew) observations fail closed;
`mayAutoReplay` and `mayAutoRetry` are enforced false throughout — a
still-queued step is never auto-retried, because a retry could
double-record or be mistaken for re-running the hand-off. 7 authored
JUnit tests (`OperatorReviewApplicationVerificationTest`), not run —
no JDK here (`java: command not found`, no `/usr/lib/jvm`), partial
tree, no `gradlew`; `tools/static_check.py` 305 ok / 0 failures.
Still open: operator menu/command + bootstrap wiring in the full
tree, disposable-Paper crash drills; trading remains disabled for
public use.

## 18. Operator review application receipt ledger + persistence (added later 2026-12-15)

`OperatorReviewApplicationLedger` + `OperatorReviewApplicationLedgerStore`
(`core/review/`) — the durable, exactly-once counterpart of slice 17's
read-only verification, following the slice-9/10 resolution-ledger
pattern: the finding is computed by
`OperatorReviewApplicationVerification.verify` itself (one-step plan, so
the rules cannot drift), the first `CLOSED_CONFIRMED` becomes a terminal
receipt, an exact re-verification is an idempotent no-op appending
nothing, and any later contradiction (different closed state, different
resolution, record reappearing in the queue) is audited as a conflict
with the original receipt standing — never auto-retried or auto-replayed
(`mayAutoReplay`/`mayAutoRetry` enforced false). Not-closed findings are
audited without consuming the receipt slot; a full bounded audit fails
closed rather than claim an unrecorded closure; verification predating
approval, a backwards ledger clock, step/observation mismatch and
unclean state labels throw before appending. The store persists
`PB-ORAL/1` hash-chained lines append-before-report with rollback, temp
+ force + re-parse + atomic replace, previous valid file as `.bak`,
symlink/bounds refusal, and load-time re-validation of receipt
semantics via `restore` (forged second receipt refused even with a
correct hash; missing/rolled-back primary recovers the newer backup,
diverging primary/backup fail closed). 13 authored JUnit tests
(`OperatorReviewApplicationLedgerTest` 7 +
`OperatorReviewApplicationLedgerStoreTest` 6), not run — no JDK here
(`java`/`javac` absent, no `/usr/lib/jvm`), partial tree, no
`gradlew`; `tools/static_check.py` 323 ok / 0 failures. Still open:
operator menu/command + bootstrap wiring in the full tree,
disposable-Paper crash drills; trading remains disabled for public use.

## 19. Operator review application receipt export + retention plan (added later 2026-12-15)

`OperatorReviewApplicationReceiptExport` (`core/review/`) — read-only
export/audit summary over the slice-18 receipt ledger, so operator
menu/command wiring has no export or pruning decision left to
invent: the audit is re-validated through
`OperatorReviewApplicationLedger.restore` first (broken chain or
forged receipt semantics throw, so an export cannot launder a
tampered ledger), counts are exact (receipts / not-closed /
conflicts / unresolved), receipt+conflict detail lines are bounded
at 100 with omissions counted and controls stripped, and the export
carries the ledger head hash plus a SHA-256 fingerprint over its
own lines. Retention is plan-only: receipts and conflicts are never
archive-eligible, only a not-closed entry superseded by a receipt
and past the caller's retention window is eligible for
archive-then-compact by an operator in the full tree — the hash
chain is never edited in place, and this class executes no pruning,
deletes nothing and never auto-replays/retries (all enforced
false). Future-dated audit entries fail closed. 7 authored JUnit
tests (`OperatorReviewApplicationReceiptExportTest`), not run — no
JDK here (`java`/`javac` absent, no `/usr/lib/jvm`), partial tree,
no `gradlew`; `tools/static_check.py` 331 checks ok / 0 failures.
Still open: operator menu/command + bootstrap wiring in the full
tree, disposable-Paper crash drills; trading remains disabled for
public use.

## 20. Operator review application receipt archive plan (added later 2026-12-15)

`OperatorReviewApplicationReceiptArchivePlan` (`core/review/`) —
verified archive/compaction plan prep over slice 19's retention
eligibility, so operator menu/command wiring has no archive
decision left to invent: the export is re-derived from the audit
through `OperatorReviewApplicationReceiptExport.summarize` (which
re-validates the hash chain and receipt semantics via `restore`)
and must match the supplied export exactly, and the operator must
confirm both the export fingerprint and the ledger head hash — any
mismatch is a stale export and fails closed, so a plan cannot be
prepared against a ledger that moved on since review. Exactly the
slice-19 eligible set is listed (not-closed entries superseded by
a later receipt and past the retention window, as
archive-then-compact with entry hash and superseding receipt seq),
bounded at 100 listed steps with omissions counted and
eligible/retained counts exact; the deterministic SHA-256 plan
fingerprint covers the full eligible set including omitted steps,
and an empty plan is labelled empty. Any unresolved entry or
conflict anywhere blocks the whole plan (receipts and conflicts
are never eligible), as do future-dated entries and a missing or
nil operator identity. Plan-only and HUMAN_REVIEW_ONLY: it
executes no archive or compaction, deletes nothing, never edits
the hash chain in place, and never auto-replays, auto-retries or
auto-deletes (all enforced false); a future operator-driven
executor must archive first, verify, and only then compact into a
new chain segment. 8 authored JUnit tests
(`OperatorReviewApplicationReceiptArchivePlanTest`), not run — no
JDK here (`java`/`javac` absent, no `/usr/lib/jvm`), partial tree,
no `gradlew`; `tools/static_check.py` 340 checks ok / 0 failures.
Still open: operator-driven archive executor + operator
menu/command + bootstrap wiring in the full tree, disposable-Paper
crash drills; trading remains disabled for public use.

## 21. Operator review application receipt archive verification (added later 2026-12-15)

`OperatorReviewApplicationReceiptArchiveVerification` (`core/review/`) —
post-archive verification prep over slice 20's plan, so a future
operator-driven executor has no "did the archive match the plan?"
decision left to invent before compaction: the original audit is
re-validated through `OperatorReviewApplicationLedger.restore`
(broken chain/forged receipt semantics throw), the plan must belong
to that exact audit (total entries + head hash) and the operator
must confirm the plan fingerprint — any mismatch is a stale plan
and fails closed. The archived set, named by entry hash, must match
the plan exactly (archived/retained counts exact, every listed step
archived with its exact hash, duplicates/unknown hashes refused);
every archived entry must be a not-closed entry whose superseding
receipt is retained, so receipts and conflicts are never archivable
and retained entries are exactly the audit minus the archived set.
An empty plan verifies only against an empty archive. The
deterministic SHA-256 fingerprint covers the full archived set in
audit order including plan-omitted steps. Verification-only and
HUMAN_REVIEW_ONLY: it archives, compacts and deletes nothing, never
edits the hash chain in place, and never auto-replays, auto-retries
or auto-deletes (all enforced false). 7 authored JUnit tests
(`OperatorReviewApplicationReceiptArchiveVerificationTest`), not
run — no JDK here (`java`/`javac` absent, no `/usr/lib/jvm`),
partial tree, no `gradlew`; `tools/static_check.py` 349 checks
ok / 0 failures. Still open: operator-driven archive executor +
compaction into a new chain segment, operator menu/command +
bootstrap wiring in the full tree, disposable-Paper crash drills;
trading remains disabled for public use.

## 22. Operator review application receipt compaction plan (added later 2026-12-15)

`OperatorReviewApplicationReceiptCompactionPlan` (`core/review/`) —
compaction plan prep over slice 21's archive verification, so a
future operator-driven executor has no "what exactly becomes the
new chain segment?" decision left to invent: the verification is
re-derived from the audit, plan and archived hashes through
`ArchiveVerification.verify` (re-validating chain and receipt
semantics) and must match the supplied verification exactly, and
the operator must confirm the verification fingerprint — any
mismatch is a stale verification and fails closed. Retained
entries are exactly the audit minus the archived set in original
order (receipts and conflicts always retained), listed bounded
at 100 retain steps with omissions counted and counts exact; the
deterministic PB-ORAL-COMPACT/1 new-segment genesis hash covers
the full retained set including omitted steps, chained to the
old head hash, plan fingerprint and verification fingerprint. An
empty archive is labelled no-compaction-needed with genesis equal
to the head hash (no new segment invented). Plan-only and
HUMAN_REVIEW_ONLY: it compacts, archives and deletes nothing,
never edits the hash chain in place, and never auto-replays,
auto-retries or auto-deletes (all enforced false); a future
executor must write the new segment, verify it against this
plan, and only then retire the old segment. 7 authored JUnit
tests (`OperatorReviewApplicationReceiptCompactionPlanTest`), not
run — no JDK here (`java`/`javac` absent, no `/usr/lib/jvm`),
partial tree, no `gradlew`; `tools/static_check.py` 358 checks
ok / 0 failures. Still open: operator-driven archive executor +
compaction execution, operator menu/command + bootstrap wiring
in the full tree, disposable-Paper crash drills; trading remains
disabled for public use.

## 23. Operator review application receipt compaction verification (added later 2026-12-15)

`OperatorReviewApplicationReceiptCompactionVerification`
(`core/review/`) — post-compaction verification prep over slice
22's compaction plan, so a future operator-driven executor has no
"did the new segment match the plan?" decision left to invent
before the old segment may be retired: the compaction plan is
re-derived from the audit, archive plan, archive verification and
archived hashes through `CompactionPlan.prepare` (re-validating
chain and receipt semantics) and must match the supplied plan
exactly, and the operator must confirm the compaction fingerprint
— any mismatch is a stale compaction plan and fails closed. The
claimed new segment, named by entry hash in order, must equal the
retained set exactly (audit minus archived, original order;
receipts and conflicts always retained), and the claimed genesis
must equal the plan's PB-ORAL-COMPACT/1 genesis; reordered,
duplicated, missing or extra segment entries are compaction drift
and fail closed. An empty plan verifies only against the unchanged
full audit with genesis equal to the head hash.
Verification-only and HUMAN_REVIEW_ONLY: it compacts, archives,
deletes and retires nothing, never edits the hash chain in place,
and never auto-replays, auto-retries, auto-deletes or auto-retires
(all enforced false); retirement stays a separate operator
decision. 6 authored JUnit tests
(`OperatorReviewApplicationReceiptCompactionVerificationTest`),
not run — no JDK here, partial tree, no `gradlew`;
`tools/static_check.py` 377 checks ok / 0 failures (includes a
parallel restore-plan slice). Still open: operator-driven archive
executor + compaction execution + retirement, operator
menu/command + bootstrap wiring in the full tree,
disposable-Paper crash drills; trading remains disabled for
public use.

## 24. Operator review application receipt restore plan (added later 2026-12-15)

`OperatorReviewApplicationReceiptRestorePlan` (`core/review/`) —
archive restore-plan dry run over slice 22's compaction plan, so a
future operator-driven executor can prove an archived segment
could be restored before anyone compacts for real: the compaction
plan is re-derived from the audit, archive plan, archive
verification and archived hashes through `CompactionPlan.prepare`
(re-validating chain and receipt semantics) and must match the
supplied plan exactly, and the operator must confirm the
compaction fingerprint — any mismatch is a stale compaction plan
and fails closed. The dry run merges retained plus archived
entries back by seq and requires an exact reproduction of the
audit (seq, status and hash per position) with the restored head
hash equal to the pre-archive head; restore steps name the
archived entries to reinsert, bounded at 100 listed with omissions
counted and counts exact, and receipts/conflicts are never restore
steps because they were never archived. An empty archive is
labelled no-restore-needed. Dry-run-only and HUMAN_REVIEW_ONLY: it
restores, writes and deletes nothing, never edits the hash chain
in place, and never auto-replays, auto-retries or auto-deletes
(all enforced false); a future executor must restore into a new
segment, verify it against this plan, and only then retire the
compacted segment. 7 authored JUnit tests
(`OperatorReviewApplicationReceiptRestorePlanTest`), not run — no
JDK here (`java`/`javac` absent, no `/usr/lib/jvm`), partial tree,
no `gradlew`; `tools/static_check.py` 377 checks ok / 0 failures
(includes slice 23). Still open: operator-driven archive/compaction
execution + restore execution, operator menu/command + bootstrap
wiring in the full tree, disposable-Paper crash drills; trading
remains disabled for public use.

## 25. Operator review application receipt retirement plan (added later 2026-12-15)

`OperatorReviewApplicationReceiptRetirementPlan` (`core/review/`) —
old-segment retirement plan prep over slice 23's compaction
verification and slice 24's restore dry run, so a future
operator-driven executor has no "may the old segment be retired
yet?" decision left to invent: both proofs are re-derived
(`CompactionVerification.verify` and `RestorePlan.dryRun`, each
re-validating chain and receipt semantics) and must match the
supplied records exactly, and the retiring operator must confirm
both fingerprints — stale/forged evidence fails closed. Retirement
is four-eyes: the retiring operator must differ from both the
compactor and the compaction verifier (enforced in the method and
the record). The restore dry run must already have proven the
archived segment could be restored to the pre-archive head before
retirement is planned; verification/restore disagreement fails
closed. An empty compaction is labelled no-retirement-needed with
genesis equal to the head hash; receipts/conflicts are always
retained in the new segment. Plan-only and HUMAN_REVIEW_ONLY: it
retires, deletes and edits nothing, never edits the hash chain in
place, and never auto-replays, auto-retries, auto-deletes or
auto-retires (all enforced false); retirement itself stays a
separate operator action in the full tree. 7 authored JUnit tests
(`OperatorReviewApplicationReceiptRetirementPlanTest`), not run —
no JDK here, partial tree, no `gradlew`; `tools/static_check.py`
386 ok lines / 0 failures. Still open: operator-driven
archive/compaction/restore/retirement execution, operator
menu/command + bootstrap wiring in the full tree, disposable-Paper
crash drills; trading remains disabled for public use.

## 26. Universal menu / pause / quick-settings descriptor (added later 2026-12-15)

`UniversalMenuRules` (`core/ui/`) — pure descriptor prep converging
on the existing menu owner (the Nether Star GUI / shared GUI
framework; no competing GUI, established journeys preserved,
unfinished destinations stay hidden/disabled/Coming Soon there):
Pause → Resume / Quick Settings / Exit to Main Menu, main menu →
Play / Settings / Exit Game, home/guide prompt opens Quick Settings
(FPS/audio/controls + Exit to Main Menu + Exit Game), atlas map and
settings are ordinary menu screens with back + quick-settings around
them. Touch targets ≥44px (Bedrock/touch), every prompt glyph +
words label (unknown action fails closed), controller/keyboard focus
wraps (invalid fails closed). Honest performance descriptor: a
server plugin cannot set client FPS, so 30/60 targets and
auto/low/balanced/high tiers are presentation descriptors only,
shedding decoration only and keeping labels/cues/warnings; forged
settings normalise safe (volume clamped 0..1, audio gesture-only, OS
reduced-motion never overridden off). Exit decisions save first,
confirm only where unsaved progress is at risk, armed per action;
the descriptor executes nothing (no disconnect/teleport/save/persist
claim) and in-game currency never converts to real money. 7 authored
JUnit tests (`UniversalMenuRulesTest`), not run — no JDK here,
partial tree, no `gradlew`; `tools/static_check.py` 398 ok lines /
0 failures. Evidence level: **Implemented (unverified)**. Still
open: Nether Star GUI wiring in the full tree, Bedrock/touch +
controller device checks, Java 25/Paper build proof, disposable-
Paper drills; trading remains disabled for public use.
