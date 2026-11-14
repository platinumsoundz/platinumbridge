package com.platinum.menu;

import org.bukkit.configuration.file.YamlConfiguration;
import org.junit.jupiter.api.Test;

import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class MenuItemSafetyRulesTest {

    @Test
    void allowsHandSwapWhenNeitherHandContainsTheAccessItem() {
        assertFalse(MenuItemSafetyRules.blocksHandSwap(false, false));
    }

    @Test
    void blocksMovingAccessItemFromMainHandToOffhand() {
        assertTrue(MenuItemSafetyRules.blocksHandSwap(true, false));
    }

    @Test
    void blocksMovingAccessItemFromOffhandToMainHand() {
        assertTrue(MenuItemSafetyRules.blocksHandSwap(false, true));
    }

    @Test
    void blocksSwapWhenBothHandsContainAccessItems() {
        assertTrue(MenuItemSafetyRules.blocksHandSwap(true, true));
    }
    @Test
    void playerMenuCommandsShareTheSinglePlatinumCorePluginNamespace() {
        try (InputStream descriptor = getClass().getClassLoader().getResourceAsStream("plugin.yml")) {
            assertNotNull(descriptor, "plugin.yml must be packaged in the test classpath");
            var plugin = YamlConfiguration.loadConfiguration(
                    new InputStreamReader(descriptor, StandardCharsets.UTF_8));

            assertEquals("platinum-core", plugin.getString("name"));
            assertNotNull(plugin.getConfigurationSection("commands.platinum"));
            assertNotNull(plugin.getConfigurationSection("commands.menu"));
        } catch (Exception failure) {
            fail("Could not read the plugin command descriptor", failure);
        }
    }

}
