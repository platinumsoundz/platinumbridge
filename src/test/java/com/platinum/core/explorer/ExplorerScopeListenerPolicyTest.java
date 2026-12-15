package com.platinum.core.explorer;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class ExplorerScopeListenerPolicyTest {
    @Test
    void clampsRangeAndCooldownToSafeBounds() {
        assertEquals(1.0, ExplorerScopeListener.clampRange(-10.0));
        assertEquals(64.0, ExplorerScopeListener.clampRange(1000.0));
        assertEquals(24.0, ExplorerScopeListener.clampRange(Double.NaN));
        assertEquals(250L, ExplorerScopeListener.clampCooldown(0L));
        assertEquals(10_000L, ExplorerScopeListener.clampCooldown(100_000L));
    }
}
