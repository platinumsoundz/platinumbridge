package com.platinum.core.dungeon;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Path;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

class DungeonInstanceLeaseRegistryTest {
    @TempDir Path temporary;

    private DungeonInstanceLeaseRegistry registry(int maximum) throws IOException {
        return new DungeonInstanceLeaseRegistry(new DungeonInstanceLeaseStore(temporary),
                Set.of("crypt"), maximum);
    }

    @Test
    void reservesWithinCapacityAndPersistsTransitions() throws IOException {
        var registry = registry(1);
        var lease = registry.reserve("lease-12345678",
                "dungeon-0123456789abcdef0123456789abcdef", "crypt", 4, 1_000L, 60_000L);
        assertNotNull(lease);
        assertEquals(DungeonInstanceLeaseRules.State.ALLOCATED, lease.state());
        assertFalse(registry.mayEnter(lease.leaseId(), 0, 2_000L));
        assertTrue(registry.markLoaded(lease.leaseId(), 2_000L));
        assertTrue(registry.mayEnter(lease.leaseId(), 0, 2_000L));
        assertTrue(registry.markInUse(lease.leaseId(), 2_000L));
        assertEquals(DungeonInstanceLeaseRules.State.IN_USE, registry.snapshots().get(0).state());
    }

    @Test
    void capacityIncludesOrphanedLeasesAfterRestart() throws IOException {
        var first = registry(1);
        first.reserve("lease-12345678", "dungeon-0123456789abcdef0123456789abcdef",
                "crypt", 4, 1_000L, 60_000L);
        var restarted = registry(1);
        assertEquals(DungeonInstanceLeaseRules.State.ORPHANED, restarted.snapshots().get(0).state());
        assertEquals(1, restarted.activeLeaseCount());
        assertNull(restarted.reserve("lease-abcdefgh", "dungeon-1123456789abcdef0123456789abcdef",
                "crypt", 4, 2_000L, 60_000L));
    }

    @Test
    void refusesReleaseUntilAdapterConfirmsEmptyUnloadedWorld() throws IOException {
        var registry = registry(1);
        var lease = registry.reserve("lease-12345678",
                "dungeon-0123456789abcdef0123456789abcdef", "crypt", 4, 1_000L, 60_000L);
        assertTrue(registry.beginRelease(lease.leaseId()));
        assertFalse(registry.confirmReleased(lease.leaseId(), 1, 0, false));
        assertFalse(registry.confirmReleased(lease.leaseId(), 0, 1, false));
        assertFalse(registry.confirmReleased(lease.leaseId(), 0, 0, true));
        assertTrue(registry.confirmReleased(lease.leaseId(), 0, 0, false));
        assertEquals(0, registry.activeLeaseCount());
    }

    @Test
    void orphanReconciliationRequiresWorldAndFolderToBeAbsent() throws IOException {
        var first = registry(1);
        first.reserve("lease-12345678", "dungeon-0123456789abcdef0123456789abcdef",
                "crypt", 4, 1_000L, 60_000L);
        var restarted = registry(1);
        var orphan = restarted.snapshots().get(0);
        assertFalse(restarted.reconcileOrphanAbsent(orphan.leaseId(), true, 0, 0, false));
        assertFalse(restarted.reconcileOrphanAbsent(orphan.leaseId(), false, 1, 0, false));
        assertFalse(restarted.reconcileOrphanAbsent(orphan.leaseId(), false, 0, 1, false));
        assertFalse(restarted.reconcileOrphanAbsent(orphan.leaseId(), false, 0, 0, true));
        assertTrue(restarted.reconcileOrphanAbsent(orphan.leaseId(), false, 0, 0, false));
        assertEquals(0, restarted.activeLeaseCount());
    }

    @Test
    void invalidTransitionsAndExpiredLeasesFailClosed() throws IOException {
        var registry = registry(1);
        var lease = registry.reserve("lease-12345678",
                "dungeon-0123456789abcdef0123456789abcdef", "crypt", 4, 1_000L, 60_000L);
        assertFalse(registry.markInUse(lease.leaseId(), 2_000L));
        assertFalse(registry.markLoaded(lease.leaseId(), 60_000L));
        assertFalse(registry.mayEnter(lease.leaseId(), 0, 60_000L));
    }
}
