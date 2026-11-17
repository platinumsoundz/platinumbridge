package com.platinum.core.explorer;

import com.platinum.core.module.ModuleContext;
import com.platinum.config.ConfigReloadParticipant;
import org.bukkit.configuration.ConfigurationSection;

import java.util.Set;
import com.platinum.core.module.PlatinumModule;
import com.platinum.core.diagnostics.DiagnosticPhase;
import com.platinum.core.diagnostics.DiagnosticSeverity;

import java.io.IOException;
import java.util.logging.Logger;

/**
 * Owns Atlas persistence, explicit landmark discovery and Explorer's Scope.
 * Player-facing listeners are opt-in and ownership-gated. Automatic chunk
 * scanning remains inactive until a verified protection adapter is available.
 */
public final class ExplorerModule implements PlatinumModule, ConfigReloadParticipant {
    private DiscoveryRegistry discoveries;
    private AtlasScanBudget scanBudget;
    private ExplorerScopeService scopeService;
    private DiscoveryStore discoveryStore;
    private DiscoveryService discoveryService;
    private AtlasScanScheduler<org.bukkit.Chunk> scanScheduler;
    private AtlasLandmarkCatalog landmarkCatalog;
    private AtlasRewardLedger rewardLedger;
    private AtlasWaypointStore waypointStore;
    private ExplorerScopeListener scopeListener;

    @Override
    public String id() {
        return "explorer";
    }

    @Override
    public String displayName() {
        return "World Atlas and Explorer's Scope";
    }

    @Override
    public java.util.List<com.platinum.core.module.FeatureRegistry.Definition> features() {
        return java.util.List.of(
                new com.platinum.core.module.FeatureRegistry.Definition(
                        "atlas.landmark-discovery", "core.atlas.landmarks.enabled", java.util.List.of(), false),
                new com.platinum.core.module.FeatureRegistry.Definition(
                        "explorer.scope", "core.explorer.scope.enabled", java.util.List.of(), false)
        );
    }

    @Override
    public void enable(ModuleContext context) {
        if (context.storageScope().isTest()) {
            context.markBlocked("Explorer gameplay remains disabled in Test Mode until discovery rewards, profiles, inventory, waypoints and world effects are isolated.");
            return;
        }
        discoveries = new DiscoveryRegistry();
        boolean discoveryPersistenceReady = true;
        discoveryStore = new DiscoveryStore(context.plugin().getDataFolder().toPath(),
                context.storageScope(), context.plugin().getLogger());
        try {
            for (DiscoveryRecord record : discoveryStore.load(discoveries.maximumRecords())) {
                discoveries.record(record);
            }
        } catch (IOException failure) {
            discoveryPersistenceReady = false;
            if (context.diagnostics() != null) {
                context.diagnostics().record(DiagnosticSeverity.ERROR, id(),
                        DiagnosticPhase.BOOTSTRAP,
                        "Atlas discovery history could not be loaded; discovery writes are disabled to preserve the original file.",
                        failure);
            } else {
                context.plugin().getLogger().severe("[Atlas] Discovery history could not be loaded; "
                        + "discovery writes are disabled to preserve the original file: " + failure.getMessage());
            }
        }
        discoveryService = new DiscoveryService(discoveries, discoveryStore,
                context.plugin().getLogger());
        rewardLedger = new AtlasRewardLedger(context.plugin().getDataFolder().toPath(),
                context.storageScope(), context.plugin().getLogger());
        try {
            rewardLedger.load();
        } catch (IOException failure) {
            if (context.diagnostics() != null) {
                context.diagnostics().record(DiagnosticSeverity.ERROR, id(),
                        DiagnosticPhase.BOOTSTRAP,
                        "Atlas reward ledger could not be loaded; rewards are disabled for this session.",
                        failure);
            } else {
                context.plugin().getLogger().severe("[Atlas] Reward ledger could not be loaded: "
                        + failure.getMessage());
            }
            rewardLedger = null;
        }
        waypointStore = new AtlasWaypointStore(context.plugin().getDataFolder().toPath(),
                context.storageScope(), context.plugin().getLogger());
        try {
            waypointStore.load();
        } catch (IOException failure) {
            context.plugin().getLogger().severe("[Atlas] Waypoint storage unavailable; original file preserved: "
                    + failure.getMessage());
            waypointStore = null;
        }
        scanBudget = AtlasScanBudget.conservativeDefaults();
        scanScheduler = new AtlasScanScheduler<>(
                new BukkitLoadedChunkSource(world ->
                        context.worldProfile(world).kind()
                                == com.platinum.core.world.WorldProfile.Kind.PLATINUM
                                && context.isPlatinumFeatureEnabled("atlas.discovery", world)),
                DiscoveryProtection.denyAll(),
                chunk -> { /* No scanner is activated until a verified protection adapter exists. */ },
                scanBudget, System::nanoTime, context.plugin().getLogger());
        scopeService = new ExplorerScopeService();
        landmarkCatalog = AtlasLandmarkCatalog.load(null);
        if (context.isFeatureEnabled("atlas.landmark-discovery")) {
            try {
                landmarkCatalog = AtlasLandmarkCatalog.load(
                        context.plugin().getConfig().getConfigurationSection("core.atlas"));
                if (discoveryPersistenceReady) {
                    context.registerFeatureListener("atlas.landmark-discovery",
                            new AtlasLandmarkListener(context, landmarkCatalog, discoveryService, rewardLedger,
                                    Math.max(0L, Math.min(1_000_000L, context.plugin().getConfig()
                                            .getLong("core.atlas.reward-points-per-discovery", 1L)))));
                    context.plugin().getLogger().info("[Atlas] Loaded " + landmarkCatalog.size()
                            + " configured landmarks; discovery still requires explicit Platinum ownership.");
                } else {
                    context.plugin().getLogger().severe("[Atlas] Landmark discovery listener was not enabled "
                            + "because discovery history could not be loaded safely.");
                }
            } catch (RuntimeException invalidCatalog) {
                if (context.diagnostics() != null) {
                    context.diagnostics().record(DiagnosticSeverity.WARNING, id(),
                            DiagnosticPhase.VALIDATION,
                            "Atlas landmark catalogue is invalid; proximity discovery remains disabled.",
                            invalidCatalog);
                } else {
                    context.plugin().getLogger().warning("[Atlas] Landmark catalogue invalid: "
                            + invalidCatalog.getMessage());
                }
            }
        }
        if (context.isFeatureEnabled("explorer.scope")) {
            double range = context.plugin().getConfig().getDouble("core.explorer.scope.maximum-range", 24.0);
            long cooldown = context.plugin().getConfig().getLong("core.explorer.scope.cooldown-ms", 1200L);
            if (context.plugin() instanceof com.platinum.Platinum platinum) {
                ExplorerScopeListener listener = new ExplorerScopeListener(context, scopeService,
                        platinum.getCapabilityService(), range, cooldown);
                if (context.registerFeatureListener("explorer.scope", listener).isPresent()) {
                    scopeListener = listener;
                }
            }
        }
    }

    @Override
    public String participantId() {
        return "explorer-scope";
    }

    @Override
    public boolean owns(String path) {
        return "core.explorer.scope.maximum-range".equals(path)
                || "core.explorer.scope.cooldown-ms".equals(path);
    }

    @Override
    public PreparedChange prepare(ConfigurationSection current, ConfigurationSection candidate,
                                  Set<String> changedPaths) {
        if (scopeListener == null || changedPaths.isEmpty()
                || changedPaths.stream().anyMatch(path -> !owns(path))) {
            throw new IllegalStateException("Explorer Scope is unavailable for a service-owned reload.");
        }
        ExplorerScopeListener.Settings previous = scopeListener.settings();
        ExplorerScopeListener.Settings requested = new ExplorerScopeListener.Settings(
                candidate.getDouble("core.explorer.scope.maximum-range", 24.0D),
                candidate.getLong("core.explorer.scope.cooldown-ms", 1_200L));
        return new PreparedChange() {
            @Override public void apply() { scopeListener.applySettings(requested); }
            @Override public void rollback() { scopeListener.applySettings(previous); }
            @Override public boolean verify() { return requested.equals(scopeListener.settings()); }
        };
    }

    public boolean isScopeConfigReloadAvailable() {
        return scopeListener != null;
    }

    public DiscoveryRegistry discoveries() {
        if (discoveries == null) throw new IllegalStateException("Explorer module is not enabled.");
        return discoveries;
    }

    public DiscoveryService discoveryService() {
        if (discoveryService == null) throw new IllegalStateException("Explorer module is not enabled.");
        return discoveryService;
    }

    public DiscoveryStore discoveryStore() {
        if (discoveryStore == null) throw new IllegalStateException("Explorer module is not enabled.");
        return discoveryStore;
    }

    public AtlasScanBudget scanBudget() {
        if (scanBudget == null) throw new IllegalStateException("Explorer module is not enabled.");
        return scanBudget;
    }

    public AtlasScanScheduler<org.bukkit.Chunk> scanScheduler() {
        if (scanScheduler == null) throw new IllegalStateException("Explorer module is not enabled.");
        return scanScheduler;
    }

    public AtlasWaypointStore waypointStore() {
        if (waypointStore == null) throw new IllegalStateException("Atlas waypoint storage is unavailable.");
        return waypointStore;
    }

    public AtlasRewardLedger rewardLedger() {
        if (rewardLedger == null) throw new IllegalStateException("Atlas reward ledger is unavailable.");
        return rewardLedger;
    }

    public AtlasLandmarkCatalog landmarkCatalog() {
        if (landmarkCatalog == null) throw new IllegalStateException("Explorer module is not enabled.");
        return landmarkCatalog;
    }

    public ExplorerScopeService scopeService() {
        if (scopeService == null) throw new IllegalStateException("Explorer module is not enabled.");
        return scopeService;
    }
}
