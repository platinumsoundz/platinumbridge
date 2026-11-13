package com.platinum.core.population;

import java.util.HashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;

/**
 * Stable patrol-group data for hostile inhabitants and future guards.
 * Persistence and live entity membership are owned by later runtime services.
 */
public record PopulationPatrolGroup(
        UUID groupId,
        String factionId,
        UUID leaderNpcId,
        List<UUID> memberNpcIds,
        List<Waypoint> route
) {
    public static final int MAX_MEMBERS = 8;
    public static final int MAX_WAYPOINTS = 32;

    public PopulationPatrolGroup {
        Objects.requireNonNull(groupId, "groupId");
        Objects.requireNonNull(leaderNpcId, "leaderNpcId");
        factionId = validateFaction(factionId);
        memberNpcIds = List.copyOf(Objects.requireNonNull(memberNpcIds, "memberNpcIds"));
        route = List.copyOf(Objects.requireNonNull(route, "route"));
        if (memberNpcIds.size() < 2 || memberNpcIds.size() > MAX_MEMBERS) {
            throw new IllegalArgumentException("Patrol groups must contain 2..8 NPCs.");
        }
        if (route.size() < 2 || route.size() > MAX_WAYPOINTS) {
            throw new IllegalArgumentException("Patrol routes must contain 2..32 waypoints.");
        }
        Set<UUID> uniqueMembers = new HashSet<>(memberNpcIds);
        if (uniqueMembers.size() != memberNpcIds.size()
                || !uniqueMembers.contains(leaderNpcId)) {
            throw new IllegalArgumentException("Patrol members must be unique and include their leader.");
        }
        String routeWorld = route.getFirst().worldKey();
        if (route.stream().anyMatch(point -> !routeWorld.equals(point.worldKey()))) {
            throw new IllegalArgumentException("A patrol route cannot cross worlds.");
        }
    }

    /**
     * Confirms that every referenced inhabitant exists, belongs to this
     * faction, is hostile, and shares the patrol route's world.
     */
    public void validateMembers(PopulationNpcDirectory directory) {
        Objects.requireNonNull(directory, "directory");
        String routeWorld = route.getFirst().worldKey();
        for (UUID memberId : memberNpcIds) {
            PopulationNpcIdentity identity = directory.find(memberId)
                    .orElseThrow(() -> new IllegalArgumentException(
                            "Patrol group references an unknown NPC: " + memberId));
            if (identity.role() != PopulationNpcIdentity.Role.HOSTILE
                    || !factionId.equals(identity.factionId())
                    || !routeWorld.equals(identity.home().worldKey())) {
                throw new IllegalArgumentException(
                        "Every patrol member must be a hostile NPC of the same faction and route world.");
            }
        }
    }

    public record Waypoint(String worldKey, int x, int y, int z) {
        public Waypoint {
            if (worldKey == null || !worldKey.matches("[a-z0-9._-]+:[a-z0-9/._-]+")) {
                throw new IllegalArgumentException("Patrol waypoint requires a valid namespaced world key.");
            }
        }
    }

    private static String validateFaction(String value) {
        if (value == null || !value.matches("[a-z0-9][a-z0-9._/-]{0,63}")
                || value.contains("..") || value.endsWith("/")) {
            throw new IllegalArgumentException("Faction ID must be a stable lowercase identifier.");
        }
        return value;
    }
}
