package com.platinum;

import com.platinum.config.ConfigurationEngine;
import com.platinum.core.module.ModuleRegistry;
import com.platinum.core.profile.PlayerProfileModule;
import com.platinum.core.profile.ProgressionService;
import com.platinum.core.profile.ProgressionGameplayModule;
import com.platinum.core.profile.ProgressionUnlockService;
import com.platinum.core.ability.AbilityModule;
import com.platinum.core.ability.MovementAbilityModule;
import com.platinum.core.combat.CombatModule;
import com.platinum.core.item.ItemModule;
import com.platinum.core.content.ContentModule;
import com.platinum.core.platform.PlatformModule;
import com.platinum.core.ui.UIModule;
import com.platinum.core.audit.AuditModule;
import com.platinum.core.economy.EconomyModule;
import com.platinum.core.admin.AdminModule;
import com.platinum.core.sleeve.SleeveModule;
import com.platinum.manager.BridgeManager;
import com.platinum.manager.MechanicsManager;
import com.platinum.manager.RewardsManager;
import com.platinum.commands.BridgeReloadCommand;
import com.platinum.command.BridgeCommand;
import com.platinum.command.PlatinumCommand;
import com.platinum.menu.PlatinumMenu;
import com.platinum.placeholder.StepPlaceholderExpansion;
import org.bukkit.command.CommandExecutor;
import org.bukkit.event.Listener;
import org.bukkit.plugin.java.JavaPlugin;

/**
 * Existing Platinum Paper plugin entry point.
 *
 * The original managers and bridge integrations remain in place while the
 * first-party module foundation is introduced alongside them.
 */
public class Platinum extends JavaPlugin implements Listener {

    private static Platinum instance;

    private ConfigurationEngine configEngine;
    private BridgeManager bridgeManager;
    private MechanicsManager mechanicsManager;
    private RewardsManager rewardsManager;
    private ModuleRegistry moduleRegistry;
    private PlayerProfileModule playerProfileModule;
    private ProgressionService progressionService;
    private ProgressionUnlockService progressionUnlockService;
    private AbilityModule abilityModule;
    private MovementAbilityModule movementAbilityModule;
    private CombatModule combatModule;
    private ItemModule itemModule;
    private ContentModule contentModule;
    private PlatformModule platformModule;
    private UIModule uiModule;
    private AuditModule auditModule;
    private EconomyModule economyModule;
    private AdminModule adminModule;
    private SleeveModule sleeveModule;

    @Override
    public void onEnable() {
        instance = this;

        try {
            configEngine = new ConfigurationEngine(this);
            configEngine.loadConfigurations();

            // Mechanics and rewards must exist before bridge providers can
            // register or calculate rewards.
            mechanicsManager = new MechanicsManager(this);
            mechanicsManager.init();

            rewardsManager = new RewardsManager(this);

            bridgeManager = new BridgeManager(this);
            bridgeManager.init();

            progressionService = new ProgressionService(
                    getConfig().getLong("core.progression.base-xp-per-level", 100L),
                    getConfig().getLong("core.progression.increment-per-level", 50L),
                    getConfig().getInt("core.progression.maximum-level", 1_000_000));
            progressionUnlockService = new ProgressionUnlockService(this);

            // New first-party modules are introduced incrementally. Existing
            // managers remain active until their replacement modules pass tests.
            moduleRegistry = new ModuleRegistry(this);
            playerProfileModule = new PlayerProfileModule();
            abilityModule = new AbilityModule();
            movementAbilityModule = new MovementAbilityModule();
            combatModule = new CombatModule();
            itemModule = new ItemModule();
            contentModule = new ContentModule();
            platformModule = new PlatformModule();
            uiModule = new UIModule();
            auditModule = new AuditModule();
            economyModule = new EconomyModule();
            adminModule = new AdminModule();
            sleeveModule = new SleeveModule(playerProfileModule);
            ProgressionGameplayModule progressionGameplayModule =
                    new ProgressionGameplayModule(this, progressionService);
            moduleRegistry.register(playerProfileModule);
            moduleRegistry.register(abilityModule);
            moduleRegistry.register(movementAbilityModule);
            moduleRegistry.register(combatModule);
            moduleRegistry.register(itemModule);
            moduleRegistry.register(contentModule);
            moduleRegistry.register(platformModule);
            moduleRegistry.register(uiModule);
            moduleRegistry.register(auditModule);
            moduleRegistry.register(economyModule);
            moduleRegistry.register(adminModule);
            moduleRegistry.register(sleeveModule);
            moduleRegistry.register(progressionGameplayModule);
            moduleRegistry.enableAll();

            new com.platinum.events.EventsRegister(this).registerAll();

            PlatinumCommand platinumCommand = new PlatinumCommand(this);
            PlatinumMenu platinumMenu = new PlatinumMenu(this);
            bindCommand("platinum", platinumCommand);
            bindCommand("menu", platinumMenu);
            getServer().getPluginManager().registerEvents(platinumCommand, this);
            getServer().getPluginManager().registerEvents(platinumMenu, this);
            bindCommand("bridgereload", new BridgeReloadCommand(this));
            bindCommand("open_sellgui", new BridgeCommand());

            if (getServer().getPluginManager().getPlugin("PlaceholderAPI") != null
                    && mechanicsManager.getStepCounterHandler() != null) {
                new StepPlaceholderExpansion(this, mechanicsManager.getStepCounterHandler()).register();
            }

            getLogger().info("PlatinumBridge core and legacy feature set enabled.");
        } catch (Exception | LinkageError failure) {
            getLogger().severe("PlatinumBridge failed during startup: " + failure.getMessage());
            failure.printStackTrace();
            getServer().getPluginManager().disablePlugin(this);
        }
    }

    private void bindCommand(String name, CommandExecutor executor) {
        if (getCommand(name) == null) {
            getLogger().severe("Command '" + name + "' is missing from plugin.yml.");
            return;
        }
        getCommand(name).setExecutor(executor);
    }

    @Override
    public void onDisable() {
        if (moduleRegistry != null) {
            moduleRegistry.disableAll();
        }
        if (bridgeManager != null) {
            bridgeManager.shutdown();
        }
        if (mechanicsManager != null) {
            mechanicsManager.shutdown();
        }
        if (configEngine != null) {
            configEngine.saveConfigurations();
        }
        instance = null;
    }

    public static Platinum getInstance() {
        return instance;
    }

    public BridgeManager getBridgeManager() {
        return bridgeManager;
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
}
