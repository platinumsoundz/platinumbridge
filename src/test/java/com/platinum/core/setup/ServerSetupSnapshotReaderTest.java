package com.platinum.core.setup;

import org.bukkit.configuration.file.YamlConfiguration;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class ServerSetupSnapshotReaderTest {
    @Test
    void capturesOnlySupportedValuesWithoutChangingConfiguration() {
        YamlConfiguration config = new YamlConfiguration();
        config.set("core.spawn-village.mode", "WORLD_SPAWN");
        config.set("core.spawn-village.respawn-mode", "WORLD_DEFAULT");
        config.set("core.spawn-village.spawn-location.world", "");
        config.set("core.modules.trade.enabled", true);

        String before = config.saveToString();
        ServerSetupSnapshot snapshot = ServerSetupSnapshotReader.capture(config);

        assertEquals("WORLD_SPAWN", snapshot.valueOf("core.spawn-village.mode"));
        assertEquals("WORLD_DEFAULT", snapshot.valueOf("core.spawn-village.respawn-mode"));
        assertEquals("", snapshot.valueOf("core.spawn-village.spawn-location.world"));
        assertFalse(snapshot.contains("core.modules.trade.enabled"));
        assertEquals(before, config.saveToString());
    }

    @Test
    void missingSupportedKeysRemainMissingRatherThanBeingInvented() {
        YamlConfiguration config = new YamlConfiguration();
        config.set("core.spawn-village.mode", "WORLD_SPAWN");

        ServerSetupSnapshot snapshot = ServerSetupSnapshotReader.capture(config);

        assertTrue(snapshot.contains("core.spawn-village.mode"));
        assertFalse(snapshot.contains("core.spawn-village.respawn-mode"));
        assertNull(snapshot.valueOf("core.spawn-village.respawn-mode"));
    }

    @Test
    void rejectsNullScalarAndSectionAtSupportedPath() {
        YamlConfiguration nullConfig = new YamlConfiguration();
        nullConfig.set("core.spawn-village.mode", null);
        assertFalse(ServerSetupSnapshotReader.capture(nullConfig).contains("core.spawn-village.mode"));

        YamlConfiguration sectionConfig = new YamlConfiguration();
        sectionConfig.createSection("core.spawn-village.mode");
        assertThrows(IllegalStateException.class,
                () -> ServerSetupSnapshotReader.capture(sectionConfig));
    }

    @Test
    void rejectsNullConfigurationReference() {
        assertThrows(NullPointerException.class, () -> ServerSetupSnapshotReader.capture(null));
    }
}
