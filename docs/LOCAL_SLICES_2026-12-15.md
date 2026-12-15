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
