package com.platinum.core.survival;

import org.junit.jupiter.api.Test;

import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

class EventDirectorServiceTest {
    private static final long MINUTE = 60_000L;

    private EventDirectorService.Plan plan(UUID id, UUID world, int minX, int maxX) {
        return new EventDirectorService.Plan(id, EventDirectorService.Kind.ZOMBIE_HORDE,
                new EventDirectorService.Region(world, minX, 0, 0, maxX, 15, 15),
                2, 10L * MINUTE, 1L * MINUTE, 5L * MINUTE, 1L * MINUTE);
    }

    @Test
    void scheduleRejectsOverlappingRegionsButAllowsSeparateWorlds() {
        EventDirectorService director = new EventDirectorService();
        UUID world = UUID.randomUUID();
        director.schedule(plan(UUID.randomUUID(), world, 0, 15));
        assertThrows(IllegalStateException.class,
                () -> director.schedule(plan(UUID.randomUUID(), world, 10, 20)));
        assertDoesNotThrow(() -> director.schedule(plan(UUID.randomUUID(), UUID.randomUUID(), 0, 15)));
    }

    @Test
    void previewDoesNotReserveRegion() {
        EventDirectorService director = new EventDirectorService();
        UUID world = UUID.randomUUID();
        director.preview(plan(UUID.randomUUID(), world, 0, 15));
        assertDoesNotThrow(() -> director.schedule(plan(UUID.randomUUID(), world, 0, 15)));
    }

    @Test
    void previewRejectsAnOverlappingReservationWithoutChangingState() {
        EventDirectorService director = new EventDirectorService();
        UUID world = UUID.randomUUID();
        director.schedule(plan(UUID.randomUUID(), world, 0, 15));
        assertThrows(IllegalStateException.class,
                () -> director.preview(plan(UUID.randomUUID(), world, 10, 20)));
        assertEquals(1, director.snapshots().size());
    }

    @Test
    void scheduledEventAdvancesThroughWarningActiveResolutionAndCompletion() {
        EventDirectorService director = new EventDirectorService();
        UUID id = UUID.randomUUID();
        director.schedule(plan(id, UUID.randomUUID(), 0, 15));
        assertEquals(1, director.tick(10L * MINUTE).size());
        assertEquals(EventDirectorService.Status.WARNING, director.get(id).status());
        director.tick(11L * MINUTE);
        assertEquals(EventDirectorService.Status.ACTIVE, director.get(id).status());
        director.tick(16L * MINUTE);
        assertEquals(EventDirectorService.Status.RESOLUTION, director.get(id).status());
        director.tick(17L * MINUTE);
        assertEquals(EventDirectorService.Status.COMPLETED, director.get(id).status());
    }

    @Test
    void pauseAndResumeExcludePausedTimeFromEventTimeline() {
        EventDirectorService director = new EventDirectorService();
        UUID id = UUID.randomUUID();
        director.schedule(plan(id, UUID.randomUUID(), 0, 15));
        director.startNow(id, 10L * MINUTE);
        assertTrue(director.pause(id, 12L * MINUTE));
        assertEquals(EventDirectorService.Status.PAUSED, director.get(id).status());
        assertTrue(director.resume(id, 20L * MINUTE));
        assertEquals(EventDirectorService.Status.ACTIVE, director.get(id).status());
        director.tick(23L * MINUTE);
        assertEquals(EventDirectorService.Status.ACTIVE, director.get(id).status());
        director.tick(24L * MINUTE);
        assertEquals(EventDirectorService.Status.RESOLUTION, director.get(id).status());
    }

    @Test
    void contributionHasPerActionCooldownAndRewardsAreIdempotent() {
        EventDirectorService director = new EventDirectorService();
        UUID id = UUID.randomUUID();
        UUID player = UUID.randomUUID();
        director.schedule(plan(id, UUID.randomUUID(), 0, 15));
        director.startNow(id, 10L * MINUTE);
        director.tick(11L * MINUTE);
        assertTrue(director.recordContribution(id, player, "defend.wave.1", 10.0D, 11L * MINUTE));
        assertFalse(director.recordContribution(id, player, "defend.wave.1", 10.0D, 11L * MINUTE + 500L));
        assertTrue(director.recordContribution(id, player, "defend.wave.1", 10.0D, 11L * MINUTE + 2_500L));
        assertTrue(director.recordContribution(id, player, "defend.wave.2", 5.0D,
                11L * MINUTE + 3_000L, 60_000L));
        assertFalse(director.recordContribution(id, player, "defend.wave.2", 5.0D,
                11L * MINUTE + 30_000L, 60_000L));
        assertTrue(director.recordContribution(id, player, "defend.wave.2", 5.0D,
                11L * MINUTE + 63_000L, 60_000L));
        director.tick(16L * MINUTE);
        assertFalse(director.canClaimReward(id, UUID.randomUUID(), 0.0D));
        assertTrue(director.canClaimReward(id, player, 15.0D));
        assertTrue(director.claimReward(id, player, 15.0D));
        assertFalse(director.canClaimReward(id, player, 15.0D));
        assertFalse(director.claimReward(id, player, 15.0D));
    }

    @Test
    void retainsCompletedEventsWhileRewardsRemainUnclaimed() {
        EventDirectorService director = new EventDirectorService();
        long now = System.currentTimeMillis();
        UUID eventId = UUID.randomUUID();
        UUID playerId = UUID.randomUUID();
        var plan = new EventDirectorService.Plan(eventId, EventDirectorService.Kind.ZOMBIE_HORDE,
                new EventDirectorService.Region(UUID.randomUUID(), 0, 0, 0, 15, 15, 15),
                1, now, 0L, MINUTE, 0L);
        director.schedule(plan);
        assertTrue(director.startNow(eventId, now));
        assertTrue(director.recordContribution(eventId, playerId, "horde.kill.1", 1.0D, now + 1_000L));
        director.tick(now + MINUTE);
        for (int i = 0; i < 31; i++) {
            director.schedule(plan(UUID.randomUUID(), UUID.randomUUID(), i * 20, i * 20 + 15));
        }
        assertThrows(IllegalStateException.class,
                () -> director.schedule(plan(UUID.randomUUID(), UUID.randomUUID(), 1_000, 1_015)));
    }

    @Test
    void rejectsUnsafeRegionsAndEventDurations() {
        UUID world = UUID.randomUUID();
        assertThrows(IllegalArgumentException.class,
                () -> new EventDirectorService.Region(world, 0, 0, 0, 512, 127, 512));
        assertThrows(IllegalArgumentException.class,
                () -> new EventDirectorService.Plan(UUID.randomUUID(), EventDirectorService.Kind.FLOOD,
                        new EventDirectorService.Region(world, 0, 0, 0, 1, 1, 1),
                        6, 0L, 0L, MINUTE, 0L));
    }
}
