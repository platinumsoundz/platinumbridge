package com.platinum.core.trade.escrow;

import java.util.Objects;

/**
 * Trade-escrow transitions and crash-recovery decisions.
 *
 * <p>Contract (docs/PLAYER_TRADING_SYSTEM.md hardening list):
 * <ul>
 *   <li>Persist the escrow <em>before</em> removing items from inventories;
 *       {@link #mayRemoveFromInventory} is that gate.</li>
 *   <li>Any offer change bumps the offer version and resets both
 *       confirmations; a confirmation only counts for the exact version
 *       confirmed.</li>
 *   <li>Commit begins only when both confirmed the current version and both
 *       incoming offers fit (capacity simulated first).</li>
 *   <li>On restart an OPEN escrow (no commit/return intent journalled) is
 *       returned to its owners and never auto-committed: confirmations may
 *       be stale and players may be offline. A COMMITTING or RETURNING
 *       escrow whose second hand-off is unrecorded is ambiguous, because
 *       that hand-off may have happened before the crash, so it goes to
 *       REVIEW_REQUIRED instead of replaying or blindly returning.</li>
 * </ul>
 *
 * <p>Pure decisions; the Paper adapter moves items and the journal store
 * persists intent before each hand-off. no 5 Sleeves coupling.
 */
public final class TradeEscrowRules {

    public enum Side { A, B }

    /** What startup reconciliation should do with one stored escrow. */
    public enum RecoveryAction {
        /** OPEN: no intent journalled, return each offer to its owner. */
        RETURN_ESCROW_TO_OWNERS,
        /** Both hand-offs recorded but state lagging: catch the state up only. */
        COMPLETE_STATE_PROJECTION,
        /** Ambiguous or already flagged: human review, no automatic replay. */
        REVIEW_REQUIRED,
        /** Terminal and consistent: nothing to do. */
        NONE
    }

    private TradeEscrowRules() { }

    /** Items may leave a player's inventory only into a persisted OPEN escrow. */
    public static boolean mayRemoveFromInventory(TradeEscrowRecord record,
                                                 boolean escrowPersisted) {
        return record != null && escrowPersisted
                && record.state() == TradeEscrowState.OPEN;
    }

    /** Offer change: new version, both confirmations reset. OPEN only. */
    public static TradeEscrowRecord offerChanged(TradeEscrowRecord record, Side side,
                                                 String newHash, int newStacks,
                                                 long nowMillis) {
        requireOpen(record, "offer change");
        Objects.requireNonNull(side, "side");
        if (record.offerVersion() == Long.MAX_VALUE) {
            throw new IllegalStateException("offer version exhausted");
        }
        return record.copy(record.offerVersion() + 1L,
                side == Side.A ? newHash : record.offerAHash(),
                side == Side.A ? newStacks : record.offerAStacks(),
                side == Side.B ? newHash : record.offerBHash(),
                side == Side.B ? newStacks : record.offerBStacks(),
                0L, 0L, TradeEscrowState.OPEN,
                false, false, false, false, nowMillis);
    }

    /**
     * Confirm the exact current offer version. Confirming a stale version
     * (the offer changed under the player) is rejected, never reinterpreted.
     * Re-confirming the same version is idempotent.
     */
    public static TradeEscrowRecord confirm(TradeEscrowRecord record, Side side,
                                            long version, long nowMillis) {
        requireOpen(record, "confirmation");
        Objects.requireNonNull(side, "side");
        if (version != record.offerVersion()) {
            throw new IllegalArgumentException(
                    "confirmation for stale offer version " + version
                            + ", current is " + record.offerVersion());
        }
        return record.copy(record.offerVersion(),
                record.offerAHash(), record.offerAStacks(),
                record.offerBHash(), record.offerBStacks(),
                side == Side.A ? version : record.confirmedVersionA(),
                side == Side.B ? version : record.confirmedVersionB(),
                TradeEscrowState.OPEN, false, false, false, false, nowMillis);
    }

    /**
     * Commit gate: both confirmed the current version and each player's free
     * slots fit the other player's offer. Empty-for-empty trades never
     * commit (nothing to escrow).
     */
    public static boolean mayBeginCommit(TradeEscrowRecord record,
                                         int freeSlotsA, int freeSlotsB) {
        return record != null
                && record.state() == TradeEscrowState.OPEN
                && record.bothConfirmedCurrentVersion()
                && freeSlotsA >= record.offerBStacks()
                && freeSlotsB >= record.offerAStacks()
                && (record.offerAStacks() > 0 || record.offerBStacks() > 0);
    }

    /** Journal COMMIT_INTENT first, then call this, then hand items off. */
    public static TradeEscrowRecord beginCommit(TradeEscrowRecord record,
                                                int freeSlotsA, int freeSlotsB,
                                                long nowMillis) {
        if (!mayBeginCommit(record, freeSlotsA, freeSlotsB)) {
            throw new IllegalStateException("commit gate not satisfied");
        }
        return transition(record, TradeEscrowState.COMMITTING,
                record.deliveredToA(), record.deliveredToB(),
                record.returnedToA(), record.returnedToB(), nowMillis);
    }

    /** Record one confirmed delivery; the second completes the commit. */
    public static TradeEscrowRecord recordDelivery(TradeEscrowRecord record, Side side,
                                                   long nowMillis) {
        Objects.requireNonNull(record, "record");
        Objects.requireNonNull(side, "side");
        if (record.state() != TradeEscrowState.COMMITTING) {
            throw new IllegalStateException("delivery outside COMMITTING: " + record.state());
        }
        boolean toA = record.deliveredToA() || side == Side.A;
        boolean toB = record.deliveredToB() || side == Side.B;
        TradeEscrowState next = toA && toB
                ? TradeEscrowState.COMMITTED : TradeEscrowState.COMMITTING;
        return transition(record, next, toA, toB, false, false, nowMillis);
    }

    /** Cancel/close/disconnect/shutdown: journal RETURN_INTENT, then this. */
    public static TradeEscrowRecord beginReturn(TradeEscrowRecord record, long nowMillis) {
        requireOpen(record, "return");
        return transition(record, TradeEscrowState.RETURNING,
                false, false, record.returnedToA(), record.returnedToB(), nowMillis);
    }

    /** Record one confirmed return; the second completes the return. */
    public static TradeEscrowRecord recordReturn(TradeEscrowRecord record, Side side,
                                                 long nowMillis) {
        Objects.requireNonNull(record, "record");
        Objects.requireNonNull(side, "side");
        if (record.state() != TradeEscrowState.RETURNING) {
            throw new IllegalStateException("return outside RETURNING: " + record.state());
        }
        boolean toA = record.returnedToA() || side == Side.A;
        boolean toB = record.returnedToB() || side == Side.B;
        TradeEscrowState next = toA && toB
                ? TradeEscrowState.RETURNED : TradeEscrowState.RETURNING;
        return transition(record, next, false, false, toA, toB, nowMillis);
    }

    /** System path towards review only; terminal records are untouched. */
    public static TradeEscrowRecord flagForReview(TradeEscrowRecord record, long nowMillis) {
        Objects.requireNonNull(record, "record");
        if (record.isTerminal()) {
            return record;
        }
        return transition(record, TradeEscrowState.REVIEW_REQUIRED,
                record.deliveredToA(), record.deliveredToB(),
                record.returnedToA(), record.returnedToB(), nowMillis);
    }

    /** Startup reconciliation for one stored escrow. Ambiguity always wins. */
    public static RecoveryAction reconcile(TradeEscrowRecord record) {
        if (record == null) {
            return RecoveryAction.REVIEW_REQUIRED;
        }
        return switch (record.state()) {
            case OPEN -> RecoveryAction.RETURN_ESCROW_TO_OWNERS;
            case COMMITTING -> record.deliveredToA() && record.deliveredToB()
                    ? RecoveryAction.COMPLETE_STATE_PROJECTION
                    : RecoveryAction.REVIEW_REQUIRED;
            case RETURNING -> record.returnedToA() && record.returnedToB()
                    ? RecoveryAction.COMPLETE_STATE_PROJECTION
                    : RecoveryAction.REVIEW_REQUIRED;
            case COMMITTED, RETURNED -> RecoveryAction.NONE;
            case REVIEW_REQUIRED -> RecoveryAction.REVIEW_REQUIRED;
        };
    }

    private static void requireOpen(TradeEscrowRecord record, String action) {
        Objects.requireNonNull(record, "record");
        if (record.state() != TradeEscrowState.OPEN) {
            throw new IllegalStateException(action + " outside OPEN: " + record.state());
        }
    }

    private static TradeEscrowRecord transition(TradeEscrowRecord record,
                                                TradeEscrowState state,
                                                boolean deliveredA, boolean deliveredB,
                                                boolean returnedA, boolean returnedB,
                                                long nowMillis) {
        return record.copy(record.offerVersion(),
                record.offerAHash(), record.offerAStacks(),
                record.offerBHash(), record.offerBStacks(),
                record.confirmedVersionA(), record.confirmedVersionB(),
                state, deliveredA, deliveredB, returnedA, returnedB, nowMillis);
    }
}
