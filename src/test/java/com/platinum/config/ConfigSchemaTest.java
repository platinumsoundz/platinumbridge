package com.platinum.config;

import org.bukkit.configuration.file.YamlConfiguration;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class ConfigSchemaTest {
    @Test
    void replacesInvalidTypedValuesWithSafeInMemoryDefaults() {
        YamlConfiguration config = new YamlConfiguration();
        config.set("core.progression.maximum-level", "one million");
        config.set("core.modules.profiles.enabled", "yes");
        config.set("core.modules.trade.enabled", "yes");
        config.set("core.movement.costs.air-dash", -5);

        List<ConfigSchema.ValidationIssue> issues = ConfigSchema.validate(config);

        assertEquals(4, issues.size());
        assertEquals(1_000_000, config.getInt("core.progression.maximum-level"));
        assertTrue(config.getBoolean("core.modules.profiles.enabled"));
        assertFalse(config.getBoolean("core.modules.trade.enabled"));
        assertEquals(12.0D, config.getDouble("core.movement.costs.air-dash"), 0.0001D);
    }

    @Test
    void acceptsValidConfiguredValuesWithoutChangingThem() {
        YamlConfiguration config = new YamlConfiguration();
        config.set("core.progression.maximum-level", 250_000);
        config.set("core.modules.sleeves.enabled", false);
        config.set("mechanics.double-jump.base-height", 1.25D);

        assertTrue(ConfigSchema.validate(config).isEmpty());
        assertEquals(250_000, config.getInt("core.progression.maximum-level"));
        assertFalse(config.getBoolean("core.modules.sleeves.enabled"));
        assertEquals(1.25D, config.getDouble("mechanics.double-jump.base-height"), 0.0001D);
    }
}
