package com.platinum.core.explorer;

import com.platinum.core.module.ModuleContext;
import com.platinum.core.world.WorldProfileContext;
import org.bukkit.ChatColor;
import org.bukkit.Location;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerMoveEvent;

import java.util.List;

/** Player proximity trigger for explicitly configured, per-player Atlas landmarks. */
public final class AtlasLandmarkListener implements Listener {
    private final ModuleContext context;
    private final AtlasLandmarkCatalog catalog;
    private final DiscoveryService discoveries;

    public AtlasLandmarkListener(ModuleContext context, AtlasLandmarkCatalog catalog,
                                 DiscoveryService discoveries) {
        this.context = context;
        this.catalog = catalog;
        this.discoveries = discoveries;
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onMove(PlayerMoveEvent event) {
        Location from = event.getFrom();
        Location to = event.getTo();
        if (to == null || from.getWorld() == null || to.getWorld() == null
                || !from.getWorld().equals(to.getWorld())
                || (from.getBlockX() == to.getBlockX()
                && from.getBlockY() == to.getBlockY()
                && from.getBlockZ() == to.getBlockZ())) return;

        Player player = event.getPlayer();
        WorldProfileContext profile = context.worldProfile(player);
        if (profile.profile().kind() != com.platinum.core.world.WorldProfile.Kind.PLATINUM
                || !context.isPlatinumFeatureEnabled("atlas.discovery", player)) return;

        List<AtlasLandmark> candidates = catalog.inWorld(profile.worldName(), profile.profile().id());
        for (AtlasLandmark landmark : candidates) {
            double dx = to.getX() - landmark.x();
            double dy = to.getY() - landmark.y();
            double dz = to.getZ() - landmark.z();
            if (dx * dx + dy * dy + dz * dz > landmark.radius() * landmark.radius()) continue;

            DiscoveryRecordResult result = discoveries.discover(
                    profile.worldName(), profile.profile().id(), landmark.discoveryId(), player.getUniqueId());
            if (result == DiscoveryRecordResult.CREATED) {
                player.sendMessage(ChatColor.GOLD + "Atlas discovered: " + ChatColor.YELLOW
                        + landmark.displayName());
            } else if (result == DiscoveryRecordResult.PERSISTENCE_FAILED) {
                player.sendMessage(ChatColor.RED + "Atlas found " + landmark.displayName()
                        + ", but your discovery could not be saved yet. Stay nearby and it will retry.");
            } else if (result == DiscoveryRecordResult.CAPACITY_REACHED) {
                player.sendMessage(ChatColor.RED + "Your Atlas discovery journal is full. Please contact staff.");
            }
        }
    }
}
