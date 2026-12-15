package com.platinum.core.trade.escrow;

import java.io.IOException;
import java.util.EnumSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;

/**
 * Wires the escrow record store and phase journal store into one
 * journal-first protocol, mirroring the tombstone recovery coordinator.
 *
 * <p>Write order for every transition is fixed: journal the phase first,
 * then persist the record projection. A crash between the two leaves the
 * record lagging the journal by exactly one step, which
 * {@link #reconcileOnStartup} and idempotent retries catch up
 * deterministically. The reverse order could leave a record claiming a
 * hand-off the journal never authorised, so it is never used.
 *
 * <p>Adapter contract (Paper wiring lives in the full tree): items may
 * leave an inventory only after {@link #openEscrow} returns and
 * {@link #mayRemoveFromInventory} is true; delivery/return hand-offs may
 * happen only after {@link #beginCommit}/{@link #beginReturn} returns, and
 * each confirmed hand-off is reported immediately via
 * {@link #recordDelivery}/{@link #recordReturn}. A crash after a hand-off
 * but before its report is ambiguous by construction and routes to
 * REVIEW_REQUIRED on startup: never replayed, never blindly returned,
 * because either could duplicate items.
 *
 * <p>Pure Java over the two file stores; no Bukkit/Paper types and no 5 Sleeves coupling. Trading stays disabled for public use until this
 * coordinator plus the GUI wiring pass acceptance in the full tree.
 * All public methods are synchronized; callers must still keep file I/O
 * off the server tick thread.
 */
public final class TradeEscrowCoordinator {

    /** Startup outcome: per-trade recovery action plus store divergences. */
    public record StartupReport(
            Map<UUID, TradeEscrowRules.RecoveryAction> actions,
            List<TradeEscrowJournalStore.Divergence> divergences) {
    }

    private final TradeEscrowStore recordStore;
    private final TradeEscrowJournalStore journalStore;

    public TradeEscrowCoordinator(TradeEscrowStore recordStore,
                                  TradeEscrowJournalStore journalStore) {
        this.recordStore = Objects.requireNonNull(recordStore, "recordStore");
        this.journalStore = Objects.requireNonNull(journalStore, "journalStore");
    }

    /**
     * Persist a newly opened escrow and journal ESCROW_PERSISTED before
     * any item moves. Retrying with the identical record completes a
     * crash-interrupted journal write; a different record under the same
     * trade id is a conflict and writes nothing further.
     */
    public synchronized TradeEscrowRecord openEscrow(
            TradeEscrowRecord presented, long nowMillis) throws IOException {
        Objects.requireNonNull(presented, "presented");
        if (presented.state() != TradeEscrowState.OPEN
                || presented.offerVersion() != 1L) {
            throw new IllegalArgumentException(
                    "only a fresh OPEN version-1 escrow can be opened");
        }
        TradeEscrowStore.WriteResult result = recordStore.insert(presented);
        if (result == TradeEscrowStore.WriteResult.CONFLICT_REJECT) {
            throw new IllegalStateException(
                    "conflicting escrow already stored for " + presented.tradeId());
        }
        ensureJournalled(presented.tradeId(),
                TradeEscrowJournal.Phase.ESCROW_PERSISTED, null, 1L, nowMillis);
        return load(presented.tradeId());
    }

    /**
     * The single gate the trade GUI checks before removing items: the
     * escrow record is persisted OPEN and its deposit is journalled.
     */
    public synchronized boolean mayRemoveFromInventory(UUID tradeId) {
        Objects.requireNonNull(tradeId, "tradeId");
        TradeEscrowRecord record = recordStore.find(tradeId).orElse(null);
        return TradeEscrowRules.mayRemoveFromInventory(record,
                journalled(tradeId, TradeEscrowJournal.Phase.ESCROW_PERSISTED,
                        null, 1L));
    }

    /** Offer change: journal OFFER_CHANGED, then persist the new version. */
    public synchronized TradeEscrowRecord offerChanged(
            UUID tradeId, TradeEscrowRules.Side side,
            String newHash, int newStacks, long nowMillis) throws IOException {
        TradeEscrowRecord next = TradeEscrowRules.offerChanged(
                load(tradeId), side, newHash, newStacks, nowMillis);
        ensureJournalled(tradeId, TradeEscrowJournal.Phase.OFFER_CHANGED,
                null, next.offerVersion(), nowMillis);
        persistUpdate(next);
        return next;
    }

    /**
     * Confirm the exact current offer version. Re-confirming a version
     * already confirmed and journalled is an idempotent no-op.
     */
    public synchronized TradeEscrowRecord confirm(
            UUID tradeId, TradeEscrowRules.Side side,
            long version, long nowMillis) throws IOException {
        TradeEscrowRecord current = load(tradeId);
        long confirmed = side == TradeEscrowRules.Side.A
                ? current.confirmedVersionA() : current.confirmedVersionB();
        if (current.state() == TradeEscrowState.OPEN && confirmed == version
                && version == current.offerVersion()) {
            ensureJournalled(tradeId, TradeEscrowJournal.Phase.CONFIRMED,
                    side, version, nowMillis);
            return current;
        }
        TradeEscrowRecord next = TradeEscrowRules.confirm(
                current, side, version, nowMillis);
        ensureJournalled(tradeId, TradeEscrowJournal.Phase.CONFIRMED,
                side, version, nowMillis);
        persistUpdate(next);
        return next;
    }

    /**
     * Journal COMMIT_INTENT, then persist COMMITTING. Hand-offs may
     * begin only after this returns. Retrying while COMMITTING with the
     * intent journalled returns the stored record unchanged.
     */
    public synchronized TradeEscrowRecord beginCommit(
            UUID tradeId, int freeSlotsA, int freeSlotsB,
            long nowMillis) throws IOException {
        TradeEscrowRecord current = load(tradeId);
        if (current.state() == TradeEscrowState.COMMITTING) {
            if (!journalled(tradeId, TradeEscrowJournal.Phase.COMMIT_INTENT,
                    null, current.offerVersion())) {
                throw new IllegalStateException(
                        "COMMITTING without journalled commit intent: " + tradeId);
            }
            return current;
        }
        TradeEscrowRecord next = TradeEscrowRules.beginCommit(
                current, freeSlotsA, freeSlotsB, nowMillis);
        ensureJournalled(tradeId, TradeEscrowJournal.Phase.COMMIT_INTENT,
                null, next.offerVersion(), nowMillis);
        persistUpdate(next);
        return next;
    }

    /**
     * Record one confirmed delivery hand-off. The second delivery
     * completes the commit. Reporting the same side twice is idempotent.
     */
    public synchronized TradeEscrowRecord recordDelivery(
            UUID tradeId, TradeEscrowRules.Side side,
            long nowMillis) throws IOException {
        TradeEscrowRecord current = load(tradeId);
        boolean already = side == TradeEscrowRules.Side.A
                ? current.deliveredToA() : current.deliveredToB();
        if (already) {
            ensureJournalled(tradeId, TradeEscrowJournal.Phase.DELIVERED,
                    side, current.offerVersion(), nowMillis);
            return current;
        }
        TradeEscrowRecord next = TradeEscrowRules.recordDelivery(
                current, side, nowMillis);
        ensureJournalled(tradeId, TradeEscrowJournal.Phase.DELIVERED,
                side, next.offerVersion(), nowMillis);
        persistUpdate(next);
        return next;
    }

    /**
     * Journal RETURN_INTENT, then persist RETURNING (cancel, close,
     * disconnect, shutdown, or startup return of an OPEN escrow).
     * Retrying while RETURNING with the intent journalled is a no-op.
     */
    public synchronized TradeEscrowRecord beginReturn(
            UUID tradeId, long nowMillis) throws IOException {
        TradeEscrowRecord current = load(tradeId);
        if (current.state() == TradeEscrowState.RETURNING) {
            if (!journalled(tradeId, TradeEscrowJournal.Phase.RETURN_INTENT,
                    null, current.offerVersion())) {
                throw new IllegalStateException(
                        "RETURNING without journalled return intent: " + tradeId);
            }
            return current;
        }
        TradeEscrowRecord next = TradeEscrowRules.beginReturn(current, nowMillis);
        ensureJournalled(tradeId, TradeEscrowJournal.Phase.RETURN_INTENT,
                null, next.offerVersion(), nowMillis);
        persistUpdate(next);
        return next;
    }

    /** Record one confirmed return hand-off; the second completes it. */
    public synchronized TradeEscrowRecord recordReturn(
            UUID tradeId, TradeEscrowRules.Side side,
            long nowMillis) throws IOException {
        TradeEscrowRecord current = load(tradeId);
        boolean already = side == TradeEscrowRules.Side.A
                ? current.returnedToA() : current.returnedToB();
        if (already) {
            ensureJournalled(tradeId, TradeEscrowJournal.Phase.RETURNED,
                    side, current.offerVersion(), nowMillis);
            return current;
        }
        TradeEscrowRecord next = TradeEscrowRules.recordReturn(
                current, side, nowMillis);
        ensureJournalled(tradeId, TradeEscrowJournal.Phase.RETURNED,
                side, next.offerVersion(), nowMillis);
        persistUpdate(next);
        return next;
    }

    /**
     * Flag a non-terminal escrow for human review, journal first where
     * the journal can still accept the phase. Terminal records are
     * returned untouched. A record whose history is unjournalled or
     * whose journal is already complete is flagged record-only, since
     * the journal rightly rejects a review phase there; the divergence
     * stays visible in {@link #reconcileOnStartup} reports.
     */
    public synchronized TradeEscrowRecord flagForReview(
            UUID tradeId, long nowMillis) throws IOException {
        TradeEscrowRecord current = load(tradeId);
        if (current.isTerminal()) {
            return current;
        }
        if (nowMillis < journalStore.lastAtMillis()) {
            throw new IllegalArgumentException(
                    "review time before last journal entry");
        }
        try {
            ensureJournalled(tradeId, TradeEscrowJournal.Phase.REVIEW_FLAGGED,
                    null, current.offerVersion(), nowMillis);
        } catch (IllegalArgumentException | IllegalStateException rejected) {
            // Record-only flag; see class contract above.
        }
        TradeEscrowRecord next = TradeEscrowRules.flagForReview(current, nowMillis);
        persistUpdate(next);
        return next;
    }

    /**
     * Startup reconciliation across both stores. Deterministic catch-ups
     * are applied (record lagging the journal by the one crash-interrupted
     * write: intent, second hand-off, or review flag); everything
     * ambiguous is persisted as REVIEW_REQUIRED so a later restart cannot
     * replay it; OPEN escrows are reported for return to owners and are
     * never auto-committed. Journalled trades with no record are reported
     * for review and never delivered from the journal alone.
     */
    public synchronized StartupReport reconcileOnStartup(long nowMillis)
            throws IOException {
        if (nowMillis < journalStore.lastAtMillis()) {
            throw new IllegalArgumentException(
                    "reconcile time before last journal entry");
        }
        List<TradeEscrowJournalStore.Divergence> divergences =
                journalStore.reconcileWith(recordStore);
        Map<UUID, TradeEscrowRules.RecoveryAction> actions = new LinkedHashMap<>();
        for (TradeEscrowRecord stored : recordStore.records()) {
            actions.put(stored.tradeId(), reconcileOne(stored, nowMillis));
        }
        for (TradeEscrowJournalStore.Divergence divergence : divergences) {
            if (divergence.kind()
                    == TradeEscrowJournalStore.DivergenceKind.MISSING_RECORD) {
                actions.put(divergence.tradeId(),
                        TradeEscrowRules.RecoveryAction.REVIEW_REQUIRED);
            }
        }
        return new StartupReport(Map.copyOf(actions), divergences);
    }

    private TradeEscrowRules.RecoveryAction reconcileOne(
            TradeEscrowRecord stored, long nowMillis) throws IOException {
        UUID tradeId = stored.tradeId();
        if (!journalled(tradeId, TradeEscrowJournal.Phase.ESCROW_PERSISTED,
                null, 1L)) {
            // Unproven history: never trust it for a hand-off.
            if (!stored.isTerminal()) {
                flagForReview(tradeId, nowMillis);
            }
            return TradeEscrowRules.RecoveryAction.REVIEW_REQUIRED;
        }
        TradeEscrowRecord current = stored;
        if (journalled(tradeId, TradeEscrowJournal.Phase.REVIEW_FLAGGED,
                null, current.offerVersion()) && !current.isTerminal()) {
            current = flagForReview(tradeId, nowMillis);
            return TradeEscrowRules.RecoveryAction.REVIEW_REQUIRED;
        }
        // Catch up a record lagging the journal's second hand-off.
        if (current.state() == TradeEscrowState.COMMITTING
                && sides(tradeId, TradeEscrowJournal.Phase.DELIVERED).size() == 2) {
            current = catchUpDeliveries(current, nowMillis);
        } else if (current.state() == TradeEscrowState.RETURNING
                && sides(tradeId, TradeEscrowJournal.Phase.RETURNED).size() == 2) {
            current = catchUpReturns(current, nowMillis);
        } else if (current.state() == TradeEscrowState.OPEN
                && (journalled(tradeId, TradeEscrowJournal.Phase.COMMIT_INTENT,
                        null, current.offerVersion())
                    || journalled(tradeId, TradeEscrowJournal.Phase.RETURN_INTENT,
                        null, current.offerVersion()))) {
            // Intent journalled, record projection interrupted. The
            // journal forbids switching outcome after an intent, and a
            // hand-off may or may not have followed, so this is review,
            // never a silent return or commit.
            flagForReview(tradeId, nowMillis);
            return TradeEscrowRules.RecoveryAction.REVIEW_REQUIRED;
        }
        TradeEscrowRules.RecoveryAction action = TradeEscrowRules.reconcile(current);
        if (action == TradeEscrowRules.RecoveryAction.REVIEW_REQUIRED
                && !current.isTerminal()) {
            flagForReview(tradeId, nowMillis);
        }
        return action;
    }

    private TradeEscrowRecord catchUpDeliveries(
            TradeEscrowRecord current, long nowMillis) throws IOException {
        TradeEscrowRecord next = current;
        if (!next.deliveredToA()) {
            next = TradeEscrowRules.recordDelivery(
                    next, TradeEscrowRules.Side.A, nowMillis);
            persistUpdate(next);
        }
        if (!next.deliveredToB()) {
            next = TradeEscrowRules.recordDelivery(
                    next, TradeEscrowRules.Side.B, nowMillis);
            persistUpdate(next);
        }
        return next;
    }

    private TradeEscrowRecord catchUpReturns(
            TradeEscrowRecord current, long nowMillis) throws IOException {
        TradeEscrowRecord next = current;
        if (!next.returnedToA()) {
            next = TradeEscrowRules.recordReturn(
                    next, TradeEscrowRules.Side.A, nowMillis);
            persistUpdate(next);
        }
        if (!next.returnedToB()) {
            next = TradeEscrowRules.recordReturn(
                    next, TradeEscrowRules.Side.B, nowMillis);
            persistUpdate(next);
        }
        return next;
    }

    private TradeEscrowRecord load(UUID tradeId) {
        Objects.requireNonNull(tradeId, "tradeId");
        return recordStore.find(tradeId).orElseThrow(() ->
                new IllegalStateException("unknown trade escrow: " + tradeId));
    }

    private void persistUpdate(TradeEscrowRecord next) throws IOException {
        TradeEscrowStore.WriteResult result = recordStore.update(next);
        if (result != TradeEscrowStore.WriteResult.APPLIED
                && result != TradeEscrowStore.WriteResult.IDEMPOTENT_RETRY) {
            throw new IllegalStateException(
                    "escrow record update rejected (" + result + ") for "
                            + next.tradeId() + "; journal is ahead, review required");
        }
    }

    private void ensureJournalled(UUID tradeId, TradeEscrowJournal.Phase phase,
                                  TradeEscrowRules.Side side, long offerVersion,
                                  long nowMillis) throws IOException {
        if (!journalled(tradeId, phase, side, offerVersion)) {
            journalStore.append(tradeId, phase, side, offerVersion, nowMillis);
        }
    }

    private boolean journalled(UUID tradeId, TradeEscrowJournal.Phase phase,
                               TradeEscrowRules.Side side, long offerVersion) {
        for (TradeEscrowJournal.Entry entry : journalStore.entries()) {
            if (entry.tradeId().equals(tradeId) && entry.phase() == phase
                    && entry.side() == side
                    && entry.offerVersion() == offerVersion) {
                return true;
            }
        }
        return false;
    }

    private EnumSet<TradeEscrowRules.Side> sides(
            UUID tradeId, TradeEscrowJournal.Phase phase) {
        EnumSet<TradeEscrowRules.Side> sides =
                EnumSet.noneOf(TradeEscrowRules.Side.class);
        for (TradeEscrowJournal.Entry entry : journalStore.entries()) {
            if (entry.tradeId().equals(tradeId) && entry.phase() == phase
                    && entry.side() != null) {
                sides.add(entry.side());
            }
        }
        return sides;
    }
}
