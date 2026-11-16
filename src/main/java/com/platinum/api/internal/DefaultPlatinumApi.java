package com.platinum.api.internal;

import com.platinum.Platinum;
import com.platinum.api.PlatinumApi;
import com.platinum.core.module.FeatureRegistry;
import com.platinum.core.module.ModuleRegistry;
import com.platinum.core.profile.PlayerProfile;
import com.platinum.core.profile.ProgressionService;
import org.bukkit.Bukkit;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

/** Default immutable-snapshot facade registered through Bukkit ServicesManager. */
public final class DefaultPlatinumApi implements PlatinumApi {

    private final Platinum plugin;

    public DefaultPlatinumApi(Platinum plugin) {
        this.plugin = Objects.requireNonNull(plugin, "plugin");
        if (this.plugin.storageScope().isTest()) {
            throw new IllegalStateException("The public Platinum API is unavailable in Test Mode.");
        }
    }

    @Override
    public ApiVersion version() {
        return VERSION;
    }

    @Override
    public String implementationVersion() {
        return plugin.getPluginMeta().getVersion();
    }

    @Override
    public List<ModuleStatus> modules() {
        if (!available()) return List.of();
        return plugin.getModuleRegistry().snapshots().stream()
                .map(snapshot -> new ModuleStatus(snapshot.id(), snapshot.displayName(),
                        snapshot.state().name()))
                .toList();
    }

    @Override
    public Optional<ModuleStatus> module(String moduleId) {
        if (!available() || moduleId == null || moduleId.isBlank()) return Optional.empty();
        String id = moduleId.trim().toLowerCase(Locale.ROOT);
        return modules().stream().filter(snapshot -> snapshot.id().equals(id)).findFirst();
    }

    @Override
    public List<FeatureStatus> features() {
        if (!available()) return List.of();
        return plugin.getModuleRegistry().featureSnapshots().values().stream()
                .map(this::featureStatus)
                .toList();
    }

    @Override
    public Optional<FeatureStatus> feature(String featureId) {
        if (!available() || featureId == null || featureId.isBlank()) return Optional.empty();
        FeatureRegistry.Snapshot snapshot = plugin.getModuleRegistry().featureSnapshots()
                .get(featureId.trim().toLowerCase(Locale.ROOT));
        return Optional.ofNullable(snapshot).map(this::featureStatus);
    }

    @Override
    public boolean isFeatureEnabled(String featureId) {
        return available() && featureId != null
                && plugin.getModuleRegistry().isFeatureEnabled(featureId);
    }

    @Override
    public boolean hasCapability(CommandSender actor, String capabilityId) {
        if (!available() || actor == null || capabilityId == null || capabilityId.isBlank()) return false;
        try {
            return plugin.getCapabilityService().allows(actor, capabilityId);
        } catch (IllegalStateException unavailable) {
            return false;
        }
    }

    @Override
    public Optional<ProgressionSnapshot> progression(CommandSender requester, UUID playerId) {
        if (!available() || requester == null || playerId == null) return Optional.empty();
        if (!Bukkit.isPrimaryThread()) {
            throw new IllegalStateException("Progression snapshots must be read on the server thread.");
        }
        boolean self = requester instanceof Player player && player.getUniqueId().equals(playerId);
        if (!self && !hasCapability(requester, "admin.progression.inspect")) return Optional.empty();
        try {
            if (plugin.getPlayerProfileModule() == null
                    || plugin.getModuleRegistry().stateOf("profiles")
                    != com.platinum.core.module.ModuleState.ENABLED) {
                return Optional.empty();
            }
            PlayerProfile profile = plugin.getPlayerProfileModule().profiles()
                    .get(playerId).orElse(null);
            if (profile == null) return Optional.empty();
            ProgressionService.ProgressSnapshot snapshot =
                    plugin.getProgressionService().snapshot(profile);
            return Optional.of(new ProgressionSnapshot(snapshot.level(), snapshot.totalExperience(),
                    snapshot.currentLevelThreshold(), snapshot.nextLevelThreshold(),
                    snapshot.experienceIntoLevel(), snapshot.experienceRemaining(),
                    snapshot.percentComplete(), snapshot.maximumLevelReached()));
        } catch (IllegalStateException unavailable) {
            return Optional.empty();
        }
    }

    private boolean available() {
        return plugin.isEnabled() && plugin.getModuleRegistry() != null;
    }

    private FeatureStatus featureStatus(FeatureRegistry.Snapshot snapshot) {
        return new FeatureStatus(snapshot.id(), snapshot.ownerModuleId(), snapshot.state().name(),
                snapshot.reason(), snapshot.dependencies());
    }
}
