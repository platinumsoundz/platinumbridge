package com.platinum.core.combat;

import com.platinum.Platinum;
import com.platinum.core.profile.PlayerProfile;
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
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.event.entity.EntityDeathEvent;
import org.bukkit.event.entity.EntityTargetLivingEntityEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.persistence.PersistentDataType;

import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ThreadLocalRandom;

/** Persistent boss phases, target warnings, contribution rewards and configurable bonus loot. */
public final class BossPhaseListener implements Listener {
    private final Platinum plugin;
    private final NamespacedKey phaseKey;
    private final NamespacedKey rankKey;
    private final Map<UUID, Map<UUID, Double>> contributions = new HashMap<>();
    private final Map<UUID, Long> lastTelegraph = new HashMap<>();

    public BossPhaseListener(Platinum plugin) {
        this.plugin = plugin;
        this.phaseKey = new NamespacedKey(plugin, "boss_phase");
        this.rankKey = new NamespacedKey(plugin, "mob_rank");
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onBossDamage(EntityDamageEvent event) {
        if (!plugin.getConfig().getBoolean("core.combat.boss-phases.enabled", true)
                || !(event.getEntity() instanceof LivingEntity boss) || !isBoss(boss)) return;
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
            if (plugin.getUiModule() != null) {
                plugin.getUiModule().service().title(player, "§4" + name,
                        "§cEncounter escalating • Phase " + phase, 90, 50L);
            } else {
                player.sendTitle("§4" + name, "§cEncounter escalating • Phase " + phase, 5, 35, 10);
            }
            player.sendMessage("§c" + name + " enters encounter phase " + phase + ".");
        }
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void trackContribution(EntityDamageByEntityEvent event) {
        if (!(event.getEntity() instanceof LivingEntity boss) || !isBoss(boss)
                || event.getFinalDamage() <= 0.0D) return;
        Player attacker = playerDamager(event.getDamager());
        if (attacker == null) return;
        if (contributions.size() > 20_000) contributions.clear();
        Map<UUID, Double> ledger = contributions.computeIfAbsent(boss.getUniqueId(), ignored -> new LinkedHashMap<>());
        if (ledger.size() >= 100 && !ledger.containsKey(attacker.getUniqueId())) return;
        ledger.merge(attacker.getUniqueId(), event.getFinalDamage(), Double::sum);
    }

    @EventHandler(ignoreCancelled = true)
    public void telegraphTargetAcquired(EntityTargetLivingEntityEvent event) {
        if (!(event.getEntity() instanceof LivingEntity boss) || !isBoss(boss)
                || !(event.getTarget() instanceof Player target)) return;
        long now = System.currentTimeMillis();
        Long previous = lastTelegraph.get(boss.getUniqueId());
        if (previous != null && now - previous < 8_000L) return;
        if (lastTelegraph.size() > 20_000) lastTelegraph.clear();
        lastTelegraph.put(boss.getUniqueId(), now);
        if (plugin.getUiModule() != null) {
            plugin.getUiModule().service().title(target, "§4" + bossName(boss),
                    "§eThe boss is focusing on you — prepare to dodge!", 85, 40L);
        } else {
            target.sendTitle("§4" + bossName(boss), "§eThe boss is focusing on you — prepare to dodge!", 2, 25, 5);
        }
    }

    @EventHandler
    public void onBossDeath(EntityDeathEvent event) {
        if (!(event.getEntity() instanceof LivingEntity boss) || !isBoss(boss)) return;
        awardContributors(boss);
        rollBonusLoot(boss, event);
        contributions.remove(boss.getUniqueId());
        lastTelegraph.remove(boss.getUniqueId());
    }

    private void awardContributors(LivingEntity boss) {
        Map<UUID, Double> ledger = contributions.get(boss.getUniqueId());
        if (ledger == null || ledger.isEmpty()) return;
        double total = ledger.values().stream().mapToDouble(Double::doubleValue).sum();
        if (!Double.isFinite(total) || total <= 0.0D) return;
        for (Map.Entry<UUID, Double> entry : ledger.entrySet()) {
            Player player = plugin.getServer().getPlayer(entry.getKey());
            if (player == null || !player.isOnline()) continue;
            try {
                PlayerProfile profile = plugin.getPlayerProfileModule().profiles().get(entry.getKey()).orElse(null);
                var skills = plugin.getSkillProgressionModule().service();
                if (profile == null || !skills.contains("fighting")) continue;
                long xp = BossPhaseRules.contributionExperience(entry.getValue(), total);
                if (xp <= 0L) continue;
                skills.addExperience(profile, "fighting", xp);
                player.sendMessage("§6Boss contribution: §e+" + xp + " Fighting XP§6.");
            } catch (RuntimeException failure) {
                plugin.getLogger().warning("[Combat] Could not award boss contribution to "
                        + entry.getKey() + ": " + failure.getMessage());
            }
        }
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
        return boss.getCustomName() == null ? boss.getType().name().replace('_', ' ') : boss.getCustomName();
    }

    private static Player playerDamager(Entity entity) {
        if (entity instanceof Projectile projectile && projectile.getShooter() instanceof Player player) return player;
        return entity instanceof Player player ? player : null;
    }
}
