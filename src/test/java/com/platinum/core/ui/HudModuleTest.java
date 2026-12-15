package com.platinum.core.ui;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class HudModuleTest {

    @Test
    void hudDeclaresIndependentFeatureGatesWithExistingConfigurationPaths() {
        var features = new HudModule().features().stream()
                .collect(java.util.stream.Collectors.toMap(
                        com.platinum.core.module.FeatureRegistry.Definition::id,
                        feature -> feature));
        assertEquals("core.hud.enabled", features.get("hud.core").configPath());
        assertEquals(java.util.List.of("hud.core"), features.get("hud.sidebar").dependencies());
        assertEquals("core.hud.action-bars.enabled", features.get("hud.action-bars").configPath());
        assertEquals("core.hud.titles.enabled", features.get("hud.titles").configPath());
        assertEquals(8, features.size());
    }

    @Test
    void survivalResourcesRequireAnAvailableModuleAndEnabledFeature() {
        assertTrue(HudModule.survivalResourceVisible(true, true));
        assertFalse(HudModule.survivalResourceVisible(false, true));
        assertFalse(HudModule.survivalResourceVisible(true, false));
        assertFalse(HudModule.survivalResourceVisible(false, false));
    }
}
