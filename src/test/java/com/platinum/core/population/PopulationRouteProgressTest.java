package com.platinum.core.population;

import org.junit.jupiter.api.Test;

import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

class PopulationRouteProgressTest {
    @Test
    void advancesAndWrapsWithoutLeavingTheRoute() {
        UUID group = UUID.randomUUID();
        PopulationRouteProgress progress = PopulationRouteProgress.start(group, 3, 2);

        assertEquals(2, progress.routeIndex());
        assertEquals(0, progress.advance().routeIndex());
        assertEquals(1, progress.advance().advance().routeIndex());
    }

    @Test
    void normalizesConfiguredStartIndexAndRejectsInvalidRoutes() {
        UUID group = UUID.randomUUID();
        assertEquals(1, PopulationRouteProgress.start(group, 3, 7).routeIndex());
        assertThrows(IllegalArgumentException.class,
                () -> PopulationRouteProgress.start(group, 1, 0));
        assertThrows(IllegalArgumentException.class,
                () -> new PopulationRouteProgress(group, 3, 3));
    }
}
