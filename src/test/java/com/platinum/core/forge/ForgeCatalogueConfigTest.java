package com.platinum.core.forge;

import org.bukkit.Material;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.InvalidConfigurationException;
import org.bukkit.configuration.file.YamlConfiguration;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import com.platinum.test.MockBukkitExtension;

import java.io.IOException;
import java.io.InputStream;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

@ExtendWith(MockBukkitExtension.class)
class ForgeCatalogueConfigTest {

    private YamlConfiguration loadConfig() throws IOException, InvalidConfigurationException {
        try (InputStream stream = getClass().getClassLoader().getResourceAsStream("config.yml")) {
            assertNotNull(stream, "main config.yml must be available to tests");
            YamlConfiguration yaml = new YamlConfiguration();
            yaml.loadFromString(new String(stream.readAllBytes(), StandardCharsets.UTF_8));
            return yaml;
        }
    }

    @Test
    void starterPathsArePresentButNotPlayerEnabled() throws Exception {
        ConfigurationSection forge = loadConfig().getConfigurationSection("core.forge");
        assertNotNull(forge);
        assertFalse(forge.getBoolean("enabled", true),
                "the Forge must remain gated until the transaction and menu flow are complete");

        ConfigurationSection upgrades = forge.getConfigurationSection("upgrades");
        assertNotNull(upgrades);
        assertEquals(3, upgrades.getKeys(false).size());

        for (String id : upgrades.getKeys(false)) {
            ConfigurationSection upgrade = upgrades.getConfigurationSection(id);
            assertNotNull(upgrade, id);
            assertFalse(upgrade.getBoolean("enabled", true), id + " must remain a blueprint for now");
        }
    }

    @Test
    void everyStarterPathHasValidMaterialsAndASequentialTier() throws Exception {
        ConfigurationSection upgrades = loadConfig().getConfigurationSection("core.forge.upgrades");
        assertNotNull(upgrades);

        for (String id : upgrades.getKeys(false)) {
            ConfigurationSection section = upgrades.getConfigurationSection(id);
            assertNotNull(section, id);
            assertEquals(section.getInt("from-tier") + 1, section.getInt("to-tier"), id);

            ConfigurationSection ingredients = section.getConfigurationSection("ingredients");
            assertNotNull(ingredients, id + " needs ingredients");
            Map<String, Integer> costs = new LinkedHashMap<>();
            for (String materialName : ingredients.getKeys(false)) {
                Material material = Material.matchMaterial(materialName);
                assertNotNull(material, id + " contains unknown material " + materialName);
                assertTrue(material.isItem(), id + " ingredient must be an item");
                int amount = ingredients.getInt(materialName);
                assertTrue(amount > 0, id + " ingredient amount must be positive");
                costs.put(material.name(), amount);
            }

            assertDoesNotThrow(() -> new ForgeUpgradeDefinition(
                    id,
                    section.getString("path"),
                    section.getInt("from-tier"),
                    section.getInt("to-tier"),
                    section.getString("display-name"),
                    ForgeUpgradeDefinition.Category.valueOf(
                            section.getString("category").toUpperCase(Locale.ROOT)),
                    ForgeUpgradeDefinition.Rarity.valueOf(
                            section.getString("rarity").toUpperCase(Locale.ROOT)),
                    section.getString("required-skill", ""),
                    section.getInt("required-skill-level"),
                    new BigDecimal(section.getString("currency-cost")),
                    section.getLong("experience-cost"),
                    costs,
                    section.getBoolean("enabled")
            ), id);
        }
    }
}
