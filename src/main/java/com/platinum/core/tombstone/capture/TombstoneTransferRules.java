package com.platinum.core.tombstone.capture;

import com.platinum.core.death.TombstoneAccessRules;
import com.platinum.core.tombstone.recovery.RecoveryDeliveryRules;
import com.platinum.core.tombstone.recovery.RecoveryDeliveryState;
import com.platinum.core.tombstone.recovery.RecoveryMailboxReceipt;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

/**
 * Journalled retrieval-transfer planning: bridges the ten-minute owner
 * protection window ({@link TombstoneAccessRules}) and the recovery mailbox
 * ({@link RecoveryMailboxReceipt}) so the Paper inventory adapter has one
 * ordered, crash-safe sequence to execute.
 *
 * <p>Order is the safety property: verify access, simulate capacity, persist
 * the PENDING receipt, journal the deposit, hand items off, record
 * DELIVERED, update the tombstone remainder, then acknowledgement. The
 * tombstone may be marked retrieved only after a confirmed delivery of the
 * full contents; a partial retrieval leaves the remainder in the tombstone.
 * Public access after the protection window creates a receipt owned by the
 * retrieving actor, never a transfer of the original owner's receipt.
 *
 * <p>Pure planning only, no inventory mutation. Standalone model,
 * no 5 Sleeves coupling.
 */
public final class TombstoneTransferRules {

    public enum Decision {
        READY_FULL,
        READY_PARTIAL,
        DENIED_PROTECTION_WINDOW,
        DENIED_NO_CAPACITY,
        DENIED_ALREADY_CLAIMED,
        REVIEW_REQUIRED
    }

    public enum Step {
        VERIFY_ACCESS,
        SIMULATE_CAPACITY,
        PERSIST_PENDING_RECEIPT,
        JOURNAL_DEPOSIT,
        HAND_OFF_ITEMS,
        RECORD_DELIVERED,
        UPDATE_TOMBSTONE_REMAINDER,
        ACTOR_ACKNOWLEDGEMENT
    }

    /**
     * Immutable transfer plan. {@code receipt} is the PENDING mailbox receipt
     * to persist before any hand-off; it is null for every denied/review
     * decision, so a denied plan cannot be executed by mistake.
     */
    public record Plan(Decision decision, int stacksToTransfer, int stacksRemaining,
                       List<Step> steps, RecoveryMailboxReceipt receipt) {
        public Plan {
            if (decision == null || steps == null) {
                throw new IllegalArgumentException("plan fields must be present");
            }
            if (stacksToTransfer < 0 || stacksRemaining < 0) {
                throw new IllegalArgumentException("stack counts must be >= 0");
            }
            steps = List.copyOf(steps);
            boolean ready = decision == Decision.READY_FULL
                    || decision == Decision.READY_PARTIAL;
            if (ready != (receipt != null)) {
                throw new IllegalArgumentException(
                        "exactly the ready decisions carry a receipt");
            }
            if (ready && stacksToTransfer == 0) {
                throw new IllegalArgumentException("a ready transfer moves at least one stack");
            }
            if (decision == Decision.READY_FULL && stacksRemaining != 0) {
                throw new IllegalArgumentException("full transfer leaves no remainder");
            }
            if (decision == Decision.READY_PARTIAL && stacksRemaining == 0) {
                throw new IllegalArgumentException("partial transfer leaves a remainder");
            }
        }
    }

    private TombstoneTransferRules() { }

    /**
     * Plan one retrieval.
     *
     * @param payloadSha256 fingerprint of the portion being transferred
     *        (for a partial retrieval, the caller fingerprints that portion)
     * @param actorFreeSlots simulated free inventory slots for the actor;
     *        capacity is simulated before anything moves
     */
    public static Plan plan(UUID operationId, UUID tombstoneId, UUID ownerId, UUID actorId,
                            long tombstoneCreatedAtMillis, long nowMillis,
                            int totalStacks, int actorFreeSlots, boolean alreadyClaimed,
                            String payloadSha256, int payloadBytes) {
        if (operationId == null || tombstoneId == null || ownerId == null || actorId == null
                || totalStacks <= 0 || totalStacks > DeathCaptureRequest.MAX_ELIGIBLE_STACKS
                || actorFreeSlots < 0 || nowMillis < 0L) {
            return denied(Decision.REVIEW_REQUIRED, Math.max(0, totalStacks));
        }
        if (alreadyClaimed) {
            return denied(Decision.DENIED_ALREADY_CLAIMED, totalStacks);
        }
        if (!TombstoneAccessRules.mayAccess(ownerId, actorId,
                tombstoneCreatedAtMillis, nowMillis)) {
            return denied(Decision.DENIED_PROTECTION_WINDOW, totalStacks);
        }
        if (actorFreeSlots == 0) {
            return denied(Decision.DENIED_NO_CAPACITY, totalStacks);
        }
        int transfer = Math.min(totalStacks, actorFreeSlots);
        int remaining = totalStacks - transfer;
        RecoveryMailboxReceipt receipt;
        try {
            receipt = RecoveryMailboxReceipt.pending(operationId, tombstoneId, actorId,
                    payloadSha256, payloadBytes, nowMillis);
        } catch (IllegalArgumentException invalid) {
            return denied(Decision.REVIEW_REQUIRED, totalStacks);
        }
        Decision decision = remaining == 0 ? Decision.READY_FULL : Decision.READY_PARTIAL;
        return new Plan(decision, transfer, remaining,
                List.of(Step.VERIFY_ACCESS, Step.SIMULATE_CAPACITY,
                        Step.PERSIST_PENDING_RECEIPT, Step.JOURNAL_DEPOSIT,
                        Step.HAND_OFF_ITEMS, Step.RECORD_DELIVERED,
                        Step.UPDATE_TOMBSTONE_REMAINDER, Step.ACTOR_ACKNOWLEDGEMENT),
                receipt);
    }

    private static Plan denied(Decision decision, int remaining) {
        return new Plan(decision, 0, remaining, List.of(), null);
    }

    /**
     * The tombstone claimed marker may be persisted only after the full
     * contents were confirmed delivered (or acknowledged). Marking earlier
     * could strand the only copy; marking a partial remainder claimed would
     * destroy the rest.
     */
    public static boolean mayMarkTombstoneRetrieved(RecoveryDeliveryState state,
                                                    int stacksRemaining) {
        return stacksRemaining == 0
                && (state == RecoveryDeliveryState.DELIVERED
                        || state == RecoveryDeliveryState.ACKNOWLEDGED);
    }

    /** Interrupted transfers reconcile exactly like mailbox deliveries. */
    public static RecoveryDeliveryRules.RecoveryAction reconcileInterrupted(
            RecoveryMailboxReceipt receipt, boolean handOffMayHaveHappened) {
        return RecoveryDeliveryRules.reconcile(receipt, handOffMayHaveHappened);
    }

    /** Hand-off only after access, capacity, persisted receipt and journal. */
    public static boolean isStepOrderValid(List<Step> steps) {
        if (steps == null) {
            return false;
        }
        Set<Step> seen = new HashSet<>();
        for (Step step : steps) {
            if (step == null || !seen.add(step)) {
                return false;
            }
        }
        int handOff = steps.indexOf(Step.HAND_OFF_ITEMS);
        if (handOff >= 0) {
            for (Step before : List.of(Step.VERIFY_ACCESS, Step.SIMULATE_CAPACITY,
                    Step.PERSIST_PENDING_RECEIPT, Step.JOURNAL_DEPOSIT)) {
                if (!seen.contains(before) || steps.indexOf(before) > handOff) {
                    return false;
                }
            }
        }
        int delivered = steps.indexOf(Step.RECORD_DELIVERED);
        if (delivered >= 0 && (handOff < 0 || delivered < handOff)) {
            return false;
        }
        int remainder = steps.indexOf(Step.UPDATE_TOMBSTONE_REMAINDER);
        if (remainder >= 0 && (delivered < 0 || remainder < delivered)) {
            return false;
        }
        int ack = steps.indexOf(Step.ACTOR_ACKNOWLEDGEMENT);
        return ack < 0 || ack == steps.size() - 1;
    }
}
