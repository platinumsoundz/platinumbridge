package com.platinum.config;

import org.bukkit.configuration.file.YamlConfiguration;
import org.junit.jupiter.api.Test;

import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

class ModuleConfigurationTest {

    private static final Map<String, Boolean> EXPECTED_MODULES = Map.ofEntries(
            Map.entry("profiles", true),
            Map.entry("abilities", true),
            Map.entry("combat", true),
            Map.entry("content", true),
            Map.entry("items", true),
            Map.entry("equipment-mastery", true),
            Map.entry("platform", true),
            Map.entry("ui", true),
            Map.entry("mob-profiles", true),
            Map.entry("mob-behaviours", true),
            Map.entry("audit", true),
            Map.entry("economy", true),
            Map.entry("shop", true),
            Map.entry("skills", true),
            Map.entry("character-build", true),
            Map.entry("professions", true),
            Map.entry("hud", true),
            Map.entry("admin", true),
            Map.entry("sleeves", false),
            Map.entry("placeholders", true),
            Map.entry("progression-gameplay", true),
            Map.entry("survival", true),
            Map.entry("movement-abilities", true),
            Map.entry("aerial-traversal", true),
            Map.entry("forge", true),
            Map.entry("trade", false),
            Map.entry("spawn-village", true),
            Map.entry("community", true),
            Map.entry("properties", true),
            Map.entry("quests", true),
            Map.entry("marketplace", true),
            Map.entry("adventure", true),
            Map.entry("vehicles", false),
            Map.entry("explorer", true),
            Map.entry("population", true)
    );

    @Test
    void everyRegisteredModuleHasAnExplicitDocumentedDefault() throws Exception {
        try (InputStream stream = getClass().getClassLoader().getResourceAsStream("config.yml")) {
            assertNotNull(stream, "config.yml must be present on the test classpath");
            YamlConfiguration config = new YamlConfiguration();
            config.loadFromString(new String(stream.readAllBytes(), StandardCharsets.UTF_8));

            for (Map.Entry<String, Boolean> expected : EXPECTED_MODULES.entrySet()) {
                String path = "core.modules." + expected.getKey() + ".enabled";
                assertTrue(config.contains(path), path + " must be explicit in config.yml");
                assertEquals(expected.getValue(), config.getBoolean(path), path + " default mismatch");
            }
        }
    }
}
