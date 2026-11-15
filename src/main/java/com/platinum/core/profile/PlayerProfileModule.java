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

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;
import org.bukkit.permissions.PermissionAttachment;
import com.platinum.Platinum;
import com.platinum.core.economy.EconomyResult;
import org.bukkit.configuration.file.YamlConfiguration;
import java.math.BigDecimal;
import java.nio.ByteBuffer;
import java.nio.channels.FileChannel;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.nio.file.StandardOpenOption;
import java.nio.file.AtomicMoveNotSupportedException;

/**
 * Loads and saves Platinum-owned player profiles for active sessions.
 */
public final class PlayerProfileModule implements PlatinumModule {

    private PlayerProfileService profiles;
    private PlayerOnboardingService onboarding;
    private JavaPlugin plugin;
    private ModuleContext moduleContext;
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
        moduleContext = context;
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
            resolveOwnerAfterProfileSave();
            Bukkit.getPluginManager().callEvent(new PlatinumProfileLoadedEvent(playerId,
                    result.newlyCreated(), result.recoveredFromBackup(), profile.level(), profile.experience()));
        }
        if (ownerId != null && ownerId.equals(playerId)) {
            if (moduleContext != null) {
                moduleContext.runTaskLater(() -> applyOwnerTesterAccess(player), 0L);
            }
        }
        if (notice != null) player.sendMessage(notice);
    }


    private void resolveOwnerAfterProfileSave() {
        if (ownerId != null || plugin == null) return;
        try {
            ownerId = new OwnerIdentityService(plugin).resolve(
                    plugin.getConfig().getString("core.setup.owner-uuid", "")).orElse(null);
        } catch (IOException failure) {
            plugin.getLogger().severe("[Owner] Owner identity remains unassigned after a profile was saved: "
                    + failure.getMessage());
        }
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
        try {
            applyMaximumTesterProgress(player);
            topUpTesterBalance(player);
            player.sendMessage("§bPlatinum Owner Tester access enabled: maximum progression, registered abilities and test funds are ready.");
        } catch (Exception failure) {
            PermissionAttachment failedAttachment = testerAttachments.remove(player.getUniqueId());
            if (failedAttachment != null) failedAttachment.remove();
            player.sendMessage("§cOwner Tester setup was incomplete. Tester permissions were withheld; the existing backup has been preserved.");
            plugin.getLogger().severe("[Owner Tester] Setup failed for " + player.getUniqueId() + ": " + failure.getMessage());
        }
    }


    private void applyMaximumTesterProgress(Player player) throws IOException {
        UUID id = player.getUniqueId();
        Path backup = plugin.getDataFolder().toPath().resolve("profile-exports").resolve(id + ".profile.yml");
        Path statePath = testerStatePath();
        YamlConfiguration state = loadTesterState(statePath);
        String stateOwner = state.getString("owner-uuid", "");
        if (!stateOwner.isBlank() && !stateOwner.equalsIgnoreCase(id.toString())) {
            throw new IOException("Tester state belongs to another owner UUID.");
        }
        boolean backupReady = state.getBoolean("profile-backup-ready", false);
        if (!backupReady) {
            if (Files.exists(backup, LinkOption.NOFOLLOW_LINKS)) {
                throw new IOException("A profile export already exists and is not marked as the tester restore point; refusing to use or overwrite it.");
            }
            profiles.exportProfile(id);
            state.set("owner-uuid", id.toString());
            state.set("profile-backup-ready", true);
            saveTesterState(statePath, state);
        } else if (Files.isSymbolicLink(backup) || !Files.isRegularFile(backup, LinkOption.NOFOLLOW_LINKS)
                || Files.size(backup) > 16L * 1024L * 1024L) {
            throw new IOException("The saved tester profile restore point is unsafe or missing.");
        }

        PlayerProfile profile = profiles.get(id).orElseThrow(
                () -> new IllegalStateException("Owner profile is not loaded."));
        var progression = ((Platinum) plugin).getProgressionService();
        progression.setLevel(profile, progression.maximumLevel());
        var skills = ((Platinum) plugin).getSkillProgressionModule().service();
        for (String skill : skills.skills()) {
            int max = skills.definition(skill).maximumLevel();
            profile.setLongStatistic("skills." + skill + ".experience",
                    skills.xpRequiredForLevel(skill, max));
            profile.setLongStatistic("skills." + skill + ".level", max);
        }
        var abilities = ((Platinum) plugin).getAbilityModule().service().definitions();
        abilities.keySet().forEach(profile::unlockAbility);
        profiles.save(id);
    }

    private void topUpTesterBalance(Player player) throws IOException {
        var economy = ((Platinum) plugin).getEconomyModule().service();
        BigDecimal current = economy.balance(player.getUniqueId());
        if (current == null) throw new IOException("Native economy is unavailable.");
        Path state = testerStatePath();
        YamlConfiguration yaml = loadTesterState(state);
        String storedOwner = yaml.getString("owner-uuid", "");
        if (storedOwner.isBlank()) {
            yaml.set("owner-uuid", player.getUniqueId().toString());
            yaml.set("starting-balance", current.toPlainString());
            saveTesterState(state, yaml);
        } else if (!storedOwner.equalsIgnoreCase(player.getUniqueId().toString())) {
            throw new IOException("Tester state belongs to a different owner UUID.");
        }
        BigDecimal target = new BigDecimal("1000000000000.00");
        if (current.compareTo(target) >= 0) return;
        BigDecimal amount = target.subtract(current).setScale(2);
        EconomyResult result = economy.deposit(player.getUniqueId(), amount,
                "owner-tester-topup-" + UUID.randomUUID(), "Owner Tester balance top-up; audited test funds.");
        if (!result.successful()) throw new IOException("Audited tester balance top-up failed: " + result.message());
    }

    private Path testerStatePath() {
        return plugin.getDataFolder().toPath().resolve("owner-tester-state.yml");
    }

    private YamlConfiguration loadTesterState(Path path) throws IOException {
        if (!Files.exists(path, LinkOption.NOFOLLOW_LINKS)) return new YamlConfiguration();
        YamlConfiguration yaml = new YamlConfiguration();
        try {
            yaml.loadFromString(new String(readTesterStateNoFollow(path), StandardCharsets.UTF_8));
        } catch (org.bukkit.configuration.InvalidConfigurationException invalid) {
            throw new IOException("Tester state file is invalid.", invalid);
        }
        return yaml;
    }

    private byte[] readTesterStateNoFollow(Path path) throws IOException {
        if (!safeTesterFile(path)) throw new IOException("Tester state file is not a safe regular file.");
        try (FileChannel channel = FileChannel.open(path, StandardOpenOption.READ, LinkOption.NOFOLLOW_LINKS)) {
            long initialSize = channel.size();
            if (initialSize > 8192L) throw new IOException("Tester state file exceeds its size limit.");
            ByteArrayOutputStream output = new ByteArrayOutputStream((int) initialSize);
            ByteBuffer buffer = ByteBuffer.allocate(4096);
            long total = 0L;
            while (true) {
                int read = channel.read(buffer);
                if (read < 0) break;
                if (read == 0) continue;
                total += read;
                if (total > 8192L) throw new IOException("Tester state file exceeds its size limit.");
                buffer.flip();
                byte[] chunk = new byte[buffer.remaining()];
                buffer.get(chunk);
                output.write(chunk);
                buffer.clear();
            }
            if (total != initialSize || channel.size() != initialSize) {
                throw new IOException("Tester state file changed while it was being read.");
            }
            return output.toByteArray();
        }
    }

    private void saveTesterState(Path path, YamlConfiguration yaml) throws IOException {
        Path parent = path.toAbsolutePath().normalize().getParent();
        if (parent == null || !safeTesterDirectory(parent)) {
            throw new IOException("Tester state directory is unsafe.");
        }
        Files.createDirectories(parent);
        if (!safeTesterDirectory(parent)) throw new IOException("Tester state directory became unsafe.");
        Path temporary = path.resolveSibling(path.getFileName() + ".tmp");
        if (!safeTesterFileIfPresent(path) || !safeTesterFileIfPresent(temporary)) {
            throw new IOException("Tester state path is unsafe.");
        }
        byte[] bytes = yaml.saveToString().getBytes(StandardCharsets.UTF_8);
        try (FileChannel channel = FileChannel.open(temporary, StandardOpenOption.CREATE,
                StandardOpenOption.TRUNCATE_EXISTING, StandardOpenOption.WRITE, LinkOption.NOFOLLOW_LINKS)) {
            ByteBuffer buffer = ByteBuffer.wrap(bytes);
            while (buffer.hasRemaining()) channel.write(buffer);
            channel.force(true);
        }
        try {
            YamlConfiguration candidate = new YamlConfiguration();
            try {
                candidate.loadFromString(new String(readTesterStateNoFollow(temporary), StandardCharsets.UTF_8));
            } catch (org.bukkit.configuration.InvalidConfigurationException invalid) {
                throw new IOException("Tester state candidate failed YAML validation.", invalid);
            }
            if (!yaml.getString("owner-uuid", "").equals(candidate.getString("owner-uuid", ""))) {
                throw new IOException("Tester state candidate did not preserve its owner identity.");
            }
            try {
                Files.move(temporary, path, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
            } catch (AtomicMoveNotSupportedException unsupported) {
                throw new IOException("Atomic tester state write is unavailable.", unsupported);
            }
        } finally {
            Files.deleteIfExists(temporary);
        }
    }

    private static boolean safeTesterFileIfPresent(Path path) {
        if (!safeTesterDirectory(path.toAbsolutePath().normalize().getParent())) return false;
        return !Files.exists(path, LinkOption.NOFOLLOW_LINKS)
                || (Files.isRegularFile(path, LinkOption.NOFOLLOW_LINKS) && !Files.isSymbolicLink(path));
    }

    private static boolean safeTesterFile(Path path) {
        return safeTesterFileIfPresent(path)
                && Files.isRegularFile(path, LinkOption.NOFOLLOW_LINKS);
    }

    private static boolean safeTesterDirectory(Path directory) {
        Path current = directory;
        while (current != null) {
            if (Files.isSymbolicLink(current)) return false;
            if (Files.exists(current, LinkOption.NOFOLLOW_LINKS)
                    && !Files.isDirectory(current, LinkOption.NOFOLLOW_LINKS)) return false;
            current = current.getParent();
        }
        return true;
    }

    public UUID ownerId() { return ownerId; }

    /** Restores the pre-tester profile and balance. The owner must be offline. */
    public String resetOwnerTester() {
        if (ownerId == null) return "Owner identity is not safely resolved; reset refused.";
        if (Bukkit.getPlayer(ownerId) != null || profiles.get(ownerId).isPresent()) {
            return "The owner must be fully offline before reset. Log out, then run /platinum tester reset.";
        }
        Path backup = plugin.getDataFolder().toPath().resolve("profile-exports").resolve(ownerId + ".profile.yml");
        if (!Files.isRegularFile(backup, LinkOption.NOFOLLOW_LINKS) || Files.isSymbolicLink(backup)) {
            return "No safe pre-tester profile backup exists; no reset was made.";
        }
        try {
            YamlConfiguration state = loadTesterState(testerStatePath());
            if (!state.getBoolean("profile-backup-ready", false)
                    || !ownerId.toString().equalsIgnoreCase(state.getString("owner-uuid", ""))
                    || !state.contains("starting-balance")) {
                return "The saved tester restore point or original balance is missing/invalid; no reset was made.";
            }
            BigDecimal baseline;
            try {
                baseline = new BigDecimal(state.getString("starting-balance", ""));
                if (baseline.signum() < 0 || baseline.scale() > 2) throw new NumberFormatException();
            } catch (RuntimeException invalidBaseline) {
                return "The saved original balance is invalid; no reset was made.";
            }
            var economy = ((Platinum) plugin).getEconomyModule().service();
            BigDecimal current = economy.balance(ownerId);
            if (current == null) return "Native economy is unavailable; no reset was made.";
            profiles.importProfile(ownerId, backup);
            BigDecimal difference = baseline.subtract(current).setScale(2);
            BigDecimal chunkLimit = new BigDecimal("1000000000000.00");
            while (difference.signum() != 0) {
                BigDecimal chunk = difference.abs().min(chunkLimit);
                EconomyResult result = difference.signum() > 0
                        ? economy.deposit(ownerId, chunk, "owner-tester-reset-" + UUID.randomUUID(),
                                "Restore pre-tester balance; audited reset.")
                        : economy.withdraw(ownerId, chunk, "owner-tester-reset-" + UUID.randomUUID(),
                                "Restore pre-tester balance; audited reset.");
                if (!result.successful()) return "Profile restored, but balance restoration failed: " + result.message();
                difference = difference.signum() > 0 ? difference.subtract(chunk) : difference.add(chunk);
            }
            plugin.getConfig().set("core.tester.enabled", false);
            plugin.saveConfig();
            return "Owner profile and original balance restored. Owner Tester is now disabled.";
        } catch (Exception failure) {
            plugin.getLogger().severe("[Owner Tester] Reset failed: " + failure.getMessage());
            return "Tester reset failed safely: " + failure.getMessage();
        }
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
