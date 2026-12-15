package com.platinum.core.population;

import java.util.Objects;
import java.util.UUID;
import java.util.regex.Pattern;

/**
 * Immutable identity record for one Living Population NPC (LP-02 prep).
 *
 * <p>Owner-approved shape: friendly and neutral NPCs roam individually,
 * hostile NPCs roam in groups with a leader/faction camp. That rule is
 * enforced here, not left to callers: a hostile record must carry a group
 * id and a solo record must not. NPCs are world entities only: this record
 * deliberately has no player-slot, tab-list or network identity, and the
 * entity representation is decided by the LP-01 feasibility gate, not here.
 *
 * <p>Pure Java, no Bukkit/Paper types, no 5 Sleeves coupling. Stable UUID
 * identity; display names are presentation, never identity.
 */
public record PopulationNpc(
        UUID npcId,
        Role role,
        String factionId,
        UUID groupId,
        String homeWorldKey,
        int homeX,
        int homeY,
        int homeZ,
        State state,
        int inventoryStacks,
        int inventoryCapacity,
        long respawnAtMillis) {

    public static final int MAX_INVENTORY_CAPACITY = 36;
    private static final Pattern NAMESPACED_ID =
            Pattern.compile("[a-z0-9_.-]+:[a-z0-9_/.-]+");

    public enum Role { FRIENDLY, NEUTRAL, HOSTILE }

    public enum State {
        /** Spawned or ready to spawn in an active area. */
        ACTIVE,
        /** Outside the active simulation radius; state retained, not ticking. */
        HIBERNATED,
        /** Defeated and waiting out the respawn delay at home/camp. */
        RESPAWN_PENDING
    }

    public PopulationNpc {
        Objects.requireNonNull(npcId, "npcId");
        Objects.requireNonNull(role, "role");
        Objects.requireNonNull(state, "state");
        if (factionId == null || !NAMESPACED_ID.matcher(factionId).matches()) {
            throw new IllegalArgumentException("factionId must be namespaced: " + factionId);
        }
        if (homeWorldKey == null || !NAMESPACED_ID.matcher(homeWorldKey).matches()) {
            throw new IllegalArgumentException("homeWorldKey must be namespaced");
        }
        if (role == Role.HOSTILE && groupId == null) {
            throw new IllegalArgumentException("hostile NPCs roam in groups: groupId required");
        }
        if (role != Role.HOSTILE && groupId != null) {
            throw new IllegalArgumentException("friendly/neutral NPCs roam individually");
        }
        if (inventoryCapacity < 1 || inventoryCapacity > MAX_INVENTORY_CAPACITY) {
            throw new IllegalArgumentException("inventoryCapacity out of bounds");
        }
        if (inventoryStacks < 0 || inventoryStacks > inventoryCapacity) {
            throw new IllegalArgumentException("inventoryStacks outside capacity");
        }
        if (state == State.RESPAWN_PENDING && respawnAtMillis <= 0L) {
            throw new IllegalArgumentException("respawn-pending NPC needs a respawn time");
        }
        if (state != State.RESPAWN_PENDING && respawnAtMillis != 0L) {
            throw new IllegalArgumentException("only respawn-pending NPCs carry a respawn time");
        }
    }

    public boolean isHostile() {
        return role == Role.HOSTILE;
    }

    PopulationNpc copy(State newState, int newInventoryStacks, long newRespawnAtMillis) {
        return new PopulationNpc(npcId, role, factionId, groupId, homeWorldKey,
                homeX, homeY, homeZ, newState, newInventoryStacks,
                inventoryCapacity, newRespawnAtMillis);
    }
}
