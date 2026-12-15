package com.platinum.core.tombstone.recovery;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.UUID;

/**
 * Controlled delivery sequence on top of {@link RecoveryReceiptStore},
 * optionally journalled through {@link RecoveryJournalStore}:
 * persist PENDING, hand off, record DELIVERED, owner acknowledges.
 * The actual item movement stays behind the {@link HandOff} port, so
 * this class has no Bukkit/Paper types, no inventory mutation,
 * and no 5 Sleeves coupling; a Paper adapter implements the port later, off
 * the tick thread, in the full tree.
 *
 * <p>Safety contract:
 * <ul>
 *   <li>Only the receipt owner may trigger a delivery; a stranger's
 *       attempt deposits nothing and hands off nothing.</li>
 *   <li>The PENDING receipt is persisted <em>before</em> the hand-off
 *       port is called, so a crash mid-delivery leaves evidence.</li>
 *   <li>An idempotent retry never re-hands-off a DELIVERED or
 *       ACKNOWLEDGED receipt; only a still-PENDING receipt retries.</li>
 *   <li>A hand-off that provably never started
 *       ({@link HandOffOutcome#NOT_STARTED}) leaves the receipt
 *       PENDING and safely retryable. Anything ambiguous — an
 *       exception, {@link HandOffOutcome#AMBIGUOUS}, or failing to
 *       persist DELIVERED after a confirmed hand-off — flags
 *       REVIEW_REQUIRED instead of replaying, because replay could
 *       duplicate items.</li>
 *   <li>Deliveries are serialized in-process; cross-process locking
 *       is not claimed and remains a deployment constraint (one
 *       server owns the store file).</li>
 * </ul>
 *
 * <p>Journalled write order (three-argument constructor; production
 * wiring must use it — the two-argument constructor is the legacy
 * unjournalled path kept only for migration):
 * <ol>
 *   <li>Deposit: receipt store first, then journal DEPOSIT. The
 *       hand-off port is gated on both, so a crash between them
 *       leaves a PENDING receipt with no journal entry whose
 *       hand-off provably never started; the next delivery (or
 *       {@link #reconcileJournal}) backfills the DEPOSIT entry
 *       before anything moves.</li>
 *   <li>Transitions (DELIVERED / REVIEW_REQUIRED / ACKNOWLEDGED):
 *       journal first, receipt store second. The journal append is
 *       the commit point; the receipt store is a projection that
 *       repair catches up. A crash between them leaves the journal
 *       one legal step ahead, which repair applies to the receipt
 *       without ever re-handing-off.</li>
 *   <li>Divergences repair deterministically when one side can
 *       reach the other through legal transitions (advance the
 *       lagging side step by step), plus the PENDING backfill
 *       above. Anything else — a journalled operation with no
 *       receipt, an unjournalled non-PENDING receipt, or states
 *       with no legal path between them (e.g. ACKNOWLEDGED vs
 *       REVIEW_REQUIRED) — is unrepairable: no hand-off, no
 *       acknowledgement, human review. Repair timestamps are the
 *       repair time, never a fabricated original time.</li>
 *   <li>The coordinator clock must not move backwards relative to
 *       the journal; a backwards {@code nowMillis} is rejected
 *       before anything is deposited or handed off.</li>
 * </ol>
 */
public final class RecoveryDeliveryCoordinator {

    /** What the hand-off port can honestly report. */
    public enum HandOffOutcome {
        /** Items are with the owner; record DELIVERED. */
        CONFIRMED,
        /** Provably nothing moved (e.g. inventory full, checked first). */
        NOT_STARTED,
        /** May have partially happened; never auto-replay. */
        AMBIGUOUS
    }

    /** Item-movement port. Implementations must not claim NOT_STARTED
     *  unless they can prove no item moved. */
    @FunctionalInterface
    public interface HandOff {
        HandOffOutcome handOff(RecoveryMailboxReceipt receipt) throws Exception;
    }

    public enum DeliveryResult {
        DELIVERED,
        ALREADY_DELIVERED,
        ALREADY_ACKNOWLEDGED,
        STILL_PENDING,
        REVIEW_REQUIRED,
        CONFLICT_REJECT,
        NOT_OWNER
    }

    /** Outcome of {@link #reconcileJournal(long)}. */
    public record JournalReconciliation(int repaired,
                                        List<RecoveryJournalStore.Divergence> remaining) {
        public JournalReconciliation {
            remaining = List.copyOf(remaining);
        }
    }

    private enum RepairOutcome { AGREE, REPAIRED, UNREPAIRABLE }

    private final RecoveryReceiptStore store;
    private final RecoveryJournalStore journal;
    private final HandOff handOff;

    /** Legacy unjournalled path; prefer the journalled constructor. */
    public RecoveryDeliveryCoordinator(RecoveryReceiptStore store, HandOff handOff) {
        this.store = Objects.requireNonNull(store, "store");
        this.journal = null;
        this.handOff = Objects.requireNonNull(handOff, "handOff");
    }

    /** Journalled path with the fixed write order documented above. */
    public RecoveryDeliveryCoordinator(RecoveryReceiptStore store,
                                       RecoveryJournalStore journal,
                                       HandOff handOff) {
        this.store = Objects.requireNonNull(store, "store");
        this.journal = Objects.requireNonNull(journal, "journal");
        this.handOff = Objects.requireNonNull(handOff, "handOff");
    }

    /**
     * Present a PENDING receipt and attempt its delivery to the owner.
     * {@code nowMillis} timestamps the DELIVERED / REVIEW_REQUIRED
     * transition; the receipt's own timestamps are never rewritten.
     * With a journal wired, an unrepairable journal/receipt divergence
     * returns {@link DeliveryResult#REVIEW_REQUIRED} and hands off
     * nothing, whatever state the receipt alone claims.
     */
    public synchronized DeliveryResult deliver(RecoveryMailboxReceipt presented,
                                               UUID actorId, long nowMillis)
            throws IOException {
        if (!RecoveryDeliveryRules.mayActOn(presented, actorId)) {
            return DeliveryResult.NOT_OWNER;
        }
        requireMonotonicClock(nowMillis);
        if (journal != null && journal.lastState(presented.operationId()) != null
                && store.find(presented.operationId()).isEmpty()) {
            // Journalled but receipt lost: the journal holds no payload
            // fingerprint, so a re-presented receipt cannot be proven
            // to be the delivery that was journalled. Human review;
            // deposit nothing, hand off nothing.
            return DeliveryResult.REVIEW_REQUIRED;
        }
        RecoveryDeliveryRules.DepositDecision decision = store.deposit(presented);
        if (decision == RecoveryDeliveryRules.DepositDecision.CONFLICT_REJECT) {
            return DeliveryResult.CONFLICT_REJECT;
        }
        if (journal != null
                && repairOperation(presented.operationId(), nowMillis)
                        == RepairOutcome.UNREPAIRABLE) {
            return DeliveryResult.REVIEW_REQUIRED;
        }
        RecoveryMailboxReceipt stored = store.find(presented.operationId()).orElseThrow(
                () -> new IllegalStateException("deposited receipt missing from store"));
        switch (stored.state()) {
            case DELIVERED:
                return DeliveryResult.ALREADY_DELIVERED;
            case ACKNOWLEDGED:
                return DeliveryResult.ALREADY_ACKNOWLEDGED;
            case REVIEW_REQUIRED:
                return DeliveryResult.REVIEW_REQUIRED;
            case PENDING:
                break;
            default:
                throw new IllegalStateException("unknown state " + stored.state());
        }
        if (nowMillis < stored.stateChangedAtMillis()) {
            // Reject before items move: recording DELIVERED or
            // REVIEW_REQUIRED at this clock would be illegal.
            throw new IllegalArgumentException("delivery clock moved backwards");
        }
        HandOffOutcome outcome;
        try {
            outcome = handOff.handOff(stored);
        } catch (Exception failure) {
            // An exception cannot prove nothing moved: ambiguous.
            flagForReview(stored.operationId(), nowMillis);
            return DeliveryResult.REVIEW_REQUIRED;
        }
        if (outcome == null || outcome == HandOffOutcome.AMBIGUOUS) {
            flagForReview(stored.operationId(), nowMillis);
            return DeliveryResult.REVIEW_REQUIRED;
        }
        if (outcome == HandOffOutcome.NOT_STARTED) {
            return DeliveryResult.STILL_PENDING;
        }
        return recordDelivered(stored, actorId, nowMillis);
    }

    /**
     * Owner acknowledgement; legality stays with the store/rules.
     * With a journal wired, divergence repair runs first (after the
     * owner check, so a stranger triggers no writes) and an
     * unrepairable divergence returns ILLEGAL_TRANSITION: an
     * acknowledgement is never journalled over unproven history.
     */
    public synchronized RecoveryReceiptStore.TransitionResult acknowledge(
            UUID operationId, UUID actorId, long nowMillis) throws IOException {
        if (journal == null) {
            return store.transition(operationId, actorId,
                    RecoveryDeliveryState.ACKNOWLEDGED, nowMillis);
        }
        requireMonotonicClock(nowMillis);
        RecoveryMailboxReceipt stored = store.find(operationId).orElse(null);
        if (stored == null) {
            return RecoveryReceiptStore.TransitionResult.NOT_FOUND;
        }
        if (!RecoveryDeliveryRules.mayActOn(stored, actorId)) {
            return RecoveryReceiptStore.TransitionResult.NOT_OWNER;
        }
        if (repairOperation(operationId, nowMillis) == RepairOutcome.UNREPAIRABLE) {
            return RecoveryReceiptStore.TransitionResult.ILLEGAL_TRANSITION;
        }
        stored = store.find(operationId).orElseThrow(
                () -> new IllegalStateException("receipt missing after repair"));
        if (stored.state() == RecoveryDeliveryState.ACKNOWLEDGED) {
            // Already committed (possibly journal-ahead before repair):
            // acknowledgement is idempotent, never journalled twice.
            return RecoveryReceiptStore.TransitionResult.APPLIED;
        }
        if (!RecoveryDeliveryRules.mayTransition(
                stored.state(), RecoveryDeliveryState.ACKNOWLEDGED)) {
            return RecoveryReceiptStore.TransitionResult.ILLEGAL_TRANSITION;
        }
        if (nowMillis < stored.stateChangedAtMillis()) {
            throw new IllegalArgumentException("acknowledgement clock moved backwards");
        }
        // Journal append is the commit point; if it fails nothing is
        // recorded and the owner may safely retry the acknowledgement.
        journal.appendTransition(operationId,
                RecoveryDeliveryState.ACKNOWLEDGED, nowMillis);
        catchUpReceipt(operationId, RecoveryDeliveryState.ACKNOWLEDGED, nowMillis);
        return RecoveryReceiptStore.TransitionResult.APPLIED;
    }

    /**
     * Startup reconciliation between journal and receipt store under
     * the fixed write order: repair every divergence that is provably
     * a crash between the two writes, report the rest for human
     * review. Writes nothing when the stores already agree. Safe to
     * re-run after a failure part-way (each repair step persists
     * before the next). Migration note: receipts written by the
     * legacy unjournalled path should go through
     * {@link RecoveryReceiptStore#reconcileAll} with the ambiguous
     * set first; only their PENDING receipts backfill automatically.
     */
    public synchronized JournalReconciliation reconcileJournal(long nowMillis)
            throws IOException {
        if (journal == null) {
            throw new IllegalStateException("no journal wired into this coordinator");
        }
        requireMonotonicClock(nowMillis);
        int repaired = 0;
        List<RecoveryJournalStore.Divergence> remaining = new ArrayList<>();
        for (RecoveryJournalStore.Divergence divergence : journal.reconcileWith(store)) {
            if (repairOperation(divergence.operationId(), nowMillis)
                    == RepairOutcome.REPAIRED) {
                repaired++;
            } else {
                remaining.add(divergence);
            }
        }
        return new JournalReconciliation(repaired, remaining);
    }

    private DeliveryResult recordDelivered(RecoveryMailboxReceipt stored,
                                           UUID actorId, long nowMillis)
            throws IOException {
        if (journal == null) {
            try {
                RecoveryReceiptStore.TransitionResult recorded = store.transition(
                        stored.operationId(), actorId,
                        RecoveryDeliveryState.DELIVERED, nowMillis);
                if (recorded != RecoveryReceiptStore.TransitionResult.APPLIED) {
                    store.flagForReview(stored.operationId(), nowMillis);
                    return DeliveryResult.REVIEW_REQUIRED;
                }
            } catch (IOException persistFailure) {
                // Items moved but DELIVERED could not be persisted: the
                // on-disk PENDING receipt is now ambiguous. Flag it; if
                // even that cannot persist, surface both failures.
                try {
                    store.flagForReview(stored.operationId(), nowMillis);
                } catch (IOException flagFailure) {
                    persistFailure.addSuppressed(flagFailure);
                    throw persistFailure;
                }
                return DeliveryResult.REVIEW_REQUIRED;
            }
            return DeliveryResult.DELIVERED;
        }
        try {
            // Commit point: durable evidence the hand-off confirmed,
            // written before the receipt projection moves.
            journal.appendTransition(stored.operationId(),
                    RecoveryDeliveryState.DELIVERED, nowMillis);
        } catch (IOException | RuntimeException journalFailure) {
            // Items moved but no durable DELIVERED evidence exists:
            // flag for review instead of ever replaying.
            try {
                flagForReview(stored.operationId(), nowMillis);
            } catch (IOException | RuntimeException flagFailure) {
                journalFailure.addSuppressed(flagFailure);
                throw journalFailure;
            }
            return DeliveryResult.REVIEW_REQUIRED;
        }
        catchUpReceipt(stored.operationId(), RecoveryDeliveryState.DELIVERED, nowMillis);
        return DeliveryResult.DELIVERED;
    }

    /**
     * Flag REVIEW_REQUIRED durably somewhere: journal first (commit
     * point, receipt catches up), receipt-store fallback if the
     * journal append itself fails (journal catches up in repair).
     * Throws only when neither side could record the flag.
     */
    private void flagForReview(UUID operationId, long nowMillis) throws IOException {
        if (journal == null) {
            store.flagForReview(operationId, nowMillis);
            return;
        }
        RecoveryMailboxReceipt stored = store.find(operationId).orElse(null);
        if (stored != null && stored.state() == RecoveryDeliveryState.REVIEW_REQUIRED
                && journal.lastState(operationId) == RecoveryDeliveryState.REVIEW_REQUIRED) {
            return;
        }
        if (journal.lastState(operationId) == RecoveryDeliveryState.REVIEW_REQUIRED) {
            catchUpReceipt(operationId, RecoveryDeliveryState.REVIEW_REQUIRED, nowMillis);
            return;
        }
        try {
            journal.appendTransition(operationId,
                    RecoveryDeliveryState.REVIEW_REQUIRED, nowMillis);
        } catch (IOException | RuntimeException journalFailure) {
            try {
                RecoveryReceiptStore.TransitionResult flagged =
                        store.flagForReview(operationId, nowMillis);
                if (flagged != RecoveryReceiptStore.TransitionResult.APPLIED) {
                    throw new IllegalStateException(
                            "receipt flag not applied: " + flagged);
                }
            } catch (IOException | RuntimeException receiptFailure) {
                journalFailure.addSuppressed(receiptFailure);
                throw journalFailure;
            }
            return;
        }
        catchUpReceipt(operationId, RecoveryDeliveryState.REVIEW_REQUIRED, nowMillis);
    }

    /**
     * Best-effort receipt projection after a journal commit. An I/O
     * failure here does not undo the committed transition: the
     * journal-ahead divergence is repaired by the next delivery,
     * acknowledgement or {@link #reconcileJournal}, and the hand-off
     * is never repeated because repair runs before it.
     */
    private void catchUpReceipt(UUID operationId, RecoveryDeliveryState to,
                                long nowMillis) {
        try {
            RecoveryReceiptStore.TransitionResult applied =
                    store.applyJournalledTransition(operationId, to, nowMillis);
            if (applied != RecoveryReceiptStore.TransitionResult.APPLIED) {
                throw new IllegalStateException(
                        "journalled transition not applied to receipt: " + applied
                                + " (journal holds the committed state; repair will catch up)");
            }
        } catch (IOException projectionFailure) {
            // Deliberately swallowed: journal is the commit point.
        }
    }

    /**
     * Bring journal and receipt for one operation into agreement when
     * the divergence is provably a crash between the two writes.
     * Caller must have checked the clock; repair steps persist one
     * at a time, so a failure part-way is safe to re-run.
     */
    private RepairOutcome repairOperation(UUID operationId, long nowMillis)
            throws IOException {
        RecoveryDeliveryState journalState = journal.lastState(operationId);
        RecoveryMailboxReceipt receipt = store.find(operationId).orElse(null);
        if (journalState == null) {
            if (receipt == null) {
                return RepairOutcome.AGREE;
            }
            if (receipt.state() == RecoveryDeliveryState.PENDING) {
                // Crash between receipt deposit and journal DEPOSIT:
                // hand-off was gated on the journal, so it provably
                // never started. Backfill before anything moves.
                journal.appendDeposit(operationId, nowMillis);
                return RepairOutcome.REPAIRED;
            }
            // Unjournalled non-PENDING history is unproven: human review.
            return RepairOutcome.UNREPAIRABLE;
        }
        if (receipt == null) {
            // Never invent a receipt (owner/payload unknown) from the journal.
            return RepairOutcome.UNREPAIRABLE;
        }
        if (receipt.state() == journalState) {
            return RepairOutcome.AGREE;
        }
        List<RecoveryDeliveryState> receiptPath = path(receipt.state(), journalState);
        if (receiptPath != null) {
            // Journal ahead (crash after journal commit): catch the
            // receipt projection up, step by legal step.
            for (RecoveryDeliveryState step : receiptPath) {
                RecoveryReceiptStore.TransitionResult applied =
                        store.applyJournalledTransition(operationId, step, nowMillis);
                if (applied != RecoveryReceiptStore.TransitionResult.APPLIED) {
                    throw new IllegalStateException(
                            "repair step not applied: " + applied);
                }
            }
            return RepairOutcome.REPAIRED;
        }
        List<RecoveryDeliveryState> journalPath = path(journalState, receipt.state());
        if (journalPath != null) {
            // Receipt ahead (e.g. review flag fell back to the receipt
            // store when the journal append failed): journal catches up.
            for (RecoveryDeliveryState step : journalPath) {
                journal.appendTransition(operationId, step, nowMillis);
            }
            return RepairOutcome.REPAIRED;
        }
        return RepairOutcome.UNREPAIRABLE;
    }

    /** Legal-transition path from one state to another, or null if none. */
    private static List<RecoveryDeliveryState> path(RecoveryDeliveryState from,
                                                    RecoveryDeliveryState to) {
        if (from == RecoveryDeliveryState.PENDING
                && to == RecoveryDeliveryState.DELIVERED) {
            return List.of(RecoveryDeliveryState.DELIVERED);
        }
        if (from == RecoveryDeliveryState.PENDING
                && to == RecoveryDeliveryState.ACKNOWLEDGED) {
            return List.of(RecoveryDeliveryState.DELIVERED,
                    RecoveryDeliveryState.ACKNOWLEDGED);
        }
        if (RecoveryDeliveryRules.mayTransition(from, to)) {
            return List.of(to);
        }
        return null;
    }

    private void requireMonotonicClock(long nowMillis) {
        if (journal != null && nowMillis < journal.lastAtMillis()) {
            throw new IllegalArgumentException(
                    "coordinator clock moved backwards relative to journal");
        }
    }
}
