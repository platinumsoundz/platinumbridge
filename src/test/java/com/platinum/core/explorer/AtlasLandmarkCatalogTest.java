package com.platinum.core.explorer;

import org.bukkit.configuration.file.YamlConfiguration;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class AtlasLandmarkCatalogTest {
    @Test
    void loadsConfiguredLandmarksAndFiltersByWorldAndProfile() {
        YamlConfiguration yaml = new YamlConfiguration();
        yaml.set("landmarks", java.util.List.of(java.util.Map.of(
                "world", "platinum", "profile", "platinum", "id", "spawn-village",
                "name", "Spawn Village", "x", 10, "y", 64, "z", 10, "radius", 12)));
        AtlasLandmarkCatalog catalog = AtlasLandmarkCatalog.load(yaml);

        assertEquals(1, catalog.size());
        assertEquals("Spawn Village", catalog.inWorld("platinum", "platinum").get(0).displayName());
        assertTrue(catalog.inWorld("legacy", "legacy").isEmpty());
    }

    @Test
    void rejectsDuplicateIdsWithinTheSameWorldAndProfile() {
        YamlConfiguration yaml = new YamlConfiguration();
        java.util.Map<String, Object> first = java.util.Map.of(
                "world", "platinum", "profile", "platinum", "id", "ruins",
                "x", 0, "y", 64, "z", 0);
        java.util.Map<String, Object> second = java.util.Map.of(
                "world", "PLATINUM", "profile", "PLATINUM", "id", "RUINS",
                "x", 100, "y", 64, "z", 100);
        yaml.set("landmarks", java.util.List.of(first, second));

        assertThrows(IllegalArgumentException.class, () -> AtlasLandmarkCatalog.load(yaml));
    }

    @Test
    void rejectsOversizedCatalogue() {
        YamlConfiguration yaml = new YamlConfiguration();
        java.util.List<java.util.Map<String, Object>> entries = new java.util.ArrayList<>();
        for (int i = 0; i <= AtlasLandmarkCatalog.MAXIMUM_LANDMARKS; i++) {
            entries.add(java.util.Map.of("world", "world", "id", "id-" + i,
                    "x", 0, "y", 64, "z", 0));
        }
        yaml.set("landmarks", entries);
        assertThrows(IllegalArgumentException.class, () -> AtlasLandmarkCatalog.load(yaml));
    }
}
