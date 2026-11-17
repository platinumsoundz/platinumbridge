package com.platinum;

import com.platinum.config.ConfigurationEngine;
import com.platinum.core.module.ModuleRegistry;
import com.platinum.core.diagnostics.DiagnosticPhase;
import com.platinum.core.diagnostics.DiagnosticService;
import com.platinum.core.diagnostics.DiagnosticSeverity;
import com.platinum.core.diagnostics.RuntimeHealthMonitor;
import com.platinum.core.performance.AdaptivePerformanceService;
import com.platinum.core.diagnostics.GuardedEventRegistrar;
import com.platinum.core.diagnostics.BootstrapStageRunner;
import com.platinum.core.security.CapabilityService;
import com.platinum.core.setup.ServerSetupTransactionJournal;
import com.platinum.core.setup.ServerSetupConfigCapture;
import com.platinum.core.setup.ServerSetupYamlCodec;
import com.platinum.core.setup.ServerSetupSnapshot;
import com.platinum.api.PlatinumApi;
import com.platinum.api.internal.DefaultPlatinumApi;
import org.bukkit.plugin.ServicePriority;
import com.platinum.core.integration.PluginInventoryEntry;
import com.platinum.core.integration.PluginInventoryService;
import com.platinum.core.integration.BukkitPluginLookup;
import com.platinum.core.integration.LegacyIntegrationRegistry;
import com.platinum.core.integration.AdapterObservation;
import com.platinum.core.integration.ViaVersionAdapter;
import com.platinum.core.world.WorldProfileConfiguration;
import com.platinum.core.world.WorldProfileContext;
import com.platinum.core.world.WorldProfileContextResolver;
import com.platinum.core.world.FeatureOwnershipService;
import com.platinum.core.profile.PlayerProfileModule;
import com.platinum.core.profile.ProgressionService;
import com.platinum.core.profile.CharacterBuildModule;
import com.platinum.core.profile.ProgressionGameplayModule;
import com.platinum.core.profile.ProgressionUnlockService;
import com.platinum.core.profile.SkillProgressionModule;
import com.platinum.core.ability.AbilityModule;
import com.platinum.core.ability.MovementAbilityModule;
import com.platinum.core.ability.AerialTraversalModule;
import com.platinum.core.combat.CombatModule;
import com.platinum.core.item.ItemModule;
import com.platinum.core.item.EquipmentMasteryModule;
import com.platinum.core.content.ContentModule;
import com.platinum.core.platform.PlatformModule;
import com.platinum.core.ui.UIModule;
import com.platinum.core.ui.HudModule;
import com.platinum.core.mob.MobProfileModule;
import com.platinum.core.mob.MobBehaviourModule;
import com.platinum.core.audit.AuditModule;
import com.platinum.core.economy.EconomyModule;
import com.platinum.core.admin.AdminModule;
import com.platinum.core.sleeve.SleeveModule;
import com.platinum.core.text.PlaceholderModule;
import com.platinum.core.shop.ShopModule;
import com.platinum.core.survival.SurvivalModule;
import com.platinum.core.survival.PlayerVitalityModule;
import com.platinum.core.survival.PlayerQualityOfLife;
import com.platinum.core.feedback.FeedbackCentre;
import com.platinum.core.starterkit.StarterKitModule;
import com.platinum.core.sleep.MajoritySleepModule;
import com.platinum.core.forge.ForgeModule;
import com.platinum.core.trade.TradeModule;
import com.platinum.core.profession.ProfessionModule;
import com.platinum.core.spawn.SpawnVillageModule;
import com.platinum.core.quest.QuestModule;
import com.platinum.core.community.CommunityModule;
import com.platinum.core.teleport.TeleportCountdownService;
import com.platinum.core.death.TombstoneService;
import com.platinum.core.property.PropertyModule;
import com.platinum.core.adventure.AdventureModule;
import com.platinum.core.population.PopulationModule;
import com.platinum.core.vehicle.VehicleModule;
import com.platinum.core.explorer.ExplorerModule;
import com.platinum.core.explorer.AtlasCommand;
import com.platinum.manager.MechanicsManager;
import com.platinum.manager.RewardsManager;
import com.platinum.command.PlatinumCommand;
import com.platinum.menu.PlatinumMenu;
import org.bukkit.command.CommandExecutor;
import org.bukkit.event.Listener;
import org.bukkit.entity.Player;
import org.bukkit.World;
import com.platinum.core.world.WorldProfile;
import com.platinum.core.identity.NetworkIdentityService;
import com.platinum.core.identity.LocalServerIdentityProvider;
import org.bukkit.plugin.java.JavaPlugin;
import java.io.IOException;

/**
 * Standalone Platinum Paper plugin entry point.
 *
 * Platinum owns its gameplay modules and persistence. No third-party plugin
 * is required to load the core plugin.
 */
public class Platinum extends JavaPlugin implements Listener {

    private static Platinum instance;

    private ConfigurationEngine configEngine;
    private MechanicsManager mechanicsManager;
    private RewardsManager rewardsManager;
    private ModuleRegistry moduleRegistry;
    private DiagnosticService diagnosticService;
    private com.platinum.core.announcement.WorldAnnouncementService announcementService;
    private com.platinum.core.setup.TestModeStorageScope storageScope;
    private volatile org.bukkit.configuration.file.FileConfiguration testModeConfigSnapshot;
    private RuntimeHealthMonitor runtimeHealthMonitor;
    private AdaptivePerformanceService adaptivePerformanceService;
    private CapabilityService capabilityService;
    private PlatinumApi platinumApi;
    private PluginInventoryService pluginInventoryService;
    private java.util.List<PluginInventoryEntry> pluginInventory = java.util.List.of();
    private java.util.List<AdapterObservation> legacyAdapterObservations = java.util.List.of();
    private WorldProfileConfiguration worldProfileConfiguration;
    private WorldProfileContextResolver worldProfileContextResolver;
    private FeatureOwnershipService featureOwnershipService;
    private com.platinum.core.world.ResourceBlockProvenanceService resourceBlockProvenanceService;
    private NetworkIdentityService networkIdentityService;
    private PlayerProfileModule playerProfileModule;
    private ProgressionService progressionService;
    private ProgressionUnlockService progressionUnlockService;
    private AbilityModule abilityModule;
    private MovementAbilityModule movementAbilityModule;
    private AerialTraversalModule aerialTraversalModule;
    private CombatModule combatModule;
    private ItemModule itemModule;
    private EquipmentMasteryModule equipmentMasteryModule;
    private ContentModule contentModule;
    private PlatformModule platformModule;
    private UIModule uiModule;
    private HudModule hudModule;
    private MobProfileModule mobProfileModule;
    private MobBehaviourModule mobBehaviourModule;
    private AuditModule auditModule;
    private EconomyModule economyModule;
    private AdminModule adminModule;
    private SleeveModule sleeveModule;
    private PlaceholderModule placeholderModule;
    private ShopModule shopModule;
    private SkillProgressionModule skillProgressionModule;
    private CharacterBuildModule characterBuildModule;
    private SurvivalModule survivalModule;
    private PlayerQualityOfLife playerQualityOfLife;
    private FeedbackCentre feedbackCentre;
    private ForgeModule forgeModule;
    private TradeModule tradeModule;
    private ProfessionModule professionModule;
    private PlatinumMenu platinumMenu;
    private SpawnVillageModule spawnVillageModule;
    private QuestModule questModule;
    private CommunityModule communityModule;
    private com.platinum.core.marketplace.MarketplaceModule marketplaceModule;
    private PropertyModule propertyModule;
    private AdventureModule adventureModule;
    private PopulationModule populationModule;
    private VehicleModule vehicleModule;
    private ExplorerModule explorerModule;
    private TeleportCountdownService teleportCountdownService;
    private TombstoneService tombstoneService;
    private com.platinum.core.dungeon.DungeonInstanceLeaseRegistry dungeonInstanceLeaseRegistry;
    private com.platinum.core.dungeon.BukkitDungeonInstanceWorldProvider dungeonInstanceWorldProvider;
    private org.bukkit.scheduler.BukkitTask pluginInventoryRefreshTask;

    /**
     * Classifies an interrupted setup transaction without attempting an
     * automatic restore. Ambiguous states are left untouched for manual review.
     */
    private void inspectSetupTransactionJournalAtStartup() {
        if (storageScope == null || storageScope.isTest()) {
            getLogger().warning("[Test Mode] LIVE setup transaction journal, config digest and backup recovery inspection are disabled; protected setup apply/recovery is unavailable.");
            return;
        }
        try {
            var journal = new ServerSetupTransactionJournal(
                    getDataFolder().toPath().resolve("setup-transaction.journal"));
            var record = journal.read();
            if (record == null) return;
            String liveDigest = null;
            try {
                var capture = ServerSetupConfigCapture.capture(
                        getDataFolder().toPath().resolve("config.yml"),
                        ServerSetupYamlCodec::parseSnapshot,
                        ServerSetupSnapshot::snapshotFingerprint);
                liveDigest = capture.sourceSha256();
            } catch (IOException | RuntimeException captureFailure) {
                getLogger().severe("[Setup Recovery] Live config could not be safely classified: "
                        + captureFailure.getMessage());
            }
            var assessment = ServerSetupTransactionJournal.assess(record, liveDigest);
            if (ServerSetupTransactionJournal.backupRequired(record.phase())
                    || !record.backupFileName().isBlank()) {
                try {
                    if (record.backupFileName().isBlank() || record.backupSha256().isBlank()) {
                        throw new IOException("Journal is missing required backup evidence");
                    }
                    var backupStore = new com.platinum.core.setup.ServerSetupConfigBackupStore(
                            getDataFolder().toPath().resolve("setup-backups"));
                    var backup = backupStore.readVerified(
                            getDataFolder().toPath().resolve("setup-backups").resolve(record.backupFileName()));
                    if (!backup.sourceFileName().equals("config.yml")
                            || !backup.sha256().equals(record.backupSha256())
                            || !backup.sha256().equals(record.originalSha256())) {
                        throw new IOException("Journal backup evidence does not match the captured original config");
                    }
                } catch (IOException | RuntimeException backupFailure) {
                    assessment = ServerSetupTransactionJournal.RecoveryAssessment.MANUAL_REVIEW;
                    getLogger().severe("[Setup Recovery] Transaction backup could not be independently verified: "
                            + backupFailure.getMessage());
                }
            }
            if (assessment == ServerSetupTransactionJournal.RecoveryAssessment.TERMINAL) {
                getLogger().info("[Setup Recovery] Previous transaction " + record.transactionId()
                        + " has a terminal, audit-reconciled state: " + record.phase() + ".");
            } else {
                getLogger().severe("[Setup Recovery] Manual review required for transaction "
                        + record.transactionId() + " (phase " + record.phase()
                        + ", assessment " + assessment + "). No automatic file restore was attempted. "
                        + "Do not run another setup apply until this journal is reconciled.");
            }
        } catch (IOException | RuntimeException journalFailure) {
            getLogger().severe("[Setup Recovery] Transaction journal could not be read safely. "
                    + "Setup apply must remain blocked; no recovery write was attempted. "
                    + journalFailure.getMessage());
        }
    }

    private boolean isTestStorageScope() {
        return storageScope != null && storageScope.isTest();
    }

    private void requireLivePluginConfigMutation() {
        if (storageScope != null) {
            ConfigurationEngine.requireLiveMutationScope(storageScope);
        }
    }

    /**
     * In Test Mode, expose a detached in-memory snapshot of the existing LIVE
     * configuration. Mutating that snapshot cannot alter JavaPlugin's cached
     * LIVE configuration object or the on-disk server-wide config.yml.
     */
    @Override
    public org.bukkit.configuration.file.FileConfiguration getConfig() {
        if (!isTestStorageScope()) return super.getConfig();
        org.bukkit.configuration.file.FileConfiguration snapshot = testModeConfigSnapshot;
        if (snapshot != null) return snapshot;
        synchronized (this) {
            if (testModeConfigSnapshot != null) return testModeConfigSnapshot;
            java.nio.file.Path configPath = getDataFolder().toPath().resolve("config.yml");
            if (java.nio.file.Files.isSymbolicLink(configPath)
                    || !java.nio.file.Files.isRegularFile(
                            configPath, java.nio.file.LinkOption.NOFOLLOW_LINKS)) {
                throw new IllegalStateException(
                        "Test Mode requires an existing regular LIVE config.yml; no default file will be created.");
            }
            // Load the real file once through JavaPlugin, then return only a
            // detached copy to plugin code running inside this test session.
            super.reloadConfig();
            testModeConfigSnapshot = detachedConfigSnapshot(super.getConfig());
            return testModeConfigSnapshot;
        }
    }

    static org.bukkit.configuration.file.YamlConfiguration detachedConfigSnapshot(
            org.bukkit.configuration.file.FileConfiguration loaded) {
        java.util.Objects.requireNonNull(loaded, "loaded");
        org.bukkit.configuration.file.YamlConfiguration detached =
                new org.bukkit.configuration.file.YamlConfiguration();
        try {
            detached.loadFromString(loaded.saveToString());
            if (loaded.getDefaults() != null) {
                detached.setDefaults(detachedDefaults(loaded.getDefaults()));
            }
            return detached;
        } catch (org.bukkit.configuration.InvalidConfigurationException malformed) {
            throw new IllegalStateException(
                    "The existing LIVE config.yml could not be copied into the Test Mode read-only snapshot.",
                    malformed);
        }
    }

    private static org.bukkit.configuration.file.YamlConfiguration detachedDefaults(
            org.bukkit.configuration.Configuration source)
            throws org.bukkit.configuration.InvalidConfigurationException {
        org.bukkit.configuration.file.YamlConfiguration copy =
                new org.bukkit.configuration.file.YamlConfiguration();
        if (source instanceof org.bukkit.configuration.file.FileConfiguration file) {
            copy.loadFromString(file.saveToString());
            return copy;
        }
        copyConfigurationSection(source, copy);
        return copy;
    }

    private static void copyConfigurationSection(
            org.bukkit.configuration.ConfigurationSection source,
            org.bukkit.configuration.ConfigurationSection target) {
        for (String key : source.getKeys(false)) {
            Object value = source.get(key);
            if (value instanceof org.bukkit.configuration.ConfigurationSection child) {
                copyConfigurationSection(child, target.createSection(key));
            } else {
                target.set(key, copyConfigurationValue(value));
            }
        }
    }

    private static Object copyConfigurationValue(Object value) {
        if (value instanceof java.util.Map<?, ?> map) {
            java.util.Map<Object, Object> copy = new java.util.LinkedHashMap<>();
            map.forEach((key, item) -> copy.put(key, copyConfigurationValue(item)));
            return copy;
        }
        if (value instanceof java.util.List<?> list) {
            java.util.List<Object> copy = new java.util.ArrayList<>(list.size());
            for (Object item : list) copy.add(copyConfigurationValue(item));
            return copy;
        }
        if (value instanceof java.util.Set<?> set) {
            java.util.Set<Object> copy = new java.util.LinkedHashSet<>();
            for (Object item : set) copy.add(copyConfigurationValue(item));
            return copy;
        }
        if (value instanceof byte[] array) return array.clone();
        if (value instanceof int[] array) return array.clone();
        if (value instanceof long[] array) return array.clone();
        if (value instanceof double[] array) return array.clone();
        if (value instanceof boolean[] array) return array.clone();
        if (value instanceof char[] array) return array.clone();
        if (value instanceof short[] array) return array.clone();
        if (value instanceof float[] array) return array.clone();
        return value;
    }

    @Override
    public void saveConfig() {
        requireLivePluginConfigMutation();
        super.saveConfig();
    }

    @Override
    public void reloadConfig() {
        requireLivePluginConfigMutation();
        super.reloadConfig();
    }

    @Override
    public void saveDefaultConfig() {
        requireLivePluginConfigMutation();
        super.saveDefaultConfig();
    }

    static void requireLivePluginResourceCopyScope(
            com.platinum.core.setup.TestModeStorageScope scope) {
        ConfigurationEngine.requireLiveMutationScope(
                java.util.Objects.requireNonNull(scope, "storageScope"));
    }

    @Override
    public void saveResource(String resourcePath, boolean replace) {
        // JavaPlugin.saveResource always targets the shared plugin data folder.
        // Test-session resources must use an explicitly scoped copy operation.
        requireLivePluginResourceCopyScope(storageScope);
        super.saveResource(resourcePath, replace);
    }

    @Override
    public void onEnable() {
        // Capture one immutable scope before any data-directory migration or
        // service construction. LIVE remains the only selectable scope until
        // owner-controlled Test Mode activation and the complete isolation gate.
        storageScope = com.platinum.core.setup.TestModeStorageScope.live();
        if (!preparePluginDataDirectory()) {
            getServer().getPluginManager().disablePlugin(this);
            return;
        }
        instance = this;
        diagnosticService = new DiagnosticService(
                getLogger(), getDataFolder().toPath(), storageScope);
        capabilityService = CapabilityService.standard();
        pluginInventoryService = new PluginInventoryService(
                getServer().getPluginManager(), getServer().getServicesManager());

        try {
            configEngine = new ConfigurationEngine(this, diagnosticService, storageScope);
            configEngine.loadConfigurations();
            announcementService = new com.platinum.core.announcement.WorldAnnouncementService(this);

            // Establish the single immutable storage scope before any legacy
            // gameplay bootstrap, provider recovery or world-provider setup.
            moduleRegistry = new ModuleRegistry(this, diagnosticService, storageScope);
            initialiseDungeonInstanceWorldProvider(moduleRegistry.storageScope());
            String configuredServerId = getConfig().getString("core.network.server-id", "standalone");
            try {
                networkIdentityService = new NetworkIdentityService(
                        new LocalServerIdentityProvider(configuredServerId));
            } catch (RuntimeException invalidServerId) {
                networkIdentityService = new NetworkIdentityService(
                        new LocalServerIdentityProvider("standalone"));
                getLogger().warning("Invalid core.network.server-id; using standalone identity until corrected.");
            }
            inspectSetupTransactionJournalAtStartup();
            worldProfileConfiguration = WorldProfileConfiguration.load(getConfig());
            worldProfileContextResolver = new WorldProfileContextResolver(
                    worldProfileConfiguration.worldProfiles(), worldProfileConfiguration.featureOwnership());
            featureOwnershipService = new FeatureOwnershipService(
                    worldProfileConfiguration.worldProfiles(), worldProfileConfiguration.featureOwnership());

            // Legacy gameplay and reward providers are LIVE-only until their
            // listener, ledger and provider side effects have complete scope support.
            if (!moduleRegistry.storageScope().isTest()) {
                mechanicsManager = new MechanicsManager(this);
                BootstrapStageRunner.runAll(diagnosticService,
                        new BootstrapStageRunner.Stage("legacy-mechanics", mechanicsManager::init));

                try {
                    rewardsManager = new RewardsManager(this, moduleRegistry.storageScope());
                } catch (RuntimeException | LinkageError failure) {
                    rewardsManager = null;
                    diagnosticService.record(DiagnosticSeverity.ERROR, "rewards",
                            DiagnosticPhase.BOOTSTRAP,
                            "Native reward ledger could not initialise; independent modules will continue.", failure);
                }
            } else {
                getLogger().warning("[Test Mode] Legacy mechanics and reward providers are disabled; their listener and reward side effects are not isolated.");
            }

            // Standalone mode: no third-party plugin bridges are loaded or required.
            // Native replacements are registered through first-party modules.

            if (!moduleRegistry.storageScope().isTest()) {
                progressionService = new ProgressionService(
                        getConfig().getLong("core.progression.base-xp-per-level", 100L),
                        getConfig().getLong("core.progression.increment-per-level", 50L),
                        getConfig().getInt("core.progression.maximum-level", 1_000_000));
                progressionUnlockService = new ProgressionUnlockService(this);
            } else {
                getLogger().warning("[Test Mode] Legacy progression bootstrap is disabled until its configuration and unlock side effects are scoped.");
            }

            // First-party modules are constructed and registered independently.
            // A failed constructor is recorded; dependent modules are then blocked
            // by the registry while unrelated modules continue.
            playerProfileModule = moduleRegistry.registerSafely("profiles", PlayerProfileModule::new);
            abilityModule = moduleRegistry.registerSafely("abilities", AbilityModule::new);
            combatModule = moduleRegistry.registerSafely("combat", CombatModule::new);
            contentModule = moduleRegistry.registerSafely("content", ContentModule::new);
            itemModule = moduleRegistry.registerSafely("items", ItemModule::new);
            equipmentMasteryModule = moduleRegistry.registerSafely("equipment-mastery", EquipmentMasteryModule::new);
            platformModule = moduleRegistry.registerSafely("platform", PlatformModule::new);
            uiModule = moduleRegistry.registerSafely("ui", UIModule::new);
            mobProfileModule = moduleRegistry.registerSafely("mob-profiles", MobProfileModule::new);
            mobBehaviourModule = moduleRegistry.registerSafely("mob-behaviours", MobBehaviourModule::new);
            auditModule = moduleRegistry.registerSafely("audit", AuditModule::new);
            economyModule = moduleRegistry.registerSafely("economy", EconomyModule::new);
            shopModule = moduleRegistry.registerSafely("shop", ShopModule::new);
            skillProgressionModule = moduleRegistry.registerSafely(
                    "skills", () -> new SkillProgressionModule(this));
            characterBuildModule = moduleRegistry.registerSafely("character-build",
                    () -> new CharacterBuildModule(this));
            professionModule = moduleRegistry.registerSafely("professions",
                    () -> new ProfessionModule(this, playerProfileModule, skillProgressionModule));
            hudModule = moduleRegistry.registerSafely("hud", HudModule::new);
            adminModule = moduleRegistry.registerSafely("admin", AdminModule::new);
            sleeveModule = moduleRegistry.registerSafely(
                    "sleeves", () -> new SleeveModule(playerProfileModule));
            placeholderModule = moduleRegistry.registerSafely("placeholders", PlaceholderModule::new);
            if (!moduleRegistry.storageScope().isTest()) {
                moduleRegistry.registerSafely(
                        "progression-gameplay", () -> new ProgressionGameplayModule(this, progressionService));
            } else {
                getLogger().warning("[Test Mode] Progression gameplay listeners and XP reward writes are disabled until their profile and reward transaction boundaries are isolated.");
            }
            survivalModule = moduleRegistry.registerSafely(
                    "survival", () -> new SurvivalModule(playerProfileModule, itemModule));
            moduleRegistry.registerSafely("vitality",
                    () -> new PlayerVitalityModule(playerProfileModule));
            moduleRegistry.registerSafely("starter-kit", StarterKitModule::new);
            moduleRegistry.registerSafely("majority-sleep", MajoritySleepModule::new);
            movementAbilityModule = moduleRegistry.registerSafely(
                    "movement-abilities", MovementAbilityModule::new);
            aerialTraversalModule = moduleRegistry.registerSafely(
                    "aerial-traversal", AerialTraversalModule::new);
            forgeModule = moduleRegistry.registerSafely("forge", ForgeModule::new);
            tradeModule = moduleRegistry.registerSafely("trade", TradeModule::new);
            spawnVillageModule = moduleRegistry.registerSafely("spawn-village", SpawnVillageModule::new);
            communityModule = moduleRegistry.registerSafely("community", CommunityModule::new);
            propertyModule = moduleRegistry.registerSafely("properties", PropertyModule::new);
            questModule = moduleRegistry.registerSafely("quests", QuestModule::new);
            marketplaceModule = moduleRegistry.registerSafely("marketplace",
                    com.platinum.core.marketplace.MarketplaceModule::new);
            adventureModule = moduleRegistry.registerSafely("adventure", AdventureModule::new);
            populationModule = moduleRegistry.registerSafely("population", PopulationModule::new);
            vehicleModule = moduleRegistry.registerSafely("vehicles", VehicleModule::new);
            explorerModule = moduleRegistry.registerSafely("explorer", ExplorerModule::new);
            moduleRegistry.enableAll();
            if (hudModule != null && hudModule.isConfigReloadAvailable()) {
                configEngine.registerReloadParticipant(hudModule);
            }
            if (explorerModule != null && explorerModule.isScopeConfigReloadAvailable()) {
                configEngine.registerReloadParticipant(explorerModule);
            }
            if (!moduleRegistry.storageScope().isTest()) {
                platinumApi = new DefaultPlatinumApi(this);
                getServer().getServicesManager().register(
                        PlatinumApi.class, platinumApi, this, ServicePriority.Normal);
            } else {
                getLogger().warning("[Test Mode] Public Platinum API registration is disabled until external callers can be isolated from LIVE services.");
            }
            teleportCountdownService = new TeleportCountdownService(this, moduleRegistry.storageScope());
            if (!storageScope.isTest()) {
                try {
                    runtimeHealthMonitor = new RuntimeHealthMonitor(this, diagnosticService, moduleRegistry, configEngine);
                    runtimeHealthMonitor.start();
                } catch (RuntimeException | LinkageError failure) {
                    runtimeHealthMonitor = null;
                    diagnosticService.record(DiagnosticSeverity.ERROR, "health-monitor", DiagnosticPhase.BOOTSTRAP,
                            "Periodic health monitoring could not start; independent startup will continue.", failure);
                }
            } else {
                getLogger().warning("[Test Mode] Runtime health monitoring is disabled until its configuration and storage observations are session-scoped.");
            }

            if (!moduleRegistry.storageScope().isTest()) {
                try {
                    adaptivePerformanceService = new AdaptivePerformanceService(this, diagnosticService);
                    adaptivePerformanceService.start();
                } catch (RuntimeException | LinkageError failure) {
                    adaptivePerformanceService = null;
                    diagnosticService.record(DiagnosticSeverity.ERROR, "adaptive-performance",
                            DiagnosticPhase.BOOTSTRAP,
                            "Adaptive performance monitoring could not start; other systems will continue.", failure);
                }
            } else {
                getLogger().warning("[Test Mode] Adaptive performance audit is disabled until its audit file and workload observations are scoped to the test session.");
            }

            BootstrapStageRunner.runAll(diagnosticService,
                    new BootstrapStageRunner.Stage("events", () -> {
                        if (moduleRegistry.storageScope().isTest()) {
                            getLogger().warning("[Test Mode] Global death, teleport and legacy event listeners are disabled until their world/player effects are isolated.");
                            return;
                        }
                        new com.platinum.events.EventsRegister(this).registerAll();
                        tombstoneService = new TombstoneService(this, moduleRegistry.storageScope());
                        GuardedEventRegistrar.register(getServer().getPluginManager(), tombstoneService,
                                this, diagnosticService, "tombstones");
                        GuardedEventRegistrar.register(getServer().getPluginManager(), teleportCountdownService,
                                this, diagnosticService, "teleport-countdown");
                    }),
                    new BootstrapStageRunner.Stage("commands", () -> {
                        PlatinumCommand platinumCommand = new PlatinumCommand(this);
                        bindCommand("platinum", platinumCommand);
                        bindCommand("menu", platinumCommand);
                        bindCommand("feedback", platinumCommand);
                        bindCommand("vitals", platinumCommand);
                        bindCommand("population", platinumCommand);
                        bindCommand("grave", platinumCommand);
                        bindCommand("tombstones", platinumCommand);
                        bindCommand("balance", platinumCommand);
                        bindCommand("pay", platinumCommand);
                        bindCommand("market", platinumCommand);
                        bindCommand("guildbank", platinumCommand);
                        bindCommand("trade", platinumCommand);
                        bindCommand("companions", platinumCommand);
                        bindCommand("progress", platinumCommand);
                        bindCommand("xp", platinumCommand);
                        bindCommand("level", platinumCommand);
                        bindCommand("skills", platinumCommand);
                        bindCommand("abilities", platinumCommand);
                        bindCommand("ability", platinumCommand);
                        bindCommand("survival", platinumCommand);
                        bindCommand("event", platinumCommand);
                        bindCommand("moderate", platinumCommand);
                        bindCommand("admin", platinumCommand);
                        bindCommand("diagnostics", platinumCommand);
                        bindCommand("health", platinumCommand);
                        bindCommand("modules", platinumCommand);
                        bindCommand("platform", platinumCommand);
                        bindCommand("config", platinumCommand);
                        bindCommand("setup", platinumCommand);
                        bindCommand("rewards", platinumCommand);
                        bindCommand("money", platinumCommand);
                        bindCommand("economy", platinumCommand);
                        bindCommand("plugins", platinumCommand);
                        bindCommand("debug", platinumCommand);
                        bindCommand("performance", platinumCommand);
                        bindCommand("onboarding", platinumCommand);
                        bindCommand("profile", platinumCommand);
                        bindCommand("challenge", platinumCommand);
                        bindCommand("recovery", platinumCommand);
                        bindCommand("dungeon-recovery", platinumCommand);
                        bindCommand("world", platinumCommand);
                        bindCommand("tester", platinumCommand);
                        if (!moduleRegistry.storageScope().isTest()) {
                            bindCommand("atlas", new AtlasCommand(this));
                            GuardedEventRegistrar.register(getServer().getPluginManager(), platinumCommand,
                                    this, diagnosticService, "commands");
                        } else {
                            getLogger().warning("[Test Mode] Atlas and command inventory listeners are disabled; only the guarded chat-command control plane remains available.");
                        }
                    }),
                    new BootstrapStageRunner.Stage("menus", () -> {
                        if (moduleRegistry.storageScope().isTest()) {
                            getLogger().warning("[Test Mode] Feedback, player quality-of-life and inventory menus are disabled until their storage, player-data and inventory actions are isolated.");
                            return;
                        }
                        feedbackCentre = new FeedbackCentre(this);
                        GuardedEventRegistrar.register(getServer().getPluginManager(), feedbackCentre,
                                this, diagnosticService, "feedback");
                        playerQualityOfLife = new PlayerQualityOfLife(this);
                        playerQualityOfLife.enable();
                        platinumMenu = new PlatinumMenu(this);
                        GuardedEventRegistrar.register(getServer().getPluginManager(), platinumMenu,
                                this, diagnosticService, "menus");
                    }));

            diagnosticService.record(DiagnosticSeverity.INFO, "core", DiagnosticPhase.BOOTSTRAP,
                    "Standalone Platinum core startup sequence completed; inspect the report for isolated failures.",
                    null);
            writeDiagnosticReport();
            getLogger().info("Standalone Platinum core enabled; no external plugins are required.");
            if (!storageScope.isTest()) {
                // Scan on the next tick so plugins later in the enable order have reported their final state.
                pluginInventoryRefreshTask = getServer().getScheduler().runTaskLater(
                        this, this::refreshPluginInventory, 1L);
            } else {
                pluginInventory = java.util.List.of();
                legacyAdapterObservations = java.util.List.of();
                getLogger().warning("[Test Mode] External plugin inventory and legacy adapter inspection are disabled.");
            }
        } catch (Exception | LinkageError failure) {
            if (diagnosticService != null) {
                diagnosticService.record(DiagnosticSeverity.CRITICAL, "core", DiagnosticPhase.BOOTSTRAP,
                        "Plugin bootstrap aborted; later startup stages could not be checked safely.", failure);
                writeDiagnosticReport();
            } else {
                getLogger().severe("PlatinumBridge failed before diagnostics initialised: "
                        + failure.getClass().getSimpleName());
            }
            getServer().getPluginManager().disablePlugin(this);
        }
    }

    private boolean preparePluginDataDirectory() {
        if (isTestStorageScope()) {
            getLogger().warning("[Test Mode] LIVE legacy data-directory migration is disabled; existing LIVE data will not be moved or renamed.");
            return true;
        }
        java.nio.file.Path current = getDataFolder().toPath().toAbsolutePath().normalize();
        java.nio.file.Path parent = current.getParent();
        if (parent == null) {
            getLogger().severe("Cannot resolve the plugin data directory parent; startup was stopped safely.");
            return false;
        }
        java.nio.file.Path legacy = parent.resolve("platinum-core-v1").normalize();
        if (legacy.equals(current)) return true;
        try {
            if (java.nio.file.Files.exists(current, java.nio.file.LinkOption.NOFOLLOW_LINKS)
                    && (java.nio.file.Files.isSymbolicLink(current)
                    || !java.nio.file.Files.isDirectory(current, java.nio.file.LinkOption.NOFOLLOW_LINKS))) {
                getLogger().severe("New plugin data path is not a normal directory; startup was stopped safely: " + current);
                return false;
            }
            if (!java.nio.file.Files.exists(legacy, java.nio.file.LinkOption.NOFOLLOW_LINKS)) return true;
            if (java.nio.file.Files.isSymbolicLink(legacy)
                    || !java.nio.file.Files.isDirectory(legacy, java.nio.file.LinkOption.NOFOLLOW_LINKS)) {
                getLogger().severe("Legacy plugin data path is not a normal directory; no files were changed: " + legacy);
                return false;
            }
            if (java.nio.file.Files.exists(current, java.nio.file.LinkOption.NOFOLLOW_LINKS)) {
                if (java.nio.file.Files.isSymbolicLink(current)
                        || !java.nio.file.Files.isDirectory(current, java.nio.file.LinkOption.NOFOLLOW_LINKS)) {
                    getLogger().severe("New plugin data path is not a normal directory; legacy data was preserved: " + legacy);
                    return false;
                }
                try (java.util.stream.Stream<java.nio.file.Path> children = java.nio.file.Files.list(current)) {
                    if (children.findAny().isPresent()) {
                        getLogger().severe("Both platinum-core and platinum-core-v1 data directories contain data. "
                                + "Automatic merge is disabled to prevent overwriting either copy. "
                                + "Move/compare the folders manually, then restart.");
                        return false;
                    }
                }
                java.nio.file.Files.delete(current);
            }
            java.nio.file.Files.move(legacy, current);
            getLogger().info("Migrated the existing platinum-core-v1 data directory to platinum-core without changing its contents.");
            return true;
        } catch (IOException | SecurityException failure) {
            getLogger().log(java.util.logging.Level.SEVERE,
                    "Could not safely migrate the legacy plugin data directory. Both locations were preserved where possible; startup was stopped.",
                    failure);
            return false;
        }
    }

    private void initialiseDungeonInstanceWorldProvider(
            com.platinum.core.setup.TestModeStorageScope storageScope) {
        dungeonInstanceLeaseRegistry = null;
        dungeonInstanceWorldProvider = null;
        if (storageScope.isTest()) {
            getLogger().warning("[Dungeon Instances] Disabled in Test Mode; world leases, generated worlds and restart recovery are not isolated.");
            return;
        }
        // The registry/provider are also loaded in recovery-only mode. This lets
        // staff inspect old orphan records while all dungeon gameplay switches
        // remain disabled; allocation is still blocked by the gameplay gate and
        // the registry's approved-template allow-list.
        java.util.Set<String> approvedTemplates = new java.util.LinkedHashSet<>();
        for (String templateId : getConfig().getStringList("core.dungeons.instances.approved-templates")) {
            if (templateId != null && templateId.matches("[a-z0-9][a-z0-9_-]{0,47}")) {
                approvedTemplates.add(templateId);
            } else {
                getLogger().warning("[Dungeon Instances] Ignoring an invalid approved template ID; existing orphan records remain inspectable.");
            }
        }
        try {
            int maximum = getConfig().getInt("core.dungeons.instances.maximum-active", 4);
            if (maximum < 1 || maximum > com.platinum.core.dungeon.DungeonInstanceLeaseRules.MAX_ACTIVE_LEASES) {
                getLogger().warning("[Dungeon Instances] Invalid maximum-active value; using safe recovery registry limit 4.");
                maximum = 4;
            }
            var registry = new com.platinum.core.dungeon.DungeonInstanceLeaseRegistry(
                    new com.platinum.core.dungeon.DungeonInstanceLeaseStore(getDataFolder().toPath()),
                    approvedTemplates, maximum);
            var provider = new com.platinum.core.dungeon.BukkitDungeonInstanceWorldProvider(
                    getServer(), getDataFolder().toPath(), registry, approvedTemplates);
            dungeonInstanceLeaseRegistry = registry;
            dungeonInstanceWorldProvider = provider;
            long orphaned = registry.snapshots().stream()
                    .filter(lease -> lease.state()
                            == com.platinum.core.dungeon.DungeonInstanceLeaseRules.State.ORPHANED)
                    .count();
            getLogger().info("[Dungeon Instances] Recovery registry ready; " + orphaned
                    + " restart orphan(s) require review. Dungeon creation remains controlled by its disabled-by-default gameplay switches.");
        } catch (IOException | RuntimeException | LinkageError failure) {
            dungeonInstanceLeaseRegistry = null;
            dungeonInstanceWorldProvider = null;
            getLogger().log(java.util.logging.Level.SEVERE,
                    "[Dungeon Instances] Recovery registry startup failed closed; existing worlds were not changed.", failure);
        }
    }

    private void bindCommand(String name, CommandExecutor executor) {
        if (getCommand(name) == null) {
            String message = "Command '" + name + "' is missing from plugin.yml.";
            getLogger().severe(message);
            if (diagnosticService != null) {
                diagnosticService.record(DiagnosticSeverity.ERROR, "commands", DiagnosticPhase.BOOTSTRAP,
                        message, null);
            }
            return;
        }
        getCommand(name).setExecutor(executor);
        if (executor instanceof org.bukkit.command.TabCompleter completer) {
            getCommand(name).setTabCompleter(completer);
        }
    }

    static String diagnosticReportName(java.nio.file.Path report) {
        java.nio.file.Path fileName = java.util.Objects.requireNonNull(report, "report").getFileName();
        return fileName == null ? report.toString() : fileName.toString();
    }

    private void writeDiagnosticReport() {
        if (diagnosticService == null) {
            return;
        }
        try {
            java.nio.file.Path report = diagnosticService.writeReport();
            if (storageScope != null && storageScope.isTest()) {
                getLogger().info("Test Mode diagnostic report updated in isolated session storage.");
            } else {
                getLogger().info("Diagnostic report written: " + diagnosticReportName(report));
            }
        } catch (IOException | RuntimeException failure) {
            if (storageScope != null && storageScope.isTest()) {
                diagnosticService.record(DiagnosticSeverity.ERROR, "diagnostics",
                        DiagnosticPhase.RUNTIME,
                        "Test-session diagnostic report could not be written to its isolated storage.", failure);
            } else {
                getLogger().log(java.util.logging.Level.SEVERE,
                        "Could not write the PlatinumBridge diagnostic report.", failure);
            }
        }
    }

    @Override
    public void onDisable() {
        if (pluginInventoryRefreshTask != null) {
            pluginInventoryRefreshTask.cancel();
            pluginInventoryRefreshTask = null;
        }
        if (playerQualityOfLife != null) playerQualityOfLife.disable();
        if (feedbackCentre != null) feedbackCentre.close();
        if (platinumMenu != null) platinumMenu.close();
        if (platinumApi != null) {
            getServer().getServicesManager().unregister(PlatinumApi.class, this);
            platinumApi = null;
        }
        if (teleportCountdownService != null) teleportCountdownService.cancelAll();
        if (runtimeHealthMonitor != null) {
            try { runtimeHealthMonitor.close(); }
            catch (RuntimeException failure) {
                if (diagnosticService != null) diagnosticService.record(DiagnosticSeverity.WARNING,
                        "health-monitor", DiagnosticPhase.MODULE_SHUTDOWN,
                        "Runtime health monitor cleanup failed.", failure);
            }
        }
        if (adaptivePerformanceService != null) {
            try { adaptivePerformanceService.close(); }
            catch (RuntimeException failure) {
                if (diagnosticService != null) diagnosticService.record(DiagnosticSeverity.WARNING,
                        "adaptive-performance", DiagnosticPhase.MODULE_SHUTDOWN,
                        "Adaptive performance monitor cleanup failed.", failure);
            }
        }
        if (moduleRegistry != null) {
            try {
                moduleRegistry.disableAll();
            } catch (RuntimeException | LinkageError failure) {
                if (diagnosticService != null) {
                    diagnosticService.record(DiagnosticSeverity.ERROR, "core", DiagnosticPhase.MODULE_SHUTDOWN,
                            "Module registry shutdown failed.", failure);
                }
            }
        }
        if (mechanicsManager != null) {
            try {
                mechanicsManager.shutdown();
            } catch (RuntimeException | LinkageError failure) {
                if (diagnosticService != null) {
                    diagnosticService.record(DiagnosticSeverity.ERROR, "mechanics", DiagnosticPhase.MODULE_SHUTDOWN,
                            "Mechanics manager shutdown failed.", failure);
                }
            }
        }
        if (configEngine != null && storageScope != null && storageScope.isTest()) {
            if (diagnosticService != null) diagnosticService.record(
                    DiagnosticSeverity.INFO, "configuration", DiagnosticPhase.MODULE_SHUTDOWN,
                    "Shared LIVE configuration was left unchanged during Test Mode shutdown.", null);
        } else if (configEngine != null) {
            try {
                configEngine.saveConfigurations();
            } catch (RuntimeException | LinkageError failure) {
                if (diagnosticService != null) {
                    diagnosticService.record(DiagnosticSeverity.ERROR, "configuration",
                            DiagnosticPhase.MODULE_SHUTDOWN, "Configuration save failed during shutdown.", failure);
                }
            }
        }
        writeDiagnosticReport();
        instance = null;
    }

    public double getSkillLevel(Player player, String skillId, double fallback) {
        if (player == null || skillId == null || placeholderModule == null
                || moduleRegistry == null
                || moduleRegistry.stateOf("placeholders") != com.platinum.core.module.ModuleState.ENABLED) {
            return fallback;
        }
        try {
            String raw = placeholderModule.service().resolve(player, "%platinum_skill." + skillId + "%");
            double value = Double.parseDouble(raw);
            return Double.isFinite(value) ? value : fallback;
        } catch (RuntimeException failure) {
            return fallback;
        }
    }

    public static Platinum getInstance() {
        return instance;
    }

    /** Immutable storage scope captured before any plugin-owned service is constructed. */
    public com.platinum.core.setup.TestModeStorageScope storageScope() {
        return java.util.Objects.requireNonNull(storageScope,
                "PlatinumBridge storage scope has not been captured yet.");
    }

    public MechanicsManager getMechanicsManager() {
        return mechanicsManager;
    }

    public RewardsManager getRewardsManager() {
        return rewardsManager;
    }

    public ModuleRegistry getModuleRegistry() {
        return moduleRegistry;
    }

    public DiagnosticService getDiagnosticService() {
        return diagnosticService;
    }

    public com.platinum.core.announcement.WorldAnnouncementService getAnnouncementService() {
        if (announcementService == null) {
            throw new IllegalStateException("World announcements are not initialized.");
        }
        return announcementService;
    }

    public AdaptivePerformanceService getAdaptivePerformanceService() {
        return adaptivePerformanceService;
    }

    /** Read-only snapshot of every Bukkit plugin discovered at the last inventory scan. */
    public WorldProfile getWorldProfile(World world) {
        if (world == null || worldProfileConfiguration == null) {
            throw new IllegalStateException("World profile configuration is not initialized.");
        }
        return worldProfileConfiguration.worldProfiles().profileForWorld(world.getKey().toString());
    }

    public boolean isPlatinumFeatureEnabled(String featureId, World world) {
        if (world == null || featureOwnershipService == null) return false;
        return featureOwnershipService.isPlatinumEnabled(featureId, world.getKey().toString());
    }

    public WorldProfileContext getWorldProfileContext(Player player) {
        if (player == null || worldProfileContextResolver == null) {
            throw new IllegalStateException("World profile context is not initialized.");
        }
        return worldProfileContextResolver.resolve(player.getUniqueId(), player.getWorld().getKey().toString());
    }

    public synchronized com.platinum.core.world.ResourceBlockProvenanceService getResourceBlockProvenanceService() {
        if (resourceBlockProvenanceService == null) {
            resourceBlockProvenanceService = new com.platinum.core.world.ResourceBlockProvenanceService(this);
        }
        return resourceBlockProvenanceService;
    }

    public FeatureOwnershipService getFeatureOwnershipService() {
        if (featureOwnershipService == null) throw new IllegalStateException("Feature ownership is not initialized.");
        return featureOwnershipService;
    }

    public NetworkIdentityService getNetworkIdentityService() {
        if (networkIdentityService == null) throw new IllegalStateException("Network identity is not initialized.");
        return networkIdentityService;
    }

    public WorldProfileConfiguration getWorldProfileConfiguration() {
        if (worldProfileConfiguration == null) throw new IllegalStateException("World profiles are not initialized.");
        return worldProfileConfiguration;
    }

    public java.util.List<AdapterObservation> getLegacyAdapterObservations() {
        return legacyAdapterObservations;
    }

    public java.util.List<PluginInventoryEntry> getPluginInventory() {
        return pluginInventory;
    }

    private void refreshPluginInventory() {
        if (pluginInventoryService == null || !isEnabled()) return;
        try {
            pluginInventory = pluginInventoryService.scan();
            legacyAdapterObservations = LegacyIntegrationRegistry.inspectAll(
                    new BukkitPluginLookup(getServer().getPluginManager()),
                    java.util.List.of(new ViaVersionAdapter()));
            long enabled = pluginInventory.stream().filter(PluginInventoryEntry::enabled).count();
            String names = pluginInventory.stream().map(PluginInventoryEntry::name)
                    .collect(java.util.stream.Collectors.joining(", "));
            getLogger().info("Read-only plugin inventory: " + pluginInventory.size() + " detected, "
                    + enabled + " enabled. No third-party plugins were changed. [" + names + "]");
            for (AdapterObservation observation : legacyAdapterObservations) {
                getLogger().info("[Legacy adapter] " + observation.pluginName() + " "
                        + observation.status() + " (" + observation.detectedVersion() + ") — "
                        + observation.detail());
            }
            for (PluginInventoryEntry entry : pluginInventory) {
                if (!entry.inspectionError().isBlank()) {
                    getLogger().warning("Plugin inventory could not fully inspect "
                            + entry.name() + ": " + entry.inspectionError());
                }
            }
        } catch (RuntimeException | LinkageError failure) {
            getLogger().log(java.util.logging.Level.WARNING,
                    "Read-only plugin inventory scan failed; no plugins were changed.", failure);
        }
    }

    /** Returns the registered public integration facade while the plugin is enabled. */
    public PlatinumApi getPlatinumApi() {
        return platinumApi;
    }

    public CapabilityService getCapabilityService() {
        if (capabilityService == null) throw new IllegalStateException("Capability service is not initialized.");
        return capabilityService;
    }

    public ConfigurationEngine getConfigEngine() {
        return configEngine;
    }

    public ProgressionService getProgressionService() {
        if (progressionService == null) {
            throw new IllegalStateException("Progression service is not initialized.");
        }
        return progressionService;
    }

    public PlayerProfileModule getPlayerProfileModule() {
        return playerProfileModule;
    }

    public ProgressionUnlockService getProgressionUnlockService() {
        if (progressionUnlockService == null) {
            throw new IllegalStateException("Progression unlock service is not initialized.");
        }
        return progressionUnlockService;
    }

    public AbilityModule getAbilityModule() {
        return abilityModule;
    }

    public MovementAbilityModule getMovementAbilityModule() {
        return movementAbilityModule;
    }

    public CombatModule getCombatModule() {
        return combatModule;
    }

    public ItemModule getItemModule() {
        return itemModule;
    }

    public EquipmentMasteryModule getEquipmentMasteryModule() {
        if (equipmentMasteryModule == null) throw new IllegalStateException("Equipment mastery module is not initialized.");
        return equipmentMasteryModule;
    }

    public ContentModule getContentModule() {
        return contentModule;
    }

    public PlatformModule getPlatformModule() {
        return platformModule;
    }

    public UIModule getUiModule() {
        return uiModule;
    }

    public HudModule getHudModule() { return hudModule; }

    public MobProfileModule getMobProfileModule() { return mobProfileModule; }

    public AuditModule getAuditModule() {
        return auditModule;
    }

    public EconomyModule getEconomyModule() {
        return economyModule;
    }

    public AdminModule getAdminModule() {
        return adminModule;
    }

    public SleeveModule getSleeveModule() {
        return sleeveModule;
    }

    public PlaceholderModule getPlaceholderModule() {
        return placeholderModule;
    }

    public SurvivalModule getSurvivalModule() {
        if (survivalModule == null) throw new IllegalStateException("Survival module is not initialized.");
        return survivalModule;
    }

    public ForgeModule getForgeModule() {
        if (forgeModule == null) throw new IllegalStateException("Forge module is not initialized.");
        return forgeModule;
    }

    public ShopModule getShopModule() {
        return shopModule;
    }

    public TradeModule getTradeModule() {
        if (tradeModule == null) throw new IllegalStateException("Player trading is not initialized.");
        return tradeModule;
    }

    public SkillProgressionModule getSkillProgressionModule() {
        return skillProgressionModule;
    }

    public PlatinumMenu getPlatinumMenu() { return platinumMenu; }

    public FeedbackCentre getFeedbackCentre() { return feedbackCentre; }

    public PlayerQualityOfLife getPlayerQualityOfLife() { return playerQualityOfLife; }

    public CharacterBuildModule getCharacterBuildModule() {
        return characterBuildModule;
    }

    public ProfessionModule getProfessionModule() {
        if (professionModule == null) throw new IllegalStateException("Profession module is not initialized.");
        return professionModule;
    }

    public SpawnVillageModule getSpawnVillageModule() {
        if (spawnVillageModule == null) throw new IllegalStateException("Spawn-village module is not initialized.");
        return spawnVillageModule;
    }

    public QuestModule getQuestModule() {
        if (questModule == null) throw new IllegalStateException("Quest module is not initialized.");
        return questModule;
    }

    public CommunityModule getCommunityModule() {
        if (communityModule == null) throw new IllegalStateException("Community module is not initialized.");
        return communityModule;
    }

    public com.platinum.core.marketplace.MarketplaceModule getMarketplaceModule() {
        if (marketplaceModule == null) throw new IllegalStateException("Marketplace module is not initialized.");
        return marketplaceModule;
    }

    public PropertyModule getPropertyModule() {
        if (propertyModule == null) throw new IllegalStateException("Property module is not initialized.");
        return propertyModule;
    }

    public AdventureModule getAdventureModule() {
        if (adventureModule == null) throw new IllegalStateException("Adventure module is not initialized.");
        return adventureModule;
    }

    public PopulationModule getPopulationModule() {
        if (populationModule == null) throw new IllegalStateException("Population module is not initialized.");
        return populationModule;
    }

    public ExplorerModule getExplorerModule() {
        if (explorerModule == null) throw new IllegalStateException("Explorer module is not initialized.");
        return explorerModule;
    }

    public TeleportCountdownService getTeleportCountdownService() {
        if (teleportCountdownService == null) throw new IllegalStateException("Teleport countdown service is not initialized.");
        return teleportCountdownService;
    }

    public com.platinum.core.dungeon.BukkitDungeonInstanceWorldProvider getDungeonInstanceWorldProvider() {
        if (dungeonInstanceWorldProvider == null) {
            throw new IllegalStateException("Dungeon instance worlds are disabled or not safely configured.");
        }
        return dungeonInstanceWorldProvider;
    }

    public com.platinum.core.dungeon.DungeonInstanceLeaseRegistry getDungeonInstanceLeaseRegistry() {
        if (dungeonInstanceLeaseRegistry == null) {
            throw new IllegalStateException("Dungeon instance registry is disabled or not safely configured.");
        }
        return dungeonInstanceLeaseRegistry;
    }

    public TombstoneService getTombstoneService() {
        if (tombstoneService == null) throw new IllegalStateException("Tombstone service is not initialized.");
        return tombstoneService;
    }

    public VehicleModule getVehicleModule() {
        if (vehicleModule == null) throw new IllegalStateException("Vehicle module is not initialized.");
        return vehicleModule;
    }
}
