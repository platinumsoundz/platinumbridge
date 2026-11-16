package com.platinum.core.forge;

import com.platinum.core.module.ModuleContext;
import com.platinum.core.module.PlatinumModule;
import org.bukkit.Material;
import org.bukkit.configuration.ConfigurationSection;

import java.math.BigDecimal;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;

/**
 * Loads and validates the native Forge catalogue and owns its transaction service.
 * Player-facing upgrade definitions remain individually gated by configuration.
 */
public final class ForgeModule implements PlatinumModule {

    private ForgeUpgradeRegistry registry;
    private ForgeTransactionService transactions;
    private boolean enabled;

    @Override
    public String id() {
        return "forge";
    }

    @Override
    public java.util.List<String> dependencies() {
        return java.util.List.of("profiles", "economy", "items", "audit", "skills");
    }

    @Override
    public String displayName() {
        return "Platinum Forge";
    }

    @Override
    public java.util.List<com.platinum.core.module.FeatureRegistry.Definition> features() {
        return java.util.List.of(
                new com.platinum.core.module.FeatureRegistry.Definition(
                        "forge.core", "core.forge.enabled", java.util.List.of(), false),
                new com.platinum.core.module.FeatureRegistry.Definition(
                        "forge.upgrade.platinum-sword-temper",
                        "core.forge.upgrades.platinum_sword_temper.enabled", java.util.List.of("forge.core"), false),
                new com.platinum.core.module.FeatureRegistry.Definition(
                        "forge.upgrade.leather-survival-treatment",
                        "core.forge.upgrades.leather_survival_treatment.enabled", java.util.List.of("forge.core"), false),
                new com.platinum.core.module.FeatureRegistry.Definition(
                        "forge.upgrade.wooden-pickaxe-reinforcement",
                        "core.forge.upgrades.wooden_pickaxe_reinforcement.enabled", java.util.List.of("forge.core"), false)
        );
    }

    @Override
    public void enable(ModuleContext context) {
        registry = new ForgeUpgradeRegistry();
        if (context.storageScope().isTest()) {
            enabled = false;
            context.plugin().getLogger().warning("[Forge] Disabled in Test Mode until profile, wallet, inventory, item identity and compensation state are fully isolated.");
            return;
        }
        transactions = new ForgeTransactionService(
                (com.platinum.Platinum) context.plugin(), context.storageScope());
        enabled = context.isFeatureEnabled("forge.core");
        ConfigurationSection upgrades = context.plugin().getConfig()
                .getConfigurationSection("core.forge.upgrades");
        if (upgrades == null) {
            return;
        }

        for (String id : upgrades.getKeys(false)) {
            ConfigurationSection section = upgrades.getConfigurationSection(id);
            if (section == null) {
                throw new IllegalArgumentException("Forge upgrade '" + id + "' must be a section.");
            }
            Map<String, Integer> ingredients = new LinkedHashMap<>();
            ConfigurationSection ingredientSection = section.getConfigurationSection("ingredients");
            if (ingredientSection != null) {
                for (String materialName : ingredientSection.getKeys(false)) {
                    Material material = Material.matchMaterial(materialName);
                    if (material == null || !material.isItem()) {
                        throw new IllegalArgumentException("Unknown Forge ingredient material: " + materialName);
                    }
                    ingredients.put(material.name(), ingredientSection.getInt(materialName));
                }
            }

            ForgeUpgradeDefinition definition = new ForgeUpgradeDefinition(
                    id,
                    section.getString("path", ""),
                    section.getInt("from-tier", 0),
                    section.getInt("to-tier", 1),
                    section.getString("display-name", ""),
                    ForgeUpgradeDefinition.Category.valueOf(
                            section.getString("category", "TOOL").toUpperCase(Locale.ROOT)),
                    ForgeUpgradeDefinition.Rarity.valueOf(
                            section.getString("rarity", "COMMON").toUpperCase(Locale.ROOT)),
                    section.getString("required-skill", ""),
                    section.getInt("required-skill-level", 0),
                    new BigDecimal(section.getString("currency-cost", "0.00")),
                    section.getLong("experience-cost", 0L),
                    ingredients,
                    context.isFeatureEnabled("forge.upgrade." + id.replace('_', '-'))
            );
            registry.register(definition);
        }
        context.plugin().getLogger().info("[Forge] Loaded " + registry.size()
                + " upgrade definitions; interaction enabled=" + enabled + ".");
    }

    public ForgeUpgradeRegistry registry() {
        if (registry == null) {
            throw new IllegalStateException("Forge module is not enabled.");
        }
        return registry;
    }

    public ForgeTransactionService transactions() {
        if (transactions == null) {
            throw new IllegalStateException("Forge transaction service is not enabled.");
        }
        return transactions;
    }

    public boolean enabled() {
        return enabled;
    }
}
