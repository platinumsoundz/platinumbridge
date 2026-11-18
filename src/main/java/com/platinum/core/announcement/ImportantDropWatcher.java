package com.platinum.core.announcement;

import com.platinum.Platinum;
import com.platinum.core.module.ModuleContext;
import com.platinum.core.persistence.PersistentDataKeys;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.World;
import org.bukkit.entity.Item;
import org.bukkit.entity.Monster;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityDeathEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.persistence.PersistentDataType;

import java.util.List;
import java.util.UUID;

/** Announces configured high-value mob drops only if they remain on the ground. */
public final class ImportantDropWatcher implements Listener {
    private final Platinum plugin;
    private final ModuleContext context;
    private final NamespacedKey watchKey;
    private final NamespacedKey announcedKey;
    private final NamespacedKey rankKey;

    public ImportantDropWatcher(Platinum plugin, ModuleContext context) {
        this.plugin = plugin;
        this.context = context;
        watchKey = PersistentDataKeys.key("important_drop_watch");
        announcedKey = PersistentDataKeys.key("important_drop_announced");
        rankKey = PersistentDataKeys.key("mob_rank");
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onMobDeath(EntityDeathEvent event) {
        var entity = event.getEntity();
        String rank = entity.getPersistentDataContainer().get(rankKey, PersistentDataType.STRING);
        if (!plugin.getConfig().getBoolean("core.announcements.enabled", false)
                || !plugin.getConfig().getBoolean(
                        "core.announcements.categories.important-drops.enabled", true)
                || (!(entity instanceof Monster) && !isVanillaBoss(entity.getType())
                        && !"boss".equalsIgnoreCase(rank))) return;
        List<String> configured = plugin.getConfig().getStringList(
                "core.announcements.categories.important-drops.materials");
        List<ItemStack> expected = event.getDrops().stream()
                .filter(drop -> drop != null && !drop.getType().isAir())
                .filter(drop -> ImportantDropRules.isConfigured(drop.getType(), configured))
                .map(ItemStack::clone)
                .toList();
        if (expected.isEmpty()) return;

        World world = event.getEntity().getWorld();
        Location deathLocation = event.getEntity().getLocation().clone();
        java.util.Set<UUID> preExistingItems = world.getNearbyEntities(
                        deathLocation, 3.0D, 3.0D, 3.0D).stream()
                .filter(nearbyEntity -> nearbyEntity instanceof Item)
                .map(org.bukkit.entity.Entity::getUniqueId)
                .collect(java.util.stream.Collectors.toSet());
        long delaySeconds = plugin.getConfig().getLong(
                "core.announcements.categories.important-drops.delay-seconds",
                ImportantDropRules.DEFAULT_DELAY_SECONDS);
        long delayTicks = ImportantDropRules.delayTicks(delaySeconds);
        context.runTaskLater(
                () -> markSpawnedDrops(world, deathLocation, expected, preExistingItems, delayTicks), 1L);
    }

    private void markSpawnedDrops(World world, Location deathLocation,
                                  List<ItemStack> expected, java.util.Set<UUID> preExistingItems,
                                  long delayTicks) {
        if (world == null || deathLocation.getWorld() == null
                || !world.getUID().equals(deathLocation.getWorld().getUID())) return;
        List<Item> candidates = world.getNearbyEntities(deathLocation, 3.0D, 3.0D, 3.0D).stream()
                .filter(entity -> entity instanceof Item)
                .map(entity -> (Item) entity)
                .filter(item -> item.isValid() && !item.isDead()
                        && !preExistingItems.contains(item.getUniqueId())
                        && !item.getPersistentDataContainer().has(watchKey, PersistentDataType.STRING))
                .toList();
        for (ItemStack expectedDrop : expected) {
            Item candidate = candidates.stream()
                    .filter(item -> item.isValid() && !item.isDead()
                            && !item.getPersistentDataContainer().has(watchKey, PersistentDataType.STRING)
                            && item.getItemStack().isSimilar(expectedDrop))
                    .min(java.util.Comparator.comparingDouble(
                            item -> item.getLocation().distanceSquared(deathLocation)))
                    .orElse(null);
            if (candidate == null) continue;
            String token = UUID.randomUUID().toString();
            candidate.getPersistentDataContainer().set(watchKey, PersistentDataType.STRING, token);
            context.runTaskLater(() -> announceIfUnclaimed(candidate, token), delayTicks);
        }
    }

    private void announceIfUnclaimed(Item item, String token) {
        if (item == null || !item.isValid() || item.isDead()) return;
        var data = item.getPersistentDataContainer();
        if (!token.equals(data.get(watchKey, PersistentDataType.STRING))
                || data.has(announcedKey, PersistentDataType.BYTE)) return;
        ItemStack stack = item.getItemStack();
        Material material = stack.getType();
        data.set(announcedKey, PersistentDataType.BYTE, (byte) 1);
        Location location = item.getLocation();
        String worldName = location.getWorld() == null ? "unknown world" : location.getWorld().getName();
        String message = "Unclaimed important drop: " + stack.getAmount() + "x "
                + material.name().replace('_', ' ') + " remains at "
                + worldName + " (" + location.getBlockX() + ", "
                + location.getBlockY() + ", " + location.getBlockZ() + ").";
        if (location.getWorld() != null) {
            plugin.getAnnouncementService().announceWorld(
                    "important-drops", material.name().toLowerCase(java.util.Locale.ROOT),
                    WorldAnnouncementService.Importance.HIGH, message, location.getWorld());
        }
    }

    private static boolean isVanillaBoss(org.bukkit.entity.EntityType type) {
        return type == org.bukkit.entity.EntityType.ENDER_DRAGON
                || type == org.bukkit.entity.EntityType.WITHER
                || type == org.bukkit.entity.EntityType.WARDEN
                || type == org.bukkit.entity.EntityType.ELDER_GUARDIAN;
    }
}
