package com.platinum.core.combat;

import net.kyori.adventure.text.serializer.legacy.LegacyComponentSerializer;
import net.kyori.adventure.title.Title;

import com.platinum.Platinum;
import com.platinum.core.profile.PlayerProfile;
import com.platinum.core.encounter.EncounterDirector;
import com.platinum.manager.RewardTransactionLedger;
import org.bukkit.attribute.Attribute;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.entity.Entity;
import org.bukkit.entity.EntityType;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.entity.Projectile;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.CreatureSpawnEvent;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.event.entity.EntityDeathEvent;
import org.bukkit.event.entity.EntityTargetLivingEntityEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.persistence.PersistentDataType;

import java.util.Map;
import java.time.Duration;
import java.util.UUID;
import java.util.concurrent.ThreadLocalRandom;

/** Persistent boss phases, target warnings, contribution rewards and configurable bonus loot. */
public final class BossPhaseListener implements Listener {
    private final Platinum plugin;
    private final NamespacedKey phaseKey;
    private final NamespacedKey rankKey;
    private final NamespacedKey suppressedSpawnRewardKey;
    private final EncounterDirector encounters;

    public BossPhaseListener(Platinum plugin, EncounterDirector encounters) {
        this.plugin = plugin;
        this.encounters = encounters;
        this.phaseKey = new NamespacedKey(plugin, "boss_phase");
        this.rankKey = new NamespacedKey(plugin, "mob_rank");
        this.suppressedSpawnRewardKey = new NamespacedKey(plugin, "suppressed_spawn_rewards");
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void markSpawnerOriginBoss(CreatureSpawnEvent event) {
        if (com.platinum.core.world.MobSpawnRewardPolicy.suppressGameplayRewards(
                event.getSpawnReason().name())) {
            event.getEntity().getPersistentDataContainer()
                    .set(suppressedSpawnRewardKey, PersistentDataType.BYTE, (byte) 1);
        }
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onBossDamage(EntityDamageEvent event) {
        if (!featureEnabled("combat.boss-phases")
                || !(event.getEntity() instanceof LivingEntity boss) || !isBoss(boss)) return;
        encounters.begin(boss, encounterType(boss));
        var maxHealth = boss.getAttribute(Attribute.MAX_HEALTH);
        if (maxHealth == null || maxHealth.getValue() <= 0.0D) return;
        double projected = Math.max(0.0D, boss.getHealth() - event.getFinalDamage());
        int phase = BossPhaseRules.phaseForHealth(projected, maxHealth.getValue());
        Integer stored = boss.getPersistentDataContainer().get(phaseKey, PersistentDataType.INTEGER);
        int previous = stored == null ? 0 : stored;
        if (phase <= previous) return;
        boss.getPersistentDataContainer().set(phaseKey, PersistentDataType.INTEGER, phase);
        if (phase <= 1) return;
        String name = bossName(boss);
        for (Player player : boss.getWorld().getPlayers()) {
            if (player.getLocation().distanceSquared(boss.getLocation()) > 2_304.0D) continue;
            LegacyComponentSerializer legacy = LegacyComponentSerializer.legacySection();
            plugin.getUiModule().service().titleOwned(player, "boss-phase",
                    "§4" + name, "§cEncounter escalating • Phase " + phase, 80, 50L);
            player.sendMessage("§c" + name + " enters encounter phase " + phase + ".");
        }
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void trackContribution(EntityDamageByEntityEvent event) {
        if (!(event.getEntity() instanceof LivingEntity boss) || !isBoss(boss)
                || boss.getPersistentDataContainer().has(suppressedSpawnRewardKey, PersistentDataType.BYTE)
                || event.getFinalDamage() <= 0.0D) return;
        Player attacker = playerDamager(event.getDamager());
        if (attacker == null || !encounters.begin(boss, encounterType(boss))) return;
        encounters.contribute(boss, attacker.getUniqueId(), event.getFinalDamage());
    }

    @EventHandler(ignoreCancelled = true)
    public void telegraphTargetAcquired(EntityTargetLivingEntityEvent event) {
        if (!(event.getEntity() instanceof LivingEntity boss) || !isBoss(boss)
                || !(event.getTarget() instanceof Player target)
                || !encounters.begin(boss, encounterType(boss))) return;
        long now = System.currentTimeMillis();
        if (!encounters.telegraphReady(boss, target.getUniqueId(), now, 8_000L)) return;
        LegacyComponentSerializer legacy = LegacyComponentSerializer.legacySection();
        plugin.getUiModule().service().titleOwned(target, "boss-telegraph",
                "§4" + bossName(boss), "§eThe boss is focusing on you — prepare to dodge!", 60, 32L);
    }

    @EventHandler
    public void onBossDeath(EntityDeathEvent event) {
        if (!(event.getEntity() instanceof LivingEntity boss) || !isBoss(boss)) return;
        Map<UUID, Double> contributions = encounters.contributions(boss);
        awardContributors(boss, contributions);
        rollBonusLoot(boss, event);
        if (encounters.complete(boss, EncounterDirector.State.COMPLETED)) {
            org.bukkit.Bukkit.getPluginManager().callEvent(
                    new com.platinum.api.event.PlatinumBossDefeatedEvent(
                            boss.getType().name(), boss.getUniqueId(), boss.getWorld().getUID(), contributions));
            plugin.getAnnouncementService().announceWorld(
                    "boss-defeats", "boss-defeated",
                    com.platinum.core.announcement.WorldAnnouncementService.Importance.HIGH,
                    "Boss defeated: " + bossName(boss) + ".", boss.getWorld());
        }
        announceConfiguredRareDrops(boss, event);
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onRankedMobDeath(EntityDeathEvent event) {
        if (!(event.getEntity() instanceof org.bukkit.entity.Monster mob) || isBoss(mob)) return;
        String rank = mob.getPersistentDataContainer().get(rankKey, PersistentDataType.STRING);
        if ("elite".equalsIgnoreCase(rank) || "champion".equalsIgnoreCase(rank)) {
            plugin.getAnnouncementService().announceWorld(
                    "elite-defeats", "ranked-mob-defeated",
                    com.platinum.core.announcement.WorldAnnouncementService.Importance.NORMAL,
                    rank.toUpperCase(java.util.Locale.ROOT) + " defeated: " + bossName(mob) + ".",
                    mob.getWorld());
        }
        announceConfiguredRareDrops(mob, event);
    }

    private void announceConfiguredRareDrops(LivingEntity source, EntityDeathEvent event) {
        java.util.Map<Material, Integer> quantities = new java.util.EnumMap<>(Material.class);
        for (ItemStack drop : event.getDrops()) {
            if (drop == null || drop.getType().isAir()
                    || !plugin.getAnnouncementService().isConfiguredRareDrop(drop.getType())) continue;
            quantities.merge(drop.getType(), drop.getAmount(), Integer::sum);
        }
        for (Map.Entry<Material, Integer> entry : quantities.entrySet()) {
            String materialName = entry.getKey().name().replace('_', ' ');
            plugin.getAnnouncementService().announceWorld(
                    "rare-drops", entry.getKey().name().toLowerCase(java.util.Locale.ROOT),
                    com.platinum.core.announcement.WorldAnnouncementService.Importance.HIGH,
                    "Rare drop: " + entry.getValue() + "x " + materialName
                            + " from " + bossName(source) + ".",
                    source.getWorld());
        }
    }

    private void awardContributors(LivingEntity boss, Map<UUID, Double> contributions) {
        if (boss.getPersistentDataContainer().has(suppressedSpawnRewardKey, PersistentDataType.BYTE)
                || contributions == null || contributions.isEmpty()
                || plugin.getRewardsManager() == null || plugin.getModuleRegistry() == null
                || plugin.getModuleRegistry().stateOf("skills")
                != com.platinum.core.module.ModuleState.ENABLED
                || plugin.getSkillProgressionModule() == null) return;

        final com.platinum.core.profile.SkillProgressionService skillService;
        final RewardTransactionLedger rewards;
        try {
            skillService = plugin.getSkillProgressionModule().service();
            rewards = plugin.getRewardsManager().ledger();
        } catch (RuntimeException unavailable) {
            plugin.getLogger().warning("[Combat] Boss Fighting rewards are unavailable; contribution awards were skipped: "
                    + unavailable.getMessage());
            return;
        }
        if (!skillService.contains("fighting")
                || !skillService.definition("fighting").acceptsRewardSource("boss.contribution")) return;
        double total = contributions.values().stream()
                .filter(value -> value != null && Double.isFinite(value) && value > 0.0D)
                .mapToDouble(Double::doubleValue).sum();
        if (!Double.isFinite(total) || total <= 0.0D) return;

        for (Map.Entry<UUID, Double> entry : contributions.entrySet()) {
            Double contribution = entry.getValue();
            if (contribution == null || !Double.isFinite(contribution) || contribution <= 0.0D) continue;
            Player player = plugin.getServer().getPlayer(entry.getKey());
            String transactionId = "encounter:" + boss.getUniqueId() + ":" + entry.getKey() + ":fighting";
            RewardTransactionLedger.BeginResult begin;
            try {
                begin = rewards.begin(transactionId);
            } catch (RuntimeException failure) {
                plugin.getLogger().warning("[Combat] Could not begin boss contribution reward for "
                        + entry.getKey() + ": " + failure.getMessage());
                continue;
            }
            if (begin != RewardTransactionLedger.BeginResult.STARTED) continue;
            PlayerProfile profile = null;
            long previousXp = 0L;
            long previousLevel = 0L;
            try {
                profile = plugin.getPlayerProfileModule().profiles().getOrLoad(entry.getKey());
                if (profile == null) {
                    rewards.fail(transactionId);
                    continue;
                }
                previousXp = profile.longStatistic("skills.fighting.experience");
                previousLevel = profile.longStatistic("skills.fighting.level");
                long xp = BossPhaseRules.contributionExperience(contribution, total);
                if (xp <= 0L) {
                    rewards.complete(transactionId);
                    continue;
                }
                var skillChange = skillService.addExperience(profile, "fighting", xp);
                plugin.getPlayerProfileModule().profiles().save(entry.getKey());
                if (!rewards.complete(transactionId)) {
                    throw new IllegalStateException("Reward ledger could not complete encounter contribution.");
                }
                if (player != null && player.isOnline()) {
                    player.sendMessage("§6Boss contribution: §e+" + xp + " Fighting XP§6.");
                    if (skillChange.levelChanged()) {
                        player.sendMessage("§6Fighting Level Up! §e" + skillChange.before().level()
                                + " §7→ §a" + skillChange.after().level());
                    }
                }
            } catch (Exception failure) {
                if (profile != null) {
                    profile.setLongStatistic("skills.fighting.experience", previousXp);
                    profile.setLongStatistic("skills.fighting.level", previousLevel);
                    try { plugin.getPlayerProfileModule().profiles().save(entry.getKey()); }
                    catch (java.io.IOException rollbackFailure) {
                        plugin.getLogger().severe("[Combat] Encounter XP rollback could not be saved for "
                                + entry.getKey() + ": " + rollbackFailure.getMessage());
                    }
                }
                rewards.fail(transactionId);
                plugin.getLogger().warning("[Combat] Could not award encounter contribution to "
                        + entry.getKey() + ": " + failure.getMessage());
            }
        }
    }

    private EncounterDirector.Type encounterType(LivingEntity boss) {
        String rank = boss.getPersistentDataContainer().get(rankKey, PersistentDataType.STRING);
        boolean vanillaBoss = boss.getType() == EntityType.ENDER_DRAGON
                || boss.getType() == EntityType.WITHER || boss.getType() == EntityType.WARDEN
                || boss.getType() == EntityType.ELDER_GUARDIAN;
        return vanillaBoss || (rank != null && rank.equalsIgnoreCase("boss"))
                ? EncounterDirector.Type.BOSS : EncounterDirector.Type.MINI_BOSS;
    }

    private void rollBonusLoot(LivingEntity boss, EntityDeathEvent event) {
        String path = "core.combat.boss-loot." + boss.getType().name().toLowerCase(java.util.Locale.ROOT) + ".entries";
        for (Map<?, ?> entry : plugin.getConfig().getMapList(path).stream().limit(32).toList()) {
            try {
                Material material = Material.matchMaterial(String.valueOf(entry.get("material")));
                Object amountValue = entry.get("amount");
                Object chanceValue = entry.get("chance");
                if (material == null || !material.isItem()
                        || !(amountValue instanceof Number amountNumber)
                        || !(chanceValue instanceof Number chanceNumber)) continue;
                int amount = Math.max(1, Math.min(material.getMaxStackSize(), amountNumber.intValue()));
                double chance = chanceNumber.doubleValue();
                if (!Double.isFinite(chance) || chance < 0.0D || chance > 1.0D) continue;
                if (ThreadLocalRandom.current().nextDouble() < chance) {
                    event.getDrops().add(new ItemStack(material, amount));
                }
            } catch (RuntimeException invalid) {
                plugin.getLogger().warning("[Combat] Ignoring invalid boss loot entry for "
                        + boss.getType() + ": " + invalid.getMessage());
            }
        }
    }

    private boolean isBoss(LivingEntity entity) {
        if (entity.getType() == EntityType.ENDER_DRAGON || entity.getType() == EntityType.WITHER
                || entity.getType() == EntityType.WARDEN || entity.getType() == EntityType.ELDER_GUARDIAN) return true;
        String rank = entity.getPersistentDataContainer().get(rankKey, PersistentDataType.STRING);
        return "boss".equalsIgnoreCase(rank);
    }

    private static String bossName(LivingEntity boss) {
        return boss.customName() == null ? boss.getType().name().replace('_', ' ')
                : LegacyComponentSerializer.legacySection().serialize(boss.customName());
    }

    private static Player playerDamager(Entity entity) {
        if (entity instanceof Projectile projectile && projectile.getShooter() instanceof Player player) return player;
        return entity instanceof Player player ? player : null;
    }
    private boolean featureEnabled(String featureId) {
        var registry = plugin.getModuleRegistry();
        return registry != null && registry.isFeatureEnabled(featureId);
    }

}
