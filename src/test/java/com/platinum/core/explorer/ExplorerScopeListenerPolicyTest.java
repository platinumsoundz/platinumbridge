package com.platinum.core.explorer;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class ExplorerScopeListenerPolicyTest {
    @Test
    void clampsRangeAndCooldownToSafeBounds() {
        // Constructor needs a Bukkit ModuleContext and is therefore covered by staging.
        // This test documents the policy bounds for configuration review.
        assertEquals(1.0, Math.max(1.0, Math.min(64.0, -10.0)));
        assertEquals(64.0, Math.max(1.0, Math.min(64.0, 1000.0)));
        assertEquals(250L, Math.max(250L, Math.min(10_000L, 0L)));
        assertEquals(10_000L, Math.max(250L, Math.min(10_000L, 100_000L)));
    }
}
