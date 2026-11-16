package com.platinum.core.ability;

import com.platinum.Platinum;
import com.platinum.core.module.ModuleContext;
import com.platinum.core.module.PlatinumModule;
import com.platinum.core.survival.SurvivalModule;
import net.kyori.adventure.text.Component;
import org.bukkit.GameMode;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerMoveEvent;
import org.bukkit.event.player.PlayerQuitEvent;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * First aerial traversal slice: optional stamina upkeep while using vanilla
 * Elytra. Vanilla glide physics remain untouched; no client mod is required.
 */
public final class AerialTraversalModule implements PlatinumModule, Listener {
    private final Map<UUID, Long> lastUpkeep = new HashMap<>();
    private Platinum plugin;
    private SurvivalModule survival;
    private ModuleContext moduleContext;

    @Override public String id() { return "aerial-traversal"; }
    @Override public String displayName() { return "Aerial Traversal & Elytra"; }
    @Override public java.util.List<String> dependencies() {
        return java.util.List.of("survival", "profiles", "ui");
    }

    @Override
    public java.util.List<com.platinum.core.module.FeatureRegistry.Definition> features() {
        return java.util.List.of(
                new com.platinum.core.module.FeatureRegistry.Definition(
                        "flight.core", "core.flight.enabled", java.util.List.of(), false),
                new com.platinum.core.module.FeatureRegistry.Definition(
                        "flight.elytra-enhanced-control", "core.flight.elytra.enhanced-control",
                        java.util.List.of("flight.core"), false)
        );
    }

    @Override
    public void enable(ModuleContext context) {
        if (context.storageScope().isTest()) {
            context.markBlocked("Aerial traversal listeners remain disabled in Test Mode until player movement and world interaction state are isolated.");
            return;
        }
        moduleContext = context;
        plugin = (Platinum) context.plugin();
        survival = plugin.getSurvivalModule();
        if (context.isFeatureEnabled("flight.elytra-enhanced-control")) context.registerListener(this);
    }

    @EventHandler(ignoreCancelled = true)
    public void onGlideMove(PlayerMoveEvent event) {
        Player player = event.getPlayer();
        if (!player.isGliding() || player.getGameMode() == GameMode.CREATIVE
                || player.getGameMode() == GameMode.SPECTATOR
                || moduleContext == null || !moduleContext.isFeatureEnabled("flight.elytra-enhanced-control")) return;
        long now = System.currentTimeMillis();
        long interval = Math.max(250L, plugin.getConfig().getLong(
                "core.flight.elytra.stamina-interval-ms", 1000L));
        long previous = lastUpkeep.getOrDefault(player.getUniqueId(), 0L);
        if (now - previous < interval) return;
        lastUpkeep.put(player.getUniqueId(), now);
        double cost = Math.max(0.0D, plugin.getConfig().getDouble(
                "core.flight.elytra.stamina-cost", 2.0D));
        if (!survival.consumeStamina(player, "elytra glide", cost)) {
            player.setGliding(false);
            plugin.getUiModule().service().actionBarOwned(player, "aerial-traversal",
                    "You're too exhausted to maintain enhanced gliding.", 45, 40L);
        }
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent event) {
        lastUpkeep.remove(event.getPlayer().getUniqueId());
    }

    @Override
    public void disable() {
        lastUpkeep.clear();
        moduleContext = null;
    }
}
