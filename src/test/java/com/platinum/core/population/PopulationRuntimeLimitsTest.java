package com.platinum.core.population;

import org.junit.jupiter.api.Test;
import org.bukkit.configuration.file.YamlConfiguration;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class PopulationRuntimeLimitsTest {
    @Test
    void defaultLimitsAreWithinSafeBounds() {
        assertEquals(250, PopulationRuntimeLimits.DEFAULT.maximumNpcsPerWorld());
        assertEquals(4, PopulationRuntimeLimits.DEFAULT.maximumNpcsPerChunk());
        assertEquals(20, PopulationRuntimeLimits.DEFAULT.maximumUpdatesPerTick());
        assertEquals(60L, PopulationRuntimeLimits.DEFAULT.respawnDelaySeconds());
    }

    @Test
    void invalidConfiguredLimitsFallBackAndEmitWarnings() {
        YamlConfiguration yaml = new YamlConfiguration();
        yaml.set("maximum-npcs-per-world", 10_000);
        yaml.set("maximum-updates-per-tick", 0);
        yaml.set("movement-speed", 4.0D);
        List<String> warnings = new ArrayList<>();

        PopulationRuntimeLimits limits = PopulationRuntimeLimits.from(yaml, warnings::add);

        assertEquals(PopulationRuntimeLimits.DEFAULT.maximumNpcsPerWorld(), limits.maximumNpcsPerWorld());
        assertEquals(PopulationRuntimeLimits.DEFAULT.maximumUpdatesPerTick(), limits.maximumUpdatesPerTick());
        assertEquals(PopulationRuntimeLimits.DEFAULT.movementSpeed(), limits.movementSpeed());
        assertEquals(3, warnings.size());
    }

    @Test
    void rejectsUnsafeDirectLimitConstruction() {
        assertThrows(IllegalArgumentException.class, () -> new PopulationRuntimeLimits(
                10_000, 4, 20, 8, 60L, 100, 0.15D));
        assertThrows(IllegalArgumentException.class, () -> new PopulationRuntimeLimits(
                250, 4, 20, 9, 60L, 100, 0.15D));
        assertThrows(IllegalArgumentException.class, () -> new PopulationRuntimeLimits(
                250, 4, 20, 8, 60L, 100, Double.NaN));
    }
}
