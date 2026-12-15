package com.platinum.core.item;

import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.Registry;
import org.bukkit.entity.Player;
import org.bukkit.entity.Projectile;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.event.block.BlockPlaceEvent;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.event.entity.EntityShootBowEvent;
import org.bukkit.event.player.PlayerItemDamageEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.plugin.java.JavaPlugin;

import java.util.Locale;
import java.util.UUID;
import java.util.concurrent.ThreadLocalRandom;

/**
 * Per-item mastery. Progress lives on the item itself, so it survives
 * relogging, containers, anvil renames and player-to-player transfers.
 */
public final class EquipmentMasteryService implements Listener {
    public enum Category { PICKAXE, AXE, SHOVEL, HOE, SWORD, BOW, CROSSBOW, ARMOUR }

    public record Progress(Category category, int level, long experience, long nextLevelAt) { }

    private final JavaPlugin plugin;
    private final NamespacedKey instanceKey;
    private final NamespacedKey experienceKey;
    private final NamespacedKey levelKey;
    private final NamespacedKey projectileDamageBonusKey;

    public EquipmentMasteryService(JavaPlugin plugin) {
        this.plugin = plugin;
        instanceKey = new NamespacedKey(plugin, "equipment_mastery_id");
        experienceKey = new NamespacedKey(plugin, "equipment_mastery_xp");
        levelKey = new NamespacedKey(plugin, "equipment_mastery_level");
        projectileDamageBonusKey = new NamespacedKey(plugin, "equipment_mastery_projectile_bonus");
    }

    public boolean enabled() {
        return plugin.getConfig().getBoolean("core.equipment.mastery.enabled", true);
    }

    public Progress progress(ItemStack item) {
        Category category = category(item);
        if (category == null || !item.hasItemMeta()) return null;
        var data = item.getItemMeta().getPersistentDataContainer();
        long xp = Math.max(0L, data.getOrDefault(experienceKey, PersistentDataType.LONG, 0L));
        int maximum = maximumLevel();
        int level = levelForExperience(xp, baseXp(), incrementXp(), maximum);
        long next = totalXpForLevel(level + 1, baseXp(), incrementXp(), maximum);
        return new Progress(category, level, xp, next);
    }

    public static double boundedBonus(int level, double perLevel, double maximum) {
        if (!Double.isFinite(perLevel) || !Double.isFinite(maximum)) return 0.0D;
        return Math.min(Math.max(0.0D, maximum), Math.max(0, level) * Math.max(0.0D, perLevel));
    }

    public double progressPercent(Progress progress) {
        if (progress == null) return 0.0D;
        if (progress.level() >= maximumLevel()) return 100.0D;
        long levelStart = totalXpForLevel(progress.level(), baseXp(), incrementXp(), maximumLevel());
        long required = progress.nextLevelAt() - levelStart;
        if (required <= 0L) return 100.0D;
        long earned = Math.max(0L, progress.experience() - levelStart);
        return Math.min(100.0D, earned * 100.0D / required);
    }

    public double weaponDamageBonus(Progress progress) {
        if (progress == null || progress.level() < 2
                || (progress.category() != Category.SWORD && progress.category() != Category.AXE)) return 0.0D;
        return boundedBonus(progress.level() - 1,
                plugin.getConfig().getDouble("core.equipment.mastery.weapon-damage-per-level", 0.005D),
                plugin.getConfig().getDouble("core.equipment.mastery.maximum-weapon-damage-bonus", 0.10D));
    }

    public double projectileDamageBonus(Progress progress) {
        if (progress == null || progress.level() < 2
                || (progress.category() != Category.BOW && progress.category() != Category.CROSSBOW)) return 0.0D;
        return boundedBonus(progress.level() - 1,
                plugin.getConfig().getDouble("core.equipment.mastery.projectile-damage-per-level", 0.005D),
                plugin.getConfig().getDouble("core.equipment.mastery.maximum-projectile-damage-bonus", 0.10D));
    }

    public double armourDamageReduction(Progress progress) {
        if (progress == null || progress.category() != Category.ARMOUR) return 0.0D;
        return boundedBonus(progress.level(),
                plugin.getConfig().getDouble("core.equipment.mastery.armour-reduction-per-level", 0.001D),
                plugin.getConfig().getDouble("core.equipment.mastery.maximum-armour-reduction-per-piece", 0.02D));
    }

    public double miningExperienceBonus(Progress progress) {
        if (progress == null || progress.category() != Category.PICKAXE) return 0.0D;
        return boundedBonus(progress.level(),
                plugin.getConfig().getDouble("core.equipment.mastery.mining-experience-per-level", 0.01D),
                plugin.getConfig().getDouble("core.equipment.mastery.maximum-mining-experience-bonus", 0.20D));
    }

    public double durabilitySaveChance(Progress progress) {
        if (progress == null || progress.level() < 5) return 0.0D;
        return boundedBonus(progress.level(),
                plugin.getConfig().getDouble("core.equipment.mastery.durability-save-chance-per-level", 0.02D),
                plugin.getConfig().getDouble("core.equipment.mastery.maximum-durability-save-chance", 0.50D));
    }

    public static Category category(ItemStack item) {
        if (item == null || item.getType().isAir()) return null;
        String name = item.getType().name();
        if (name.endsWith("_PICKAXE")) return Category.PICKAXE;
        if (name.endsWith("_AXE")) return Category.AXE;
        if (name.endsWith("_SHOVEL")) return Category.SHOVEL;
        if (name.endsWith("_HOE")) return Category.HOE;
        if (name.endsWith("_SWORD")) return Category.SWORD;
        if (item.getType() == Material.BOW) return Category.BOW;
        if (item.getType() == Material.CROSSBOW) return Category.CROSSBOW;
        if (name.endsWith("_HELMET") || name.endsWith("_CHESTPLATE")
                || name.endsWith("_LEGGINGS") || name.endsWith("_BOOTS")
                || item.getType() == Material.TURTLE_HELMET || item.getType() == Material.ELYTRA) {
            return Category.ARMOUR;
        }
        return null;
    }

    public static long totalXpForLevel(int targetLevel, long base, long increment, int maximum) {
        int target = Math.max(1, Math.min(maximum, targetLevel));
        long total = 0L;
        for (int level = 1; level < target; level++) {
            total = Math.addExact(total, Math.addExact(base, Math.multiplyExact(level - 1L, increment)));
        }
        return total;
    }

    public static int levelForExperience(long experience, long base, long increment, int maximum) {
        long remaining = Math.max(0L, experience);
        int level = 1;
        while (level < maximum) {
            long required = Math.addExact(base, Math.multiplyExact(level - 1L, increment));
            if (remaining < required) break;
            remaining -= required;
            level++;
        }
        return level;
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onBlockBreak(BlockBreakEvent event) {
        if (!enabled() || event.getPlayer().getGameMode() == org.bukkit.GameMode.CREATIVE
                || event.getPlayer().getGameMode() == org.bukkit.GameMode.SPECTATOR) return;
        if (isPlayerPlaced(event.getBlock())) return;
        ItemStack tool = event.getPlayer().getInventory().getItemInMainHand();
        Category category = category(tool);
        if (category != null && category != Category.SWORD && category != Category.BOW
                && category != Category.CROSSBOW && category != Category.ARMOUR
                && suitableForBlock(category, event.getBlock().getType())) {
            award(tool, 1L, event.getPlayer(), category, -1);
            if (category == Category.PICKAXE && event.getExpToDrop() > 0) {
                double bonus = miningExperienceBonus(progress(tool));
                int extra = (int) Math.floor(event.getExpToDrop() * bonus);
                if (extra > 0) event.setExpToDrop(event.getExpToDrop() + extra);
            }
        }
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void clearPlacedBlockMarker(BlockBreakEvent event) {
        event.getBlock().getChunk().getPersistentDataContainer().remove(placedBlockKey(event.getBlock()));
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onBlockPlace(BlockPlaceEvent event) {
        if (!enabled()) return;
        org.bukkit.block.Block block = event.getBlockPlaced();
        block.getChunk().getPersistentDataContainer().set(
                placedBlockKey(block), PersistentDataType.BYTE, (byte) 1);
    }

    private NamespacedKey placedBlockKey(org.bukkit.block.Block block) {
        return new NamespacedKey(plugin, "placed_" + (block.getX() & 15)
                + "_" + block.getY() + "_" + (block.getZ() & 15));
    }

    private boolean isPlayerPlaced(org.bukkit.block.Block block) {
        return block.getChunk().getPersistentDataContainer()
                .has(placedBlockKey(block), PersistentDataType.BYTE);
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onWeaponDamage(EntityDamageByEntityEvent event) {
        if (!enabled() || !(event.getDamager() instanceof Player player)) return;
        ItemStack weapon = player.getInventory().getItemInMainHand();
        Category category = category(weapon);
        if (category != Category.SWORD && category != Category.AXE) return;
        Progress progress = progress(weapon);
        if (progress == null || progress.level() < 2) return;
        event.setDamage(event.getDamage() * (1.0D + weaponDamageBonus(progress)));
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onMeleeHit(EntityDamageByEntityEvent event) {
        if (!enabled() || event.getFinalDamage() <= 0.0D) return;
        if (event.getDamager() instanceof Player player) {
            ItemStack weapon = player.getInventory().getItemInMainHand();
            Category category = category(weapon);
            if (category == Category.SWORD || category == Category.AXE) {
                award(weapon, 2L, player, category, -1);
            }
        }
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onBowShot(EntityShootBowEvent event) {
        if (!enabled() || !(event.getEntity() instanceof Player player)) return;
        org.bukkit.inventory.EquipmentSlot hand = event.getHand();
        ItemStack weapon = hand == org.bukkit.inventory.EquipmentSlot.OFF_HAND
                ? player.getInventory().getItemInOffHand()
                : player.getInventory().getItemInMainHand();
        Category category = category(weapon);
        if (category == Category.BOW || category == Category.CROSSBOW) {
            award(weapon, 2L, player, category,
                    hand == org.bukkit.inventory.EquipmentSlot.OFF_HAND ? -2 : -1);
            double bonus = projectileDamageBonus(progress(weapon));
            if (bonus > 0.0D && event.getProjectile() instanceof Projectile projectile) {
                projectile.getPersistentDataContainer().set(
                        projectileDamageBonusKey, PersistentDataType.DOUBLE, bonus);
            }
        }
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onProjectileDamage(EntityDamageByEntityEvent event) {
        if (!enabled() || !(event.getDamager() instanceof Projectile projectile)) return;
        Double bonus = projectile.getPersistentDataContainer().get(
                projectileDamageBonusKey, PersistentDataType.DOUBLE);
        if (bonus == null || !Double.isFinite(bonus) || bonus <= 0.0D) return;
        double maximum = Math.max(0.0D, plugin.getConfig().getDouble(
                "core.equipment.mastery.maximum-projectile-damage-bonus", 0.10D));
        event.setDamage(event.getDamage() * (1.0D + Math.min(maximum, bonus)));
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onArmourMitigation(EntityDamageEvent event) {
        if (!enabled() || !(event.getEntity() instanceof Player player) || event.getFinalDamage() <= 0.0D) return;
        double reduction = 0.0D;
        for (ItemStack armour : player.getInventory().getArmorContents()) {
            Progress progress = progress(armour);
            if (progress != null && progress.category() == Category.ARMOUR) {
                reduction += armourDamageReduction(progress);
            }
        }
        reduction = Math.min(Math.max(0.0D, plugin.getConfig().getDouble(
                "core.equipment.mastery.maximum-armour-reduction-total", 0.08D)), reduction);
        if (reduction > 0.0D) event.setDamage(event.getDamage() * (1.0D - reduction));
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onArmourUse(EntityDamageEvent event) {
        if (!enabled() || !(event.getEntity() instanceof Player player) || event.getFinalDamage() <= 0.0D) return;
        ItemStack[] armour = player.getInventory().getArmorContents();
        for (int slot = 0; slot < armour.length; slot++) {
            if (category(armour[slot]) == Category.ARMOUR) {
                award(armour[slot], 1L, player, Category.ARMOUR, slot);
            }
        }
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onDurabilityUse(PlayerItemDamageEvent event) {
        if (!enabled() || event.getDamage() <= 0) return;
        Progress progress = progress(event.getItem());
        if (progress == null || progress.level() < 5) return;
        double chance = durabilitySaveChance(progress);
        if (ThreadLocalRandom.current().nextDouble() < chance) {
            event.setDamage(Math.max(0, event.getDamage() - 1));
        }
    }

    private void award(ItemStack item, long amount, Player player, Category expected, int armourSlot) {
        if (item == null || item.getAmount() != 1 || category(item) != expected || amount <= 0L) return;
        ItemMeta meta = item.getItemMeta();
        if (meta == null) return;
        var data = meta.getPersistentDataContainer();
        if (!data.has(instanceKey, PersistentDataType.STRING)) {
            data.set(instanceKey, PersistentDataType.STRING, UUID.randomUUID().toString());
        }
        long beforeXp = Math.max(0L, data.getOrDefault(experienceKey, PersistentDataType.LONG, 0L));
        long afterXp;
        try {
            afterXp = Math.addExact(beforeXp, amount);
        } catch (ArithmeticException overflow) {
            return;
        }
        int beforeLevel = levelForExperience(beforeXp, baseXp(), incrementXp(), maximumLevel());
        int afterLevel = levelForExperience(afterXp, baseXp(), incrementXp(), maximumLevel());
        data.set(experienceKey, PersistentDataType.LONG, afterXp);
        data.set(levelKey, PersistentDataType.INTEGER, afterLevel);
        item.setItemMeta(meta);
        if (afterLevel > beforeLevel) {
            for (int level = beforeLevel + 1; level <= afterLevel; level++) {
                if (level == 5) unlockEnchantment(item, expected, 5);
                if (level == 10) unlockEnchantment(item, expected, 10);
            }
            player.sendMessage("§6Equipment mastery increased! §e" + expected.name().toLowerCase(Locale.ROOT)
                    + " §7reached level §a" + afterLevel + "§7.");
        }
        persistItem(player, item, armourSlot);
    }

    private static void persistItem(Player player, ItemStack updated, int armourSlot) {
        if (armourSlot >= 0) {
            ItemStack[] armour = player.getInventory().getArmorContents();
            if (armourSlot < armour.length) {
                armour[armourSlot] = updated;
                player.getInventory().setArmorContents(armour);
            }
        } else if (armourSlot == -2) {
            player.getInventory().setItemInOffHand(updated);
        } else {
            player.getInventory().setItemInMainHand(updated);
        }
    }

    private void unlockEnchantment(ItemStack item, Category category, int milestone) {
        String enchantmentId = switch (category) {
            case PICKAXE, AXE, SHOVEL, HOE -> milestone == 5 ? "efficiency" : "unbreaking";
            case SWORD -> milestone == 5 ? "sharpness" : "unbreaking";
            case BOW -> milestone == 5 ? "power" : "unbreaking";
            case CROSSBOW -> milestone == 5 ? "quick_charge" : "unbreaking";
            case ARMOUR -> milestone == 5 ? "protection" : "unbreaking";
        };
        var enchantment = Registry.ENCHANTMENT.get(NamespacedKey.minecraft(enchantmentId));
        if (enchantment == null || !enchantment.canEnchantItem(item)) return;
        ItemMeta meta = item.getItemMeta();
        if (meta == null || meta.hasEnchant(enchantment)) return;
        boolean conflict = meta.getEnchants().keySet().stream()
                .anyMatch(existing -> existing.conflictsWith(enchantment) || enchantment.conflictsWith(existing));
        if (conflict) return;
        meta.addEnchant(enchantment, Math.min(1, enchantment.getMaxLevel()), false);
        item.setItemMeta(meta);
    }

    private static boolean suitableForBlock(Category category, Material material) {
        String name = material.name();
        return switch (category) {
            case PICKAXE -> name.contains("ORE") || name.contains("STONE") || name.contains("DEEPSLATE")
                    || name.contains("NETHERRACK") || name.contains("END_STONE") || name.contains("TUFF")
                    || name.contains("OBSIDIAN") || name.contains("GRANITE") || name.contains("DIORITE")
                    || name.contains("ANDESITE") || name.contains("COBBLE") || name.contains("BRICK");
            case AXE -> name.endsWith("_LOG") || name.endsWith("_WOOD") || name.endsWith("_STEM")
                    || name.endsWith("_HYPHAE") || name.endsWith("_PLANKS") || name.endsWith("_MUSHROOM_BLOCK");
            case SHOVEL -> name.contains("DIRT") || name.contains("SAND") || name.contains("GRAVEL")
                    || name.contains("SNOW") || name.contains("CLAY") || name.contains("SOUL_SOIL")
                    || name.contains("SOUL_SAND") || name.equals("GRASS_BLOCK") || name.equals("MUD");
            case HOE -> name.endsWith("_LEAVES") || name.contains("WHEAT") || name.contains("CARROTS")
                    || name.contains("POTATOES") || name.contains("BEETROOT") || name.contains("MELON")
                    || name.contains("PUMPKIN") || name.contains("NETHER_WART") || name.contains("COCOA");
            default -> false;
        };
    }

    private long baseXp() {
        return Math.max(1L, Math.min(1_000_000L, plugin.getConfig().getLong("core.equipment.mastery.base-xp-per-level", 100L)));
    }

    private long incrementXp() {
        return Math.max(0L, Math.min(1_000_000L, plugin.getConfig().getLong("core.equipment.mastery.increment-per-level", 50L)));
    }

    public int maximumLevel() {
        return Math.max(1, Math.min(100, plugin.getConfig().getInt("core.equipment.mastery.maximum-level", 20)));
    }
}
