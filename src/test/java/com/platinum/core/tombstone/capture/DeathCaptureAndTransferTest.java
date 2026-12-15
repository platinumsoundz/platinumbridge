package com.platinum.core.tombstone.capture;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.platinum.core.tombstone.recovery.RecoveryDeliveryRules;
import com.platinum.core.tombstone.recovery.RecoveryDeliveryState;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;

/**
 * Authored tests for death-capture and journalled-transfer planning. Pure
 * Java; evidence level implemented (unverified) until run on a Java 25 host.
 */
class DeathCaptureAndTransferTest {

    private static final String HASH = "a".repeat(64);
    private static final UUID OP = UUID.fromString("00000000-0000-4000-8000-000000000011");
    private static final UUID TOMB = UUID.fromString("00000000-0000-4000-8000-000000000012");
    private static final UUID OWNER = UUID.fromString("00000000-0000-4000-8000-000000000013");
    private static final UUID STRANGER = UUID.fromString("00000000-0000-4000-8000-000000000014");

    private static DeathCaptureRequest request(DeathCaptureRequest.Cause cause,
                                               boolean confirmed, boolean keepInventory,
                                               int stacks) {
        return new DeathCaptureRequest(OP, TOMB, OWNER, cause, confirmed, keepInventory,
                stacks, HASH, stacks == 0 ? 0 : 256, "minecraft:overworld",
                10, 64, -5, 1_000L);
    }

    @Test
    void failedSaveLeavesVanillaDropsIntact() {
        DeathCaptureRules.Plan plan = DeathCaptureRules.decide(
                request(DeathCaptureRequest.Cause.ORDINARY_DEATH, false, false, 12),
                false, true);
        assertEquals(DeathCaptureRules.Decision.LEAVE_VANILLA_DROPS, plan.decision());
        assertFalse(DeathCaptureRules.maySuppressVanillaDrops(plan, false));
        assertFalse(DeathCaptureRules.maySuppressVanillaDrops(plan, true));
        assertTrue(DeathCaptureRules.isStepOrderValid(plan.steps()));
    }

    @Test
    void persistedCaptureWithAndWithoutMarker() {
        DeathCaptureRequest req =
                request(DeathCaptureRequest.Cause.ORDINARY_DEATH, false, false, 12);
        DeathCaptureRules.Plan marker = DeathCaptureRules.decide(req, true, true);
        assertEquals(DeathCaptureRules.Decision.CAPTURE_WITH_MARKER, marker.decision());
        assertTrue(DeathCaptureRules.maySuppressVanillaDrops(marker, true));
        assertFalse(DeathCaptureRules.maySuppressVanillaDrops(marker, false));
        assertTrue(DeathCaptureRules.isStepOrderValid(marker.steps()));

        DeathCaptureRules.Plan recovery = DeathCaptureRules.decide(req, true, false);
        assertEquals(DeathCaptureRules.Decision.CAPTURE_RECOVERY_ONLY, recovery.decision());
        assertTrue(recovery.steps().contains(DeathCaptureRules.Step.EXPOSE_RECOVERY_ROUTE));
        assertFalse(recovery.steps().contains(DeathCaptureRules.Step.PLACE_PHYSICAL_MARKER));
    }

    @Test
    void emergencyKeepInventoryAndEmptyNeverCapture() {
        assertEquals(DeathCaptureRules.Decision.REJECT_UNCONFIRMED_EMERGENCY,
                DeathCaptureRules.decide(request(
                        DeathCaptureRequest.Cause.EMERGENCY_RESPAWN, false, false, 3),
                        true, true).decision());
        assertEquals(DeathCaptureRules.Decision.CAPTURE_WITH_MARKER,
                DeathCaptureRules.decide(request(
                        DeathCaptureRequest.Cause.EMERGENCY_RESPAWN, true, false, 3),
                        true, true).decision());
        assertEquals(DeathCaptureRules.Decision.NO_CAPTURE_KEEP_INVENTORY,
                DeathCaptureRules.decide(request(
                        DeathCaptureRequest.Cause.ORDINARY_DEATH, false, true, 3),
                        true, true).decision());
        assertEquals(DeathCaptureRules.Decision.NO_CAPTURE_EMPTY,
                DeathCaptureRules.decide(request(
                        DeathCaptureRequest.Cause.ORDINARY_DEATH, false, false, 0),
                        true, true).decision());
        assertEquals(DeathCaptureRules.Decision.REVIEW_REQUIRED,
                DeathCaptureRules.decide(null, true, true).decision());
    }

    @Test
    void stepOrderRejectsSuppressionBeforePersistence() {
        assertFalse(DeathCaptureRules.isStepOrderValid(List.of(
                DeathCaptureRules.Step.SNAPSHOT_ELIGIBLE_ITEMS,
                DeathCaptureRules.Step.SUPPRESS_VANILLA_DROPS,
                DeathCaptureRules.Step.PERSIST_TOMBSTONE_RECORD,
                DeathCaptureRules.Step.JOURNAL_CAPTURE_INTENT)));
        assertFalse(DeathCaptureRules.isStepOrderValid(List.of(
                DeathCaptureRules.Step.SNAPSHOT_ELIGIBLE_ITEMS,
                DeathCaptureRules.Step.SNAPSHOT_ELIGIBLE_ITEMS)));
        assertTrue(DeathCaptureRules.isStepOrderValid(List.of()));
    }

    @Test
    void requestValidationFailsClosed() {
        assertThrows(IllegalArgumentException.class, () -> request(
                DeathCaptureRequest.Cause.ORDINARY_DEATH, true, false, 1));
        assertThrows(IllegalArgumentException.class, () ->
                new DeathCaptureRequest(OP, TOMB, OWNER,
                        DeathCaptureRequest.Cause.ORDINARY_DEATH, false, false,
                        257, HASH, 1, "minecraft:overworld", 0, 0, 0, 0L));
        assertThrows(IllegalArgumentException.class, () ->
                new DeathCaptureRequest(OP, TOMB, OWNER,
                        DeathCaptureRequest.Cause.ORDINARY_DEATH, false, false,
                        1, HASH, 1, "overworld", 0, 0, 0, 0L));
    }

    @Test
    void transferRespectsProtectionWindowCapacityAndClaimed() {
        long created = 1_000L;
        long insideWindow = created + 60_000L;
        long afterWindow = created + 10L * 60L * 1_000L;
        TombstoneTransferRules.Plan strangerEarly = TombstoneTransferRules.plan(
                OP, TOMB, OWNER, STRANGER, created, insideWindow, 10, 36, false, HASH, 128);
        assertEquals(TombstoneTransferRules.Decision.DENIED_PROTECTION_WINDOW,
                strangerEarly.decision());
        assertNull(strangerEarly.receipt());

        TombstoneTransferRules.Plan ownerFull = TombstoneTransferRules.plan(
                OP, TOMB, OWNER, OWNER, created, insideWindow, 10, 36, false, HASH, 128);
        assertEquals(TombstoneTransferRules.Decision.READY_FULL, ownerFull.decision());
        assertEquals(OWNER, ownerFull.receipt().ownerId());
        assertEquals(RecoveryDeliveryState.PENDING, ownerFull.receipt().state());
        assertTrue(TombstoneTransferRules.isStepOrderValid(ownerFull.steps()));

        TombstoneTransferRules.Plan strangerPartial = TombstoneTransferRules.plan(
                OP, TOMB, OWNER, STRANGER, created, afterWindow, 10, 4, false, HASH, 64);
        assertEquals(TombstoneTransferRules.Decision.READY_PARTIAL, strangerPartial.decision());
        assertEquals(4, strangerPartial.stacksToTransfer());
        assertEquals(6, strangerPartial.stacksRemaining());
        // Public access creates the actor's own receipt, never transfers owner's.
        assertEquals(STRANGER, strangerPartial.receipt().ownerId());

        assertEquals(TombstoneTransferRules.Decision.DENIED_NO_CAPACITY,
                TombstoneTransferRules.plan(OP, TOMB, OWNER, OWNER, created, insideWindow,
                        10, 0, false, HASH, 128).decision());
        assertEquals(TombstoneTransferRules.Decision.DENIED_ALREADY_CLAIMED,
                TombstoneTransferRules.plan(OP, TOMB, OWNER, OWNER, created, insideWindow,
                        10, 36, true, HASH, 128).decision());
        assertEquals(TombstoneTransferRules.Decision.REVIEW_REQUIRED,
                TombstoneTransferRules.plan(OP, TOMB, OWNER, OWNER, created, insideWindow,
                        10, 36, false, "bad-hash", 128).decision());
    }

    @Test
    void retrievedMarkingAndInterruptedReconciliation() {
        assertFalse(TombstoneTransferRules.mayMarkTombstoneRetrieved(
                RecoveryDeliveryState.PENDING, 0));
        assertTrue(TombstoneTransferRules.mayMarkTombstoneRetrieved(
                RecoveryDeliveryState.DELIVERED, 0));
        assertFalse(TombstoneTransferRules.mayMarkTombstoneRetrieved(
                RecoveryDeliveryState.DELIVERED, 3));
        TombstoneTransferRules.Plan plan = TombstoneTransferRules.plan(
                OP, TOMB, OWNER, OWNER, 1_000L, 2_000L, 2, 36, false, HASH, 32);
        assertEquals(RecoveryDeliveryRules.RecoveryAction.RETRY_DELIVERY,
                TombstoneTransferRules.reconcileInterrupted(plan.receipt(), false));
        assertEquals(RecoveryDeliveryRules.RecoveryAction.REVIEW_REQUIRED,
                TombstoneTransferRules.reconcileInterrupted(plan.receipt(), true));
        assertFalse(TombstoneTransferRules.isStepOrderValid(List.of(
                TombstoneTransferRules.Step.HAND_OFF_ITEMS,
                TombstoneTransferRules.Step.PERSIST_PENDING_RECEIPT)));
    }
}
