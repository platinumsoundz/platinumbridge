package com.platinum.core.profile;

import com.platinum.core.module.ModuleContext;
import com.platinum.core.module.PlatinumModule;
import com.platinum.api.event.PlatinumProfileLoadedEvent;
import org.bukkit.Bukkit;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.entity.Player;
import org.bukkit.plugin.java.JavaPlugin;

import java.io.IOException;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;
import org.bukkit.permissions.PermissionAttachment;

/**
 * Loads and saves Platinum-owned player profiles for active sessions.
 */
public final class PlayerProfileModule implements PlatinumModule {

    private PlayerProfileService profiles;
    private PlayerOnboardingService onboarding;
    private JavaPlugin plugin;
    private UUID ownerId;
    private final Map<UUID, PermissionAttachment> testerAttachments = new LinkedHashMap<>();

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
        onboarding = new PlayerOnboardingService();
        try {
            ownerId = new OwnerIdentityService(plugin).resolve(
                    plugin.getConfig().getString("core.setup.owner-uuid", "")).orElse(null);
        } catch (IOException failure) {
            ownerId = null;
            plugin.getLogger().severe("[Owner] Owner identity could not be verified; tester permissions remain disabled: "
                    + failure.getMessage());
        }
        context.registerListener(new SessionListener());
        context.plugin().getServer().getOnlinePlayers().forEach(this::loadSession);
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
        testerAttachments.values().forEach(PermissionAttachment::remove);
        testerAttachments.clear();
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

    public PlayerOnboardingService onboarding() {
        if (onboarding == null) {
            throw new IllegalStateException("Player onboarding service is not enabled.");
        }
        return onboarding;
    }

    private void loadSession(Player player) {
        java.util.UUID playerId = player.getUniqueId();
        ProfileLoadResult result;
        try {
            result = profiles.loadWithStatus(playerId);
        } catch (IOException exception) {
            plugin.getLogger().severe("Could not load profile for " + playerId + ": " + exception.getMessage());
            player.sendMessage("§cYour Platinum profile could not be loaded. No new profile or starter rewards were created. Please contact staff.");
            return;
        }

        PlayerProfile profile = result.profile();
        long now = System.currentTimeMillis();
        profile.recordJoin(now);
        String notice = null;
        if (result.newlyCreated() && !profile.isOnboardingStepComplete("welcome.message-shown")) {
            profile.completeOnboardingStep("welcome.message-shown", now);
            notice = "§bWelcome to Platinum! §fYour profile is ready. Open §e/platinum§f for the menu or §e/platinum onboarding§f for the optional quick start.";
        } else if (result.recoveredFromBackup()
                && !profile.isOnboardingStepComplete("recovery.backup-notice-shown")) {
            profile.completeOnboardingStep("recovery.backup-notice-shown", now);
            notice = "§eYour Platinum profile was restored from a recovery backup. Please contact staff if anything appears to be missing.";
        }

        boolean sessionSaved = false;
        try {
            profiles.save(playerId);
            sessionSaved = true;
        } catch (IOException exception) {
            plugin.getLogger().severe("Could not save profile session metadata for " + playerId
                    + ": " + exception.getMessage());
        }
        if (sessionSaved) {
            Bukkit.getPluginManager().callEvent(new PlatinumProfileLoadedEvent(playerId,
                    result.newlyCreated(), result.recoveredFromBackup(), profile.level(), profile.experience()));
        }
        applyOwnerTesterAccess(player);
        if (notice != null) player.sendMessage(notice);
    }

    private void applyOwnerTesterAccess(Player player) {
        PermissionAttachment previous = testerAttachments.remove(player.getUniqueId());
        if (previous != null) previous.remove();
        if (ownerId == null || !ownerId.equals(player.getUniqueId())
                || !plugin.getConfig().getBoolean("core.tester.enabled", true)) {
            return;
        }
        PermissionAttachment attachment = player.addAttachment(plugin);
        attachment.setPermission("platinum.admin", true);
        attachment.setPermission("platinum.developer", true);
        attachment.setPermission("platinum.tombstone.admin", true);
        attachment.setPermission("platinum.population.manage", true);
        attachment.setPermission("platinum.population.spawn", true);
        attachment.setPermission("platinum.population.remove", true);
        attachment.setPermission("platinum.population.debug", true);
        attachment.setPermission("platinum.population.admin", true);
        attachment.setPermission("platinum.dungeons.instance.bypass", true);
        testerAttachments.put(player.getUniqueId(), attachment);
        player.sendMessage("§bPlatinum Owner Tester access enabled for this session.");
    }

    private final class SessionListener implements Listener {

        @EventHandler
        public void onJoin(PlayerJoinEvent event) {
            loadSession(event.getPlayer());
        }

        @EventHandler
        public void onQuit(PlayerQuitEvent event) {
            PermissionAttachment attachment = testerAttachments.remove(event.getPlayer().getUniqueId());
            if (attachment != null) attachment.remove();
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
