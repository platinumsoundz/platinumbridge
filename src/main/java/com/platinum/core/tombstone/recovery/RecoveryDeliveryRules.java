package com.platinum.core.tombstone.recovery;

import java.util.UUID;

/**
 * Pure transition / idempotency / crash-recovery rules for the tombstone
 * recovery mailbox. No I/O, no Bukkit types, no scheduling: a persistence
 * adapter stores receipts, a delivery adapter performs the actual item
 * hand-off, and both must obey these decisions.
 *
 * <p>Crash-safety contract:
 * <ul>
 *   <li>Persist the PENDING receipt <em>before</em> any item moves.</li>
 *   <li>Only the tombstone owner may receive or acknowledge a delivery.
 *       (Public access after the owner-protection window is governed by
 *       TombstoneAccessRules and creates its own receipt for that actor;
 *       a receipt itself is never transferable.)</li>
 *   <li>DELIVERED is recorded only after the hand-off is confirmed.</li>
 *   <li>On restart, a receipt still PENDING with no hand-off evidence is
 *       safe to retry; one whose hand-off may have happened is ambiguous
 *       and goes to REVIEW_REQUIRED instead of being replayed, because
 *       replay could duplicate items.</li>
 *   <li>ACKNOWLEDGED and REVIEW_REQUIRED are terminal for automation.</li>
 * </ul>
 */
public final class RecoveryDeliveryRules {

    /** Outcome of presenting a receipt for an operation id that may already exist. */
    public enum DepositDecision {
        /** No receipt for this operation id: persist the new PENDING receipt. */
        ACCEPT_NEW,
        /** Same delivery retried: keep the stored receipt, do not re-deliver blindly. */
        IDEMPOTENT_RETRY,
        /** Operation id reused for a different delivery: reject, never overwrite. */
        CONFLICT_REJECT
    }

    /** What startup reconciliation should do with a stored receipt. */
    public enum RecoveryAction {
        /** PENDING and hand-off provably never started: delivery may be retried. */
        RETRY_DELIVERY,
        /** DELIVERED but unacknowledged: re-present acknowledgement only, never re-deliver. */
        AWAIT_ACKNOWLEDGEMENT,
        /** Ambiguous or already flagged: human review, no automatic replay. */
        REVIEW_REQUIRED,
        /** ACKNOWLEDGED: nothing to do. */
        NONE
    }

    private RecoveryDeliveryRules() { }

    public static DepositDecision decideDeposit(RecoveryMailboxReceipt stored,
                                                RecoveryMailboxReceipt presented) {
        if (presented == null) {
            return DepositDecision.CONFLICT_REJECT;
        }
        if (stored == null) {
            return presented.state() == RecoveryDeliveryState.PENDING
                    ? DepositDecision.ACCEPT_NEW
                    : DepositDecision.CONFLICT_REJECT;
        }
        return stored.isSameDeliveryAs(presented)
                ? DepositDecision.IDEMPOTENT_RETRY
                : DepositDecision.CONFLICT_REJECT;
    }

    /**
     * Legal state transitions. Everything not listed is rejected, including
     * skipping DELIVERED (PENDING -&gt; ACKNOWLEDGED) and leaving a terminal
     * state. Staying in the same state is not a transition.
     */
    public static boolean mayTransition(RecoveryDeliveryState from, RecoveryDeliveryState to) {
        if (from == null || to == null || from == to) {
            return false;
        }
        return switch (from) {
            case PENDING -> to == RecoveryDeliveryState.DELIVERED
                    || to == RecoveryDeliveryState.REVIEW_REQUIRED;
            case DELIVERED -> to == RecoveryDeliveryState.ACKNOWLEDGED
                    || to == RecoveryDeliveryState.REVIEW_REQUIRED;
            case ACKNOWLEDGED, REVIEW_REQUIRED -> false;
        };
    }

    /** Only the receipt owner may receive/acknowledge; null actors never may. */
    public static boolean mayActOn(RecoveryMailboxReceipt receipt, UUID actorId) {
        return receipt != null && actorId != null && receipt.ownerId().equals(actorId);
    }

    /**
     * Startup reconciliation for one stored receipt.
     *
     * @param handOffMayHaveHappened true when the delivery adapter cannot
     *        prove the hand-off never started (for example it journalled an
     *        intent, or the previous run died mid-delivery). Ambiguity always
     *        wins over retry.
     */
    public static RecoveryAction reconcile(RecoveryMailboxReceipt receipt,
                                           boolean handOffMayHaveHappened) {
        if (receipt == null) {
            return RecoveryAction.REVIEW_REQUIRED;
        }
        return switch (receipt.state()) {
            case PENDING -> handOffMayHaveHappened
                    ? RecoveryAction.REVIEW_REQUIRED
                    : RecoveryAction.RETRY_DELIVERY;
            case DELIVERED -> RecoveryAction.AWAIT_ACKNOWLEDGEMENT;
            case REVIEW_REQUIRED -> RecoveryAction.REVIEW_REQUIRED;
            case ACKNOWLEDGED -> RecoveryAction.NONE;
        };
    }
}
