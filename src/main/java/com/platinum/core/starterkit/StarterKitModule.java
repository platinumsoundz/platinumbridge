package com.platinum.core.starterkit;

import com.platinum.core.module.FeatureRegistry;
import com.platinum.core.module.ModuleContext;
import com.platinum.core.module.PlatinumModule;
import net.kyori.adventure.text.Component;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.inventory.meta.PotionMeta;
import org.bukkit.potion.PotionType;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.plugin.java.JavaPlugin;

import java.io.File;
import java.io.IOException;
import java.util.Map;

/**
 * One-time, server-wide starter item grants.
 *
 * Each item is independently configurable. Grants are persisted per player and
 * item; a PDC marker on the item makes recovery safe if the ledger save fails
 * after the inventory insertion. Full inventories leave the grant pending.
 */
public final class StarterKitModule implements PlatinumModule, Listener {
    private record StarterItem(String id, String configPath, Material fallback) { }

    private static final Map<String, StarterItem> ITEMS = Map.of(
            "map", new StarterItem("map", "core.starter-kit.items.map", Material.MAP),
            "spyglass", new StarterItem("spyglass", "core.starter-kit.items.spyglass", Material.SPYGLASS),
            "water-bottle", new StarterItem("water-bottle", "core.starter-kit.items.water-bottle", Material.POTION)
    );

    private JavaPlugin plugin;
    private YamlConfiguration grants;
    private File grantsFile;
    private NamespacedKey starterItemKey;

    @Override public String id() { return "starter-kit"; }
    @Override public String displayName() { return "Platinum Starter Kit"; }

    @Override
    public java.util.List<FeatureRegistry.Definition> features() {
        return java.util.List.of(
                new FeatureRegistry.Definition("starter-kit.map",
                        "core.starter-kit.items.map.enabled", java.util.List.of(), true),
                new FeatureRegistry.Definition("starter-kit.spyglass",
                        "core.starter-kit.items.spyglass.enabled", java.util.List.of(), true),
                new FeatureRegistry.Definition("starter-kit.water-bottle",
                        "core.starter-kit.items.water-bottle.enabled", java.util.List.of(), true)
        );
    }

    @Override public java.util.List<String> dependencies() { return java.util.List.of(); }

    @Override
    public void enable(ModuleContext context) throws IOException {
        if (context.storageScope().isTest()) {
            context.markBlocked("Starter-kit delivery remains disabled in Test Mode until player inventories, item ownership and join/recovery effects are isolated.");
            return;
        }
        plugin = context.plugin();
        if (!plugin.getConfig().getBoolean("core.starter-kit.enabled", true)) return;

        grantsFile = new File(plugin.getDataFolder(), "starter-kit-grants.yml");
        if (!grantsFile.exists()) {
            File parent = grantsFile.getParentFile();
            if (parent != null && !parent.exists() && !parent.mkdirs()) {
                throw new IOException("Could not create starter-kit data directory.");
            }
            if (!grantsFile.createNewFile()) {
                throw new IOException("Could not create starter-kit grant ledger.");
            }
        }
        grants = YamlConfiguration.loadConfiguration(grantsFile);
        starterItemKey = new NamespacedKey(plugin, "starter_kit_item");
        context.registerListener(this);

        // Also cover players already online during a plugin reload.
        for (Player player : Bukkit.getOnlinePlayers()) {
            grantConfiguredItems(player);
        }
    }

    @EventHandler
    public void onPlayerJoin(PlayerJoinEvent event) {
        grantConfiguredItems(event.getPlayer());
    }

    private void grantConfiguredItems(Player player) {
        if (player == null || !player.isOnline() || grants == null) return;
        boolean receivedAny = false;

        for (StarterItem definition : ITEMS.values()) {
            if (!plugin.getConfig().getBoolean(definition.configPath() + ".enabled", true)) continue;

            String grantPath = "players." + player.getUniqueId() + "." + definition.id();
            if (grants.getBoolean(grantPath, false)) continue;

            // Recover a grant if the item was inserted but the ledger save failed.
            if (hasMarkedItem(player, definition.id())) {
                grants.set(grantPath, true);
                saveLedger(player);
                continue;
            }

            String materialName = plugin.getConfig().getString(
                    definition.configPath() + ".material", definition.fallback().name());
            Material material = Material.matchMaterial(materialName == null
                    ? definition.fallback().name() : materialName);
            if (material == null || !material.isItem()) {
                plugin.getLogger().warning("[Starter Kit] Invalid material for "
                        + definition.id() + "; grant remains pending.");
                continue;
            }
            int amount = 1; // Keep each grant atomic so a full inventory cannot cause partial duplicate grants.

            ItemStack item = new ItemStack(material, amount);
            ItemMeta meta = item.getItemMeta();
            if ("water-bottle".equals(definition.id()) && meta instanceof PotionMeta potionMeta) {
                // The thirst system recognises clean vanilla water by its explicit base potion type.
                potionMeta.setBasePotionType(PotionType.WATER);
            }
            meta.getPersistentDataContainer().set(
                    starterItemKey, PersistentDataType.STRING, definition.id());
            item.setItemMeta(meta);

            Map<Integer, ItemStack> leftovers = player.getInventory().addItem(item);
            if (!leftovers.isEmpty()) {
                // Never drop items on the ground or overwrite existing inventory.
                continue;
            }

            grants.set(grantPath, true);
            saveLedger(player);
            receivedAny = true;
        }

        if (receivedAny) {
            player.sendMessage(Component.text("Your Platinum starter items have been added."));
        }
    }

    private boolean hasMarkedItem(Player player, String itemId) {
        for (ItemStack item : player.getInventory().getContents()) {
            if (item == null || !item.hasItemMeta()) continue;
            String marker = item.getItemMeta().getPersistentDataContainer()
                    .get(starterItemKey, PersistentDataType.STRING);
            if (itemId.equals(marker)) return true;
        }
        return false;
    }

    private void saveLedger(Player player) {
        try {
            grants.save(grantsFile);
        } catch (IOException failure) {
            plugin.getLogger().severe("[Starter Kit] Could not save grant ledger for "
                    + player.getUniqueId() + ". Item marker will prevent a duplicate on next join. "
                    + failure.getMessage());
        }
    }
}
