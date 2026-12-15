package com.platinum.config;

import org.bukkit.configuration.file.YamlConfiguration;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class FeatureTogglePolicyTest {
    @Test
    void childFeaturesAreBlockedUntilTheirParentIsEnabled() {
        YamlConfiguration config = new YamlConfiguration();
        config.set("core.adventure.enabled", false);
        config.set("core.adventure.pets.enabled", true);
        config.set("core.vehicles.enabled", false);
        config.set("core.vehicles.garage.enabled", true);
        config.set("core.dungeons.enabled", false);
        config.set("core.dungeons.arena.enabled", true);

        assertTrue(FeatureTogglePolicy.isBlocked(config, "core.adventure.pets.enabled"));
        config.set("core.adventure.pets.stable.enabled", true);
        assertTrue(FeatureTogglePolicy.isBlocked(config, "core.adventure.pets.stable.enabled"));
        assertTrue(FeatureTogglePolicy.isBlocked(config, "core.vehicles.garage.enabled"));
        assertTrue(FeatureTogglePolicy.isBlocked(config, "core.dungeons.arena.enabled"));
        config.set("core.dungeons.enabled", true);
        assertFalse(FeatureTogglePolicy.isBlocked(config, "core.dungeons.arena.enabled"));
        config.set("core.adventure.enabled", true);
        assertFalse(FeatureTogglePolicy.isBlocked(config, "core.adventure.pets.enabled"));
        config.set("core.adventure.pets.enabled", false);
        assertTrue(FeatureTogglePolicy.isBlocked(config, "core.adventure.pets.stable.enabled"));
        assertFalse(FeatureTogglePolicy.isBlocked(config, "core.adventure.enabled"));
    }

    @Test
    void parentSwitchesExposeOnlyTheirOwnChildren() {
        assertEquals(5, FeatureTogglePolicy.childrenOf("core.adventure.enabled").size());
        assertTrue(FeatureTogglePolicy.childrenOf("core.adventure.enabled")
                .contains("core.adventure.pets.stable.enabled"));
        assertEquals(1, FeatureTogglePolicy.childrenOf("core.adventure.pets.enabled").size());
        assertEquals(2, FeatureTogglePolicy.childrenOf("core.vehicles.enabled").size());
        assertEquals(1, FeatureTogglePolicy.childrenOf("core.dungeons.enabled").size());
        assertTrue(FeatureTogglePolicy.childrenOf("core.unknown.enabled").isEmpty());
        assertEquals("core.adventure.enabled",
                FeatureTogglePolicy.requiredParent("core.adventure.bestiary.enabled"));
        assertEquals("core.adventure.pets.enabled",
                FeatureTogglePolicy.requiredParent("core.adventure.pets.stable.enabled"));
        assertNull(FeatureTogglePolicy.requiredParent("core.vehicles.enabled"));
    }
}
