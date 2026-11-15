package com.platinum.core.death;

import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

class TombstoneClaimStateTest {
    private static final UUID ACTOR = UUID.fromString("12345678-1234-4234-8234-123456789abc");

    @Test
    void acceptsOnlyCompletePendingClaimIntent() {
        assertTrue(TombstoneClaimState.isValid(true, ACTOR, List.of("item"), 45));
        assertFalse(TombstoneClaimState.isValid(true, null, List.of("item"), 45));
        assertFalse(TombstoneClaimState.isValid(true, ACTOR, List.of(), 45));
        assertFalse(TombstoneClaimState.isValid(true, null, List.of(), 45));
    }

    @Test
    void rejectsOrphanedPendingPayloadWhenNoClaimIsInFlight() {
        assertTrue(TombstoneClaimState.isValid(false, null, List.of(), 45));
        assertFalse(TombstoneClaimState.isValid(false, ACTOR, List.of(), 45));
        assertFalse(TombstoneClaimState.isValid(false, null, List.of("item"), 45));
        assertFalse(TombstoneClaimState.isValid(false, ACTOR, List.of("item"), 45));
    }

    @Test
    void enforcesTheExactMaximumPendingItemCount() {
        assertTrue(TombstoneClaimState.isValid(true, ACTOR, java.util.Collections.nCopies(45, "item"), 45));
        assertFalse(TombstoneClaimState.isValid(true, ACTOR, java.util.Collections.nCopies(46, "item"), 45));
    }

    @Test
    void rejectsNullAndInvalidCapacityInputs() {
        assertFalse(TombstoneClaimState.isValid(true, ACTOR, null, 45));
        assertFalse(TombstoneClaimState.isValid(false, null, List.of(), 0));
        assertFalse(TombstoneClaimState.isValid(true, ACTOR, List.of("item"), -1));
    }
}
