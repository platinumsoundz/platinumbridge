package com.platinum.core.tombstone.recovery;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.UUID;
import org.junit.jupiter.api.Test;

/**
 * Authored tests for the tombstone recovery-mailbox model. Pure Java: no
 * Paper/Bukkit runtime needed. Evidence level: implemented (unverified)
 * until run under the Gradle test task on a Java 25 host.
 */
class RecoveryDeliveryRulesTest {

    private static final String HASH = "a".repeat(64);
    private static final UUID OP = UUID.fromString("00000000-0000-4000-8000-000000000001");
    private static final UUID TOMBSTONE = UUID.fromString("00000000-0000-4000-8000-000000000002");
    private static final UUID OWNER = UUID.fromString("00000000-0000-4000-8000-000000000003");
    private static final UUID STRANGER = UUID.fromString("00000000-0000-4000-8000-000000000004");

    private static RecoveryMailboxReceipt pending() {
        return RecoveryMailboxReceipt.pending(OP, TOMBSTONE, OWNER, HASH, 128, 1_000L);
    }

    @Test
    void depositIsIdempotentForSameDeliveryAndRejectsConflictingReuse() {
        assertEquals(RecoveryDeliveryRules.DepositDecision.ACCEPT_NEW,
                RecoveryDeliveryRules.decideDeposit(null, pending()));
        assertEquals(RecoveryDeliveryRules.DepositDecision.IDEMPOTENT_RETRY,
                RecoveryDeliveryRules.decideDeposit(pending(), pending()));
        RecoveryMailboxReceipt differentPayload = RecoveryMailboxReceipt.pending(
                OP, TOMBSTONE, OWNER, "b".repeat(64), 128, 1_000L);
        assertEquals(RecoveryDeliveryRules.DepositDecision.CONFLICT_REJECT,
                RecoveryDeliveryRules.decideDeposit(pending(), differentPayload));
        RecoveryMailboxReceipt differentOwner = RecoveryMailboxReceipt.pending(
                OP, TOMBSTONE, STRANGER, HASH, 128, 1_000L);
        assertEquals(RecoveryDeliveryRules.DepositDecision.CONFLICT_REJECT,
                RecoveryDeliveryRules.decideDeposit(pending(), differentOwner));
        // A brand-new operation may only enter as PENDING.
        RecoveryMailboxReceipt bornDelivered = pending().withState(RecoveryDeliveryState.DELIVERED, 2_000L);
        assertEquals(RecoveryDeliveryRules.DepositDecision.CONFLICT_REJECT,
                RecoveryDeliveryRules.decideDeposit(null, bornDelivered));
    }

    @Test
    void transitionsNeverSkipDeliveryOrLeaveTerminalStates() {
        assertTrue(RecoveryDeliveryRules.mayTransition(
                RecoveryDeliveryState.PENDING, RecoveryDeliveryState.DELIVERED));
        assertTrue(RecoveryDeliveryRules.mayTransition(
                RecoveryDeliveryState.DELIVERED, RecoveryDeliveryState.ACKNOWLEDGED));
        assertTrue(RecoveryDeliveryRules.mayTransition(
                RecoveryDeliveryState.PENDING, RecoveryDeliveryState.REVIEW_REQUIRED));
        assertFalse(RecoveryDeliveryRules.mayTransition(
                RecoveryDeliveryState.PENDING, RecoveryDeliveryState.ACKNOWLEDGED));
        assertFalse(RecoveryDeliveryRules.mayTransition(
                RecoveryDeliveryState.ACKNOWLEDGED, RecoveryDeliveryState.PENDING));
        assertFalse(RecoveryDeliveryRules.mayTransition(
                RecoveryDeliveryState.REVIEW_REQUIRED, RecoveryDeliveryState.DELIVERED));
        assertFalse(RecoveryDeliveryRules.mayTransition(
                RecoveryDeliveryState.PENDING, RecoveryDeliveryState.PENDING));
        assertFalse(RecoveryDeliveryRules.mayTransition(null, RecoveryDeliveryState.DELIVERED));
    }

    @Test
    void onlyOwnerMayActOnReceipt() {
        assertTrue(RecoveryDeliveryRules.mayActOn(pending(), OWNER));
        assertFalse(RecoveryDeliveryRules.mayActOn(pending(), STRANGER));
        assertFalse(RecoveryDeliveryRules.mayActOn(pending(), null));
        assertFalse(RecoveryDeliveryRules.mayActOn(null, OWNER));
    }

    @Test
    void reconciliationRetriesOnlyProvablyUndeliveredPendingReceipts() {
        assertEquals(RecoveryDeliveryRules.RecoveryAction.RETRY_DELIVERY,
                RecoveryDeliveryRules.reconcile(pending(), false));
        // Ambiguous hand-off: never auto-replay (duplication risk).
        assertEquals(RecoveryDeliveryRules.RecoveryAction.REVIEW_REQUIRED,
                RecoveryDeliveryRules.reconcile(pending(), true));
        RecoveryMailboxReceipt delivered = pending().withState(RecoveryDeliveryState.DELIVERED, 2_000L);
        assertEquals(RecoveryDeliveryRules.RecoveryAction.AWAIT_ACKNOWLEDGEMENT,
                RecoveryDeliveryRules.reconcile(delivered, true));
        RecoveryMailboxReceipt acked = delivered.withState(RecoveryDeliveryState.ACKNOWLEDGED, 3_000L);
        assertEquals(RecoveryDeliveryRules.RecoveryAction.NONE,
                RecoveryDeliveryRules.reconcile(acked, true));
        RecoveryMailboxReceipt review = pending().withState(RecoveryDeliveryState.REVIEW_REQUIRED, 2_000L);
        assertEquals(RecoveryDeliveryRules.RecoveryAction.REVIEW_REQUIRED,
                RecoveryDeliveryRules.reconcile(review, false));
        assertEquals(RecoveryDeliveryRules.RecoveryAction.REVIEW_REQUIRED,
                RecoveryDeliveryRules.reconcile(null, false));
    }

    @Test
    void receiptValidationFailsClosed() {
        assertThrows(IllegalArgumentException.class, () ->
                RecoveryMailboxReceipt.pending(OP, TOMBSTONE, OWNER, "not-a-hash", 1, 0L));
        assertThrows(IllegalArgumentException.class, () ->
                RecoveryMailboxReceipt.pending(OP, TOMBSTONE, OWNER, HASH,
                        RecoveryMailboxReceipt.MAX_PAYLOAD_BYTES + 1, 0L));
        assertThrows(IllegalArgumentException.class, () ->
                RecoveryMailboxReceipt.pending(OP, TOMBSTONE, OWNER, HASH, -1, 0L));
        assertThrows(IllegalArgumentException.class, () ->
                pending().withState(RecoveryDeliveryState.DELIVERED, 999L));
        assertThrows(NullPointerException.class, () ->
                RecoveryMailboxReceipt.pending(null, TOMBSTONE, OWNER, HASH, 1, 0L));
    }
}
