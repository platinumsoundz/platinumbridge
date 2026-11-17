package com.platinum.core.dungeon;

import org.junit.jupiter.api.Test;
import java.util.Set;
import java.util.UUID;
import static org.junit.jupiter.api.Assertions.*;

class DungeonObjectiveTrackerTest {
    @Test void objectivesRequireParticipantContributionAndCompleteInOrder() {
        DungeonObjectiveTracker tracker = new DungeonObjectiveTracker();
        UUID leader = UUID.randomUUID();
        UUID stranger = UUID.randomUUID();
        var created = tracker.create("run-1", Set.of(leader),
                java.util.List.of(new DungeonObjectiveTracker.Definition(
                        "wave-1", DungeonObjectiveTracker.Type.DEFEAT_ENEMIES, 3)), 1_000L);
        assertNotNull(created);
        assertFalse(tracker.contribute("run-1", "wave-1", stranger, 1, 2_000L));
        assertFalse(tracker.complete("run-1", 2_000L));
        assertTrue(tracker.contribute("run-1", "wave-1", leader, 2, 2_000L));
        assertFalse(tracker.recordCheckpoint("run-1", "cp-1", "wave-1", leader, 2_000L));
        assertTrue(tracker.contribute("run-1", "wave-1", leader, 1, 3_000L));
        assertTrue(tracker.recordCheckpoint("run-1", "cp-1", "wave-1", leader, 4_000L));
        assertTrue(tracker.complete("run-1", 5_000L));
        assertEquals(DungeonObjectiveTracker.State.COMPLETE, tracker.snapshot("run-1").state());
        assertEquals("cp-1", tracker.snapshot("run-1").checkpointId());
    }

    @Test void objectiveProgressRejectsInvalidAmountsAndBackwardsTime() {
        DungeonObjectiveTracker tracker = new DungeonObjectiveTracker();
        UUID player = UUID.randomUUID();
        assertNotNull(tracker.create("run-2", Set.of(player),
                java.util.List.of(new DungeonObjectiveTracker.Definition(
                        "collect", DungeonObjectiveTracker.Type.COLLECT_ITEMS, 5)), 10L));
        assertFalse(tracker.contribute("run-2", "collect", player, 0, 11L));
        assertFalse(tracker.contribute("run-2", "collect", player, 1_001, 11L));
        assertTrue(tracker.contribute("run-2", "collect", player, 1, 20L));
        assertFalse(tracker.contribute("run-2", "collect", player, 1, 19L));
    }

    @Test void invalidDefinitionsAndOversizedRunsFailClosed() {
        DungeonObjectiveTracker tracker = new DungeonObjectiveTracker();
        UUID player = UUID.randomUUID();
        assertNull(tracker.create("../bad", Set.of(player),
                java.util.List.of(new DungeonObjectiveTracker.Definition(
                        "kill", DungeonObjectiveTracker.Type.DEFEAT_ENEMIES, 1)), 0L));
        assertNull(tracker.create("bad-target", Set.of(player),
                java.util.List.of(new DungeonObjectiveTracker.Definition(
                        "kill", DungeonObjectiveTracker.Type.DEFEAT_ENEMIES, 0)), 0L));
        assertNull(tracker.create("too-many", Set.of(player),
                java.util.List.of(new DungeonObjectiveTracker.Definition(
                        "kill", DungeonObjectiveTracker.Type.DEFEAT_ENEMIES, 1),
                        new DungeonObjectiveTracker.Definition(
                        "kill", DungeonObjectiveTracker.Type.DEFEAT_BOSS, 1)), 0L));
    }

    @Test void failureAndShutdownNeverProduceRewardableCompletion() {
        DungeonObjectiveTracker tracker = new DungeonObjectiveTracker();
        UUID player = UUID.randomUUID();
        assertNotNull(tracker.create("run-3", Set.of(player),
                java.util.List.of(new DungeonObjectiveTracker.Definition(
                        "boss", DungeonObjectiveTracker.Type.DEFEAT_BOSS, 1)), 100L));
        assertTrue(tracker.fail("run-3", 200L));
        assertFalse(tracker.complete("run-3", 300L));
        assertEquals(DungeonObjectiveTracker.State.FAILED, tracker.snapshot("run-3").state());

        assertNotNull(tracker.create("run-4", Set.of(player),
                java.util.List.of(new DungeonObjectiveTracker.Definition(
                        "boss", DungeonObjectiveTracker.Type.DEFEAT_BOSS, 1)), 400L));
        tracker.interruptAll(500L);
        assertEquals(DungeonObjectiveTracker.State.FAILED, tracker.snapshot("run-4").state());
    }
}
