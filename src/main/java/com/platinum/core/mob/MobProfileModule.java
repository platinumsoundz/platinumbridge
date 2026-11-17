package com.platinum.core.mob;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.serializer.legacy.LegacyComponentSerializer;
import net.kyori.adventure.title.Title;

import com.platinum.core.module.ModuleContext;
import com.platinum.core.module.PlatinumModule;
import com.platinum.Platinum;
import org.bukkit.boss.BarColor;
import org.bukkit.boss.BarStyle;
import org.bukkit.NamespacedKey;
import org.bukkit.attribute.Attribute;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Projectile;
import org.bukkit.entity.Monster;
import org.bukkit.entity.Player;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.CreatureSpawnEvent;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.entity.EntityTargetLivingEntityEvent;
import org.bukkit.persistence.PersistentDataType;

import java.util.HashSet;
import java.util.Set;
import java.util.UUID;
import java.time.Duration;
import java.util.concurrent.ThreadLocalRandom;

/**
 * First native mob identity and bounded difficulty-scaling layer.
 *
 * Rank and level are written once to persistent entity data. Scaling is
 * independently configurable and never repeatedly compounds on chunk reload.
 * Special movement AI remains a separate, disabled phase.
 */
public final class MobProfileModule implements PlatinumModule, Listener {
    private static final LegacyComponentSerializer LEGACY = LegacyComponentSerializer.legacySection();
    private org.bukkit.plugin.java.JavaPlugin plugin;
    private ModuleContext moduleContext;
    private NamespacedKey levelKey;
    private NamespacedKey rankKey;
    private NamespacedKey scaledKey;
    private NamespacedKey nameplateKey;
    private NamespacedKey archetypeKey;
    private NamespacedKey templateKey;
    private NamespacedKey abilityCooldownKey;
    private NamespacedKey abilityTelegraphKey;
    private NamespacedKey packKey;
    private NamespacedKey equipmentAppliedKey;
    private NamespacedKey mobEquipmentRankKey;
    private NamespacedKey mobEquipmentArchetypeKey;
    private NamespacedKey noMobEquipmentDropsKey;
    private org.bukkit.scheduler.BukkitTask healthNameplateTask;
    private final Set<UUID> pendingNameplateRefreshes = new HashSet<>();
    private long mobTrackerPulse;
    private static final long SPOTTED_MEMORY_MILLIS = 3_000L;
    private static final long ENGAGED_MEMORY_MILLIS = 6_000L;
    private record MobTrackerKey(UUID viewerId, UUID mobId) { }
    private final java.util.Map<MobTrackerKey, Long> spottedMobMemory = new java.util.HashMap<>();
    private final java.util.Map<MobTrackerKey, Long> engagedMobMemory = new java.util.HashMap<>();
    private boolean nameplateConfigInitialized;
    private boolean lastNameplatesVisible;
    private boolean lastMobHealthVisible;

    @Override public String id() { return "mob-profiles"; }
    @Override public String displayName() { return "Mob Profiles and Rank Foundation"; }
    @Override public java.util.List<String> dependencies() { return java.util.List.of("ui", "hud"); }

    @Override
    public java.util.List<com.platinum.core.module.FeatureRegistry.Definition> features() {
        return java.util.List.of(
                new com.platinum.core.module.FeatureRegistry.Definition("mobs.core", "core.mobs.enabled", java.util.List.of(), false),
                new com.platinum.core.module.FeatureRegistry.Definition("mobs.spawn-pressure", "core.mobs.spawn-pressure.enabled", java.util.List.of("mobs.core"), false),
                new com.platinum.core.module.FeatureRegistry.Definition("mobs.rank-scaling", "core.mobs.rank-scaling.enabled", java.util.List.of("mobs.core"), false),
                new com.platinum.core.module.FeatureRegistry.Definition("mobs.level-scaling", "core.mobs.level-scaling.enabled", java.util.List.of("mobs.core"), false),
                new com.platinum.core.module.FeatureRegistry.Definition("mobs.packs", "core.mobs.packs.enabled", java.util.List.of("mobs.core"), false),
                new com.platinum.core.module.FeatureRegistry.Definition("mobs.elite-templates", "core.mobs.elite-templates.enabled", java.util.List.of("mobs.core"), false),
                new com.platinum.core.module.FeatureRegistry.Definition("mobs.equipment", "core.mobs.equipment.enabled", java.util.List.of("mobs.core"), false)
        );
    }

    @Override
    public void enable(ModuleContext context) {
        if (context.storageScope().isTest()) {
            context.markBlocked("Mob profile listeners and entity metadata remain disabled in Test Mode until world/entity PDC and health/nameplate state are isolated.");
            return;
        }
        pendingNameplateRefreshes.clear();
        spottedMobMemory.clear();
        engagedMobMemory.clear();
        moduleContext = context;
        plugin = context.plugin();
        levelKey = com.platinum.core.persistence.PersistentDataKeys.key("mob_level");
        rankKey = com.platinum.core.persistence.PersistentDataKeys.key("mob_rank");
        scaledKey = com.platinum.core.persistence.PersistentDataKeys.key("mob_profile_scaled");
        nameplateKey = com.platinum.core.persistence.PersistentDataKeys.key("mob_profile_nameplate");
        archetypeKey = com.platinum.core.persistence.PersistentDataKeys.key("mob_archetype");
        templateKey = com.platinum.core.persistence.PersistentDataKeys.key("mob_elite_template");
        abilityCooldownKey = com.platinum.core.persistence.PersistentDataKeys.key("mob_elite_ability_until");
        abilityTelegraphKey = com.platinum.core.persistence.PersistentDataKeys.key("mob_elite_telegraph_at");
        packKey = com.platinum.core.persistence.PersistentDataKeys.key("mob_pack_id");
        equipmentAppliedKey = com.platinum.core.persistence.PersistentDataKeys.key("mob_equipment_applied");
        mobEquipmentRankKey = com.platinum.core.persistence.PersistentDataKeys.key("mob_equipment_rank");
        mobEquipmentArchetypeKey = com.platinum.core.persistence.PersistentDataKeys.key("mob_equipment_archetype");
        noMobEquipmentDropsKey = com.platinum.core.persistence.PersistentDataKeys.key("no_mob_equipment_drops");
        if (context.isFeatureEnabled("mobs.core")) {
            context.registerListener(this);
            context.runTaskLater(this::refreshLoadedEntities, 1L);
            healthNameplateTask = context.runTaskTimer(this::refreshHealthNameplates, 10L, 10L);
        }
    }

    @EventHandler(ignoreCancelled = true)
    public void onSpawn(CreatureSpawnEvent event) {
        if (!(event.getEntity() instanceof Monster monster)
                || !featureEnabled("mobs.core")) return;
        // Preserve named/custom entities owned by other plugins. Existing Platinum-tagged
        // entities remain eligible for refresh and profile migration.
        if (monster.customName() != null
                && !monster.getPersistentDataContainer().has(nameplateKey, PersistentDataType.STRING)) return;

        if (event.getSpawnReason() == CreatureSpawnEvent.SpawnReason.NATURAL
                && featureEnabled("mobs.spawn-pressure")) {
            int radius = Math.max(8, Math.min(48,
                    plugin.getConfig().getInt("core.mobs.spawn-pressure.radius", 24)));
            int cap = Math.max(1, Math.min(256,
                    plugin.getConfig().getInt("core.mobs.spawn-pressure.maximum-nearby-hostiles", 36)));
            int nearby = 0;
            for (var entity : monster.getNearbyEntities(radius, radius / 2.0D, radius)) {
                if (entity instanceof Monster && ++nearby >= cap) break;
            }
            if (!MobSpawnBudget.allowsNaturalSpawn(nearby, cap)) {
                event.setCancelled(true);
                return;
            }
        }
        if (MobEquipmentRules.suppressesDropsForSpawnReason(event.getSpawnReason().name())) {
            monster.getPersistentDataContainer().set(noMobEquipmentDropsKey, PersistentDataType.BYTE, (byte) 1);
        }
        ensureProfile(monster);
        assignPack(monster);
        updateNameplate(monster);
    }

    private void ensureProfile(Monster monster) {
        var data = monster.getPersistentDataContainer();
        if (!data.has(levelKey, PersistentDataType.INTEGER)) {
            data.set(levelKey, PersistentDataType.INTEGER, calculateLevel(monster));
        }
        if (!data.has(rankKey, PersistentDataType.STRING)) {
            data.set(rankKey, PersistentDataType.STRING, rollRank());
        }
        if (!data.has(archetypeKey, PersistentDataType.STRING)) {
            data.set(archetypeKey, PersistentDataType.STRING,
                    MobArchetypeRules.archetype(monster.getType()).name());
        }
        if (!data.has(templateKey, PersistentDataType.STRING)) {
            data.set(templateKey, PersistentDataType.STRING,
                    MobArchetypeRules.eliteTemplate(monster.getType(), rank(monster),
                            monster.getUniqueId().getMostSignificantBits(),
                            monster.getUniqueId().getLeastSignificantBits()));
        }
        if (featureEnabled("mobs.equipment")
                && !data.has(equipmentAppliedKey, PersistentDataType.BYTE)) {
            applyEquipmentLoadout(monster);
            data.set(equipmentAppliedKey, PersistentDataType.BYTE, (byte) 1);
        }
        if (!data.has(scaledKey, PersistentDataType.BYTE)
                && featureEnabled("mobs.rank-scaling")) {
            applyRankScaling(monster, rank(monster), level(monster));
            data.set(scaledKey, PersistentDataType.BYTE, (byte) 1);
        }
    }

    private void applyEquipmentLoadout(Monster monster) {
        var equipment = monster.getEquipment();
        if (equipment == null) return;
        boolean suppressDrops = monster.getPersistentDataContainer()
                .has(noMobEquipmentDropsKey, PersistentDataType.BYTE);
        if (suppressDrops) {
            float noDropChance = MobEquipmentRules.existingEquipmentDropChance(1.0F, true);
            equipment.setHelmetDropChance(noDropChance);
            equipment.setChestplateDropChance(noDropChance);
            equipment.setLeggingsDropChance(noDropChance);
            equipment.setBootsDropChance(noDropChance);
            equipment.setItemInMainHandDropChance(noDropChance);
            equipment.setItemInOffHandDropChance(noDropChance);
        }
        MobEquipmentRules.Loadout loadout = MobEquipmentRules.loadout(
                monster.getType(), rank(monster),
                monster.getUniqueId().getMostSignificantBits(),
                monster.getUniqueId().getLeastSignificantBits());
        if (loadout == null) return;
        double multiplier = plugin.getConfig().getDouble(
                "core.mobs.equipment.drop-chance-multiplier", 1.0D);
        float dropChance = MobEquipmentRules.dropChance(loadout.dropChance(), multiplier, suppressDrops);
        String armourPrefix = loadout.armour().name().replace("_CHESTPLATE", "");
        equipIfEmpty(equipment.getHelmet(), equipment::setHelmet,
                equipment::setHelmetDropChance, armourPrefix + "_HELMET", rank(monster),
                MobArchetypeRules.archetype(monster.getType()).name(), loadout.enchantmentLevel(), dropChance);
        equipIfEmpty(equipment.getChestplate(), equipment::setChestplate,
                equipment::setChestplateDropChance, armourPrefix + "_CHESTPLATE", rank(monster),
                MobArchetypeRules.archetype(monster.getType()).name(), loadout.enchantmentLevel(), dropChance);
        equipIfEmpty(equipment.getLeggings(), equipment::setLeggings,
                equipment::setLeggingsDropChance, armourPrefix + "_LEGGINGS", rank(monster),
                MobArchetypeRules.archetype(monster.getType()).name(), loadout.enchantmentLevel(), dropChance);
        equipIfEmpty(equipment.getBoots(), equipment::setBoots,
                equipment::setBootsDropChance, armourPrefix + "_BOOTS", rank(monster),
                MobArchetypeRules.archetype(monster.getType()).name(), loadout.enchantmentLevel(), dropChance);
        if (isEmpty(equipment.getItemInMainHand())) {
            equipment.setItemInMainHand(createMobEquipment(loadout.weapon(), rank(monster),
                    MobArchetypeRules.archetype(monster.getType()).name(),
                    loadout.enchantmentLevel()));
            equipment.setItemInMainHandDropChance(dropChance);
        }
        if (loadout.shield() && isEmpty(equipment.getItemInOffHand())) {
            equipment.setItemInOffHand(createMobEquipment(org.bukkit.Material.SHIELD, rank(monster),
                    MobArchetypeRules.archetype(monster.getType()).name(), loadout.enchantmentLevel()));
            equipment.setItemInOffHandDropChance(dropChance);
        }
    }

    private void equipIfEmpty(org.bukkit.inventory.ItemStack current,
                              java.util.function.Consumer<org.bukkit.inventory.ItemStack> setter,
                              java.util.function.Consumer<Float> dropSetter,
                              String materialName, String rank, String archetype,
                              int enchantmentLevel, float dropChance) {
        if (!isEmpty(current)) return;
        org.bukkit.Material material = org.bukkit.Material.matchMaterial(materialName);
        if (material == null) return;
        setter.accept(createMobEquipment(material, rank, archetype, enchantmentLevel));
        dropSetter.accept(dropChance);
    }

    private boolean isEmpty(org.bukkit.inventory.ItemStack item) {
        return item == null || item.getType().isAir();
    }

    private org.bukkit.inventory.ItemStack createMobEquipment(org.bukkit.Material material,
                                                               String rank, String archetype,
                                                               int enchantmentLevel) {
        org.bukkit.inventory.ItemStack item = new org.bukkit.inventory.ItemStack(material);
        var meta = item.getItemMeta();
        if (meta == null) return item;
        var data = meta.getPersistentDataContainer();
        data.set(mobEquipmentRankKey, PersistentDataType.STRING, rank);
        data.set(mobEquipmentArchetypeKey, PersistentDataType.STRING, archetype);
        if (enchantmentLevel > 0) {
            String enchantmentId = material == org.bukkit.Material.BOW ? "power"
                    : material == org.bukkit.Material.CROSSBOW ? "quick_charge"
                    : material == org.bukkit.Material.SHIELD ? "unbreaking"
                    : material.name().endsWith("_HELMET") || material.name().endsWith("_CHESTPLATE")
                    || material.name().endsWith("_LEGGINGS") || material.name().endsWith("_BOOTS")
                    ? "protection" : "sharpness";
            var enchantment = io.papermc.paper.registry.RegistryAccess.registryAccess()
                    .getRegistry(io.papermc.paper.registry.RegistryKey.ENCHANTMENT)
                    .get(org.bukkit.NamespacedKey.minecraft(enchantmentId));
            if (enchantment != null && enchantment.canEnchantItem(item)) {
                meta.addEnchant(enchantment, Math.min(enchantmentLevel, enchantment.getMaxLevel()), false);
            }
        }
        item.setItemMeta(meta);
        return item;
    }

    private int calculateLevel(Monster monster) {
        int base = Math.max(1, Math.min(100,
                plugin.getConfig().getInt("core.mobs.default-level", 1)));
        int maximum = Math.max(base, Math.min(100,
                plugin.getConfig().getInt("core.mobs.max-level", 30)));
        if (!featureEnabled("mobs.level-scaling")) return base;
        int blocksPerLevel = plugin.getConfig().getInt(
                "core.mobs.level-scaling.blocks-from-world-spawn-per-level", 500);
        int depthBlocksPerLevel = plugin.getConfig().getInt(
                "core.mobs.level-scaling.depth-blocks-per-level", 24);
        double distance = plugin.getConfig().getBoolean("core.mobs.scaling.by-distance", false)
                ? monster.getLocation().distance(monster.getWorld().getSpawnLocation()) : 0.0D;
        long depthBelowSeaLevel = plugin.getConfig().getBoolean("core.mobs.scaling.by-depth", false)
                ? Math.max(0L, (long) monster.getWorld().getSeaLevel()
                - monster.getLocation().getBlockY()) : 0L;
        return MobDifficultyRules.calculateLevel(base, maximum, distance, blocksPerLevel,
                depthBelowSeaLevel, depthBlocksPerLevel);
    }

    private String rollRank() {
        double roll = ThreadLocalRandom.current().nextDouble(100.0D);
        java.util.Map<String, Double> chances = new java.util.LinkedHashMap<>();
        String[] ranks = {"boss", "champion", "elite", "veteran", "hardened"};
        for (String rank : ranks) {
            if (!plugin.getConfig().getBoolean("core.mobs.ranks." + rank, false)) continue;
            chances.put(rank, plugin.getConfig().getDouble(
                    "core.mobs.ranks.chances." + rank, 0.0D));
        }
        return MobRankChanceRules.choose(roll, chances);
    }

    private void applyRankScaling(Monster monster, String rank, int level) {
        String path = "core.mobs.ranks.multipliers." + rank;
        MobDifficultyRules.ContextFactors factors = difficultyFactors(monster);
        MobDifficultyRules.Multipliers multipliers = MobDifficultyRules.compose(
                rank, level, plugin.getConfig().getString("core.mobs.difficulty-preset", "standard"),
                plugin.getConfig().getDouble(path + ".health", 1.0D),
                plugin.getConfig().getDouble(path + ".damage", 1.0D),
                plugin.getConfig().getDouble("core.mobs.rank-scaling.health-per-level", 0.01D),
                plugin.getConfig().getDouble("core.mobs.rank-scaling.maximum-level-multiplier", 1.25D),
                factors);
        if (plugin.getConfig().getBoolean("core.mobs.scaling.by-mob-type", false)) {
            String typePath = "core.mobs.scaling.mob-type-multipliers."
                    + monster.getType().name().toLowerCase(java.util.Locale.ROOT);
            multipliers = MobDifficultyRules.applyMobTypeOverrides(multipliers,
                    plugin.getConfig().getDouble(typePath + ".health", 1.0D),
                    plugin.getConfig().getDouble(typePath + ".damage", 1.0D));
        }
        double healthMultiplier = multipliers.health();
        double damageMultiplier = multipliers.damage();
        var health = monster.getAttribute(Attribute.MAX_HEALTH);
        if (health != null) {
            double maximum = Math.max(1.0D, Math.min(2048.0D, health.getBaseValue() * healthMultiplier));
            health.setBaseValue(maximum);
            monster.setHealth(maximum);
        }
        var damage = monster.getAttribute(Attribute.ATTACK_DAMAGE);
        if (damage != null) {
            damage.setBaseValue(Math.max(0.0D, Math.min(2048.0D,
                    damage.getBaseValue() * damageMultiplier)));
        }
    }

    private MobDifficultyRules.ContextFactors difficultyFactors(Monster monster) {
        var config = plugin.getConfig();
        String worldKey = monster.getWorld().getName().toLowerCase(java.util.Locale.ROOT);
        String biomeKey = monster.getLocation().getBlock().getBiome().getKey().getKey().toUpperCase(java.util.Locale.ROOT).toLowerCase(java.util.Locale.ROOT);
        double world = config.getBoolean("core.mobs.scaling.by-world", false)
                ? config.getDouble("core.mobs.scaling.world-multipliers." + worldKey, 1.0D) : 1.0D;
        double biome = config.getBoolean("core.mobs.scaling.by-biome", false)
                ? config.getDouble("core.mobs.scaling.biome-multipliers." + biomeKey, 1.0D) : 1.0D;
        long depth = Math.max(0L, (long) monster.getWorld().getSeaLevel() - monster.getLocation().getBlockY());
        double depthFactor = config.getBoolean("core.mobs.scaling.by-depth", false)
                ? 1.0D + Math.min(0.25D, (depth / 64.0D) * 0.02D) : 1.0D;
        double event = config.getBoolean("core.mobs.scaling.by-events", false)
                ? config.getDouble("core.mobs.scaling.event-multiplier", 1.0D) : 1.0D;
        if (config.getBoolean("core.mobs.scaling.by-events", false)) {
            double eventFallback = event;
            try {
                var platinum = (Platinum) plugin;
                for (var active : platinum.getSurvivalModule().eventDirector().snapshots()) {
                    if (active.status() != com.platinum.core.survival.EventDirectorService.Status.ACTIVE) continue;
                    var region = active.plan().region();
                    var location = monster.getLocation();
                    if (!region.worldId().equals(monster.getWorld().getUID())
                            || location.getBlockX() < region.minX() || location.getBlockX() > region.maxX()
                            || location.getBlockY() < region.minY() || location.getBlockY() > region.maxY()
                            || location.getBlockZ() < region.minZ() || location.getBlockZ() > region.maxZ()) continue;
                    String eventKey = active.plan().kind().name().toLowerCase(java.util.Locale.ROOT)
                            .replace('_', '-');
                    event = config.getDouble("core.mobs.scaling.event-multipliers." + eventKey, eventFallback);
                    break;
                }
            } catch (RuntimeException ignored) {
                // An unavailable event service leaves the event factor neutral.
            }
        }
        double progression = 1.0D;
        double party = 1.0D;
        if (config.getBoolean("core.mobs.scaling.by-player-progression", false)
                || config.getBoolean("core.mobs.scaling.by-party-size", false)) {
            Player nearest = null;
            double nearestDistance = 48.0D * 48.0D;
            for (Player candidate : monster.getWorld().getPlayers()) {
                org.bukkit.GameMode mode = candidate.getGameMode();
                if (!MobDifficultyRules.isEligibleDifficultyPlayer(!candidate.isDead(),
                        mode == org.bukkit.GameMode.SPECTATOR, mode == org.bukkit.GameMode.CREATIVE)) continue;
                double distance = candidate.getLocation().distanceSquared(monster.getLocation());
                if (distance <= nearestDistance) {
                    nearestDistance = distance;
                    nearest = candidate;
                }
            }
            if (nearest != null) {
                var platinum = (Platinum) plugin;
                if (config.getBoolean("core.mobs.scaling.by-player-progression", false)) {
                    try {
                        var profile = platinum.getPlayerProfileModule().profiles()
                                .get(nearest.getUniqueId()).orElse(null);
                        if (profile != null && platinum.getSkillProgressionModule().service().contains("fighting")) {
                            int fightingLevel = platinum.getSkillProgressionModule().service()
                                    .snapshot(profile, "fighting").level();
                            progression = 1.0D + Math.min(0.20D, Math.max(0, fightingLevel - 1) * 0.005D);
                        }
                    } catch (RuntimeException ignored) {
                        progression = 1.0D;
                    }
                }
                if (config.getBoolean("core.mobs.scaling.by-party-size", false)) {
                    try {
                        int partySize = platinum.getCommunityModule().service().partySize(nearest.getUniqueId());
                        party = 1.0D - Math.min(0.15D, Math.max(0, partySize - 1) * 0.03D);
                    } catch (RuntimeException ignored) {
                        party = 1.0D;
                    }
                }
            }
        }
        return new MobDifficultyRules.ContextFactors(world, biome, depthFactor,
                event, progression, party);
    }

    private void assignPack(Monster monster) {
        if (!featureEnabled("mobs.packs")) return;
        int radius = Math.max(4, Math.min(24, plugin.getConfig().getInt("core.mobs.packs.radius", 12)));
        int maximum = Math.max(2, Math.min(12, plugin.getConfig().getInt("core.mobs.packs.maximum-size", 5)));
        String pack = null;
        int count = 0;
        for (var nearby : monster.getNearbyEntities(radius, radius / 2.0D, radius)) {
            if (!(nearby instanceof Monster other) || other == monster
                    || other.getType() != monster.getType()) continue;
            String existing = other.getPersistentDataContainer().get(packKey, PersistentDataType.STRING);
            if (existing == null) continue;
            if (pack == null) pack = existing;
            if (pack.equals(existing) && ++count >= maximum - 1) break;
        }
        if (pack == null || count >= maximum) pack = java.util.UUID.randomUUID().toString();
        monster.getPersistentDataContainer().set(packKey, PersistentDataType.STRING, pack);
    }

    @EventHandler(ignoreCancelled = true)
    public void rememberMobTarget(EntityTargetLivingEntityEvent event) {
        if (event.getEntity() instanceof Monster monster && event.getTarget() instanceof Player player) {
            rememberEngagement(player, monster);
        }
    }

    @EventHandler(priority = org.bukkit.event.EventPriority.MONITOR, ignoreCancelled = true)
    public void rememberMobDamage(EntityDamageByEntityEvent event) {
        if (event.getFinalDamage() <= 0.0D) return;
        Entity damager = event.getDamager();
        if (damager instanceof Projectile projectile && projectile.getShooter() instanceof Entity shooter) {
            damager = shooter;
        }
        if (damager instanceof Player player && event.getEntity() instanceof Monster monster) {
            rememberEngagement(player, monster);
        } else if (damager instanceof Monster monster && event.getEntity() instanceof Player player) {
            rememberEngagement(player, monster);
        }
    }

    private void rememberEngagement(Player player, Monster monster) {
        if (player == null || monster == null || !player.isOnline() || !monster.isValid() || monster.isDead()) return;
        if (engagedMobMemory.size() > 20_000) engagedMobMemory.clear();
        engagedMobMemory.put(new MobTrackerKey(player.getUniqueId(), monster.getUniqueId()),
                System.currentTimeMillis() + ENGAGED_MEMORY_MILLIS);
    }

    @EventHandler(ignoreCancelled = true)
    public void sharePackTarget(EntityTargetLivingEntityEvent event) {
        if (!featureEnabled("mobs.packs")
                || !(event.getEntity() instanceof Monster leader)
                || !(event.getTarget() instanceof Player target)) return;
        String pack = leader.getPersistentDataContainer().get(packKey, PersistentDataType.STRING);
        if (pack == null) return;
        int scanned = 0;
        for (var nearby : leader.getNearbyEntities(12.0D, 8.0D, 12.0D)) {
            if (++scanned > 64) break;
            if (!(nearby instanceof Monster ally) || ally == leader || ally.isDead()
                    || !pack.equals(ally.getPersistentDataContainer().get(packKey, PersistentDataType.STRING))) continue;
            ally.setTarget(target);
        }
    }

    @EventHandler(priority = org.bukkit.event.EventPriority.MONITOR, ignoreCancelled = true)
    public void applyEliteAbility(EntityDamageByEntityEvent event) {
        if (!featureEnabled("mobs.elite-templates")
                || !(event.getDamager() instanceof Monster mob)
                || !(event.getEntity() instanceof Player target) || event.getFinalDamage() <= 0.0D) return;
        String template = mob.getPersistentDataContainer().get(templateKey, PersistentDataType.STRING);
        if (template == null || template.equals("none") || template.equals("boss")) return;
        long now = System.currentTimeMillis();
        long until = mob.getPersistentDataContainer().getOrDefault(
                abilityCooldownKey, PersistentDataType.LONG, 0L);
        if (now < until) return;
        long cooldown = Math.max(5_000L, Math.min(60_000L,
                plugin.getConfig().getLong("core.mobs.elite-templates.ability-cooldown-ms", 14_000L)));
        mob.getPersistentDataContainer().set(abilityCooldownKey, PersistentDataType.LONG, now + cooldown);
        PotionEffectType effect = switch (template) {
            case "brute", "juggernaut" -> PotionEffectType.SLOWNESS;
            case "ambusher", "venom" -> PotionEffectType.POISON;
            case "stalker", "marksman" -> PotionEffectType.WEAKNESS;
            case "diver", "undertow" -> PotionEffectType.SLOWNESS;
            case "storm" -> PotionEffectType.MINING_FATIGUE;
            default -> null;
        };
        if (effect != null) {
            target.addPotionEffect(new PotionEffect(effect, 40, 0, true, true, true));
            target.sendMessage(Component.text("Elite ability: ", NamedTextColor.RED)
                    .append(Component.text(template.replace('_', ' '), NamedTextColor.GOLD))
                    .append(Component.text(".", NamedTextColor.GRAY)));
        }
    }

    @EventHandler(ignoreCancelled = true)
    public void telegraphEliteAbility(EntityTargetLivingEntityEvent event) {
        if (!featureEnabled("mobs.elite-templates")
                || !(event.getEntity() instanceof Monster mob)
                || !(event.getTarget() instanceof Player target)) return;
        String template = mob.getPersistentDataContainer().get(templateKey, PersistentDataType.STRING);
        if (template == null || template.equals("none") || template.equals("boss")) return;
        long now = System.currentTimeMillis();
        long previous = mob.getPersistentDataContainer().getOrDefault(
                abilityTelegraphKey, PersistentDataType.LONG, 0L);
        if (now - previous < 10_000L) return;
        mob.getPersistentDataContainer().set(abilityTelegraphKey, PersistentDataType.LONG, now);
        ((Platinum) plugin).getUiModule().service().titleOwned(target, "mob-elite-telegraph",
                "§4Elite " + mob.getType().name().replace('_', ' '),
                "§ePreparing " + template.replace('_', ' ') + " ability", 65, 30L);
    }

    public void refreshLoadedEntities() {
        if (plugin == null || levelKey == null || rankKey == null || nameplateKey == null) return;
        boolean profilesEnabled = featureEnabled("mobs.core");
        boolean visible = plugin.getConfig().getBoolean("core.hud.enabled", true)
                && plugin.getConfig().getBoolean("core.hud.nameplates.mobs", true);
        for (var world : plugin.getServer().getWorlds()) {
            for (var entity : world.getEntities()) {
                if (!(entity instanceof Monster monster)) continue;
                if (monster.customName() != null
                        && !monster.getPersistentDataContainer().has(nameplateKey, PersistentDataType.STRING)) continue;
                if (profilesEnabled) ensureProfile(monster);
                if (visible) updateNameplate(monster);
                else clearOwnedNameplate(monster);
            }
        }
        lastNameplatesVisible = visible;
        lastMobHealthVisible = plugin.getConfig().getBoolean("core.hud.health.mobs", true);
        nameplateConfigInitialized = true;
    }

    private void refreshHealthNameplates() {
        if (plugin instanceof Platinum platinum) {
            mobTrackerPulse += 10L;
            if (mobTrackerPulse >= 20L) {
                mobTrackerPulse = 0L;
                refreshViewerMobTrackers(platinum);
            }
        }
        boolean visible = plugin.getConfig().getBoolean("core.hud.enabled", true)
                && plugin.getConfig().getBoolean("core.hud.nameplates.mobs", true);
        boolean healthVisible = plugin.getConfig().getBoolean("core.hud.health.mobs", true);
        // A settings change refreshes loaded mobs once, so disabling the feature or
        // hiding health cannot leave stale global entity names visible indefinitely.
        if (!nameplateConfigInitialized || visible != lastNameplatesVisible
                || healthVisible != lastMobHealthVisible) {
            refreshLoadedEntities();
        }
        if (!visible || !healthVisible) return;
        // Refresh only nearby mobs, with hard per-pulse scan/update budgets.
        Set<UUID> seen = new HashSet<>();
        int scanned = 0;
        int updated = 0;
        outer:
        for (var viewer : plugin.getServer().getOnlinePlayers()) {
            for (var entity : viewer.getNearbyEntities(32.0D, 32.0D, 32.0D)) {
                if (++scanned > 256 || updated >= 64) break outer;
                if (!(entity instanceof Monster monster) || !monster.isValid()
                        || monster.isDead() || !seen.add(monster.getUniqueId())) continue;
                updateNameplate(monster);
                updated++;
            }
        }
    }

    /**
     * Per-viewer tracker bar. Unlike Bukkit entity custom names, boss bars are
     * viewer-specific, so each player can opt in/out without changing what
     * other players see. Only the nearest nearby hostile mob is tracked.
     */
    private void refreshViewerMobTrackers(Platinum platinum) {
        var hud = platinum.getHudModule();
        if (hud == null || !plugin.getConfig().getBoolean("core.hud.enabled", true)
                || !featureEnabled("mobs.core")) {
            if (hud != null) hud.removeOwnedBossBars("mob-tracker");
            return;
        }
        long now = System.currentTimeMillis();
        spottedMobMemory.entrySet().removeIf(entry -> entry.getValue() <= now);
        engagedMobMemory.entrySet().removeIf(entry -> entry.getValue() <= now);
        for (var viewer : plugin.getServer().getOnlinePlayers()) {
            if (!hud.mobTrackerEnabled(viewer)) {
                hud.removeOwnedBossBar(viewer, "mob-tracker");
                continue;
            }
            Monster nearest = null;
            int bestPriority = Integer.MIN_VALUE;
            double bestDistance = Double.MAX_VALUE;
            int scanned = 0;
            for (var entity : viewer.getNearbyEntities(24.0D, 16.0D, 24.0D)) {
                if (++scanned > 96) break;
                if (!(entity instanceof Monster monster) || !monster.isValid() || monster.isDead()) continue;
                MobTrackerKey key = new MobTrackerKey(viewer.getUniqueId(), monster.getUniqueId());
                boolean visible = viewer.hasLineOfSight(monster);
                if (visible) spottedMobMemory.put(key, now + SPOTTED_MEMORY_MILLIS);
                boolean engaged = monster.getTarget() == viewer
                        || engagedMobMemory.getOrDefault(key, 0L) > now;
                long spottedUntil = spottedMobMemory.getOrDefault(key, 0L);
                long engagedUntil = engagedMobMemory.getOrDefault(key, 0L);
                if (engaged) {
                    engagedUntil = now + ENGAGED_MEMORY_MILLIS;
                    engagedMobMemory.put(key, engagedUntil);
                }
                if (!MobTrackerRules.shouldTrack(visible, spottedUntil, engagedUntil, now)) continue;
                double distance = viewer.getLocation().distanceSquared(monster.getLocation());
                int priority = MobTrackerRules.priority(rank(monster), engaged);
                if (priority > bestPriority || (priority == bestPriority && distance < bestDistance)) {
                    bestPriority = priority;
                    bestDistance = distance;
                    nearest = monster;
                }
            }
            if (nearest == null) {
                hud.removeOwnedBossBar(viewer, "mob-tracker");
                continue;
            }
            String rank = rank(nearest);
            String label = (rank.equals("common") ? "" : title(rank) + " ")
                    + nearest.getType().name().replace('_', ' ')
                    + " • Lv. " + level(nearest)
                    + " • " + formatHealth(nearest.getHealth()) + "/" + formatHealth(maxHealth(nearest)) + " HP";
            BarColor color = switch (rank.toLowerCase(java.util.Locale.ROOT)) {
                case "hardened" -> BarColor.GREEN;
                case "veteran" -> BarColor.BLUE;
                case "elite" -> BarColor.PURPLE;
                case "champion", "boss" -> BarColor.YELLOW;
                default -> BarColor.RED;
            };
            double progress = Math.max(0.0D, Math.min(1.0D,
                    nearest.getHealth() / Math.max(1.0D, maxHealth(nearest))));
            hud.showOwnedBossBar(viewer, "mob-tracker", label, color, BarStyle.SOLID, progress);
        }
    }

    @EventHandler(priority = org.bukkit.event.EventPriority.MONITOR, ignoreCancelled = true)
    public void refreshHealthNameplateAfterDamage(EntityDamageEvent event) {
        if (!(event.getEntity() instanceof Monster monster)) return;
        UUID entityId = monster.getUniqueId();
        if (!pendingNameplateRefreshes.add(entityId)) return;
        moduleContext.runTaskLater(() -> {
            try {
                if (monster.isValid() && !monster.isDead()) updateNameplate(monster);
            } finally {
                pendingNameplateRefreshes.remove(entityId);
            }
        }, 1L);
    }

    private void updateNameplate(Monster monster) {
        if (!plugin.getConfig().getBoolean("core.hud.enabled", true)
                || !plugin.getConfig().getBoolean("core.hud.nameplates.mobs", true)) {
            clearOwnedNameplate(monster);
            return;
        }
        String rank = rank(monster);
        boolean commonVisible = plugin.getConfig().getBoolean(
                "core.hud.nameplates.common-mobs-visible", false);
        boolean healthVisible = plugin.getConfig().getBoolean("core.hud.health.mobs", true);
        if ("common".equalsIgnoreCase(rank) && !commonVisible && !healthVisible) {
            clearOwnedNameplate(monster);
            return;
        }
        String existingOwned = monster.getPersistentDataContainer().get(nameplateKey, PersistentDataType.STRING);
        if (monster.customName() != null && !monster.customName().equals(existingOwned)) return;
        String rankColor = switch (rank.toLowerCase()) {
            case "hardened" -> "§a";
            case "veteran" -> "§9";
            case "elite" -> "§d";
            case "champion" -> "§6";
            default -> "§7";
        };
        String generated = rankColor + (rank.equals("common") ? "" : title(rank) + " ")
                + monster.getType().name().replace('_', ' ')
                + "§8 [Lv. " + level(monster) + "]"
                + (plugin.getConfig().getBoolean("core.hud.health.mobs", true)
                ? "§c ❤ " + formatHealth(monster.getHealth()) + "§8"
                + "/" + formatHealth(maxHealth(monster)) : "");
        monster.customName(LEGACY.deserialize(generated));
        monster.setCustomNameVisible(true);
        monster.getPersistentDataContainer().set(nameplateKey, PersistentDataType.STRING, generated);
    }

    private static String legacyName(Monster monster) {
        Component name = monster.customName();
        return name == null ? null : LEGACY.serialize(name);
    }

    private double maxHealth(Monster monster) {
        var attribute = monster.getAttribute(Attribute.MAX_HEALTH);
        return attribute == null ? 20.0D : Math.max(1.0D, attribute.getValue());
    }

    private String formatHealth(double health) {
        return String.format(java.util.Locale.ROOT, "%.1f", Math.max(0.0D, health));
    }

    private void clearOwnedNameplate(Monster monster) {
        String owned = monster.getPersistentDataContainer().get(nameplateKey, PersistentDataType.STRING);
        if (owned != null && owned.equals(legacyName(monster))) {
            monster.customName(null);
            monster.setCustomNameVisible(false);
        }
        monster.getPersistentDataContainer().remove(nameplateKey);
    }

    private String title(String rank) {
        return rank.substring(0, 1).toUpperCase() + rank.substring(1).toLowerCase();
    }

    public int level(LivingEntity entity) {
        if (entity == null || levelKey == null) return 1;
        Integer value = entity.getPersistentDataContainer().get(levelKey, PersistentDataType.INTEGER);
        return value == null ? 1 : Math.max(1, value);
    }

    public String rank(LivingEntity entity) {
        if (entity == null || rankKey == null) return "common";
        String value = entity.getPersistentDataContainer().get(rankKey, PersistentDataType.STRING);
        return value == null ? "common" : value;
    }
    private boolean featureEnabled(String featureId) {
        return moduleContext != null && moduleContext.isFeatureEnabled(featureId);
    }

}
