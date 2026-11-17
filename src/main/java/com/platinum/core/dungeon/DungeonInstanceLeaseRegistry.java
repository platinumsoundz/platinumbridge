package com.platinum.core.dungeon;

import java.io.IOException;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Server-thread-owned, durable lease state machine. Paper world operations are
 * delegated to BukkitDungeonInstanceWorldProvider; this registry remains Bukkit-independent.
 */
public final class DungeonInstanceLeaseRegistry {
    private final DungeonInstanceLeaseStore store;
    private final Set<String> approvedTemplates;
    private final int configuredMaximum;
    private final Map<String, DungeonInstanceLeaseRules.Lease> leases = new LinkedHashMap<>();

    public DungeonInstanceLeaseRegistry(DungeonInstanceLeaseStore store, Set<String> approvedTemplates,
                                         int configuredMaximum) throws IOException {
        if (store == null || approvedTemplates == null
                || configuredMaximum < 1 || configuredMaximum > DungeonInstanceLeaseRules.MAX_ACTIVE_LEASES) {
            throw new IllegalArgumentException("Dungeon instance registry configuration is invalid.");
        }
        this.store = store;
        this.approvedTemplates = Set.copyOf(approvedTemplates);
        this.configuredMaximum = configuredMaximum;
        for (var lease : store.load(this.approvedTemplates)) {
            leases.put(lease.leaseId(), lease);
        }
    }

    public synchronized List<DungeonInstanceLeaseRules.Lease> snapshots() {
        return List.copyOf(leases.values());
    }

    public synchronized int activeLeaseCount() {
        // A releasing world still occupies a slot until deletion is confirmed and persisted.
        return leases.size();
    }

    public synchronized DungeonInstanceLeaseRules.Lease reserve(
            String leaseId, String runId, String templateId, int capacity, long now, long lifetimeMillis)
            throws IOException {
        if (leaseId == null || templateId == null || leases.containsKey(leaseId) || !approvedTemplates.contains(templateId)
                || !DungeonInstanceLeaseRules.mayAllocate(activeLeaseCount(), configuredMaximum)
                || lifetimeMillis < 1L || lifetimeMillis > DungeonInstanceLeaseRules.MAX_LEASE_MILLIS
                || now < 0L) return null;
        long expiresAt;
        try { expiresAt = Math.addExact(now, lifetimeMillis); }
        catch (ArithmeticException overflow) { return null; }
        String worldName = "pb-dungeon-" + java.util.UUID.randomUUID().toString().replace("-", "");
        var lease = new DungeonInstanceLeaseRules.Lease(leaseId, runId, templateId, worldName,
                capacity, now, expiresAt, DungeonInstanceLeaseRules.State.ALLOCATED);
        if (!DungeonInstanceLeaseRules.validate(lease, approvedTemplates, now).isEmpty()
                || leases.values().stream().anyMatch(existing -> existing.worldName().equals(worldName))) return null;
        leases.put(leaseId, lease);
        persistOrRollback(leaseId, null);
        return lease;
    }

    public synchronized boolean markLoaded(String leaseId, long now) throws IOException {
        return transition(leaseId, DungeonInstanceLeaseRules.State.ALLOCATED,
                DungeonInstanceLeaseRules.State.LOADED, now);
    }

    public synchronized boolean markInUse(String leaseId, long now) throws IOException {
        return transition(leaseId, DungeonInstanceLeaseRules.State.LOADED,
                DungeonInstanceLeaseRules.State.IN_USE, now);
    }

    public synchronized boolean beginRelease(String leaseId) throws IOException {
        var current = leases.get(leaseId);
        if (current == null || current.state() == DungeonInstanceLeaseRules.State.ORPHANED
                || current.state() == DungeonInstanceLeaseRules.State.RELEASING) return false;
        var updated = withState(current, DungeonInstanceLeaseRules.State.RELEASING);
        leases.put(leaseId, updated);
        persistOrRollback(leaseId, current);
        return true;
    }

    /**
     * Complete a release only after the Paper adapter has unloaded the world
     * and independently confirmed there are no players or tracked entities.
     */
    public synchronized boolean confirmReleased(String leaseId, int onlinePlayers,
                                                 int trackedEntities, boolean worldLoaded) throws IOException {
        var current = leases.get(leaseId);
        if (!DungeonInstanceLeaseRules.mayRelease(current, onlinePlayers, trackedEntities, worldLoaded)) {
            return false;
        }
        leases.remove(leaseId);
        try { persist(); }
        catch (IOException failure) {
            leases.put(leaseId, current);
            throw failure;
        }
        return true;
    }

    public synchronized boolean mayEnter(String leaseId, int occupiedSlots, long now) {
        return DungeonInstanceLeaseRules.mayEnter(leases.get(leaseId), occupiedSlots, now);
    }

    /**
     * Clears a restart orphan only when the adapter proves that neither the
     * Bukkit world nor its managed folder exists and no participants/entities remain.
     * Existing folders require a separate owner-reviewed recovery path.
     */
    public synchronized boolean reconcileOrphanAbsent(String leaseId, boolean worldLoaded,
                                                        int onlinePlayers, int trackedEntities,
                                                        boolean worldFolderExists) throws IOException {
        var current = leases.get(leaseId);
        if (current == null || current.state() != DungeonInstanceLeaseRules.State.ORPHANED
                || worldLoaded || onlinePlayers != 0 || trackedEntities != 0 || worldFolderExists) {
            return false;
        }
        leases.remove(leaseId);
        try { persist(); }
        catch (IOException failure) {
            leases.put(leaseId, current);
            throw failure;
        }
        return true;
    }

    private boolean transition(String leaseId, DungeonInstanceLeaseRules.State expected,
                               DungeonInstanceLeaseRules.State next, long now) throws IOException {
        var current = leases.get(leaseId);
        if (current == null || current.state() != expected || now < current.createdAt()
                || now >= current.expiresAt()) return false;
        var updated = withState(current, next);
        leases.put(leaseId, updated);
        persistOrRollback(leaseId, current);
        return true;
    }

    private void persistOrRollback(String id, DungeonInstanceLeaseRules.Lease previous) throws IOException {
        try { persist(); }
        catch (IOException failure) {
            if (previous == null) leases.remove(id);
            else leases.put(id, previous);
            throw failure;
        }
    }

    private void persist() throws IOException {
        store.save(new ArrayList<>(leases.values()), approvedTemplates);
    }

    private static DungeonInstanceLeaseRules.Lease withState(
            DungeonInstanceLeaseRules.Lease lease, DungeonInstanceLeaseRules.State state) {
        return new DungeonInstanceLeaseRules.Lease(lease.leaseId(), lease.runId(),
                lease.templateId(), lease.worldName(), lease.capacity(),
                lease.createdAt(), lease.expiresAt(), state);
    }
}
