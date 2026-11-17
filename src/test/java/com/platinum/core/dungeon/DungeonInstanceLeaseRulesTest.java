package com.platinum.core.dungeon;

import org.junit.jupiter.api.Test;

import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

class DungeonInstanceLeaseRulesTest {
    private DungeonInstanceLeaseRules.Lease lease(DungeonInstanceLeaseRules.State state) {
        return new DungeonInstanceLeaseRules.Lease("lease-12345678",
                "dungeon-0123456789abcdef0123456789abcdef", "crypt",
                "pb-dungeon-0123456789", 4, 1_000L, 60_000L, state);
    }

    @Test
    void leaseMustUseApprovedTemplateSafeWorldNameAndBoundedTimes() {
        assertTrue(DungeonInstanceLeaseRules.validate(lease(DungeonInstanceLeaseRules.State.ALLOCATED),
                Set.of("crypt"), 2_000L).isEmpty());
        assertFalse(DungeonInstanceLeaseRules.validate(
                new DungeonInstanceLeaseRules.Lease("bad", "../run", "unknown", "../world",
                        99, 10L, Long.MAX_VALUE, null), Set.of("crypt"), 20L).isEmpty());
    }

    @Test
    void allocationIsBoundedAndRejectsInvalidCounts() {
        assertTrue(DungeonInstanceLeaseRules.mayAllocate(0, 8));
        assertTrue(DungeonInstanceLeaseRules.mayAllocate(7, 8));
        assertFalse(DungeonInstanceLeaseRules.mayAllocate(8, 8));
        assertFalse(DungeonInstanceLeaseRules.mayAllocate(-1, 8));
        assertFalse(DungeonInstanceLeaseRules.mayAllocate(0, 9));
    }

    @Test
    void entryRequiresLoadedLeaseCapacityAndUnexpiredWindow() {
        var loaded = lease(DungeonInstanceLeaseRules.State.LOADED);
        assertTrue(DungeonInstanceLeaseRules.mayEnter(loaded, 0, 2_000L));
        assertTrue(DungeonInstanceLeaseRules.mayEnter(loaded, 3, 2_000L));
        assertFalse(DungeonInstanceLeaseRules.mayEnter(loaded, 4, 2_000L));
        assertFalse(DungeonInstanceLeaseRules.mayEnter(loaded, 0, 60_000L));
        assertFalse(DungeonInstanceLeaseRules.mayEnter(
                lease(DungeonInstanceLeaseRules.State.ALLOCATED), 0, 2_000L));
    }

    @Test
    void releaseRequiresEmptyUnloadedWorldAndExplicitReleasingState() {
        var releasing = lease(DungeonInstanceLeaseRules.State.RELEASING);
        assertTrue(DungeonInstanceLeaseRules.mayRelease(releasing, 0, 0, false));
        assertFalse(DungeonInstanceLeaseRules.mayRelease(releasing, 1, 0, false));
        assertFalse(DungeonInstanceLeaseRules.mayRelease(releasing, 0, 1, false));
        assertFalse(DungeonInstanceLeaseRules.mayRelease(releasing, 0, 0, true));
        assertFalse(DungeonInstanceLeaseRules.mayRelease(
                lease(DungeonInstanceLeaseRules.State.ORPHANED), 0, 0, false));
    }
}
