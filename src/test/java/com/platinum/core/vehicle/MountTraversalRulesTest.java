package com.platinum.core.vehicle;

import org.junit.jupiter.api.Test;

import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

class MountTraversalRulesTest {
    @Test
    void onlyOwnerCanRideAnEnabledMount() {
        UUID owner = UUID.randomUUID();
        assertTrue(MountTraversalRules.mayRide(owner, owner, true));
        assertFalse(MountTraversalRules.mayRide(owner, UUID.randomUUID(), true));
        assertFalse(MountTraversalRules.mayRide(owner, owner, false));
        assertFalse(MountTraversalRules.mayRide(null, owner, true));
    }

    @Test
    void summonRequiresLoadedSafeDestinationAndNoExistingMount() {
        assertTrue(MountTraversalRules.maySummon(true, false, true, true));
        assertFalse(MountTraversalRules.maySummon(false, false, true, true));
        assertFalse(MountTraversalRules.maySummon(true, true, true, true));
        assertFalse(MountTraversalRules.maySummon(true, false, false, true));
        assertFalse(MountTraversalRules.maySummon(true, false, true, false));
    }

    @Test
    void speedIsFiniteAndBounded() {
        assertEquals(1.0D, MountTraversalRules.clampSpeedMultiplier(Double.NaN));
        assertEquals(1.0D, MountTraversalRules.clampSpeedMultiplier(Double.POSITIVE_INFINITY));
        assertEquals(0.5D, MountTraversalRules.clampSpeedMultiplier(0.1D));
        assertEquals(1.2D, MountTraversalRules.clampSpeedMultiplier(1.2D));
        assertEquals(1.5D, MountTraversalRules.clampSpeedMultiplier(9.0D));
    }

    @Test
    void unsafeDismountIsRejected() {
        assertTrue(MountTraversalRules.mayDismount(true, true));
        assertFalse(MountTraversalRules.mayDismount(false, true));
        assertFalse(MountTraversalRules.mayDismount(true, false));
    }
}
