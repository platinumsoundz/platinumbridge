package com.platinum.core.explorer;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class ExplorerScopeSettingsTest {
    @Test
    void clampsReloadedSettingsToSafeRuntimeBounds() {
        assertEquals(new ExplorerScopeListener.Settings(1.0D, 250L),
                new ExplorerScopeListener.Settings(-10.0D, -1L));
        assertEquals(new ExplorerScopeListener.Settings(64.0D, 10_000L),
                new ExplorerScopeListener.Settings(100.0D, 99_999L));
        assertEquals(new ExplorerScopeListener.Settings(24.0D, 1_200L),
                new ExplorerScopeListener.Settings(Double.NaN, 1_200L));
    }

    @Test
    void settingsAreImmutableValueSnapshots() {
        ExplorerScopeListener.Settings first = new ExplorerScopeListener.Settings(32.0D, 800L);
        ExplorerScopeListener.Settings second = new ExplorerScopeListener.Settings(48.0D, 1_600L);
        assertNotEquals(first, second);
        assertEquals(32.0D, first.maximumRange());
        assertEquals(800L, first.cooldownMillis());
    }
}
