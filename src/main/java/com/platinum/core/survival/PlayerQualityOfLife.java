package com.platinum.core.survival;

import com.platinum.Platinum;
import com.platinum.core.profile.PlayerProfile;
import net.kyori.adventure.text.Component;
import org.bukkit.Bukkit;
import org.bukkit.GameMode;
import org.bukkit.Location;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerItemConsumeEvent;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.scheduler.BukkitTask;

import java.io.IOException;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Small survival quality-of-life feedback: warning cooldowns, level-up notices,
 * food-result feedback, safe-zone boundary notices and /vitals status output.
 */
public final class PlayerQualityOfLife implements Listener {
    private static final long WARNING_COOLDOWN_MS = 45_000L;
    private final Platinum plugin;
    private final Map<UUID, Map<String, Long>> warningTimes = new ConcurrentHashMap<>();
    private final Map<UUID, Integer> observedLevels = new ConcurrentHashMap<>();
    private final Map<UUID, Boolean> safeZoneState = new ConcurrentHashMap<>();
    private final Map<UUID, FoodSnapshot> pendingFood = new ConcurrentHashMap<>();
    private BukkitTask task;
    private final Set<BukkitTask> pendingTasks = ConcurrentHashMap.newKeySet();
    private boolean enabled;

    private record FoodSnapshot(int food, float saturation, double virtualHunger, double virtualSaturation) { }

    public PlayerQualityOfLife(Platinum plugin) {
        this.plugin = java.util.Objects.requireNonNull(plugin, "plugin");
        if (this.plugin.storageScope().isTest()) {
            throw new IllegalStateException("Player quality-of-life listeners are unavailable in Test Mode.");
        }
    }

    public void enable() {
        if (enabled) return;
        enabled = true;
        Bukkit.getPluginManager().registerEvents(this, plugin);
        for (Player player : Bukkit.getOnlinePlayers()) initialisePlayer(player);
        task = Bukkit.getScheduler().runTaskTimer(plugin, this::tick, 100L, 100L);
    }

    public void disable() {
        if (!enabled && task == null) return;
        enabled = false;
        if (task != null) {
            task.cancel();
            task = null;
        }
        for (BukkitTask pending : Set.copyOf(pendingTasks)) pending.cancel();
        pendingTasks.clear();
        org.bukkit.event.HandlerList.unregisterAll(this);
        warningTimes.clear();
        observedLevels.clear();
        safeZoneState.clear();
        pendingFood.clear();
    }

    @EventHandler
    public void onJoin(PlayerJoinEvent event) {
        if (!enabled) return;
        Player player = event.getPlayer();
        scheduleLater(() -> {
            if (player.isOnline()) initialisePlayer(player);
        }, 1L);
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent event) {
        UUID id = event.getPlayer().getUniqueId();
        warningTimes.remove(id);
        observedLevels.remove(id);
        safeZoneState.remove(id);
        pendingFood.remove(id);
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onFoodConsume(PlayerItemConsumeEvent event) {
        if (!enabled) return;
        Player player = event.getPlayer();
        UUID id = player.getUniqueId();
        PlayerProfile beforeProfile = profile(player);
        pendingFood.put(id, new FoodSnapshot(player.getFoodLevel(), player.getSaturation(),
                beforeProfile == null ? -1.0D : beforeProfile.statistic("vitality.hunger"),
                beforeProfile == null ? -1.0D : beforeProfile.statistic("vitality.saturation")));
        scheduleLater(() -> {
            FoodSnapshot before = pendingFood.remove(id);
            if (before == null || !player.isOnline()) return;
            PlayerProfile afterProfile = profile(player);
            if (before.virtualHunger() >= 0.0D && afterProfile != null
                    && afterProfile.statistic("vitality.hunger.initialised") >= 1.0D) {
                double hungerGain = Math.max(0.0D, afterProfile.statistic("vitality.hunger") - before.virtualHunger());
                double saturationGain = Math.max(0.0D, afterProfile.statistic("vitality.saturation") - before.virtualSaturation());
                player.sendActionBar(Component.text("Food restored: +" + Math.round(hungerGain)
                        + " RPG hunger • +" + String.format(java.util.Locale.ROOT, "%.1f", saturationGain)
                        + " virtual saturation"));
            } else {
                int restored = Math.max(0, player.getFoodLevel() - before.food());
                float saturation = Math.max(0.0F, player.getSaturation() - before.saturation());
                if (restored > 0 || saturation > 0.01F) {
                    player.sendActionBar(Component.text("Food restored: +" + restored
                            + " hunger" + (saturation > 0.01F
                            ? " • +" + String.format(java.util.Locale.ROOT, "%.1f", saturation) + " saturation" : "")));
                } else {
                    player.sendActionBar(Component.text("Food consumed."));
                }
            }
        }, 1L);
    }

    private void scheduleLater(Runnable action, long delayTicks) {
        if (!enabled || !plugin.isEnabled()) return;
        final BukkitTask[] scheduled = new BukkitTask[1];
        try {
            scheduled[0] = Bukkit.getScheduler().runTaskLater(plugin, () -> {
                BukkitTask completed = scheduled[0];
                if (completed != null) pendingTasks.remove(completed);
                if (enabled && plugin.isEnabled()) action.run();
            }, delayTicks);
            pendingTasks.add(scheduled[0]);
        } catch (org.bukkit.plugin.IllegalPluginAccessException shuttingDown) {
            if (scheduled[0] != null) scheduled[0].cancel();
        }
    }

    public void sendVitals(Player player) {
        if (player == null || !player.isOnline()) return;
        PlayerProfile profile = profile(player);
        double maxHealth = player.getAttribute(org.bukkit.attribute.Attribute.MAX_HEALTH) == null
                ? 20.0D : player.getAttribute(org.bukkit.attribute.Attribute.MAX_HEALTH).getValue();
        player.sendMessage("§6Your Platinum Vitals");
        player.sendMessage("§cHealth: §f" + Math.round(player.getHealth() * 5.0D) + " / "
                + Math.round(maxHealth * 5.0D) + " RPG HP");
        if (profile != null && profile.statistic("vitality.hunger.initialised") >= 1.0D) {
            double hunger = Double.isFinite(profile.statistic("vitality.hunger"))
                    ? Math.max(0.0D, Math.min(200.0D, profile.statistic("vitality.hunger"))) : 0.0D;
            int startLevel = Math.max(1, plugin.getConfig().getInt("core.vitality.start-level", 1));
            int capLevel = Math.max(startLevel, plugin.getConfig().getInt("core.vitality.cap-level", 100));
            double startCapacity = Math.max(1.0D, Math.min(200.0D,
                    plugin.getConfig().getDouble("core.vitality.hunger.start", 100.0D)));
            double maximum = Math.max(startCapacity, Math.min(200.0D,
                    plugin.getConfig().getDouble("core.vitality.hunger.maximum", 200.0D)));
            double hungerCapacity = PlayerVitalityMath.capacityAtLevel(
                    profile.level(), startLevel, capLevel, startCapacity, maximum);
            player.sendMessage("§eHunger: §f" + Math.round(hunger) + " / " + Math.round(hungerCapacity)
                    + " RPG points §7(native drumsticks show percentage§7)");
        } else {
            player.sendMessage("§eHunger: §f" + player.getFoodLevel() + " / 20");
        }
        if (profile != null) {
            player.sendMessage("§bThirst: §f" + Math.round(clamp(profile.statistic("survival.thirst"))) + "%");
            player.sendMessage("§aStamina: §f" + Math.round(clamp(profile.statistic("survival.stamina"))) + "%");
            player.sendMessage("§7Level: §f" + profile.level());
        }
        player.sendMessage("§8Use food and safe water to recover; stamina returns while resting.");
    }

    private void initialisePlayer(Player player) {
        if (player == null || !player.isOnline()) return;
        PlayerProfile profile = profile(player);
        if (profile != null) observedLevels.put(player.getUniqueId(), profile.level());
        safeZoneState.put(player.getUniqueId(), inSafeZone(player.getLocation()));
    }

    private void tick() {
        if (!enabled) return;
        for (Player player : Bukkit.getOnlinePlayers()) {
            if (player.getGameMode() == GameMode.CREATIVE || player.getGameMode() == GameMode.SPECTATOR) continue;
            PlayerProfile profile = profile(player);
            if (profile == null) continue;
            int level = profile.level();
            Integer previous = observedLevels.put(player.getUniqueId(), level);
            if (previous != null && level > previous) {
                player.sendMessage("§6✦ Level Up! §eYou reached Platinum level " + level + "§6.");
                player.sendMessage("§7Your progression has improved. Use §f/vitals §7to check your current status.");
            }
            List<String> warnings = new java.util.ArrayList<>();
            double maxHealth = player.getAttribute(org.bukkit.attribute.Attribute.MAX_HEALTH) == null
                    ? 20.0D : player.getAttribute(org.bukkit.attribute.Attribute.MAX_HEALTH).getValue();
            if (shouldWarn(player, "health", player.getHealth() / Math.max(1.0D, maxHealth) * 100.0D))
                warnings.add("Health critical");
            if (shouldWarn(player, "hunger", player.getFoodLevel() * 5.0D))
                warnings.add("Hunger low");
            try {
                var survival = plugin.getSurvivalModule();
                if (survival.isFeatureEnabled("thirst")
                        && shouldWarn(player, "thirst", profile.statistic("survival.thirst")))
                    warnings.add("Thirst low");
                if (survival.isFeatureEnabled("stamina")
                        && shouldWarn(player, "stamina", profile.statistic("survival.stamina")))
                    warnings.add("Stamina low");
            } catch (RuntimeException unavailable) {
                // A failed optional survival module must not stop the other player notices.
            }
            if (!warnings.isEmpty()) {
                player.sendActionBar(Component.text("⚠ " + String.join(" • ", warnings)
                        + " — check /vitals"));
            }
            boolean safe = inSafeZone(player.getLocation());
            Boolean wasSafe = safeZoneState.put(player.getUniqueId(), safe);
            if (wasSafe != null && wasSafe != safe) {
                player.sendMessage(safe
                        ? "§aYou entered a protected safe zone. Player combat is disabled here."
                        : "§eYou left the protected safe zone. Normal combat rules now apply.");
            }
        }
    }

    private boolean shouldWarn(Player player, String key, double value) {
        if (!Double.isFinite(value) || value > 20.0D) return false;
        long now = System.currentTimeMillis();
        Map<String, Long> times = warningTimes.computeIfAbsent(player.getUniqueId(), ignored -> new ConcurrentHashMap<>());
        long last = times.getOrDefault(key, 0L);
        if (now - last < WARNING_COOLDOWN_MS) return false;
        times.put(key, now);
        return true;
    }

    private boolean inSafeZone(Location location) {
        if (!enabled) return false;
        var registry = plugin.getModuleRegistry();
        if (!plugin.getConfig().getBoolean("core.combat.safe-zones.enabled", true)
                || (registry != null && !registry.isFeatureEnabled("combat.safe-zones"))
                || location == null || location.getWorld() == null) return false;
        List<Map<?, ?>> regions = plugin.getConfig().getMapList("core.combat.safe-zones.regions");
        for (Map<?, ?> region : regions.stream().limit(256).toList()) {
            try {
                Object world = region.get("world");
                if (!(world instanceof String worldName) || !worldName.equals(location.getWorld().getName())) continue;
                double minX = number(region, "min-x"), minY = number(region, "min-y"), minZ = number(region, "min-z");
                double maxX = number(region, "max-x"), maxY = number(region, "max-y"), maxZ = number(region, "max-z");
                if (location.getX() >= minX && location.getX() <= maxX
                        && location.getY() >= minY && location.getY() <= maxY
                        && location.getZ() >= minZ && location.getZ() <= maxZ) return true;
            } catch (RuntimeException ignored) { }
        }
        return false;
    }

    private static double number(Map<?, ?> region, String key) {
        Object value = region.get(key);
        if (!(value instanceof Number number) || !Double.isFinite(number.doubleValue())) {
            throw new IllegalArgumentException("Invalid safe-zone coordinate.");
        }
        return number.doubleValue();
    }

    private PlayerProfile profile(Player player) {
        try {
            return plugin.getPlayerProfileModule().profiles().get(player.getUniqueId()).orElse(null);
        } catch (RuntimeException unavailable) {
            return null;
        }
    }

    private static double clamp(double value) {
        return Double.isFinite(value) ? Math.max(0.0D, Math.min(100.0D, value)) : 0.0D;
    }
}
