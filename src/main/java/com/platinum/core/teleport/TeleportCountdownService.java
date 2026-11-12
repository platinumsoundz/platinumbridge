package com.platinum.core.teleport;

import com.platinum.Platinum;
import com.platinum.core.combat.CombatTagService;
import com.platinum.core.profile.PlayerProfile;
import org.bukkit.Location;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.event.player.PlayerMoveEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.event.player.PlayerTeleportEvent;
import org.bukkit.scheduler.BukkitRunnable;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import java.util.function.BooleanSupplier;

/**
 * Shared five-second, interruptible countdown for Platinum-owned teleports.
 * The inventory is closed immediately. Movement, damage, combat tagging,
 * disconnects and competing teleports cancel the pending arrival.
 */
public final class TeleportCountdownService implements Listener {
    private static final long COUNTDOWN_TICKS = 100L;
    private static final double MOVEMENT_EPSILON_SQUARED = 0.0001D;

    private final Platinum plugin;
    private final Map<UUID, PendingTeleport> pending = new HashMap<>();

    public TeleportCountdownService(Platinum plugin) {
        this.plugin = plugin;
    }

    public boolean begin(Player player, Location destination, String successMessage,
                         BooleanSupplier destinationStillSafe, Runnable onSuccess) {
        if (player == null || !player.isOnline() || destination == null
                || destination.getWorld() == null || destinationStillSafe == null
                || pending.containsKey(player.getUniqueId()) || isCombatTagged(player)
                || !destinationStillSafe.getAsBoolean()) {
            return false;
        }

        Location origin = player.getLocation().clone();
        Location target = destination.clone();
        UUID id = player.getUniqueId();
        player.closeInventory();
        PendingTeleport operation = new PendingTeleport(origin, target, successMessage,
                destinationStillSafe, onSuccess);
        pending.put(id, operation);
        player.sendMessage("§eTeleport starting in 5 seconds. Stay still — moving or taking damage cancels it.");
        player.sendActionBar("§eTeleporting in 5 seconds • Stay still");

        operation.task = new BukkitRunnable() {
            private long elapsed;

            @Override
            public void run() {
                Player current = plugin.getServer().getPlayer(id);
                if (current == null || !current.isOnline()) {
                    cancelPending(id, "Teleport cancelled because you went offline.", false);
                    cancel();
                    return;
                }
                if (isCombatTagged(current) || !destinationStillSafe.getAsBoolean()) {
                    cancelPending(id, "§cTeleport cancelled: combat or destination safety check.", true);
                    cancel();
                    return;
                }
                elapsed += 20L;
                if (elapsed >= COUNTDOWN_TICKS) {
                    pending.remove(id);
                    cancel();
                    boolean moved = current.teleport(target, PlayerTeleportEvent.TeleportCause.PLUGIN);
                    if (moved) {
                        current.sendMessage(successMessage == null || successMessage.isBlank()
                                ? "§aTeleport complete." : successMessage);
                        if (onSuccess != null) onSuccess.run();
                    } else {
                        current.sendMessage("§cTeleport failed; you have not been moved.");
                    }
                    return;
                }
                int seconds = (int) ((COUNTDOWN_TICKS - elapsed + 19L) / 20L);
                current.sendActionBar("§eTeleporting in " + seconds + " seconds • Stay still");
            }
        };
        operation.task.runTaskTimer(plugin, 20L, 20L);
        return true;
    }

    @EventHandler(ignoreCancelled = true)
    public void onMove(PlayerMoveEvent event) {
        PendingTeleport operation = pending.get(event.getPlayer().getUniqueId());
        if (operation == null || event.getTo() == null) return;
        Location from = event.getFrom();
        Location to = event.getTo();
        if (from.getWorld() != to.getWorld()
                || from.distanceSquared(to) > MOVEMENT_EPSILON_SQUARED) {
            cancelPending(event.getPlayer().getUniqueId(),
                    "§cTeleport cancelled because you moved. Find cover and try again.", true);
        }
    }

    @EventHandler(ignoreCancelled = true)
    public void onDamage(EntityDamageEvent event) {
        if (event.getEntity() instanceof Player player && event.getFinalDamage() > 0.0D) {
            cancelPending(player.getUniqueId(),
                    "§cTeleport cancelled because you took damage.", true);
        }
    }

    @EventHandler(ignoreCancelled = true)
    public void onCompetingTeleport(PlayerTeleportEvent event) {
        cancelPending(event.getPlayer().getUniqueId(),
                "§cTeleport countdown cancelled by another teleport.", true);
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent event) {
        cancelPending(event.getPlayer().getUniqueId(), null, false);
    }

    public void cancelAll() {
        for (UUID id : java.util.List.copyOf(pending.keySet())) {
            cancelPending(id, null, false);
        }
    }

    private boolean isCombatTagged(Player player) {
        try {
            if (plugin.getPlayerProfileModule() == null) return true;
            PlayerProfile profile = plugin.getPlayerProfileModule().profiles()
                    .get(player.getUniqueId()).orElse(null);
            return profile == null
                    || profile.longStatistic(CombatTagService.PROFILE_EXPIRY_KEY) > System.currentTimeMillis();
        } catch (RuntimeException unavailable) {
            return true;
        }
    }

    private void cancelPending(UUID id, String message, boolean notify) {
        PendingTeleport operation = pending.remove(id);
        if (operation == null) return;
        if (operation.task != null) operation.task.cancel();
        Player player = plugin.getServer().getPlayer(id);
        if (notify && player != null && player.isOnline() && message != null) {
            player.sendMessage(message);
        }
    }

    private static final class PendingTeleport {
        private final Location origin;
        private final Location destination;
        private final String successMessage;
        private final BooleanSupplier destinationStillSafe;
        private final Runnable onSuccess;
        private BukkitRunnable task;

        private PendingTeleport(Location origin, Location destination, String successMessage,
                                BooleanSupplier destinationStillSafe, Runnable onSuccess) {
            this.origin = origin;
            this.destination = destination;
            this.successMessage = successMessage;
            this.destinationStillSafe = destinationStillSafe;
            this.onSuccess = onSuccess;
        }
    }
}
