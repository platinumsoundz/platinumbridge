package com.platinum.core.dungeon;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

/**
 * Fail-closed policy contract for future managed dungeon-world leases.
 * This class does not create, load, unload, copy or delete worlds.
 */
public final class DungeonInstanceLeaseRules {
    public static final int MAX_ACTIVE_LEASES = 8;
    public static final long MAX_LEASE_MILLIS = 2L * 60L * 60L * 1_000L;
    private static final String WORLD_PREFIX = "pb-dungeon-";

    public enum State { ALLOCATED, LOADED, IN_USE, RELEASING, ORPHANED }

    public record Lease(String leaseId, String runId, String templateId, String worldName,
                        int capacity, long createdAt, long expiresAt, State state) { }

    private DungeonInstanceLeaseRules() { }

    public static List<String> validate(Lease lease, Set<String> approvedTemplates, long now) {
        List<String> blockers = new ArrayList<>();
        if (lease == null) return List.of("Instance lease is missing.");
        if (lease.leaseId() == null || !lease.leaseId().matches("[a-zA-Z0-9][a-zA-Z0-9_-]{7,63}")) {
            blockers.add("Lease ID is invalid.");
        }
        if (lease.runId() == null || !lease.runId().matches("dungeon-[a-f0-9]{32}")) {
            blockers.add("Owning dungeon run ID is invalid.");
        }
        if (lease.templateId() == null || !lease.templateId().matches("[a-z0-9][a-z0-9_-]{0,31}")
                || approvedTemplates == null || !approvedTemplates.contains(lease.templateId())) {
            blockers.add("Dungeon template is not on the approved template list.");
        }
        if (lease.worldName() == null || !lease.worldName().matches("pb-dungeon-[a-zA-Z0-9][a-zA-Z0-9._-]{0,47}")) {
            blockers.add("Instance world name is not a safe managed instance name.");
        }
        if (lease.capacity() < 1 || lease.capacity() > DungeonRunCoordinator.MAXIMUM_PARTICIPANTS) {
            blockers.add("Instance capacity is outside the supported party limit.");
        }
        if (lease.createdAt() < 0L || lease.expiresAt() <= lease.createdAt()
                || lease.expiresAt() - lease.createdAt() > MAX_LEASE_MILLIS
                || now < lease.createdAt()) {
            blockers.add("Instance lease time bounds are invalid.");
        }
        if (lease.state() == null) blockers.add("Instance lease state is missing.");
        return List.copyOf(blockers);
    }

    public static boolean mayAllocate(int activeLeases, int configuredMaximum) {
        return activeLeases >= 0 && configuredMaximum >= 1
                && configuredMaximum <= MAX_ACTIVE_LEASES && activeLeases < configuredMaximum;
    }

    public static boolean mayEnter(Lease lease, int occupiedSlots, long now) {
        return lease != null
                && (lease.state() == State.LOADED || lease.state() == State.IN_USE)
                && lease.capacity() > 0 && occupiedSlots >= 0
                && occupiedSlots < lease.capacity()
                && now >= lease.createdAt() && now < lease.expiresAt();
    }

    /**
     * A lease may be retired only after participants/entities are gone and
     * the managed world has already been unloaded. ORPHANED leases fail closed.
     */
    public static boolean mayRelease(Lease lease, int onlinePlayers,
                                      int trackedEntities, boolean worldLoaded) {
        return lease != null && lease.state() == State.RELEASING
                && onlinePlayers == 0 && trackedEntities == 0 && !worldLoaded;
    }
}
