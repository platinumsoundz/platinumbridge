package com.platinum.core.combat;

import com.platinum.Platinum;
import com.platinum.core.profile.PlayerProfile;
import org.bukkit.Location;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Player;
import org.bukkit.entity.Projectile;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.entity.PlayerDeathEvent;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.event.player.PlayerTeleportEvent;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/** Safe-zone PvP policy and restart-aware player-vs-player combat tagging. */
public final class CombatRulesListener implements Listener {
    private final Platinum plugin;
    private final CombatTagService tags;
    private final List<CombatSafeZone> safeZones;
    private final Map<UUID, Long> lastPersistedTag = new HashMap<>();

    public CombatRulesListener(Platinum plugin) {
        this.plugin = plugin;
        long duration = Math.max(1_000L, Math.min(600_000L,
                plugin.getConfig().getLong("core.combat.tag-duration-ms", 15_000L)));
        this.tags = new CombatTagService(duration);
        this.safeZones = loadSafeZones();
    }

    @EventHandler(priority = EventPriority.LOWEST, ignoreCancelled = true)
    public void protectSafeZones(EntityDamageByEntityEvent event) {
        Player target = event.getEntity() instanceof Player player ? player : null;
        Player attacker = playerDamager(event.getDamager());
        boolean targetProtected = target != null && isSafe(target.getLocation());
        boolean attackerProtected = attacker != null && isSafe(attacker.getLocation());
        if (targetProtected || attackerProtected) {
            event.setCancelled(true);
            if (attacker != null && plugin.getConfig().getBoolean("core.combat.safe-zones.notify", true)) {
                attacker.sendMessage("§eCombat is disabled inside protected safe zones.");
            }
        }
    }

    /** War relations affect only hostile player-vs-player damage; safe-zone protection remains authoritative. */
    @EventHandler(priority = EventPriority.NORMAL, ignoreCancelled = true)
    public void applyWarCombatModifier(EntityDamageByEntityEvent event) {
        if (!(event.getEntity() instanceof Player target)) return;
        Player attacker=playerDamager(event.getDamager());
        if(attacker==null||attacker.equals(target)||isSafe(attacker.getLocation())||isSafe(target.getLocation()))return;
        try {
            var diplomacy=plugin.getCommunityModule().diplomacy();
            if(!diplomacy.isAtWar(attacker.getUniqueId(),target.getUniqueId()))return;
            double multiplier=plugin.getConfig().getDouble("core.community.diplomacy.war-damage-multiplier",1.10D);
            if(!Double.isFinite(multiplier))multiplier=1.10D;
            multiplier=Math.max(1.0D,Math.min(2.0D,multiplier));
            event.setDamage(event.getDamage()*multiplier);
        } catch(RuntimeException unavailable) {
            // Missing diplomacy data must never grant extra combat damage.
        }
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void tagSuccessfulPlayerCombat(EntityDamageByEntityEvent event) {
        if (!(event.getEntity() instanceof Player target) || event.getFinalDamage() <= 0.0D) return;
        Player attacker = playerDamager(event.getDamager());
        if (attacker == null || attacker.equals(target)
                || isSafe(attacker.getLocation()) || isSafe(target.getLocation())) return;
        long now = System.currentTimeMillis();
        tag(attacker, now);
        tag(target, now);
    }

    @EventHandler
    public void restoreTag(PlayerJoinEvent event) {
        PlayerProfile profile = profile(event.getPlayer());
        if (profile == null) return;
        long until = profile.longStatistic(CombatTagService.PROFILE_EXPIRY_KEY);
        if (tags.restore(event.getPlayer().getUniqueId(), until, System.currentTimeMillis()) > 0L) {
            event.getPlayer().sendMessage("§cYou are still combat tagged. Teleports are restricted until the tag expires.");
        }
    }

    @EventHandler(ignoreCancelled = true)
    public void restrictTaggedTeleport(PlayerTeleportEvent event) {
        Player player = event.getPlayer();
        if (!tags.isTagged(player.getUniqueId(), System.currentTimeMillis())) return;
        if (event.getCause() == PlayerTeleportEvent.TeleportCause.PLUGIN
                && plugin.getConfig().getBoolean("core.combat.allow-plugin-teleports-while-tagged", true)) return;
        event.setCancelled(true);
        player.sendMessage("§cYou cannot teleport while combat tagged.");
    }

    @EventHandler
    public void clearTagOnDeath(PlayerDeathEvent event) {
        Player player = event.getEntity();
        tags.clear(player.getUniqueId());
        PlayerProfile profile = profile(player);
        if (profile != null) {
            profile.setLongStatistic(CombatTagService.PROFILE_EXPIRY_KEY, 0L);
            saveTagProfile(player, true);
        }
        lastPersistedTag.remove(player.getUniqueId());
    }

    @EventHandler(priority = EventPriority.LOWEST)
    public void onQuit(PlayerQuitEvent event) {
        Player player = event.getPlayer();
        if (!tags.isTagged(player.getUniqueId(), System.currentTimeMillis())) {
            lastPersistedTag.remove(player.getUniqueId());
            return;
        }
        String policy = plugin.getConfig().getString("core.combat.logout-policy", "keep-tag");
        if ("clear-tag".equalsIgnoreCase(policy)) {
            tags.clear(player.getUniqueId());
            PlayerProfile profile = profile(player);
            if (profile != null) {
                profile.setLongStatistic(CombatTagService.PROFILE_EXPIRY_KEY, 0L);
                saveTagProfile(player, true);
            }
            plugin.getLogger().info("[Combat] Cleared combat tag on logout for " + player.getUniqueId() + ".");
        } else {
            PlayerProfile profile = profile(player);
            if (profile != null) saveTagProfile(player, true);
            plugin.getLogger().info("[Combat] " + player.getUniqueId()
                    + " disconnected while combat tagged; the remaining tag is retained until expiry.");
        }
        lastPersistedTag.remove(player.getUniqueId());
    }

    private void tag(Player player, long now) {
        long until = tags.tag(player, now);
        PlayerProfile profile = profile(player);
        if (profile != null) {
            profile.setLongStatistic(CombatTagService.PROFILE_EXPIRY_KEY, until);
            saveTagProfile(player, false);
        }
    }

    private void saveTagProfile(Player player, boolean force) {
        PlayerProfile profile = profile(player);
        if (profile == null) return;
        long until = profile.longStatistic(CombatTagService.PROFILE_EXPIRY_KEY);
        long previous = lastPersistedTag.getOrDefault(player.getUniqueId(), 0L);
        if (!force && until - previous < 5_000L) return;
        try {
            plugin.getPlayerProfileModule().profiles().save(player.getUniqueId());
            lastPersistedTag.put(player.getUniqueId(), until);
        } catch (java.io.IOException | RuntimeException failure) {
            plugin.getLogger().warning("[Combat] Could not persist combat-tag state for "
                    + player.getUniqueId() + ": " + failure.getMessage());
        }
    }

    private PlayerProfile profile(Player player) {
        try {
            return plugin.getPlayerProfileModule().profiles().get(player.getUniqueId()).orElse(null);
        } catch (RuntimeException unavailable) {
            return null;
        }
    }

    private boolean isSafe(Location location) {
        if (!featureEnabled("combat.safe-zones")
                || location == null || location.getWorld() == null) return false;
        String world = location.getWorld().getName();
        return safeZones.stream().anyMatch(zone ->
                zone.contains(world, location.getX(), location.getY(), location.getZ()));
    }

    private List<CombatSafeZone> loadSafeZones() {
        List<CombatSafeZone> zones = new ArrayList<>();
        if (!plugin.getConfig().getBoolean("core.combat.safe-zones.enabled", true)) return List.of();
        List<Map<?, ?>> configured = plugin.getConfig().getMapList("core.combat.safe-zones.regions")
                .stream().limit(256).toList();
        for (Map<?, ?> entry : configured) {
            try {
                Object worldValue = entry.get("world");
                if (!(worldValue instanceof String world) || world.isBlank()) {
                    throw new IllegalArgumentException("Missing safe-zone world name.");
                }
                zones.add(new CombatSafeZone(world,
                        number(entry, "min-x"), number(entry, "min-y"), number(entry, "min-z"),
                        number(entry, "max-x"), number(entry, "max-y"), number(entry, "max-z")));
            } catch (RuntimeException invalid) {
                plugin.getLogger().warning("[Combat] Ignoring invalid safe-zone entry: " + invalid.getMessage());
            }
        }
        return List.copyOf(zones);
    }

    private static double number(Map<?, ?> entry, String key) {
        Object value = entry.get(key);
        if (!(value instanceof Number number)) throw new IllegalArgumentException("Missing numeric " + key);
        return number.doubleValue();
    }

    private static Player playerDamager(Entity entity) {
        if (entity instanceof Projectile projectile && projectile.getShooter() instanceof Player player) {
            return player;
        }
        return entity instanceof Player player ? player : null;
    }
    private boolean featureEnabled(String featureId) {
        var registry = plugin.getModuleRegistry();
        return registry != null && registry.isFeatureEnabled(featureId);
    }

}
