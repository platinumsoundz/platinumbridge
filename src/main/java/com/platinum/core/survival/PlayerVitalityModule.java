package com.platinum.core.survival;

import com.platinum.Platinum;
import com.platinum.core.module.ModuleContext;
import com.platinum.core.module.PlatinumModule;
import com.platinum.core.profile.PlayerProfile;
import com.platinum.core.profile.PlayerProfileModule;
import org.bukkit.Bukkit;
import org.bukkit.GameMode;
import org.bukkit.Material;
import org.bukkit.attribute.Attribute;
import org.bukkit.attribute.AttributeInstance;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityExhaustionEvent;
import org.bukkit.event.entity.FoodLevelChangeEvent;
import org.bukkit.event.player.PlayerItemConsumeEvent;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerRespawnEvent;
import org.bukkit.event.player.PlayerQuitEvent;

import java.io.IOException;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * Level-derived health and virtual hunger while retaining Minecraft's native HUD.
 *
 * This module owns the hunger/exhaustion bridge only while explicitly enabled.
 * It stores virtual hunger in the existing Platinum profile and never creates
 * a second XP or player-level system.
 */
public final class PlayerVitalityModule implements PlatinumModule {

    private static final String HUNGER = "vitality.hunger";
    private static final String SATURATION = "vitality.saturation";
    private static final String EXHAUSTION = "vitality.exhaustion";
    private static final String HUNGER_INITIALISED = "vitality.hunger.initialised";
    private static final String LAST_HEALTH_CAPACITY = "vitality.health.last-capacity";
    private static final String ORIGINAL_HEALTH_BASE = "vitality.health.original-base";

    private final PlayerProfileModule profiles;
    private final Map<UUID, Double> originalHealthBases = new HashMap<>();
    private final java.util.Set<UUID> pendingFoodConsumption = new java.util.HashSet<>();
    private ModuleContext context;
    private boolean enabled;

    public PlayerVitalityModule(PlayerProfileModule profiles) {
        this.profiles = profiles;
    }

    @Override public String id() { return "vitality"; }
    @Override public java.util.List<String> dependencies() { return java.util.List.of("profiles"); }
    @Override public String displayName() { return "Player Vitality Progression"; }

    @Override
    public void enable(ModuleContext context) {
        if (context.storageScope().isTest()) {
            context.markBlocked("Player vitality remains disabled in Test Mode until vanilla health, food, attributes and player-data restoration are isolated.");
            return;
        }
        this.context = context;
        enabled = context.plugin().getConfig().getBoolean("core.vitality.enabled", false);
        context.registerListener(new VitalityListener());
        if (!enabled) {
            // If an earlier enabled session left a scaled attribute on a player
            // who was offline during shutdown, restore its saved baseline on join.
            for (Player player : Bukkit.getOnlinePlayers()) context.runTaskLater(() -> restorePersistedHealth(player), 1L);
            context.plugin().getLogger().info("[Vitality] Disabled by configuration; restoring any previously owned health scaling.");
            return;
        }
        context.runTaskTimer(this::reconcileOnlinePlayers, 1L, 20L);
        context.plugin().getLogger().info("[Vitality] Enabled: health and hunger capacities follow main Platinum level.");
    }

    @Override
    public void disable() {
        if (context != null && !context.plugin().getConfig().getBoolean("core.vitality.enabled", false)) {
            for (Player player : Bukkit.getOnlinePlayers()) restoreHealthAttribute(player);
        }
        originalHealthBases.clear();
        pendingFoodConsumption.clear();
        enabled = false;
        context = null;
    }

    private void reconcileOnlinePlayers() {
        for (Player player : Bukkit.getOnlinePlayers()) {
            if (!player.isOnline() || player.getGameMode() == GameMode.CREATIVE
                    || player.getGameMode() == GameMode.SPECTATOR) continue;
            try {
                PlayerProfile profile = profiles.profiles().getOrLoad(player.getUniqueId());
                reconcileHealth(player, profile);
                reconcileHunger(player, profile);
            } catch (IOException | RuntimeException failure) {
                context.plugin().getLogger().warning("[Vitality] Could not reconcile " + player.getUniqueId()
                        + ": " + failure.getMessage());
            }
        }
    }

    private void reconcileHealth(Player player, PlayerProfile profile) {
        var config = context.plugin().getConfig();
        int startLevel = Math.max(1, config.getInt("core.vitality.start-level", 1));
        int capLevel = Math.max(startLevel, config.getInt("core.vitality.cap-level",
                ((Platinum) context.plugin()).getProgressionService().maximumLevel()));
        double start = bounded(config.getDouble("core.vitality.health.start", 100.0D), 100.0D, 200.0D);
        double maximum = bounded(config.getDouble("core.vitality.health.maximum", 200.0D), start, 200.0D);
        double rpgCapacity = PlayerVitalityMath.capacityAtLevel(profile.level(), startLevel, capLevel, start, maximum);
        double bukkitCapacity = PlayerVitalityMath.bukkitMaximumHealth(rpgCapacity);
        AttributeInstance attribute = player.getAttribute(Attribute.MAX_HEALTH);
        if (attribute == null) return;

        double savedOriginalBase = profile.statistic(ORIGINAL_HEALTH_BASE);
        if (savedOriginalBase <= 0.0D) {
            savedOriginalBase = attribute.getBaseValue();
            profile.setStatistic(ORIGINAL_HEALTH_BASE, savedOriginalBase);
        }
        originalHealthBases.putIfAbsent(player.getUniqueId(), savedOriginalBase);
        double oldRpgCapacity = profile.statistic(LAST_HEALTH_CAPACITY);
        double oldBukkitCapacity = oldRpgCapacity >= 100.0D
                ? PlayerVitalityMath.bukkitMaximumHealth(Math.min(200.0D, oldRpgCapacity))
                : attribute.getBaseValue();
        boolean wasAtFullHealth = player.getHealth() >= oldBukkitCapacity - 0.001D;
        attribute.setBaseValue(bukkitCapacity);
        player.setHealthScale(20.0D);
        player.setHealthScaled(true);
        if (wasAtFullHealth && bukkitCapacity > oldBukkitCapacity) {
            player.setHealth(Math.min(bukkitCapacity, player.getHealth() + (bukkitCapacity - oldBukkitCapacity)));
        } else if (player.getHealth() > bukkitCapacity) {
            player.setHealth(bukkitCapacity);
        }
        if (Math.abs(oldRpgCapacity - rpgCapacity) > 0.0001D) {
            profile.setStatistic(LAST_HEALTH_CAPACITY, rpgCapacity);
            player.sendMessage("§cYour maximum health is now " + Math.round(rpgCapacity) + " HP.");
        }
    }

    private void reconcileHunger(Player player, PlayerProfile profile) {
        var config = context.plugin().getConfig();
        int startLevel = Math.max(1, config.getInt("core.vitality.start-level", 1));
        int capLevel = Math.max(startLevel, config.getInt("core.vitality.cap-level",
                ((Platinum) context.plugin()).getProgressionService().maximumLevel()));
        double start = bounded(config.getDouble("core.vitality.hunger.start", 100.0D), 100.0D, 200.0D);
        double maximum = bounded(config.getDouble("core.vitality.hunger.maximum", 200.0D), start, 200.0D);
        double capacity = PlayerVitalityMath.capacityAtLevel(profile.level(), startLevel, capLevel, start, maximum);

        if (profile.statistic(HUNGER_INITIALISED) < 1.0D) {
            double initialHunger = PlayerVitalityMath.virtualHungerFromNative(player.getFoodLevel(), capacity);
            profile.setStatistic(HUNGER, initialHunger);
            profile.setStatistic(SATURATION, Math.min(initialHunger, Math.max(0.0D, player.getSaturation() * 5.0D)));
            profile.setStatistic(EXHAUSTION, 0.0D);
            profile.setStatistic(HUNGER_INITIALISED, 1.0D);
        }
        double hunger = clamp(profile.statistic(HUNGER), 0.0D, capacity);
        double saturation = clamp(profile.statistic(SATURATION), 0.0D, hunger);
        profile.setStatistic(HUNGER, hunger);
        profile.setStatistic(SATURATION, saturation);
        player.setFoodLevel(PlayerVitalityMath.nativeFoodLevel(hunger, capacity));
        // Vanilla saturation and exhaustion are replaced by the profile-backed
        // virtual equivalents, avoiding two independent hunger drains.
        player.setSaturation(0.0F);
        player.setExhaustion(0.0F);
    }

    private void applyExhaustion(Player player, float amount) {
        try {
            PlayerProfile profile = profiles.profiles().getOrLoad(player.getUniqueId());
            if (profile.statistic(HUNGER_INITIALISED) < 1.0D) reconcileHunger(player, profile);
            double capacity = hungerCapacity(profile);
            double multiplier = depletionMultiplier(profile.level());
            var state = PlayerVitalityMath.applyExhaustion(
                    clamp(profile.statistic(HUNGER), 0.0D, capacity),
                    clamp(profile.statistic(SATURATION), 0.0D, capacity),
                    Math.max(0.0D, profile.statistic(EXHAUSTION)),
                    Math.max(0.0D, amount), multiplier, capacity);
            storeHungerState(profile, state);
            player.setFoodLevel(PlayerVitalityMath.nativeFoodLevel(state.hunger(), capacity));
            player.setSaturation(0.0F);
            player.setExhaustion(0.0F);
        } catch (IOException | RuntimeException failure) {
            context.plugin().getLogger().warning("[Vitality] Exhaustion update failed for "
                    + player.getUniqueId() + ": " + failure.getMessage());
        }
    }

    private void applyFood(Player player, Material material) {
        FoodValue food = foodValue(material);
        if (food == null) return;
        try {
            PlayerProfile profile = profiles.profiles().getOrLoad(player.getUniqueId());
            if (profile.statistic(HUNGER_INITIALISED) < 1.0D) reconcileHunger(player, profile);
            double capacity = hungerCapacity(profile);
            double hunger = clamp(profile.statistic(HUNGER), 0.0D, capacity);
            double saturation = clamp(profile.statistic(SATURATION), 0.0D, hunger);
            double nutrition = food.foodPoints() * 5.0D;
            double saturationNutrition = food.foodPoints() * food.saturationModifier() * 2.0D * 5.0D;
            var state = PlayerVitalityMath.consumeFood(hunger, saturation,
                    Math.max(0.0D, profile.statistic(EXHAUSTION)),
                    nutrition, saturationNutrition, capacity);
            storeHungerState(profile, state);
            player.setFoodLevel(PlayerVitalityMath.nativeFoodLevel(state.hunger(), capacity));
            player.setSaturation(0.0F);
            player.setExhaustion(0.0F);
        } catch (IOException | RuntimeException failure) {
            context.plugin().getLogger().warning("[Vitality] Food update failed for "
                    + player.getUniqueId() + ": " + failure.getMessage());
        }
    }

    private double hungerCapacity(PlayerProfile profile) {
        var config = context.plugin().getConfig();
        int startLevel = Math.max(1, config.getInt("core.vitality.start-level", 1));
        int capLevel = Math.max(startLevel, config.getInt("core.vitality.cap-level",
                ((Platinum) context.plugin()).getProgressionService().maximumLevel()));
        double start = bounded(config.getDouble("core.vitality.hunger.start", 100.0D), 100.0D, 200.0D);
        double maximum = bounded(config.getDouble("core.vitality.hunger.maximum", 200.0D), start, 200.0D);
        return PlayerVitalityMath.capacityAtLevel(profile.level(), startLevel, capLevel, start, maximum);
    }

    private double depletionMultiplier(int level) {
        var config = context.plugin().getConfig();
        int startLevel = Math.max(1, config.getInt("core.vitality.start-level", 1));
        int capLevel = Math.max(startLevel, config.getInt("core.vitality.cap-level",
                ((Platinum) context.plugin()).getProgressionService().maximumLevel()));
        double start = clamp(config.getDouble("core.vitality.hunger.base-depletion-multiplier", 1.0D), 0.05D, 2.0D);
        double maximum = clamp(config.getDouble("core.vitality.hunger.maximum-level-depletion-multiplier", 0.5D), 0.05D, start);
        if (capLevel == startLevel) return maximum;
        double progress = (double) (Math.max(startLevel, Math.min(capLevel, level)) - startLevel)
                / (double) (capLevel - startLevel);
        return start + (maximum - start) * progress;
    }

    private static void storeHungerState(PlayerProfile profile, PlayerVitalityMath.HungerState state) {
        profile.setStatistic(HUNGER, state.hunger());
        profile.setStatistic(SATURATION, state.saturation());
        profile.setStatistic(EXHAUSTION, state.exhaustion());
    }

    private void restorePersistedHealth(Player player) {
        if (player == null || !player.isOnline()) return;
        try {
            PlayerProfile profile = profiles.profiles().getOrLoad(player.getUniqueId());
            double original = profile.statistic(ORIGINAL_HEALTH_BASE);
            if (original > 0.0D) {
                originalHealthBases.put(player.getUniqueId(), original);
                restoreHealthAttribute(player);
            }
        } catch (IOException | RuntimeException failure) {
            context.plugin().getLogger().warning("[Vitality] Could not restore prior health scaling for "
                    + player.getUniqueId() + ": " + failure.getMessage());
        }
    }

    private void restoreHealthAttribute(Player player) {
        Double original = originalHealthBases.get(player.getUniqueId());
        if (original == null) {
            try {
                PlayerProfile profile = profiles.profiles().get(player.getUniqueId()).orElse(null);
                if (profile != null && profile.statistic(ORIGINAL_HEALTH_BASE) > 0.0D) {
                    original = profile.statistic(ORIGINAL_HEALTH_BASE);
                }
            } catch (RuntimeException ignored) { }
        }
        if (original == null) return;
        AttributeInstance attribute = player.getAttribute(Attribute.MAX_HEALTH);
        if (attribute == null) return;
        attribute.setBaseValue(original);
        player.setHealthScaled(false);
        if (player.getHealth() > attribute.getValue()) player.setHealth(attribute.getValue());
    }

    private static double bounded(double value, double minimum, double maximum) {
        return Double.isFinite(value) ? Math.max(minimum, Math.min(maximum, value)) : minimum;
    }

    private static double clamp(double value, double minimum, double maximum) {
        return Double.isFinite(value) ? Math.max(minimum, Math.min(maximum, value)) : minimum;
    }

    private static FoodValue foodValue(Material material) {
        return switch (material) {
            case APPLE, CHORUS_FRUIT -> new FoodValue(4, 0.3D);
            case BAKED_POTATO -> new FoodValue(5, 0.6D);
            case BEETROOT -> new FoodValue(1, 0.6D);
            case BEETROOT_SOUP, MUSHROOM_STEW, RABBIT_STEW, SUSPICIOUS_STEW -> new FoodValue(
                    material == Material.RABBIT_STEW ? 10 : 6, 0.6D);
            case BREAD -> new FoodValue(5, 0.6D);
            case CARROT, POTATO -> new FoodValue(material == Material.CARROT ? 3 : 1, 0.6D);
            case COOKED_BEEF, COOKED_PORKCHOP -> new FoodValue(8, 0.8D);
            case COOKED_CHICKEN -> new FoodValue(6, 0.6D);
            case COOKED_MUTTON, COOKED_SALMON -> new FoodValue(6, 0.8D);
            case COOKED_COD, COOKED_RABBIT -> new FoodValue(5, 0.6D);
            case COOKIE -> new FoodValue(2, 0.1D);
            case DRIED_KELP -> new FoodValue(1, 0.3D);
            case ENCHANTED_GOLDEN_APPLE, GOLDEN_APPLE -> new FoodValue(4, 1.2D);
            case GOLDEN_CARROT -> new FoodValue(6, 1.2D);
            case GLOW_BERRIES, SWEET_BERRIES -> new FoodValue(2, 0.1D);
            case HONEY_BOTTLE -> new FoodValue(6, 0.1D);
            case MELON_SLICE -> new FoodValue(2, 0.3D);
            case PUMPKIN_PIE -> new FoodValue(8, 0.3D);
            case BEEF, PORKCHOP -> new FoodValue(3, 0.3D);
            case CHICKEN -> new FoodValue(2, 0.3D);
            case COD, SALMON -> new FoodValue(2, 0.1D);
            case TROPICAL_FISH, PUFFERFISH -> new FoodValue(1, 0.1D);
            case MUTTON -> new FoodValue(2, 0.3D);
            case RABBIT -> new FoodValue(3, 0.3D);
            case ROTTEN_FLESH -> new FoodValue(4, 0.1D);
            case SPIDER_EYE -> new FoodValue(2, 0.8D);
            case POISONOUS_POTATO -> new FoodValue(2, 0.3D);
            default -> material.isEdible() ? new FoodValue(2, 0.3D) : null;
        };
    }

    private record FoodValue(double foodPoints, double saturationModifier) { }

    private final class VitalityListener implements Listener {
        @EventHandler public void onJoin(PlayerJoinEvent event) {
            context.runTaskLater(() -> {
                if (enabled) reconcilePlayer(event.getPlayer());
                else restorePersistedHealth(event.getPlayer());
            }, 1L);
        }

        @EventHandler public void onRespawn(PlayerRespawnEvent event) {
            context.runTaskLater(() -> {
                if (enabled) reconcilePlayer(event.getPlayer());
                else restorePersistedHealth(event.getPlayer());
            }, 1L);
        }

        @EventHandler(priority = EventPriority.LOWEST)
        public void onQuit(PlayerQuitEvent event) {
            UUID playerId = event.getPlayer().getUniqueId();
            try {
                if (profiles.profiles().get(playerId).isPresent()) profiles.profiles().save(playerId);
            } catch (IOException | RuntimeException failure) {
                context.plugin().getLogger().warning("[Vitality] Could not save final hunger state for "
                        + playerId + ": " + failure.getMessage());
            }
            originalHealthBases.remove(playerId);
            pendingFoodConsumption.remove(playerId);
        }

        @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
        public void onExhaustion(EntityExhaustionEvent event) {
            if (!enabled || !(event.getEntity() instanceof Player player)
                    || player.getGameMode() == GameMode.CREATIVE
                    || player.getGameMode() == GameMode.SPECTATOR) return;
            event.setCancelled(true);
            applyExhaustion(player, event.getExhaustion());
        }

        @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
        public void onVanillaFoodLevelChange(FoodLevelChangeEvent event) {
            if (!enabled || !(event.getEntity() instanceof Player player)
                    || player.getGameMode() == GameMode.CREATIVE
                    || player.getGameMode() == GameMode.SPECTATOR) return;
            event.setCancelled(true);
            if (pendingFoodConsumption.contains(player.getUniqueId())) return;
            // Translate external event-driven hunger adjustments into the virtual pool.
            try {
                PlayerProfile profile = profiles.profiles().getOrLoad(player.getUniqueId());
                double capacity = hungerCapacity(profile);
                double delta = event.getFoodLevel() - player.getFoodLevel();
                double hunger = clamp(profile.statistic(HUNGER) + delta * 5.0D, 0.0D, capacity);
                profile.setStatistic(HUNGER, hunger);
                profile.setStatistic(SATURATION, Math.min(profile.statistic(SATURATION), hunger));
                player.setFoodLevel(PlayerVitalityMath.nativeFoodLevel(hunger, capacity));
                player.setSaturation(0.0F);
                player.setExhaustion(0.0F);
            } catch (IOException | RuntimeException failure) {
                context.plugin().getLogger().warning("[Vitality] External hunger adjustment failed for "
                        + player.getUniqueId() + ": " + failure.getMessage());
            }
        }

        @EventHandler(priority = EventPriority.LOWEST)
        public void onConsumeStart(PlayerItemConsumeEvent event) {
            if (!enabled || event.isCancelled()) return;
            Player player = event.getPlayer();
            if (player.getGameMode() == GameMode.CREATIVE
                    || player.getGameMode() == GameMode.SPECTATOR
                    || !event.getItem().getType().isEdible()) return;
            pendingFoodConsumption.add(player.getUniqueId());
        }

        @EventHandler(priority = EventPriority.MONITOR)
        public void onConsumeFinish(PlayerItemConsumeEvent event) {
            Player player = event.getPlayer();
            UUID playerId = player.getUniqueId();
            if (!enabled || event.isCancelled()) {
                pendingFoodConsumption.remove(playerId);
                return;
            }
            Material material = event.getItem().getType();
            if (!material.isEdible() || !pendingFoodConsumption.contains(playerId)) {
                pendingFoodConsumption.remove(playerId);
                return;
            }
            try {
                context.runTaskLater(() -> {
                    pendingFoodConsumption.remove(playerId);
                    if (enabled && player.isOnline()) applyFood(player, material);
                }, 1L);
            } catch (RuntimeException shuttingDown) {
                pendingFoodConsumption.remove(playerId);
            }
        }
    }

    private void reconcilePlayer(Player player) {
        if (player == null || !player.isOnline()) return;
        try {
            PlayerProfile profile = profiles.profiles().getOrLoad(player.getUniqueId());
            reconcileHealth(player, profile);
            reconcileHunger(player, profile);
            profiles.profiles().save(player.getUniqueId());
        } catch (IOException | RuntimeException failure) {
            context.plugin().getLogger().warning("[Vitality] Player reconciliation failed for "
                    + player.getUniqueId() + ": " + failure.getMessage());
        }
    }
}
