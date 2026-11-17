package com.platinum.core.shop;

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
import java.util.HashSet;
import java.util.Locale;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

/** Guards the shipped marketplace catalogue against invalid YAML and item data. */
@ExtendWith(MockBukkitExtension.class)
class MarketplaceCatalogueTest {

    private YamlConfiguration loadConfig() throws IOException, InvalidConfigurationException {
        try (InputStream stream = getClass().getClassLoader().getResourceAsStream("config.yml")) {
            assertNotNull(stream, "main config.yml must be available to tests");
            YamlConfiguration yaml = new YamlConfiguration();
            yaml.loadFromString(new String(stream.readAllBytes(), StandardCharsets.UTF_8));
            return yaml;
        }
    }

    @Test
    void catalogueContainsTheExpandedEightCategoryRange() throws Exception {
        ConfigurationSection products = loadConfig().getConfigurationSection("core.shop.products");
        assertNotNull(products, "core.shop.products must exist");
        assertTrue(products.getKeys(false).size() >= 100,
                "the reference marketplace catalogue should contain at least 100 products");

        Set<String> categories = new HashSet<>();
        for (String id : products.getKeys(false)) {
            ConfigurationSection product = products.getConfigurationSection(id);
            assertNotNull(product, "product " + id + " must be a configuration section");
            categories.add(product.getString("category", "misc").toLowerCase(Locale.ROOT));
        }
        assertEquals(Set.of("blocks", "food", "ores", "weapons", "redstone", "misc", "nether", "spawners"),
                categories);
    }

    @Test
    void missingVanillaItemsReceiveCategorisedIndividualPrices() {
        Set<String> allowedCategories = Set.of("blocks", "food", "ores", "weapons", "armor", "tools",
                "redstone", "misc", "nether", "spawners");
        int eligibleItems = 0;
        Set<BigDecimal> distinctPrices = new HashSet<>();
        for (Material material : Material.values()) {
            if (!ShopCatalogueDefaults.isEligible(material)) continue;
            eligibleItems++;
            assertTrue(allowedCategories.contains(ShopCatalogueDefaults.category(material)),
                    material + " must map to one of the existing shop categories");
            BigDecimal buy = ShopCatalogueDefaults.buyPrice(material);
            BigDecimal sell = ShopCatalogueDefaults.sellPrice(material, new BigDecimal("0.20"));
            assertTrue(buy.signum() > 0, material + " must have a positive buy price");
            assertTrue(sell.signum() >= 0 && sell.compareTo(buy) < 0,
                    material + " must have a lower sell-back value");
            distinctPrices.add(buy);
        }
        assertTrue(eligibleItems > 200, "the automatic catalogue should cover the broad vanilla item range");
        assertTrue(distinctPrices.size() > 5, "prices must vary by item value and rarity");
        assertFalse(ShopCatalogueDefaults.isEligible(Material.COMMAND_BLOCK));
        assertFalse(ShopCatalogueDefaults.isEligible(Material.BARRIER));
        assertFalse(ShopCatalogueDefaults.isEligible(Material.SPAWNER));
    }

    @Test
    void catalogueAutoIncludesVanillaItemsByDefault() throws Exception {
        var config = loadConfig();
        assertTrue(config.getBoolean("core.shop.catalogue.auto-include-vanilla-items"));
        assertEquals(0, new BigDecimal(config.getString("core.shop.catalogue.default-sell-ratio"))
                .compareTo(new BigDecimal("0.20")));
    }

    @Test
    void everyProductHasValidMaterialQuantityAndPrices() throws Exception {
        ConfigurationSection products = loadConfig().getConfigurationSection("core.shop.products");
        assertNotNull(products);

        for (String id : products.getKeys(false)) {
            ConfigurationSection product = products.getConfigurationSection(id);
            assertNotNull(product, "product " + id);
            Material material = Material.matchMaterial(product.getString("material", ""));
            assertNotNull(material, id + " has an unknown material");
            assertTrue(material.isItem(), id + " material must be an item");

            int amount = product.getInt("amount", 1);
            assertTrue(amount >= 1 && amount <= material.getMaxStackSize(),
                    id + " amount exceeds the material stack limit");

            BigDecimal buy = new BigDecimal(product.getString("price", "0"));
            BigDecimal sell = new BigDecimal(product.getString("sell-price", "0"));
            assertTrue(buy.signum() > 0, id + " buy price must be positive");
            assertTrue(sell.signum() >= 0 && sell.compareTo(buy) <= 0,
                    id + " sell price must be between zero and buy price");

            String spawnerType = product.getString("spawner-type", "").trim();
            if (!spawnerType.isEmpty()) {
                assertEquals(Material.SPAWNER, material, id + " must use SPAWNER material");
                assertTrue(Set.of("ZOMBIE", "SKELETON", "SPIDER", "CREEPER")
                        .contains(spawnerType.toUpperCase(Locale.ROOT)), id + " has unsupported spawner type");
                assertEquals(0, sell.compareTo(BigDecimal.ZERO), id + " spawners must not be resellable");
            }
        }
    }
}
