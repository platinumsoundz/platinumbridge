package com.platinum;

import com.platinum.config.ConfigurationEngine;
import com.platinum.core.module.ModuleRegistry;
import com.platinum.core.world.WorldProfile;
import com.platinum.core.world.WorldProfileConfiguration;
import com.platinum.core.world.WorldProfileRegistry;
import com.platinum.core.world.WorldProfileContext;
import com.platinum.core.world.WorldProfileContextResolver;
import com.platinum.core.world.FeatureOwnershipService;
import com.platinum.core.world.FeatureProvider;
import com.platinum.core.world.FeatureOwnershipRegistry;
import com.platinum.core.world.FeatureOwnership;
import org.bukkit.World;
import com.platinum.core.diagnostics.DiagnosticPhase;
import com.platinum.core.diagnostics.DiagnosticService;
import com.platinum.core.diagnostics.DiagnosticSeverity;
import com.platinum.core.diagnostics.RuntimeHealthMonitor;
import com.platinum.core.diagnostics.GuardedEventRegistrar;
import com.platinum.core.diagnostics.BootstrapStageRunner;
import com.platinum.core.security.CapabilityService;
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
import com.platinum.core.forge.ForgeModule;
import com.platinum.core.trade.TradeModule;
import com.platinum.core.profession.ProfessionModule;
import com.platinum.core.spawn.SpawnVillageModule;
import com.platinum.core.quest.QuestModule;
import com.platinum.core.community.CommunityModule;
import com.platinum.core.property.PropertyModule;
import com.platinum.core.adventure.AdventureModule;
import com.platinum.core.vehicle.VehicleModule;
import com.platinum.core.integration.AdapterObservation;
import com.platinum.core.integration.AdapterStatus;
import com.platinum.core.integration.BukkitPluginLookup;
import com.platinum.core.integration.LegacyIntegrationRegistry;
import com.platinum.core.integration.ViaVersionAdapter;
import com.platinum.core.explorer.ExplorerModule;
import com.platinum.core.explorer.AtlasCommand;
import com.platinum.manager.MechanicsManager;
import com.platinum.manager.RewardsManager;
import com.platinum.command.PlatinumCommand;
import com.platinum.menu.PlatinumMenu;
import org.bukkit.command.CommandExecutor;
import org.bukkit.event.Listener;
import org.bukkit.entity.Player;
import org.bukkit.plugin.java.JavaPlugin;
import java.io.IOException;
import java.util.List;

/**
 * Standalone Platinum Paper plugin entry point.
 *
 * Platinum owns its gameplay modules and persistence. No third-party plugin
 * is required to load the core plugin.
 */
public class Platinum extends JavaPlugin implements Listener {

    private static Platinum instance;

    private ConfigurationEngine configEngine;
    private WorldProfileConfiguration worldProfileConfiguration;
    private FeatureOwnershipService featureOwnershipService;
    private WorldProfileContextResolver worldProfileContextResolver;
    private MechanicsManager mechanicsManager;
    private RewardsManager rewardsManager;
    private ModuleRegistry moduleRegistry;
    private DiagnosticService diagnosticService;
    private RuntimeHealthMonitor runtimeHealthMonitor;
    private CapabilityService capabilityService;
    private PlayerProfileModule playerProfileModule;
    private ProgressionService progressionService;
    private ProgressionUnlockService progressionUnlockService;
    private AbilityModule abilityModule;
    private MovementAbilityModule movementAbilityModule;
    private AerialTraversalModule aerialTraversalModule;
    private CombatModule combatModule;
    private ItemModule itemModule;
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
    private VehicleModule vehicleModule;
    private ExplorerModule explorerModule;

    @Override
    public void onEnable() {
        instance = this;
        diagnosticService = new DiagnosticService(getLogger(), getDataFolder().toPath());
        capabilityService = CapabilityService.standard();
        inspectLegacyPluginsReadOnly();

        try {
            configEngine = new ConfigurationEngine(this, diagnosticService);
            configEngine.loadConfigurations();
            try {
                worldProfileConfiguration = WorldProfileConfiguration.load(getConfig());
            } catch (RuntimeException invalidWorldProfiles) {
                worldProfileConfiguration = WorldProfileConfiguration.safeDefaults();
                diagnosticService.record(DiagnosticSeverity.ERROR, "world-profiles",
                        DiagnosticPhase.VALIDATION,
                        "World profile configuration is invalid; safe legacy fallback applied and no feature provider was selected.",
                        invalidWorldProfiles);
            }
            featureOwnershipService = new FeatureOwnershipService(
                    worldProfileConfiguration.worldProfiles(),
                    worldProfileConfiguration.featureOwnership());
            worldProfileContextResolver = new WorldProfileContextResolver(
                    worldProfileConfiguration.worldProfiles(),
                    worldProfileConfiguration.featureOwnership());

            // Keep legacy mechanics and the reward ledger as independent startup
            // stages. A failure in either must not prevent the native module
            // registry, menus, diagnostics or unrelated gameplay systems starting.
            mechanicsManager = new MechanicsManager(this);
            BootstrapStageRunner.runAll(diagnosticService,
                    new BootstrapStageRunner.Stage("legacy-mechanics", mechanicsManager::init));

            try {
                rewardsManager = new RewardsManager(this);
            } catch (RuntimeException | LinkageError failure) {
                rewardsManager = null;
                diagnosticService.record(DiagnosticSeverity.ERROR, "rewards",
                        DiagnosticPhase.BOOTSTRAP,
                        "Native reward ledger could not initialise; independent modules will continue.", failure);
            }

            // Standalone mode: no third-party plugin bridges are loaded or required.
            // Native replacements are registered through first-party modules.

            progressionService = new ProgressionService(
                    getConfig().getLong("core.progression.base-xp-per-level", 100L),
                    getConfig().getLong("core.progression.increment-per-level", 50L),
                    getConfig().getInt("core.progression.maximum-level", 1_000_000));
            progressionUnlockService = new ProgressionUnlockService(this);

            // First-party modules are constructed and registered independently.
            // A failed constructor is recorded; dependent modules are then blocked
            // by the registry while unrelated modules continue.
            moduleRegistry = new ModuleRegistry(this, diagnosticService);
            playerProfileModule = moduleRegistry.registerSafely("profiles", PlayerProfileModule::new);
            abilityModule = moduleRegistry.registerSafely("abilities", AbilityModule::new);
            combatModule = moduleRegistry.registerSafely("combat", CombatModule::new);
            contentModule = moduleRegistry.registerSafely("content", ContentModule::new);
            explorerModule = moduleRegistry.registerSafely("explorer", ExplorerModule::new);
            itemModule = moduleRegistry.registerSafely("items", ItemModule::new);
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
            ProgressionGameplayModule progressionGameplayModule = moduleRegistry.registerSafely(
                    "progression-gameplay", () -> new ProgressionGameplayModule(this, progressionService));
            survivalModule = moduleRegistry.registerSafely(
                    "survival", () -> new SurvivalModule(playerProfileModule, itemModule));
            movementAbilityModule = moduleRegistry.registerSafely(
                    "movement-abilities", MovementAbilityModule::new);
            aerialTraversalModule = moduleRegistry.registerSafely(
                    "aerial-traversal", AerialTraversalModule::new);
            forgeModule = moduleRegistry.registerSafely("forge", ForgeModule::new);
            tradeModule = moduleRegistry.registerSafely("trade", TradeModule::new);
            spawnVillageModule = moduleRegistry.registerSafely("spawn-village", SpawnVillageModule::new);
            questModule = moduleRegistry.registerSafely("quests", QuestModule::new);
            communityModule = moduleRegistry.registerSafely("community", CommunityModule::new);
            marketplaceModule = moduleRegistry.registerSafely("marketplace",
                    com.platinum.core.marketplace.MarketplaceModule::new);
            propertyModule = moduleRegistry.registerSafely("properties", PropertyModule::new);
            adventureModule = moduleRegistry.registerSafely("adventure", AdventureModule::new);
            vehicleModule = moduleRegistry.registerSafely("vehicles", VehicleModule::new);
            moduleRegistry.enableAll();
            try {
                runtimeHealthMonitor = new RuntimeHealthMonitor(this, diagnosticService, moduleRegistry, configEngine);
                runtimeHealthMonitor.start();
            } catch (RuntimeException | LinkageError failure) {
                runtimeHealthMonitor = null;
                diagnosticService.record(DiagnosticSeverity.ERROR, "health-monitor", DiagnosticPhase.BOOTSTRAP,
                        "Periodic health monitoring could not start; independent startup will continue.", failure);
            }

            BootstrapStageRunner.runAll(diagnosticService,
                    new BootstrapStageRunner.Stage("events",
                            () -> new com.platinum.events.EventsRegister(this).registerAll()),
                    new BootstrapStageRunner.Stage("commands", () -> {
                        PlatinumCommand platinumCommand = new PlatinumCommand(this);
                        bindCommand("platinum", platinumCommand);
                        bindCommand("atlas", new AtlasCommand(this));
                        GuardedEventRegistrar.register(getServer().getPluginManager(), platinumCommand,
                                this, diagnosticService, "commands");
                    }),
                    new BootstrapStageRunner.Stage("menus", () -> {
                        platinumMenu = new PlatinumMenu(this);
                        bindCommand("menu", platinumMenu);
                        GuardedEventRegistrar.register(getServer().getPluginManager(), platinumMenu,
                                this, diagnosticService, "menus");
                    }));

            diagnosticService.record(DiagnosticSeverity.INFO, "core", DiagnosticPhase.BOOTSTRAP,
                    "Standalone Platinum core startup sequence completed; inspect the report for isolated failures.",
                    null);
            writeDiagnosticReport();
            getLogger().info("Standalone Platinum core enabled; no external plugins are required.");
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

    /**
     * Observes the first low-risk legacy integration through Bukkit metadata only.
     * This does not call third-party APIs, register events, change configuration,
     * or transfer feature ownership.
     */
    private void inspectLegacyPluginsReadOnly() {
        try {
            List<AdapterObservation> observations = LegacyIntegrationRegistry.inspectAll(
                    new BukkitPluginLookup(getServer().getPluginManager()),
                    List.of(new ViaVersionAdapter()));
            for (AdapterObservation observation : observations) {
                String message = "Legacy adapter " + observation.adapterId()
                        + ": " + observation.status()
                        + ", plugin=" + observation.pluginName()
                        + ", version=" + observation.detectedVersion()
                        + ", enabled=" + observation.enabled()
                        + " (read-only; no ownership change).";
                getLogger().info(message);
                if (observation.status() == AdapterStatus.FAILED) {
                    diagnosticService.record(DiagnosticSeverity.WARNING, observation.adapterId(),
                            DiagnosticPhase.BOOTSTRAP,
                            "Read-only legacy plugin inspection failed: " + observation.detail(), null);
                }
            }
        } catch (RuntimeException | LinkageError failure) {
            diagnosticService.record(DiagnosticSeverity.WARNING, "legacy-integrations",
                    DiagnosticPhase.BOOTSTRAP,
                    "Read-only legacy plugin inspection was unavailable; core startup will continue.", failure);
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
    }

    private void writeDiagnosticReport() {
        if (diagnosticService == null) {
            return;
        }
        try {
            java.nio.file.Path report = diagnosticService.writeReport();
            getLogger().info("Diagnostic report written to " + getDataFolder().toPath().relativize(report));
        } catch (IOException failure) {
            getLogger().log(java.util.logging.Level.SEVERE,
                    "Could not write the PlatinumBridge diagnostic report.", failure);
        }
    }

    @Override
    public void onDisable() {
        if (runtimeHealthMonitor != null) {
            try { runtimeHealthMonitor.close(); }
            catch (RuntimeException failure) {
                if (diagnosticService != null) diagnosticService.record(DiagnosticSeverity.WARNING,
                        "health-monitor", DiagnosticPhase.MODULE_SHUTDOWN,
                        "Runtime health monitor cleanup failed.", failure);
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
        if (configEngine != null) {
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

    public MechanicsManager getMechanicsManager() {
        return mechanicsManager;
    }

    public RewardsManager getRewardsManager() {
        return rewardsManager;
    }

    public ModuleRegistry getModuleRegistry() {
        return moduleRegistry;
    }

    public ExplorerModule getExplorerModule() {
        if (explorerModule == null
                || moduleRegistry == null
                || moduleRegistry.stateOf("explorer") != com.platinum.core.module.ModuleState.ENABLED) {
            throw new IllegalStateException("Explorer module is not enabled.");
        }
        return explorerModule;
    }

    public DiagnosticService getDiagnosticService() {
        return diagnosticService;
    }

    public CapabilityService getCapabilityService() {
        if (capabilityService == null) throw new IllegalStateException("Capability service is not initialized.");
        return capabilityService;
    }

    public ConfigurationEngine getConfigEngine() {
        return configEngine;
    }

    public WorldProfileRegistry getWorldProfileRegistry() {
        if (worldProfileConfiguration == null) {
            throw new IllegalStateException("World profile configuration is not initialized.");
        }
        return worldProfileConfiguration.worldProfiles();
    }

    public FeatureOwnershipRegistry getFeatureOwnershipRegistry() {
        if (worldProfileConfiguration == null) {
            throw new IllegalStateException("Feature ownership configuration is not initialized.");
        }
        return worldProfileConfiguration.featureOwnership();
    }

    public FeatureOwnershipService getFeatureOwnershipService() {
        if (featureOwnershipService == null) {
            throw new IllegalStateException("Feature ownership service is not initialized.");
        }
        return featureOwnershipService;
    }

    /** Native feature paths must use this fail-closed guard before changing player/world state. */
    public boolean isPlatinumFeatureEnabled(String featureId, World world) {
        String worldName = world == null ? null : world.getName();
        if (worldName == null) return false;
        return getFeatureOwnershipService().isPlatinumEnabled(featureId, worldName);
    }

    public boolean isFeatureOwnedBy(String featureId, World world, FeatureProvider provider) {
        if (world == null) return false;
        return getFeatureOwnershipService().isOwnedBy(featureId, world.getName(), provider);
    }

    /** Resolves the current world context without caching stale player/world state. */
    public WorldProfile getWorldProfile(World world) {
        if (world == null) {
            return getWorldProfileRegistry().fallbackProfile();
        }
        return getWorldProfileRegistry().profileForWorld(world.getName());
    }

    /** Builds a fresh player/world context; callers must not retain it across world changes. */
    public WorldProfileContext getWorldProfileContext(Player player) {
        if (player == null) throw new IllegalArgumentException("Player is required.");
        if (worldProfileContextResolver == null) {
            throw new IllegalStateException("World profile context resolver is not initialized.");
        }
        return worldProfileContextResolver.resolve(player.getUniqueId(), player.getWorld().getName());
    }

    /** Returns the explicit provider rule for a feature, or empty when none is configured. */
    public java.util.Optional<FeatureOwnership> resolveFeatureOwnership(String featureId, World world) {
        WorldProfile profile = getWorldProfile(world);
        return world == null
                ? getFeatureOwnershipRegistry().resolveForProfile(featureId, profile.id())
                : getFeatureOwnershipRegistry().resolve(featureId, world.getName(), profile.id());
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

    public VehicleModule getVehicleModule() {
        if (vehicleModule == null) throw new IllegalStateException("Vehicle module is not initialized.");
        return vehicleModule;
    }
}
