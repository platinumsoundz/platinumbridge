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

/** Applies the bounded mining and gathering stats through native Paper gameplay events. */
final class CharacterBuildGameplayEffects implements Listener, AutoCloseable {
    private final Platinum plugin;
    private final NamespacedKey miningModifierKey;
    private boolean attributeFailureLogged;

    CharacterBuildGameplayEffects(Platinum plugin) {
        this.plugin = java.util.Objects.requireNonNull(plugin, "plugin");
        this.miningModifierKey = new NamespacedKey(plugin, "character_mining_speed");
    }

    void refreshOnlinePlayers() {
        for (Player player : plugin.getServer().getOnlinePlayers()) refresh(player);
    }

    @EventHandler
    public void onJoin(PlayerJoinEvent event) { refresh(event.getPlayer()); }

    @EventHandler
    public void onQuit(PlayerQuitEvent event) { removeMiningModifier(event.getPlayer()); }

    private void refresh(Player player) {
        AttributeInstance attribute = player.getAttribute(Attribute.BLOCK_BREAK_SPEED);
        if (attribute == null) return;
        if (!featureEnabled()) {
            attribute.removeModifier(miningModifierKey);
            return;
        }
        CharacterStatProvider.Snapshot stats = stats(player);
        if (stats == null) {
            attribute.removeModifier(miningModifierKey);
            return;
        }
        double multiplier = CharacterBuildGameplayRules.miningSpeedMultiplier(stats.valueOrBase("mining_speed"));
        double bonus = multiplier - 1.0D;
        if (bonus <= 0.0D) {
            attribute.removeModifier(miningModifierKey);
            return;
        }
        AttributeModifier current = attribute.getModifier(miningModifierKey);
        if (current != null && current.getOperation() == AttributeModifier.Operation.ADD_SCALAR
                && Math.abs(current.getAmount() - bonus) < 1.0E-9D) return;
        attribute.removeModifier(miningModifierKey);
        try {
            attribute.addTransientModifier(new AttributeModifier(
                    miningModifierKey, bonus, AttributeModifier.Operation.ADD_SCALAR));
        } catch (RuntimeException failure) {
            if (!attributeFailureLogged) {
                attributeFailureLogged = true;
                plugin.getLogger().warning("[Character] Mining Speed could not be applied through the Paper attribute: "
                        + failure.getMessage());
            }
        }
    }

    private void removeMiningModifier(Player player) {
        AttributeInstance attribute = player.getAttribute(Attribute.BLOCK_BREAK_SPEED);
        if (attribute != null) attribute.removeModifier(miningModifierKey);
    }

    private boolean featureEnabled() {
        var registry = plugin.getModuleRegistry();
        return registry != null && registry.stateOf("character-build") == ModuleState.ENABLED
                && registry.isFeatureEnabled("character-build.gameplay");
    }

    private CharacterStatProvider.Snapshot stats(Player player) {
        try {
            PlayerProfile profile = plugin.getPlayerProfileModule().profiles()
                    .get(player.getUniqueId()).orElse(null);
            if (profile == null || plugin.getCharacterBuildModule() == null) return null;
            return plugin.getCharacterBuildModule().statProvider().snapshot(profile, true);
        } catch (RuntimeException unavailable) { return null; }
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onNaturalResourceDrop(BlockDropItemEvent event) {
        if (!featureEnabled()) return;
        Player player = event.getPlayer();
        if (player.getGameMode() == GameMode.CREATIVE || player.getGameMode() == GameMode.SPECTATOR) return;
        Block block = event.getBlockState().getBlock();
        if (!isYieldEligible(event.getBlockState().getType(), event.getBlockState().getBlockData())) return;
        if (plugin.getResourceBlockProvenanceService().isMarked(block)) return;
        CharacterStatProvider.Snapshot stats = stats(player);
        if (stats == null) return;
        double multiplier = stats.valueOrBase("gathering_yield");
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
        if (name.endsWith("_LOG") || name.endsWith("_WOOD") || name.endsWith("_STEM")
                || name.endsWith("_HYPHAE") || name.endsWith("_LEAVES")
                || name.equals("BAMBOO") || name.equals("BAMBOO_BLOCK")) return true;
        return data instanceof Ageable ageable && ageable.getAge() >= ageable.getMaximumAge()
                && (name.contains("WHEAT") || name.contains("CARROT") || name.contains("POTATO")
                || name.contains("BEETROOT") || name.contains("NETHER_WART")
                || name.contains("COCOA") || name.contains("SWEET_BERRY"));
    }

    @Override
    public void close() {
        for (Player player : plugin.getServer().getOnlinePlayers()) removeMiningModifier(player);
    }
}
