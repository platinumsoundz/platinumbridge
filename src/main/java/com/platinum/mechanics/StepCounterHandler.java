package com.platinum.mechanics;

import com.platinum.Platinum;
import com.platinum.core.profile.PlayerProfile;
import com.platinum.core.profile.PlayerProfileService;
import org.bukkit.block.BlockFace;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerMoveEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.event.player.PlayerTeleportEvent;

import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Tracks grounded movement distance.
 *
 * The historical getSteps API is retained for compatibility with existing
 * placeholders and reward calculations. The value is now stored as the
 * explicitly named movement.distance profile statistic when profiles are
 * available, with a transient fallback for installations that disable profiles.
 */
public class StepCounterHandler implements Listener {
    private static final String DISTANCE_STATISTIC = "movement.distance";

    private final Platinum plugin;
    private final Map<UUID, Double> transientStepCount = new ConcurrentHashMap<>();

    public StepCounterHandler(Platinum plugin) {
        this.plugin = plugin;
    }

    @EventHandler(ignoreCancelled = true)
    public void onMove(PlayerMoveEvent event) {
        if (event.getTo() == null || event instanceof PlayerTeleportEvent) {
            return;
        }

        if (event.getFrom().getWorld() == null
                || !event.getFrom().getWorld().equals(event.getTo().getWorld())) {
            return;
        }

        double distance = event.getFrom().distance(event.getTo());
        if (!Double.isFinite(distance) || distance <= 0.0D) {
            return;
        }

        // Preserve the existing grounded-only rule, evaluated at the destination.
        if (event.getTo().getBlock().getRelative(BlockFace.DOWN).getType().isAir()) {
            return;
        }

        Player player = event.getPlayer();
        Optional<PlayerProfile> profile = loadedProfile(player);
        if (profile.isPresent()) {
            profile.get().addStatistic(DISTANCE_STATISTIC, distance);
        } else {
            UUID playerId = player.getUniqueId();
            transientStepCount.merge(playerId, distance, Double::sum);
        }
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent event) {
        transientStepCount.remove(event.getPlayer().getUniqueId());
    }

    /**
     * Kept under its legacy name so existing reward and placeholder callers
     * remain source-compatible. The value represents grounded movement distance,
     * not literal footstep count.
     */
    public double getSteps(Player player) {
        Optional<PlayerProfile> profile = loadedProfile(player);
        return profile.map(value -> value.statistic(DISTANCE_STATISTIC))
                .orElseGet(() -> transientStepCount.getOrDefault(player.getUniqueId(), 0.0D));
    }

    private Optional<PlayerProfile> loadedProfile(Player player) {
        try {
            PlayerProfileService profiles = plugin.getPlayerProfileModule().profiles();
            return profiles.get(player.getUniqueId());
        } catch (IllegalStateException unavailable) {
            // Keep legacy behaviour if the profile module is disabled or not ready.
            return Optional.empty();
        }
    }
}
