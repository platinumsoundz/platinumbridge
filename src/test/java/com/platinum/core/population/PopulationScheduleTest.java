package com.platinum.core.population;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class PopulationScheduleTest {
    @Test
    void resolvesMinecraftDayWindowsAndDefaultAction() {
        var schedule = new PopulationSchedule(PopulationSchedule.Action.REST, List.of(
                new PopulationSchedule.Window(0, 6_000, PopulationSchedule.Action.ROAM, -1),
                new PopulationSchedule.Window(6_000, 12_000, PopulationSchedule.Action.GATHER, 2),
                new PopulationSchedule.Window(12_000, 18_000, PopulationSchedule.Action.RETURN_HOME, -1)));

        assertEquals(PopulationSchedule.Action.ROAM, schedule.actionAt(0));
        assertEquals(PopulationSchedule.Action.GATHER, schedule.actionAt(8_000));
        assertEquals(2, schedule.routeIndexAt(8_000).orElseThrow());
        assertEquals(PopulationSchedule.Action.RETURN_HOME, schedule.actionAt(17_999));
        assertEquals(PopulationSchedule.Action.REST, schedule.actionAt(20_000));
        assertEquals(PopulationSchedule.Action.ROAM, schedule.actionAt(24_000));
    }


    @Test
    void schedulesUseValueEqualityForReloadedPersistenceSnapshots() {
        var first = new PopulationSchedule(PopulationSchedule.Action.REST, List.of(
                new PopulationSchedule.Window(0, 6_000, PopulationSchedule.Action.PATROL, 1)));
        var reloaded = new PopulationSchedule(PopulationSchedule.Action.REST, List.of(
                new PopulationSchedule.Window(0, 6_000, PopulationSchedule.Action.PATROL, 1)));

        assertEquals(first, reloaded);
        assertEquals(first.hashCode(), reloaded.hashCode());
    }

    @Test
    void sortsWindowsAndRejectsOverlapsOrInvalidTimes() {
        var schedule = new PopulationSchedule(PopulationSchedule.Action.IDLE, List.of(
                new PopulationSchedule.Window(8_000, 10_000, PopulationSchedule.Action.REST, -1),
                new PopulationSchedule.Window(0, 2_000, PopulationSchedule.Action.ROAM, -1)));
        assertEquals(PopulationSchedule.Action.ROAM, schedule.actionAt(1_000));

        assertThrows(IllegalArgumentException.class, () -> new PopulationSchedule(
                PopulationSchedule.Action.IDLE, List.of(
                new PopulationSchedule.Window(0, 5_000, PopulationSchedule.Action.ROAM, -1),
                new PopulationSchedule.Window(4_000, 6_000, PopulationSchedule.Action.REST, -1))));
        assertThrows(IllegalArgumentException.class, () -> new PopulationSchedule.Window(
                23_000, 24_001, PopulationSchedule.Action.REST, -1));
        assertThrows(IllegalArgumentException.class, () -> new PopulationSchedule.Window(
                2_000, 1_000, PopulationSchedule.Action.REST, -1));
    }

    @Test
    void rejectsExcessiveWindowsAndInvalidRouteIndexes() {
        var tooMany = java.util.stream.IntStream.range(0, 25)
                .mapToObj(i -> new PopulationSchedule.Window(i * 900, (i + 1) * 900,
                        PopulationSchedule.Action.ROAM, -1)).toList();
        assertThrows(IllegalArgumentException.class,
                () -> new PopulationSchedule(PopulationSchedule.Action.IDLE, tooMany));
        assertThrows(IllegalArgumentException.class, () -> new PopulationSchedule.Window(
                0, 100, PopulationSchedule.Action.PATROL, 32));
    }
}
