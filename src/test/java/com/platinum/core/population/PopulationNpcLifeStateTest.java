package com.platinum.core.population;

import org.junit.jupiter.api.Test;

import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

class PopulationNpcLifeStateTest {
    @Test
    void defeatCreatesDeadlineAndOnlyBecomesDueAfterDelay() {
        UUID npc = UUID.randomUUID();
        long now = 1_800_000_000_000L;
        PopulationNpcLifeState state = PopulationNpcLifeState.defeated(npc, now, 60_000L,
                "minecraft:overworld", 1, 64, 2, "Killed by Zombie");

        assertEquals(PopulationNpcLifeState.Status.RESPAWN_PENDING, state.status());
        assertFalse(state.respawnDue(now + 59_999L));
        assertTrue(state.respawnDue(now + 60_000L));
    }

    @Test
    void reviewStateRetainsOriginalDeadlineAndCannotAutoRespawn() {
        UUID npc = UUID.randomUUID();
        long now = 1_800_000_000_000L;
        PopulationNpcLifeState pending = PopulationNpcLifeState.defeated(npc, now, 1_000L,
                "minecraft:overworld", 1, 64, 2, "Unknown");
        PopulationNpcLifeState review = pending.requireReview(now + 5_000L);

        assertEquals(pending.respawnAtEpochMillis(), review.respawnAtEpochMillis());
        assertEquals(PopulationNpcLifeState.Status.RECOVERY_REVIEW, review.status());
        assertFalse(review.respawnDue(now + 10_000L));
        assertEquals(PopulationNpcLifeState.Status.ACTIVE,
                review.markActive(now + 6_000L).status());
    }

    @Test
    void rejectsRespawnDelayOverflowAndInvalidCause() {
        assertThrows(ArithmeticException.class, () -> PopulationNpcLifeState.defeated(
                UUID.randomUUID(), Long.MAX_VALUE - 1L, 5L,
                "minecraft:overworld", 0, 64, 0, "Unknown"));
        assertThrows(IllegalArgumentException.class, () -> PopulationNpcLifeState.defeated(
                UUID.randomUUID(), 1_800_000_000_000L, 0L,
                "minecraft:overworld", 0, 64, 0, "bad\ntext"));
    }
}
