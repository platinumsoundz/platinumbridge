package com.platinum.core.population;

import org.bukkit.configuration.file.YamlConfiguration;
import org.junit.jupiter.api.Test;
import com.platinum.core.module.FeatureRegistry;
import com.platinum.core.module.ModuleState;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

class PopulationFeatureFlagsTest {
    @Test
    void masterSwitchOverridesAllChildFeatures() {
        YamlConfiguration yaml = new YamlConfiguration();
        yaml.set("enabled", false);
        yaml.set("features.spawning", true);
        yaml.set("features.combat", true);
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
        yaml.set("features.respawning", true);

        PopulationFeatureFlags flags = PopulationFeatureFlags.from(yaml);

        assertTrue(flags.isFeatureEnabled("spawning"));
        assertFalse(flags.isFeatureEnabled("roaming"));
        assertTrue(flags.isFeatureEnabled("combat"));
        assertTrue(flags.isFeatureEnabled("respawning"));
        assertFalse(flags.isFeatureEnabled("gathering"));
    }
    @Test
    void sharedFeatureRegistryPreservesPopulationMasterAndIndependentChildGates() {
        FeatureRegistry registry = new FeatureRegistry();
        registry.registerAll("population", new PopulationModule().features());
        var disabled = registry.resolve(Map.of("population", ModuleState.ENABLED), Map.of(
                "core.population.enabled", false,
                "core.population.features.spawning", true));
        assertEquals(FeatureRegistry.State.DISABLED, disabled.get("population.enabled").state());
        assertEquals(FeatureRegistry.State.BLOCKED, disabled.get("population.spawning").state());

        var enabled = registry.resolve(Map.of("population", ModuleState.ENABLED), Map.of(
                "core.population.enabled", true,
                "core.population.features.spawning", true,
                "core.population.features.roaming", false));
        assertEquals(FeatureRegistry.State.ENABLED, enabled.get("population.spawning").state());
        assertEquals(FeatureRegistry.State.DISABLED, enabled.get("population.roaming").state());
    }

}
