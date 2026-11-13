package com.platinum.core.population;

import org.bukkit.configuration.file.YamlConfiguration;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class PopulationFeatureFlagsTest {
    @Test
    void masterSwitchOverridesAllChildFeatures() {
        YamlConfiguration yaml = new YamlConfiguration();
        yaml.set("enabled", false);
        yaml.set("features.spawning", true);
        yaml.set("features.combat", true);
        yaml.set("features.respawning", true);
        yaml.set("features.respawning", true);

        PopulationFeatureFlags flags = PopulationFeatureFlags.from(yaml);

        assertFalse(flags.enabled());
        assertFalse(flags.spawning());
        assertFalse(flags.combat());
        assertFalse(flags.respawning());
        assertFalse(flags.isFeatureEnabled("spawning"));
    }

    @Test
    void childFeaturesRemainIndependentlyOptIn() {
        YamlConfiguration yaml = new YamlConfiguration();
        yaml.set("enabled", true);
        yaml.set("features.spawning", true);
        yaml.set("features.roaming", false);
        yaml.set("features.combat", true);

        PopulationFeatureFlags flags = PopulationFeatureFlags.from(yaml);

        assertTrue(flags.isFeatureEnabled("spawning"));
        assertFalse(flags.isFeatureEnabled("roaming"));
        assertTrue(flags.isFeatureEnabled("combat"));
        assertTrue(flags.isFeatureEnabled("respawning"));
        assertFalse(flags.isFeatureEnabled("gathering"));
    }
}
