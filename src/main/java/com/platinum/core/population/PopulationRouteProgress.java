package com.platinum.core.population;

import java.util.Objects;
import java.util.UUID;

/** Per-NPC patrol cursor; each member advances independently when it reaches a waypoint. */
public record PopulationRouteProgress(UUID groupId, int routeSize, int routeIndex) {
    public PopulationRouteProgress {
        Objects.requireNonNull(groupId, "groupId");
        if (routeSize < 2 || routeSize > PopulationPatrolGroup.MAX_WAYPOINTS
                || routeIndex < 0 || routeIndex >= routeSize) {
            throw new IllegalArgumentException("Invalid patrol route progress.");
        }
    }

    public static PopulationRouteProgress start(UUID groupId, int routeSize, int requestedIndex) {
        if (routeSize < 2 || routeSize > PopulationPatrolGroup.MAX_WAYPOINTS) {
            throw new IllegalArgumentException("Invalid patrol route size.");
        }
        return new PopulationRouteProgress(groupId, routeSize, Math.floorMod(requestedIndex, routeSize));
    }

    public PopulationRouteProgress advance() {
        return new PopulationRouteProgress(groupId, routeSize, (routeIndex + 1) % routeSize);
    }
}
