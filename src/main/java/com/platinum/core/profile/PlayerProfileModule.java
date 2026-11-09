package com.platinum.core.profile;

import com.platinum.core.module.ModuleContext;
import com.platinum.core.module.PlatinumModule;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerQuitEvent;

import java.io.IOException;

/**
 * Loads and saves Platinum-owned player profiles for active sessions.
 */
public final class PlayerProfileModule implements PlatinumModule {

    private PlayerProfileService profiles;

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
        profiles = new PlayerProfileService(context.plugin());
        context.registerListener(new SessionListener());
        context.plugin().getServer().getOnlinePlayers().forEach(player -> load(player.getUniqueId()));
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
            profiles.load(playerId);
        } catch (IOException exception) {
            throw new PlayerProfileService.ProfileStorageException(
                    "Failed to load player profile " + playerId, exception);
        }
    }

    private final class SessionListener implements Listener {

        @EventHandler
        public void onJoin(PlayerJoinEvent event) {
            try {
                profiles.load(event.getPlayer().getUniqueId());
            } catch (IOException exception) {
                contextLog("Could not load profile for " + event.getPlayer().getUniqueId(), exception);
                event.getPlayer().sendMessage("§cYour Platinum profile could not be loaded. Please contact staff.");
            }
        }

        @EventHandler
        public void onQuit(PlayerQuitEvent event) {
            try {
                profiles.unload(event.getPlayer().getUniqueId());
            } catch (IOException exception) {
                contextLog("Could not save profile for " + event.getPlayer().getUniqueId(), exception);
            }
        }

        private void contextLog(String message, Exception exception) {
            profilesPlugin().getLogger().severe(message + ": " + exception.getMessage());
        }

        private org.bukkit.plugin.java.JavaPlugin profilesPlugin() {
            return org.bukkit.plugin.java.JavaPlugin.getProvidingPlugin(PlayerProfileModule.class);
        }
    }
}
