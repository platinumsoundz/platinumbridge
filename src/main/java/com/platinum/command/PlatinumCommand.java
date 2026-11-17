package com.platinum.command;

import com.platinum.Platinum;
import com.platinum.config.ConfigSchema;
import com.platinum.core.admin.DeveloperSettingsService;
import com.platinum.core.setup.ServerSetupProfile;
import com.platinum.core.setup.ServerSetupWizardSession;
import com.platinum.core.setup.ServerSetupWizardSessionStore;
import com.platinum.core.setup.ServerSetupQuestionnaire;
import com.platinum.core.setup.ServerSetupControlCatalogue;
import com.platinum.core.setup.ServerPresetPreview;
import com.platinum.core.setup.ServerPresetPreviewBuilder;
import com.platinum.core.setup.ServerSetupPlan;
import com.platinum.core.setup.ServerSetupOwnerIdentity;
import com.platinum.core.setup.ServerSetupApprovalWorkflow;
import com.platinum.core.setup.ServerSetupPlanBuilder;
import com.platinum.core.setup.ServerSetupPlanReadiness;
import com.platinum.core.setup.ServerSetupSnapshot;
import com.platinum.core.setup.ServerSetupSnapshotReader;
import com.platinum.core.setup.ServerSetupSpawnValidator;
import com.platinum.core.setup.ServerSetupTransactionExecutor;
import com.platinum.core.setup.ServerSetupTransactionJournal;
import com.platinum.core.setup.ServerSetupTransactionReconciler;
import com.platinum.core.setup.ServerSetupConfigCapture;
import com.platinum.core.setup.ServerSetupYamlCodec;
import com.platinum.core.spawn.SpawnMode;
import com.platinum.core.spawn.SpawnRespawnMode;
import com.platinum.core.profile.PlayerProfile;
import com.platinum.core.adventure.CompanionStance;
import com.platinum.core.profile.ProgressionService;
import com.platinum.manager.RewardTransactionLedger;
import com.platinum.menu.PlatinumMenu;
import org.bukkit.Bukkit;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.serializer.legacy.LegacyComponentSerializer;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import org.bukkit.Material;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.ConsoleCommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;

import java.io.IOException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.UUID;
import java.util.List;
import java.util.Map;

/**
 * First usable in-game entry point for Platinum's Admin and Developer control
 * surfaces. Actions are permission-gated and only expose registered services.
 */
public final class PlatinumCommand implements CommandExecutor, TabCompleter, Listener {

    private static final String LEGACY_RED = "§c";
    private static final String LEGACY_GREEN = "§a";
    private static final String LEGACY_YELLOW = "§e";
    private static final String LEGACY_GOLD = "§6";
    private static final String LEGACY_GRAY = "§7";
    private static final String LEGACY_WHITE = "§f";
    private static final String LEGACY_AQUA = "§b";
    private static final String LEGACY_LIGHT_PURPLE = "§d";
    private static final String LEGACY_DARK_GRAY = "§8";
    private static final String LEGACY_DARK_RED = "§4";

    private final Platinum plugin;
    private final ServerSetupWizardSessionStore setupWizardSessionStore;

    public PlatinumCommand(Platinum plugin) {
        this.plugin = java.util.Objects.requireNonNull(plugin, "plugin");
        var registry = java.util.Objects.requireNonNull(plugin.getModuleRegistry(),
                "module registry must be initialised before commands");
        this.setupWizardSessionStore = new ServerSetupWizardSessionStore(
                plugin.getDataFolder().toPath(), registry.storageScope());
    }

    private boolean isTestMode() {
        return plugin.getModuleRegistry() != null
                && plugin.getModuleRegistry().storageScope().isTest();
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (isTestMode() && !com.platinum.core.setup.TestModeCommandPolicy.isAllowed(command.getName(), args)) {
            sender.sendMessage(LEGACY_RED
                    + "That command is unavailable in Test Mode. Only the owner setup wizard and safe catalogue are permitted.");
            return true;
        }
        if ("feedback".equalsIgnoreCase(command.getName())) {
            var feedback = plugin.getFeedbackCentre();
            if (feedback == null) sender.sendMessage(LEGACY_RED + "The Feedback Centre is unavailable.");
            else feedback.handleCommand(sender, args);
            return true;
        }
        if ("vitals".equalsIgnoreCase(command.getName())) {
            if (args.length != 0) {
                sender.sendMessage(LEGACY_YELLOW + "Usage: /vitals");
            } else if (!(sender instanceof Player player)) {
                sender.sendMessage("Use /vitals in-game to view your survival status.");
            } else if (plugin.getPlayerQualityOfLife() == null) {
                player.sendMessage(LEGACY_RED + "Player status is temporarily unavailable.");
            } else {
                plugin.getPlayerQualityOfLife().sendVitals(player);
            }
            return true;
        }
        if ("grave".equalsIgnoreCase(command.getName())
                || "tombstones".equalsIgnoreCase(command.getName())) {
            try { handleGrave(sender, args); }
            catch (IllegalStateException unavailable) {
                sender.sendMessage(LEGACY_RED + "Tombstone recovery is unavailable because its service did not initialise.");
            }
            return true;
        }
        if ("population".equalsIgnoreCase(command.getName())) {
            String[] populationArgs = new String[args.length + 1];
            populationArgs[0] = "population";
            System.arraycopy(args, 0, populationArgs, 1, args.length);
            handlePopulation(sender, populationArgs);
            return true;
        }
        if (args.length > 0 && "help".equalsIgnoreCase(args[0])) {
            sendCommandHelp(sender);
            return true;
        }
        if (dispatchShortcut(sender, command.getName(), args)) {
            return true;
        }
        if (args.length > 0 && "tester".equalsIgnoreCase(args[0])) {
            handleOwnerTester(sender, args);
            return true;
        }
        if (args.length > 0 && "onboarding".equalsIgnoreCase(args[0])) {
            handleOnboarding(sender, args);
            return true;
        }
        if (args.length > 0 && "profile".equalsIgnoreCase(args[0])) {
            handleProfileTransfer(sender, args);
            return true;
        }
        if (args.length > 0 && "companions".equalsIgnoreCase(args[0])) {
            handleCompanions(sender, args);
            return true;
        }
        if (args.length > 0 && "debug".equalsIgnoreCase(args[0])) {
            handleDebug(sender, args);
            return true;
        }
        if (args.length > 0 && "plugins".equalsIgnoreCase(args[0])) {
            if (requireExactArguments(sender, args, 1, "/platinum plugins")) handlePluginInventory(sender);
            return true;
        }
        if (args.length > 0 && "balance".equalsIgnoreCase(args[0])) {
            handleBalance(sender, args);
            return true;
        }
        if (args.length > 0 && "pay".equalsIgnoreCase(args[0])) {
            handlePay(sender, args);
            return true;
        }
        if (args.length > 0 && "market".equalsIgnoreCase(args[0])) {
            handleMarket(sender, args);
            return true;
        }
        if (args.length > 0 && "guildbank".equalsIgnoreCase(args[0])) {
            handleGuildBank(sender, args);
            return true;
        }
        if (args.length > 0 && "dragon".equalsIgnoreCase(args[0])) {
            handleDragonStewardship(sender, args);
            return true;
        }
        if (args.length > 0 && "wither".equalsIgnoreCase(args[0])) {
            handleWitherStewardship(sender, args);
            return true;
        }
        if (args.length > 0 && "economy".equalsIgnoreCase(args[0])) {
            handleEconomyReconciliation(sender, args);
            return true;
        }
        if (args.length > 0 && "money".equalsIgnoreCase(args[0])) {
            handleMoney(sender, args);
            return true;
        }
        if (args.length > 0 && "shop".equalsIgnoreCase(args[0])) {
            handleShopCommand(sender, args);
            return true;
        }
        if (args.length > 0 && "trade".equalsIgnoreCase(args[0])) {
            handleTradeCommand(sender, args);
            return true;
        }
        if (args.length > 0 && "moderate".equalsIgnoreCase(args[0])) {
            handleModeration(sender,args);
            return true;
        }
        if (args.length > 0 && "survival".equalsIgnoreCase(args[0])) {
            handleSurvival(sender, args);
            return true;
        }
        if (args.length > 0 && "event".equalsIgnoreCase(args[0])) {
            handleEventDirector(sender, args);
            return true;
        }
        if (args.length > 0 && "config".equalsIgnoreCase(args[0])) {
            handleConfigCommand(sender, args);
            return true;
        }
        if (args.length > 0 && "setup".equalsIgnoreCase(args[0])) {
            handleSetupCommand(sender, args);
            return true;
        }
        if (args.length > 0 && "health".equalsIgnoreCase(args[0])) {
            if (requireExactArguments(sender, args, 1, "/platinum health")) handleHealthDiagnostics(sender);
            return true;
        }
        if (args.length > 0 && "performance".equalsIgnoreCase(args[0])) {
            if (requireExactArguments(sender, args, 1, "/platinum performance")) handlePerformanceDiagnostics(sender);
            return true;
        }
        if (args.length > 0 && "platform".equalsIgnoreCase(args[0])) {
            if (requireExactArguments(sender, args, 1, "/platinum platform")) handlePlatformDiagnostics(sender);
            return true;
        }
        if (args.length > 0 && "modules".equalsIgnoreCase(args[0])) {
            handleModuleDiagnostics(sender, args);
            return true;
        }
        if (args.length > 0 && "diagnostics".equalsIgnoreCase(args[0])) {
            handleDiagnostics(sender, args);
            return true;
        }
        if (args.length > 0 && "world".equalsIgnoreCase(args[0])) {
            handleWorldLifecyclePreview(sender, args);
            return true;
        }
        if (args.length > 0 && "recovery".equalsIgnoreCase(args[0])) {
            handleRecovery(sender, args);
            return true;
        }
        if (args.length > 0 && "dungeon-recovery".equalsIgnoreCase(args[0])) {
            handleDungeonInstanceRecovery(sender, args);
            return true;
        }
        if (args.length > 0 && "challenge".equalsIgnoreCase(args[0])) {
            handlePlayerChallengeGovernance(sender, args);
            return true;
        }
        if (args.length > 0 && "rewards".equalsIgnoreCase(args[0])) {
            handleRewardDiagnostics(sender, args);
            return true;
        }
        if (args.length > 0 && "progress".equalsIgnoreCase(args[0])) {
            handleProgressCommand(sender, args);
            return true;
        }
        if (args.length > 0 && "xp".equalsIgnoreCase(args[0])) {
            handleExperienceCommand(sender, args);
            return true;
        }
        if (args.length > 0 && "level".equalsIgnoreCase(args[0])) {
            handleLevelCommand(sender, args);
            return true;
        }
        if (args.length > 0 && "skills".equalsIgnoreCase(args[0])) {
            handleSkills(sender, args);
            return true;
        }
        if (args.length > 0 && "abilities".equalsIgnoreCase(args[0])) {
            handleAbilitiesList(sender, args);
            return true;
        }
        if (args.length > 0 && "ability".equalsIgnoreCase(args[0])) {
            handleAbilityCommand(sender, args);
            return true;
        }
        if (args.length > 0 && "setting".equalsIgnoreCase(args[0])) {
            handleDeveloperSetting(sender, args);
            return true;
        }
        if (args.length > 0 && ("confirm".equalsIgnoreCase(args[0]) || "cancel".equalsIgnoreCase(args[0]))) {
            if (!requireCapability(sender, "developer.settings")) {
                return true;
            }
            if (!(sender instanceof Player player)) {
                sender.sendMessage(LEGACY_RED + "Only a player can confirm a pending setting change.");
                return true;
            }
            try {
                if ("cancel".equalsIgnoreCase(args[0])) {
                    plugin.getAdminModule().developerSettings().cancel(player);
                    player.sendMessage(LEGACY_GREEN + "Pending developer change cancelled.");
                } else {
                    DeveloperSettingsService.ChangeResult result =
                            plugin.getAdminModule().developerSettings().confirm(player);
                    player.sendMessage(LEGACY_YELLOW + "Developer change: " + result.name());
                }
            } catch (IllegalStateException unavailable) {
                player.sendMessage(LEGACY_RED + "Developer settings are currently unavailable.");
            }
            return true;
        }
        if (!(sender instanceof Player player)) {
            sender.sendMessage("Use /platinum in-game to open the player menu.");
            return true;
        }
        if (args.length == 0 || "menu".equalsIgnoreCase(args[0])) {
            PlatinumMenu menu = plugin.getPlatinumMenu();
            if (menu == null) {
                sender.sendMessage(LEGACY_RED
                        + "The Platinum player menu is unavailable because its service did not initialise.");
                var diagnostics = plugin.getDiagnosticService();
                if (diagnostics != null) {
                    diagnostics.record(com.platinum.core.diagnostics.DiagnosticSeverity.ERROR,
                            "menus", com.platinum.core.diagnostics.DiagnosticPhase.RUNTIME,
                            "The /platinum menu command was used while PlatinumMenu was not initialised.", null);
                }
                return true;
            }
            menu.openPlayerMenu(player);
            return true;
        }
        if ("admin".equalsIgnoreCase(args[0])) {
            if (!requireCapability(player, "admin.panel")) {
                return true;
            }
            openMain(player);
            return true;
        }
        if (!requireCapability(player, "admin.panel")) {
            return true;
        }
        openMain(player);
        return true;
    }





    private static String[] prependCommand(String command, String[] args) {
        String[] routed = new String[args.length + 1];
        routed[0] = command;
        System.arraycopy(args, 0, routed, 1, args.length);
        return routed;
    }

    private boolean requireExactArguments(CommandSender sender, String[] args, int expected,
                                          String usage) {
        if (args.length == expected) return true;
        sender.sendMessage(LEGACY_YELLOW + "Usage: " + usage);
        return false;
    }

    private boolean dispatchShortcut(CommandSender sender, String commandName, String[] args) {
        String root = commandName.toLowerCase(java.util.Locale.ROOT);
        String[] routed = prependCommand(root, args);
        switch (root) {
            case "balance" -> handleBalance(sender, routed);
            case "pay" -> handlePay(sender, routed);
            case "market" -> handleMarket(sender, routed);
            case "guildbank" -> handleGuildBank(sender, routed);
            case "trade" -> handleTradeCommand(sender, routed);
            case "companions" -> handleCompanions(sender, routed);
            case "progress" -> handleProgressCommand(sender, routed);
            case "xp" -> handleExperienceCommand(sender, routed);
            case "level" -> handleLevelCommand(sender, routed);
            case "skills" -> handleSkills(sender, routed);
            case "abilities" -> handleAbilitiesList(sender, routed);
            case "ability" -> handleAbilityCommand(sender, routed);
            case "survival" -> handleSurvival(sender, routed);
            case "event" -> handleEventDirector(sender, routed);
            case "moderate" -> handleModeration(sender, routed);
            case "admin" -> {
                if (!allows(sender, "admin.panel")) {
                    sender.sendMessage(LEGACY_RED + "You do not have permission to open the Platinum staff panel.");
                } else if (!(sender instanceof Player player)) {
                    sender.sendMessage("The Platinum staff panel must be opened in-game.");
                } else {
                    openMain(player);
                }
            }
            case "diagnostics" -> handleDiagnostics(sender, routed);
            case "health" -> { if (requireExactArguments(sender, args, 0, "/health")) handleHealthDiagnostics(sender); }
            case "modules" -> handleModuleDiagnostics(sender, routed);
            case "platform" -> { if (requireExactArguments(sender, args, 0, "/platform")) handlePlatformDiagnostics(sender); }
            case "config" -> handleConfigCommand(sender, routed);
            case "setup" -> handleSetupCommand(sender, routed);
            case "rewards" -> handleRewardDiagnostics(sender, routed);
            case "money" -> handleMoney(sender, routed);
            case "economy" -> handleEconomyReconciliation(sender, routed);
            case "plugins" -> { if (requireExactArguments(sender, args, 0, "/plugins")) handlePluginInventory(sender); }
            case "debug" -> handleDebug(sender, routed);
            case "performance" -> { if (requireExactArguments(sender, args, 0, "/performance")) handlePerformanceDiagnostics(sender); }
            case "onboarding" -> handleOnboarding(sender, routed);
            case "profile" -> handleProfileTransfer(sender, routed);
            case "challenge" -> handlePlayerChallengeGovernance(sender, routed);
            case "recovery" -> handleRecovery(sender, routed);
            case "dungeon-recovery" -> handleDungeonInstanceRecovery(sender, routed);
            case "world" -> handleWorldLifecyclePreview(sender, routed);
            case "tester" -> handleOwnerTester(sender, routed);
            default -> { return false; }
        }
        return true;
    }

    private void handlePerformanceDiagnostics(CommandSender sender) {
        if (!allows(sender, "performance.notify")
                && !allows(sender, "admin.panel")
                && !allows(sender, "developer.tools")) {
            sender.sendMessage(LEGACY_RED + "You do not have permission to view performance diagnostics.");
            return;
        }
        var performance = plugin.getAdaptivePerformanceService();
        if (performance == null) {
            sender.sendMessage(LEGACY_RED + "Adaptive performance monitoring is unavailable.");
            return;
        }
        sender.sendMessage(LEGACY_GOLD + "Platinum Adaptive Performance");
        for (String line : performance.statusLines()) sender.sendMessage(LEGACY_YELLOW + line);
    }

    private boolean allows(CommandSender sender, String capability) {
        return plugin.getCapabilityService() != null
                && plugin.getCapabilityService().allows(sender, capability);
    }
    /** Tab completion fails closed when the optional recovery service is unavailable. */
    private com.platinum.core.death.TombstoneService tombstoneServiceForSuggestions() {
        try {
            return plugin.getTombstoneService();
        } catch (IllegalStateException unavailable) {
            return null;
        }
    }

    private List<String> matching(String prefix, List<String> candidates) {
        return CommandSuggestionRules.filter(prefix, candidates);
    }

    private List<String> onlinePlayerNames(String prefix) {
        return matching(prefix, Bukkit.getOnlinePlayers().stream().map(Player::getName).toList());
    }

    private void sendCommandHelp(CommandSender sender) {
        sender.sendMessage(LEGACY_GOLD + "Platinum Core • Commands");
        sender.sendMessage(LEGACY_YELLOW + "/menu" + LEGACY_GRAY + " — Open the player menu");
        sender.sendMessage(LEGACY_YELLOW + "/balance [player] | history [1-50]"
                + LEGACY_GRAY + " — View account balance and receipts");
        sender.sendMessage(LEGACY_YELLOW + "/pay <player> <amount>"
                + LEGACY_GRAY + " — Send a player payment");
        sender.sendMessage(LEGACY_YELLOW + "/progress | /skills | /abilities | /ability"
                + LEGACY_GRAY + " — View progression and abilities");
        sender.sendMessage(LEGACY_YELLOW + "/companions [roster|help]"
                + LEGACY_GRAY + " — Manage your companions");
        sender.sendMessage(LEGACY_YELLOW + "/onboarding"
                + LEGACY_GRAY + " — Review or resume optional onboarding");
        sender.sendMessage(LEGACY_YELLOW + "/grave [list|public|open <uuid>]"
                + LEGACY_GRAY + " — Recover permanent tombstones");
        sender.sendMessage(LEGACY_YELLOW + "/atlas" + LEGACY_GRAY + " — Open your World Atlas");
        sender.sendMessage(LEGACY_YELLOW + "/vitals" + LEGACY_GRAY + " — View survival status");
        sender.sendMessage(LEGACY_YELLOW + "/feedback <good|bad> <message>"
                + LEGACY_GRAY + " — Send player feedback");
        if (allows(sender, "admin.panel")) {
            sender.sendMessage(LEGACY_GOLD + "Staff");
            sender.sendMessage(LEGACY_YELLOW + "/admin | /recovery | /dungeon-recovery | /world | /tester reset"
                    + LEGACY_GRAY + " — Staff controls and read-only recovery/world checks");
            if (allows(sender, "admin.recovery.reconcile")) {
                sender.sendMessage(LEGACY_YELLOW + "/platinum recovery forge-review|guildbank-review <id> <reason>"
                        + LEGACY_GRAY + " — Escalate an unresolved transaction to staff manual review");
                sender.sendMessage(LEGACY_YELLOW + "/platinum recovery forge-refund-confirm|guildbank-commit-confirm <id> <reason>"
                        + LEGACY_GRAY + " — Reconcile only when the exact durable receipt exists");
            }
        }
        if (allows(sender, "admin.config")) {
            sender.sendMessage(LEGACY_YELLOW + "/config | /setup"
                    + LEGACY_GRAY + " — Validate, preview and manage approved server setup");
        }
        if (allows(sender, "admin.health")) {
            sender.sendMessage(LEGACY_YELLOW + "/health" + LEGACY_GRAY + " — Server health diagnostics");
        }
        if (allows(sender, "admin.modules")) {
            sender.sendMessage(LEGACY_YELLOW + "/modules" + LEGACY_GRAY + " — Module readiness");
        }
        if (allows(sender, "admin.platform")) {
            sender.sendMessage(LEGACY_YELLOW + "/platform" + LEGACY_GRAY + " — Platform diagnostics");
        }
        if (allows(sender, "admin.events.manage")) {
            sender.sendMessage(LEGACY_YELLOW + "/event" + LEGACY_GRAY + " — Event management");
        }
        if (allows(sender, "moderator.reports.review")) {
            sender.sendMessage(LEGACY_YELLOW + "/moderate" + LEGACY_GRAY + " — Permission-gated moderation tools");
        }
        if (allows(sender, "admin.rewards")) {
            sender.sendMessage(LEGACY_YELLOW + "/rewards" + LEGACY_GRAY + " — Reward transaction diagnostics");
        }
        if (allows(sender, "admin.shop.manage")) {
            sender.sendMessage(LEGACY_YELLOW + "/platinum shop reload" + LEGACY_GRAY + " — Reload the native shop catalogue");
        }
        if (allows(sender, "developer.tools")) {
            sender.sendMessage(LEGACY_YELLOW + "/debug" + LEGACY_GRAY + " — Developer diagnostics");
        }
        if (allows(sender, "developer.diagnostics")) {
            sender.sendMessage(LEGACY_YELLOW + "/diagnostics | /performance"
                    + LEGACY_GRAY + " — Read-only diagnostic reports and performance status");
        }
        if (allows(sender, "admin.plugins.inspect")) {
            sender.sendMessage(LEGACY_YELLOW + "/plugins" + LEGACY_GRAY + " — Read-only plugin inventory");
        }
        if (allows(sender, "developer.settings")) {
            sender.sendMessage(LEGACY_YELLOW + "/setting | /confirm | /cancel"
                    + LEGACY_GRAY + " — Developer setting previews and approvals");
        }
        if (allows(sender, "admin.economy.manage")) {
            sender.sendMessage(LEGACY_YELLOW + "/money" + LEGACY_GRAY + " — Administer test or player balances");
        }
        if (allows(sender, "admin.economy.reconcile")) {
            sender.sendMessage(LEGACY_YELLOW + "/economy analytics | reconcile"
                    + LEGACY_GRAY + " — Inspect and reconcile the transaction journal");
        }
        if (allows(sender, "admin.tombstones.review")) {
            sender.sendMessage(LEGACY_YELLOW + "/grave review [uuid]"
                    + LEGACY_GRAY + " — Read-only interrupted-claim review");
        }
        if (allows(sender, "population.debug") || allows(sender, "population.spawn")) {
            sender.sendMessage(LEGACY_YELLOW + "/population status|create|spawn"
                    + LEGACY_GRAY + " — Population diagnostics and approved spawn actions");
        }
        sender.sendMessage(LEGACY_GRAY + "Use /platinum <command> help for feature-specific usage where available.");
    }

    @Override
    public List<String> onTabComplete(CommandSender sender, Command command, String alias, String[] args) {
        String root = command.getName().toLowerCase(java.util.Locale.ROOT);
        if (isTestMode()) {
            return com.platinum.core.setup.TestModeCommandPolicy.suggestions(root, args);
        }
        if ("platinum".equals(root)) {
            if (args.length == 1) {
                java.util.Set<String> availableCapabilities = new java.util.HashSet<>();
                for (String capability : List.of("admin.panel", "admin.config", "admin.health",
                        "admin.modules", "admin.platform", "admin.economy.manage",
                        "admin.economy.reconcile", "admin.shop.manage", "admin.rewards",
                        "admin.events.manage", "moderator.players.warn", "moderator.players.mute",
                        "moderator.players.kick", "moderator.players.tempban", "developer.tools",
                        "developer.settings", "developer.diagnostics", "admin.plugins.inspect",
                        "population.debug", "population.spawn")) {
                    if (allows(sender, capability)) availableCapabilities.add(capability);
                }
                if (allows(sender, "performance.notify")) {
                    availableCapabilities.add("platinum.performance.notify");
                }
                List<String> candidates = CommandSuggestionRules.platinumRoots(availableCapabilities);
                return matching(args[0], candidates);
            }
            if (args.length == 2) {
                String action = args[0].toLowerCase(java.util.Locale.ROOT);
                return switch (action) {
                    case "balance" -> {
                        List<String> options = new ArrayList<>(List.of("history"));
                        if (allows(sender, "admin.economy.inspect")) {
                            options.addAll(Bukkit.getOnlinePlayers().stream().map(Player::getName).toList());
                        }
                        yield matching(args[1], options);
                    }
                    case "pay" -> onlinePlayerNames(args[1]);
                    case "trade" -> {
                        List<String> options = new ArrayList<>(List.of("accept", "deny", "cancel", "help"));
                        options.addAll(Bukkit.getOnlinePlayers().stream().map(Player::getName).toList());
                        yield matching(args[1], options);
                    }
                    case "market" -> {
                        List<String> options = new ArrayList<>(List.of(
                                "help", "list", "search", "buy", "offer", "my", "offers",
                                "accept", "decline", "cancel", "mailbox", "receipts"));
                        if (allows(sender, "admin.marketplace.manage")) {
                            options.addAll(List.of("analytics", "reconcile"));
                        }
                        yield matching(args[1], options);
                    }
                    case "guildbank" -> matching(args[1], List.of(
                            "help", "balance", "deposit", "withdraw", "confirm", "cancel", "status", "new"));
                    case "companions" -> matching(args[1], List.of(
                            "help", "catalogue", "roster", "inspect", "summon", "stable",
                            "rename", "release", "stance", "attack"));
                    case "onboarding" -> matching(args[1], List.of(
                            "status", "complete", "skip", "resume", "review"));
                    case "profile" -> {
                        List<String> options = new ArrayList<>(List.of("export"));
                        if (allows(sender, "admin.progression.manage")) options.add("import");
                        yield matching(args[1], options);
                    }
                    case "skills" -> allows(sender, "admin.skills.manage")
                            ? matching(args[1], List.of("give"))
                            : List.of();
                    case "population" -> {
                        List<String> options = new ArrayList<>();
                        if (allows(sender, "population.debug")) options.add("status");
                        if (allows(sender, "population.spawn")) options.addAll(List.of("create", "spawn"));
                        yield matching(args[1], options);
                    }
                    case "moderate" -> {
                        java.util.Set<String> moderationCapabilities = new java.util.HashSet<>();
                        for (String capability : List.of("moderator.players.warn", "moderator.players.mute",
                                "moderator.players.kick", "moderator.players.tempban")) {
                            if (allows(sender, capability)) moderationCapabilities.add(capability);
                        }
                        yield matching(args[1], CommandSuggestionRules.moderationActions(moderationCapabilities));
                    }
                    case "economy" -> allows(sender, "admin.economy.reconcile")
                            ? matching(args[1], List.of("analytics", "reconcile"))
                            : List.of();
                    case "config" -> allows(sender, "admin.config")
                            ? matching(args[1], List.of("validate", "preview", "reload"))
                            : List.of();
                    case "setup" -> matching(args[1], List.of(
                            "catalogue", "wizard", "preview", "review", "approve", "apply", "reconcile"));
                    default -> List.of();
                };
            }
            if (args.length == 3 && "setup".equalsIgnoreCase(args[0])) {
                if ("catalogue".equalsIgnoreCase(args[1])) {
                    return matching(args[2], List.of("all", "player", "moderator", "admin",
                            "owner", "roles", "world", "diagnostics"));
                }
                if ("wizard".equalsIgnoreCase(args[1])) {
                    return matching(args[2], List.of("start", "resume", "profile", "spawn",
                            "respawn", "answer", "preview", "cancel"));
                }
            }
            if (args.length == 4 && "setup".equalsIgnoreCase(args[0])
                    && "wizard".equalsIgnoreCase(args[1])) {
                return switch (args[2].toLowerCase(java.util.Locale.ROOT)) {
                    case "profile" -> matching(args[3], List.of("survival", "rpg", "town-community",
                            "mini-games", "hardcore", "prison", "skyblock", "creative", "custom"));
                    case "spawn" -> matching(args[3], List.of("WORLD_SPAWN", "CUSTOM", "VILLAGE_HUB"));
                    case "respawn" -> matching(args[3], List.of("WORLD_DEFAULT", "SERVER_SPAWN"));
                    case "answer" -> matching(args[3], ServerSetupQuestionnaire.questions().stream()
                            .map(ServerSetupQuestionnaire.Question::id).toList());
                    default -> List.of();
                };
            }
            if (args.length == 5 && "setup".equalsIgnoreCase(args[0])
                    && "wizard".equalsIgnoreCase(args[1]) && "answer".equalsIgnoreCase(args[2])) {
                ServerSetupQuestionnaire.Question question = ServerSetupQuestionnaire.Question.fromId(args[3]);
                return question == null ? List.of() : matching(args[4],
                        question.options().keySet().stream().sorted().toList());
            }
            if (args.length == 3 && "trade".equalsIgnoreCase(args[0])
                    && !List.of("accept", "deny", "cancel", "help").contains(args[1].toLowerCase(java.util.Locale.ROOT))) {
                return List.of();
            }
            if (args.length == 3 && "balance".equalsIgnoreCase(args[0])
                    && "history".equalsIgnoreCase(args[1])) {
                return matching(args[2], List.of("10", "20", "50"));
            }
            if (args.length == 3 && "moderate".equalsIgnoreCase(args[0])) {
                String required = switch (args[1].toLowerCase(java.util.Locale.ROOT)) {
                    case "warn" -> "moderator.players.warn";
                    case "mute" -> "moderator.players.mute";
                    case "kick" -> "moderator.players.kick";
                    case "tempban" -> "moderator.players.tempban";
                    default -> null;
                };
                if (required != null && allows(sender, required)) return onlinePlayerNames(args[2]);
            }
            if (args.length == 4 && "moderate".equalsIgnoreCase(args[0])) {
                if ("mute".equalsIgnoreCase(args[1]) && allows(sender, "moderator.players.mute")) {
                    return matching(args[3], List.of("10", "30", "60", "1440", "10080"));
                }
                if ("tempban".equalsIgnoreCase(args[1]) && allows(sender, "moderator.players.tempban")) {
                    return matching(args[3], List.of("1", "6", "24", "168", "720"));
                }
            }
            return List.of();
        }
        if ("grave".equals(root) || "tombstones".equals(root)) {
            if (args.length == 1) {
                List<String> actions = new ArrayList<>(List.of("list", "public", "open"));
                if (allows(sender, "admin.tombstones.review")) actions.add("review");
                return matching(args[0], actions);
            }
            if (args.length == 2 && "review".equalsIgnoreCase(args[0])
                    && allows(sender, "admin.tombstones.review")) {
                var service = tombstoneServiceForSuggestions();
                if (service == null) return List.of();
                return matching(args[1], service.recoveryQueue().stream()
                        .map(item -> item.id().toString()).toList());
            }
            if (args.length == 2 && "open".equalsIgnoreCase(args[0])
                    && sender instanceof Player player) {
                var service = tombstoneServiceForSuggestions();
                if (service == null) return List.of();
                List<String> ids = new ArrayList<>();
                service.list(player.getUniqueId(), false)
                        .forEach(item -> ids.add(item.id().toString()));
                service.publicList().forEach(item -> ids.add(item.id().toString()));
                return matching(args[1], ids.stream().distinct().toList());
            }
            return List.of();
        }
        if ("population".equals(root) && args.length == 1) {
            List<String> actions = new ArrayList<>();
            if (allows(sender, "population.debug")) actions.add("status");
            if (allows(sender, "population.spawn")) actions.addAll(List.of("create", "spawn"));
            return matching(args[0], actions);
        }
        if ("feedback".equals(root) && args.length == 1) {
            boolean canReview = allows(sender, "feedback.review")
                    || allows(sender, "admin.panel")
                    || allows(sender, "developer.tools");
            return matching(args[0], CommandSuggestionRules.feedbackActions(canReview));
        }
        if (!"platinum".equals(root) && args.length > 0
                && plugin.getCommand("platinum") != null
                && List.of("balance", "pay", "market", "guildbank", "trade", "companions",
                        "progress", "xp", "level", "skills", "abilities", "ability", "survival",
                        "event", "moderate", "admin", "diagnostics", "health", "modules",
                        "platform", "config", "setup", "rewards", "money", "economy", "plugins",
                        "debug", "performance", "onboarding", "profile", "challenge", "recovery",
                        "dungeon-recovery", "world", "tester").contains(root)) {
            return onTabComplete(sender, plugin.getCommand("platinum"), "platinum",
                    prependCommand(root, args));
        }
        return List.of();
    }

    private void handleCompanions(CommandSender sender, String[] args) {
        if (!(sender instanceof Player player)) {
            sender.sendMessage(LEGACY_YELLOW + "Companion commands must be used in-game.");
            return;
        }
        var adventure = plugin.getAdventureModule();
        if (adventure == null) {
            player.sendMessage(LEGACY_RED + "The companion service is unavailable.");
            return;
        }
        if (args.length == 1 || "catalogue".equalsIgnoreCase(args[1])) {
            adventure.openCompanionCatalogue(player);
            return;
        }
        String action = args[1].toLowerCase(java.util.Locale.ROOT);
        if ("help".equals(action)) {
            player.sendMessage(LEGACY_GOLD + "Companion commands");
            player.sendMessage(LEGACY_YELLOW + "/platinum companions - open catalogue");
            player.sendMessage(LEGACY_YELLOW + "/platinum companions recruit" + LEGACY_GRAY + " — register your nearby tamed wolf, cat, horse or parrot");
            player.sendMessage(LEGACY_YELLOW + "/platinum companions roster");
            player.sendMessage(LEGACY_YELLOW + "/platinum companions inspect <instance-uuid>");
            player.sendMessage(LEGACY_YELLOW + "/platinum companions summon <instance-uuid>");
            player.sendMessage(LEGACY_YELLOW + "/platinum companions stable <instance-uuid>");
            player.sendMessage(LEGACY_YELLOW + "/platinum companions rename <instance-uuid> <name>");
            player.sendMessage(LEGACY_YELLOW + "/platinum companions release <instance-uuid> confirm");
            player.sendMessage(LEGACY_YELLOW + "/platinum companions stance <instance-uuid> follow|stay|defend");
            player.sendMessage(LEGACY_YELLOW + "/platinum companions attack <instance-uuid>");
            return;
        }
        if ("recruit".equals(action)) {
            adventure.recruitNearestOwnedCompanion(player);
            return;
        }
        if ("roster".equals(action)) {
            var roster = adventure.companionRoster(player);
            if (roster.isEmpty()) {
                player.sendMessage(LEGACY_YELLOW + "You do not own any registered Platinum companions yet.");
                return;
            }
            player.sendMessage(LEGACY_GOLD + "Your companions:");
            for (var companion : roster) {
                String name = companion.customName().isBlank()
                        ? companion.catalogueId() : companion.customName();
                player.sendMessage(LEGACY_GRAY + name + " | " + companion.entityType()
                        + " | " + companion.state().name().toLowerCase(java.util.Locale.ROOT)
                        + " | Level " + companion.level()
                        + " | ID " + companion.instanceId());
            }
            return;
        }
        if (args.length < 3) {
            player.sendMessage(LEGACY_YELLOW + "Usage: /platinum companions help");
            return;
        }
        java.util.UUID instanceId;
        try {
            instanceId = java.util.UUID.fromString(args[2]);
        } catch (IllegalArgumentException invalid) {
            player.sendMessage(LEGACY_RED + "That companion instance ID is invalid.");
            return;
        }
        switch (action) {
            case "inspect" -> adventure.inspectCompanion(player, instanceId).ifPresentOrElse(
                    companion -> player.sendMessage(LEGACY_GOLD + companion.catalogueId()
                            + " | " + companion.state().name().toLowerCase(java.util.Locale.ROOT)
                            + " | Level " + companion.level() + " | XP " + companion.experience()
                            + " | Acquired via " + companion.acquisitionSource()),
                    () -> player.sendMessage(LEGACY_RED + "That companion is not in your roster."));
            case "summon" -> player.sendMessage(adventure.summonCompanion(player, instanceId)
                    ? LEGACY_GREEN + "Companion summoned." : LEGACY_RED + "That companion could not be summoned safely.");
            case "attack" -> player.sendMessage(adventure.commandCompanionAttack(player, instanceId)
                    ? LEGACY_GREEN + "Your companion is attacking the hostile mob you targeted."
                    : LEGACY_RED + "No safe hostile target was found in your line of sight, or your companion is unavailable.");
            case "stable" -> player.sendMessage(adventure.stableCompanion(player, instanceId)
                    ? LEGACY_GREEN + "Companion stabled." : LEGACY_RED + "That companion could not be stabled safely.");
            case "rename" -> {
                if (args.length < 4) {
                    player.sendMessage(LEGACY_YELLOW + "Usage: /platinum companions rename <instance-uuid> <name>");
                    return;
                }
                String name = String.join(" ", java.util.Arrays.copyOfRange(args, 3, args.length));
                player.sendMessage(adventure.renameCompanion(player, instanceId, name)
                        ? LEGACY_GREEN + "Companion renamed." : LEGACY_RED + "The companion could not be renamed.");
            }

            case "stance" -> {
                if (args.length != 4) {
                    player.sendMessage(LEGACY_YELLOW + "Usage: /platinum companions stance <instance-uuid> follow|stay|defend");
                    return;
                }
                CompanionStance stance;
                try {
                    stance = CompanionStance.valueOf(args[3].toUpperCase(java.util.Locale.ROOT));
                } catch (IllegalArgumentException invalid) {
                    player.sendMessage(LEGACY_RED + "Choose follow, stay or defend.");
                    return;
                }
                player.sendMessage(adventure.setCompanionStance(player, instanceId, stance)
                        ? LEGACY_GREEN + "Companion stance set to " + stance.name().toLowerCase(java.util.Locale.ROOT) + "."
                        : LEGACY_RED + "That companion's stance could not be changed.");
            }
            case "release" -> {
                if (args.length != 4 || !"confirm".equalsIgnoreCase(args[3])) {
                    player.sendMessage(LEGACY_YELLOW + "This releases the Platinum roster link, not the vanilla pet. Confirm with: /platinum companions release "
                            + instanceId + " confirm");
                    return;
                }
                player.sendMessage(adventure.releaseCompanion(player, instanceId)
                        ? LEGACY_GREEN + "Companion released from your Platinum roster."
                        : LEGACY_RED + "That companion could not be released.");
            }
            default -> player.sendMessage(LEGACY_YELLOW + "Unknown companion action. Use /platinum companions help.");
        }
    }


    private void handleGrave(CommandSender sender, String[] args) {
        if (!(sender instanceof Player player)) {
            sender.sendMessage("Permanent tombstone commands require an in-game player.");
            return;
        }
        if (!plugin.getConfig().getBoolean("core.death-recovery.enabled", false)
                || !plugin.getConfig().getBoolean("core.death-recovery.tombstones.enabled", false)) {
            player.sendMessage(LEGACY_YELLOW + "Permanent tombstones are currently disabled.");
            return;
        }
        var tombstoneService = plugin.getTombstoneService();
        if (args.length > 2) {
            player.sendMessage(LEGACY_YELLOW + "Usage: /grave [list [page]|public [page]|open <tombstone-uuid>|review [tombstone-uuid]]");
            return;
        }
        String action = args.length == 0 ? "list" : args[0].toLowerCase(java.util.Locale.ROOT);
        if ("open".equals(action)) {
            if (args.length != 2) {
                player.sendMessage(LEGACY_YELLOW + "Usage: /grave open <tombstone-uuid>");
                return;
            }
            try {
                tombstoneService.open(player, java.util.UUID.fromString(args[1]));
            } catch (IllegalArgumentException invalid) {
                player.sendMessage(LEGACY_RED + "That tombstone ID is invalid.");
            }
            return;
        }
        if ("public".equals(action)) {
            int page = parseGravePage(player, args.length > 1 ? args[1] : null);
            if (page < 0) return;
            var service = tombstoneService;
            int total = service.publicCount();
            var publicGraves = service.publicList(page);
            if (publicGraves.isEmpty()) {
                player.sendMessage(LEGACY_GRAY + "There are no public tombstones on that page.");
                return;
            }
            player.sendMessage(LEGACY_GOLD + "Public tombstones • page " + (page + 1)
                    + " of " + Math.max(1, (total + 19) / 20) + ":");
            for (var grave : publicGraves) {
                player.sendMessage(LEGACY_YELLOW + grave.id() + LEGACY_GRAY + " • "
                        + grave.worldName() + " " + grave.x() + ", " + grave.y() + ", " + grave.z()
                        + " • " + grave.itemStacks() + " stacks • owner " + grave.owner());
            }
            player.sendMessage(LEGACY_GRAY + "Use /grave public " + (page + 2)
                    + " for the next page, or /grave open <tombstone-uuid> to retrieve items.");
            return;
        }
        if ("review".equals(action)) {
            if (!allows(player, "admin.tombstones.review")) {
                player.sendMessage(LEGACY_RED + "You do not have permission to review interrupted tombstone claims.");
                return;
            }
            if (args.length > 1) {
                try {
                    java.util.UUID id = java.util.UUID.fromString(args[1]);
                    var details = tombstoneService.recoveryDetails(id);
                    if (details.isEmpty()) {
                        player.sendMessage(LEGACY_GRAY + "No pending recovery payload exists for that tombstone.");
                    } else {
                        player.sendMessage(LEGACY_GOLD + "Pending tombstone payload " + id + ":");
                        details.forEach(line -> player.sendMessage(LEGACY_YELLOW + " • " + line));
                        player.sendMessage(LEGACY_GRAY + "Read-only review only. Never replay this payload without checking the actor's inventory and the durable record.");
                    }
                } catch (IllegalArgumentException invalid) {
                    player.sendMessage(LEGACY_RED + "That tombstone ID is invalid.");
                }
                return;
            }
            var pending = tombstoneService.recoveryQueue();
            player.sendMessage(LEGACY_GOLD + "Tombstone recovery review queue: " + pending.size());
            for (var entry : pending) {
                player.sendMessage(LEGACY_YELLOW + entry.id() + LEGACY_GRAY
                        + " • owner " + entry.owner() + " • " + entry.itemStacks()
                        + " pending stacks • actor " + (entry.pendingActor() == null
                                ? "unknown" : entry.pendingActor()) + " • manual reconciliation only");
            }
            player.sendMessage(LEGACY_GRAY + "Use /grave review <tombstone-uuid> for the pending item summary.");
            return;
        }
        if (!"list".equals(action)) {
            player.sendMessage(LEGACY_YELLOW + "Usage: /grave [list [page]|public [page]|open <tombstone-uuid>|review [tombstone-uuid]]");
            return;
        }
        int page = parseGravePage(player, args.length > 1 ? args[1] : null);
        if (page < 0) return;
        var service = tombstoneService;
        int total = service.ownedCount(player.getUniqueId());
        var graves = service.list(player.getUniqueId(), false, page);
        if (graves.isEmpty()) {
            player.sendMessage(LEGACY_GRAY + "You have no tombstones on that page.");
            return;
        }
        player.sendMessage(LEGACY_GOLD + "Your permanent tombstones • page "
                + (page + 1) + " of " + Math.max(1, (total + 19) / 20) + ":");
        for (var grave : graves) {
            player.sendMessage(LEGACY_YELLOW + grave.id() + LEGACY_GRAY + " • "
                    + grave.worldName() + " " + grave.x() + ", " + grave.y() + ", " + grave.z()
                    + " • " + grave.itemStacks() + " stacks"
                    + (grave.claimPending() ? " • MANUAL REVIEW REQUIRED" : ""));
        }
        player.sendMessage(LEGACY_GRAY + "Use /grave list " + (page + 2)
                + " for the next page, /grave public to see public graves, or /grave open <tombstone-uuid>.");
    }


    private int parseGravePage(Player player, String rawPage) {
        if (rawPage == null || rawPage.isBlank()) return 0;
        try {
            int requested = Integer.parseInt(rawPage);
            if (requested < 1 || requested > 100_000) throw new NumberFormatException();
            return requested - 1;
        } catch (NumberFormatException invalid) {
            player.sendMessage(LEGACY_YELLOW + "Page must be a whole number from 1 to 100000.");
            return -1;
        }
    }

    private void handlePopulation(CommandSender sender, String[] args) {
        boolean spawnAction = args.length > 1
                && ("spawn".equalsIgnoreCase(args[1]) || "create".equalsIgnoreCase(args[1]));
        String requiredCapability = spawnAction ? "population.spawn" : "population.debug";
        if (!plugin.getCapabilityService().allows(sender, requiredCapability)) {
            sender.sendMessage(LEGACY_RED + (spawnAction
                    ? "You do not have permission to create or spawn Living Population NPCs."
                    : "You do not have permission to view Living Population diagnostics."));
            return;
        }
        var module = plugin.getPopulationModule();
        if (module == null) {
            sender.sendMessage(LEGACY_RED + "Living Population module is unavailable.");
            return;
        }

        if (args.length > 1 && "create".equalsIgnoreCase(args[1])) {
            if (!(sender instanceof Player player)) {
                sender.sendMessage(LEGACY_YELLOW + "NPC creation must be started in-game at a safe home location.");
                return;
            }
            if (args.length < 5) {
                sender.sendMessage(LEGACY_YELLOW
                        + "Usage: /population create <friendly|neutral|hostile> <faction-id> <display name>");
                return;
            }
            com.platinum.core.population.PopulationNpcIdentity.Role role;
            try {
                role = com.platinum.core.population.PopulationNpcIdentity.Role.valueOf(
                        args[2].toUpperCase(java.util.Locale.ROOT));
            } catch (IllegalArgumentException invalid) {
                sender.sendMessage(LEGACY_RED + "Choose friendly, neutral or hostile.");
                return;
            }
            String faction = args[3].toLowerCase(java.util.Locale.ROOT);
            String displayName = String.join(" ", java.util.Arrays.copyOfRange(args, 4, args.length));
            var result = module.createAndSpawnNpc(player.getLocation(), player.getUniqueId(), role, faction, displayName);
            switch (result.status()) {
                case SPAWNED -> sender.sendMessage(LEGACY_GREEN + "NPC created and spawned. ID: " + result.npcId());
                case REGISTERED_NOT_SPAWNED -> sender.sendMessage(LEGACY_YELLOW
                        + "NPC identity was saved, but it could not spawn yet. Use /population spawn "
                        + result.npcId() + " when its home area is loaded and safe.");
                case MANUAL_REVIEW_REQUIRED -> sender.sendMessage(LEGACY_YELLOW
                        + "The identity and spawn intent were saved, but the entity result is uncertain. Do not retry spawning; recovery review must reconcile it. ID: "
                        + result.npcId());
                case FEATURE_DISABLED -> sender.sendMessage(LEGACY_RED + "NPC spawning is disabled in the population feature settings.");
                case INDEX_NOT_READY -> sender.sendMessage(LEGACY_YELLOW + "The loaded-world index is still preparing. Try again shortly.");
                case UNSAFE_LOCATION -> sender.sendMessage(LEGACY_RED + "No safe, already-loaded home location was found nearby.");
                case CAPACITY_REACHED -> sender.sendMessage(LEGACY_RED + "The configured world or chunk NPC limit has been reached.");
                case STORAGE_ERROR -> sender.sendMessage(LEGACY_RED + "The NPC identity could not be saved.");
                default -> sender.sendMessage(LEGACY_RED + "The NPC could not be created safely: " + result.status());
            }
            return;
        }

        if (args.length > 1 && "spawn".equalsIgnoreCase(args[1])) {
            if (args.length != 3) {
                sender.sendMessage(LEGACY_YELLOW + "Usage: /population spawn <npc-uuid>");
                return;
            }
            java.util.UUID npcId;
            try {
                npcId = java.util.UUID.fromString(args[2]);
            } catch (IllegalArgumentException invalid) {
                sender.sendMessage(LEGACY_RED + "That NPC identity UUID is invalid.");
                return;
            }
            var result = module.spawnRegisteredNpc(npcId);
            switch (result.status()) {
                case SPAWNED -> sender.sendMessage(LEGACY_GREEN + "Registered NPC spawned: " + npcId);
                case ALREADY_PRESENT -> sender.sendMessage(LEGACY_YELLOW + "That NPC is already active or present; no duplicate was created.");
                case RESPAWN_PENDING -> sender.sendMessage(LEGACY_YELLOW + "That NPC is already waiting for its scheduled respawn.");
                case MANUAL_REVIEW_REQUIRED -> sender.sendMessage(LEGACY_YELLOW + "That NPC has an unresolved spawn/respawn review. Do not create another entity.");
                case STORAGE_ERROR -> sender.sendMessage(LEGACY_RED + "The spawn intent could not be saved.");
                case FEATURE_DISABLED -> sender.sendMessage(LEGACY_RED + "NPC spawning is disabled in the population feature settings.");
                case INDEX_NOT_READY -> sender.sendMessage(LEGACY_YELLOW + "The loaded-world index is still preparing, or the home area is not loaded.");
                case UNKNOWN_IDENTITY -> sender.sendMessage(LEGACY_RED + "No registered NPC has that identity UUID.");
                case CAPACITY_REACHED -> sender.sendMessage(LEGACY_RED + "The configured world or chunk NPC limit has been reached.");
                case UNSAFE_LOCATION -> sender.sendMessage(LEGACY_RED + "No safe, already-loaded home location is available.");
                default -> sender.sendMessage(LEGACY_RED + "The NPC could not be spawned safely: " + result.status());
            }
            return;
        }

        if (args.length != 2 || !"status".equalsIgnoreCase(args[1])) {
            sender.sendMessage(LEGACY_YELLOW + "Usage: /population status");
            sender.sendMessage(LEGACY_YELLOW
                    + "/population create <friendly|neutral|hostile> <faction-id> <display name>");
            sender.sendMessage(LEGACY_YELLOW + "/population spawn <npc-uuid>");
            return;
        }
        try {
            var snapshot = module.diagnosticsSnapshot(org.bukkit.Bukkit.getCurrentTick());
            var flags = snapshot.featureFlags();
            sender.sendMessage(LEGACY_GOLD + "Living Population (read-only)");
            sender.sendMessage(LEGACY_GRAY + "Stored NPC identities: " + snapshot.npcIdentities());
            sender.sendMessage(LEGACY_GRAY + "Schedules / patrol groups / inventories: "
                    + snapshot.scheduledNpcs() + " / " + snapshot.patrolGroups() + " / " + snapshot.inventories());
            sender.sendMessage(LEGACY_GRAY + "Respawn pending / review required: "
                    + snapshot.respawnPending() + " / " + snapshot.recoveryReviewRequired());
            sender.sendMessage(LEGACY_GRAY + "Live indexed NPCs / queued chunks: "
                    + snapshot.indexedLoadedEntities() + " / " + snapshot.queuedChunks());
            sender.sendMessage(LEGACY_GRAY + "Natural-resource provenance provider: "
                    + (snapshot.gatheringProvenanceConfigured() ? "CONFIGURED" : "NOT CONFIGURED (gathering dormant)"));
            sender.sendMessage(LEGACY_GRAY + "Tick work remaining: " + snapshot.remainingTickOperations());
            sender.sendMessage(LEGACY_GRAY + "Feature gates: master=" + flags.enabled()
                    + ", spawn=" + flags.spawning() + ", roam=" + flags.roaming()
                    + ", combat=" + flags.combat() + ", respawn=" + flags.respawning()
                    + ", gather=" + flags.gathering() + ", interact=" + flags.interactions()
                    + ", companions=" + flags.companions());
            sender.sendMessage(LEGACY_YELLOW + "Stored identity counts are not a live loaded-entity count. No changes were made.");
        } catch (RuntimeException failure) {
            sender.sendMessage(LEGACY_RED + "Population diagnostics are unavailable: " + failure.getMessage());
        }
    }

    /** Player-led optional onboarding; no staff permission or forced screen is required. */
    private void handleOnboarding(CommandSender sender, String[] args) {
        if (!(sender instanceof Player player)) {
            sender.sendMessage(LEGACY_YELLOW + "Player onboarding is available in-game.");
            return;
        }
        try {
            var profileModule = plugin.getPlayerProfileModule();
            if (profileModule == null) {
                player.sendMessage(LEGACY_RED + "Player profiles are currently unavailable.");
                return;
            }
            var profiles = profileModule.profiles();
            var profile = profiles.getOrLoad(player.getUniqueId());
            var onboarding = profileModule.onboarding();

            if (args.length == 2 && ("review".equalsIgnoreCase(args[1])
                    || "resume".equalsIgnoreCase(args[1]))) {
                var before = onboarding.snapshot(profile);
                if (onboarding.resume(profile)) {
                    try {
                        profiles.save(player.getUniqueId());
                    } catch (IOException failure) {
                        onboarding.restore(profile, before);
                        throw failure;
                    }
                }
            }

            if (args.length == 2 && "help".equalsIgnoreCase(args[1])) {
                player.sendMessage(LEGACY_GOLD + "Platinum • Player Help");
                player.sendMessage(LEGACY_GRAY + "These shortcuts are guides only; unavailable features may be disabled on this server.");
                for (var topic : onboarding.helpTopics()) {
                    player.sendMessage(LEGACY_YELLOW + topic.title() + LEGACY_GRAY + " — " + topic.description());
                    player.sendMessage(LEGACY_DARK_GRAY + topic.command());
                }
                return;
            }

            if (args.length == 1 || (args.length == 2 && ("status".equalsIgnoreCase(args[1])
                    || "review".equalsIgnoreCase(args[1]) || "resume".equalsIgnoreCase(args[1])))) {
                player.sendMessage(LEGACY_GOLD + "Platinum • Optional Quick Start");
                if (onboarding.isSkipped(profile)) {
                    player.sendMessage(LEGACY_GRAY + "You chose to skip the optional guide. Use /platinum onboarding review to resume it.");
                    return;
                }
                for (var progress : onboarding.progress(profile)) {
                    String title = onboardingText(player, progress.step().titleKey());
                    String description = onboardingText(player, progress.step().descriptionKey());
                    player.sendMessage((progress.complete() ? LEGACY_GREEN + "✓ " : LEGACY_YELLOW + "○ ")
                            + title + LEGACY_GRAY + " — " + description);
                }
                if (onboarding.isComplete(profile)) {
                    player.sendMessage(LEGACY_GREEN + "Quick start complete.");
                } else {
                    player.sendMessage(LEGACY_GRAY + "Complete a step with /platinum onboarding complete <step-id>.");
                    player.sendMessage(LEGACY_GRAY + "You can skip the guide at any time with /platinum onboarding skip.");
                }
                return;
            }

            if ("skip".equalsIgnoreCase(args[1]) && args.length == 2) {
                var before = onboarding.snapshot(profile);
                boolean changed = onboarding.skip(profile, System.currentTimeMillis());
                try {
                    profiles.save(player.getUniqueId());
                } catch (IOException failure) {
                    onboarding.restore(profile, before);
                    throw failure;
                }
                player.sendMessage(changed
                        ? LEGACY_GREEN + "Optional onboarding skipped. Use /platinum onboarding review if you want to resume it."
                        : LEGACY_GRAY + "You have already skipped the optional guide.");
                return;
            }

            if ("complete".equalsIgnoreCase(args[1]) && args.length == 3) {
                var step = onboarding.findStep(args[2]).orElse(null);
                if (step == null) {
                    player.sendMessage(LEGACY_RED + "Unknown onboarding step. Use /platinum onboarding to see the step IDs.");
                    return;
                }
                var before = onboarding.snapshot(profile);
                boolean changed = onboarding.complete(profile, step.id(), System.currentTimeMillis());
                try {
                    profiles.save(player.getUniqueId());
                } catch (IOException failure) {
                    onboarding.restore(profile, before);
                    throw failure;
                }
                player.sendMessage(changed
                        ? LEGACY_GREEN + "Completed: "
                                + onboardingText(player, step.titleKey())
                        : LEGACY_GRAY + "That onboarding step is already complete.");
                return;
            }

            player.sendMessage(LEGACY_YELLOW + "Usage: /platinum onboarding [status|review|help|complete <step-id>|skip]");
        } catch (IOException | RuntimeException failure) {
            player.sendMessage(LEGACY_RED + "Your onboarding progress could not be saved safely. Please try again later.");
            plugin.getLogger().warning("[Onboarding] Could not update progress for "
                    + player.getUniqueId() + ": " + failure.getMessage());
        }
    }

    private String onboardingText(Player player, String key) {
        try {
            if (plugin.getUiModule() != null) return plugin.getUiModule().messages().text(player, key);
        } catch (RuntimeException unavailable) {
            // Keep the player command usable when optional UI services are disabled.
        }
        return key;
    }

    private void handleProfileTransfer(CommandSender sender, String[] args) {
        if (args.length == 2 && "export".equalsIgnoreCase(args[1])) {
            if (!(sender instanceof Player player)) {
                sender.sendMessage(LEGACY_YELLOW + "Use /platinum profile export in-game to export your own profile.");
                return;
            }
            try {
                java.nio.file.Path export = plugin.getPlayerProfileModule().profiles()
                        .exportProfile(player.getUniqueId());
                player.sendMessage(LEGACY_GREEN + "Your Platinum profile export was saved on this server:");
                player.sendMessage(LEGACY_GRAY + plugin.getDataFolder().toPath().relativize(export));
                player.sendMessage(LEGACY_DARK_GRAY
                        + "This export contains Platinum profile/progression data only; it does not include balances or permissions.");
            } catch (IOException | RuntimeException failure) {
                player.sendMessage(LEGACY_RED + "Your profile could not be exported safely. No export was confirmed.");
                plugin.getLogger().warning("[Profiles] Export failed for " + player.getUniqueId()
                        + ": " + failure.getMessage());
            }
            return;
        }

        if (args.length == 3 && "import".equalsIgnoreCase(args[1])) {
            if (!requireCapability(sender, "admin.progression.manage")) return;
            final java.util.UUID targetId;
            try {
                targetId = java.util.UUID.fromString(args[2]);
            } catch (IllegalArgumentException invalidId) {
                sender.sendMessage(LEGACY_RED + "A valid target player UUID is required.");
                return;
            }
            java.nio.file.Path export = plugin.getDataFolder().toPath()
                    .resolve("profile-exports").resolve(targetId + ".profile.yml");
            try {
                plugin.getPlayerProfileModule().profiles().importProfile(targetId, export);
                sender.sendMessage(LEGACY_GREEN + "Profile export imported for " + targetId
                        + ". The next normal profile load will use this snapshot.");
            } catch (IOException | RuntimeException failure) {
                sender.sendMessage(LEGACY_RED + "Profile import refused or failed safely: " + failure.getMessage());
                plugin.getLogger().warning("[Profiles] Import failed for " + targetId
                        + ": " + failure.getMessage());
            }
            return;
        }

        sender.sendMessage(LEGACY_YELLOW + "Usage: /platinum profile export | /platinum profile import <player-uuid>");
        sender.sendMessage(LEGACY_GRAY + "Export is self-service. Import is staff-only, same-UUID and requires the target profile to be unloaded.");
    }

    /** Console-first, read-only diagnostics. Player use requires developer diagnostics access. */
    private void handleDebug(CommandSender sender, String[] args) {
        if (sender instanceof Player && !requireCapability(sender, "developer.diagnostics")) return;
        if (args.length == 1 || "help".equalsIgnoreCase(args[1])) {
            sender.sendMessage(LEGACY_GOLD + "PlatinumBridge Debug (read-only)");
            sender.sendMessage(LEGACY_YELLOW + "/platinum debug                 - short overview");
            sender.sendMessage(LEGACY_YELLOW + "/platinum debug core             - core and command checks");
            sender.sendMessage(LEGACY_YELLOW + "/platinum debug modules [page]   - module states, 10 per page");
            sender.sendMessage(LEGACY_YELLOW + "/platinum debug integrations [page] - installed plugins, 10 per page");
            sender.sendMessage(LEGACY_YELLOW + "/platinum debug errors [page]    - recorded conditions, 10 per page");
            sender.sendMessage(LEGACY_YELLOW + "/platinum debug storage          - data-folder/report checks");
            sender.sendMessage(LEGACY_YELLOW + "/platinum debug all [page]       - full read-only summary, 10 lines per page");
            sender.sendMessage(LEGACY_YELLOW + "/platinum debug test <menu|commands>");
            sender.sendMessage(LEGACY_GRAY + "Console use is supported. These checks do not repair or change anything.");
            sender.sendMessage(LEGACY_GRAY + "Only detected/recorded issues can be listed; this is not a guarantee that every bug is found.");
            return;
        }

        String section = args[1].toLowerCase(java.util.Locale.ROOT);
        if ("test".equals(section)) {
            if (args.length != 3) {
                sender.sendMessage(LEGACY_YELLOW + "Usage: /platinum debug test <menu|commands>");
            } else if ("menu".equalsIgnoreCase(args[2])) {
                debugMenu(sender, true);
            } else if ("commands".equalsIgnoreCase(args[2])) {
                debugCommands(sender);
            } else {
                sender.sendMessage(LEGACY_YELLOW + "Unknown test. Use menu or commands.");
            }
            return;
        }

        int page = 1;
        if (args.length >= 3) {
            try {
                page = Integer.parseInt(args[2]);
                if (page < 1) throw new NumberFormatException();
            } catch (NumberFormatException invalid) {
                sender.sendMessage(LEGACY_RED + "Page must be a whole number starting at 1.");
                return;
            }
        }
        switch (section) {
            case "core", "health" -> debugPage(sender, "Core systems", debugCoreLines(), page, 10);
            case "menu" -> debugMenu(sender, false);
            case "commands" -> debugCommands(sender);
            case "modules" -> debugPage(sender, "Gameplay modules", debugModuleLines(), page, 10);
            case "integrations" -> debugPage(sender, "Installed plugin integrations", debugIntegrationLines(), page, 10);
            case "errors", "diagnostics" -> debugPage(sender, "Recorded diagnostics", debugErrorLines(), page, 10);
            case "storage" -> debugPage(sender, "Storage checks", debugStorageLines(), page, 10);
            case "all" -> debugPage(sender, "Full read-only diagnostics", debugAllLines(), page, 10);
            default -> debugPage(sender, "Debug overview", debugOverviewLines(), 1, 10);
        }
    }

    private void debugPage(CommandSender sender, String title, List<String> lines, int page, int pageSize) {
        int totalPages = Math.max(1, (lines.size() + pageSize - 1) / pageSize);
        if (page > totalPages) {
            sender.sendMessage(LEGACY_YELLOW + "Page " + page + " does not exist. Available pages: 1-" + totalPages + ".");
            return;
        }
        sender.sendMessage(LEGACY_GOLD + "=== " + title + " | Page " + page + "/" + totalPages + " ===");
        int from = (page - 1) * pageSize;
        int to = Math.min(lines.size(), from + pageSize);
        for (int index = from; index < to; index++) sender.sendMessage(lines.get(index));
        if (totalPages > 1) {
            sender.sendMessage(LEGACY_GRAY + "Next: /platinum debug "
                    + (title.equals("Gameplay modules") ? "modules"
                    : title.equals("Installed plugin integrations") ? "integrations"
                    : title.equals("Recorded diagnostics") ? "errors"
                    : title.equals("Storage checks") ? "storage" : "all")
                    + " " + Math.min(totalPages, page + 1)
                    + " | Previous: " + Math.max(1, page - 1));
        }
        sender.sendMessage(LEGACY_DARK_GRAY + "Read-only checks; no repairs, reloads or configuration changes performed.");
    }

    private List<String> debugOverviewLines() {
        List<String> lines = new ArrayList<>();
        lines.addAll(debugCoreLines());
        var registry = plugin.getModuleRegistry();
        if (registry == null) {
            lines.add(LEGACY_RED + "Modules: NOT AVAILABLE (registry missing)");
        } else {
            var modules = registry.snapshots();
            long failed = modules.stream().filter(m -> m.state() == com.platinum.core.module.ModuleState.FAILED).count();
            long blocked = modules.stream().filter(m -> m.state() == com.platinum.core.module.ModuleState.BLOCKED).count();
            long degraded = modules.stream().filter(m -> m.state() == com.platinum.core.module.ModuleState.DEGRADED).count();
            lines.add((failed + blocked + degraded == 0 ? LEGACY_GREEN : LEGACY_YELLOW)
                    + "Modules: " + modules.size() + " registered | " + failed + " failed | "
                    + blocked + " blocked | " + degraded + " degraded");
        }
        var diagnostics = plugin.getDiagnosticService();
        if (diagnostics == null) {
            lines.add(LEGACY_RED + "Diagnostics collector: NOT AVAILABLE");
        } else {
            lines.add((diagnostics.count(com.platinum.core.diagnostics.DiagnosticSeverity.ERROR)
                    + diagnostics.count(com.platinum.core.diagnostics.DiagnosticSeverity.CRITICAL) == 0
                    ? LEGACY_GREEN : LEGACY_RED)
                    + "Recorded conditions: " + diagnostics.entries().size()
                    + " | errors " + diagnostics.count(com.platinum.core.diagnostics.DiagnosticSeverity.ERROR)
                    + " | critical " + diagnostics.count(com.platinum.core.diagnostics.DiagnosticSeverity.CRITICAL)
                    + " | warnings " + diagnostics.count(com.platinum.core.diagnostics.DiagnosticSeverity.WARNING));
        }
        lines.add(LEGACY_GRAY + "Use /platinum debug all 1 for the complete paginated check list.");
        return lines;
    }

    private List<String> debugCoreLines() {
        List<String> lines = new ArrayList<>();
        boolean enabled = plugin.isEnabled();
        lines.add((enabled ? LEGACY_GREEN : LEGACY_RED) + "Plugin lifecycle: " + (enabled ? "ENABLED" : "DISABLED"));
        lines.add(LEGACY_GRAY + "Server: " + Bukkit.getName() + " | API: " + Bukkit.getBukkitVersion());
        lines.add(LEGACY_GRAY + "Java runtime: " + System.getProperty("java.version"));
        org.bukkit.command.PluginCommand root = plugin.getCommand("platinum");
        org.bukkit.command.PluginCommand menuCommand = plugin.getCommand("menu");
        lines.add((root != null && root.getExecutor() != null ? LEGACY_GREEN : LEGACY_RED)
                + "/platinum command: " + (root != null && root.getExecutor() != null ? "REGISTERED" : "MISSING"));
        lines.add((menuCommand != null && menuCommand.getExecutor() != null ? LEGACY_GREEN : LEGACY_RED)
                + "/menu command: " + (menuCommand != null && menuCommand.getExecutor() != null ? "REGISTERED" : "MISSING"));
        lines.add((plugin.getPlatinumMenu() != null ? LEGACY_GREEN : LEGACY_RED)
                + "Menu service: " + (plugin.getPlatinumMenu() != null ? "INITIALIZED" : "MISSING"));
        lines.add(LEGACY_GRAY + "Player GUI rendering: NOT TESTED by console diagnostics");
        return lines;
    }

    private List<String> debugModuleLines() {
        List<String> lines = new ArrayList<>();
        var registry = plugin.getModuleRegistry();
        if (registry == null) {
            lines.add(LEGACY_RED + "Module registry: NOT INITIALIZED");
            return lines;
        }
        for (var module : registry.snapshots()) {
            String colour = switch (module.state()) {
                case ENABLED -> LEGACY_GREEN;
                case DEGRADED, ENABLING, DISABLING, BLOCKED -> LEGACY_YELLOW;
                case FAILED -> LEGACY_RED;
                default -> LEGACY_GRAY;
            };
            lines.add(colour + module.id() + LEGACY_GRAY + " — " + module.state()
                    + (module.lastError().isBlank() ? "" : LEGACY_RED + " | " + module.lastError()));
        }
        if (lines.isEmpty()) lines.add(LEGACY_GRAY + "No modules are registered.");
        return lines;
    }

    private List<String> debugIntegrationLines() {
        List<String> lines = new ArrayList<>();
        org.bukkit.plugin.Plugin[] installed = Bukkit.getPluginManager().getPlugins();
        lines.add(LEGACY_GRAY + "Installed plugins: " + installed.length
                + " (presence/enabled state only; compatibility is not automatically proven)");
        for (org.bukkit.plugin.Plugin external : installed) {
            if (external == plugin) continue;
            lines.add((external.isEnabled() ? LEGACY_GREEN : LEGACY_YELLOW)
                    + external.getName() + " " + external.getPluginMeta().getVersion()
                    + (external.isEnabled() ? " | ENABLED" : " | DISABLED"));
        }
        if (installed.length <= 1) lines.add(LEGACY_GRAY + "No other plugins were found.");
        return lines;
    }

    private List<String> debugErrorLines() {
        List<String> lines = new ArrayList<>();
        var diagnostics = plugin.getDiagnosticService();
        if (diagnostics == null) {
            lines.add(LEGACY_RED + "Diagnostics collector: NOT INITIALIZED");
            return lines;
        }
        long info = diagnostics.count(com.platinum.core.diagnostics.DiagnosticSeverity.INFO);
        long warnings = diagnostics.count(com.platinum.core.diagnostics.DiagnosticSeverity.WARNING);
        long errors = diagnostics.count(com.platinum.core.diagnostics.DiagnosticSeverity.ERROR);
        long critical = diagnostics.count(com.platinum.core.diagnostics.DiagnosticSeverity.CRITICAL);
        lines.add(LEGACY_GRAY + "Recorded unique conditions: " + diagnostics.entries().size()
                + " | INFO " + info + " | WARNING " + warnings + " | ERROR " + errors + " | CRITICAL " + critical);
        lines.add(LEGACY_GRAY + "Collector limit: " + com.platinum.core.diagnostics.DiagnosticService.MAX_ENTRIES
                + " | dropped: " + diagnostics.droppedEntries());
        int totalEntries = diagnostics.entries().size();
        if (totalEntries == 0) {
            lines.add(LEGACY_GREEN + "No conditions have been recorded in this plugin run.");
        } else {
            for (int offset = 0; offset < totalEntries; offset += 100) {
                for (var entry : diagnostics.search("", null, offset, 100)) {
                    String colour = switch (entry.severity()) {
                        case INFO -> LEGACY_GRAY;
                        case WARNING -> LEGACY_YELLOW;
                        case ERROR, CRITICAL -> LEGACY_RED;
                    };
                    lines.add(colour + entry.id() + " [" + entry.severity() + "] "
                            + entry.system() + " / " + entry.phase() + " | x" + entry.occurrences()
                            + (entry.recovered() ? " | RECOVERED" : "")
                            + " | " + entry.message());
                }
            }
        }
        lines.add(LEGACY_GRAY + "This lists recorded conditions only; it cannot reveal every undetected bug.");
        return lines;
    }

    private List<String> debugStorageLines() {
        List<String> lines = new ArrayList<>();
        java.nio.file.Path folder = plugin.getDataFolder().toPath();
        boolean exists = java.nio.file.Files.isDirectory(folder);
        boolean writable = exists && java.nio.file.Files.isWritable(folder);
        lines.add((exists ? LEGACY_GREEN : LEGACY_RED) + "Plugin data folder exists: " + exists);
        lines.add((writable ? LEGACY_GREEN : LEGACY_RED) + "Plugin data folder reports writable: " + writable);
        java.nio.file.Path report = folder.resolve("diagnostics").resolve("latest-report.txt");
        lines.add((java.nio.file.Files.isRegularFile(report) ? LEGACY_GREEN : LEGACY_YELLOW)
                + "Latest diagnostic report: "
                + (java.nio.file.Files.isRegularFile(report) ? "PRESENT" : "NOT PRESENT"));
        lines.add(LEGACY_GRAY + "Deep read/write and save/reload probes: NOT RUN (no files are changed by this check).");
        return lines;
    }

    private List<String> debugAllLines() {
        List<String> lines = new ArrayList<>();
        lines.add(LEGACY_AQUA + "[1] CORE");
        lines.addAll(debugCoreLines());
        lines.add(LEGACY_AQUA + "[2] MODULES");
        lines.addAll(debugModuleLines());
        lines.add(LEGACY_AQUA + "[3] INTEGRATIONS");
        lines.addAll(debugIntegrationLines());
        lines.add(LEGACY_AQUA + "[4] RECORDED ERRORS");
        lines.addAll(debugErrorLines());
        lines.add(LEGACY_AQUA + "[5] STORAGE");
        lines.addAll(debugStorageLines());
        lines.add(LEGACY_YELLOW + "Live gameplay, permissions per player, GUI rendering and performance stress: NOT TESTED here.");
        return lines;
    }

    private void debugMenu(CommandSender sender, boolean test) {
        PlatinumMenu menu = plugin.getPlatinumMenu();
        boolean menuReady = menu != null;
        org.bukkit.command.PluginCommand root = plugin.getCommand("platinum");
        boolean commandReady = root != null && root.getExecutor() != null;
        sender.sendMessage(LEGACY_GOLD + (test ? "Menu practice test" : "Menu diagnostics"));
        sender.sendMessage((menuReady ? LEGACY_GREEN : LEGACY_RED) + "Menu service: "
                + (menuReady ? "INITIALIZED" : "MISSING"));
        sender.sendMessage((commandReady ? LEGACY_GREEN : LEGACY_RED) + "/platinum command binding: "
                + (commandReady ? "REGISTERED" : "MISSING"));
        sender.sendMessage(LEGACY_GRAY + "Main inventory target: 27 slots (valid indices 0-26)");
        sender.sendMessage(LEGACY_GRAY + "Marketplace button: slot 9 (valid)");
        if (menuReady && commandReady) {
            sender.sendMessage(LEGACY_GREEN + "Static menu prerequisites passed.");
            sender.sendMessage(LEGACY_YELLOW + "A console cannot open a player inventory; final GUI rendering still requires an in-game check.");
        } else {
            sender.sendMessage(LEGACY_RED + "Menu cannot be considered ready. Check startup logs for menu construction or command binding failures.");
        }
        sender.sendMessage(LEGACY_DARK_GRAY + "Read-only: no inventory opened and no player data changed.");
    }

    private void debugCommands(CommandSender sender) {
        sender.sendMessage(LEGACY_GOLD + "Platinum command registration");
        for (String name : List.of("platinum", "menu")) {
            org.bukkit.command.PluginCommand registered = plugin.getCommand(name);
            boolean ready = registered != null && registered.getExecutor() != null;
            sender.sendMessage((ready ? LEGACY_GREEN : LEGACY_RED) + "/" + name + ": "
                    + (registered == null ? "NOT DECLARED IN plugin.yml"
                    : registered.getExecutor() == null ? "NO EXECUTOR" : "REGISTERED"));
        }
        sender.sendMessage(LEGACY_GRAY + "This checks Bukkit command binding, not player permissions.");
    }

    private void handleModeration(CommandSender sender,String[] args){
        if(!(sender instanceof Player moderator)){sender.sendMessage(LEGACY_RED+"Moderation actions must be performed in-game by an authorised staff member.");return;}
        if(args.length<2||"help".equalsIgnoreCase(args[1])){
            sender.sendMessage(LEGACY_GOLD+"Platinum Moderator Tools");
            sender.sendMessage(LEGACY_YELLOW+"/platinum moderate warn <online-player> <reason>");
            sender.sendMessage(LEGACY_YELLOW+"/platinum moderate mute <online-player> <minutes> <reason>");
            sender.sendMessage(LEGACY_YELLOW+"/platinum moderate unmute <player-name>");
            sender.sendMessage(LEGACY_YELLOW+"/platinum moderate kick <online-player> <reason>");
            sender.sendMessage(LEGACY_YELLOW+"/platinum moderate tempban <online-player> <hours> <reason>");
            sender.sendMessage(LEGACY_YELLOW+"/platinum moderate unban <player-name>");
            sender.sendMessage(LEGACY_GRAY+"Each action requires its own moderator permission and a 10-300 character reason.");
            return;
        }
        if(!plugin.getConfig().getBoolean("core.community.enabled",true)
                ||!plugin.getConfig().getBoolean("core.community.moderation.enabled",true)
                ||plugin.getModuleRegistry().stateOf("community")!=com.platinum.core.module.ModuleState.ENABLED){
            moderator.sendMessage(LEGACY_RED+"Community moderation is unavailable.");return;
        }
        String action=args[1].toLowerCase(java.util.Locale.ROOT);
        var service=plugin.getCommunityModule().service();boolean success=false;
        switch(action){
            case "warn","kick" -> {
                String capability=action.equals("warn")?"moderator.players.warn":"moderator.players.kick";
                if(!requireModerationCapability(moderator,capability))return;
                if(args.length<4){moderator.sendMessage(LEGACY_YELLOW+"/platinum moderate "+action+" <online-player> <reason>");return;}
                Player target=Bukkit.getPlayerExact(args[2]);
                if(target==null){moderator.sendMessage(LEGACY_RED+"That player must be online.");return;}
                String reason=String.join(" ",java.util.Arrays.copyOfRange(args,3,args.length));
                success=action.equals("warn")?service.warn(moderator,target,reason):service.kick(moderator,target,reason);
            }
            case "mute" -> {
                if(!requireModerationCapability(moderator,"moderator.players.mute"))return;
                if(args.length<5){moderator.sendMessage(LEGACY_YELLOW+"/platinum moderate mute <online-player> <minutes> <reason>");return;}
                Player target=Bukkit.getPlayerExact(args[2]);if(target==null){moderator.sendMessage(LEGACY_RED+"That player must be online.");return;}
                long minutes;try{minutes=Long.parseLong(args[3]);}catch(NumberFormatException invalid){moderator.sendMessage(LEGACY_RED+"Enter a whole number of minutes (1-10080).");return;}
                String reason=String.join(" ",java.util.Arrays.copyOfRange(args,4,args.length));
                success=service.mute(moderator,target,minutes,reason);
            }
            case "unmute" -> {
                if(!requireModerationCapability(moderator,"moderator.players.mute"))return;
                if(args.length!=3){moderator.sendMessage(LEGACY_YELLOW+"/platinum moderate unmute <player-name>");return;}
                success=service.unmute(moderator,args[2]);
            }
            case "tempban" -> {
                if(!requireModerationCapability(moderator,"moderator.players.tempban"))return;
                if(args.length<5){moderator.sendMessage(LEGACY_YELLOW+"/platinum moderate tempban <online-player> <hours> <reason>");return;}
                long hours;try{hours=Long.parseLong(args[3]);}catch(NumberFormatException invalid){moderator.sendMessage(LEGACY_RED+"Enter a whole number of hours (1-720).");return;}
                String reason=String.join(" ",java.util.Arrays.copyOfRange(args,4,args.length));
                success=service.tempBan(moderator,args[2],hours,reason);
            }
            case "unban" -> {
                if(!requireModerationCapability(moderator,"moderator.players.tempban"))return;
                if(args.length!=3){moderator.sendMessage(LEGACY_YELLOW+"/platinum moderate unban <player-name>");return;}
                success=service.unban(moderator,args[2]);
            }
            default -> {moderator.sendMessage(LEGACY_RED+"Unknown moderation action. Use /platinum moderate help.");return;}
        }
        if(!success)moderator.sendMessage(LEGACY_RED+"Moderation action was not completed. Check permissions, target, reason length and duration.");
    }

    private void handleSurvival(CommandSender sender, String[] args) {
        if (args.length == 2 && "water".equalsIgnoreCase(args[1])) {
            if (!(sender instanceof Player player)) {
                sender.sendMessage(LEGACY_YELLOW + "Water assessment is only available in-game.");
                return;
            }
            var survival = plugin.getSurvivalModule();
            if (survival == null) {
                player.sendMessage(LEGACY_RED + "Survival services are unavailable.");
                return;
            }
            var water = survival.assessNearbyWater(player);
            if (!water.sourceFound()) {
                player.sendMessage(LEGACY_GRAY + "No natural source water found within six blocks in loaded chunks.");
            } else if (water.safe()) {
                player.sendMessage(LEGACY_GREEN + "Nearby water source is lower-risk (" + water.biome() + ").");
            } else {
                player.sendMessage(LEGACY_RED + "Nearby water may be contaminated (" + water.biome() + "). Filter or boil before drinking.");
            }
            return;
        }
        if (args.length == 2 && "shelter".equalsIgnoreCase(args[1])) {
            if (!(sender instanceof Player player)) {
                sender.sendMessage(LEGACY_YELLOW + "Shelter assessment is only available in-game.");
                return;
            }
            var survival = plugin.getSurvivalModule();
            if (survival == null) {
                player.sendMessage(LEGACY_RED + "Survival services are unavailable.");
                return;
            }
            var assessment = survival.assessShelter(player);
            player.sendMessage(LEGACY_GOLD + "SHELTER ASSESSMENT");
            player.sendMessage(LEGACY_WHITE + "Overall: " + Math.round(assessment.quality()) + "%");
            player.sendMessage(LEGACY_WHITE + "Roof: " + Math.round(assessment.roofCoverage() * 100) + "% • Walls: "
                    + Math.round(assessment.enclosureCoverage() * 100) + "%");
            player.sendMessage(LEGACY_WHITE + "Warmth: " + Math.round(assessment.warmth() * 100)
                    + "% • Water: " + (assessment.waterAvailable() ? LEGACY_GREEN + "Nearby" : LEGACY_GRAY + "Not found"));
            player.sendMessage(assessment.protectedFromRain() ? LEGACY_GREEN + "Roof protection confirmed."
                    : LEGACY_YELLOW + "Improve the roof for rain protection.");
            return;
        }
        if (args.length == 1 || "status".equalsIgnoreCase(args[1])) {
            if (!(sender instanceof Player player)) {
                sender.sendMessage(LEGACY_YELLOW + "Usage: /platinum survival give <player> <bandage|splint|antiseptic|antibiotics|kit|charcoal|station> [amount]");
                return;
            }
            try {
                PlayerProfile profile = plugin.getPlayerProfileModule().profiles().getOrLoad(player.getUniqueId());
                sender.sendMessage(LEGACY_AQUA + "PLATINUM SURVIVAL");
                sender.sendMessage(LEGACY_WHITE + "Thirst: " + LEGACY_AQUA
                        + Math.round(profile.statistic("survival.thirst")) + "%");
                sender.sendMessage(LEGACY_WHITE + "Stamina: " + LEGACY_YELLOW
                        + Math.round(profile.statistic("survival.stamina")) + "%");
                sender.sendMessage(LEGACY_WHITE + "Temperature: " + LEGACY_YELLOW
                        + String.format(java.util.Locale.ROOT, "%.1f", profile.statistic("survival.temperature")));
                sender.sendMessage(LEGACY_WHITE + "Bleeding: " + (profile.statistic("survival.bleeding") > 0 ? LEGACY_RED + "Yes" : LEGACY_GREEN + "No"));
                sender.sendMessage(LEGACY_WHITE + "Fractured leg: " + (profile.statistic("survival.fracture") > 0 ? LEGACY_RED + "Yes" : LEGACY_GREEN + "No"));
                sender.sendMessage(LEGACY_WHITE + "Fractured arm: " + (profile.statistic("survival.broken_arm") > 0 ? LEGACY_RED + "Yes" : LEGACY_GREEN + "No"));
                sender.sendMessage(LEGACY_WHITE + "Sprain: " + (profile.statistic("survival.sprain") > 0 ? LEGACY_RED + "Yes" : LEGACY_GREEN + "No"));
                sender.sendMessage(LEGACY_WHITE + "Concussion: " + (profile.statistic("survival.concussion") > 0 ? LEGACY_RED + "Yes" : LEGACY_GREEN + "No"));
                sender.sendMessage(LEGACY_WHITE + "Infection: " + (profile.statistic("survival.infection") > 0 ? LEGACY_RED + "Yes" : LEGACY_GREEN + "No"));
                sender.sendMessage(LEGACY_WHITE + "Food poisoning: " + (profile.statistic("survival.food_poisoning") > 0 ? LEGACY_RED + "Yes" : LEGACY_GREEN + "No"));
                sender.sendMessage(LEGACY_GOLD + "SURVIVAL HISTORY");
                sender.sendMessage(LEGACY_WHITE + "Time survived: " + formatSurvivalDuration(
                        profile.longStatistic(com.platinum.core.survival.SurvivalStatistics.TIME_SURVIVED)));
                sender.sendMessage(LEGACY_WHITE + "Dehydrated: " + formatSurvivalDuration(
                        profile.longStatistic(com.platinum.core.survival.SurvivalStatistics.DEHYDRATED_TIME)));
                sender.sendMessage(LEGACY_WHITE + "Temperature stress: " + formatSurvivalDuration(
                        profile.longStatistic(com.platinum.core.survival.SurvivalStatistics.TEMPERATURE_STRESS_TIME)));
                sender.sendMessage(LEGACY_WHITE + "Injured: " + formatSurvivalDuration(
                        profile.longStatistic(com.platinum.core.survival.SurvivalStatistics.INJURED_TIME)));
                sender.sendMessage(LEGACY_WHITE + "Medical treatments: " + profile.longStatistic(
                        com.platinum.core.survival.SurvivalStatistics.MEDICAL_TREATMENTS));
                sender.sendMessage(LEGACY_WHITE + "Food illness episodes: " + profile.longStatistic(
                        com.platinum.core.survival.SurvivalStatistics.FOOD_ILLNESSES));
                sender.sendMessage(LEGACY_WHITE + "Events survived: " + profile.longStatistic(
                        com.platinum.core.survival.SurvivalStatistics.EVENTS_SURVIVED));
                sender.sendMessage(LEGACY_WHITE + "Hydration restored: " + profile.longStatistic(
                        com.platinum.core.survival.SurvivalStatistics.HYDRATION_RESTORED) + " points");
            } catch (Exception failure) {
                sender.sendMessage(LEGACY_RED + "Could not load your survival profile.");
            }
            return;
        }
        if ("give".equalsIgnoreCase(args[1])) {
            if (!requireCapability(sender, "admin.survival.manage")) {
                return;
            }
            if (args.length < 4 || args.length > 5) {
                return;
            }
            Player target = Bukkit.getPlayerExact(args[2]);
            if (target == null) {
                sender.sendMessage(LEGACY_RED + "That player must be online.");
                return;
            }
            String itemId = switch (args[3].toLowerCase(java.util.Locale.ROOT)) {
                case "bandage" -> com.platinum.core.survival.MedicalItemFactory.BANDAGE;
                case "splint" -> com.platinum.core.survival.MedicalItemFactory.SPLINT;
                case "antiseptic" -> com.platinum.core.survival.MedicalItemFactory.ANTISEPTIC;
                case "antibiotics" -> com.platinum.core.survival.MedicalItemFactory.ANTIBIOTICS;
                case "kit" -> com.platinum.core.survival.MedicalItemFactory.MEDICAL_KIT;
                case "charcoal" -> com.platinum.core.survival.MedicalItemFactory.ACTIVATED_CHARCOAL;
                case "station" -> com.platinum.core.survival.MedicalItemFactory.MEDICAL_STATION;
                default -> null;
            };
            if (itemId == null) {
                sender.sendMessage(LEGACY_RED + "Unknown medical supply.");
                return;
            }
            int amount = 1;
            if (args.length == 5) {
                try {
                    amount = Integer.parseInt(args[4]);
                    if (amount < 1 || amount > 64) throw new NumberFormatException();
                } catch (NumberFormatException invalid) {
                    sender.sendMessage(LEGACY_RED + "Amount must be between 1 and 64.");
                    return;
                }
            }
            var survival = plugin.getSurvivalModule();
            if (survival == null || plugin.getModuleRegistry() == null
                    || plugin.getModuleRegistry().stateOf("survival")
                    != com.platinum.core.module.ModuleState.ENABLED) {
                sender.sendMessage(LEGACY_RED + "Survival services are unavailable; no medical supplies were issued.");
                return;
            }
            var item = survival.createMedicalItem(itemId);
            item.setAmount(amount);
            var leftovers = target.getInventory().addItem(item);
            leftovers.values().forEach(leftover -> target.getWorld().dropItemNaturally(target.getLocation(), leftover));
            sender.sendMessage(LEGACY_GREEN + "Issued " + amount + " " + args[3] + " to " + target.getName() + ".");
            target.sendMessage(LEGACY_GREEN + "You received " + amount + " " + args[3] + ".");
            try {
                var auditModule = plugin.getAuditModule();
                if (auditModule == null || !auditModule.audit().record(
                        sender.getName(), sender instanceof Player actor ? actor.getUniqueId() : null,
                        "admin.survival.supply_issue", target.getUniqueId().toString(), "SUCCESS",
                        "item=" + itemId + ", amount=" + amount)) {
                    plugin.getLogger().warning("[Survival] Medical supply issue completed without an accepted audit record for "
                            + target.getUniqueId() + ".");
                }
            } catch (RuntimeException auditFailure) {
                plugin.getLogger().warning("[Survival] Medical supply issue completed but audit recording failed for "
                        + target.getUniqueId() + ": " + auditFailure.getMessage());
            }
            return;
        }
        sender.sendMessage(LEGACY_YELLOW + "Usage: /platinum survival [status|water|shelter|give]");
    }


    private void handleEventDirector(CommandSender sender, String[] args) {
        if ((args.length == 2 && "nearby".equalsIgnoreCase(args[1]))
                || (args.length == 3 && "status".equalsIgnoreCase(args[1]))) {
            if (!(sender instanceof Player player)) {
                sender.sendMessage("Nearby event status is only available in-game.");
                return;
            }
            var survivalStatus = plugin.getSurvivalModule();
            if (survivalStatus == null) {
                player.sendMessage(LEGACY_RED + "Survival services are unavailable.");
                return;
            }
            var directorStatus = survivalStatus.eventDirector();
            if ("nearby".equalsIgnoreCase(args[1])) {
                var location = player.getLocation();
                int shown = 0;
                for (var event : directorStatus.snapshots()) {
                    var region = event.plan().region();
                    boolean inside = location.getWorld() != null
                            && location.getWorld().getUID().equals(region.worldId())
                            && location.getBlockX() >= region.minX() && location.getBlockX() <= region.maxX()
                            && location.getBlockY() >= region.minY() && location.getBlockY() <= region.maxY()
                            && location.getBlockZ() >= region.minZ() && location.getBlockZ() <= region.maxZ();
                    if (!inside || event.status() == com.platinum.core.survival.EventDirectorService.Status.SCHEDULED
                            || event.status() == com.platinum.core.survival.EventDirectorService.Status.CANCELLED) continue;
                    player.sendMessage(LEGACY_YELLOW + event.plan().kind().name() + LEGACY_WHITE
                            + " • " + event.status().name() + " • " + event.plan().id());
                    shown++;
                }
                if (shown == 0) player.sendMessage(LEGACY_GRAY + "No current or recently completed events in your region.");
                return;
            }
            java.util.UUID eventId;
            try {
                eventId = java.util.UUID.fromString(args[2]);
                var event = directorStatus.get(eventId);
                double contribution = directorStatus.contribution(eventId, player.getUniqueId());
                double minimum = plugin.getConfig().getDouble(
                        "core.survival.event-director.minimum-reward-contribution", 10.0D);
                player.sendMessage(LEGACY_GOLD + event.plan().kind().name() + LEGACY_WHITE
                        + " • " + event.status().name());
                player.sendMessage(LEGACY_WHITE + "Your contribution: " + contribution
                        + " / " + minimum + " required");
                if (directorStatus.rewardClaimed(eventId, player.getUniqueId())) {
                    player.sendMessage(LEGACY_GREEN + "Reward already claimed.");
                } else if (directorStatus.canClaimReward(eventId, player.getUniqueId(), minimum)) {
                    player.sendMessage(LEGACY_GREEN + "Reward ready: /platinum event claim " + eventId);
                } else {
                    player.sendMessage(LEGACY_GRAY + "Keep participating during the active phase to qualify.");
                }
            } catch (IllegalArgumentException invalid) {
                player.sendMessage(LEGACY_RED + "Unknown event ID. Use /platinum event nearby while inside an event region.");
            }
            return;
        }
        if (args.length == 3 && "claim".equalsIgnoreCase(args[1])) {
            if (!(sender instanceof Player player)) {
                sender.sendMessage("Event reward claims are only available in-game.");
                return;
            }
            java.util.UUID eventId;
            try {
                eventId = java.util.UUID.fromString(args[2]);
            } catch (IllegalArgumentException invalid) {
                player.sendMessage(LEGACY_RED + "Enter the full event ID shown by /platinum event list.");
                return;
            }
            var claimService = plugin.getSurvivalModule();
            if (claimService != null && claimService.claimEventReward(player, eventId)) {
                player.sendMessage(LEGACY_GREEN + "Event reward claimed and saved to your profile.");
            } else {
                player.sendMessage(LEGACY_RED + "You are not eligible for this event reward, or it was already claimed.");
            }
            return;
        }
        if (!requireCapability(sender, "admin.events.manage")) return;
        var survival = plugin.getSurvivalModule();
        if (survival == null || plugin.getModuleRegistry().stateOf("survival")
                != com.platinum.core.module.ModuleState.ENABLED) {
            sender.sendMessage(LEGACY_RED + "Survival services are unavailable.");
            return;
        }
        var director = survival.eventDirector();
        if (args.length == 1 || "help".equalsIgnoreCase(args[1])) {
            sender.sendMessage(LEGACY_GOLD + "World Event Director");
            sender.sendMessage(LEGACY_YELLOW + "/platinum event nearby (player)");
            sender.sendMessage(LEGACY_YELLOW + "/platinum event status <event-id> (player)");
            sender.sendMessage(LEGACY_YELLOW + "/platinum event list");
            sender.sendMessage(LEGACY_YELLOW + "/platinum event claim <event-id> (player)");
            sender.sendMessage(LEGACY_YELLOW + "/platinum event type <type> on|off");
            sender.sendMessage(LEGACY_YELLOW + "/platinum event preview <type> <world> <minX> <minY> <minZ> <maxX> <maxY> <maxZ> <delayMinutes> <intensity>");
            sender.sendMessage(LEGACY_YELLOW + "/platinum event schedule <type> <world> <minX> <minY> <minZ> <maxX> <maxY> <maxZ> <delayMinutes> <intensity>");
            sender.sendMessage(LEGACY_YELLOW + "/platinum event start|pause|resume|cancel <event-id>");
            sender.sendMessage(LEGACY_GRAY + "Events are disabled until core.survival.event-director.enabled is approved.");
            return;
        }
        String action = args[1].toLowerCase(java.util.Locale.ROOT);
        boolean directorEnabled = plugin.getConfig().getBoolean("core.survival.event-director.enabled", false);
        if ("list".equals(action) && args.length == 2) {
            var snapshots = director.snapshots();
            sender.sendMessage(LEGACY_GOLD + "World Events • " + snapshots.size());
            if (snapshots.isEmpty()) sender.sendMessage(LEGACY_GRAY + "No scheduled or recent events.");
            for (var snapshot : snapshots) {
                sender.sendMessage(LEGACY_YELLOW + snapshot.plan().id().toString() + LEGACY_WHITE + " • "
                        + snapshot.plan().kind().name() + " • " + snapshot.status().name()
                        + " • " + snapshot.participants() + " participants");
            }
            return;
        }
        if ("cancel".equals(action) || "pause".equals(action)) {
            // Cleanup controls remain available even if an administrator has disabled new event scheduling.
        } else if (!directorEnabled) {
            sender.sendMessage(LEGACY_RED + "The Event Director is disabled in configuration.");
            return;
        }
        if ("type".equals(action) && args.length == 4) {
            String typeKey = args[2].toLowerCase(java.util.Locale.ROOT).replace('_', '-');
            if (!java.util.Set.of("zombie-horde", "blizzard", "heatwave", "toxic-fog", "supply-drop").contains(typeKey)) {
                sender.sendMessage(LEGACY_RED + "Unknown or unsupported event type.");
                return;
            }
            if (!args[3].equalsIgnoreCase("on") && !args[3].equalsIgnoreCase("off")) {
                sender.sendMessage(LEGACY_YELLOW + "Usage: /platinum event type <type> on|off");
                return;
            }
            String path = "core.survival.event-types." + typeKey;
            boolean previous = plugin.getConfig().getBoolean(path, false);
            boolean next = args[3].equalsIgnoreCase("on");
            if (!next && director.snapshots().stream().anyMatch(snapshot ->
                    snapshot.plan().kind().name().toLowerCase(java.util.Locale.ROOT).replace('_', '-').equals(typeKey)
                            && snapshot.status() != com.platinum.core.survival.EventDirectorService.Status.COMPLETED
                            && snapshot.status() != com.platinum.core.survival.EventDirectorService.Status.CANCELLED)) {
                sender.sendMessage(LEGACY_RED + "Cancel or complete events of this type before disabling it.");
                return;
            }
            plugin.getConfig().set(path, next);
            try {
                plugin.saveConfig();
                sender.sendMessage(LEGACY_GREEN + typeKey + " " + (next ? "enabled" : "disabled") + ".");
            } catch (RuntimeException failure) {
                plugin.getConfig().set(path, previous);
                sender.sendMessage(LEGACY_RED + "Event type setting could not be saved; previous value restored.");
            }
            return;
        }
        if ("preview".equals(action) || "schedule".equals(action)) {
            if (args.length != 12) {
                sender.sendMessage(LEGACY_YELLOW + "Usage: /platinum event " + action
                        + " <type> <world> <minX> <minY> <minZ> <maxX> <maxY> <maxZ> <delayMinutes> <intensity>");
                return;
            }
            com.platinum.core.survival.EventDirectorService.Kind kind;
            try {
                kind = com.platinum.core.survival.EventDirectorService.Kind.valueOf(
                        args[2].toUpperCase(java.util.Locale.ROOT).replace('-', '_'));
            } catch (IllegalArgumentException invalid) {
                sender.sendMessage(LEGACY_RED + "Unknown event type.");
                return;
            }
            String typeKey = kind.name().toLowerCase(java.util.Locale.ROOT).replace('_', '-');
            if (kind != com.platinum.core.survival.EventDirectorService.Kind.ZOMBIE_HORDE
                    && kind != com.platinum.core.survival.EventDirectorService.Kind.BLIZZARD
                    && kind != com.platinum.core.survival.EventDirectorService.Kind.HEATWAVE
                    && kind != com.platinum.core.survival.EventDirectorService.Kind.TOXIC_FOG
                    && kind != com.platinum.core.survival.EventDirectorService.Kind.SUPPLY_DROP) {
                sender.sendMessage(LEGACY_RED + "That event type is planned but has no runtime adapter yet.");
                return;
            }
            if (!plugin.getConfig().getBoolean("core.survival.event-types." + typeKey, false)) {
                sender.sendMessage(LEGACY_RED + "That event type is disabled in configuration.");
                return;
            }
            org.bukkit.World world = Bukkit.getWorld(args[3]);
            if (world == null) {
                sender.sendMessage(LEGACY_RED + "The world must already be loaded; events never load chunks to preview.");
                return;
            }
            try {
                int minX = Integer.parseInt(args[4]);
                int minY = Integer.parseInt(args[5]);
                int minZ = Integer.parseInt(args[6]);
                int maxX = Integer.parseInt(args[7]);
                int maxY = Integer.parseInt(args[8]);
                int maxZ = Integer.parseInt(args[9]);
                long delayMinutes = Long.parseLong(args[10]);
                int intensity = Integer.parseInt(args[11]);
                if (args.length != 12 || delayMinutes < 0L || delayMinutes > 10_080L
                        || minY < world.getMinHeight() || maxY >= world.getMaxHeight()) {
                    throw new IllegalArgumentException("Bounds or delay outside limits.");
                }
                org.bukkit.WorldBorder border = world.getWorldBorder();
                if (!border.isInside(new org.bukkit.Location(world, minX, minY, minZ))
                        || !border.isInside(new org.bukkit.Location(world, maxX, maxY, maxZ))) {
                    throw new IllegalArgumentException("Event region must remain inside the world border.");
                }
                long now = System.currentTimeMillis();
                long scheduledAt = Math.addExact(now, Math.multiplyExact(delayMinutes, 60_000L));
                var plan = new com.platinum.core.survival.EventDirectorService.Plan(
                        java.util.UUID.randomUUID(), kind,
                        new com.platinum.core.survival.EventDirectorService.Region(
                                world.getUID(), minX, minY, minZ, maxX, maxY, maxZ),
                        intensity, scheduledAt, 60_000L, 300_000L, 60_000L);
                int maximumEvents = plugin.getConfig().getInt(
                        "core.survival.event-director.max-scheduled-events", 32);
                long maximumBlocks = plugin.getConfig().getLong(
                        "core.survival.event-director.maximum-region-blocks", 65_536L);
                if (director.nonTerminalCount() >= maximumEvents) {
                    throw new IllegalStateException("The configured scheduled-event limit has been reached.");
                }
                if (plan.region().volume() > maximumBlocks) {
                    throw new IllegalArgumentException("Region exceeds the configured event block limit.");
                }
                if ("preview".equals(action)) {
                    director.preview(plan);
                    sender.sendMessage(LEGACY_GREEN + "Preview valid: " + kind.name()
                            + " • " + world.getName() + " • intensity " + intensity
                            + " • " + delayMinutes + " minute delay • bounded non-destructive region.");
                } else {
                    director.schedule(plan);
                    survival.saveEventDirectorState();
                    sender.sendMessage(LEGACY_GREEN + "Event scheduled. ID: " + plan.id());
                }
            } catch (IllegalArgumentException | ArithmeticException invalid) {
                sender.sendMessage(LEGACY_RED + "Invalid region, delay or intensity. Region must be within safe bounds; delay 0–10080 minutes; intensity 1–5.");
            } catch (IllegalStateException unavailable) {
                sender.sendMessage(LEGACY_RED + "Event could not be scheduled: " + unavailable.getMessage());
            }
            return;
        }
        if (args.length != 3) {
            sender.sendMessage(LEGACY_YELLOW + "Usage: /platinum event start|pause|resume|cancel <event-id>");
            return;
        }
        java.util.UUID eventId;
        try {
            eventId = java.util.UUID.fromString(args[2]);
        } catch (IllegalArgumentException invalid) {
            sender.sendMessage(LEGACY_RED + "Enter the full event ID shown by /platinum event list.");
            return;
        }
        long now = System.currentTimeMillis();
        boolean changed;
        try {
            changed = switch (action) {
                case "start" -> director.startNow(eventId, now);
                case "pause" -> director.pause(eventId, now);
                case "resume" -> director.resume(eventId, now);
                case "cancel" -> director.cancel(eventId);
                default -> {
                    sender.sendMessage(LEGACY_RED + "Unknown Event Director action.");
                    yield false;
                }
            };
            if (changed) survival.saveEventDirectorState();
            sender.sendMessage(changed ? LEGACY_GREEN + "Event " + action + " completed."
                    : LEGACY_RED + "That event cannot perform this action in its current state.");
        } catch (IllegalArgumentException unknown) {
            sender.sendMessage(LEGACY_RED + "Event not found. Use /platinum event list.");
        }
    }

    private static String formatSurvivalDuration(long seconds) {
        long safe = Math.max(0L, seconds);
        long days = safe / 86_400L;
        long hours = (safe % 86_400L) / 3_600L;
        long minutes = (safe % 3_600L) / 60L;
        if (days > 0L) return days + "d " + hours + "h";
        if (hours > 0L) return hours + "h " + minutes + "m";
        return minutes + "m " + (safe % 60L) + "s";
    }

    private void handleDragonStewardship(CommandSender sender, String[] args) {
        if (!requireCapability(sender, "admin.panel")) return;
        if (args.length < 2 || !"status".equalsIgnoreCase(args[1]) || args.length > 3) {
            sender.sendMessage(LEGACY_YELLOW + "Usage: /platinum dragon status [world-uuid]");
            return;
        }
        if (plugin.getModuleRegistry().stateOf("quests") != com.platinum.core.module.ModuleState.ENABLED
                || !plugin.getModuleRegistry().isFeatureEnabled("endgame.dragon")) {
            sender.sendMessage(LEGACY_RED + "Dragon stewardship is disabled or unavailable.");
            return;
        }
        java.util.UUID worldId;
        try {
            if (args.length == 3) worldId = java.util.UUID.fromString(args[2]);
            else if (sender instanceof Player player) worldId = player.getWorld().getUID();
            else {
                sender.sendMessage(LEGACY_YELLOW + "Console usage: /platinum dragon status <world-uuid>");
                return;
            }
        } catch (IllegalArgumentException invalid) {
            sender.sendMessage(LEGACY_RED + "Invalid world UUID.");
            return;
        }
        try {
            var service = plugin.getQuestModule().dragonEndgameService();
            if (!service.available()) {
                sender.sendMessage(LEGACY_RED + "Dragon stewardship storage is unavailable.");
                return;
            }
            var snapshot = service.world(worldId);
            sender.sendMessage(LEGACY_GOLD + "Ender Dragon stewardship • " + worldId);
            if (snapshot == null) {
                sender.sendMessage(LEGACY_GRAY + "No committed dragon defeats are recorded for this world.");
                return;
            }
            sender.sendMessage(LEGACY_AQUA + "Recorded defeats: " + snapshot.totalDefeats());
            sender.sendMessage(LEGACY_WHITE + "First defeat: " + java.time.Instant.ofEpochMilli(snapshot.firstDefeatAt()));
            sender.sendMessage(LEGACY_WHITE + "First dragon entity: " + snapshot.firstEntityId());
            sender.sendMessage(LEGACY_WHITE + "First-defeat contributors: " + snapshot.firstContributors().size());
            sender.sendMessage(LEGACY_GRAY + "Read-only stewardship record; no items or rewards are changed.");
            if (plugin.getAuditModule() != null) plugin.getAuditModule().audit().record(
                    sender.getName(), sender instanceof Player actor ? actor.getUniqueId() : null,
                    "dragon.stewardship.view", worldId.toString(), "SUCCESS",
                    "defeats=" + snapshot.totalDefeats());
        } catch (RuntimeException unavailable) {
            sender.sendMessage(LEGACY_RED + "Dragon stewardship could not be read.");
            plugin.getLogger().warning("[Dragon] Stewardship inspection failed: " + unavailable.getMessage());
        }
    }

    private void handleWitherStewardship(CommandSender sender, String[] args) {
        if (!requireCapability(sender, "admin.panel")) return;
        if (args.length < 2 || !"status".equalsIgnoreCase(args[1]) || args.length > 3) {
            sender.sendMessage(LEGACY_YELLOW + "Usage: /platinum wither status [world-uuid]");
            return;
        }
        if (plugin.getModuleRegistry().stateOf("quests") != com.platinum.core.module.ModuleState.ENABLED
                || !plugin.getModuleRegistry().isFeatureEnabled("endgame.wither")) {
            sender.sendMessage(LEGACY_RED + "Wither stewardship is disabled or unavailable.");
            return;
        }
        java.util.UUID worldId;
        try {
            if (args.length == 3) worldId = java.util.UUID.fromString(args[2]);
            else if (sender instanceof Player player) worldId = player.getWorld().getUID();
            else {
                sender.sendMessage(LEGACY_YELLOW + "Console usage: /platinum wither status <world-uuid>");
                return;
            }
        } catch (IllegalArgumentException invalid) {
            sender.sendMessage(LEGACY_RED + "Invalid world UUID.");
            return;
        }
        try {
            var service = plugin.getQuestModule().witherEndgameService();
            if (!service.available()) {
                sender.sendMessage(LEGACY_RED + "Wither stewardship storage is unavailable.");
                return;
            }
            var snapshot = service.world(worldId);
            sender.sendMessage(LEGACY_GOLD + "Wither stewardship • " + worldId);
            if (snapshot == null) {
                sender.sendMessage(LEGACY_GRAY + "No committed Wither defeats are recorded for this world.");
                return;
            }
            sender.sendMessage(LEGACY_AQUA + "Recorded defeats: " + snapshot.totalDefeats());
            sender.sendMessage(LEGACY_WHITE + "First defeat: " + java.time.Instant.ofEpochMilli(snapshot.firstDefeatAt()));
            sender.sendMessage(LEGACY_WHITE + "First Wither entity: " + snapshot.firstEntityId());
            sender.sendMessage(LEGACY_WHITE + "First-defeat contributors: " + snapshot.firstContributors().size());
            sender.sendMessage(LEGACY_GRAY + "Read-only stewardship record; vanilla drops and Platinum rewards are unchanged.");
            if (plugin.getAuditModule() != null) plugin.getAuditModule().audit().record(
                    sender.getName(), sender instanceof Player actor ? actor.getUniqueId() : null,
                    "wither.stewardship.view", worldId.toString(), "SUCCESS",
                    "defeats=" + snapshot.totalDefeats());
        } catch (RuntimeException unavailable) {
            sender.sendMessage(LEGACY_RED + "Wither stewardship could not be read.");
            plugin.getLogger().warning("[Wither] Stewardship inspection failed: " + unavailable.getMessage());
        }
    }

    private void handleEconomyReconciliation(CommandSender sender, String[] args) {
        if (!requireCapability(sender, "admin.economy.reconcile")) return;
        if (args.length != 2 || !("reconcile".equalsIgnoreCase(args[1])
                || "analytics".equalsIgnoreCase(args[1]))) {
            sender.sendMessage(LEGACY_YELLOW + "Usage: /economy reconcile|analytics");
            return;
        }
        try {
            var summary = plugin.getEconomyModule().service().journalSummary();
            sender.sendMessage(LEGACY_GOLD + "Platinum Economy • Journal Analytics");
            sender.sendMessage(LEGACY_WHITE + "Journal transactions: " + summary.transactionCount());
            sender.sendMessage(LEGACY_GREEN + "Deposits: " + summary.depositCount()
                    + " • Total: " + summary.depositTotal().toPlainString());
            sender.sendMessage(LEGACY_YELLOW + "Withdrawals: " + summary.withdrawalCount()
                    + " • Total: " + summary.withdrawalTotal().toPlainString());
            sender.sendMessage(LEGACY_AQUA + "Transfers: " + summary.transferCount()
                    + " • Volume: " + summary.transferVolume().toPlainString());
            sender.sendMessage(LEGACY_LIGHT_PURPLE + "Marketplace fees destroyed: "
                    + summary.transferFeeBurned().toPlainString());
            sender.sendMessage(LEGACY_GRAY + "Net creation/destruction (journalled deposits minus withdrawals): "
                    + summary.depositTotal().subtract(summary.withdrawalTotal())
                            .subtract(summary.transferFeeBurned()).toPlainString());
            sender.sendMessage(LEGACY_GRAY + "Read-only totals; player-to-player transfers do not create currency.");
            if (plugin.getAuditModule() != null) {
                boolean recorded = plugin.getAuditModule().audit().record(sender.getName(),
                        sender instanceof Player actor ? actor.getUniqueId() : null,
                        "economy.reconciliation.view", "native-journal", "SUCCESS",
                        "transactions=" + summary.transactionCount() + ", transfers=" + summary.transferCount());
                if (!recorded) plugin.getLogger().warning("Audit queue rejected economy reconciliation view.");
            }
        } catch (RuntimeException unavailable) {
            sender.sendMessage(LEGACY_RED + "Economy analytics are unavailable. Check diagnostics.");
            plugin.getLogger().warning("[Economy] Reconciliation report failed: " + unavailable.getMessage());
        }
    }

    private void handlePay(CommandSender sender, String[] args) {
        if (!(sender instanceof Player player)) {
            sender.sendMessage("Player-to-player payments are only available in-game.");
            return;
        }
        if (args.length != 3) {
            player.sendMessage(LEGACY_YELLOW + "Usage: /platinum pay <online-player> <amount>");
            return;
        }
        if (plugin.getModuleRegistry().stateOf("economy")
                != com.platinum.core.module.ModuleState.ENABLED) {
            player.sendMessage(LEGACY_RED + "The Platinum economy is unavailable.");
            return;
        }
        Player recipient = Bukkit.getPlayerExact(args[1]);
        if (recipient == null || recipient.equals(player)) {
            player.sendMessage(LEGACY_RED + "Choose another player who is currently online.");
            return;
        }
        java.math.BigDecimal amount;
        try {
            amount = new java.math.BigDecimal(args[2]).setScale(2, java.math.RoundingMode.UNNECESSARY);
            if (amount.signum() <= 0 || amount.compareTo(new java.math.BigDecimal("1000000000000.00")) > 0) {
                throw new NumberFormatException();
            }
        } catch (NumberFormatException | ArithmeticException invalid) {
            player.sendMessage(LEGACY_RED + "Enter a positive amount with no more than two decimal places.");
            return;
        }
        var result = plugin.getEconomyModule().service().transfer(player.getUniqueId(),
                recipient.getUniqueId(), amount, java.math.BigDecimal.ZERO, null,
                "player-pay:" + java.util.UUID.randomUUID(), "Player payment");
        if (!result.successful()) {
            player.sendMessage(LEGACY_RED + "Payment failed: " + result.message());
            return;
        }
        player.sendMessage(LEGACY_GREEN + "Sent " + amount.toPlainString() + " to " + recipient.getName() + ".");
        recipient.sendMessage(LEGACY_GREEN + "Received " + amount.toPlainString() + " from " + player.getName() + ".");
    }

    private void handleGuildBank(CommandSender sender, String[] args) {
        if (!(sender instanceof Player player)) {
            sender.sendMessage("Guild bank actions are only available in-game.");
            return;
        }
        if (args.length < 2 || "help".equalsIgnoreCase(args[1])) {
            player.sendMessage(LEGACY_GOLD + "Guild Bank");
            player.sendMessage(LEGACY_YELLOW + "/platinum guildbank balance");
            player.sendMessage(LEGACY_YELLOW + "/platinum guildbank deposit <amount> | withdraw <amount>");
            player.sendMessage(LEGACY_YELLOW + "/platinum guildbank confirm <request-id> | cancel <request-id>");
            player.sendMessage(LEGACY_YELLOW + "/platinum guildbank status | new");
            return;
        }
        if (plugin.getModuleRegistry().stateOf("marketplace")
                != com.platinum.core.module.ModuleState.ENABLED
                || plugin.getModuleRegistry().stateOf("community")
                != com.platinum.core.module.ModuleState.ENABLED
                || plugin.getModuleRegistry().stateOf("economy")
                != com.platinum.core.module.ModuleState.ENABLED) {
            player.sendMessage(LEGACY_RED + "Guild bank services are currently unavailable.");
            return;
        }
        var bank = plugin.getMarketplaceModule().guildBank();
        if (!bank.journalAvailable()) {
            player.sendMessage(LEGACY_RED + "Guild Bank request storage is unavailable; transfers are disabled.");
            return;
        }
        var community = plugin.getCommunityModule().service();
        var guild = community.guildInfo(player.getUniqueId());
        if (guild == null) {
            player.sendMessage(LEGACY_RED + "You must belong to a guild.");
            return;
        }
        if ("balance".equalsIgnoreCase(args[1]) && args.length == 2) {
            java.math.BigDecimal balance = bank.balance(player.getUniqueId());
            player.sendMessage(balance == null ? LEGACY_RED + "Guild bank balance is unavailable."
                    : LEGACY_GOLD + "Guild bank balance: " + balance.toPlainString());
            return;
        }
        if ("status".equalsIgnoreCase(args[1]) && args.length == 2) {
            var request = bank.reconcileCurrentRequest(player.getUniqueId(), guild.id());
            if (request == null) {
                player.sendMessage(LEGACY_YELLOW + "No saved Guild Bank request.");
            } else {
                player.sendMessage(LEGACY_GOLD + "Guild Bank request " + request.requestId());
                player.sendMessage(LEGACY_WHITE + request.action() + " " + request.amount().toPlainString()
                        + " • " + request.status());
                player.sendMessage(LEGACY_YELLOW + "Use /platinum guildbank confirm " + request.requestId()
                        + " to continue the same request.");
            }
            return;
        }
        if ("new".equalsIgnoreCase(args[1]) && args.length == 2) {
            if (bank.clearTerminalRequest(player.getUniqueId(), guild.id())) {
                player.sendMessage(LEGACY_GREEN + "Previous Guild Bank receipt cleared. Prepare a new transfer.");
            } else {
                player.sendMessage(LEGACY_RED + "There is no completed/failed receipt to clear. Resolve the current request first.");
            }
            return;
        }
        if ("cancel".equalsIgnoreCase(args[1]) && args.length == 3) {
            try {
                var requestId = com.platinum.core.transaction.TransactionId.parse(args[2]);
                if (bank.cancelRequest(player.getUniqueId(), guild.id(), requestId)) {
                    player.sendMessage(LEGACY_YELLOW + "Guild Bank request cancelled; no transfer was attempted.");
                } else {
                    player.sendMessage(LEGACY_RED + "That request cannot be cancelled. Check its current status.");
                }
            } catch (IllegalArgumentException invalid) {
                player.sendMessage(LEGACY_RED + "Invalid Guild Bank request ID.");
            }
            return;
        }
        if ("confirm".equalsIgnoreCase(args[1]) && args.length == 3) {
            try {
                var requestId = com.platinum.core.transaction.TransactionId.parse(args[2]);
                var result = bank.executeRequest(player.getUniqueId(), requestId);
                if (result.successful()) {
                    player.sendMessage(LEGACY_GREEN + result.message());
                } else if (result.status() == com.platinum.core.economy.EconomyTransferResult.Status.DUPLICATE_TRANSACTION) {
                    player.sendMessage(LEGACY_GREEN + "This exact request was already processed; no second transfer was made.");
                } else {
                    player.sendMessage(LEGACY_RED + "Guild Bank transfer: " + result.message());
                }
            } catch (IllegalArgumentException invalid) {
                player.sendMessage(LEGACY_RED + "Invalid Guild Bank request ID.");
            }
            return;
        }
        if (args.length != 3 || !("deposit".equalsIgnoreCase(args[1]) || "withdraw".equalsIgnoreCase(args[1]))) {
            player.sendMessage(LEGACY_YELLOW + "Usage: /platinum guildbank deposit|withdraw <amount>");
            return;
        }
        java.math.BigDecimal amount;
        try {
            amount = new java.math.BigDecimal(args[2]).setScale(2, java.math.RoundingMode.UNNECESSARY);
            if (amount.signum() <= 0 || amount.compareTo(new java.math.BigDecimal("1000000000000.00")) > 0) {
                throw new NumberFormatException();
            }
        } catch (NumberFormatException | ArithmeticException invalid) {
            player.sendMessage(LEGACY_RED + "Enter a positive amount with no more than two decimal places.");
            return;
        }
        var existing = bank.currentRequest(player.getUniqueId(), guild.id());
        if (existing != null) {
            player.sendMessage(LEGACY_YELLOW + "A Guild Bank request already exists: " + existing.requestId()
                    + " • " + existing.status() + ". Use status/confirm/cancel/new as appropriate.");
            return;
        }
        var request = bank.prepareRequest(player.getUniqueId(), guild.id(),
                args[1].toLowerCase(java.util.Locale.ROOT), amount);
        if (request == null) {
            player.sendMessage(LEGACY_RED + "Guild Bank request could not be prepared safely.");
            return;
        }
        player.sendMessage(LEGACY_GREEN + "Transfer prepared: " + request.action() + " "
                + request.amount().toPlainString() + " Platinum.");
        player.sendMessage(LEGACY_YELLOW + "Confirm with /platinum guildbank confirm " + request.requestId());
    }

    private void handleMarket(CommandSender sender, String[] args) {
        if (args.length >= 2 && "analytics".equalsIgnoreCase(args[1])) {
            if (args.length != 2) {
                sender.sendMessage(LEGACY_YELLOW + "Usage: /platinum market analytics");
                return;
            }
            if (!requireCapability(sender, "admin.marketplace.manage")) return;
            try {
                var summary = plugin.getMarketplaceModule().service().analyticsSummary();
                sender.sendMessage(LEGACY_GOLD + "Marketplace • Sales and Pricing");
                sender.sendMessage(LEGACY_WHITE + "Active listings: " + summary.activeListings()
                        + " • Pending offers: " + summary.pendingOffers());
                sender.sendMessage(LEGACY_YELLOW + "Completed sales: " + summary.completedSales()
                        + " • Gross volume: " + summary.grossSales().toPlainString());
                sender.sendMessage(LEGACY_GREEN + "Fees removed from circulation: " + summary.fees().toPlainString());
                sender.sendMessage(LEGACY_AQUA + "Ask prices min / average / max: "
                        + summary.minimumAsk().toPlainString() + " / "
                        + summary.averageAsk().toPlainString() + " / " + summary.maximumAsk().toPlainString());
                sender.sendMessage(LEGACY_GRAY + "Pending mailbox parcels: " + summary.pendingParcels());
                if (plugin.getAuditModule() != null) plugin.getAuditModule().audit().record(
                        sender.getName(), sender instanceof Player actor ? actor.getUniqueId() : null,
                        "marketplace.analytics.view", "marketplace", "SUCCESS",
                        "sales=" + summary.completedSales() + ", gross=" + summary.grossSales());
            } catch (RuntimeException failure) {
                sender.sendMessage(LEGACY_RED + "Marketplace analytics are unavailable.");
                plugin.getLogger().warning("[Marketplace] Analytics failed: " + failure.getMessage());
            }
            return;
        }
        if (args.length >= 2 && "reconcile".equalsIgnoreCase(args[1])) {
            if (args.length != 2) {
                sender.sendMessage(LEGACY_YELLOW + "Usage: /platinum market reconcile");
                return;
            }
            if (!requireCapability(sender, "admin.marketplace.manage")) return;
            try {
                var result = plugin.getMarketplaceModule().service().reconcilePending();
                sender.sendMessage(LEGACY_GOLD + "Marketplace reconciliation");
                sender.sendMessage(LEGACY_WHITE + "Pending before: " + result.pendingBefore()
                        + " • still pending: " + result.pendingAfter());
                sender.sendMessage(LEGACY_GREEN + "Completed: " + result.completed()
                        + " • returned to active: " + result.restored());
                var auditModule = plugin.getAuditModule();
                com.platinum.core.audit.PostCommitAudit.record(
                        () -> auditModule != null && auditModule.audit().record(
                                sender.getName(), sender instanceof Player actor ? actor.getUniqueId() : null,
                                "marketplace.reconcile", "marketplace", "SUCCESS",
                                "pending_before=" + result.pendingBefore()
                                        + ", pending_after=" + result.pendingAfter()
                                        + ", completed=" + result.completed()
                                        + ", restored=" + result.restored()),
                        failure -> plugin.getLogger().severe("[Marketplace] " + failure
                                + " after reconciliation completed."));
            } catch (RuntimeException failure) {
                sender.sendMessage(LEGACY_RED + "Marketplace reconciliation failed. Check diagnostics.");
                plugin.getLogger().warning("[Marketplace] Staff reconciliation failed: " + failure.getMessage());
            }
            return;
        }
        if (!(sender instanceof Player player)) {
            sender.sendMessage("The player marketplace is only available in-game.");
            return;
        }
        if (plugin.getModuleRegistry().stateOf("marketplace")
                != com.platinum.core.module.ModuleState.ENABLED) {
            player.sendMessage(LEGACY_RED + "The marketplace service is currently unavailable.");
            return;
        }
        if (!plugin.getConfig().getBoolean("core.marketplace.enabled", true)) {
            player.sendMessage(LEGACY_RED + "The player marketplace is disabled on this server.");
            return;
        }
        var market = plugin.getMarketplaceModule().service();
        if (args.length == 1 || "help".equalsIgnoreCase(args[1])) {
            player.sendMessage(LEGACY_GOLD + "Player Marketplace");
            player.sendMessage(LEGACY_YELLOW + "/platinum market list <price> [category] [hours] - list held item");
            player.sendMessage(LEGACY_YELLOW + "/platinum market search [item/category]");
            player.sendMessage(LEGACY_YELLOW + "/platinum market buy <listing-id> | offer <listing-id> <amount>");
            player.sendMessage(LEGACY_YELLOW + "/platinum market my | offers | accept|decline <listing-id> <offer-id>");
            player.sendMessage(LEGACY_YELLOW + "/platinum market cancel <listing-id> | mailbox | receipts");
            player.sendMessage(LEGACY_YELLOW + "Staff: /platinum market analytics|reconcile");
            return;
        }
        switch (args[1].toLowerCase(java.util.Locale.ROOT)) {
            case "list" -> {
                if (args.length < 3 || args.length > 5) {
                    player.sendMessage(LEGACY_YELLOW + "Usage: /platinum market list <price> [category] [hours]");
                    return;
                }
                try {
                    java.math.BigDecimal price = new java.math.BigDecimal(args[2]);
                    String category = args.length >= 4 ? args[3] : "misc";
                    long hours = args.length == 5 ? Long.parseLong(args[4]) : 72L;
                    var result = market.createListing(player, player.getInventory().getHeldItemSlot(),
                            price, category, hours);
                    player.sendMessage(result.successful() ? LEGACY_GREEN + result.message()
                            : LEGACY_RED + result.message());
                    if (result.listingId() != null) player.sendMessage(LEGACY_GRAY + "Listing ID: " + result.listingId());
                } catch (NumberFormatException invalid) {
                    player.sendMessage(LEGACY_RED + "Price and duration must be valid numbers.");
                }
            }
            case "search" -> {
                String query = args.length >= 3 ? args[2] : "";
                player.sendMessage(LEGACY_GOLD + "Marketplace listings:");
                var results = market.search(query, "", 15);
                if (results.isEmpty()) player.sendMessage(LEGACY_GRAY + "No matching active listings.");
                for (var listing : results) player.sendMessage(LEGACY_YELLOW + listing.id()
                        + LEGACY_GRAY + " • " + listing.item().getAmount() + "x " + listing.item().getType()
                        + " • " + listing.price().toPlainString() + " • seller " + listing.sellerName()
                        + " • " + listing.pendingOffers() + " offer(s)");
            }
            case "buy" -> {
                if (args.length != 3) { player.sendMessage(LEGACY_YELLOW + "Usage: /platinum market buy <listing-id>"); return; }
                var result = market.buyNow(player, args[2]);
                player.sendMessage(result.successful() ? LEGACY_GREEN + result.message() : LEGACY_RED + result.message());
            }
            case "offer" -> {
                if (args.length != 4) { player.sendMessage(LEGACY_YELLOW + "Usage: /platinum market offer <listing-id> <amount>"); return; }
                try {
                    boolean sent = market.offer(player, args[2], new java.math.BigDecimal(args[3]));
                    player.sendMessage(sent ? LEGACY_GREEN + "Offer sent." : LEGACY_RED + "Offer could not be sent.");
                } catch (NumberFormatException invalid) {
                    player.sendMessage(LEGACY_RED + "Enter a valid offer amount.");
                }
            }
            case "my" -> {
                var listings = market.myListings(player);
                player.sendMessage(LEGACY_GOLD + "Your active listings: " + listings.size());
                for (var listing : listings) player.sendMessage(LEGACY_YELLOW + listing.id()
                        + LEGACY_GRAY + " • " + listing.item().getType() + " • " + listing.price().toPlainString());
            }
            case "offers" -> {
                var offers = market.offersFor(player);
                player.sendMessage(LEGACY_GOLD + "Pending offers: " + offers.size());
                for (var offer : offers) player.sendMessage(LEGACY_YELLOW + offer.listingId() + " / " + offer.id()
                        + LEGACY_GRAY + " • " + offer.amount().toPlainString() + " • buyer " + offer.buyer());
            }
            case "accept", "decline" -> {
                if (args.length != 4) { player.sendMessage(LEGACY_YELLOW + "Usage: /platinum market accept|decline <listing-id> <offer-id>"); return; }
                if ("accept".equalsIgnoreCase(args[1])) {
                    var result = market.acceptOffer(player, args[2], args[3]);
                    player.sendMessage(result.successful() ? LEGACY_GREEN + result.message() : LEGACY_RED + result.message());
                } else {
                    player.sendMessage(market.declineOffer(player, args[2], args[3])
                            ? LEGACY_GREEN + "Offer declined." : LEGACY_RED + "Offer could not be declined.");
                }
            }
            case "cancel" -> {
                if (args.length != 3) { player.sendMessage(LEGACY_YELLOW + "Usage: /platinum market cancel <listing-id>"); return; }
                player.sendMessage(market.cancelListing(player, args[2])
                        ? LEGACY_GREEN + "Listing cancelled; item returned to your mailbox."
                        : LEGACY_RED + "Listing could not be cancelled.");
            }
            case "mailbox" -> {
                int pending = market.pendingDeliveries(player);
                market.deliverMailbox(player);
                player.sendMessage(LEGACY_GREEN + "Mailbox checked. " + pending + " pending parcel(s); free inventory space if any remain.");
            }
            case "receipts" -> {
                var receipts = market.receipts(player, 15);
                player.sendMessage(LEGACY_GOLD + "Recent marketplace receipts: " + receipts.size());
                for (var receipt : receipts) player.sendMessage(LEGACY_YELLOW + receipt.id()
                        + LEGACY_GRAY + " • gross " + receipt.gross() + " • fee " + receipt.fee()
                        + " • net " + receipt.net());
            }
            default -> player.sendMessage(LEGACY_YELLOW + "Unknown market action. Use /platinum market help.");
        }
    }

    private void handleTradeCommand(CommandSender sender, String[] args) {
        if (!(sender instanceof Player player)) {
            sender.sendMessage("Player trading is only available in-game.");
            return;
        }
        if (args.length == 1 || "help".equalsIgnoreCase(args[1])) {
            player.sendMessage(LEGACY_GOLD + "Platinum Player Trading");
            player.sendMessage(LEGACY_YELLOW + "/platinum trade <player> - Send a request");
            player.sendMessage(LEGACY_YELLOW + "/platinum trade accept|deny|cancel");
            return;
        }
        if (plugin.getModuleRegistry().stateOf("trade") != com.platinum.core.module.ModuleState.ENABLED) {
            player.sendMessage(LEGACY_RED + "Player trading is currently disabled.");
            return;
        }
        var trades = plugin.getTradeModule().service();
        switch (args[1].toLowerCase(java.util.Locale.ROOT)) {
            case "accept" -> player.sendMessage(trades.accept(player) ? LEGACY_GREEN + "Trade request accepted." : LEGACY_RED + "No valid trade request was found.");
            case "deny" -> player.sendMessage(trades.deny(player) ? LEGACY_GRAY + "Trade request declined." : LEGACY_RED + "No trade request was found.");
            case "cancel" -> player.sendMessage(trades.cancel(player) ? LEGACY_YELLOW + "Trade cancelled." : LEGACY_RED + "You have no pending request or active trade.");
            default -> {
                if (args.length != 2) { player.sendMessage(LEGACY_YELLOW + "Usage: /platinum trade <player>"); return; }
                Player target = Bukkit.getPlayerExact(args[1]);
                if (target == null) { player.sendMessage(LEGACY_RED + "That player must be online."); return; }
                if (!trades.request(player, target)) player.sendMessage(LEGACY_RED + "A trade could not be started. Check that neither player is already trading.");
            }
        }
    }

    /**
     * Owner-gated entry point for setup preview, individual approvals,
     * read-only review and the protected transaction executor.
     */
    private void handleSetupCatalogue(CommandSender sender, String[] args) {
        String category = args.length >= 3 ? args[2] : "all";
        int page = 1;
        if (args.length > 4) {
            sender.sendMessage(LEGACY_YELLOW + "Usage: /platinum setup catalogue [all|player|moderator|admin|owner|roles|world|diagnostics] [page]");
            return;
        }
        if (args.length == 4) {
            try {
                page = Integer.parseInt(args[3]);
                if (page < 1) throw new NumberFormatException("page must be positive");
            } catch (NumberFormatException invalid) {
                sender.sendMessage(LEGACY_RED + "Catalogue page must be a positive whole number.");
                return;
            }
        }
        if (!ServerSetupControlCatalogue.isKnownCategory(category)) {
            sender.sendMessage(LEGACY_YELLOW + "Categories: all, player, moderator, admin, owner, roles, world, diagnostics.");
            return;
        }

        var capabilities = plugin.getCapabilityService();
        var modules = plugin.getModuleRegistry();
        if (capabilities == null && modules == null) {
            sender.sendMessage(LEGACY_RED + "The read-only control catalogue is temporarily unavailable.");
            return;
        }
        var entries = ServerSetupControlCatalogue.build(
                capabilities == null ? Map.of() : capabilities.capabilities(),
                modules == null ? List.of() : modules.snapshots(),
                modules == null ? Map.of() : modules.featureSnapshots());
        List<ServerSetupControlCatalogue.Entry> filtered =
                ServerSetupControlCatalogue.inCategory(entries, category);
        int pageSize = 10;
        int pages = Math.max(1, (filtered.size() + pageSize - 1) / pageSize);
        if (page > pages) {
            sender.sendMessage(LEGACY_YELLOW + "That page does not exist. Available pages: 1-" + pages + ".");
            return;
        }

        sender.sendMessage(LEGACY_GOLD + "PlatinumBridge • Read-only Control Catalogue");
        sender.sendMessage(LEGACY_GRAY + "Category: " + category.toLowerCase(java.util.Locale.ROOT)
                + " | Page " + page + "/" + pages + " | " + filtered.size() + " entries");
        sender.sendMessage(LEGACY_DARK_GRAY + "View only: no permissions, settings or actions are granted here.");
        int start = (page - 1) * pageSize;
        int end = Math.min(filtered.size(), start + pageSize);
        for (int i = start; i < end; i++) {
            ServerSetupControlCatalogue.Entry entry = filtered.get(i);
            sender.sendMessage(LEGACY_WHITE + entry.id() + LEGACY_GRAY + " | "
                    + entry.status() + " | " + entry.controllingRole() + " | Risk: " + entry.risk());
            sender.sendMessage(LEGACY_DARK_GRAY + entry.description()
                    + " | Safe preview: " + (entry.safePreviewSupported() ? "available" : "not available here"));
        }
        if (pages > 1) {
            sender.sendMessage(LEGACY_AQUA + "Next page: /platinum setup catalogue "
                    + category.toLowerCase(java.util.Locale.ROOT) + " " + Math.min(pages, page + 1));
        }
        sender.sendMessage(LEGACY_DARK_GRAY + "Secrets, permission-node values, private player records and diagnostic error details are not displayed.");
    }

    private void handleSetupCommand(CommandSender sender, String[] args) {
        if (args.length >= 2 && "catalogue".equalsIgnoreCase(args[1])) {
            handleSetupCatalogue(sender, args);
            return;
        }
        if (args.length >= 2 && "wizard".equalsIgnoreCase(args[1])) {
            handleSetupWizard(sender, args);
            return;
        }
        if ("apply".equalsIgnoreCase(args.length > 1 ? args[1] : "") && args.length == 5) {
            if (!(sender instanceof Player player)) {
                sender.sendMessage(LEGACY_RED + "Setup apply is available only to the configured owner in-game.");
                return;
            }
            String configuredOwnerId = plugin.getConfig().getString("core.setup.owner-uuid", "");
            if (ServerSetupOwnerIdentity.fromPlayer(player, configuredOwnerId).isEmpty()) {
                sender.sendMessage(LEGACY_RED + "Access refused: this account is not the configured setup owner.");
                return;
            }
            if (!ServerSetupProfile.isRecognizedInput(args[2])) {
                sender.sendMessage(LEGACY_RED + "Unknown setup profile.");
                return;
            }
            try {
                ServerSetupSnapshot snapshot = ServerSetupSnapshotReader.capture(plugin.getConfig());
                Map<String, ServerSetupPlanBuilder.Proposal> proposals = new java.util.LinkedHashMap<>();
                proposals.put("core.spawn-village.mode",
                        new ServerSetupPlanBuilder.Proposal(args[3], "Explicit owner-reviewed setup proposal."));
                proposals.put("core.spawn-village.respawn-mode",
                        new ServerSetupPlanBuilder.Proposal(args[4], "Explicit owner-reviewed setup proposal."));
                ServerSetupPlan plan = ServerSetupPlanBuilder.build(
                        ServerSetupProfile.fromInput(args[2]), snapshot, proposals);
                ServerSetupTransactionExecutor.Result result =
                        new ServerSetupTransactionExecutor(plugin).apply(player, plan);
                sender.sendMessage(LEGACY_GOLD + "PlatinumBridge • Setup Transaction");
                sender.sendMessage(LEGACY_GRAY + "Transaction: "
                        + (result.transactionId() == null ? "not started" : result.transactionId()));
                switch (result.status()) {
                    case APPLIED -> sender.sendMessage(LEGACY_GREEN
                            + "APPLIED — saved configuration and active runtime state were both verified.");
                    case ROLLED_BACK -> sender.sendMessage(LEGACY_YELLOW
                            + "ROLLED BACK — the original configuration and runtime state were restored and verified.");
                    case FAILED_BEFORE_WRITE -> sender.sendMessage(LEGACY_RED
                            + "NOT APPLIED — no successful transaction was confirmed. " + result.detail());
                    case RECOVERY_FAILED -> sender.sendMessage(LEGACY_DARK_RED
                            + "CRITICAL RECOVERY FAILURE — stop further setup changes and inspect the transaction backup/journal. "
                            + result.detail());
                    case APPLIED_AUDIT_PENDING, ROLLED_BACK_AUDIT_PENDING,
                            FAILED_AUDIT_PENDING, RECOVERY_FAILED_AUDIT_PENDING ->
                            sender.sendMessage(LEGACY_RED
                                    + "AUDIT RECONCILIATION REQUIRED — transaction result is not fully closed. "
                                    + result.detail());
                }
                if (result.manualRecoveryRequired() && !result.auditPending()) {
                    sender.sendMessage(LEGACY_RED
                            + "Manual recovery/review is required before another setup apply.");
                }
            } catch (IllegalArgumentException | IllegalStateException failure) {
                sender.sendMessage(LEGACY_RED + "Setup apply refused safely: " + failure.getMessage());
                plugin.getLogger().warning("[Setup] Apply refused: " + failure.getMessage());
            }
            return;
        }

        if (args.length == 2 && "reconcile".equalsIgnoreCase(args[1])) {
            if (!(sender instanceof Player player)) {
                sender.sendMessage(LEGACY_RED + "Audit reconciliation is available only to the configured owner in-game.");
                return;
            }
            var owner = ServerSetupOwnerIdentity.fromPlayer(player,
                    plugin.getConfig().getString("core.setup.owner-uuid", ""));
            if (owner.isEmpty()) {
                sender.sendMessage(LEGACY_RED + "Only the configured setup owner can reconcile the transaction audit.");
                return;
            }
            try {
                var backupDirectory = plugin.getDataFolder().toPath().resolve("setup-backups");
                var result = ServerSetupTransactionReconciler.reconcile(
                        new ServerSetupTransactionJournal(
                                plugin.getDataFolder().toPath().resolve("setup-transaction.journal")),
                        new com.platinum.core.setup.ServerSetupAuditStore(
                                plugin.getDataFolder().toPath().resolve("setup-audit.bin")),
                        new com.platinum.core.setup.ServerSetupConfigBackupStore(backupDirectory),
                        backupDirectory, "config.yml", owner.orElseThrow().ownerId(),
                        System.currentTimeMillis());
                switch (result.status()) {
                    case RECONCILED -> sender.sendMessage(LEGACY_GREEN
                            + "AUDIT RECONCILED — " + result.detail());
                    case ALREADY_RECONCILED -> sender.sendMessage(LEGACY_GREEN
                            + "AUDIT ALREADY RECONCILED — " + result.detail());
                    case REFUSED -> sender.sendMessage(LEGACY_YELLOW
                            + "AUDIT RECONCILIATION REFUSED — " + result.detail());
                    case FAILED -> sender.sendMessage(LEGACY_RED
                            + "AUDIT RECONCILIATION FAILED — " + result.detail());
                }
                if (result.manualRecoveryRequired()) {
                    sender.sendMessage(LEGACY_RED
                            + "The transaction may still require manual recovery review; audit reconciliation does not restore configuration.");
                }
            } catch (RuntimeException failure) {
                sender.sendMessage(LEGACY_RED + "Audit reconciliation stopped safely: " + failure.getMessage());
            }
            return;
        }

        if (args.length == 2 && "journal".equalsIgnoreCase(args[1])) {
            if (!(sender instanceof Player player)
                    || ServerSetupOwnerIdentity.fromPlayer(player,
                    plugin.getConfig().getString("core.setup.owner-uuid", "")).isEmpty()) {
                sender.sendMessage(LEGACY_RED + "Only the configured setup owner can inspect the transaction journal.");
                return;
            }
            try {
                var journal = new ServerSetupTransactionJournal(
                        plugin.getDataFolder().toPath().resolve("setup-transaction.journal"));
                var record = journal.read();
                sender.sendMessage(LEGACY_GOLD + "PlatinumBridge • Setup Transaction Journal");
                if (record == null) {
                    sender.sendMessage(LEGACY_GREEN + "No previous setup transaction is recorded.");
                    return;
                }
                String liveDigest = null;
                try {
                    var capture = ServerSetupConfigCapture.capture(
                            plugin.getDataFolder().toPath().resolve("config.yml"),
                            ServerSetupYamlCodec::parseSnapshot,
                            ServerSetupSnapshot::snapshotFingerprint);
                    liveDigest = capture.sourceSha256();
                } catch (IOException | RuntimeException unavailable) {
                    sender.sendMessage(LEGACY_RED + "Live configuration could not be classified safely.");
                }
                var assessment = ServerSetupTransactionJournal.assess(record, liveDigest);
                if (ServerSetupTransactionJournal.backupRequired(record.phase())
                        || !record.backupFileName().isBlank()) {
                    try {
                        if (record.backupFileName().isBlank() || record.backupSha256().isBlank()) {
                            throw new IOException("Journal is missing required backup evidence");
                        }
                        var backupStore = new com.platinum.core.setup.ServerSetupConfigBackupStore(
                                plugin.getDataFolder().toPath().resolve("setup-backups"));
                        var backup = backupStore.readVerified(
                                plugin.getDataFolder().toPath().resolve("setup-backups").resolve(record.backupFileName()));
                        if (!backup.sourceFileName().equals("config.yml")
                                || !backup.sha256().equals(record.backupSha256())
                                || !backup.sha256().equals(record.originalSha256())) {
                            throw new IOException("Journal backup evidence does not match the original config");
                        }
                    } catch (IOException | RuntimeException backupFailure) {
                        assessment = ServerSetupTransactionJournal.RecoveryAssessment.MANUAL_REVIEW;
                    }
                }
                sender.sendMessage(LEGACY_GRAY + "Transaction: " + record.transactionId());
                sender.sendMessage(LEGACY_GRAY + "Phase: " + record.phase()
                        + " | Assessment: " + assessment);
                sender.sendMessage(LEGACY_GRAY + "Backup: "
                        + (record.backupFileName().isBlank() ? "not created" : record.backupFileName()));
                sender.sendMessage(LEGACY_GRAY + "Detail: " + record.detail());
                if (assessment != ServerSetupTransactionJournal.RecoveryAssessment.TERMINAL) {
                    sender.sendMessage(LEGACY_RED + "MANUAL REVIEW REQUIRED — no automatic restore or journal deletion was attempted.");
                } else {
                    sender.sendMessage(LEGACY_GREEN + "Terminal state and audit reconciliation marker are present.");
                }
            } catch (IOException | IllegalArgumentException failure) {
                sender.sendMessage(LEGACY_RED + "Transaction journal could not be read safely: " + failure.getMessage());
            }
            return;
        }

        if (args.length == 2 && "approvals".equalsIgnoreCase(args[1])) {
            if (!(sender instanceof Player player)) {
                sender.sendMessage(LEGACY_RED + "Saved approvals can only be reviewed by the configured owner in-game.");
                return;
            }
            String configuredOwnerId = plugin.getConfig().getString("core.setup.owner-uuid", "");
            var owner = ServerSetupOwnerIdentity.fromPlayer(player, configuredOwnerId);
            if (owner.isEmpty()) {
                sender.sendMessage(LEGACY_RED + "Access refused: this account is not the configured setup owner.");
                return;
            }
            try {
                var approvals = new ServerSetupApprovalWorkflow(
                        plugin.getDataFolder().toPath().resolve("setup-approvals.bin")).load().approvals();
                long now = System.currentTimeMillis();
                sender.sendMessage(LEGACY_GOLD + "PlatinumBridge • Saved Setup Approvals");
                sender.sendMessage(LEGACY_GRAY + "Stored records: " + approvals.size()
                        + " | Each approval is tied to one exact plan and configuration snapshot.");
                if (approvals.isEmpty()) {
                    sender.sendMessage(LEGACY_YELLOW + "No saved individual approvals were found.");
                }
                int shown = Math.min(approvals.size(), 20);
                for (int index = 0; index < shown; index++) {
                    var approval = approvals.get(index);
                    long approvedAt = approval.approvedAtEpochMillis();
                    String age;
                    if (approvedAt > now) {
                        age = LEGACY_RED + "FUTURE-DATED (invalid)";
                    } else if (now - approvedAt > ServerSetupPlanReadiness.APPROVAL_VALIDITY_MILLIS) {
                        age = LEGACY_YELLOW + "EXPIRED";
                    } else {
                        age = LEGACY_GREEN + "within 15-minute window";
                    }
                    sender.sendMessage(LEGACY_WHITE + approval.settingPath() + LEGACY_GRAY
                            + " | " + age + LEGACY_DARK_GRAY + " | "
                            + java.time.Instant.ofEpochMilli(approvedAt));
                    sender.sendMessage(LEGACY_DARK_GRAY + "  Plan "
                            + approval.planFingerprint().substring(0, 12)
                            + "… | Snapshot " + approval.snapshotFingerprint().substring(0, 12) + "…");
                }
                if (approvals.size() > shown) {
                    sender.sendMessage(LEGACY_GRAY + "Showing first " + shown + " of " + approvals.size()
                            + " records. The store remains unchanged.");
                }
                sender.sendMessage(LEGACY_DARK_GRAY + "READ-ONLY — listing does not approve, renew, prune or apply anything.");
            } catch (java.io.IOException | IllegalArgumentException failure) {
                sender.sendMessage(LEGACY_RED + "Saved approvals could not be read safely. No records were changed.");
                plugin.getLogger().warning("[Setup] Approval review failed: " + failure.getMessage());
            }
            return;
        }

        if ("review".equalsIgnoreCase(args.length > 1 ? args[1] : "") && args.length == 5) {
            if (!(sender instanceof Player player)) {
                sender.sendMessage(LEGACY_RED + "Setup readiness review must be performed by the configured owner in-game.");
                return;
            }
            String configuredOwnerId = plugin.getConfig().getString("core.setup.owner-uuid", "");
            var owner = ServerSetupOwnerIdentity.fromPlayer(player, configuredOwnerId);
            if (owner.isEmpty()) {
                sender.sendMessage(LEGACY_RED + "Access refused: this account is not the configured setup owner.");
                return;
            }
            if (!ServerSetupProfile.isRecognizedInput(args[2])) {
                sender.sendMessage(LEGACY_RED + "Unknown setup profile.");
                return;
            }
            try {
                ServerSetupSnapshot snapshot = ServerSetupSnapshotReader.capture(plugin.getConfig());
                Map<String, ServerSetupPlanBuilder.Proposal> proposals = new java.util.LinkedHashMap<>();
                proposals.put("core.spawn-village.mode",
                        new ServerSetupPlanBuilder.Proposal(args[3], "Explicit owner-reviewed setup proposal."));
                proposals.put("core.spawn-village.respawn-mode",
                        new ServerSetupPlanBuilder.Proposal(args[4], "Explicit owner-reviewed setup proposal."));
                ServerSetupPlan plan = ServerSetupPlanBuilder.build(
                        ServerSetupProfile.fromInput(args[2]), snapshot, proposals);
                var workflow = new ServerSetupApprovalWorkflow(
                        plugin.getDataFolder().toPath().resolve("setup-approvals.bin"));
                var approvals = workflow.load();
                var readiness = ServerSetupPlanReadiness.check(
                        plan, snapshot, approvals, owner.orElseThrow().ownerId());
                long matching = approvals.matchingApprovalCount(
                        plan, snapshot, owner.orElseThrow().ownerId());

                sender.sendMessage(LEGACY_GOLD + "PlatinumBridge • Setup Readiness Review");
                sender.sendMessage(LEGACY_GRAY + "Profile: " + plan.profile().displayName()
                        + " | Effective changes: "
                        + plan.changes().stream().filter(com.platinum.core.setup.ServerSetupChange::isEffectiveChange).count());
                sender.sendMessage(LEGACY_GRAY + "Matching owner approvals: " + matching
                        + " | Preview: " + plan.previewFingerprint().substring(0, 16) + "…");
                if (readiness.isReady()) {
                    sender.sendMessage(LEGACY_GREEN + "READINESS CHECK PASSED — the current preview satisfies the existing preflight rules.");
                } else {
                    sender.sendMessage(LEGACY_RED + "NOT READY — " + readiness.blockers().size() + " blocker(s):");
                    readiness.blockers().forEach(blocker -> sender.sendMessage(LEGACY_YELLOW + " • " + blocker));
                }
                sender.sendMessage(LEGACY_DARK_GRAY
                        + "READ-ONLY — this review does not apply, save, reload or modify configuration.");
                sender.sendMessage(LEGACY_DARK_GRAY
                        + "A passed review is not an apply command or a guarantee of safe live-world spawn placement.");
            } catch (java.io.IOException | IllegalArgumentException | IllegalStateException failure) {
                sender.sendMessage(LEGACY_RED + "Setup readiness review failed safely: " + failure.getMessage());
                plugin.getLogger().warning("[Setup] Readiness review failed: " + failure.getMessage());
            }
            return;
        }

        if (args.length == 2 && "owner".equalsIgnoreCase(args[1])) {
            if (!(sender instanceof Player player)) {
                sender.sendMessage(LEGACY_RED + "Owner identity checks must be performed by the owner in-game.");
                return;
            }
            String configuredOwnerId = plugin.getConfig().getString("core.setup.owner-uuid", "");
            if (configuredOwnerId == null || configuredOwnerId.isBlank()) {
                sender.sendMessage(LEGACY_YELLOW + "Setup owner is not configured.");
                sender.sendMessage(LEGACY_GRAY + "Set core.setup.owner-uuid in config.yml to the owner's Minecraft UUID, then restart.");
                return;
            }
            if (ServerSetupOwnerIdentity.fromPlayer(player, configuredOwnerId).isPresent()) {
                sender.sendMessage(LEGACY_GREEN + "Setup owner identity verified for this account.");
                sender.sendMessage(LEGACY_DARK_GRAY + "This verifies the configured owner identity. Review and approval commands are available; configuration changes are not applied by these commands.");
            } else {
                sender.sendMessage(LEGACY_RED + "This account is not the configured setup owner.");
            }
            return;
        }

        if ("approve".equalsIgnoreCase(args.length > 1 ? args[1] : "")
                && args.length == 6) {
            if (!(sender instanceof Player player)) {
                sender.sendMessage(LEGACY_RED + "Only the configured in-game owner can approve a setup setting.");
                return;
            }
            String configuredOwnerId = plugin.getConfig().getString("core.setup.owner-uuid", "");
            var owner = ServerSetupOwnerIdentity.fromPlayer(player, configuredOwnerId);
            if (owner.isEmpty()) {
                sender.sendMessage(LEGACY_RED + "Approval refused: this account is not the configured setup owner.");
                return;
            }
            if (!ServerSetupProfile.isRecognizedInput(args[2])) {
                sender.sendMessage(LEGACY_RED + "Unknown setup profile.");
                return;
            }
            try {
                ServerSetupSnapshot snapshot = ServerSetupSnapshotReader.capture(plugin.getConfig());
                Map<String, ServerSetupPlanBuilder.Proposal> proposals = new java.util.LinkedHashMap<>();
                proposals.put("core.spawn-village.mode",
                        new ServerSetupPlanBuilder.Proposal(args[3], "Explicit owner-reviewed setup proposal."));
                proposals.put("core.spawn-village.respawn-mode",
                        new ServerSetupPlanBuilder.Proposal(args[4], "Explicit owner-reviewed setup proposal."));
                ServerSetupPlan plan = ServerSetupPlanBuilder.build(
                        ServerSetupProfile.fromInput(args[2]), snapshot, proposals);
                ServerSetupApprovalWorkflow workflow = new ServerSetupApprovalWorkflow(
                        plugin.getDataFolder().toPath().resolve("setup-approvals.bin"));
                var approval = workflow.approveOne(owner.orElseThrow(), plan, snapshot,
                        args[5], System.currentTimeMillis());
                sender.sendMessage(LEGACY_GREEN + "Saved one individual approval for " + approval.settingPath() + ".");
                sender.sendMessage(LEGACY_GRAY + "Approval is bound to this exact preview and configuration snapshot, and expires after 15 minutes.");
                sender.sendMessage(LEGACY_DARK_GRAY + "No configuration was changed. Repeat separately for each effective setting.");
            } catch (IllegalArgumentException | IllegalStateException failure) {
                sender.sendMessage(LEGACY_RED + "Setup approval refused: " + failure.getMessage());
            } catch (java.io.IOException failure) {
                sender.sendMessage(LEGACY_RED + "Setup approval could not be saved safely. No approval was confirmed.");
                plugin.getLogger().warning("[Setup] Approval persistence failed: " + failure.getMessage());
            }
            return;
        }

        if (!"approve".equalsIgnoreCase(args.length > 1 ? args[1] : "")
                && !requireCapability(sender, "admin.config")) return;

        if (args.length < 3 || args.length > 5 || !"preview".equalsIgnoreCase(args[1])) {
            sender.sendMessage(LEGACY_YELLOW
                    + "Usage: /platinum setup <owner|preview <profile> [spawn-mode] [respawn-mode]|approvals|journal|reconcile|review <profile> <spawn-mode> <respawn-mode>|approve <profile> <spawn-mode> <respawn-mode> <setting-path>|apply <profile> <spawn-mode> <respawn-mode>>");
            sender.sendMessage(LEGACY_GRAY
                    + "Profiles: survival, rpg, town-community, mini-games, hardcore, prison, skyblock/oneblock, creative, custom.");
            sender.sendMessage(LEGACY_GRAY
                    + "Optional modes: WORLD_SPAWN|CUSTOM|VILLAGE_HUB and WORLD_DEFAULT|SERVER_SPAWN.");
            sender.sendMessage(LEGACY_GRAY + "/platinum setup owner - check configured owner identity.");
            sender.sendMessage(LEGACY_GRAY + "/platinum setup approvals - list saved owner approvals (read-only).");
            sender.sendMessage(LEGACY_GRAY + "/platinum setup journal - inspect the durable transaction journal (read-only).");
            sender.sendMessage(LEGACY_GRAY + "/platinum setup reconcile - reconcile a terminal audit record; does not restore or change config.yml.");
            sender.sendMessage(LEGACY_GRAY + "/platinum setup review <profile> <spawn-mode> <respawn-mode> - check current approval readiness (read-only).");
            sender.sendMessage(LEGACY_GRAY + "/platinum setup approve <profile> <spawn-mode> <respawn-mode> <setting-path> - approve one setting.");
            sender.sendMessage(LEGACY_GRAY + "/platinum setup apply <profile> <spawn-mode> <respawn-mode> - apply only after every individual owner approval is valid.");
            sender.sendMessage(LEGACY_DARK_GRAY
                    + "Preview and review are read-only. Apply requires a valid, separate owner approval for every effective setting change.");
            return;
        }

        if (!ServerSetupProfile.isRecognizedInput(args[2])) {
            sender.sendMessage(LEGACY_RED + "Unknown setup profile. Choose survival, rpg, town-community, mini-games, hardcore, prison, skyblock/oneblock, creative or custom.");
            return;
        }

        try {
            ServerSetupProfile profile = ServerSetupProfile.fromInput(args[2]);
            ServerSetupSnapshot snapshot = ServerSetupSnapshotReader.capture(plugin.getConfig());
            Map<String, ServerSetupPlanBuilder.Proposal> proposals = new java.util.LinkedHashMap<>();
            if (args.length >= 4) {
                proposals.put("core.spawn-village.mode",
                        new ServerSetupPlanBuilder.Proposal(args[3],
                                "Explicit owner-reviewed setup proposal."));
            }
            if (args.length >= 5) {
                proposals.put("core.spawn-village.respawn-mode",
                        new ServerSetupPlanBuilder.Proposal(args[4],
                                "Explicit owner-reviewed setup proposal."));
            }

            ServerSetupPlan plan = ServerSetupPlanBuilder.build(profile, snapshot, proposals);
            ServerSetupSpawnValidator.ValidationResult validation =
                    ServerSetupSpawnValidator.validate(plan, snapshot);

            sender.sendMessage(LEGACY_GOLD + "PlatinumBridge • Setup Preview");
            sender.sendMessage(LEGACY_WHITE + "Profile: " + profile.displayName());
            sender.sendMessage(LEGACY_GRAY + "Snapshot: " + snapshot.snapshotFingerprint());
            sender.sendMessage(LEGACY_GRAY + "Preview: " + plan.previewFingerprint());

            if (plan.changes().isEmpty()) {
                sender.sendMessage(LEGACY_YELLOW + "No changes proposed.");
                sender.sendMessage(LEGACY_WHITE + "Current spawn mode: "
                        + snapshot.valueOf("core.spawn-village.mode"));
                sender.sendMessage(LEGACY_WHITE + "Current respawn mode: "
                        + snapshot.valueOf("core.spawn-village.respawn-mode"));
            } else {
                sender.sendMessage(LEGACY_YELLOW + "Proposed setting differences:");
                for (var change : plan.changes()) {
                    sender.sendMessage(LEGACY_WHITE + change.settingPath());
                    sender.sendMessage(LEGACY_GRAY + "  Current: " + change.currentValue()
                            + " → Proposed: " + change.proposedValue());
                    sender.sendMessage(LEGACY_GRAY + "  Reason: " + change.reason());
                    sender.sendMessage(change.isEffectiveChange()
                            ? LEGACY_YELLOW + "  Separate owner approval required."
                            : LEGACY_GREEN + "  Unchanged; no approval required.");
                }
            }

            if (validation.isValid()) {
                sender.sendMessage(LEGACY_GREEN + "Spawn preview validation passed.");
            } else {
                sender.sendMessage(LEGACY_RED + "Preview blocked by "
                        + validation.errors().size() + " validation issue(s):");
                validation.errors().forEach(error -> sender.sendMessage(LEGACY_RED + "  • " + error));
            }
            sendServerPresetPreview(sender, profile);
            sender.sendMessage(LEGACY_DARK_GRAY
                    + "READ-ONLY PREVIEW — nothing was saved or applied. Use the separate owner approval command for one setting at a time.");
        } catch (IllegalArgumentException | IllegalStateException failure) {
            sender.sendMessage(LEGACY_RED + "Setup preview could not be created: " + failure.getMessage());
        }
    }

    /**
     * Shared, durable owner setup draft. Console and in-game entry points load
     * the same persisted session; neither interface has a separate authority.
     */
    private void handleSetupWizard(CommandSender sender, String[] args) {
        UUID ownerId;
        if (sender instanceof Player player) {
            var owner = ServerSetupOwnerIdentity.fromPlayer(player,
                    plugin.getConfig().getString("core.setup.owner-uuid", ""));
            if (owner.isEmpty()) {
                sender.sendMessage(LEGACY_RED + "Access refused: this account is not the configured setup owner.");
                return;
            }
            ownerId = player.getUniqueId();
        } else if (sender instanceof ConsoleCommandSender) {
            String configured = plugin.getConfig().getString("core.setup.owner-uuid", "");
            try {
                ownerId = UUID.fromString(configured == null ? "" : configured.trim());
            } catch (IllegalArgumentException invalidOwner) {
                sender.sendMessage(LEGACY_RED + "Setup owner is not configured. Set core.setup.owner-uuid "
                        + "to the intended owner's Minecraft UUID in config.yml, then restart or reload PlatinumBridge.");
                return;
            }
        } else {
            sender.sendMessage(LEGACY_RED + "Setup wizard is available only to the configured owner or server console.");
            return;
        }

        long now = System.currentTimeMillis();
        String action = args.length > 2 ? args[2].toLowerCase(java.util.Locale.ROOT) : "help";
        try {
            java.util.Optional<ServerSetupWizardSession> stored = setupWizardSessionStore.load();

            if ("start".equals(action)) {
                if (stored.isPresent()) {
                    ServerSetupWizardSession existing = stored.get();
                    existing.requireOwner(ownerId);
                    if (!existing.isExpired(now)) {
                        sender.sendMessage(LEGACY_YELLOW + "A saved setup draft already exists at step "
                                + existing.step() + ". Use /platinum setup wizard resume, or cancel it before starting over.");
                        return;
                    }
                    setupWizardSessionStore.clear();
                }
                ServerSetupWizardSession session = ServerSetupWizardSession.start(ownerId, now);
                setupWizardSessionStore.save(session);
                sender.sendMessage(LEGACY_GOLD + "PlatinumBridge • Shared Server Setup");
                sender.sendMessage(LEGACY_WHITE + "Step 1/3 — choose a server profile:");
                sender.sendMessage(LEGACY_GRAY + "survival, rpg, town-community, mini-games, hardcore, prison, skyblock/oneblock, creative, custom");
                sender.sendMessage(LEGACY_DARK_GRAY + "This is a saved draft only. No modules, worlds, player data or configuration have been changed.");
                return;
            }

            if ("cancel".equals(action)) {
                if (stored.isEmpty()) {
                    sender.sendMessage(LEGACY_YELLOW + "There is no saved setup draft to cancel.");
                    return;
                }
                stored.get().requireOwner(ownerId);
                setupWizardSessionStore.clear();
                sender.sendMessage(LEGACY_GREEN + "Saved setup draft cancelled. No settings were changed.");
                return;
            }

            if (stored.isEmpty()) {
                sender.sendMessage(LEGACY_YELLOW + "No saved setup draft. Use /platinum setup wizard start.");
                return;
            }

            ServerSetupWizardSession session = stored.get();
            session.requireOwner(ownerId);
            session.requireActive(now);

            if ("resume".equals(action) || "status".equals(action)) {
                sendSetupWizardProgress(sender, session);
                return;
            }
            if ("profile".equals(action) && args.length == 4) {
                if (!ServerSetupProfile.isRecognizedInput(args[3])) {
                    sender.sendMessage(LEGACY_RED + "Unknown profile. Choose one of the profiles shown by wizard start.");
                    return;
                }
                session = session.chooseProfile(ServerSetupProfile.fromInput(args[3]), now);
                setupWizardSessionStore.save(session);
                sender.sendMessage(LEGACY_GREEN + "Profile selected: " + session.profile().displayName());
                sender.sendMessage(LEGACY_WHITE + "Step 2/3 — choose spawn mode: WORLD_SPAWN, CUSTOM or VILLAGE_HUB.");
                return;
            }
            if ("spawn".equals(action) && args.length == 4) {
                SpawnMode mode;
                try {
                    mode = SpawnMode.valueOf(args[3].trim().toUpperCase(java.util.Locale.ROOT));
                } catch (IllegalArgumentException invalid) {
                    sender.sendMessage(LEGACY_RED + "Unknown spawn mode. Choose WORLD_SPAWN, CUSTOM or VILLAGE_HUB.");
                    return;
                }
                session = session.chooseSpawnMode(mode, now);
                setupWizardSessionStore.save(session);
                sender.sendMessage(LEGACY_GREEN + "Spawn mode selected: " + mode.name());
                sender.sendMessage(LEGACY_WHITE + "Step 3/3 — choose respawn mode: WORLD_DEFAULT or SERVER_SPAWN.");
                return;
            }
            if ("respawn".equals(action) && args.length == 4) {
                SpawnRespawnMode mode;
                try {
                    mode = SpawnRespawnMode.valueOf(args[3].trim().toUpperCase(java.util.Locale.ROOT));
                } catch (IllegalArgumentException invalid) {
                    sender.sendMessage(LEGACY_RED + "Unknown respawn mode. Choose WORLD_DEFAULT or SERVER_SPAWN.");
                    return;
                }
                session = session.chooseRespawnMode(mode, now);
                setupWizardSessionStore.save(session);
                sendNextSetupQuestion(sender, session);
                return;
            }
            if ("answer".equals(action) && args.length == 5) {
                session = session.answer(args[3], args[4], now);
                setupWizardSessionStore.save(session);
                if (session.isReadyForPreview()) {
                    sender.sendMessage(LEGACY_GREEN + "Questionnaire complete. Use /platinum setup wizard preview to review the saved proposal.");
                } else {
                    sendNextSetupQuestion(sender, session);
                }
                return;
            }
            if ("preview".equals(action) && args.length == 3) {
                if (!session.isReadyForPreview()) {
                    sender.sendMessage(LEGACY_YELLOW + "The questionnaire is not complete. Current step: " + session.step());
                    sendSetupWizardProgress(sender, session);
                    return;
                }
                sendSetupWizardPreview(sender, session);
                return;
            }
        } catch (IOException failure) {
            if (isTestMode() && plugin.getDiagnosticService() != null) {
                plugin.getDiagnosticService().record(
                        com.platinum.core.diagnostics.DiagnosticSeverity.ERROR,
                        "setup-wizard",
                        com.platinum.core.diagnostics.DiagnosticPhase.RUNTIME,
                        "Test-session setup draft could not be read or written safely.", failure);
            } else {
                plugin.getLogger().severe("[Setup] Saved wizard draft could not be read or written safely: "
                        + failure.getMessage());
            }
            sender.sendMessage(LEGACY_RED + "Setup draft storage is unavailable. No configuration changes were made; ask an administrator to inspect the plugin data folder.");
            return;
        } catch (SecurityException | IllegalArgumentException | IllegalStateException failure) {
            sender.sendMessage(LEGACY_RED + "Setup wizard stopped safely: " + failure.getMessage());
            return;
        }

        sendSetupWizardHelp(sender);
    }

    private void sendSetupWizardHelp(CommandSender sender) {
        sender.sendMessage(LEGACY_YELLOW + "Shared setup wizard commands:");
        sender.sendMessage(LEGACY_GRAY + "/platinum setup wizard start");
        sender.sendMessage(LEGACY_GRAY + "/platinum setup wizard resume");
        sender.sendMessage(LEGACY_GRAY + "/platinum setup wizard profile <profile>");
        sender.sendMessage(LEGACY_GRAY + "/platinum setup wizard spawn <WORLD_SPAWN|CUSTOM|VILLAGE_HUB>");
        sender.sendMessage(LEGACY_GRAY + "/platinum setup wizard respawn <WORLD_DEFAULT|SERVER_SPAWN>");
        sender.sendMessage(LEGACY_GRAY + "/platinum setup wizard answer <question-id> <option-id>");
        sender.sendMessage(LEGACY_GRAY + "/platinum setup wizard preview");
        sender.sendMessage(LEGACY_GRAY + "/platinum setup wizard cancel");
        sender.sendMessage(LEGACY_DARK_GRAY + "Run the same commands from server console or as the configured owner in-game.");
    }

    private void sendSetupWizardProgress(CommandSender sender, ServerSetupWizardSession session) {
        sender.sendMessage(LEGACY_GOLD + "PlatinumBridge • Saved Setup Draft");
        sender.sendMessage(LEGACY_WHITE + "Current step: " + session.step());
        sender.sendMessage(LEGACY_WHITE + "Profile: "
                + (session.profile() == null ? "not selected" : session.profile().displayName()));
        sender.sendMessage(LEGACY_WHITE + "Spawn: "
                + (session.spawnMode() == null ? "not selected" : session.spawnMode().name()));
        sender.sendMessage(LEGACY_WHITE + "Respawn: "
                + (session.respawnMode() == null ? "not selected" : session.respawnMode().name()));
        sender.sendMessage(LEGACY_WHITE + "Questionnaire: " + session.answers().size()
                + "/" + ServerSetupQuestionnaire.questions().size() + " answers");
        if (session.step() == ServerSetupWizardSession.Step.QUESTIONNAIRE) {
            sendNextSetupQuestion(sender, session);
        } else if (session.isReadyForPreview()) {
            sender.sendMessage(LEGACY_GREEN + "Ready for read-only preview: /platinum setup wizard preview");
        }
        sender.sendMessage(LEGACY_DARK_GRAY + "Draft saved locally; console and in-game use the same session.");
    }

    private void sendNextSetupQuestion(CommandSender sender, ServerSetupWizardSession session) {
        ServerSetupQuestionnaire.Question question =
                ServerSetupQuestionnaire.nextUnanswered(session.answers());
        if (question == null) {
            sender.sendMessage(LEGACY_GREEN + "All setup questions have answers. Use /platinum setup wizard preview.");
            return;
        }
        sender.sendMessage(LEGACY_GOLD + "Setup question "
                + (session.answers().size() + 1) + "/" + ServerSetupQuestionnaire.questions().size());
        sender.sendMessage(LEGACY_WHITE + question.prompt());
        question.options().forEach((id, label) ->
                sender.sendMessage(LEGACY_GRAY + "  " + id + " — " + label));
        sender.sendMessage(LEGACY_AQUA + "Answer with: /platinum setup wizard answer "
                + question.id() + " <option-id>");
    }

    private void sendSetupWizardPreview(CommandSender sender, ServerSetupWizardSession session) {
        ServerSetupSnapshot snapshot = ServerSetupSnapshotReader.capture(plugin.getConfig());
        Map<String, ServerSetupPlanBuilder.Proposal> proposals = new java.util.LinkedHashMap<>();
        proposals.put("core.spawn-village.mode",
                new ServerSetupPlanBuilder.Proposal(session.spawnMode().name(), "Selected in the owner setup wizard."));
        proposals.put("core.spawn-village.respawn-mode",
                new ServerSetupPlanBuilder.Proposal(session.respawnMode().name(), "Selected in the owner setup wizard."));
        ServerSetupPlan plan = ServerSetupPlanBuilder.build(session.profile(), snapshot, proposals);
        ServerSetupSpawnValidator.ValidationResult validation =
                ServerSetupSpawnValidator.validate(plan, snapshot);

        sender.sendMessage(LEGACY_GOLD + "PlatinumBridge • Guided Setup Preview");
        sender.sendMessage(LEGACY_WHITE + "Profile: " + session.profile().displayName());
        sender.sendMessage(LEGACY_WHITE + "Founding questionnaire:");
        sender.sendMessage(LEGACY_DARK_GRAY
                + "Saved planning inputs only; they are not yet mapped to module or gameplay configuration changes.");
        for (ServerSetupQuestionnaire.Question question : ServerSetupQuestionnaire.questions()) {
            String answer = session.answers().get(question.id());
            String label = answer == null ? "not answered" : question.options().get(answer);
            sender.sendMessage(LEGACY_GRAY + "  " + question.id() + ": " + label);
        }
        sender.sendMessage(LEGACY_WHITE + "Spawn: " + session.spawnMode().name()
                + " | Respawn: " + session.respawnMode().name());
        sender.sendMessage(LEGACY_GRAY + "Snapshot: " + snapshot.snapshotFingerprint());
        sender.sendMessage(LEGACY_GRAY + "Plan: " + plan.previewFingerprint());
        for (var change : plan.changes()) {
            sender.sendMessage(LEGACY_WHITE + change.settingPath() + ": "
                    + change.currentValue() + " -> " + change.proposedValue());
            sender.sendMessage(change.isEffectiveChange()
                    ? LEGACY_YELLOW + "  Separate owner approval required."
                    : LEGACY_GREEN + "  Unchanged; no approval required.");
        }
        if (validation.isValid()) {
            sender.sendMessage(LEGACY_GREEN + "Spawn proposal validation passed.");
        } else {
            sender.sendMessage(LEGACY_RED + "Spawn proposal has " + validation.errors().size() + " blocker(s):");
            validation.errors().forEach(error -> sender.sendMessage(LEGACY_RED + "  • " + error));
        }
        sendServerPresetPreview(sender, session.profile());
        sender.sendMessage(LEGACY_YELLOW + "No settings were changed. The wizard draft is not an approval.");
        sender.sendMessage(LEGACY_GRAY + "For each effective setting, use /platinum setup approve "
                + session.profile().name().toLowerCase(java.util.Locale.ROOT) + " "
                + session.spawnMode().name() + " " + session.respawnMode().name() + " <setting-path>.");
        sender.sendMessage(LEGACY_GRAY + "Then use /platinum setup review and, only when ready, /platinum setup apply.");
    }

    /** Adds the read-only archetype recommendation view; it is not part of the apply allowlist. */
    private void sendServerPresetPreview(CommandSender sender, ServerSetupProfile profile) {
        var registry = plugin.getModuleRegistry();
        if (registry == null) {
            sender.sendMessage(LEGACY_RED + "Preset preview unavailable: module registry is not initialised.");
            return;
        }

        Map<String, com.platinum.core.module.ModuleState> states = registry.states();
        Map<String, Boolean> configuredModules = new java.util.LinkedHashMap<>();
        Map<String, java.util.List<String>> dependencies = new java.util.LinkedHashMap<>();
        for (String moduleId : states.keySet()) {
            configuredModules.put(moduleId,
                    plugin.getConfig().getBoolean("core.modules." + moduleId + ".enabled", true));
            dependencies.put(moduleId, registry.dependenciesOf(moduleId));
        }

        var worldAssignments = plugin.getConfig().getConfigurationSection("core.world-profiles.assignments");
        int assignmentCount = worldAssignments == null ? 0 : worldAssignments.getKeys(false).size();
        ServerPresetPreview preview = ServerPresetPreviewBuilder.build(
                profile, configuredModules, states, dependencies, registry.featureSnapshots(),
                plugin.getConfig().getString("core.world-profiles.fallback", "legacy"), assignmentCount);

        sender.sendMessage(LEGACY_GOLD + "Preset Recommendations • " + profile.displayName());
        sender.sendMessage(LEGACY_GRAY + preview.summary());
        String recommended = preview.moduleRecommendations().stream()
                .map(ServerPresetPreview.ModuleRecommendation::moduleId)
                .collect(java.util.stream.Collectors.joining(", "));
        sender.sendMessage(LEGACY_WHITE + "Recommended modules: "
                + (recommended.isBlank() ? "none (Custom keeps current settings)" : recommended));

        if (preview.proposedModuleChanges().isEmpty()) {
            sender.sendMessage(LEGACY_GREEN + "Proposed module changes: none; current configuration already matches these recommendations.");
        } else {
            sender.sendMessage(LEGACY_YELLOW + "Proposed module changes (preview only):");
            for (ServerPresetPreview.ModuleChange change : preview.proposedModuleChanges()) {
                sender.sendMessage(LEGACY_WHITE + "  " + change.moduleId() + ": "
                        + change.currentEnabled() + " -> " + change.proposedEnabled());
            }
        }

        sender.sendMessage(LEGACY_GRAY + "Dependency impact:");
        for (ServerPresetPreview.ModuleRecommendation module : preview.moduleRecommendations()) {
            if (module.requiredModules().isEmpty()) continue;
            String detail = module.moduleId() + " requires " + String.join(", ", module.requiredModules());
            if (!module.unavailableDependencies().isEmpty()) {
                detail += " [not ready: " + String.join(", ", module.unavailableDependencies()) + "]";
            }
            sender.sendMessage(LEGACY_DARK_GRAY + "  " + detail);
        }

        sender.sendMessage(LEGACY_GRAY + "Feature switches: no profile-specific feature changes are proposed.");
        for (ServerPresetPreview.FeatureStatus feature : preview.currentFeatureStates()) {
            sender.sendMessage(LEGACY_DARK_GRAY + "  " + feature.featureId() + ": " + feature.state()
                    + (feature.reason().isBlank() ? "" : " — " + feature.reason()));
        }

        sender.sendMessage(LEGACY_GRAY + "World ownership: fallback=" + preview.currentWorldFallback()
                + ", explicit assignments=" + preview.currentWorldAssignmentCount() + "; no reassignment proposed.");
        preview.worldOwnershipAssumptions().forEach(note ->
                sender.sendMessage(LEGACY_DARK_GRAY + "  " + note));

        sender.sendMessage(LEGACY_GRAY + "Expected menu effects:");
        preview.menuEffects().forEach(note -> sender.sendMessage(LEGACY_DARK_GRAY + "  " + note));

        sender.sendMessage(LEGACY_YELLOW + "Unsupported / not included:");
        preview.unsupportedCapabilities().forEach(note ->
                sender.sendMessage(LEGACY_DARK_GRAY + "  " + note));

        sender.sendMessage(LEGACY_GRAY + "Safe defaults:");
        preview.safeDefaults().forEach(note -> sender.sendMessage(LEGACY_DARK_GRAY + "  " + note));
        sender.sendMessage(LEGACY_DARK_GRAY + "Preset preview fingerprint: " + preview.previewFingerprint());
        sender.sendMessage(LEGACY_RED
                + "READ-ONLY PRESET — recommendations are not included in setup apply or owner approvals. Nothing was changed.");
    }

    private void handleConfigCommand(CommandSender sender, String[] args) {
        if (!requireCapability(sender, "admin.config")) return;
        if (args.length != 2 || !("validate".equalsIgnoreCase(args[1])
                || "preview".equalsIgnoreCase(args[1]) || "reload".equalsIgnoreCase(args[1]))) {
            sender.sendMessage(LEGACY_YELLOW + "Usage: /platinum config <validate|preview|reload>");
            return;
        }
        if ("preview".equalsIgnoreCase(args[1])) {
            var preview = plugin.getConfigEngine().previewReload();
            var impact = plugin.getConfigEngine().previewChangeImpact();
            if (!preview.parseable() || !impact.parseable()) {
                sender.sendMessage(LEGACY_RED + "Config preview rejected: " + preview.message());
                return;
            }
            if (impact.changedPaths().isEmpty()) {
                sender.sendMessage(LEGACY_GREEN + "Config preview: candidate matches active settings; no changes to apply.");
            } else {
                sender.sendMessage(LEGACY_YELLOW + "Config preview: " + impact.changedPaths().size()
                        + " changed setting(s). Restart required; no active settings were changed.");
                impact.changedPaths().stream().limit(10).forEach(path -> sender.sendMessage(
                        LEGACY_GRAY + path + " → " + ConfigSchema.ReloadPolicy.RESTART_REQUIRED));
            }
            preview.issues().stream().limit(8).forEach(issue -> sender.sendMessage(LEGACY_GRAY
                    + issue.path() + " → " + issue.expected() + " (fallback " + issue.fallback() + ")"));
            return;
        }
        if ("validate".equalsIgnoreCase(args[1])) {
            var issues = plugin.getConfigEngine().validateCurrent();
            sender.sendMessage(issues.isEmpty() ? LEGACY_GREEN + "Configuration validation passed."
                    : LEGACY_YELLOW + "Configuration validation found " + issues.size()
                    + " invalid value(s); safe in-memory fallbacks were applied. The file was not rewritten.");
            return;
        }
        if (plugin.getConfigEngine().reloadValidated()) {
            sender.sendMessage(LEGACY_GREEN + "Configuration parsed and validated. Invalid known values use safe in-memory defaults.");
        } else {
            sender.sendMessage(LEGACY_RED + "Config reload refused or failed. Changed settings need a restart; run /platinum config preview.");
        }
    }

    private boolean requireModerationCapability(CommandSender sender, String capabilityId) {
        if (plugin.getCapabilityService().allows(sender, "admin.panel")
                || plugin.getCapabilityService().allows(sender, capabilityId)) return true;
        sender.sendMessage(LEGACY_RED + "You don't have permission to do that.");
        try {
            var auditModule = plugin.getAuditModule();
            if (auditModule != null) {
                boolean recorded = auditModule.audit().record(sender.getName(),
                        sender instanceof Player player ? player.getUniqueId() : null,
                        "permission.denied", capabilityId, "DENIED",
                        "Moderation capability check failed.");
                if (!recorded) plugin.getLogger().warning(
                        "[Security] Audit queue rejected a denied moderation capability request: " + capabilityId);
            }
        } catch (RuntimeException auditFailure) {
            if (plugin.getDiagnosticService() != null) plugin.getDiagnosticService().record(
                    com.platinum.core.diagnostics.DiagnosticSeverity.WARNING, "permissions",
                    com.platinum.core.diagnostics.DiagnosticPhase.RUNTIME,
                    "Could not audit a denied moderation capability request: " + capabilityId, auditFailure);
        }
        return false;
    }

    /** Read-only inventory of installed plugins; this command never changes providers. */
    private void handlePluginInventory(CommandSender sender) {
        if (!requireCapability(sender, "admin.plugins.inspect")) return;
        java.util.List<com.platinum.core.integration.PluginInventoryEntry> entries =
                plugin.getPluginInventory();
        sender.sendMessage(LEGACY_GOLD + "PlatinumBridge Plugin Inventory "
                + LEGACY_GRAY + "(read-only)");
        sender.sendMessage(LEGACY_GRAY + "Detected: " + entries.size()
                + " | Enabled: " + entries.stream()
                .filter(com.platinum.core.integration.PluginInventoryEntry::enabled).count());
        if (entries.isEmpty()) {
            sender.sendMessage(LEGACY_YELLOW + "No Bukkit plugins were returned by the server.");
            return;
        }
        for (var entry : entries) {
            sender.sendMessage((entry.enabled() ? LEGACY_GREEN : LEGACY_RED)
                    + entry.name() + LEGACY_GRAY + " v" + entry.version()
                    + LEGACY_DARK_GRAY + " | "
                    + (entry.enabled() ? "enabled" : "disabled"));
            sender.sendMessage(LEGACY_GRAY + "  Depends: " + entry.hardDependencies().size()
                    + " | Optional: " + entry.softDependencies().size()
                    + " | Commands: " + entry.commands().size()
                    + " | Permissions: " + entry.permissions().size()
                    + " | Services: " + entry.providedServices().size());
            if (!entry.inspectionError().isBlank()) {
                sender.sendMessage(LEGACY_RED + "  Metadata inspection issue: " + entry.inspectionError());
            }
        }
        sender.sendMessage(LEGACY_YELLOW
                + "Detection does not prove compatibility. No plugin was disabled or taken over.");
    }

    private static String plainText(Component component) {
        return PlainTextComponentSerializer.plainText().serialize(
                component == null ? Component.empty() : component);
    }

    /**
     * Records an administrative mutation after its authoritative store has committed.
     * Audit failure is reported separately and must never make a completed mutation
     * look failed or invite the operator to replay it.
     */
    private void recordCommittedAdminMutation(CommandSender sender, String action,
                                               java.util.UUID targetId, String details) {
        var auditModule = plugin.getAuditModule();
        com.platinum.core.audit.PostCommitAudit.record(
                () -> auditModule != null && auditModule.audit().record(sender.getName(),
                        sender instanceof Player actor ? actor.getUniqueId() : null,
                        action, targetId.toString(), "SUCCESS", details),
                failure -> plugin.getLogger().severe("[Admin] " + failure
                        + " after committed mutation: " + action + " target=" + targetId + "."));
    }

    private boolean requireCapability(CommandSender sender, String capabilityId) {
        if (plugin.getCapabilityService().allows(sender, capabilityId)) return true;
        sender.sendMessage(LEGACY_RED + "You don't have permission to do that.");
        try {
            if (plugin.getAuditModule() != null) {
                plugin.getAuditModule().audit().record(sender.getName(),
                        sender instanceof Player player ? player.getUniqueId() : null,
                        "permission.denied", capabilityId, "DENIED", "Capability check failed.");
            }
        } catch (RuntimeException auditFailure) {
            if (plugin.getDiagnosticService() != null) plugin.getDiagnosticService().record(
                    com.platinum.core.diagnostics.DiagnosticSeverity.WARNING, "permissions",
                    com.platinum.core.diagnostics.DiagnosticPhase.RUNTIME,
                    "Could not audit a denied capability request: " + capabilityId, auditFailure);
        }
        return false;
    }

    /** Read-only staff report; this command never edits balances or journal records. */
    private void handleShopCommand(CommandSender sender, String[] args) {
        if (!requireCapability(sender, "admin.shop.manage")) {
            return;
        }
        if (args.length != 2 || !"reload".equalsIgnoreCase(args[1])) {
            sender.sendMessage(LEGACY_YELLOW + "Usage: /platinum shop reload");
            return;
        }
        try {
            if (!plugin.getConfigEngine().reloadValidated()) {
                sender.sendMessage(LEGACY_RED + "Shop reload refused: config.yml is invalid or contains changes requiring a restart. Run /platinum config preview.");
                return;
            }
            plugin.getShopModule().service().reload();
            sender.sendMessage(LEGACY_GREEN + "Native shop catalogue reloaded: "
                    + plugin.getShopModule().service().products().size() + " product(s).");
        } catch (RuntimeException failure) {
            sender.sendMessage(LEGACY_RED + "Shop reload failed. Check the server log.");
            plugin.getLogger().warning("[Shop] Reload failed: " + failure.getMessage());
        }
    }


    private void handleOwnerTester(CommandSender sender, String[] args) {
        if (!allows(sender, "admin.panel") && !allows(sender, "developer.tools")) {
            sender.sendMessage(LEGACY_RED + "Permission denied.");
            return;
        }
        if (args.length != 2 || !"reset".equalsIgnoreCase(args[1])) {
            sender.sendMessage(LEGACY_YELLOW + "Usage: /platinum tester reset");
            sender.sendMessage(LEGACY_GRAY + "The owner must be offline. This restores the saved pre-tester profile and balance, then disables tester mode.");
            return;
        }
        var module = plugin.getPlayerProfileModule();
        if (module == null) {
            sender.sendMessage(LEGACY_RED + "Player profile services are unavailable; no reset was made.");
            return;
        }
        sender.sendMessage(LEGACY_YELLOW + module.resetOwnerTester());
    }

    private void handleSkills(CommandSender sender, String[] args) {
        if (args.length >= 2 && "give".equalsIgnoreCase(args[1])) {
            if (!requireCapability(sender, "admin.skills.manage")) {
                return;
            }
            if (args.length != 5) {
                sender.sendMessage(LEGACY_YELLOW + "Usage: /platinum skills give <online-player> <skill> <xp>");
                sender.sendMessage(LEGACY_GRAY + "Staff XP grants are administrative overrides and bypass normal gameplay reward-source checks.");
                return;
            }
            Player target = Bukkit.getPlayerExact(args[2]);
            if (target == null) {
                sender.sendMessage(LEGACY_RED + "That player must be online.");
                return;
            }
            long amount;
            try {
                amount = Long.parseLong(args[4]);
                if (amount < 1 || amount > 1_000_000_000L) throw new NumberFormatException();
            } catch (NumberFormatException invalid) {
                sender.sendMessage(LEGACY_RED + "XP must be a whole number between 1 and 1,000,000,000.");
                return;
            }
            try {
                var profiles = plugin.getPlayerProfileModule().profiles();
                PlayerProfile profile = profiles.getOrLoad(target.getUniqueId());
                var change = plugin.getSkillProgressionModule().service().addExperience(profile, args[3], amount);
                profiles.save(target.getUniqueId());
                sender.sendMessage(LEGACY_GREEN + "Awarded " + amount + " " + change.after().id()
                        + " XP to " + target.getName() + " (level " + change.after().level() + ").");
                if (change.levelChanged()) {
                    target.sendMessage(LEGACY_GOLD + "Your " + change.after().id()
                            + " skill reached level " + change.after().level() + "!");
                }
            } catch (IllegalArgumentException invalidSkill) {
                sender.sendMessage(LEGACY_RED + invalidSkill.getMessage());
            } catch (Exception failure) {
                sender.sendMessage(LEGACY_RED + "Could not award skill XP. Check the server log.");
                plugin.getLogger().warning("[Skills] XP award failed: " + failure.getMessage());
            }
            return;
        }

        if (args.length > 2) {
            sender.sendMessage(LEGACY_YELLOW + "Usage: /platinum skills [online-player] | give <online-player> <skill> <xp>");
            return;
        }
        Player target;
        if (args.length == 2) {
            if (!requireCapability(sender, "admin.skills.manage")) {
                return;
            }
            target = Bukkit.getPlayerExact(args[1]);
        } else if (sender instanceof Player player) {
            target = player;
        } else {
            sender.sendMessage(LEGACY_YELLOW + "Usage: /platinum skills <online-player>");
            return;
        }
        if (target == null) {
            sender.sendMessage(LEGACY_RED + "That player must be online.");
            return;
        }
        try {
            PlayerProfile profile = plugin.getPlayerProfileModule().profiles().getOrLoad(target.getUniqueId());
            var service = plugin.getSkillProgressionModule().service();
            sender.sendMessage(LEGACY_GOLD + "Platinum Skills • " + target.getName());
            for (String skill : service.skills()) {
                var snapshot = service.snapshot(profile, skill);
                sender.sendMessage(LEGACY_YELLOW + skill + LEGACY_GRAY + " • Level "
                        + snapshot.level() + " • " + snapshot.experienceIntoLevel() + " XP to next "
                        + "(" + String.format(java.util.Locale.ROOT, "%.1f", snapshot.percentComplete()) + "%)");
            }
            if (sender instanceof Player) {
                sender.sendMessage(LEGACY_DARK_GRAY + "Use /platinum skills to view your own skills.");
            }
        } catch (Exception failure) {
            sender.sendMessage(LEGACY_RED + "Could not load the skill profile.");
            plugin.getLogger().warning("[Skills] Profile lookup failed: " + failure.getMessage());
        }
    }

    private void handleBalance(CommandSender sender, String[] args) {
        if (args.length >= 2 && "history".equalsIgnoreCase(args[1])) {
            if (!(sender instanceof Player player)) {
                sender.sendMessage(LEGACY_YELLOW + "Use /platinum balance history in-game.");
                return;
            }
            int limit = 10;
            if (args.length == 3) {
                try { limit = Integer.parseInt(args[2]); }
                catch (NumberFormatException invalid) {
                    player.sendMessage(LEGACY_RED + "History limit must be a whole number from 1 to 50.");
                    return;
                }
            } else if (args.length > 3) {
                player.sendMessage(LEGACY_YELLOW + "Usage: /platinum balance history [1-50]");
                return;
            }
            if (limit < 1 || limit > 50) {
                player.sendMessage(LEGACY_RED + "History limit must be a whole number from 1 to 50.");
                return;
            }
            var history = plugin.getEconomyModule().service().history(player.getUniqueId(), limit);
            player.sendMessage(LEGACY_GOLD + "Your Platinum transaction history • " + history.size());
            if (history.isEmpty()) player.sendMessage(LEGACY_GRAY + "No journalled transactions yet.");
            for (var receipt : history) {
                String counterparty = receipt.counterparty() == null ? "System" : receipt.counterparty().toString();
                player.sendMessage(LEGACY_YELLOW + receipt.direction().name()
                        + LEGACY_WHITE + " " + receipt.amount().toPlainString()
                        + (receipt.fee().signum() > 0 ? LEGACY_GRAY + " (fee " + receipt.fee().toPlainString() + ")" : "")
                        + LEGACY_DARK_GRAY + " • " + receipt.transactionId()
                        + " • " + counterparty);
            }
            return;
        }
        if (args.length > 2) {
            sender.sendMessage(LEGACY_YELLOW + "Usage: /platinum balance [online-player] | history [1-50]");
            return;
        }
        Player target;
        if (args.length == 2) {
            if (!requireCapability(sender, "admin.economy.inspect")) {
                return;
            }
            target = Bukkit.getPlayerExact(args[1]);
        } else if (sender instanceof Player player) {
            target = player;
        } else {
            sender.sendMessage(LEGACY_YELLOW + "Usage: /platinum balance <online-player>");
            return;
        }
        if (target == null) {
            sender.sendMessage(LEGACY_RED + "That player must be online.");
            return;
        }
        try {
            var balance = plugin.getEconomyModule().service().balance(target.getUniqueId());
            if (balance == null) {
                sender.sendMessage(LEGACY_RED + "The native Platinum economy is unavailable.");
                return;
            }
            sender.sendMessage(LEGACY_GOLD + "Platinum Balance • " + target.getName()
                    + LEGACY_WHITE + " " + balance.toPlainString());
        } catch (RuntimeException failure) {
            sender.sendMessage(LEGACY_RED + "Could not read that balance.");
            plugin.getLogger().warning("[Economy] Balance lookup failed: " + failure.getMessage());
        }
    }

    private void handleMoney(CommandSender sender, String[] args) {
        if (!requireCapability(sender, "admin.economy.manage")) {
            return;
        }
        if (plugin.getModuleRegistry().stateOf("economy")
                != com.platinum.core.module.ModuleState.ENABLED) {
            sender.sendMessage(LEGACY_RED + "The Platinum economy is unavailable; no balance change was attempted.");
            return;
        }
        if (args.length != 4 || !("add".equalsIgnoreCase(args[2])
                || "take".equalsIgnoreCase(args[2]))) {
            sender.sendMessage(LEGACY_YELLOW + "Usage: /platinum money <online-player> <add|take> <amount>");
            return;
        }
        Player target = Bukkit.getPlayerExact(args[1]);
        if (target == null) {
            sender.sendMessage(LEGACY_RED + "That player must be online.");
            return;
        }
        java.math.BigDecimal amount;
        try {
            amount = new java.math.BigDecimal(args[3]);
            if (amount.signum() <= 0 || amount.compareTo(new java.math.BigDecimal("1000000000000.00")) > 0) {
                throw new NumberFormatException();
            }
            amount = amount.setScale(2, java.math.RoundingMode.UNNECESSARY);
        } catch (NumberFormatException | ArithmeticException invalid) {
            sender.sendMessage(LEGACY_RED + "Enter a positive amount with no more than two decimal places.");
            return;
        }
        try {
            var economy = plugin.getEconomyModule().service();
            String transactionId = "admin:" + java.util.UUID.randomUUID();
            boolean deposit = "add".equalsIgnoreCase(args[2]);
            var result = deposit
                    ? economy.deposit(target.getUniqueId(), amount, transactionId, "Admin balance adjustment")
                    : economy.withdraw(target.getUniqueId(), amount, transactionId, "Admin balance adjustment");
            if (!result.successful()) {
                sender.sendMessage(LEGACY_RED + "Balance adjustment failed: " + result.message());
                return;
            }
            recordCommittedAdminMutation(sender, "admin.economy.balance_adjustment",
                    target.getUniqueId(), "mode=" + (deposit ? "add" : "take")
                            + ", amount=" + amount.toPlainString()
                            + ", balance_after=" + result.balanceAfter().toPlainString()
                            + ", transaction=" + transactionId);
            sender.sendMessage(LEGACY_GREEN + "Updated " + target.getName() + "'s balance to "
                    + result.balanceAfter().toPlainString() + ".");
            target.sendMessage(LEGACY_GOLD + "Your Platinum balance was updated by an administrator.");
        } catch (RuntimeException failure) {
            sender.sendMessage(LEGACY_RED + "Could not update that balance. Check the server log.");
            plugin.getLogger().severe("[Economy] Admin balance adjustment failed: " + failure.getMessage());
        }
    }

    /**
     * Compact environment and lifecycle report for diagnosing startup problems.
     * This is read-only and does not reload or mutate any server integration.
     */
    private void handleHealthDiagnostics(CommandSender sender) {
        if (!requireCapability(sender, "admin.health")) {
            return;
        }

        sender.sendMessage(LEGACY_GOLD + "PlatinumBridge • Server Health");
        sender.sendMessage(LEGACY_GRAY + "Server: " + Bukkit.getServer().getName()
                + " | API: " + Bukkit.getServer().getBukkitVersion());
        sender.sendMessage(LEGACY_GRAY + "Java: " + System.getProperty("java.version")
                + " | Runtime: " + System.getProperty("java.vm.name"));

        sender.sendMessage(LEGACY_GOLD + "Native Platinum modules");
        var modules = plugin.getModuleRegistry();
        if (modules == null) {
            sender.sendMessage(LEGACY_RED + "Module registry: NOT INITIALIZED");
        } else {
            for (var module : modules.snapshots()) {
                String colour = switch (module.state()) {
                    case ENABLED -> LEGACY_GREEN;
                    case DEGRADED, ENABLING, DISABLING, BLOCKED -> LEGACY_YELLOW;
                    case FAILED -> LEGACY_RED;
                    default -> LEGACY_GRAY;
                };
                sender.sendMessage(colour + module.id() + LEGACY_GRAY + " — " + module.state());
                if (!module.lastError().isBlank()) sender.sendMessage(LEGACY_RED + "  " + module.lastError());
            }
        }


        var rewards = plugin.getRewardsManager();
        if (rewards == null) {
            sender.sendMessage(LEGACY_RED + "RewardsManager: NOT INITIALIZED");
        } else {
            sender.sendMessage(LEGACY_GREEN + "RewardsManager: READY"
                    + LEGACY_GRAY + " | Providers: " + rewards.providerSnapshots().size()
                    + " | Ledger: " + (rewards.ledger().isAvailable() ? "available" : "unavailable"));
        }

        var moduleRegistry = plugin.getModuleRegistry();
        if (moduleRegistry == null) {
            sender.sendMessage(LEGACY_RED + "ModuleRegistry: NOT INITIALIZED");
        } else {
            long failed = moduleRegistry.snapshots().stream()
                    .filter(m -> m.state() == com.platinum.core.module.ModuleState.FAILED).count();
            sender.sendMessage(LEGACY_GRAY + "ModuleRegistry: " + modules.snapshots().size()
                    + " registered, " + failed + " failed");
        }
        sender.sendMessage(LEGACY_DARK_GRAY + "Read-only report • no reload or configuration changes performed.");
    }

    private void handlePlatformDiagnostics(CommandSender sender) {
        if (!requireCapability(sender, "admin.platform")) {
            return;
        }

        sender.sendMessage(LEGACY_GOLD + "PlatinumBridge • Cross-play diagnostics");
        sender.sendMessage(LEGACY_GRAY + "Backend: " + Bukkit.getName()
                + " | Minecraft/API: " + Bukkit.getBukkitVersion());
        sender.sendMessage(LEGACY_GRAY + "Java runtime: " + System.getProperty("java.version"));

        var platformModule = plugin.getPlatformModule();
        if (platformModule == null) {
            sender.sendMessage(LEGACY_RED + "Platform module: NOT INITIALIZED");
            return;
        }

        var service = platformModule.service();
        sender.sendMessage(LEGACY_GRAY + "Identity providers: "
                + (service.providerIds().isEmpty() ? "none registered" : String.join(", ", service.providerIds())));

        if (sender instanceof Player player) {
            var detected = service.resolve(player.getUniqueId());
            String colour = detected == com.platinum.core.platform.ClientPlatform.UNKNOWN
                    ? LEGACY_YELLOW : LEGACY_GREEN;
            sender.sendMessage(LEGACY_GRAY + "Your client platform: " + colour + detected);
        } else {
            sender.sendMessage(LEGACY_GRAY + "Client platform: console sender (not applicable)");
        }

        try {
            var network = plugin.getNetworkIdentityService();
            sender.sendMessage(LEGACY_GOLD + "Network identity and shared-state readiness");
            sender.sendMessage(LEGACY_GRAY + "Server ID: " + network.serverIdentity().value());
            sender.sendMessage(LEGACY_GRAY + "Proxy route: "
                    + (network.proxyConnected() ? LEGACY_GREEN + "connected" : LEGACY_YELLOW + "standalone / not detected"));
            sender.sendMessage(LEGACY_GRAY + "Durable cross-server state transport: "
                    + (network.crossServerTransportAvailable() ? LEGACY_GREEN + "ready" : LEGACY_YELLOW + "not configured"));
            sender.sendMessage(LEGACY_GRAY + "Global transaction authority: "
                    + (network.crossServerTransactionsAvailable() ? LEGACY_GREEN + "ready" : LEGACY_YELLOW + "not configured"));
        } catch (RuntimeException unavailable) {
            sender.sendMessage(LEGACY_RED + "Network identity service: unavailable");
        }

        boolean geyserBackend = Bukkit.getPluginManager().isPluginEnabled("Geyser-Spigot")
                || Bukkit.getPluginManager().isPluginEnabled("Geyser");
        boolean floodgateBackend = Bukkit.getPluginManager().isPluginEnabled("floodgate")
                || Bukkit.getPluginManager().isPluginEnabled("Floodgate");
        sender.sendMessage(LEGACY_GRAY + "Backend-visible Geyser plugin: "
                + (geyserBackend ? LEGACY_GREEN + "present" : LEGACY_YELLOW + "not detected"));
        sender.sendMessage(LEGACY_GRAY + "Backend-visible Floodgate plugin: "
                + (floodgateBackend ? LEGACY_GREEN + "present" : LEGACY_YELLOW + "not detected"));
        sender.sendMessage(LEGACY_DARK_GRAY
                + "A MineKeep proxy-managed Geyser/Floodgate service may not appear in the backend plugin list.");
        sender.sendMessage(LEGACY_DARK_GRAY
                + "UNKNOWN is intentional when no trusted platform provider is connected; usernames are never guessed.");
        sender.sendMessage(LEGACY_DARK_GRAY
                + "Read-only report • no settings, packs, mappings or server files changed.");
    }

    private void handleModuleDiagnostics(CommandSender sender, String[] args) {
        if (!requireCapability(sender, "admin.modules")) {
            return;
        }
        var registry = plugin.getModuleRegistry();
        if (registry == null) {
            sender.sendMessage(LEGACY_RED + "Module registry is unavailable.");
            return;
        }
        if (args.length > 2) {
            sender.sendMessage(LEGACY_YELLOW + "Usage: /platinum modules [module-id]");
            return;
        }

        if (args.length == 2) {
            String requested = args[1].trim().toLowerCase(java.util.Locale.ROOT);
            var module = registry.snapshots().stream()
                    .filter(snapshot -> snapshot.id().equals(requested)).findFirst().orElse(null);
            if (module == null) {
                sender.sendMessage(LEGACY_RED + "Unknown module: " + requested);
                return;
            }
            String colour = switch (module.state()) {
                case ENABLED -> LEGACY_GREEN;
                case DEGRADED, ENABLING, DISABLING, BLOCKED -> LEGACY_YELLOW;
                case FAILED -> LEGACY_RED;
                default -> LEGACY_GRAY;
            };
            sender.sendMessage(LEGACY_GOLD + "PlatinumBridge • " + module.displayName());
            sender.sendMessage(colour + module.id() + LEGACY_GRAY + " — " + module.state());
            if (!module.lastError().isBlank()) sender.sendMessage(LEGACY_RED + "Reason: " + module.lastError());
            sender.sendMessage(LEGACY_GRAY + "Requires: "
                    + (registry.dependenciesOf(requested).isEmpty() ? "none"
                    : String.join(", ", registry.dependenciesOf(requested))));
            sender.sendMessage(LEGACY_GRAY + "Required by: "
                    + (registry.dependantsOf(requested).isEmpty() ? "none"
                    : String.join(", ", registry.dependantsOf(requested))));
            var ownedFeatures = registry.featureSnapshots().values().stream()
                    .filter(feature -> feature.ownerModuleId().equals(requested)).toList();
            sender.sendMessage(LEGACY_GOLD + "Owned features (" + ownedFeatures.size() + ")");
            for (var feature : ownedFeatures) {
                String featureColour = switch (feature.state()) {
                    case ENABLED -> LEGACY_GREEN;
                    case DISABLED, BLOCKED -> LEGACY_YELLOW;
                };
                sender.sendMessage(featureColour + feature.id() + LEGACY_GRAY + " — " + feature.state());
                if (feature.state() != com.platinum.core.module.FeatureRegistry.State.ENABLED) {
                    sender.sendMessage(LEGACY_GRAY + "  " + feature.reason());
                }
            }
            return;
        }

        sender.sendMessage(LEGACY_GOLD + "PlatinumBridge • Module health");
        for (var module : registry.snapshots()) {
            String colour = switch (module.state()) {
                case ENABLED -> LEGACY_GREEN;
                case DEGRADED, ENABLING, DISABLING, BLOCKED -> LEGACY_YELLOW;
                case FAILED -> LEGACY_RED;
                default -> LEGACY_GRAY;
            };
            sender.sendMessage(colour + module.id() + LEGACY_GRAY + " — " + module.state());
            if (!module.lastError().isBlank()) sender.sendMessage(LEGACY_RED + "  " + module.lastError());
        }
        var features = registry.featureSnapshots().values();
        sender.sendMessage(LEGACY_GOLD + "Feature readiness (" + features.size() + ")");
        for (var feature : features) {
            String colour = switch (feature.state()) {
                case ENABLED -> LEGACY_GREEN;
                case DISABLED, BLOCKED -> LEGACY_YELLOW;
            };
            sender.sendMessage(colour + feature.id() + LEGACY_GRAY + " — " + feature.state());
            if (feature.state() == com.platinum.core.module.FeatureRegistry.State.BLOCKED) {
                sender.sendMessage(LEGACY_GRAY + "  " + feature.reason());
            }
        }
        sender.sendMessage(LEGACY_GRAY + "Use /platinum modules <module-id> for dependency impact details.");
    }

    private void handleDiagnostics(CommandSender sender, String[] args) {
        if (!requireCapability(sender, "developer.diagnostics")) return;
        var diagnostics = plugin.getDiagnosticService();
        if (diagnostics == null) {
            sender.sendMessage(LEGACY_RED + "Diagnostic service is unavailable.");
            return;
        }
        if (args.length > 1 && "report".equalsIgnoreCase(args[1])) {
            if (args.length != 2) {
                sender.sendMessage(LEGACY_YELLOW + "Usage: /platinum diagnostics report");
                return;
            }
            try {
                var report = diagnostics.writeReport();
                sender.sendMessage(LEGACY_GREEN + "Diagnostic report refreshed: "
                        + plugin.getDataFolder().toPath().relativize(report));
            } catch (java.io.IOException failure) {
                sender.sendMessage(LEGACY_RED + "Could not write the diagnostic report. Check the server log.");
                diagnostics.record(com.platinum.core.diagnostics.DiagnosticSeverity.ERROR,
                        "diagnostics", com.platinum.core.diagnostics.DiagnosticPhase.RUNTIME,
                        "Manual diagnostic report write failed.", failure);
            }
            return;
        }

        String query = "";
        int page = 0;
        if (args.length > 1 && "search".equalsIgnoreCase(args[1])) {
            if (args.length < 3) {
                sender.sendMessage(LEGACY_YELLOW + "Usage: /platinum diagnostics search <words> [page]");
                return;
            }
            int queryEnd = args.length;
            if (args.length >= 4) {
                try {
                    int requestedPage = Integer.parseInt(args[args.length - 1]);
                    if (requestedPage < 1) throw new NumberFormatException();
                    page = requestedPage - 1;
                    queryEnd--;
                } catch (NumberFormatException ignored) {
                    // The final token is part of the search phrase, not a page number.
                }
            }
            query = String.join(" ", java.util.Arrays.copyOfRange(args, 2, queryEnd));
        } else if (args.length == 2) {
            try {
                int requestedPage = Integer.parseInt(args[1]);
                if (requestedPage < 1) throw new NumberFormatException();
                page = requestedPage - 1;
            } catch (NumberFormatException invalid) {
                sender.sendMessage(LEGACY_YELLOW + "Usage: /platinum diagnostics [page|search <words> [page]|report]");
                return;
            }
        } else if (args.length > 1) {
            sender.sendMessage(LEGACY_YELLOW + "Usage: /platinum diagnostics [page|search <words> [page]|report]");
            return;
        }

        int total = diagnostics.searchCount(query, null);
        int pageCount = Math.max(1, (total + 14) / 15);
        if (page >= pageCount) {
            sender.sendMessage(LEGACY_YELLOW + "That page does not exist. There are " + pageCount + " page(s).");
            return;
        }
        var entries = diagnostics.search(query, null, page * 15, 15);
        sender.sendMessage(LEGACY_GOLD + "PlatinumBridge • Diagnostic health • Page "
                + (page + 1) + "/" + pageCount);
        sender.sendMessage(LEGACY_GRAY + "Matching: " + total
                + " | Warnings: " + diagnostics.count(com.platinum.core.diagnostics.DiagnosticSeverity.WARNING)
                + " | Errors: " + diagnostics.count(com.platinum.core.diagnostics.DiagnosticSeverity.ERROR)
                + " | Critical: " + diagnostics.count(com.platinum.core.diagnostics.DiagnosticSeverity.CRITICAL)
                + " | Omitted: " + diagnostics.droppedEntries());
        for (var entry : entries) {
            String colour = switch (entry.severity()) {
                case INFO -> LEGACY_GRAY;
                case WARNING -> LEGACY_YELLOW;
                case ERROR, CRITICAL -> LEGACY_RED;
            };
            sender.sendMessage(colour + entry.id() + LEGACY_GRAY + " • "
                    + entry.system() + " / " + entry.phase() + " • x" + entry.occurrences());
            sender.sendMessage(LEGACY_WHITE + "  " + entry.message());
            if (entry.recovered()) sender.sendMessage(LEGACY_GREEN + "  Recovered: " + entry.recoveryMessage());
        }
        if (entries.isEmpty()) sender.sendMessage(LEGACY_GREEN + "No matching diagnostics.");
        sender.sendMessage(LEGACY_GRAY + "Use the Nether Star menu for the clickable dashboard.");
        if (sender instanceof Player player) new PlatinumMenu(plugin).showDiagnostics(player, page, query);
    }

    /** Read-only world lifecycle preview; no world or filesystem operation is executed. */
    private void handleWorldLifecyclePreview(CommandSender sender, String[] args) {
        if (!requireCapability(sender, "admin.panel")) return;
        if (args.length != 4 || !"preview".equalsIgnoreCase(args[1])) {
            sender.sendMessage(LEGACY_YELLOW + "Usage: /platinum world preview <create|import|export|reset|delete> <world>");
            sender.sendMessage(LEGACY_GRAY + "This command only checks safety; it never changes a world.");
            return;
        }
        com.platinum.core.world.WorldLifecycleRules.Operation operation;
        try {
            operation = com.platinum.core.world.WorldLifecycleRules.Operation.valueOf(
                    args[2].trim().toUpperCase(java.util.Locale.ROOT));
        } catch (IllegalArgumentException invalid) {
            sender.sendMessage(LEGACY_RED + "Unknown world operation.");
            return;
        }
        try {
            var properties = plugin.getPropertyModule().service();
            var events = plugin.getSurvivalModule().eventDirector();
            java.nio.file.Path managedRoot = Bukkit.getWorldContainer().toPath();
            var provider = new com.platinum.core.world.BukkitWorldLifecycleSnapshotProvider(
                    Bukkit.getServer(), properties, events, plugin.getCombatModule().encounters(),
                    worldName -> {
                        boolean primary = !Bukkit.getWorlds().isEmpty()
                                && Bukkit.getWorlds().get(0).getName().equalsIgnoreCase(worldName);
                        boolean configured = plugin.getConfig().getStringList(
                                "core.world-lifecycle.protected-worlds").stream()
                                .anyMatch(value -> value.equalsIgnoreCase(worldName));
                        return primary || configured;
                    },
                    worldName -> false);
            var service = new com.platinum.core.world.WorldLifecyclePreviewService(managedRoot, provider);
            var result = service.preview(operation, args[3]);
            sender.sendMessage(LEGACY_GOLD + "World Lifecycle • Read-only Preview");
            sender.sendMessage(LEGACY_WHITE + "Operation: " + operation
                    + " | World: " + (result.path().worldName() == null ? args[3] : result.path().worldName()));
            sender.sendMessage(LEGACY_WHITE + "Managed path: "
                    + (result.path().permitted() ? LEGACY_GREEN + "SAFE" : LEGACY_RED + "BLOCKED")
                    + LEGACY_GRAY + " | exists=" + result.path().targetExists());
            if (!result.path().permitted()) {
                sender.sendMessage(LEGACY_RED + result.path().blocker());
            }
            sender.sendMessage(LEGACY_WHITE + "Lifecycle checks: "
                    + (result.preview().permitted() ? LEGACY_GREEN + "PASSED" : LEGACY_RED + "BLOCKED"));
            for (String blocker : result.preview().blockers()) {
                sender.sendMessage(LEGACY_RED + " • " + blocker);
            }
            if (result.preview().requiresOwnerConfirmation()) {
                sender.sendMessage(LEGACY_YELLOW + "Owner confirmation would be required even if every check passed.");
            }
            sender.sendMessage(LEGACY_GRAY + "No backup is currently verified by PlatinumBridge's world lifecycle system.");
            sender.sendMessage(LEGACY_GRAY + "No create/import/export/reset/delete operation is implemented by this preview.");
            if (plugin.getAuditModule() != null) plugin.getAuditModule().audit().record(
                    sender.getName(), sender instanceof Player actor ? actor.getUniqueId() : null,
                    "world.lifecycle.preview", operation.name().toLowerCase(java.util.Locale.ROOT),
                    result.permittedForOwnerReview() ? "PREVIEW_PASSED" : "PREVIEW_BLOCKED",
                    "world=" + (result.path().worldName() == null ? "invalid" : result.path().worldName())
                            + ", blockers=" + result.preview().blockers().size());
        } catch (RuntimeException unavailable) {
            sender.sendMessage(LEGACY_RED + "World lifecycle preview unavailable: required state could not be inspected.");
            plugin.getLogger().warning("[World Lifecycle] Preview unavailable: " + unavailable.getMessage());
        }
    }

    /**
     * Player challenge submission and staff moderation. Approved definitions
     * remain data-only and use the existing allow-listed quest objective/reward path.
     */
    private void handlePlayerChallengeGovernance(CommandSender sender, String[] args) {
        if (args.length < 2) {
            sender.sendMessage(LEGACY_YELLOW + "Usage: /platinum challenge submit <title | description | objective | period(daily/weekly) | target | rewardXP> OR /platinum challenge pending [page] | approve|reject|disable <id>");
            return;
        }
        String action = args[1].toLowerCase(java.util.Locale.ROOT);
        try {
            var governance = plugin.getQuestModule().challengeGovernance();
            if ("submit".equals(action)) {
                if (!plugin.getConfig().getBoolean("core.quests.enabled", true)) {
                    sender.sendMessage(LEGACY_RED + "The Activity Board is disabled; challenge submissions are unavailable.");
                    return;
                }
                if (!(sender instanceof Player player)) {
                    sender.sendMessage(LEGACY_RED + "Only a player can submit a community challenge.");
                    return;
                }
                if (args.length < 3) {
                    sender.sendMessage(LEGACY_YELLOW + "Use: /platinum challenge submit <title | description | objective | daily|weekly | target | rewardXP>");
                    return;
                }
                String raw = String.join(" ", java.util.Arrays.copyOfRange(args, 2, args.length));
                String[] fields = raw.split("\\|", -1);
                if (fields.length != 6) {
                    sender.sendMessage(LEGACY_YELLOW + "Provide exactly six fields separated by |: title | description | objective | period (daily or weekly) | target | rewardXP");
                    return;
                }
                int target;
                int reward;
                try {
                    target = Integer.parseInt(fields[4].trim());
                    reward = Integer.parseInt(fields[5].trim());
                } catch (NumberFormatException invalid) {
                    sender.sendMessage(LEGACY_RED + "Target and reward must be whole numbers.");
                    return;
                }
                var submitted = governance.submit(player.getUniqueId(), fields[0], fields[1],
                        fields[2], fields[3], target, reward, System.currentTimeMillis());
                if (submitted == null) {
                    sender.sendMessage(LEGACY_RED + "Submission refused. Check the text, objective, period and bounds; you may also have reached your pending-submission limit.");
                    return;
                }
                sender.sendMessage(LEGACY_GREEN + "Challenge submitted for staff review. ID: " + submitted.id());
                return;
            }
            if (!requireCapability(sender, "admin.panel")) return;
            if ("pending".equals(action) && (args.length == 2 || args.length == 3)) {
                var pending = governance.pending();
                int page = 1;
                if (args.length == 3) {
                    try { page = Integer.parseInt(args[2]); }
                    catch (NumberFormatException invalid) { page = -1; }
                }
                int pages = Math.max(1, (pending.size() + 24) / 25);
                if (page < 1 || page > pages) {
                    sender.sendMessage(LEGACY_YELLOW + "Choose a review page from 1 to " + pages + ".");
                    return;
                }
                sender.sendMessage(LEGACY_GOLD + "Community challenge review queue • page "
                        + page + "/" + pages + " • " + pending.size() + " pending");
                for (var definition : pending.stream().skip((long) (page - 1) * 25L).limit(25).toList()) {
                    sender.sendMessage(LEGACY_AQUA + definition.id() + LEGACY_GRAY + " • "
                            + definition.title() + " • " + definition.description() + " • "
                            + definition.objective() + " • " + definition.period() + " • target " + definition.target()
                            + " • reward " + definition.rewardXp() + " XP • by " + definition.creator());
                }
                return;
            }
            if (args.length != 3 || !java.util.Set.of("approve", "reject", "disable").contains(action)) {
                sender.sendMessage(LEGACY_YELLOW + "Usage: /platinum challenge pending | /platinum challenge approve|reject|disable <id>");
                return;
            }
            if (!(sender instanceof Player reviewer)) {
                sender.sendMessage(LEGACY_RED + "Challenge approval decisions require an in-game staff reviewer.");
                return;
            }
            String id = args[2];
            boolean changed = switch (action) {
                case "approve" -> governance.approve(id, reviewer.getUniqueId(), System.currentTimeMillis());
                case "reject" -> governance.reject(id, reviewer.getUniqueId(), System.currentTimeMillis());
                case "disable" -> governance.disable(id, reviewer.getUniqueId(), System.currentTimeMillis());
                default -> false;
            };
            if (!changed) {
                sender.sendMessage(LEGACY_RED + "That challenge could not be changed. It may be missing, already reviewed, or the approval limit may have been reached.");
                return;
            }
            String outcome = switch (action) { case "approve" -> "approved"; case "reject" -> "rejected"; default -> "disabled"; };
            sender.sendMessage(LEGACY_GREEN + "Community challenge " + id + " was " + outcome + ".");
            try {
                if (plugin.getAuditModule() != null) {
                    plugin.getAuditModule().audit().record(reviewer.getName(), reviewer.getUniqueId(),
                            "challenge.community." + action, id, "SUCCESS",
                            "Moderated data-only community challenge definition.");
                }
            } catch (RuntimeException auditFailure) {
                plugin.getLogger().warning("[Challenges] Moderation succeeded but its audit event could not be recorded: "
                        + auditFailure.getMessage());
            }
        } catch (IllegalStateException unavailable) {
            sender.sendMessage(LEGACY_RED + "Community challenge moderation storage is unavailable; no changes were made.");
        } catch (IOException | RuntimeException failure) {
            sender.sendMessage(LEGACY_RED + "Challenge moderation stopped safely: " + failure.getMessage());
            if (plugin.getDiagnosticService() != null) {
                plugin.getDiagnosticService().record(
                        com.platinum.core.diagnostics.DiagnosticSeverity.WARNING,
                        "challenges", com.platinum.core.diagnostics.DiagnosticPhase.RUNTIME,
                        "Community challenge submission or moderation did not complete.", failure);
            }
        }
    }

    /**
     * Staff-reviewed restart-orphan recovery. Inspection is read-only; moving a
     * world into quarantine or clearing an already-absent lease requires an
     * explicit confirmation token and never deletes the world data.
     */
    private void handleDungeonInstanceRecovery(CommandSender sender, String[] args) {
        if (!requireCapability(sender, "admin.panel")) return;
        if (args.length < 2) {
            sender.sendMessage(LEGACY_YELLOW + "Usage: /platinum dungeon-recovery <list|inspect|quarantine|reconcile-absent> [lease-id] [--confirm]");
            return;
        }
        try {
            var registry = plugin.getDungeonInstanceLeaseRegistry();
            var provider = plugin.getDungeonInstanceWorldProvider();
            String action = args[1].toLowerCase(java.util.Locale.ROOT);
            if ("list".equals(action) && args.length == 2) {
                var orphans = registry.snapshots().stream()
                        .filter(lease -> lease.state()
                                == com.platinum.core.dungeon.DungeonInstanceLeaseRules.State.ORPHANED)
                        .toList();
                sender.sendMessage(LEGACY_GOLD + "Dungeon restart recovery • " + orphans.size() + " orphan(s)");
                for (var lease : orphans) {
                    var inspection = provider.inspectOrphan(lease);
                    String status = inspection.recoverableByQuarantine() ? "QUARANTINE READY"
                            : inspection.blocker();
                    sender.sendMessage(LEGACY_AQUA + lease.leaseId() + LEGACY_GRAY + " • "
                            + lease.worldName() + " • " + status);
                }
                return;
            }
            if (args.length < 3) {
                sender.sendMessage(LEGACY_YELLOW + "A lease ID is required for this action.");
                return;
            }
            String leaseId = args[2];
            var lease = registry.snapshots().stream()
                    .filter(item -> item.leaseId().equals(leaseId))
                    .findFirst().orElse(null);
            if (lease == null || lease.state()
                    != com.platinum.core.dungeon.DungeonInstanceLeaseRules.State.ORPHANED) {
                sender.sendMessage(LEGACY_RED + "That ORPHANED dungeon lease was not found. No changes were made.");
                return;
            }
            if ("inspect".equals(action) && args.length == 3) {
                var inspection = provider.inspectOrphan(lease);
                sender.sendMessage(LEGACY_GOLD + "Dungeon orphan inspection • read only");
                sender.sendMessage(LEGACY_GRAY + "Lease: " + lease.leaseId());
                sender.sendMessage(LEGACY_GRAY + "Run: " + lease.runId());
                sender.sendMessage(LEGACY_GRAY + "World: " + lease.worldName());
                sender.sendMessage(LEGACY_GRAY + "Template: " + lease.templateId());
                sender.sendMessage(LEGACY_GRAY + "State: " + lease.state());
                sender.sendMessage(inspection.recoverableByQuarantine()
                        ? LEGACY_GREEN + "Eligible for staff-confirmed quarantine; world data will be preserved."
                        : LEGACY_RED + "Blocked: " + inspection.blocker());
                return;
            }
            if (args.length != 4 || !"--confirm".equalsIgnoreCase(args[3])) {
                sender.sendMessage(LEGACY_YELLOW + "This recovery action requires the exact final argument --confirm.");
                return;
            }
            if ("quarantine".equals(action)) {
                var destination = provider.quarantineOrphan(lease, sender.getName(), System.currentTimeMillis());
                sender.sendMessage(LEGACY_GREEN + "Dungeon world quarantined; no world data was deleted. Archive: "
                        + destination.getFileName());
                try {
                    if (plugin.getAuditModule() != null) {
                        plugin.getAuditModule().audit().record(sender.getName(),
                                sender instanceof Player player ? player.getUniqueId() : null,
                                "dungeon.instance.orphan.quarantine", lease.leaseId(), "SUCCESS",
                                "Preserved world folder in plugin recovery quarantine.");
                    }
                } catch (RuntimeException auditFailure) {
                    plugin.getLogger().warning("[Dungeon Instances] Quarantine succeeded but its staff audit event could not be recorded: "
                            + auditFailure.getMessage());
                }
                return;
            }
            if ("reconcile-absent".equals(action)) {
                if (!provider.reconcileAbsent(lease)) {
                    sender.sendMessage(LEGACY_RED + "Absent-orphan reconciliation was refused; no lease was cleared.");
                    return;
                }
                sender.sendMessage(LEGACY_GREEN + "The already-absent dungeon world lease was reconciled. No world folder was deleted.");
                try {
                    if (plugin.getAuditModule() != null) {
                        plugin.getAuditModule().audit().record(sender.getName(),
                                sender instanceof Player player ? player.getUniqueId() : null,
                                "dungeon.instance.orphan.reconcile-absent", lease.leaseId(), "SUCCESS",
                                "Reconciled lease only after confirming the world folder was absent.");
                    }
                } catch (RuntimeException auditFailure) {
                    plugin.getLogger().warning("[Dungeon Instances] Absent-orphan reconciliation succeeded but its staff audit event could not be recorded: "
                            + auditFailure.getMessage());
                }
                return;
            }
            sender.sendMessage(LEGACY_YELLOW + "Usage: /platinum dungeon-recovery <list|inspect|quarantine|reconcile-absent> [lease-id] [--confirm]");
        } catch (IllegalStateException unavailable) {
            sender.sendMessage(LEGACY_RED + "Dungeon instance recovery is unavailable because its durable registry did not initialise; check the startup log. No world changes were attempted.");
        } catch (IOException | RuntimeException failure) {
            sender.sendMessage(LEGACY_RED + "Dungeon recovery stopped safely: " + failure.getMessage());
            if (plugin.getDiagnosticService() != null) {
                plugin.getDiagnosticService().record(
                        com.platinum.core.diagnostics.DiagnosticSeverity.WARNING,
                        "dungeon-instances", com.platinum.core.diagnostics.DiagnosticPhase.RUNTIME,
                        "Staff dungeon orphan recovery did not complete.", failure);
            }
        }
    }

    private void handleRecovery(CommandSender sender, String[] args) {
        if (args.length >= 2 && java.util.Set.of("forge-review", "guildbank-review",
                "forge-refund-confirm", "guildbank-commit-confirm").contains(
                        args[1].toLowerCase(java.util.Locale.ROOT))) {
            handleRecoveryAction(sender, args, args[1].toLowerCase(java.util.Locale.ROOT));
            return;
        }
        if (!requireCapability(sender, "admin.panel")) return;
        if (args.length > 2) {
            sender.sendMessage(LEGACY_YELLOW + "Usage: /platinum recovery [all|forge|guildbank|marketplace] | forge-review <forge:id> <reason> | guildbank-review <guild-bank:id> <reason> | forge-refund-confirm <forge:id> <reason> | guildbank-commit-confirm <guild-bank:id> <reason>");
            return;
        }
        String scope = args.length == 2 ? args[1].toLowerCase(java.util.Locale.ROOT) : "all";
        if (!"all".equals(scope) && !"forge".equals(scope) && !"guildbank".equals(scope)
                && !"marketplace".equals(scope)) {
            sender.sendMessage(LEGACY_YELLOW + "Usage: /platinum recovery [all|forge|guildbank|marketplace]");
            return;
        }
        sender.sendMessage(LEGACY_GOLD + "Platinum Recovery Queue • Read only");
        if ("all".equals(scope) || "forge".equals(scope)) {
            try {
                var forgeTransactions = plugin.getForgeModule().transactions();
                if (!forgeTransactions.recoveryAvailable()) {
                    sender.sendMessage(LEGACY_RED + "Forge recovery journal is unavailable; paid upgrades are blocked.");
                } else {
                    var entries = forgeTransactions.recoveryEvidence();
                    sender.sendMessage(LEGACY_AQUA + "Forge unresolved: " + entries.size());
                    for (var evidence : entries) {
                        var entry = evidence.entry();
                        String debit = !evidence.receiptLookupSupported() ? "UNSUPPORTED"
                                : !evidence.receiptLookupCompleted() ? "LOOKUP FAILED"
                                : evidence.debitReceiptFound() ? "FOUND" : "NOT FOUND";
                        String refund = !evidence.receiptLookupSupported() ? "UNSUPPORTED"
                                : !evidence.receiptLookupCompleted() ? "LOOKUP FAILED"
                                : evidence.refundReceiptFound() ? "FOUND" : "NOT FOUND";
                        sender.sendMessage(LEGACY_WHITE + entry.status() + " • " + entry.transactionId()
                                + " • player=" + entry.playerId() + " • upgrade=" + entry.upgradeId()
                                + " • amount=" + entry.amount() + " • debit receipt=" + debit
                                + " • refund receipt=" + refund);
                    }
                    if (plugin.getAuditModule() != null) plugin.getAuditModule().audit().record(
                            sender.getName(), sender instanceof Player actor ? actor.getUniqueId() : null,
                            "recovery.queue.view", "forge", "SUCCESS", "unresolved=" + entries.size());
                }
            } catch (RuntimeException unavailable) {
                sender.sendMessage(LEGACY_RED + "Forge recovery journal is unavailable.");
            }
        }
        if ("all".equals(scope) || "guildbank".equals(scope)) {
            try {
                var guildBank = plugin.getMarketplaceModule().guildBank();
                if (!guildBank.journalAvailable()) {
                    sender.sendMessage(LEGACY_RED + "Guild Bank recovery journal is unavailable; transfers are disabled.");
                } else {
                    var entries = guildBank.recoveryEvidence();
                    sender.sendMessage(LEGACY_AQUA + "Guild Bank unresolved: " + entries.size());
                    for (var evidence : entries) {
                        var entry = evidence.request();
                        String receipt = !evidence.receiptLookupSupported() ? "UNSUPPORTED"
                                : !evidence.receiptLookupCompleted() ? "LOOKUP FAILED"
                                : evidence.transferReceiptFound() ? "FOUND" : "NOT FOUND";
                        sender.sendMessage(LEGACY_WHITE + entry.status() + " • " + entry.requestId()
                                + " • member=" + entry.memberId() + " • guild=" + entry.guildId()
                                + " • " + entry.action() + " " + entry.amount()
                                + " • exact transfer receipt=" + receipt);
                    }
                    if (plugin.getAuditModule() != null) plugin.getAuditModule().audit().record(
                            sender.getName(), sender instanceof Player actor ? actor.getUniqueId() : null,
                            "recovery.queue.view", "guild-bank", "SUCCESS", "unresolved=" + entries.size());
                }
            } catch (RuntimeException unavailable) {
                sender.sendMessage(LEGACY_RED + "Guild Bank recovery journal is unavailable.");
            }
        }
        if ("all".equals(scope) || "marketplace".equals(scope)) {
            try {
                var marketplace = plugin.getMarketplaceModule().service();
                var entries = marketplace.recoveryEvidence();
                sender.sendMessage(LEGACY_AQUA + "Marketplace SETTLING listings: " + entries.size());
                for (var evidence : entries) {
                    String receipt = !evidence.receiptLookupSupported() ? "UNSUPPORTED"
                            : !evidence.receiptLookupCompleted() ? "LOOKUP FAILED"
                            : evidence.paymentReceiptFound() ? "FOUND" : "NOT FOUND";
                    sender.sendMessage(LEGACY_WHITE + evidence.listingId()
                            + " • seller=" + evidence.seller() + " • buyer=" + evidence.buyer()
                            + " • gross=" + evidence.gross() + " • fee=" + evidence.fee()
                            + " • payment receipt=" + receipt
                            + " • transaction=" + evidence.transactionId());
                }
                if (plugin.getAuditModule() != null) plugin.getAuditModule().audit().record(
                        sender.getName(), sender instanceof Player actor ? actor.getUniqueId() : null,
                        "recovery.queue.view", "marketplace", "SUCCESS", "settling=" + entries.size());
            } catch (RuntimeException unavailable) {
                sender.sendMessage(LEGACY_RED + "Marketplace recovery journal is unavailable.");
            }
        }
        sender.sendMessage(LEGACY_GRAY + "This view does not retry, refund, clear or alter any transaction.");
    }

    /** Explicit staff actions may change only journal state after exact authorization/evidence checks. */
    private void handleRecoveryAction(CommandSender sender, String[] args, String action) {
        if (!requireCapability(sender, "admin.recovery.reconcile")) return;
        if (args.length < 4) {
            sender.sendMessage(LEGACY_YELLOW + "Usage: /platinum recovery "
                    + action + " <exact transaction ID> <reason (max 256 characters)>");
            return;
        }
        boolean forge = action.startsWith("forge-");
        String store = forge ? "forge" : "guildbank";
        String expectedNamespace = forge ? "forge" : "guild-bank";
        final com.platinum.core.transaction.TransactionId transactionId;
        try {
            transactionId = com.platinum.core.transaction.TransactionId.parse(args[2]);
        } catch (IllegalArgumentException invalid) {
            sender.sendMessage(LEGACY_RED + "That transaction ID is invalid.");
            return;
        }
        if (!expectedNamespace.equals(transactionId.namespace())) {
            sender.sendMessage(LEGACY_RED + "That ID belongs to a different transaction store.");
            return;
        }
        if (plugin.getAuditModule() == null) {
            sender.sendMessage(LEGACY_RED + "The audit service is unavailable; no recovery state was changed.");
            return;
        }
        String reason = String.join(" ", java.util.Arrays.copyOfRange(args, 3, args.length))
                .replaceAll("[\\p{Cntrl}]", " ").replaceAll("\\s+", " ").trim();
        if (reason.isBlank() || reason.length() > 256) {
            sender.sendMessage(LEGACY_RED + "Provide a non-empty review reason of at most 256 characters.");
            return;
        }

        boolean changed;
        String resultingStatus;
        try {
            changed = switch (action) {
                case "forge-review" -> plugin.getForgeModule().transactions().markManualReview(transactionId, reason);
                case "guildbank-review" -> plugin.getMarketplaceModule().guildBank().markManualReview(transactionId, reason);
                case "forge-refund-confirm" -> plugin.getForgeModule().transactions().confirmRefundReceipt(transactionId, reason);
                case "guildbank-commit-confirm" -> plugin.getMarketplaceModule().guildBank().confirmTransferReceipt(transactionId, reason);
                default -> false;
            };
            resultingStatus = switch (action) {
                case "forge-review", "guildbank-review" -> "MANUAL_REVIEW";
                case "forge-refund-confirm" -> "REFUNDED";
                case "guildbank-commit-confirm" -> "COMMITTED";
                default -> "UNCHANGED";
            };
        } catch (RuntimeException unavailable) {
            sender.sendMessage(LEGACY_RED + "The " + store + " recovery journal or receipt provider is unavailable; no review state was changed.");
            return;
        }
        if (!changed) {
            sender.sendMessage(LEGACY_YELLOW + "No eligible " + store
                    + " record was changed. Check its exact ID, current status and durable receipt evidence.");
            return;
        }

        sender.sendMessage(LEGACY_GREEN + "Recovery record reconciled to " + resultingStatus + ": " + transactionId);
        sender.sendMessage(LEGACY_GRAY + "Staff reason: " + reason);
        sender.sendMessage(LEGACY_GRAY + "This command did not issue a refund, repeat a transfer or change player inventory.");
        try {
            plugin.getAuditModule().audit().record(sender.getName(),
                    sender instanceof Player actor ? actor.getUniqueId() : null,
                    "recovery.staff." + action.replace('-', '_'), store, "SUCCESS",
                    transactionId + " | " + reason + " | status=" + resultingStatus);
        } catch (RuntimeException auditFailure) {
            sender.sendMessage(LEGACY_RED + "The recovery state was saved, but its audit event could not be recorded. Escalate this immediately.");
            plugin.getLogger().severe("[Recovery] Staff action persisted but audit recording failed for "
                    + transactionId + ": " + auditFailure.getMessage());
        }
    }

    private void handleRewardDiagnostics(CommandSender sender, String[] args) {
        if (!requireCapability(sender, "admin.rewards")) {
            return;
        }
        if (args.length != 1 && !(args.length == 3 && "inspect".equalsIgnoreCase(args[1]))) {
            sender.sendMessage(LEGACY_YELLOW + "Usage: /platinum rewards [inspect <transaction-id>]");
            return;
        }
        var rewards = plugin.getRewardsManager();
        if (rewards == null) {
            sender.sendMessage(LEGACY_RED + "Reward manager is unavailable.");
            return;
        }
        var ledger = rewards.ledger();
        sender.sendMessage(LEGACY_GOLD + "PlatinumBridge • Reward diagnostics");
        sender.sendMessage(LEGACY_GRAY + "Ledger: "
                + (ledger.isAvailable() ? LEGACY_GREEN + "available" : LEGACY_RED + "UNAVAILABLE")
                + LEGACY_GRAY + " | Transactions: " + ledger.size());
        var counts = ledger.stateCounts();
        sender.sendMessage(LEGACY_GRAY + "Started: " + counts.get(RewardTransactionLedger.State.STARTED)
                + " | Completed: " + counts.get(RewardTransactionLedger.State.COMPLETED)
                + " | Failed: " + counts.get(RewardTransactionLedger.State.FAILED));
        var providers = rewards.providerSnapshots();
        sender.sendMessage(LEGACY_GRAY + "Registered providers: " + providers.size());
        for (var provider : providers) {
            sender.sendMessage(LEGACY_YELLOW + "• " + provider.id()
                    + LEGACY_DARK_GRAY + " (" + provider.implementation() + ")");
            sender.sendMessage(LEGACY_GRAY + "  Calls " + provider.invocations()
                    + " | Eligible " + provider.eligible() + " | Success " + provider.successes()
                    + " | Failures " + provider.failures() + " | Last: " + provider.lastOutcome());
            if (!provider.lastError().isBlank()) {
                sender.sendMessage(LEGACY_RED + "  Last error: " + provider.lastError());
            }
        }
        if (providers.isEmpty()) sender.sendMessage(LEGACY_RED + "No reward providers registered.");
        sender.sendMessage(LEGACY_GRAY + "STARTED/FAILED entries are not replayed automatically.");
        if (args.length == 3) {
            try {
                RewardTransactionLedger.State state = ledger.state(args[2]);
                sender.sendMessage(LEGACY_GOLD + "Transaction " + args[2] + ": "
                        + (state == null ? LEGACY_GRAY + "NOT FOUND" : LEGACY_YELLOW + state.name()));
            } catch (IllegalArgumentException invalid) {
                sender.sendMessage(LEGACY_RED + "Invalid transaction ID.");
            }
        }
    }

    private void handleDeveloperSetting(CommandSender sender, String[] args) {
        if (!requireCapability(sender, "developer.settings")) {
            return;
        }
        if (args.length != 3) {
            sender.sendMessage(LEGACY_YELLOW + "Usage: /platinum setting <setting-id> <value>");
            sender.sendMessage(LEGACY_GRAY + "Example: /platinum setting movement.air-dash.multiplier 1.8");
            return;
        }
        double value;
        try {
            value = Double.parseDouble(args[2]);
            if (!Double.isFinite(value)) throw new NumberFormatException();
        } catch (NumberFormatException invalid) {
            sender.sendMessage(LEGACY_RED + "Enter a valid finite number.");
            return;
        }
        try {
            DeveloperSettingsService.ChangeResult result =
                    plugin.getAdminModule().developerSettings().request(sender, args[1], value);
            switch (result) {
                case CONFIRMATION_REQUIRED -> sender.sendMessage(LEGACY_YELLOW
                        + "Change staged for 30 seconds. Run /platinum confirm to apply or /platinum cancel to discard.");
                case APPLIED -> sender.sendMessage(LEGACY_GREEN + "Developer setting applied.");
                case DENIED -> sender.sendMessage(LEGACY_RED + "Permission denied.");
                case INVALID -> sender.sendMessage(LEGACY_RED + "Unknown setting or value outside its allowed range.");
                case FAILED -> sender.sendMessage(LEGACY_RED + "Setting could not be applied; check the server log.");
                case NO_PENDING_CHANGE -> sender.sendMessage(LEGACY_RED + "No pending change.");
            }
        } catch (IllegalStateException unavailable) {
            sender.sendMessage(LEGACY_RED + "Developer settings are currently unavailable.");
        }
    }

    private void handleProgressCommand(CommandSender sender, String[] args) {
        if (args.length > 2) {
            sender.sendMessage(LEGACY_YELLOW + "Usage: /platinum progress [online-player]");
            return;
        }
        Player target;
        if (args.length == 2) {
            if (!requireCapability(sender, "admin.progression.inspect")) {
                return;
            }
            target = Bukkit.getPlayerExact(args[1]);
        } else if (sender instanceof Player player) {
            target = player;
        } else {
            sender.sendMessage(LEGACY_YELLOW + "Usage: /platinum progress <online-player>");
            return;
        }
        if (target == null) {
            sender.sendMessage(LEGACY_RED + "That player must be online.");
            return;
        }
        try {
            PlayerProfile profile = plugin.getPlayerProfileModule().profiles()
                    .get(target.getUniqueId()).orElse(null);
            if (profile == null) {
                sender.sendMessage(LEGACY_RED + "The player's Platinum profile is not loaded.");
                return;
            }
            ProgressionService.ProgressSnapshot progress =
                    plugin.getProgressionService().snapshot(profile);
            sender.sendMessage(LEGACY_GOLD + "Platinum Progress • " + target.getName());
            sender.sendMessage(LEGACY_YELLOW + "Level " + progress.level()
                    + LEGACY_GRAY + "  |  Total XP: "
                    + String.format(java.util.Locale.US, "%,d", progress.totalExperience()));
            if (progress.maximumLevelReached()) {
                sender.sendMessage(LEGACY_GREEN + "Maximum Platinum level reached.");
                return;
            }
            long required = progress.nextLevelThreshold() - progress.currentLevelThreshold();
            int filled = (int) Math.round(progress.percentComplete() / 5.0D);
            filled = Math.max(0, Math.min(20, filled));
            String bar = LEGACY_GREEN + "■".repeat(filled)
                    + LEGACY_DARK_GRAY + "■".repeat(20 - filled);
            sender.sendMessage(bar + LEGACY_YELLOW + " "
                    + String.format(java.util.Locale.US, "%.1f%%", progress.percentComplete()));
            sender.sendMessage(LEGACY_GRAY + String.format(java.util.Locale.US, "%,d / %,d XP",
                    progress.experienceIntoLevel(), required)
                    + "  •  " + String.format(java.util.Locale.US, "%,d XP to Level %d",
                    progress.experienceRemaining(), progress.level() + 1));
        } catch (RuntimeException failure) {
            sender.sendMessage(LEGACY_RED + "Could not read Platinum progression right now.");
            plugin.getLogger().warning("Progress display failed: " + failure.getMessage());
        }
    }

    private void handleExperienceCommand(CommandSender sender, String[] args) {
        if (!requireCapability(sender, "admin.progression.manage")) {
            return;
        }
        if (args.length != 4) {
            sender.sendMessage(LEGACY_YELLOW + "Usage: /platinum xp <online-player> <add|set> <amount>");
            return;
        }
        Player target = Bukkit.getPlayerExact(args[1]);
        if (target == null) {
            sender.sendMessage(LEGACY_RED + "That player must be online.");
            return;
        }
        long amount;
        try {
            amount = Long.parseLong(args[3]);
            if (amount < 0 || amount > 1_000_000_000_000L) throw new NumberFormatException();
        } catch (NumberFormatException invalid) {
            sender.sendMessage(LEGACY_RED + "Enter a whole XP amount between 0 and 1,000,000,000,000.");
            return;
        }
        try {
            var profiles = plugin.getPlayerProfileModule().profiles();
            PlayerProfile profile = profiles.get(target.getUniqueId()).orElse(null);
            if (profile == null) {
                sender.sendMessage(LEGACY_RED + "The player's Platinum profile is not loaded.");
                return;
            }
            long before = profile.experience();
            ProgressionService progression = plugin.getProgressionService();
            if ("add".equalsIgnoreCase(args[2])) {
                progression.addExperience(profile, amount);
            } else if ("set".equalsIgnoreCase(args[2])) {
                progression.setExperience(profile, amount);
            } else {
                sender.sendMessage(LEGACY_YELLOW + "Mode must be add or set.");
                return;
            }
            long after = profile.experience();
            int resultingLevel = profile.level();
            try {
                profiles.save(target.getUniqueId());
            } catch (Exception saveFailure) {
                progression.setExperience(profile, before);
                throw saveFailure;
            }
            recordCommittedAdminMutation(sender, "admin.profile.xp", target.getUniqueId(),
                    "mode=" + args[2].toLowerCase(java.util.Locale.ROOT)
                            + ", before=" + before + ", after=" + after + ", level=" + resultingLevel);
            sender.sendMessage(LEGACY_GREEN + "Updated " + target.getName()
                    + "'s Platinum XP: " + before + " -> " + after + " (Level " + resultingLevel + ").");
            target.sendMessage(LEGACY_YELLOW + "Your Platinum XP and level were updated by staff.");
        } catch (ArithmeticException overflow) {
            sender.sendMessage(LEGACY_RED + "That XP adjustment would exceed the supported limit.");
        } catch (Exception failure) {
            sender.sendMessage(LEGACY_RED + "Could not save the XP change. Check the server log.");
            plugin.getLogger().severe("XP adjustment failed for " + target.getUniqueId()
                    + ": " + failure.getMessage());
        }
    }

    private void handleLevelCommand(CommandSender sender, String[] args) {
        if (!requireCapability(sender, "admin.progression.manage")) {
            return;
        }
        int maximumLevel = plugin.getProgressionService().maximumLevel();
        if (args.length != 4 || !"set".equalsIgnoreCase(args[2])) {
            sender.sendMessage(LEGACY_YELLOW + "Usage: /platinum level <online-player> set <1-" + maximumLevel + ">");
            return;
        }
        Player target = Bukkit.getPlayerExact(args[1]);
        if (target == null) {
            sender.sendMessage(LEGACY_RED + "That player must be online.");
            return;
        }
        try {
            int level = Integer.parseInt(args[3]);
            if (level < 1 || level > maximumLevel) throw new NumberFormatException();
            var profiles = plugin.getPlayerProfileModule().profiles();
            PlayerProfile profile = profiles.get(target.getUniqueId()).orElse(null);
            if (profile == null) {
                sender.sendMessage(LEGACY_RED + "The player's Platinum profile is not loaded.");
                return;
            }
            int beforeLevel = profile.level();
            long beforeExperience = profile.experience();
            plugin.getProgressionService().setLevel(profile, level);
            try {
                profiles.save(target.getUniqueId());
            } catch (Exception saveFailure) {
                plugin.getProgressionService().setExperience(profile, beforeExperience);
                throw saveFailure;
            }
            recordCommittedAdminMutation(sender, "admin.profile.level", target.getUniqueId(),
                    "before_level=" + beforeLevel + ", after_level=" + level
                            + ", resulting_xp=" + profile.experience());
            sender.sendMessage(LEGACY_GREEN + "Set " + target.getName() + "'s Platinum level to "
                    + level + " (XP: " + profile.experience() + ").");
        } catch (NumberFormatException invalid) {
            sender.sendMessage(LEGACY_RED + "Level must be a whole number from 1 to " + maximumLevel + ".");
        } catch (Exception failure) {
            sender.sendMessage(LEGACY_RED + "Could not save the level change. Check the server log.");
            plugin.getLogger().severe("Level adjustment failed: " + failure.getMessage());
        }
    }

    private void handleAbilitiesList(CommandSender sender, String[] args) {
        if (args.length > 2) {
            sender.sendMessage(LEGACY_YELLOW + "Usage: /platinum abilities [online-player]");
            return;
        }
        Player target;
        if (args.length == 2) {
            if (!requireCapability(sender, "admin.abilities.inspect")) {
                return;
            }
            target = Bukkit.getPlayerExact(args[1]);
        } else if (sender instanceof Player player) {
            target = player;
        } else {
            sender.sendMessage(LEGACY_YELLOW + "Usage: /platinum abilities <online-player>");
            return;
        }
        if (target == null) {
            sender.sendMessage(LEGACY_RED + "That player must be online.");
            return;
        }
        try {
            PlayerProfile profile = plugin.getPlayerProfileModule().profiles()
                    .get(target.getUniqueId()).orElse(null);
            if (profile == null) {
                sender.sendMessage(LEGACY_RED + "The player's Platinum profile is not loaded.");
                return;
            }
            var definitions = plugin.getAbilityModule().service().definitions();
            var unlockRules = plugin.getProgressionUnlockService().configuredUnlocks();
            sender.sendMessage(LEGACY_GOLD + "Platinum Abilities • " + target.getName());
            if (definitions.isEmpty()) {
                sender.sendMessage(LEGACY_GRAY + "No abilities are currently registered.");
                return;
            }
            for (String abilityId : definitions.keySet()) {
                Integer requiredLevel = unlockRules.get(abilityId);
                if (requiredLevel != null && !profile.hasAbility(abilityId)) {
                    sender.sendMessage(LEGACY_RED + "LOCKED " + LEGACY_GRAY + abilityId
                            + LEGACY_DARK_GRAY + " • Requires level " + requiredLevel);
                } else if (profile.hasAbility(abilityId) || requiredLevel == null) {
                    sender.sendMessage(LEGACY_GREEN + "AVAILABLE " + LEGACY_GRAY + abilityId);
                } else {
                    sender.sendMessage(LEGACY_GRAY + "UNAVAILABLE " + abilityId);
                }
            }
        } catch (RuntimeException unavailable) {
            sender.sendMessage(LEGACY_RED + "The ability system is currently unavailable.");
            plugin.getLogger().warning("Ability list failed: " + unavailable.getMessage());
        }
    }

    private void handleAbilityCommand(CommandSender sender, String[] args) {
        if (!requireCapability(sender, "admin.abilities.manage")) {
            return;
        }
        if (args.length != 4 || !("unlock".equalsIgnoreCase(args[2]) || "revoke".equalsIgnoreCase(args[2]))) {
            sender.sendMessage(LEGACY_YELLOW + "Usage: /platinum ability <online-player> <unlock|revoke> <ability-id>");
            return;
        }
        Player target = Bukkit.getPlayerExact(args[1]);
        if (target == null) {
            sender.sendMessage(LEGACY_RED + "That player must be online.");
            return;
        }
        try {
            String abilityId = args[3].trim().toLowerCase(java.util.Locale.ROOT);
            if (!abilityId.matches("[a-z0-9][a-z0-9._-]{0,63}")) {
                sender.sendMessage(LEGACY_RED + "Use a valid ability ID (letters, numbers, dot, underscore or hyphen).");
                return;
            }
            var profiles = plugin.getPlayerProfileModule().profiles();
            PlayerProfile profile = profiles.get(target.getUniqueId()).orElse(null);
            if (profile == null) {
                sender.sendMessage(LEGACY_RED + "The player's Platinum profile is not loaded.");
                return;
            }
            boolean unlock = "unlock".equalsIgnoreCase(args[2]);
            boolean already = profile.hasAbility(abilityId);
            if (already == unlock) {
                sender.sendMessage(LEGACY_YELLOW + "That ability is already " + (unlock ? "unlocked." : "locked."));
                return;
            }
            boolean wasExplicitlyLocked = profile.isAbilityLocked(abilityId);
            if (unlock) profile.unlockAbility(abilityId); else profile.lockAbility(abilityId);
            try {
                profiles.save(target.getUniqueId());
            } catch (Exception saveFailure) {
                if (unlock) {
                    profile.removeAbilityUnlock(abilityId);
                    if (wasExplicitlyLocked) profile.lockAbility(abilityId);
                } else {
                    profile.unlockAbility(abilityId);
                }
                throw saveFailure;
            }
            recordCommittedAdminMutation(sender,
                    unlock ? "admin.profile.ability_unlock" : "admin.profile.ability_revoke",
                    target.getUniqueId(), "ability=" + abilityId);
            sender.sendMessage(LEGACY_GREEN + (unlock ? "Unlocked " : "Revoked ") + abilityId
                    + (unlock ? " for " : " from ") + target.getName() + ".");
        } catch (Exception failure) {
            sender.sendMessage(LEGACY_RED + "Could not save the ability change. Check the server log.");
            plugin.getLogger().severe("Ability adjustment failed: " + failure.getMessage());
        }
    }

    private boolean requireAdminPanel(Player player) {
        if (requireCapability(player, "admin.panel")) return true;
        player.closeInventory();
        return false;
    }

    private void openMain(Player player) {
        if (!requireAdminPanel(player)) return;
        Inventory inventory = inventory(27, "PlatinumBridge", "main");
        inventory.setItem(11, item(Material.COMPASS, LEGACY_AQUA + "Admin Mode",
                "Server overview and administration tools."));
        inventory.setItem(15, item(Material.REDSTONE, LEGACY_LIGHT_PURPLE + "Developer Mode",
                "Validated technical settings and diagnostics.",
                plugin.getCapabilityService().allows(player, "developer.tools") ? "Access available" : "Requires platinum.developer"));
        inventory.setItem(22, item(Material.BARRIER, LEGACY_GRAY + "Close", "Close this panel."));
        player.openInventory(inventory);
    }

    private void openAdmin(Player player) {
        if (!requireAdminPanel(player)) return;
        Inventory inventory = inventory(27, "PlatinumBridge • Admin", "admin");
        inventory.setItem(10, item(Material.BOOK, LEGACY_AQUA + "Module foundation",
                "Profiles, abilities, combat, items, UI, audit, economy and admin."));
        inventory.setItem(13, item(Material.GOLD_INGOT, LEGACY_GOLD + "Economy gateway",
                "Native Platinum balances are stored in the plugin data folder.",
                "Legacy balances are not imported automatically."));
        inventory.setItem(15, item(Material.PLAYER_HEAD, LEGACY_AQUA + "Online players",
                "Inspect loaded Platinum profiles."));
        inventory.setItem(16, item(Material.SHIELD, LEGACY_GREEN + "Safety",
                "Existing mechanics and external providers remain active.",
                "No live configuration is changed by this panel."));
        inventory.setItem(22, item(Material.ARROW, LEGACY_YELLOW + "Back", "Return to the main panel."));
        player.openInventory(inventory);
    }

    private void openDeveloper(Player player) {
        if (!requireCapability(player, "developer.tools")) {
            return;
        }
        Inventory inventory = inventory(54, "PlatinumBridge • Developer", "developer");
        Map<String, String> settings;
        try {
            settings = plugin.getAdminModule().developerSettings().descriptions();
        } catch (IllegalStateException unavailable) {
            player.closeInventory();
            player.sendMessage(LEGACY_RED + "Developer settings are currently unavailable.");
            return;
        }
        inventory.setItem(4, item(Material.REDSTONE_TORCH, LEGACY_LIGHT_PURPLE + "Developer Mode",
                "Only code-registered settings can be changed.",
                "Sensitive settings require /platinum confirm."));
        int slot = 10;
        for (Map.Entry<String, String> setting : settings.entrySet()) {
            if (slot >= 44) break;
            inventory.setItem(slot++, item(Material.PAPER, LEGACY_WHITE + setting.getKey(),
                    setting.getValue()));
        }
        if (settings.isEmpty()) {
            inventory.setItem(22, item(Material.GRAY_DYE, LEGACY_GRAY + "No settings registered yet",
                    "The validated settings service is ready.",
                    "Gameplay controls will appear here when registered."));
        }
        inventory.setItem(49, item(Material.ARROW, LEGACY_YELLOW + "Back", "Return to the main panel."));
        player.openInventory(inventory);
    }

    @EventHandler
    public void onInventoryClick(InventoryClickEvent event) {
        if (!(event.getWhoClicked() instanceof Player player)
                || !(event.getView().getTopInventory().getHolder() instanceof PanelHolder holder)) {
            return;
        }
        event.setCancelled(true);
        if (event.getClickedInventory() != event.getView().getTopInventory()) return;
        if (java.util.Set.of("main", "admin", "players", "profile").contains(holder.page)
                && !plugin.getCapabilityService().allows(player, "admin.panel")) {
            player.closeInventory();
            player.sendMessage(LEGACY_RED + "You don't have permission to do that.");
            return;
        }
        if ("developer".equals(holder.page)
                && !plugin.getCapabilityService().allows(player, "developer.tools")) {
            player.closeInventory();
            player.sendMessage(LEGACY_RED + "You don't have permission to do that.");
            return;
        }
        int slot = event.getRawSlot();
        switch (holder.page) {
            case "main" -> {
                if (slot == 11) openAdmin(player);
                else if (slot == 15) openDeveloper(player);
                else if (slot == 22) player.closeInventory();
            }
            case "admin", "developer" -> {
                if (holder.page.equals("admin") && slot == 15) openPlayers(player, 0);
                else if (slot == (holder.page.equals("admin") ? 22 : 49)) openMain(player);
            }
            case "players" -> {
                if (slot == 49) openAdmin(player);
                else if (slot == 45 && holder.pageIndex > 0) openPlayers(player, holder.pageIndex - 1);
                else if (slot == 53) openPlayers(player, holder.pageIndex + 1);
                else if (slot >= 0 && slot < 36) {
                    ItemStack clicked = event.getCurrentItem();
                    if (clicked != null && clicked.getType() == Material.PLAYER_HEAD
                            && clicked.hasItemMeta() && clicked.getItemMeta().hasDisplayName()) {
                        String playerName = plainText(clicked.getItemMeta().customName());
                        Player target = Bukkit.getPlayerExact(playerName);
                        if (target != null) openPlayerProfile(player, target);
                    }
                }
            }
            case "profile" -> {
                if (slot == 49) openPlayers(player, 0);
            }
            default -> player.closeInventory();
        }
    }


    private void openPlayers(Player viewer, int page) {
        Inventory inventory = Bukkit.createInventory(new PanelHolder("players", Math.max(0, page)),
                54, Component.text("PlatinumBridge • Online Players"));
        List<Player> online = new ArrayList<>(Bukkit.getOnlinePlayers());
        online.sort(java.util.Comparator.comparing(Player::getName, String.CASE_INSENSITIVE_ORDER));
        int start = Math.max(0, page) * 36;
        for (int index = start; index < Math.min(online.size(), start + 36); index++) {
            Player target = online.get(index);
            inventory.setItem(index - start, item(Material.PLAYER_HEAD, LEGACY_AQUA + target.getName(),
                    "Click to inspect Platinum profile.", "UUID: " + target.getUniqueId()));
        }
        if (online.isEmpty()) inventory.setItem(22, item(Material.GRAY_DYE, LEGACY_GRAY + "No players online"));
        if (page > 0) inventory.setItem(45, item(Material.ARROW, LEGACY_YELLOW + "Previous page"));
        if (start + 36 < online.size()) inventory.setItem(53, item(Material.ARROW, LEGACY_YELLOW + "Next page"));
        inventory.setItem(49, item(Material.ARROW, LEGACY_YELLOW + "Back", "Return to Admin Mode."));
        viewer.openInventory(inventory);
    }

    private void openPlayerProfile(Player viewer, Player target) {
        Inventory inventory = inventory(54, "PlatinumBridge • " + target.getName(), "profile");
        PlayerProfile profile = null;
        try {
            profile = plugin.getPlayerProfileModule().profiles().get(target.getUniqueId()).orElse(null);
        } catch (IllegalStateException unavailable) {
            viewer.sendMessage(LEGACY_RED + "Player profile service is unavailable.");
            return;
        }
        inventory.setItem(4, item(Material.PLAYER_HEAD, LEGACY_AQUA + target.getName(),
                "UUID: " + target.getUniqueId(), "Online: " + target.isOnline()));
        if (profile == null) {
            inventory.setItem(22, item(Material.BARRIER, LEGACY_RED + "Profile not loaded",
                    "No profile values are displayed until loading succeeds."));
        } else {
            inventory.setItem(20, item(Material.EXPERIENCE_BOTTLE, LEGACY_GREEN + "Platinum XP",
                    "XP: " + profile.experience(), "Level: " + profile.level()));
            inventory.setItem(24, item(Material.ENCHANTED_BOOK, LEGACY_LIGHT_PURPLE + "Unlocked abilities",
                    profile.unlockedAbilities().isEmpty() ? "None unlocked"
                            : String.join(", ", profile.unlockedAbilities())));
            inventory.setItem(31, item(Material.PAPER, LEGACY_YELLOW + "Profile statistics",
                    "Tracked stats: " + profile.statistics().size(),
                    "Values are Platinum-owned only."));
        }
        inventory.setItem(49, item(Material.ARROW, LEGACY_YELLOW + "Back", "Return to online players."));
        viewer.openInventory(inventory);
    }

    private Inventory inventory(int size, String title, String page) {
        return Bukkit.createInventory(new PanelHolder(page, 0), size,
                LegacyComponentSerializer.legacySection().deserialize(title));
    }

    private static ItemStack item(Material material, String name, String... lore) {
        ItemStack stack = new ItemStack(material);
        ItemMeta meta = stack.getItemMeta();
        LegacyComponentSerializer legacy = LegacyComponentSerializer.legacySection();
        meta.customName(legacy.deserialize(name));
        List<Component> lines = new ArrayList<>();
        for (String line : lore) lines.add(legacy.deserialize(LEGACY_GRAY + line));
        meta.lore(lines);
        stack.setItemMeta(meta);
        return stack;
    }

    private static final class PanelHolder implements InventoryHolder {
        private final String page;
        private final int pageIndex;
        private PanelHolder(String page, int pageIndex) {
            this.page = page;
            this.pageIndex = pageIndex;
        }
        @Override public Inventory getInventory() { return null; }
    }
}
