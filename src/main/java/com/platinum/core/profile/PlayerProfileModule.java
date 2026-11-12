package com.platinum.core.profile;

import com.platinum.core.module.ModuleContext;
import com.platinum.core.module.PlatinumModule;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.plugin.java.JavaPlugin;

import java.io.IOException;

/**
 * Loads and saves Platinum-owned player profiles for active sessions.
 */
public final class PlayerProfileModule implements PlatinumModule {

    private PlayerProfileService profiles;
    private JavaPlugin plugin;

    @Override
    public String id() {
        return "profiles";
    }

    @Override
    public String displayName() {
        return "Player Profiles";
    }

    @Override
    public void enable(ModuleContext context) {
        plugin = context.plugin();
        profiles = new PlayerProfileService(plugin);
        context.registerListener(new SessionListener());
        context.plugin().getServer().getOnlinePlayers().forEach(player -> load(player.getUniqueId()));
        // Bound the interval so hostile or accidental config values cannot
        // overflow tick conversion or silently disable routine profile saves.
        long autosaveSeconds = Math.max(30L, Math.min(3_600L,
                context.plugin().getConfig().getLong("core.profiles.autosave-seconds", 300L)));
        long autosaveTicks = autosaveSeconds * 20L;
        context.runTaskTimer(() -> profiles.saveAll(), autosaveTicks, autosaveTicks);
        plugin.getLogger().info("[Profiles] Autosave enabled every " + autosaveSeconds + " seconds.");
    }

    @Override
    public void disable() {
        if (profiles != null) {
            profiles.saveAll();
        }
    }

    public PlayerProfileService profiles() {
        if (profiles == null) {
            throw new IllegalStateException("Player profile module is not enabled.");
        }
        return profiles;
    }

    private void load(java.util.UUID playerId) {
        try {
            var result = profiles.loadWithStatus(playerId);
            result.profile().recordJoin(System.currentTimeMillis());
            profiles.save(playerId);
        } catch (IOException exception) {
            throw new PlayerProfileService.ProfileStorageException(
                    "Failed to load player profile " + playerId, exception);
        }
    }

    private final class SessionListener implements Listener {

        @EventHandler
        public void onJoin(PlayerJoinEvent event) {
            try {
                var result = profiles.loadWithStatus(event.getPlayer().getUniqueId());
                result.profile().recordJoin(System.currentTimeMillis());
                profiles.save(event.getPlayer().getUniqueId());
            } catch (IOException exception) {
                contextLog("Could not load profile for " + event.getPlayer().getUniqueId(), exception);
                event.getPlayer().sendMessage("§cYour Platinum profile could not be loaded. Please contact staff.");
            }
        }

        @EventHandler
        public void onQuit(PlayerQuitEvent event) {
            try {
                profiles.get(event.getPlayer().getUniqueId()).ifPresent(profile ->
                        profile.recordLeave(System.currentTimeMillis()));
                profiles.unload(event.getPlayer().getUniqueId());
            } catch (IOException exception) {
                contextLog("Could not save profile for " + event.getPlayer().getUniqueId(), exception);
            }
        }

        private void contextLog(String message, Exception exception) {
            plugin.getLogger().severe(message + ": " + exception.getMessage());
        }

    }
}
