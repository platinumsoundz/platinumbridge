package com.platinum.core.profile;

import com.platinum.Platinum;
import com.platinum.core.module.ModuleState;
import org.bukkit.GameMode;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.attribute.Attribute;
import org.bukkit.attribute.AttributeInstance;
import org.bukkit.attribute.AttributeModifier;
import org.bukkit.block.Block;
import org.bukkit.block.data.Ageable;
import org.bukkit.entity.Item;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.BlockDropItemEvent;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerQuitEvent;

import java.util.concurrent.ThreadLocalRandom;

/** Applies the bounded mining, health and gathering stats through native Paper gameplay events. */
final class CharacterBuildGameplayEffects implements Listener, AutoCloseable {
    private final Platinum plugin;
    private final NamespacedKey miningModifierKey;
    private final NamespacedKey healthModifierKey;
    private boolean attributeFailureLogged;

    CharacterBuildGameplayEffects(Platinum plugin) {
        this.plugin = java.util.Objects.requireNonNull(plugin, "plugin");
        this.miningModifierKey = new NamespacedKey(plugin, "character_mining_speed");
        this.healthModifierKey = new NamespacedKey(plugin, "character_max_health");
    }

    void refreshOnlinePlayers() {
        for (Player player : plugin.getServer().getOnlinePlayers()) refresh(player);
    }

    @EventHandler
    public void onJoin(PlayerJoinEvent event) { refresh(event.getPlayer()); }

    @EventHandler
    public void onQuit(PlayerQuitEvent event) { removeModifiers(event.getPlayer()); }

    private void refresh(Player player) {
        PlayerProfile profile = featureEnabled() ? profile(player) : null;
        CharacterStatProvider.Snapshot stats = profile == null ? null : stats(profile);
        refreshMiningSpeed(player, stats);
        refreshMaximumHealth(player, stats);
    }

    private void refreshMiningSpeed(Player player, CharacterStatProvider.Snapshot stats) {
        AttributeInstance attribute = player.getAttribute(Attribute.BLOCK_BREAK_SPEED);
        if (attribute == null) return;
        if (stats == null) {
            attribute.removeModifier(miningModifierKey);
            return;
        }
        double multiplier = CharacterBuildGameplayRules.miningSpeedMultiplier(stats.valueOrBase("mining_speed"));
        double bonus = multiplier - 1.0D;
        AttributeModifier current = attribute.getModifier(miningModifierKey);
        if (bonus <= 0.0D) {
            attribute.removeModifier(miningModifierKey);
            return;
        }
        if (current != null && current.getOperation() == AttributeModifier.Operation.ADD_SCALAR
                && Math.abs(current.getAmount() - bonus) < 1.0E-9D) return;
        attribute.removeModifier(miningModifierKey);
        try {
            attribute.addTransientModifier(new AttributeModifier(
                    miningModifierKey, bonus, AttributeModifier.Operation.ADD_SCALAR));
        } catch (RuntimeException failure) {
            logAttributeFailure("Mining Speed", failure);
        }
    }

    private void refreshMaximumHealth(Player player, CharacterStatProvider.Snapshot stats) {
        AttributeInstance attribute = player.getAttribute(Attribute.MAX_HEALTH);
        if (attribute == null) return;
        double bonus = stats == null ? 0.0D
                : CharacterBuildGameplayRules.maximumHealthBonus(stats.valueOrBase("health"));
        AttributeModifier current = attribute.getModifier(healthModifierKey);
        if (bonus <= 0.0D) {
            attribute.removeModifier(healthModifierKey);
            clampCurrentHealth(player, attribute.getValue());
            return;
        }
        if (current != null && current.getOperation() == AttributeModifier.Operation.ADD_NUMBER
                && Math.abs(current.getAmount() - bonus) < 1.0E-9D) {
            clampCurrentHealth(player, attribute.getValue());
            return;
        }
        attribute.removeModifier(healthModifierKey);
        try {
            attribute.addTransientModifier(new AttributeModifier(
                    healthModifierKey, bonus, AttributeModifier.Operation.ADD_NUMBER));
        } catch (RuntimeException failure) {
            logAttributeFailure("Maximum Health", failure);
        }
        clampCurrentHealth(player, attribute.getValue());
    }

    private static void clampCurrentHealth(Player player, double maximum) {
        double next = CharacterBuildGameplayRules.currentHealthAfterMaximumChange(player.getHealth(), maximum);
        if (next < player.getHealth()) player.setHealth(next);
    }

    private void removeModifiers(Player player) {
        AttributeInstance mining = player.getAttribute(Attribute.BLOCK_BREAK_SPEED);
        if (mining != null) mining.removeModifier(miningModifierKey);
        AttributeInstance health = player.getAttribute(Attribute.MAX_HEALTH);
        if (health != null) {
            health.removeModifier(healthModifierKey);
            clampCurrentHealth(player, health.getValue());
        }
    }

    private void logAttributeFailure(String label, RuntimeException failure) {
        if (!attributeFailureLogged) {
            attributeFailureLogged = true;
            plugin.getLogger().warning("[Character] " + label
                    + " could not be applied through the Paper attribute: " + failure.getMessage());
        }
    }

    private boolean featureEnabled() {
        var registry = plugin.getModuleRegistry();
        return registry != null && registry.stateOf("character-build") == ModuleState.ENABLED
                && registry.isFeatureEnabled("character-build.gameplay");
    }

    private PlayerProfile profile(Player player) {
        try {
            return plugin.getPlayerProfileModule().profiles().get(player.getUniqueId()).orElse(null);
        } catch (RuntimeException unavailable) {
            return null;
        }
    }

    private CharacterStatProvider.Snapshot stats(PlayerProfile profile) {
        try {
            if (profile == null || plugin.getCharacterBuildModule() == null) return null;
            return plugin.getCharacterBuildModule().statProvider().snapshot(profile, true);
        } catch (RuntimeException unavailable) {
            return null;
        }
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onNaturalResourceDrop(BlockDropItemEvent event) {
        if (!featureEnabled()) return;
        Player player = event.getPlayer();
        if (player.getGameMode() == GameMode.CREATIVE || player.getGameMode() == GameMode.SPECTATOR) return;
        Material material = event.getBlockState().getType();
        if (!isYieldEligible(material, event.getBlockState().getBlockData())) return;
        // Silk Touch turns the resource block itself into the drop. Do not multiply
        // that block item, which would duplicate ore/log/leaf blocks instead of yield.
        if (player.getInventory().getItemInMainHand().containsEnchantment(
                org.bukkit.enchantments.Enchantment.SILK_TOUCH)) return;
        Block block = event.getBlockState().getBlock();
        if (plugin.getResourceBlockProvenanceService().isMarked(block)) return;

        PlayerProfile profile = profile(player);
        CharacterStatProvider.Snapshot stats = stats(profile);
        if (stats == null || profile == null || plugin.getCharacterBuildModule() == null) return;
        boolean ore = isOre(material);
        boolean deepSurvey = ore && plugin.getCharacterBuildModule().service()
                .hasEntitlement(profile, "passive:deep-survey");
        if (ore && !deepSurvey) return;
        double multiplier = CharacterBuildGameplayRules.gatheringYieldMultiplier(
                stats.valueOrBase("gathering_yield"), ore, deepSurvey);
        for (Item drop : event.getItems()) {
            if (drop == null || drop.isDead()) continue;
            var stack = drop.getItemStack();
            int amount = stack.getAmount();
            int increased = CharacterBuildGameplayRules.increasedDropAmount(
                    amount, multiplier, ThreadLocalRandom.current().nextDouble(), stack.getMaxStackSize());
            if (increased > amount) {
                stack.setAmount(increased);
                drop.setItemStack(stack);
            }
        }
    }

    private static boolean isYieldEligible(Material material, org.bukkit.block.data.BlockData data) {
        String name = material.name();
        if (isOre(material)) return true;
        if (name.endsWith("_LOG") || name.endsWith("_WOOD") || name.endsWith("_STEM")
                || name.endsWith("_HYPHAE") || name.endsWith("_LEAVES")
                || name.equals("BAMBOO") || name.equals("BAMBOO_BLOCK")) return true;
        return data instanceof Ageable ageable && ageable.getAge() >= ageable.getMaximumAge()
                && (name.contains("WHEAT") || name.contains("CARROT") || name.contains("POTATO")
                || name.contains("BEETROOT") || name.contains("NETHER_WART")
                || name.contains("COCOA") || name.contains("SWEET_BERRY"));
    }

    private static boolean isOre(Material material) {
        return material.name().endsWith("_ORE") || material == Material.ANCIENT_DEBRIS;
    }

    @Override
    public void close() {
        for (Player player : plugin.getServer().getOnlinePlayers()) removeModifiers(player);
    }
}
