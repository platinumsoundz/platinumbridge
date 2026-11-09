package com.platinum;

import com.platinum.config.ConfigurationEngine;
import com.platinum.core.module.ModuleRegistry;
import com.platinum.core.diagnostics.DiagnosticPhase;
import com.platinum.core.diagnostics.DiagnosticService;
import com.platinum.core.diagnostics.DiagnosticSeverity;
import com.platinum.core.profile.PlayerProfileModule;
import com.platinum.core.profile.ProgressionService;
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
import com.platinum.manager.MechanicsManager;
import com.platinum.manager.RewardsManager;
import com.platinum.command.PlatinumCommand;
import com.platinum.menu.PlatinumMenu;
import org.bukkit.command.CommandExecutor;
import org.bukkit.event.Listener;
import org.bukkit.entity.Player;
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
    private SurvivalModule survivalModule;
    private ForgeModule forgeModule;
    private TradeModule tradeModule;

    @Override
    public void onEnable() {
        instance = this;
        diagnosticService = new DiagnosticService(getLogger(), getDataFolder().toPath());

        try {
            configEngine = new ConfigurationEngine(this);
            configEngine.loadConfigurations();

            // Initialise first-party mechanics and the native reward ledger.
            mechanicsManager = new MechanicsManager(this);
            mechanicsManager.init();

            rewardsManager = new RewardsManager(this);

            // Standalone mode: no third-party plugin bridges are loaded or required.
            // Native replacements are registered through first-party modules.

            progressionService = new ProgressionService(
                    getConfig().getLong("core.progression.base-xp-per-level", 100L),
                    getConfig().getLong("core.progression.increment-per-level", 50L),
                    getConfig().getInt("core.progression.maximum-level", 1_000_000));
            progressionUnlockService = new ProgressionUnlockService(this);

            // First-party modules own the standalone gameplay services.
            moduleRegistry = new ModuleRegistry(this, diagnosticService);
            playerProfileModule = new PlayerProfileModule();
            abilityModule = new AbilityModule();
            movementAbilityModule = new MovementAbilityModule();
            aerialTraversalModule = new AerialTraversalModule();
            combatModule = new CombatModule();
            itemModule = new ItemModule();
            contentModule = new ContentModule();
            platformModule = new PlatformModule();
            uiModule = new UIModule();
            hudModule = new HudModule();
            mobProfileModule = new MobProfileModule();
            mobBehaviourModule = new MobBehaviourModule();
            auditModule = new AuditModule();
            economyModule = new EconomyModule();
            adminModule = new AdminModule();
            sleeveModule = new SleeveModule(playerProfileModule);
            placeholderModule = new PlaceholderModule();
            shopModule = new ShopModule();
            forgeModule = new ForgeModule();
            tradeModule = new TradeModule();
            skillProgressionModule = new SkillProgressionModule(this);
            ProgressionGameplayModule progressionGameplayModule =
                    new ProgressionGameplayModule(this, progressionService);
            moduleRegistry.register(playerProfileModule);
            moduleRegistry.register(abilityModule);
            moduleRegistry.register(combatModule);
            moduleRegistry.register(itemModule);
            moduleRegistry.register(contentModule);
            moduleRegistry.register(platformModule);
            moduleRegistry.register(uiModule);
            moduleRegistry.register(hudModule);
            moduleRegistry.register(mobProfileModule);
            moduleRegistry.register(mobBehaviourModule);
            moduleRegistry.register(auditModule);
            moduleRegistry.register(economyModule);
            moduleRegistry.register(shopModule);
            moduleRegistry.register(skillProgressionModule);
            moduleRegistry.register(adminModule);
            moduleRegistry.register(sleeveModule);
            moduleRegistry.register(placeholderModule);
            moduleRegistry.register(progressionGameplayModule);
            survivalModule = new SurvivalModule(playerProfileModule, itemModule);
            moduleRegistry.register(survivalModule);
            moduleRegistry.register(movementAbilityModule);
            moduleRegistry.register(aerialTraversalModule);
            moduleRegistry.register(forgeModule);
            moduleRegistry.register(tradeModule);
            moduleRegistry.enableAll();

            try {
                new com.platinum.events.EventsRegister(this).registerAll();
            } catch (Exception | LinkageError failure) {
                diagnosticService.record(DiagnosticSeverity.ERROR, "events", DiagnosticPhase.BOOTSTRAP,
                        "One or more legacy event registrations failed; command and menu setup will continue.",
                        failure);
            }

            try {
                PlatinumCommand platinumCommand = new PlatinumCommand(this);
                bindCommand("platinum", platinumCommand);
                getServer().getPluginManager().registerEvents(platinumCommand, this);
            } catch (Exception | LinkageError failure) {
                diagnosticService.record(DiagnosticSeverity.ERROR, "commands", DiagnosticPhase.BOOTSTRAP,
                        "Platinum command setup failed; independent menu setup will continue.", failure);
            }

            try {
                PlatinumMenu platinumMenu = new PlatinumMenu(this);
                bindCommand("menu", platinumMenu);
                getServer().getPluginManager().registerEvents(platinumMenu, this);
            } catch (Exception | LinkageError failure) {
                diagnosticService.record(DiagnosticSeverity.ERROR, "menus", DiagnosticPhase.BOOTSTRAP,
                        "Menu setup failed; other successfully initialised systems remain available.", failure);
            }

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

    public DiagnosticService getDiagnosticService() {
        return diagnosticService;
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
}
