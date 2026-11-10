package com.platinum.core.mob;

import com.platinum.core.module.ModuleContext;
import com.platinum.core.module.PlatinumModule;
import com.platinum.Platinum;
import org.bukkit.boss.BarColor;
import org.bukkit.boss.BarStyle;
import org.bukkit.NamespacedKey;
import org.bukkit.ChatColor;
import org.bukkit.attribute.Attribute;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Monster;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.CreatureSpawnEvent;
import org.bukkit.event.player.PlayerRespawnEvent;
import org.bukkit.persistence.PersistentDataType;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ThreadLocalRandom;

/**
 * First native mob identity and bounded difficulty-scaling layer.
 *
 * Rank and level are written once to persistent entity data. Scaling is
 * independently configurable and never repeatedly compounds on chunk reload.
 * Special movement AI remains a separate, disabled phase.
 */
public final class MobProfileModule implements PlatinumModule, Listener {
    private org.bukkit.plugin.java.JavaPlugin plugin;
    private NamespacedKey levelKey;
    private NamespacedKey rankKey;
    private NamespacedKey scaledKey;
    private NamespacedKey nameplateKey;
    private org.bukkit.scheduler.BukkitTask healthNameplateTask;
    private long mobTrackerPulse;
    private final Map<UUID, Monster> trackedNameplates = new HashMap<>();

    @Override public java.util.List<String> dependencies() { return java.util.List.of("hud", "ui"); }

    @Override public String id() { return "mob-profiles"; }
    @Override public String displayName() { return "Mob Profiles and Rank Foundation"; }

    @Override
    public void enable(ModuleContext context) {
        plugin = context.plugin();
        levelKey = new NamespacedKey(plugin, "mob_level");
        rankKey = new NamespacedKey(plugin, "mob_rank");
        scaledKey = new NamespacedKey(plugin, "mob_profile_scaled");
        nameplateKey = new NamespacedKey(plugin, "mob_profile_nameplate");
        context.registerListener(this);
        context.runTaskLater(this::refreshLoadedEntities, 1L);
        healthNameplateTask = context.runTaskTimer(this::refreshHealthNameplates, 10L, 10L);
    }

    @EventHandler(ignoreCancelled = true)
    public void onSpawn(CreatureSpawnEvent event) {
        if (!(event.getEntity() instanceof Monster monster)
                || !plugin.getConfig().getBoolean("core.mobs.enabled", false)) return;

        ensureProfile(monster);
        if (hasViewerWithinNameplateRange(monster)) updateNameplate(monster);
    }

    @EventHandler
    public void onPlayerRespawn(PlayerRespawnEvent event) {
        // Re-send nearby entity metadata after the client has completed its respawn transition.
        plugin.getServer().getScheduler().runTaskLater(plugin,
                () -> refreshNearbyNameplates(event.getPlayer()), 2L);
    }

    private int mobNameplateDistance() {
        return Math.max(4, Math.min(64,
                plugin.getConfig().getInt("core.hud.nameplates.mob-visible-distance", 12)));
    }

    private boolean hasViewerWithinNameplateRange(Monster monster) {
        double maximumDistanceSquared = (double) mobNameplateDistance() * mobNameplateDistance();
        for (var viewer : plugin.getServer().getOnlinePlayers()) {
            if (viewer.getWorld().equals(monster.getWorld())
                    && viewer.getLocation().distanceSquared(monster.getLocation()) <= maximumDistanceSquared) {
                return true;
            }
        }
        return false;
    }

    private void refreshNearbyNameplates(org.bukkit.entity.Player viewer) {
        if (viewer == null || !viewer.isOnline()
                || !plugin.getConfig().getBoolean("core.hud.enabled", true)
                || !plugin.getConfig().getBoolean("core.hud.nameplates.mobs", true)
                || !plugin.getConfig().getBoolean("core.hud.health.mobs", true)) return;
        int distance = mobNameplateDistance();
        int scanned = 0;
        for (var entity : viewer.getNearbyEntities(distance, distance, distance)) {
            if (++scanned > 128) break;
            if (!(entity instanceof Monster monster) || !monster.isValid() || monster.isDead()) continue;
            if (plugin.getConfig().getBoolean("core.mobs.enabled", false)) ensureProfile(monster);
            updateNameplate(monster);
        }
    }

    private void ensureProfile(Monster monster) {
        var data = monster.getPersistentDataContainer();
        if (!data.has(levelKey, PersistentDataType.INTEGER)) {
            data.set(levelKey, PersistentDataType.INTEGER, calculateLevel(monster));
        }
        if (!data.has(rankKey, PersistentDataType.STRING)) {
            data.set(rankKey, PersistentDataType.STRING, rollRank());
        }
        if (!data.has(scaledKey, PersistentDataType.BYTE)
                && plugin.getConfig().getBoolean("core.mobs.rank-scaling.enabled", false)) {
            applyRankScaling(monster, rank(monster), level(monster));
            data.set(scaledKey, PersistentDataType.BYTE, (byte) 1);
        }
    }

    private int calculateLevel(Monster monster) {
        int base = Math.max(1, Math.min(100,
                plugin.getConfig().getInt("core.mobs.default-level", 1)));
        int maximum = Math.max(base, Math.min(100,
                plugin.getConfig().getInt("core.mobs.max-level", 30)));
        if (!plugin.getConfig().getBoolean("core.mobs.level-scaling.enabled", false)) return base;
        int blocksPerLevel = plugin.getConfig().getInt(
                "core.mobs.level-scaling.blocks-from-world-spawn-per-level", 500);
        int depthBlocksPerLevel = plugin.getConfig().getInt(
                "core.mobs.level-scaling.depth-blocks-per-level", 24);
        double distance = monster.getLocation().distance(monster.getWorld().getSpawnLocation());
        long depthBelowSeaLevel = Math.max(0L,
                (long) monster.getWorld().getSeaLevel() - monster.getLocation().getBlockY());
        return MobDifficultyRules.calculateLevel(base, maximum, distance, blocksPerLevel,
                depthBelowSeaLevel, depthBlocksPerLevel);
    }

    private String rollRank() {
        double roll = ThreadLocalRandom.current().nextDouble(100.0D);
        double cursor = 0.0D;
        String[] ranks = {"boss", "champion", "elite", "veteran", "hardened"};
        for (String rank : ranks) {
            if (!plugin.getConfig().getBoolean("core.mobs.ranks." + rank, false)) continue;
            cursor += Math.max(0.0D, plugin.getConfig().getDouble(
                    "core.mobs.ranks.chances." + rank, 0.0D));
            if (roll < cursor) return rank;
        }
        return "common";
    }

    private void applyRankScaling(Monster monster, String rank, int level) {
        String path = "core.mobs.ranks.multipliers." + rank;
        MobDifficultyRules.Multipliers multipliers = MobDifficultyRules.compose(
                rank, level, plugin.getConfig().getString("core.mobs.difficulty-preset", "standard"),
                plugin.getConfig().getDouble(path + ".health", 1.0D),
                plugin.getConfig().getDouble(path + ".damage", 1.0D),
                plugin.getConfig().getDouble("core.mobs.rank-scaling.health-per-level", 0.01D),
                plugin.getConfig().getDouble("core.mobs.rank-scaling.maximum-level-multiplier", 1.25D));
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

    public void refreshLoadedEntities() {
        if (plugin == null || levelKey == null || rankKey == null || nameplateKey == null) return;
        boolean profilesEnabled = plugin.getConfig().getBoolean("core.mobs.enabled", false);
        // Clear stale global labels first, then re-apply them only to mobs near an online player.
        for (var world : plugin.getServer().getWorlds()) {
            for (var entity : world.getEntities()) {
                if (!(entity instanceof Monster monster)) continue;
                if (profilesEnabled) ensureProfile(monster);
                clearOwnedNameplate(monster);
            }
        }
        refreshHealthNameplates();
    }

    private void refreshHealthNameplates() {
        if (plugin instanceof Platinum platinum) {
            mobTrackerPulse += 10L;
            if (mobTrackerPulse >= 20L) {
                mobTrackerPulse = 0L;
                refreshViewerMobTrackers(platinum);
            }
        }
        if (!plugin.getConfig().getBoolean("core.hud.enabled", true)
                || !plugin.getConfig().getBoolean("core.hud.nameplates.mobs", true)
                || !plugin.getConfig().getBoolean("core.hud.health.mobs", true)) {
            for (Monster monster : new java.util.ArrayList<>(trackedNameplates.values())) {
                if (monster.isValid() && !monster.isDead()) clearOwnedNameplate(monster);
            }
            trackedNameplates.clear();
            return;
        }
        // Refresh nearby mobs, and remove old labels as soon as no player remains in range.
        Set<UUID> seen = new HashSet<>();
        int scanned = 0;
        int updated = 0;
        double viewDistance = mobNameplateDistance();
        outer:
        for (var viewer : plugin.getServer().getOnlinePlayers()) {
            for (var entity : viewer.getNearbyEntities(viewDistance, viewDistance, viewDistance)) {
                if (++scanned > 256) break outer;
                if (!(entity instanceof Monster monster) || !monster.isValid()
                        || monster.isDead() || !seen.add(monster.getUniqueId())) continue;
                if (updated >= 64) continue;
                updateNameplate(monster);
                updated++;
            }
        }
        for (Monster previouslyTracked : new java.util.ArrayList<>(trackedNameplates.values())) {
            if (!previouslyTracked.isValid() || previouslyTracked.isDead()
                    || (!seen.contains(previouslyTracked.getUniqueId())
                    && !hasViewerWithinNameplateRange(previouslyTracked))) {
                if (previouslyTracked.isValid() && !previouslyTracked.isDead()) {
                    clearOwnedNameplate(previouslyTracked);
                } else {
                    trackedNameplates.remove(previouslyTracked.getUniqueId());
                }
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
        var uiModule = platinum.getUiModule();
        if (uiModule == null) return;
        var ui = uiModule.service();
        if (hud == null || !plugin.getConfig().getBoolean("core.hud.enabled", true)
                || !plugin.getConfig().getBoolean("core.mobs.enabled", false)) {
            for (var viewer : plugin.getServer().getOnlinePlayers()) {
                ui.clearBossBar(viewer, "mob-tracker");
            }
            return;
        }
        for (var viewer : plugin.getServer().getOnlinePlayers()) {
            if (!hud.mobTrackerEnabled(viewer)) {
                ui.clearBossBar(viewer, "mob-tracker");
                continue;
            }
            Monster nearest = null;
            double viewDistance = mobNameplateDistance();
            double nearestDistance = viewDistance * viewDistance;
            int scanned = 0;
            for (var entity : viewer.getNearbyEntities(viewDistance, Math.max(8.0D, viewDistance), viewDistance)) {
                if (++scanned > 96) break;
                if (!(entity instanceof Monster monster) || !monster.isValid() || monster.isDead()) continue;
                double distance = viewer.getLocation().distanceSquared(monster.getLocation());
                if (distance < nearestDistance) {
                    nearestDistance = distance;
                    nearest = monster;
                }
            }
            if (nearest == null) {
                ui.clearBossBar(viewer, "mob-tracker");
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
            ui.bossBarOwned(viewer, "mob-tracker", label, progress, color, BarStyle.SOLID, 30, 40L);
        }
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
        if (monster.getCustomName() != null && !monster.getCustomName().equals(existingOwned)) return;
        ChatColor rankColor = switch (rank.toLowerCase()) {
            case "hardened" -> ChatColor.GREEN;
            case "veteran" -> ChatColor.BLUE;
            case "elite" -> ChatColor.LIGHT_PURPLE;
            case "champion" -> ChatColor.GOLD;
            default -> ChatColor.GRAY;
        };
        String generated = rankColor + (rank.equals("common") ? "" : title(rank) + " ")
                + monster.getType().name().replace('_', ' ')
                + ChatColor.DARK_GRAY + " [Lv. " + level(monster) + "]"
                + (plugin.getConfig().getBoolean("core.hud.health.mobs", true)
                ? ChatColor.RED + " ❤ " + formatHealth(monster.getHealth()) + ChatColor.DARK_GRAY
                + "/" + formatHealth(maxHealth(monster)) : "");
        monster.setCustomName(generated);
        monster.setCustomNameVisible(true);
        monster.getPersistentDataContainer().set(nameplateKey, PersistentDataType.STRING, generated);
        trackedNameplates.put(monster.getUniqueId(), monster);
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
        if (owned != null && owned.equals(monster.getCustomName())) {
            monster.setCustomName(null);
            monster.setCustomNameVisible(false);
        }
        monster.getPersistentDataContainer().remove(nameplateKey);
        trackedNameplates.remove(monster.getUniqueId());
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
}
