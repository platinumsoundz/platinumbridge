package com.platinum.command;

import org.bukkit.configuration.file.YamlConfiguration;
import org.junit.jupiter.api.Test;

import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;

import static org.junit.jupiter.api.Assertions.*;

class PlayerMenuCommandContractTest {

    @Test
    void menuUsesOnePluginCommandWithMenuAsItsShortAlias() {
        try (InputStream descriptor = getClass().getClassLoader().getResourceAsStream("plugin.yml")) {
            assertNotNull(descriptor, "plugin.yml must be packaged in the test classpath");
            var plugin = YamlConfiguration.loadConfiguration(
                    new InputStreamReader(descriptor, StandardCharsets.UTF_8));

            assertEquals("platinum-core", plugin.getString("name"));
            assertNotNull(plugin.getConfigurationSection("commands.platinum"));
            assertTrue(plugin.getStringList("commands.platinum.aliases").contains("menu"));
            assertNull(plugin.getConfigurationSection("commands.menu"),
                    "The menu must not be registered as a second plugin command.");
        } catch (Exception failure) {
            fail("Could not read the plugin command descriptor", failure);
        }
    }
}
