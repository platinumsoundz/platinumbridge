package com.platinum.core.shop;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.serializer.legacy.LegacyComponentSerializer;

import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.block.CreatureSpawner;
import org.bukkit.block.TileState;
import org.bukkit.entity.EntityType;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.event.block.BlockBurnEvent;
import org.bukkit.event.block.BlockExplodeEvent;
import org.bukkit.event.block.BlockPistonExtendEvent;
import org.bukkit.event.block.BlockPistonRetractEvent;
import org.bukkit.event.entity.EntityExplodeEvent;
import org.bukkit.block.Block;
import org.bukkit.event.block.BlockPlaceEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataType;
import com.platinum.Platinum;

import java.util.List;
import java.util.Set;

/**
 * Configures marketplace spawner items as real vanilla mob spawners.
 * Supported types are intentionally whitelisted to keep early economy balance
 * predictable; the resulting block uses Minecraft's native spawner engine.
 */
public final class NativeSpawnerService implements Listener {
    private static final Set<EntityType> ALLOWED_TYPES = Set.of(
            EntityType.ZOMBIE, EntityType.SKELETON, EntityType.SPIDER, EntityType.CREEPER);

    private final Platinum plugin;
    private final NamespacedKey itemTypeKey;
    private final NamespacedKey blockTypeKey;
    private final NamespacedKey ownerKey;

    public NativeSpawnerService(Platinum plugin) {
        this.plugin = plugin;
        this.itemTypeKey = com.platinum.core.persistence.PersistentDataKeys.key("spawner_type");
        this.blockTypeKey = com.platinum.core.persistence.PersistentDataKeys.key("platinum_spawner_type");
        this.ownerKey = com.platinum.core.persistence.PersistentDataKeys.key("platinum_spawner_owner");
    }

    private boolean isShopAdministrator(org.bukkit.entity.Player player) {
        return plugin.getCapabilityService() != null
                && plugin.getCapabilityService().allows(player, "admin.shop.manage");
    }

    @EventHandler(ignoreCancelled = true)
    public void onPlace(BlockPlaceEvent event) {
        ItemStack item = event.getItemInHand();
        if (item == null || !item.hasItemMeta()) return;
        String rawType = item.getItemMeta().getPersistentDataContainer()
                .get(itemTypeKey, PersistentDataType.STRING);
        if (rawType == null) return;

        EntityType type = parseAllowed(rawType);
        if (type == null || event.getBlockPlaced().getType() != Material.SPAWNER
                || !(event.getBlockPlaced().getState() instanceof CreatureSpawner spawner)) {
            event.setCancelled(true);
            event.getPlayer().sendMessage("§cThat Platinum spawner is invalid and cannot be placed.");
            return;
        }

        spawner.setSpawnedType(type);
        spawner.setDelay(Math.max(20, plugin.getConfig().getInt("core.shop.spawners.initial-delay-ticks", 200)));
        spawner.setMinSpawnDelay(Math.max(20,
                plugin.getConfig().getInt("core.shop.spawners.minimum-delay-ticks", 200)));
        spawner.setMaxSpawnDelay(Math.max(spawner.getMinSpawnDelay(),
                plugin.getConfig().getInt("core.shop.spawners.maximum-delay-ticks", 800)));
        spawner.setSpawnCount(Math.max(1, Math.min(8,
                plugin.getConfig().getInt("core.shop.spawners.spawn-count", 4))));
        spawner.setMaxNearbyEntities(Math.max(1, Math.min(32,
                plugin.getConfig().getInt("core.shop.spawners.max-nearby-entities", 6))));
        spawner.setRequiredPlayerRange(Math.max(1, Math.min(32,
                plugin.getConfig().getInt("core.shop.spawners.player-range", 16))));
        spawner.setSpawnRange(Math.max(1, Math.min(8,
                plugin.getConfig().getInt("core.shop.spawners.spawn-range", 4))));
        spawner.getPersistentDataContainer().set(blockTypeKey, PersistentDataType.STRING, type.name());
        spawner.getPersistentDataContainer().set(ownerKey, PersistentDataType.STRING,
                event.getPlayer().getUniqueId().toString());
        if (!spawner.update(true, false)) {
            event.setCancelled(true);
            event.getPlayer().sendMessage("§cThe spawner could not be configured. Try again.");
            return;
        }
        event.getPlayer().sendMessage("§aYour " + pretty(type) + " spawner is now active.");
    }

    @EventHandler(ignoreCancelled = true)
    public void onBreak(BlockBreakEvent event) {
        if (!(event.getBlock().getState() instanceof TileState state)) return;
        String rawType = state.getPersistentDataContainer()
                .get(blockTypeKey, PersistentDataType.STRING);
        if (rawType == null) return;
        EntityType type = parseAllowed(rawType);
        if (type == null) return;
        String owner = state.getPersistentDataContainer().get(ownerKey, PersistentDataType.STRING);
        if (!SpawnerOwnershipRules.canBreak(owner, event.getPlayer().getUniqueId(),
                isShopAdministrator(event.getPlayer()))) {
            event.setCancelled(true);
            event.getPlayer().sendMessage("§cYou cannot break another player's Platinum spawner.");
            return;
        }

        event.setDropItems(false);
        event.setExpToDrop(0);
        event.getBlock().getWorld().dropItemNaturally(event.getBlock().getLocation(), createItem(type));
        event.getPlayer().sendMessage("§7Your " + pretty(type) + " spawner has been reclaimed.");
    }


    @EventHandler(ignoreCancelled = true)
    public void onEntityExplode(EntityExplodeEvent event) {
        event.blockList().removeIf(this::isProtectedSpawner);
    }

    @EventHandler(ignoreCancelled = true)
    public void onBlockExplode(BlockExplodeEvent event) {
        event.blockList().removeIf(this::isProtectedSpawner);
    }

    @EventHandler(ignoreCancelled = true)
    public void onBurn(BlockBurnEvent event) {
        if (isProtectedSpawner(event.getBlock())) event.setCancelled(true);
    }

    @EventHandler(ignoreCancelled = true)
    public void onPistonExtend(BlockPistonExtendEvent event) {
        if (event.getBlocks().stream().anyMatch(this::isProtectedSpawner)) event.setCancelled(true);
    }

    @EventHandler(ignoreCancelled = true)
    public void onPistonRetract(BlockPistonRetractEvent event) {
        if (event.getBlocks().stream().anyMatch(this::isProtectedSpawner)) event.setCancelled(true);
    }

    private boolean isProtectedSpawner(Block block) {
        if (block.getType() != Material.SPAWNER || !(block.getState() instanceof TileState state)) return false;
        return state.getPersistentDataContainer().has(blockTypeKey, PersistentDataType.STRING);
    }

    private static Component legacyComponent(String text) {
        return LegacyComponentSerializer.legacySection().deserialize(text == null ? "" : text);
    }

    private ItemStack createItem(EntityType type) {
        ItemStack item = new ItemStack(Material.SPAWNER);
        ItemMeta meta = item.getItemMeta();
        meta.customName(legacyComponent("§6" + pretty(type) + " Spawner"));
        meta.lore(List.of(legacyComponent("§7Native Platinum mob spawner"),
                legacyComponent("§7Mob: §f" + type.name()), legacyComponent("§8Place to activate")));
        meta.getPersistentDataContainer().set(itemTypeKey, PersistentDataType.STRING, type.name());
        item.setItemMeta(meta);
        return item;
    }

    private EntityType parseAllowed(String value) {
        try {
            EntityType type = EntityType.valueOf(value.toUpperCase(java.util.Locale.ROOT));
            return ALLOWED_TYPES.contains(type) ? type : null;
        } catch (IllegalArgumentException invalid) {
            return null;
        }
    }

    private String pretty(EntityType type) {
        String value = type.name().toLowerCase(java.util.Locale.ROOT);
        return Character.toUpperCase(value.charAt(0)) + value.substring(1);
    }
}


/** Fail-closed ownership check for tagged Platinum spawners. */
final class SpawnerOwnershipRules {
    private SpawnerOwnershipRules() { }

    static boolean canBreak(String owner, java.util.UUID actor, boolean administrator) {
        if (administrator) return true;
        if (owner == null || owner.isBlank() || actor == null) return false;
        try {
            return java.util.UUID.fromString(owner).equals(actor);
        } catch (IllegalArgumentException invalid) {
            return false;
        }
    }
}
