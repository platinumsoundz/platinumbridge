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
    @Test
    void survivalBarsClampValuesAndRenderTenVisualSegments() {
        assertEquals(0, HudModule.resourceBarSegments(0));
        assertEquals(5, HudModule.resourceBarSegments(50));
        assertEquals(10, HudModule.resourceBarSegments(100));
        assertEquals(0, HudModule.resourceBarSegments(-25));
        assertEquals(10, HudModule.resourceBarSegments(125));
        assertEquals(0, HudModule.resourceBarSegments(Double.NaN));

        String full = HudModule.renderResourceBar("♦", "THIRST", 100, net.kyori.adventure.text.format.NamedTextColor.AQUA);
        assertTrue(full.contains("■■■■■■■■■■"));
        assertFalse(full.contains("□□□□□□□□□□"));

        String critical = HudModule.renderResourceBar("✦", "STAMINA", 10, net.kyori.adventure.text.format.NamedTextColor.GREEN);
        assertTrue(critical.contains(" !"));
        assertTrue(critical.contains("§c"));
    }

    @Test
    void temperatureMeterUsesBodyTemperatureRangeAndDangerThresholds() {
        assertEquals(0.0D, HudModule.temperatureBarPercent(20.0D), 0.0001D);
        assertEquals(50.0D, HudModule.temperatureBarPercent(35.0D), 0.0001D);
        assertEquals(100.0D, HudModule.temperatureBarPercent(50.0D), 0.0001D);
        assertEquals(0.0D, HudModule.temperatureBarPercent(-100.0D), 0.0001D);
        assertEquals(100.0D, HudModule.temperatureBarPercent(100.0D), 0.0001D);
        assertEquals(net.kyori.adventure.text.format.NamedTextColor.RED,
                HudModule.temperatureBarColor(34.0D, 35.0D, 39.0D));
        assertEquals(net.kyori.adventure.text.format.NamedTextColor.YELLOW,
                HudModule.temperatureBarColor(35.5D, 35.0D, 39.0D));
        assertEquals(net.kyori.adventure.text.format.NamedTextColor.GREEN,
                HudModule.temperatureBarColor(37.0D, 35.0D, 39.0D));
        assertEquals(net.kyori.adventure.text.format.NamedTextColor.RED,
                HudModule.temperatureBarColor(40.0D, 35.0D, 39.0D));
        assertTrue(HudModule.renderTemperatureBar(37.0D, 35.0D, 39.0D).contains("37.0°C"));
        assertTrue(HudModule.renderTemperatureBar(34.0D, 35.0D, 39.0D).contains(" !"));
    }

    @Test
    void survivalBarChangesColourAtWarningAndCriticalThresholds() {
        assertEquals(net.kyori.adventure.text.format.NamedTextColor.AQUA,
                HudModule.resourceBarColor(75, net.kyori.adventure.text.format.NamedTextColor.AQUA));
        assertEquals(net.kyori.adventure.text.format.NamedTextColor.YELLOW,
                HudModule.resourceBarColor(40, net.kyori.adventure.text.format.NamedTextColor.AQUA));
        assertEquals(net.kyori.adventure.text.format.NamedTextColor.RED,
                HudModule.resourceBarColor(20, net.kyori.adventure.text.format.NamedTextColor.AQUA));
    }

}
