package com.platinum.core.item;

import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.Bukkit;
import io.papermc.paper.registry.RegistryKey;
import org.bukkit.entity.Player;
import org.bukkit.entity.Projectile;
import org.bukkit.entity.Monster;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.EntityType;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.event.block.BlockPlaceEvent;
import org.bukkit.event.block.BlockFormEvent;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.event.entity.EntityShootBowEvent;
import org.bukkit.event.entity.CreatureSpawnEvent;
import org.bukkit.event.player.PlayerItemDamageEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.plugin.java.JavaPlugin;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ThreadLocalRandom;

/**
 * Per-item mastery. Progress lives on the item itself, so it survives
 * relogging, containers, anvil renames and player-to-player transfers.
 */
public final class EquipmentMasteryService implements Listener {
    public enum Category { PICKAXE, AXE, SHOVEL, HOE, SWORD, BOW, CROSSBOW, ARMOUR }

    public record Progress(Category category, int level, long experience, long nextLevelAt) { }
    public record RewardChoice(String enchantmentId, String displayName) { }
    private enum ItemLocation { MAIN_HAND, OFF_HAND, STORAGE, ARMOUR }
    private record HeldWeapon(ItemStack item, ItemLocation location, int slot) { }

    private final JavaPlugin plugin;
    private final NamespacedKey instanceKey;
    private final NamespacedKey experienceKey;
    private final NamespacedKey levelKey;
    private final NamespacedKey projectileDamageBonusKey;
    private final NamespacedKey projectileInstanceKey;
    private final NamespacedKey projectileAwardedKey;
    private final NamespacedKey combatClaimsKey;
    private final NamespacedKey noMasteryXpKey;
    private final NamespacedKey rewardFiveKey;
    private final NamespacedKey rewardTenKey;
    private final NamespacedKey mobRankKey;
    private final NamespacedKey mobLevelKey;
    private final NamespacedKey contentIdentityKey;
    private final NamespacedKey mobEquipmentRankKey;
    private boolean markerCleanupFailureLogged;

    public EquipmentMasteryService(JavaPlugin plugin) {
        this.plugin = plugin;
        instanceKey = com.platinum.core.persistence.PersistentDataKeys.key("equipment_mastery_id");
        experienceKey = com.platinum.core.persistence.PersistentDataKeys.key("equipment_mastery_xp");
        levelKey = com.platinum.core.persistence.PersistentDataKeys.key("equipment_mastery_level");
        projectileDamageBonusKey = com.platinum.core.persistence.PersistentDataKeys.key("equipment_mastery_projectile_bonus");
        projectileInstanceKey = com.platinum.core.persistence.PersistentDataKeys.key("equipment_mastery_projectile_item");
        projectileAwardedKey = com.platinum.core.persistence.PersistentDataKeys.key("equipment_mastery_projectile_awarded");
        combatClaimsKey = com.platinum.core.persistence.PersistentDataKeys.key("equipment_mastery_combat_claims");
        noMasteryXpKey = com.platinum.core.persistence.PersistentDataKeys.key("equipment_mastery_no_xp");
        rewardFiveKey = com.platinum.core.persistence.PersistentDataKeys.key("equipment_mastery_reward_5");
        rewardTenKey = com.platinum.core.persistence.PersistentDataKeys.key("equipment_mastery_reward_10");
        mobRankKey = com.platinum.core.persistence.PersistentDataKeys.key("mob_rank");
        mobLevelKey = com.platinum.core.persistence.PersistentDataKeys.key("mob_level");
        contentIdentityKey = com.platinum.core.persistence.PersistentDataKeys.key("content_id");
        mobEquipmentRankKey = com.platinum.core.persistence.PersistentDataKeys.key("mob_equipment_rank");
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

    public boolean hasRewardChoiceAvailable(ItemStack item, int milestone) {
        if (item == null || item.getAmount() != 1 || (milestone != 5 && milestone != 10)) return false;
        Progress progress = progress(item);
        if (progress == null || progress.level() < milestone) return false;
        return selectedReward(item, milestone) == null;
    }

    public List<RewardChoice> rewardChoices(ItemStack item, int milestone) {
        if (!hasRewardChoiceAvailable(item, milestone)) return List.of();
        List<RewardChoice> choices = new ArrayList<>();
        ItemMeta meta = item.getItemMeta();
        var registry = io.papermc.paper.registry.RegistryAccess.registryAccess()
                .getRegistry(RegistryKey.ENCHANTMENT);
        for (String id : rewardOptionIds(category(item), item.getType(), milestone)) {
            var enchantment = registry.get(NamespacedKey.minecraft(id));
            if (enchantment == null || !enchantment.canEnchantItem(item) || meta.hasEnchant(enchantment)) continue;
            boolean conflict = meta.getEnchants().keySet().stream()
                    .anyMatch(existing -> existing.conflictsWith(enchantment)
                            || enchantment.conflictsWith(existing));
            if (!conflict) choices.add(new RewardChoice(id, id.replace('_', ' ')));
        }
        return List.copyOf(choices);
    }

    public boolean chooseReward(ItemStack item, int milestone, String enchantmentId) {
        if (enchantmentId == null || enchantmentId.isBlank()) return false;
        String requested = enchantmentId.trim().toLowerCase(Locale.ROOT);
        RewardChoice choice = rewardChoices(item, milestone).stream()
                .filter(candidate -> candidate.enchantmentId().equals(requested))
                .findFirst().orElse(null);
        if (choice == null) return false;
        var enchantment = io.papermc.paper.registry.RegistryAccess.registryAccess()
                .getRegistry(RegistryKey.ENCHANTMENT).get(NamespacedKey.minecraft(choice.enchantmentId()));
        if (enchantment == null) return false;
        ItemMeta meta = item.getItemMeta();
        if (meta == null) return false;
        meta.addEnchant(enchantment, 1, false);
        meta.getPersistentDataContainer().set(rewardKey(milestone),
                PersistentDataType.STRING, choice.enchantmentId());
        item.setItemMeta(meta);
        return true;
    }

    public String selectedReward(ItemStack item, int milestone) {
        if (item == null || !item.hasItemMeta() || (milestone != 5 && milestone != 10)) return null;
        Progress currentProgress = progress(item);
        if (currentProgress == null || currentProgress.level() < milestone) return null;
        String stored = item.getItemMeta().getPersistentDataContainer()
                .get(rewardKey(milestone), PersistentDataType.STRING);
        if (stored != null) return stored;
        // Preserve items that earned the former automatic milestone enchantments
        // before the choice-based reward system was introduced.
        Category itemCategory = category(item);
        if (itemCategory == null) return null;
        String legacy = milestone == 10 ? "unbreaking" : switch (itemCategory) {
            case PICKAXE, AXE, SHOVEL, HOE -> "efficiency";
            case SWORD -> "sharpness";
            case BOW -> "power";
            case CROSSBOW -> "quick_charge";
            case ARMOUR -> "protection";
        };
        if (legacy == null) return null;
        return item.getEnchantments().keySet().stream()
                .anyMatch(enchantment -> enchantment.getKey().getKey().equals(legacy)) ? legacy : null;
    }

    public static List<String> rewardOptionIds(Category category, Material material, int milestone) {
        if (category == null || material == null) return List.of();
        if (milestone == 5) {
            return switch (category) {
                case PICKAXE, SHOVEL, HOE -> List.of("efficiency", "unbreaking");
                case AXE -> List.of("efficiency", "sharpness");
                case SWORD -> List.of("sharpness", "smite");
                case BOW -> List.of("power", "punch");
                case CROSSBOW -> List.of("quick_charge", "piercing");
                case ARMOUR -> material == Material.ELYTRA
                        ? List.of("unbreaking", "mending")
                        : material.name().endsWith("_BOOTS")
                        ? List.of("feather_falling", "protection")
                        : List.of("protection", "projectile_protection");
            };
        }
        if (milestone == 10) {
            return switch (category) {
                case PICKAXE, SHOVEL, HOE, AXE -> List.of("fortune", "silk_touch");
                case SWORD -> List.of("looting", "fire_aspect");
                case BOW -> List.of("flame", "infinity");
                case CROSSBOW -> List.of("multishot", "quick_charge");
                case ARMOUR -> {
                    String name = material.name();
                    if (name.endsWith("_BOOTS")) yield List.of("depth_strider", "soul_speed");
                    if (name.endsWith("_HELMET") || material == Material.TURTLE_HELMET) {
                        yield List.of("respiration", "aqua_affinity");
                    }
                    if (name.endsWith("_LEGGINGS")) yield List.of("swift_sneak", "thorns");
                    if (material == Material.ELYTRA) yield List.of("unbreaking", "mending");
                    yield List.of("thorns", "blast_protection");
                }
            };
        }
        return List.of();
    }

    private NamespacedKey rewardKey(int milestone) {
        return milestone == 5 ? rewardFiveKey : rewardTenKey;
    }

    public double weaponDamageBonus(ItemStack item, Progress progress) {
        double maximum = plugin.getConfig().getDouble(
                "core.equipment.mastery.maximum-weapon-damage-bonus", 0.10D);
        return EquipmentMasteryCombatRules.boundedNonNegative(weaponDamageBonus(progress)
                * itemUpgradeMultiplier(item, "mastery.damage_multiplier"), maximum);
    }

    public double projectileDamageBonus(ItemStack item, Progress progress) {
        double maximum = plugin.getConfig().getDouble(
                "core.equipment.mastery.maximum-projectile-damage-bonus", 0.10D);
        return EquipmentMasteryCombatRules.boundedNonNegative(projectileDamageBonus(progress)
                * itemUpgradeMultiplier(item, "mastery.projectile_multiplier"), maximum);
    }

    public double armourDamageReduction(ItemStack item, Progress progress) {
        double maximum = plugin.getConfig().getDouble(
                "core.equipment.mastery.maximum-armour-reduction-per-piece", 0.02D);
        return EquipmentMasteryCombatRules.boundedNonNegative(armourDamageReduction(progress)
                * itemUpgradeMultiplier(item, "mastery.defence_multiplier"), maximum);
    }

    public double miningExperienceBonus(ItemStack item, Progress progress) {
        double maximum = plugin.getConfig().getDouble(
                "core.equipment.mastery.maximum-mining-experience-bonus", 0.20D);
        return EquipmentMasteryCombatRules.boundedNonNegative(miningExperienceBonus(progress)
                * itemUpgradeMultiplier(item, "mastery.mining_multiplier"), maximum);
    }

    public double durabilitySaveChance(ItemStack item, Progress progress) {
        double maximum = plugin.getConfig().getDouble(
                "core.equipment.mastery.maximum-durability-save-chance", 0.50D);
        return EquipmentMasteryCombatRules.boundedNonNegative(durabilitySaveChance(progress)
                * itemUpgradeMultiplier(item, "mastery.durability_multiplier"), maximum);
    }

    private double itemUpgradeMultiplier(ItemStack item, String attributeKey) {
        if (item == null || !item.hasItemMeta()) return 1.0D;
        java.util.Set<String> tags = java.util.Set.of();
        java.util.Map<String, Double> attributes = java.util.Map.of();
        if (plugin instanceof com.platinum.Platinum platinum
                && platinum.getContentModule() != null) {
            String contentId = item.getItemMeta().getPersistentDataContainer()
                    .get(contentIdentityKey, PersistentDataType.STRING);
            if (contentId != null) {
                try {
                    var definition = platinum.getContentModule().registry()
                            .find(com.platinum.core.content.ContentId.parse(contentId)).orElse(null);
                    if (definition != null) {
                        tags = definition.tags();
                        attributes = definition.attributes();
                    }
                } catch (IllegalArgumentException | IllegalStateException ignored) {
                    // Invalid metadata or an unavailable content registry uses neutral modifiers.
                }
            }
        }
        String mobRank = item.getItemMeta().getPersistentDataContainer()
                .get(mobEquipmentRankKey, PersistentDataType.STRING);
        return ItemRarityRules.combinedMultiplier(tags, attributes, attributeKey, mobRank);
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
        int safeMaximum = Math.max(1, Math.min(100, maximum));
        long safeBase = Math.max(1L, Math.min(1_000_000L, base));
        long safeIncrement = Math.max(0L, Math.min(1_000_000L, increment));
        int target = Math.max(1, Math.min(safeMaximum, targetLevel));
        long total = 0L;
        for (int level = 1; level < target; level++) {
            total = Math.addExact(total,
                    Math.addExact(safeBase, Math.multiplyExact(level - 1L, safeIncrement)));
        }
        return total;
    }

    public static int levelForExperience(long experience, long base, long increment, int maximum) {
        int safeMaximum = Math.max(1, Math.min(100, maximum));
        long safeBase = Math.max(1L, Math.min(1_000_000L, base));
        long safeIncrement = Math.max(0L, Math.min(1_000_000L, increment));
        long remaining = Math.max(0L, experience);
        int level = 1;
        while (level < safeMaximum) {
            long required = Math.addExact(safeBase,
                    Math.multiplyExact(level - 1L, safeIncrement));
            if (remaining < required) break;
            remaining -= required;
            level++;
        }
        return level;
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onBlockBreak(BlockBreakEvent event) {
        if (!eligibleMasteryBlockBreak(event)) return;
        ItemStack tool = event.getPlayer().getInventory().getItemInMainHand();
        Category category = category(tool);
        if (category == Category.PICKAXE && event.getExpToDrop() > 0) {
            double bonus = miningExperienceBonus(tool, progress(tool));
            int extra = (int) Math.floor(event.getExpToDrop() * bonus);
            if (extra > 0) event.setExpToDrop(event.getExpToDrop() + extra);
        }
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void awardBlockBreakMastery(BlockBreakEvent event) {
        if (!eligibleMasteryBlockBreak(event)) return;
        ItemStack tool = event.getPlayer().getInventory().getItemInMainHand();
        Category category = category(tool);
        if (category != null && suitableForBlock(category, event.getBlock().getType())) {
            award(tool, 1L, event.getPlayer(), category, ItemLocation.MAIN_HAND, -1);
        }
    }

    private boolean eligibleMasteryBlockBreak(BlockBreakEvent event) {
        if (event == null) return false;
        org.bukkit.GameMode mode = event.getPlayer().getGameMode();
        boolean naturalResource = !isMarkedNonNatural(event.getBlock())
                && !isSharedProvenanceMarked(event.getBlock());
        return EquipmentMasteryBlockRules.canAward(enabled(),
                mode == org.bukkit.GameMode.CREATIVE,
                mode == org.bukkit.GameMode.SPECTATOR, naturalResource);
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void clearNonNaturalBlockMarker(BlockBreakEvent event) {
        org.bukkit.block.Block block = event.getBlock();
        var chunk = block.getChunk();
        NamespacedKey markerKey = placedBlockKey(block);
        try {
            Bukkit.getScheduler().runTask(plugin, () -> {
                // Keep the marker if another handler replaced the block before cleanup.
                if (block.getType().isAir()) {
                    chunk.getPersistentDataContainer().remove(markerKey);
                }
            });
        } catch (RuntimeException | LinkageError failure) {
            if (!markerCleanupFailureLogged) {
                markerCleanupFailureLogged = true;
                plugin.getLogger().warning("[Equipment Mastery] Could not schedule block-marker cleanup; "
                        + "the marker is retained to prevent resource XP farming: " + failure.getMessage());
            }
        }
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onBlockPlace(BlockPlaceEvent event) {
        if (!enabled()) return;
        org.bukkit.block.Block block = event.getBlockPlaced();
        block.getChunk().getPersistentDataContainer().set(
                placedBlockKey(block), PersistentDataType.BYTE, (byte) 1);
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onBlockForm(BlockFormEvent event) {
        if (!enabled() || !isMasteryResourceBlock(event.getNewState().getType())) return;
        org.bukkit.block.Block block = event.getBlock();
        block.getChunk().getPersistentDataContainer().set(
                placedBlockKey(block), PersistentDataType.BYTE, (byte) 1);
    }

    static boolean isMasteryResourceBlock(Material material) {
        return suitableForBlock(Category.PICKAXE, material)
                || suitableForBlock(Category.AXE, material)
                || suitableForBlock(Category.SHOVEL, material)
                || suitableForBlock(Category.HOE, material);
    }

    private NamespacedKey placedBlockKey(org.bukkit.block.Block block) {
        return com.platinum.core.persistence.PersistentDataKeys.key("placed_" + (block.getX() & 15)
                + "_" + block.getY() + "_" + (block.getZ() & 15));
    }

    private boolean isMarkedNonNatural(org.bukkit.block.Block block) {
        return block.getChunk().getPersistentDataContainer()
                .has(placedBlockKey(block), PersistentDataType.BYTE);
    }

    private boolean isSharedProvenanceMarked(org.bukkit.block.Block block) {
        if (!(plugin instanceof com.platinum.Platinum platinum)) return false;
        return platinum.getResourceBlockProvenanceService().isMarked(block);
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onWeaponDamage(EntityDamageByEntityEvent event) {
        if (!enabled() || !(event.getEntity() instanceof LivingEntity target)
                || !isMasteryTarget(target) || !(event.getDamager() instanceof Player player)) return;
        ItemStack weapon = player.getInventory().getItemInMainHand();
        Category category = category(weapon);
        if (category != Category.SWORD && category != Category.AXE) return;
        Progress progress = progress(weapon);
        if (progress == null || progress.level() < 2) return;
        event.setDamage(event.getDamage() * (1.0D + weaponDamageBonus(weapon, progress)));
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onMeleeHit(EntityDamageByEntityEvent event) {
        if (!enabled() || event.getFinalDamage() <= 0.0D
                || !(event.getEntity() instanceof LivingEntity target) || !isMasteryTarget(target)
                || !(event.getDamager() instanceof Player player)) return;
        ItemStack weapon = player.getInventory().getItemInMainHand();
        Category category = category(weapon);
        if ((category == Category.SWORD || category == Category.AXE)
                && claimCombatExperience(target, player, weapon)) {
            award(weapon, combatExperience(target), player, category, ItemLocation.MAIN_HAND, -1);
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
        if (category != Category.BOW && category != Category.CROSSBOW) return;
        String instanceId = ensureInstanceId(weapon);
        if (instanceId == null || !(event.getProjectile() instanceof Projectile projectile)) return;
        if (hand == org.bukkit.inventory.EquipmentSlot.OFF_HAND) {
            player.getInventory().setItemInOffHand(weapon);
        } else {
            player.getInventory().setItemInMainHand(weapon);
        }
        projectile.getPersistentDataContainer().set(projectileInstanceKey, PersistentDataType.STRING, instanceId);
        projectile.getPersistentDataContainer().set(projectileAwardedKey, PersistentDataType.BYTE, (byte) 0);
        double bonus = projectileDamageBonus(weapon, progress(weapon));
        if (bonus > 0.0D) {
            projectile.getPersistentDataContainer().set(projectileDamageBonusKey, PersistentDataType.DOUBLE, bonus);
        }
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void applyProjectileDamageBonus(EntityDamageByEntityEvent event) {
        if (!enabled() || event.getFinalDamage() <= 0.0D
                || !(event.getEntity() instanceof LivingEntity target) || !isMasteryTarget(target)
                || !(event.getDamager() instanceof Projectile projectile)) return;
        Double bonus = projectile.getPersistentDataContainer().get(
                projectileDamageBonusKey, PersistentDataType.DOUBLE);
        if (bonus == null || !Double.isFinite(bonus) || bonus <= 0.0D) return;
        double maximum = plugin.getConfig().getDouble(
                "core.equipment.mastery.maximum-projectile-damage-bonus", 0.10D);
        double boundedBonus = EquipmentMasteryCombatRules.boundedNonNegative(bonus, maximum);
        if (boundedBonus > 0.0D) event.setDamage(event.getDamage() * (1.0D + boundedBonus));
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void awardProjectileMastery(EntityDamageByEntityEvent event) {
        if (!enabled() || event.getFinalDamage() <= 0.0D
                || !(event.getEntity() instanceof LivingEntity target) || !isMasteryTarget(target)
                || !(event.getDamager() instanceof Projectile projectile)
                || projectile.getPersistentDataContainer().getOrDefault(
                        projectileAwardedKey, PersistentDataType.BYTE, (byte) 0) != 0
                || !(projectile.getShooter() instanceof Player player)) return;
        String instanceId = projectile.getPersistentDataContainer().get(
                projectileInstanceKey, PersistentDataType.STRING);
        HeldWeapon held = findHeldWeapon(player, instanceId);
        if (held == null) return;
        Category category = category(held.item());
        if ((category != Category.BOW && category != Category.CROSSBOW)
                || !claimCombatExperience(target, player, held.item())) return;
        award(held.item(), combatExperience(target), player, category, held.location(), held.slot());
        projectile.getPersistentDataContainer().set(projectileAwardedKey, PersistentDataType.BYTE, (byte) 1);
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onArmourMitigation(EntityDamageEvent event) {
        if (!enabled() || !(event.getEntity() instanceof Player player) || event.getFinalDamage() <= 0.0D) return;
        double reduction = 0.0D;
        for (ItemStack armour : player.getInventory().getArmorContents()) {
            Progress progress = progress(armour);
            if (progress != null && progress.category() == Category.ARMOUR) {
                reduction += armourDamageReduction(armour, progress);
            }
        }
        reduction = EquipmentMasteryCombatRules.totalArmourReduction(reduction,
                plugin.getConfig().getDouble(
                        "core.equipment.mastery.maximum-armour-reduction-total", 0.08D));
        if (reduction > 0.0D) event.setDamage(event.getDamage() * (1.0D - reduction));
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onArmourUse(EntityDamageEvent event) {
        if (!enabled() || !(event instanceof EntityDamageByEntityEvent byEntity)
                || !(event.getEntity() instanceof Player player) || event.getFinalDamage() <= 0.0D) return;
        LivingEntity attacker = hostileMobDamager(byEntity.getDamager());
        if (attacker == null) return;
        ItemStack[] armour = player.getInventory().getArmorContents();
        for (int slot = 0; slot < armour.length; slot++) {
            if (category(armour[slot]) == Category.ARMOUR
                    && claimCombatExperience(attacker, player, armour[slot])) {
                award(armour[slot], 1L, player, Category.ARMOUR, ItemLocation.ARMOUR, slot);
            }
        }
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onDurabilityUse(PlayerItemDamageEvent event) {
        if (!enabled() || event.getDamage() <= 0) return;
        Progress progress = progress(event.getItem());
        if (progress == null || progress.level() < 5) return;
        double chance = durabilitySaveChance(event.getItem(), progress);
        if (ThreadLocalRandom.current().nextDouble() < chance) {
            event.setDamage(Math.max(0, event.getDamage() - 1));
        }
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void markSpawnerMobs(CreatureSpawnEvent event) {
        if (!(event.getEntity() instanceof Monster)) return;
        String reason = event.getSpawnReason().name();
        if (com.platinum.core.world.MobSpawnRewardPolicy.suppressGameplayRewards(reason)) {
            event.getEntity().getPersistentDataContainer()
                    .set(noMasteryXpKey, PersistentDataType.BYTE, (byte) 1);
        }
    }

    private long combatExperience(LivingEntity target) {
        if (target == null) return 2L;
        var data = target.getPersistentDataContainer();
        EntityType type = target.getType();
        boolean vanillaBoss = type == EntityType.ENDER_DRAGON || type == EntityType.WITHER
                || type == EntityType.WARDEN || type == EntityType.ELDER_GUARDIAN;
        String rank = EquipmentMasteryCombatRules.rankForTarget(
                data.get(mobRankKey, PersistentDataType.STRING), vanillaBoss);
        Integer level = data.get(mobLevelKey, PersistentDataType.INTEGER);
        return EquipmentMasteryCombatRules.experienceForTarget(rank, level == null ? 1 : level);
    }

    private boolean claimCombatExperience(LivingEntity target, Player player, ItemStack item) {
        if (target == null || player == null || item == null
                || target.getPersistentDataContainer().has(noMasteryXpKey, PersistentDataType.BYTE)) return false;
        String instanceId = ensureInstanceId(item);
        if (instanceId == null) return false;
        var data = target.getPersistentDataContainer();
        EquipmentMasteryCombatRules.ClaimResult claim = EquipmentMasteryCombatRules.claim(
                data.get(combatClaimsKey, PersistentDataType.STRING), instanceId, 24);
        if (!claim.accepted()) return false;
        data.set(combatClaimsKey, PersistentDataType.STRING, claim.encodedClaims());
        return true;
    }

    private String ensureInstanceId(ItemStack item) {
        if (item == null || item.getAmount() != 1) return null;
        ItemMeta meta = item.getItemMeta();
        if (meta == null) return null;
        var data = meta.getPersistentDataContainer();
        String existing = data.get(instanceKey, PersistentDataType.STRING);
        if (isUuid(existing)) return existing;
        String created = UUID.randomUUID().toString();
        data.set(instanceKey, PersistentDataType.STRING, created);
        item.setItemMeta(meta);
        return created;
    }

    private String storedInstanceId(ItemStack item) {
        if (item == null || !item.hasItemMeta()) return null;
        return item.getItemMeta().getPersistentDataContainer().get(instanceKey, PersistentDataType.STRING);
    }

    private static boolean isUuid(String value) {
        if (value == null || value.length() != 36) return false;
        try {
            return UUID.fromString(value).toString().equalsIgnoreCase(value);
        } catch (IllegalArgumentException invalid) {
            return false;
        }
    }

    private HeldWeapon findHeldWeapon(Player player, String instanceId) {
        if (player == null || !isUuid(instanceId)) return null;
        ItemStack main = player.getInventory().getItemInMainHand();
        if (instanceId.equals(storedInstanceId(main))) return new HeldWeapon(main, ItemLocation.MAIN_HAND, -1);
        ItemStack offhand = player.getInventory().getItemInOffHand();
        if (instanceId.equals(storedInstanceId(offhand))) return new HeldWeapon(offhand, ItemLocation.OFF_HAND, -1);
        ItemStack[] storage = player.getInventory().getStorageContents();
        List<String> instanceIds = new ArrayList<>(storage.length);
        for (int slot = 0; slot < storage.length; slot++) {
            instanceIds.add(storedInstanceId(player.getInventory().getItem(slot)));
        }
        int storageSlot = EquipmentMasteryWeaponLookupRules.storageSlotForInstance(instanceIds, instanceId);
        if (storageSlot >= 0) {
            return new HeldWeapon(player.getInventory().getItem(storageSlot), ItemLocation.STORAGE, storageSlot);
        }
        return null;
    }

    private LivingEntity hostileMobDamager(org.bukkit.entity.Entity damager) {
        if (damager instanceof LivingEntity living && isMasteryTarget(living)) return living;
        if (damager instanceof Projectile projectile
                && projectile.getShooter() instanceof LivingEntity living && isMasteryTarget(living)) {
            return living;
        }
        return null;
    }

    private boolean isMasteryTarget(LivingEntity target) {
        EntityType type = target.getType();
        boolean vanillaBoss = type == EntityType.ENDER_DRAGON || type == EntityType.WITHER
                || type == EntityType.WARDEN || type == EntityType.ELDER_GUARDIAN;
        String rank = target.getPersistentDataContainer().get(mobRankKey, PersistentDataType.STRING);
        return EquipmentMasteryCombatRules.isEligibleTarget(target instanceof Monster, vanillaBoss, rank);
    }

    private void award(ItemStack item, long amount, Player player, Category expected, ItemLocation location, int slot) {
        if (item == null || item.getAmount() != 1 || category(item) != expected || amount <= 0L) return;
        ItemMeta meta = item.getItemMeta();
        if (meta == null) return;
        var data = meta.getPersistentDataContainer();
        String instanceId = data.get(instanceKey, PersistentDataType.STRING);
        if (!isUuid(instanceId)) {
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
            boolean rewardUnlocked = (beforeLevel < 5 && afterLevel >= 5)
                    || (beforeLevel < 10 && afterLevel >= 10);
            player.sendMessage("§6Equipment mastery increased! §e" + expected.name().toLowerCase(Locale.ROOT)
                    + " §7reached level §a" + afterLevel + "§7."
                    + (rewardUnlocked ? " §dChoose your unlocked enchantment in Equipment Mastery." : ""));
        }
        persistItem(player, item, location, slot);
    }

    private static void persistItem(Player player, ItemStack updated, ItemLocation location, int slot) {
        switch (location) {
            case ARMOUR -> {
                ItemStack[] armour = player.getInventory().getArmorContents();
                if (slot >= 0 && slot < armour.length) {
                    armour[slot] = updated;
                    player.getInventory().setArmorContents(armour);
                }
            }
            case OFF_HAND -> player.getInventory().setItemInOffHand(updated);
            case STORAGE -> {
                if (slot >= 0 && slot < player.getInventory().getStorageContents().length) {
                    player.getInventory().setItem(slot, updated);
                }
            }
            case MAIN_HAND -> player.getInventory().setItemInMainHand(updated);
        }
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
