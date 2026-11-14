package com.platinum.core.explorer;

import com.platinum.core.module.ModuleContext;
import com.platinum.core.world.WorldProfileContext;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.serializer.legacy.LegacyComponentSerializer;
import org.bukkit.Location;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerMoveEvent;

import java.util.List;
import java.io.IOException;

/** Player proximity trigger for explicitly configured, per-player Atlas landmarks. */
public final class AtlasLandmarkListener implements Listener {
    private static String legacyColor(NamedTextColor color) {
        String serialized = LegacyComponentSerializer.legacySection()
                .serialize(Component.text(" ", color));
        return serialized.substring(0, 2);
    }

    private final ModuleContext context;
    private final AtlasLandmarkCatalog catalog;
    private final DiscoveryService discoveries;
    private final AtlasRewardLedger rewards;
    private final long rewardPoints;

    public AtlasLandmarkListener(ModuleContext context, AtlasLandmarkCatalog catalog,
                                 DiscoveryService discoveries, AtlasRewardLedger rewards,
                                 long rewardPoints) {
        this.context = context;
        this.catalog = catalog;
        this.discoveries = discoveries;
        this.rewards = rewards;
        this.rewardPoints = Math.max(0L, Math.min(1_000_000L, rewardPoints));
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
                player.sendMessage(legacyColor(NamedTextColor.GOLD) + "Atlas discovered: " + legacyColor(NamedTextColor.YELLOW)
                        + landmark.displayName());
            } else if (result == DiscoveryRecordResult.PERSISTENCE_FAILED) {
                player.sendMessage(legacyColor(NamedTextColor.RED) + "Atlas found " + landmark.displayName()
                        + ", but your discovery could not be saved yet. Stay nearby and it will retry.");
            } else if (result == DiscoveryRecordResult.CAPACITY_REACHED) {
                player.sendMessage(legacyColor(NamedTextColor.RED) + "Your Atlas discovery journal is full. Please contact staff.");
            }
            if (rewards != null && rewardPoints > 0L
                    && result != DiscoveryRecordResult.PERSISTENCE_FAILED
                    && result != DiscoveryRecordResult.CAPACITY_REACHED) {
                try {
                    AtlasRewardLedger.ClaimResult reward = rewards.claim(
                            profile.worldName(), profile.profile().id(), player.getUniqueId(),
                            landmark.discoveryId(), rewardPoints);
                    if (reward == AtlasRewardLedger.ClaimResult.AWARDED) {
                        player.sendMessage(legacyColor(NamedTextColor.GOLD) + "+" + rewardPoints
                                + " Atlas point" + (rewardPoints == 1 ? "" : "s"));
                    }
                } catch (IOException failure) {
                    player.sendMessage(legacyColor(NamedTextColor.RED)
                            + "Your Atlas reward could not be saved yet. Stay near the landmark and it will retry.");
                }
            }
        }
    }
}
