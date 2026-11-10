package com.platinum.command;

import com.platinum.Platinum;
import com.platinum.core.admin.DeveloperSettingsService;
import com.platinum.core.profile.PlayerProfile;
import com.platinum.core.profile.ProgressionService;
import com.platinum.manager.RewardTransactionLedger;
import com.platinum.menu.PlatinumMenu;
import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.Material;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.bukkit.permissions.PermissionAttachment;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * First usable in-game entry point for Platinum's Admin and Developer control
 * surfaces. Actions are permission-gated and only expose registered services.
 */
public final class PlatinumCommand implements CommandExecutor, Listener {

    private final Platinum plugin;
    private final Map<java.util.UUID, PermissionAttachment> vipAttachments = new java.util.HashMap<>();

    public PlatinumCommand(Platinum plugin) {
        this.plugin = plugin;
        Bukkit.getOnlinePlayers().forEach(this::applyVipPermission);
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        // The root command is the ordinary player entry point. Administration
        // remains available only through the explicitly permission-gated
        // /platinum admin subcommand.
        if (args.length == 1 && "help".equalsIgnoreCase(args[0])) {
            sender.sendMessage(ChatColor.LIGHT_PURPLE + "Platinum Player Commands");
            sender.sendMessage(ChatColor.YELLOW + "/menu " + ChatColor.GRAY + "Open the player menu");
            sender.sendMessage(ChatColor.YELLOW + "/platinum " + ChatColor.GRAY + "Open the player menu");
            sender.sendMessage(ChatColor.YELLOW + "/platinum balance [history] " + ChatColor.GRAY + "View your balance and recent transactions");
            sender.sendMessage(ChatColor.YELLOW + "/platinum pay <player> <amount> " + ChatColor.GRAY + "Send money");
            sender.sendMessage(ChatColor.YELLOW + "/platinum progress " + ChatColor.GRAY + "View your progression");
            sender.sendMessage(ChatColor.YELLOW + "/platinum skills " + ChatColor.GRAY + "View your skills");
            sender.sendMessage(ChatColor.YELLOW + "/platinum abilities " + ChatColor.GRAY + "List available abilities");
            sender.sendMessage(ChatColor.YELLOW + "/platinum vip grant|revoke|list " + ChatColor.GRAY + "Staff-only VIP management");
            sender.sendMessage(ChatColor.YELLOW + "/platinum spawn scan [radius] " + ChatColor.GRAY + "Staff-only nearest-village spawn setup");
            sender.sendMessage(ChatColor.YELLOW + "/platinum survival status|water|shelter " + ChatColor.GRAY + "View survival information");
            sender.sendMessage(ChatColor.YELLOW + "/platinum event nearby|claim <id> " + ChatColor.GRAY + "Check nearby events or claim an eligible reward");
            sender.sendMessage(ChatColor.YELLOW + "/platinum market help " + ChatColor.GRAY + "Player marketplace commands");
            sender.sendMessage(ChatColor.YELLOW + "/platinum guildbank help " + ChatColor.GRAY + "Guild bank commands");
            sender.sendMessage(ChatColor.YELLOW + "/platinum trade help " + ChatColor.GRAY + "Player trading status and commands");
            sender.sendMessage(ChatColor.DARK_GRAY + "Staff only: /platinum admin and /platinum moderate help");
            return true;
        }
        if (args.length > 0 && "vip".equalsIgnoreCase(args[0])) {
            handleVip(sender, args);
            return true;
        }
        if (args.length > 0 && "admin".equalsIgnoreCase(args[0])) {
            if (!(sender instanceof Player admin)) {
                sender.sendMessage("The Platinum admin panel can only be opened in-game.");
                return true;
            }
            if (!requireCapability(admin, "admin.panel")) return true;
            if (args.length > 1) {
                admin.sendMessage(ChatColor.YELLOW + "Usage: /platinum admin");
                return true;
            }
            openMain(admin);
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
        if (args.length > 0 && "spawn".equalsIgnoreCase(args[0])) {
            handleSpawn(sender, args);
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
        if (args.length > 0 && "health".equalsIgnoreCase(args[0])) {
            handleHealthDiagnostics(sender);
            return true;
        }
        if (args.length > 0 && "platform".equalsIgnoreCase(args[0])) {
            handlePlatformDiagnostics(sender);
            return true;
        }
        if (args.length > 0 && "modules".equalsIgnoreCase(args[0])) {
            handleModuleDiagnostics(sender);
            return true;
        }
        if (args.length > 0 && "diagnostics".equalsIgnoreCase(args[0])) {
            handleDiagnostics(sender, args);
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
        if (args.length > 0 && "sleeves".equalsIgnoreCase(args[0])) {
            handleSleeveCommand(sender, args);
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
                sender.sendMessage(ChatColor.RED + "Only a player can confirm a pending setting change.");
                return true;
            }
            try {
                if ("cancel".equalsIgnoreCase(args[0])) {
                    plugin.getAdminModule().developerSettings().cancel(player);
                    player.sendMessage(ChatColor.GREEN + "Pending developer change cancelled.");
                } else {
                    DeveloperSettingsService.ChangeResult result =
                            plugin.getAdminModule().developerSettings().confirm(player);
                    player.sendMessage(ChatColor.YELLOW + "Developer change: " + result.name());
                }
            } catch (IllegalStateException unavailable) {
                player.sendMessage(ChatColor.RED + "Developer settings are currently unavailable.");
            }
            return true;
        }
        if (!(sender instanceof Player player)) {
            sender.sendMessage("Use /menu in-game to open the Platinum player menu.");
            return true;
        }
        if (args.length == 0) {
            player.performCommand("menu");
            return true;
        }
        player.sendMessage(ChatColor.YELLOW + "Unknown Platinum command. Use /platinum help or /menu.");
        return true;
    }


    private void handleModeration(CommandSender sender,String[] args){
        if(!(sender instanceof Player moderator)){sender.sendMessage(ChatColor.RED+"Moderation actions must be performed in-game by an authorised staff member.");return;}
        if(args.length<2||"help".equalsIgnoreCase(args[1])){
            sender.sendMessage(ChatColor.GOLD+"Platinum Moderator Tools");
            sender.sendMessage(ChatColor.YELLOW+"/platinum moderate warn <online-player> <reason>");
            sender.sendMessage(ChatColor.YELLOW+"/platinum moderate mute <online-player> <minutes> <reason>");
            sender.sendMessage(ChatColor.YELLOW+"/platinum moderate unmute <player-name>");
            sender.sendMessage(ChatColor.YELLOW+"/platinum moderate kick <online-player> <reason>");
            sender.sendMessage(ChatColor.YELLOW+"/platinum moderate tempban <online-player> <hours> <reason>");
            sender.sendMessage(ChatColor.YELLOW+"/platinum moderate unban <player-name>");
            sender.sendMessage(ChatColor.GRAY+"Each action requires its own moderator permission and a 10-300 character reason.");
            return;
        }
        if(!plugin.getConfig().getBoolean("core.community.enabled",true)
                ||!plugin.getConfig().getBoolean("core.community.moderation.enabled",true)
                ||plugin.getModuleRegistry().stateOf("community")!=com.platinum.core.module.ModuleState.ENABLED){
            moderator.sendMessage(ChatColor.RED+"Community moderation is unavailable.");return;
        }
        String action=args[1].toLowerCase(java.util.Locale.ROOT);
        var service=plugin.getCommunityModule().service();boolean success=false;
        switch(action){
            case "warn","kick" -> {
                String capability=action.equals("warn")?"moderator.players.warn":"moderator.players.kick";
                if(!requireModerationCapability(moderator,capability))return;
                if(args.length<4){moderator.sendMessage(ChatColor.YELLOW+"/platinum moderate "+action+" <online-player> <reason>");return;}
                Player target=Bukkit.getPlayerExact(args[2]);
                if(target==null){moderator.sendMessage(ChatColor.RED+"That player must be online.");return;}
                String reason=String.join(" ",java.util.Arrays.copyOfRange(args,3,args.length));
                success=action.equals("warn")?service.warn(moderator,target,reason):service.kick(moderator,target,reason);
            }
            case "mute" -> {
                if(!requireModerationCapability(moderator,"moderator.players.mute"))return;
                if(args.length<5){moderator.sendMessage(ChatColor.YELLOW+"/platinum moderate mute <online-player> <minutes> <reason>");return;}
                Player target=Bukkit.getPlayerExact(args[2]);if(target==null){moderator.sendMessage(ChatColor.RED+"That player must be online.");return;}
                long minutes;try{minutes=Long.parseLong(args[3]);}catch(NumberFormatException invalid){moderator.sendMessage(ChatColor.RED+"Enter a whole number of minutes (1-10080).");return;}
                String reason=String.join(" ",java.util.Arrays.copyOfRange(args,4,args.length));
                success=service.mute(moderator,target,minutes,reason);
            }
            case "unmute" -> {
                if(!requireModerationCapability(moderator,"moderator.players.mute"))return;
                if(args.length!=3){moderator.sendMessage(ChatColor.YELLOW+"/platinum moderate unmute <player-name>");return;}
                success=service.unmute(moderator,args[2]);
            }
            case "tempban" -> {
                if(!requireModerationCapability(moderator,"moderator.players.tempban"))return;
                if(args.length<5){moderator.sendMessage(ChatColor.YELLOW+"/platinum moderate tempban <online-player> <hours> <reason>");return;}
                long hours;try{hours=Long.parseLong(args[3]);}catch(NumberFormatException invalid){moderator.sendMessage(ChatColor.RED+"Enter a whole number of hours (1-720).");return;}
                String reason=String.join(" ",java.util.Arrays.copyOfRange(args,4,args.length));
                success=service.tempBan(moderator,args[2],hours,reason);
            }
            case "unban" -> {
                if(!requireModerationCapability(moderator,"moderator.players.tempban"))return;
                if(args.length!=3){moderator.sendMessage(ChatColor.YELLOW+"/platinum moderate unban <player-name>");return;}
                success=service.unban(moderator,args[2]);
            }
            default -> {moderator.sendMessage(ChatColor.RED+"Unknown moderation action. Use /platinum moderate help.");return;}
        }
        if(!success)moderator.sendMessage(ChatColor.RED+"Moderation action was not completed. Check permissions, target, reason length and duration.");
    }

    private void handleSpawn(CommandSender sender, String[] args) {
        if (!requireCapability(sender, "developer.spawn.edit")) return;
        if (args.length < 2 || args.length > 3 || !"scan".equalsIgnoreCase(args[1])) {
            sender.sendMessage(ChatColor.YELLOW + "Usage: /platinum spawn scan [radius-in-chunks]");
            return;
        }
        int radius = plugin.getConfig().getInt("core.spawn-village.scan-radius-chunks", 512);
        if (args.length == 3) {
            try {
                radius = Integer.parseInt(args[2]);
                if (radius < 16 || radius > 1024) throw new NumberFormatException();
            } catch (NumberFormatException invalid) {
                sender.sendMessage(ChatColor.RED + "Radius must be between 16 and 1024 chunks.");
                return;
            }
        }
        if (Bukkit.getWorlds().isEmpty() || plugin.getSpawnVillageModule() == null) {
            sender.sendMessage(ChatColor.RED + "No world or Spawn Village service is available.");
            return;
        }
        var world = Bukkit.getWorlds().get(0);
        try {
            var result = plugin.getSpawnVillageModule().service()
                    .scanNearestVillageAndSetSpawn(world, radius);
            sender.sendMessage((result.success() ? ChatColor.GREEN : ChatColor.RED) + result.message());
        } catch (RuntimeException failure) {
            sender.sendMessage(ChatColor.RED + "Village scanning failed safely; existing spawn settings were kept.");
            plugin.getLogger().warning("[SpawnVillage] Nearest-village scan failed: " + failure.getMessage());
        }
    }

    private void handleSurvival(CommandSender sender, String[] args) {
        if (args.length == 2 && "water".equalsIgnoreCase(args[1])) {
            if (!(sender instanceof Player player)) {
                sender.sendMessage(ChatColor.YELLOW + "Water assessment is only available in-game.");
                return;
            }
            var survival = plugin.getSurvivalModule();
            if (survival == null) {
                player.sendMessage(ChatColor.RED + "Survival services are unavailable.");
                return;
            }
            var water = survival.assessNearbyWater(player);
            if (!water.sourceFound()) {
                player.sendMessage(ChatColor.GRAY + "No natural source water found within six blocks in loaded chunks.");
            } else if (water.safe()) {
                player.sendMessage(ChatColor.GREEN + "Nearby water source is lower-risk (" + water.biome() + ").");
            } else {
                player.sendMessage(ChatColor.RED + "Nearby water may be contaminated (" + water.biome() + "). Filter or boil before drinking.");
            }
            return;
        }
        if (args.length == 2 && "shelter".equalsIgnoreCase(args[1])) {
            if (!(sender instanceof Player player)) {
                sender.sendMessage(ChatColor.YELLOW + "Shelter assessment is only available in-game.");
                return;
            }
            var survival = plugin.getSurvivalModule();
            if (survival == null) {
                player.sendMessage(ChatColor.RED + "Survival services are unavailable.");
                return;
            }
            var assessment = survival.assessShelter(player);
            player.sendMessage(ChatColor.GOLD + "SHELTER ASSESSMENT");
            player.sendMessage(ChatColor.WHITE + "Overall: " + Math.round(assessment.quality()) + "%");
            player.sendMessage(ChatColor.WHITE + "Roof: " + Math.round(assessment.roofCoverage() * 100) + "% • Walls: "
                    + Math.round(assessment.enclosureCoverage() * 100) + "%");
            player.sendMessage(ChatColor.WHITE + "Warmth: " + Math.round(assessment.warmth() * 100)
                    + "% • Water: " + (assessment.waterAvailable() ? ChatColor.GREEN + "Nearby" : ChatColor.GRAY + "Not found"));
            player.sendMessage(assessment.protectedFromRain() ? ChatColor.GREEN + "Roof protection confirmed."
                    : ChatColor.YELLOW + "Improve the roof for rain protection.");
            return;
        }
        if (args.length == 1 || "status".equalsIgnoreCase(args[1])) {
            if (!(sender instanceof Player player)) {
                sender.sendMessage(ChatColor.YELLOW + "Usage: /platinum survival give <player> <bandage|splint|antiseptic|antibiotics|kit|charcoal|station> [amount]");
                return;
            }
            try {
                PlayerProfile profile = plugin.getPlayerProfileModule().profiles().getOrLoad(player.getUniqueId());
                sender.sendMessage(ChatColor.AQUA + "PLATINUM SURVIVAL");
                sender.sendMessage(ChatColor.WHITE + "Thirst: " + ChatColor.AQUA
                        + Math.round(profile.statistic("survival.thirst")) + "%");
                sender.sendMessage(ChatColor.WHITE + "Stamina: " + ChatColor.YELLOW
                        + Math.round(profile.statistic("survival.stamina")) + "%");
                sender.sendMessage(ChatColor.WHITE + "Temperature: " + ChatColor.YELLOW
                        + String.format(java.util.Locale.ROOT, "%.1f", profile.statistic("survival.temperature")));
                sender.sendMessage(ChatColor.WHITE + "Bleeding: " + (profile.statistic("survival.bleeding") > 0 ? ChatColor.RED + "Yes" : ChatColor.GREEN + "No"));
                sender.sendMessage(ChatColor.WHITE + "Fractured leg: " + (profile.statistic("survival.fracture") > 0 ? ChatColor.RED + "Yes" : ChatColor.GREEN + "No"));
                sender.sendMessage(ChatColor.WHITE + "Fractured arm: " + (profile.statistic("survival.broken_arm") > 0 ? ChatColor.RED + "Yes" : ChatColor.GREEN + "No"));
                sender.sendMessage(ChatColor.WHITE + "Sprain: " + (profile.statistic("survival.sprain") > 0 ? ChatColor.RED + "Yes" : ChatColor.GREEN + "No"));
                sender.sendMessage(ChatColor.WHITE + "Concussion: " + (profile.statistic("survival.concussion") > 0 ? ChatColor.RED + "Yes" : ChatColor.GREEN + "No"));
                sender.sendMessage(ChatColor.WHITE + "Infection: " + (profile.statistic("survival.infection") > 0 ? ChatColor.RED + "Yes" : ChatColor.GREEN + "No"));
                sender.sendMessage(ChatColor.WHITE + "Food poisoning: " + (profile.statistic("survival.food_poisoning") > 0 ? ChatColor.RED + "Yes" : ChatColor.GREEN + "No"));
                sender.sendMessage(ChatColor.GOLD + "SURVIVAL HISTORY");
                sender.sendMessage(ChatColor.WHITE + "Time survived: " + formatSurvivalDuration(
                        profile.longStatistic(com.platinum.core.survival.SurvivalStatistics.TIME_SURVIVED)));
                sender.sendMessage(ChatColor.WHITE + "Dehydrated: " + formatSurvivalDuration(
                        profile.longStatistic(com.platinum.core.survival.SurvivalStatistics.DEHYDRATED_TIME)));
                sender.sendMessage(ChatColor.WHITE + "Temperature stress: " + formatSurvivalDuration(
                        profile.longStatistic(com.platinum.core.survival.SurvivalStatistics.TEMPERATURE_STRESS_TIME)));
                sender.sendMessage(ChatColor.WHITE + "Injured: " + formatSurvivalDuration(
                        profile.longStatistic(com.platinum.core.survival.SurvivalStatistics.INJURED_TIME)));
                sender.sendMessage(ChatColor.WHITE + "Medical treatments: " + profile.longStatistic(
                        com.platinum.core.survival.SurvivalStatistics.MEDICAL_TREATMENTS));
                sender.sendMessage(ChatColor.WHITE + "Food illness episodes: " + profile.longStatistic(
                        com.platinum.core.survival.SurvivalStatistics.FOOD_ILLNESSES));
                sender.sendMessage(ChatColor.WHITE + "Events survived: " + profile.longStatistic(
                        com.platinum.core.survival.SurvivalStatistics.EVENTS_SURVIVED));
                sender.sendMessage(ChatColor.WHITE + "Hydration restored: " + profile.longStatistic(
                        com.platinum.core.survival.SurvivalStatistics.HYDRATION_RESTORED) + " points");
            } catch (Exception failure) {
                sender.sendMessage(ChatColor.RED + "Could not load your survival profile.");
            }
            return;
        }
        if ("give".equalsIgnoreCase(args[1])) {
            if (!requireCapability(sender, "admin.panel")) {
                return;
            }
            if (args.length < 4 || args.length > 5) {
                return;
            }
            Player target = Bukkit.getPlayerExact(args[2]);
            if (target == null) {
                sender.sendMessage(ChatColor.RED + "That player must be online.");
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
                sender.sendMessage(ChatColor.RED + "Unknown medical supply.");
                return;
            }
            int amount = 1;
            if (args.length == 5) {
                try {
                    amount = Integer.parseInt(args[4]);
                    if (amount < 1 || amount > 64) throw new NumberFormatException();
                } catch (NumberFormatException invalid) {
                    sender.sendMessage(ChatColor.RED + "Amount must be between 1 and 64.");
                    return;
                }
            }
            var item = plugin.getSurvivalModule().createMedicalItem(itemId);
            item.setAmount(amount);
            var leftovers = target.getInventory().addItem(item);
            leftovers.values().forEach(leftover -> target.getWorld().dropItemNaturally(target.getLocation(), leftover));
            sender.sendMessage(ChatColor.GREEN + "Issued " + amount + " " + args[3] + " to " + target.getName() + ".");
            target.sendMessage(ChatColor.GREEN + "You received " + amount + " " + args[3] + ".");
            return;
        }
        sender.sendMessage(ChatColor.YELLOW + "Usage: /platinum survival [status|water|shelter|give]");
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
                player.sendMessage(ChatColor.RED + "Survival services are unavailable.");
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
                    player.sendMessage(ChatColor.YELLOW + event.plan().kind().name() + ChatColor.WHITE
                            + " • " + event.status().name() + " • " + event.plan().id());
                    shown++;
                }
                if (shown == 0) player.sendMessage(ChatColor.GRAY + "No current or recently completed events in your region.");
                return;
            }
            java.util.UUID eventId;
            try {
                eventId = java.util.UUID.fromString(args[2]);
                var event = directorStatus.get(eventId);
                double contribution = directorStatus.contribution(eventId, player.getUniqueId());
                double minimum = plugin.getConfig().getDouble(
                        "core.survival.event-director.minimum-reward-contribution", 10.0D);
                player.sendMessage(ChatColor.GOLD + event.plan().kind().name() + ChatColor.WHITE
                        + " • " + event.status().name());
                player.sendMessage(ChatColor.WHITE + "Your contribution: " + contribution
                        + " / " + minimum + " required");
                if (directorStatus.rewardClaimed(eventId, player.getUniqueId())) {
                    player.sendMessage(ChatColor.GREEN + "Reward already claimed.");
                } else if (directorStatus.canClaimReward(eventId, player.getUniqueId(), minimum)) {
                    player.sendMessage(ChatColor.GREEN + "Reward ready: /platinum event claim " + eventId);
                } else {
                    player.sendMessage(ChatColor.GRAY + "Keep participating during the active phase to qualify.");
                }
            } catch (IllegalArgumentException invalid) {
                player.sendMessage(ChatColor.RED + "Unknown event ID. Use /platinum event nearby while inside an event region.");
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
                player.sendMessage(ChatColor.RED + "Enter the full event ID shown by /platinum event list.");
                return;
            }
            var claimService = plugin.getSurvivalModule();
            if (claimService != null && claimService.claimEventReward(player, eventId)) {
                player.sendMessage(ChatColor.GREEN + "Event reward claimed and saved to your profile.");
            } else {
                player.sendMessage(ChatColor.RED + "You are not eligible for this event reward, or it was already claimed.");
            }
            return;
        }
        if (!requireCapability(sender, "admin.config")) return;
        var survival = plugin.getSurvivalModule();
        if (survival == null || plugin.getModuleRegistry().stateOf("survival")
                != com.platinum.core.module.ModuleState.ENABLED) {
            sender.sendMessage(ChatColor.RED + "Survival services are unavailable.");
            return;
        }
        var director = survival.eventDirector();
        if (args.length == 1 || "help".equalsIgnoreCase(args[1])) {
            sender.sendMessage(ChatColor.GOLD + "World Event Director");
            sender.sendMessage(ChatColor.YELLOW + "/platinum event nearby (player)");
            sender.sendMessage(ChatColor.YELLOW + "/platinum event status <event-id> (player)");
            sender.sendMessage(ChatColor.YELLOW + "/platinum event list");
            sender.sendMessage(ChatColor.YELLOW + "/platinum event claim <event-id> (player)");
            sender.sendMessage(ChatColor.YELLOW + "/platinum event type <type> on|off");
            sender.sendMessage(ChatColor.YELLOW + "/platinum event preview <type> <world> <minX> <minY> <minZ> <maxX> <maxY> <maxZ> <delayMinutes> <intensity>");
            sender.sendMessage(ChatColor.YELLOW + "/platinum event schedule <type> <world> <minX> <minY> <minZ> <maxX> <maxY> <maxZ> <delayMinutes> <intensity>");
            sender.sendMessage(ChatColor.YELLOW + "/platinum event start|pause|resume|cancel <event-id>");
            sender.sendMessage(ChatColor.GRAY + "Events are disabled until core.survival.event-director.enabled is approved.");
            return;
        }
        String action = args[1].toLowerCase(java.util.Locale.ROOT);
        boolean directorEnabled = plugin.getConfig().getBoolean("core.survival.event-director.enabled", false);
        if ("list".equals(action) && args.length == 2) {
            var snapshots = director.snapshots();
            sender.sendMessage(ChatColor.GOLD + "World Events • " + snapshots.size());
            if (snapshots.isEmpty()) sender.sendMessage(ChatColor.GRAY + "No scheduled or recent events.");
            for (var snapshot : snapshots) {
                sender.sendMessage(ChatColor.YELLOW + snapshot.plan().id().toString() + ChatColor.WHITE + " • "
                        + snapshot.plan().kind().name() + " • " + snapshot.status().name()
                        + " • " + snapshot.participants() + " participants");
            }
            return;
        }
        if ("cancel".equals(action) || "pause".equals(action)) {
            // Cleanup controls remain available even if an administrator has disabled new event scheduling.
        } else if (!directorEnabled) {
            sender.sendMessage(ChatColor.RED + "The Event Director is disabled in configuration.");
            return;
        }
        if ("type".equals(action) && args.length == 4) {
            String typeKey = args[2].toLowerCase(java.util.Locale.ROOT).replace('_', '-');
            if (!java.util.Set.of("zombie-horde", "blizzard", "heatwave", "toxic-fog", "supply-drop").contains(typeKey)) {
                sender.sendMessage(ChatColor.RED + "Unknown or unsupported event type.");
                return;
            }
            if (!args[3].equalsIgnoreCase("on") && !args[3].equalsIgnoreCase("off")) {
                sender.sendMessage(ChatColor.YELLOW + "Usage: /platinum event type <type> on|off");
                return;
            }
            String path = "core.survival.event-types." + typeKey;
            boolean previous = plugin.getConfig().getBoolean(path, false);
            boolean next = args[3].equalsIgnoreCase("on");
            if (!next && director.snapshots().stream().anyMatch(snapshot ->
                    snapshot.plan().kind().name().toLowerCase(java.util.Locale.ROOT).replace('_', '-').equals(typeKey)
                            && snapshot.status() != com.platinum.core.survival.EventDirectorService.Status.COMPLETED
                            && snapshot.status() != com.platinum.core.survival.EventDirectorService.Status.CANCELLED)) {
                sender.sendMessage(ChatColor.RED + "Cancel or complete events of this type before disabling it.");
                return;
            }
            plugin.getConfig().set(path, next);
            try {
                plugin.saveConfig();
                sender.sendMessage(ChatColor.GREEN + typeKey + " " + (next ? "enabled" : "disabled") + ".");
            } catch (RuntimeException failure) {
                plugin.getConfig().set(path, previous);
                sender.sendMessage(ChatColor.RED + "Event type setting could not be saved; previous value restored.");
            }
            return;
        }
        if ("preview".equals(action) || "schedule".equals(action)) {
            if (args.length != 12) {
                sender.sendMessage(ChatColor.YELLOW + "Usage: /platinum event " + action
                        + " <type> <world> <minX> <minY> <minZ> <maxX> <maxY> <maxZ> <delayMinutes> <intensity>");
                return;
            }
            com.platinum.core.survival.EventDirectorService.Kind kind;
            try {
                kind = com.platinum.core.survival.EventDirectorService.Kind.valueOf(
                        args[2].toUpperCase(java.util.Locale.ROOT).replace('-', '_'));
            } catch (IllegalArgumentException invalid) {
                sender.sendMessage(ChatColor.RED + "Unknown event type.");
                return;
            }
            String typeKey = kind.name().toLowerCase(java.util.Locale.ROOT).replace('_', '-');
            if (kind != com.platinum.core.survival.EventDirectorService.Kind.ZOMBIE_HORDE
                    && kind != com.platinum.core.survival.EventDirectorService.Kind.BLIZZARD
                    && kind != com.platinum.core.survival.EventDirectorService.Kind.HEATWAVE
                    && kind != com.platinum.core.survival.EventDirectorService.Kind.TOXIC_FOG
                    && kind != com.platinum.core.survival.EventDirectorService.Kind.SUPPLY_DROP) {
                sender.sendMessage(ChatColor.RED + "That event type is planned but has no runtime adapter yet.");
                return;
            }
            if (!plugin.getConfig().getBoolean("core.survival.event-types." + typeKey, false)) {
                sender.sendMessage(ChatColor.RED + "That event type is disabled in configuration.");
                return;
            }
            org.bukkit.World world = Bukkit.getWorld(args[3]);
            if (world == null) {
                sender.sendMessage(ChatColor.RED + "The world must already be loaded; events never load chunks to preview.");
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
                    sender.sendMessage(ChatColor.GREEN + "Preview valid: " + kind.name()
                            + " • " + world.getName() + " • intensity " + intensity
                            + " • " + delayMinutes + " minute delay • bounded non-destructive region.");
                } else {
                    director.schedule(plan);
                    survival.saveEventDirectorState();
                    sender.sendMessage(ChatColor.GREEN + "Event scheduled. ID: " + plan.id());
                }
            } catch (IllegalArgumentException | ArithmeticException invalid) {
                sender.sendMessage(ChatColor.RED + "Invalid region, delay or intensity. Region must be within safe bounds; delay 0–10080 minutes; intensity 1–5.");
            } catch (IllegalStateException unavailable) {
                sender.sendMessage(ChatColor.RED + "Event could not be scheduled: " + unavailable.getMessage());
            }
            return;
        }
        if (args.length != 3) {
            sender.sendMessage(ChatColor.YELLOW + "Usage: /platinum event start|pause|resume|cancel <event-id>");
            return;
        }
        java.util.UUID eventId;
        try {
            eventId = java.util.UUID.fromString(args[2]);
        } catch (IllegalArgumentException invalid) {
            sender.sendMessage(ChatColor.RED + "Enter the full event ID shown by /platinum event list.");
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
                    sender.sendMessage(ChatColor.RED + "Unknown Event Director action.");
                    yield false;
                }
            };
            if (changed) survival.saveEventDirectorState();
            sender.sendMessage(changed ? ChatColor.GREEN + "Event " + action + " completed."
                    : ChatColor.RED + "That event cannot perform this action in its current state.");
        } catch (IllegalArgumentException unknown) {
            sender.sendMessage(ChatColor.RED + "Event not found. Use /platinum event list.");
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

    private void handleEconomyReconciliation(CommandSender sender, String[] args) {
        if (!requireCapability(sender, "admin.config")) return;
        if (args.length != 2 || !("reconcile".equalsIgnoreCase(args[1])
                || "analytics".equalsIgnoreCase(args[1]))) {
            sender.sendMessage(ChatColor.YELLOW + "Usage: /platinum economy reconcile|analytics");
            return;
        }
        try {
            var summary = plugin.getEconomyModule().service().journalSummary();
            sender.sendMessage(ChatColor.GOLD + "Platinum Economy • Journal Analytics");
            sender.sendMessage(ChatColor.WHITE + "Journal transactions: " + summary.transactionCount());
            sender.sendMessage(ChatColor.GREEN + "Deposits: " + summary.depositCount()
                    + " • Total: " + summary.depositTotal().toPlainString());
            sender.sendMessage(ChatColor.YELLOW + "Withdrawals: " + summary.withdrawalCount()
                    + " • Total: " + summary.withdrawalTotal().toPlainString());
            sender.sendMessage(ChatColor.AQUA + "Transfers: " + summary.transferCount()
                    + " • Volume: " + summary.transferVolume().toPlainString());
            sender.sendMessage(ChatColor.LIGHT_PURPLE + "Marketplace fees destroyed: "
                    + summary.transferFeeBurned().toPlainString());
            sender.sendMessage(ChatColor.GRAY + "Net creation/destruction (journalled deposits minus withdrawals): "
                    + summary.depositTotal().subtract(summary.withdrawalTotal())
                            .subtract(summary.transferFeeBurned()).toPlainString());
            sender.sendMessage(ChatColor.GRAY + "Read-only totals; player-to-player transfers do not create currency.");
            if (plugin.getAuditModule() != null) {
                boolean recorded = plugin.getAuditModule().audit().record(sender.getName(),
                        sender instanceof Player actor ? actor.getUniqueId() : null,
                        "economy.reconciliation.view", "native-journal", "SUCCESS",
                        "transactions=" + summary.transactionCount() + ", transfers=" + summary.transferCount());
                if (!recorded) plugin.getLogger().warning("Audit queue rejected economy reconciliation view.");
            }
        } catch (RuntimeException unavailable) {
            sender.sendMessage(ChatColor.RED + "Economy analytics are unavailable. Check diagnostics.");
            plugin.getLogger().warning("[Economy] Reconciliation report failed: " + unavailable.getMessage());
        }
    }

    private void handlePay(CommandSender sender, String[] args) {
        if (!(sender instanceof Player player)) {
            sender.sendMessage("Player-to-player payments are only available in-game.");
            return;
        }
        if (args.length != 3) {
            player.sendMessage(ChatColor.YELLOW + "Usage: /platinum pay <online-player> <amount>");
            return;
        }
        if (plugin.getModuleRegistry().stateOf("economy")
                != com.platinum.core.module.ModuleState.ENABLED) {
            player.sendMessage(ChatColor.RED + "The Platinum economy is unavailable.");
            return;
        }
        Player recipient = Bukkit.getPlayerExact(args[1]);
        if (recipient == null || recipient.equals(player)) {
            player.sendMessage(ChatColor.RED + "Choose another player who is currently online.");
            return;
        }
        java.math.BigDecimal amount;
        try {
            amount = new java.math.BigDecimal(args[2]).setScale(2, java.math.RoundingMode.UNNECESSARY);
            if (amount.signum() <= 0 || amount.compareTo(new java.math.BigDecimal("1000000000000.00")) > 0) {
                throw new NumberFormatException();
            }
        } catch (NumberFormatException | ArithmeticException invalid) {
            player.sendMessage(ChatColor.RED + "Enter a positive amount with no more than two decimal places.");
            return;
        }
        var result = plugin.getEconomyModule().service().transfer(player.getUniqueId(),
                recipient.getUniqueId(), amount, java.math.BigDecimal.ZERO, null,
                "player-pay:" + java.util.UUID.randomUUID(), "Player payment");
        if (!result.successful()) {
            player.sendMessage(ChatColor.RED + "Payment failed: " + result.message());
            return;
        }
        player.sendMessage(ChatColor.GREEN + "Sent " + amount.toPlainString() + " to " + recipient.getName() + ".");
        recipient.sendMessage(ChatColor.GREEN + "Received " + amount.toPlainString() + " from " + player.getName() + ".");
    }

    private void handleGuildBank(CommandSender sender, String[] args) {
        if (!(sender instanceof Player player)) {
            sender.sendMessage("Guild bank actions are only available in-game.");
            return;
        }
        if (args.length < 2 || "help".equalsIgnoreCase(args[1])) {
            player.sendMessage(ChatColor.GOLD + "Guild Bank");
            player.sendMessage(ChatColor.YELLOW + "/platinum guildbank balance");
            player.sendMessage(ChatColor.YELLOW + "/platinum guildbank deposit <amount>");
            player.sendMessage(ChatColor.YELLOW + "/platinum guildbank withdraw <amount> (owner/officer)");
            return;
        }
        if (plugin.getModuleRegistry().stateOf("marketplace")
                != com.platinum.core.module.ModuleState.ENABLED) {
            player.sendMessage(ChatColor.RED + "Guild bank services are currently unavailable.");
            return;
        }
        var bank = plugin.getMarketplaceModule().guildBank();
        if ("balance".equalsIgnoreCase(args[1]) && args.length == 2) {
            java.math.BigDecimal balance = bank.balance(player.getUniqueId());
            player.sendMessage(balance == null ? ChatColor.RED + "You must belong to a guild."
                    : ChatColor.GOLD + "Guild bank balance: " + balance.toPlainString());
            return;
        }
        if (args.length != 3 || !("deposit".equalsIgnoreCase(args[1]) || "withdraw".equalsIgnoreCase(args[1]))) {
            player.sendMessage(ChatColor.YELLOW + "Usage: /platinum guildbank deposit|withdraw <amount>");
            return;
        }
        java.math.BigDecimal amount;
        try {
            amount = new java.math.BigDecimal(args[2]).setScale(2, java.math.RoundingMode.UNNECESSARY);
            if (amount.signum() <= 0 || amount.compareTo(new java.math.BigDecimal("1000000000000.00")) > 0) {
                throw new NumberFormatException();
            }
        } catch (NumberFormatException | ArithmeticException invalid) {
            player.sendMessage(ChatColor.RED + "Enter a positive amount with no more than two decimal places.");
            return;
        }
        String transaction = "guild-bank:" + java.util.UUID.randomUUID();
        var result = "deposit".equalsIgnoreCase(args[1])
                ? bank.deposit(player.getUniqueId(), amount, transaction)
                : bank.withdraw(player.getUniqueId(), amount, transaction);
        player.sendMessage(result.successful() ? ChatColor.GREEN + result.message()
                : ChatColor.RED + "Guild bank transaction failed: " + result.message());
        if (result.successful()) player.sendMessage(ChatColor.GOLD + "Personal balance: "
                + plugin.getEconomyModule().service().balance(player.getUniqueId()).toPlainString()
                + " • Guild bank: " + bank.balance(player.getUniqueId()).toPlainString());
    }

    private void handleMarket(CommandSender sender, String[] args) {
        if (args.length >= 2 && "analytics".equalsIgnoreCase(args[1])) {
            if (!requireCapability(sender, "admin.config")) return;
            try {
                var summary = plugin.getMarketplaceModule().service().analyticsSummary();
                sender.sendMessage(ChatColor.GOLD + "Marketplace • Sales and Pricing");
                sender.sendMessage(ChatColor.WHITE + "Active listings: " + summary.activeListings()
                        + " • Pending offers: " + summary.pendingOffers());
                sender.sendMessage(ChatColor.YELLOW + "Completed sales: " + summary.completedSales()
                        + " • Gross volume: " + summary.grossSales().toPlainString());
                sender.sendMessage(ChatColor.GREEN + "Fees removed from circulation: " + summary.fees().toPlainString());
                sender.sendMessage(ChatColor.AQUA + "Ask prices min / average / max: "
                        + summary.minimumAsk().toPlainString() + " / "
                        + summary.averageAsk().toPlainString() + " / " + summary.maximumAsk().toPlainString());
                sender.sendMessage(ChatColor.GRAY + "Pending mailbox parcels: " + summary.pendingParcels());
                if (plugin.getAuditModule() != null) plugin.getAuditModule().audit().record(
                        sender.getName(), sender instanceof Player actor ? actor.getUniqueId() : null,
                        "marketplace.analytics.view", "marketplace", "SUCCESS",
                        "sales=" + summary.completedSales() + ", gross=" + summary.grossSales());
            } catch (RuntimeException failure) {
                sender.sendMessage(ChatColor.RED + "Marketplace analytics are unavailable.");
                plugin.getLogger().warning("[Marketplace] Analytics failed: " + failure.getMessage());
            }
            return;
        }
        if (args.length >= 2 && "reconcile".equalsIgnoreCase(args[1])) {
            if (!requireCapability(sender, "admin.config")) return;
            try {
                var result = plugin.getMarketplaceModule().service().reconcilePending();
                sender.sendMessage(ChatColor.GOLD + "Marketplace reconciliation");
                sender.sendMessage(ChatColor.WHITE + "Pending before: " + result.pendingBefore()
                        + " • still pending: " + result.pendingAfter());
                sender.sendMessage(ChatColor.GREEN + "Completed: " + result.completed()
                        + " • returned to active: " + result.restored());
                if (plugin.getAuditModule() != null) plugin.getAuditModule().audit().record(
                        sender.getName(), sender instanceof Player actor ? actor.getUniqueId() : null,
                        "marketplace.reconcile", "marketplace", "SUCCESS",
                        "pending_before=" + result.pendingBefore() + ", pending_after=" + result.pendingAfter());
            } catch (RuntimeException failure) {
                sender.sendMessage(ChatColor.RED + "Marketplace reconciliation failed. Check diagnostics.");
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
            player.sendMessage(ChatColor.RED + "The marketplace service is currently unavailable.");
            return;
        }
        if (!plugin.getConfig().getBoolean("core.marketplace.enabled", true)) {
            player.sendMessage(ChatColor.RED + "The player marketplace is disabled on this server.");
            return;
        }
        var market = plugin.getMarketplaceModule().service();
        if (args.length == 1 || "help".equalsIgnoreCase(args[1])) {
            player.sendMessage(ChatColor.GOLD + "Player Marketplace");
            player.sendMessage(ChatColor.YELLOW + "/platinum market list <price> [category] [hours] - list held item");
            player.sendMessage(ChatColor.YELLOW + "/platinum market search [item/category]");
            player.sendMessage(ChatColor.YELLOW + "/platinum market buy <listing-id> | offer <listing-id> <amount>");
            player.sendMessage(ChatColor.YELLOW + "/platinum market my | offers | accept|decline <listing-id> <offer-id>");
            player.sendMessage(ChatColor.YELLOW + "/platinum market cancel <listing-id> | mailbox | receipts");
            player.sendMessage(ChatColor.YELLOW + "Staff: /platinum market analytics|reconcile");
            return;
        }
        switch (args[1].toLowerCase(java.util.Locale.ROOT)) {
            case "list" -> {
                if (args.length < 3 || args.length > 5) {
                    player.sendMessage(ChatColor.YELLOW + "Usage: /platinum market list <price> [category] [hours]");
                    return;
                }
                try {
                    java.math.BigDecimal price = new java.math.BigDecimal(args[2]);
                    String category = args.length >= 4 ? args[3] : "misc";
                    long hours = args.length == 5 ? Long.parseLong(args[4]) : 72L;
                    var result = market.createListing(player, player.getInventory().getHeldItemSlot(),
                            price, category, hours);
                    player.sendMessage(result.successful() ? ChatColor.GREEN + result.message()
                            : ChatColor.RED + result.message());
                    if (result.listingId() != null) player.sendMessage(ChatColor.GRAY + "Listing ID: " + result.listingId());
                } catch (NumberFormatException invalid) {
                    player.sendMessage(ChatColor.RED + "Price and duration must be valid numbers.");
                }
            }
            case "search" -> {
                String query = args.length >= 3 ? args[2] : "";
                player.sendMessage(ChatColor.GOLD + "Marketplace listings:");
                var results = market.search(query, "", 15);
                if (results.isEmpty()) player.sendMessage(ChatColor.GRAY + "No matching active listings.");
                for (var listing : results) player.sendMessage(ChatColor.YELLOW + listing.id()
                        + ChatColor.GRAY + " • " + listing.item().getAmount() + "x " + listing.item().getType()
                        + " • " + listing.price().toPlainString() + " • seller " + listing.sellerName()
                        + " • " + listing.pendingOffers() + " offer(s)");
            }
            case "buy" -> {
                if (args.length != 3) { player.sendMessage(ChatColor.YELLOW + "Usage: /platinum market buy <listing-id>"); return; }
                var result = market.buyNow(player, args[2]);
                player.sendMessage(result.successful() ? ChatColor.GREEN + result.message() : ChatColor.RED + result.message());
            }
            case "offer" -> {
                if (args.length != 4) { player.sendMessage(ChatColor.YELLOW + "Usage: /platinum market offer <listing-id> <amount>"); return; }
                try {
                    boolean sent = market.offer(player, args[2], new java.math.BigDecimal(args[3]));
                    player.sendMessage(sent ? ChatColor.GREEN + "Offer sent." : ChatColor.RED + "Offer could not be sent.");
                } catch (NumberFormatException invalid) {
                    player.sendMessage(ChatColor.RED + "Enter a valid offer amount.");
                }
            }
            case "my" -> {
                var listings = market.myListings(player);
                player.sendMessage(ChatColor.GOLD + "Your active listings: " + listings.size());
                for (var listing : listings) player.sendMessage(ChatColor.YELLOW + listing.id()
                        + ChatColor.GRAY + " • " + listing.item().getType() + " • " + listing.price().toPlainString());
            }
            case "offers" -> {
                var offers = market.offersFor(player);
                player.sendMessage(ChatColor.GOLD + "Pending offers: " + offers.size());
                for (var offer : offers) player.sendMessage(ChatColor.YELLOW + offer.listingId() + " / " + offer.id()
                        + ChatColor.GRAY + " • " + offer.amount().toPlainString() + " • buyer " + offer.buyer());
            }
            case "accept", "decline" -> {
                if (args.length != 4) { player.sendMessage(ChatColor.YELLOW + "Usage: /platinum market accept|decline <listing-id> <offer-id>"); return; }
                if ("accept".equalsIgnoreCase(args[1])) {
                    var result = market.acceptOffer(player, args[2], args[3]);
                    player.sendMessage(result.successful() ? ChatColor.GREEN + result.message() : ChatColor.RED + result.message());
                } else {
                    player.sendMessage(market.declineOffer(player, args[2], args[3])
                            ? ChatColor.GREEN + "Offer declined." : ChatColor.RED + "Offer could not be declined.");
                }
            }
            case "cancel" -> {
                if (args.length != 3) { player.sendMessage(ChatColor.YELLOW + "Usage: /platinum market cancel <listing-id>"); return; }
                player.sendMessage(market.cancelListing(player, args[2])
                        ? ChatColor.GREEN + "Listing cancelled; item returned to your mailbox."
                        : ChatColor.RED + "Listing could not be cancelled.");
            }
            case "mailbox" -> {
                int pending = market.pendingDeliveries(player);
                market.deliverMailbox(player);
                player.sendMessage(ChatColor.GREEN + "Mailbox checked. " + pending + " pending parcel(s); free inventory space if any remain.");
            }
            case "receipts" -> {
                var receipts = market.receipts(player, 15);
                player.sendMessage(ChatColor.GOLD + "Recent marketplace receipts: " + receipts.size());
                for (var receipt : receipts) player.sendMessage(ChatColor.YELLOW + receipt.id()
                        + ChatColor.GRAY + " • gross " + receipt.gross() + " • fee " + receipt.fee()
                        + " • net " + receipt.net());
            }
            default -> player.sendMessage(ChatColor.YELLOW + "Unknown market action. Use /platinum market help.");
        }
    }

    private void handleTradeCommand(CommandSender sender, String[] args) {
        if (!(sender instanceof Player player)) {
            sender.sendMessage("Player trading is only available in-game.");
            return;
        }
        if (args.length == 1 || "help".equalsIgnoreCase(args[1])) {
            player.sendMessage(ChatColor.GOLD + "Platinum Player Trading");
            player.sendMessage(ChatColor.YELLOW + "/platinum trade <player> - Send a request");
            player.sendMessage(ChatColor.YELLOW + "/platinum trade accept|deny|cancel");
            return;
        }
        if (plugin.getModuleRegistry().stateOf("trade") != com.platinum.core.module.ModuleState.ENABLED) {
            player.sendMessage(ChatColor.RED + "Player trading is currently disabled.");
            return;
        }
        var trades = plugin.getTradeModule().service();
        switch (args[1].toLowerCase(java.util.Locale.ROOT)) {
            case "accept" -> player.sendMessage(trades.accept(player) ? ChatColor.GREEN + "Trade request accepted." : ChatColor.RED + "No valid trade request was found.");
            case "deny" -> player.sendMessage(trades.deny(player) ? ChatColor.GRAY + "Trade request declined." : ChatColor.RED + "No trade request was found.");
            case "cancel" -> player.sendMessage(trades.cancel(player) ? ChatColor.YELLOW + "Trade cancelled." : ChatColor.RED + "You have no pending request or active trade.");
            default -> {
                if (args.length != 2) { player.sendMessage(ChatColor.YELLOW + "Usage: /platinum trade <player>"); return; }
                Player target = Bukkit.getPlayerExact(args[1]);
                if (target == null) { player.sendMessage(ChatColor.RED + "That player must be online."); return; }
                if (!trades.request(player, target)) player.sendMessage(ChatColor.RED + "A trade could not be started. Check that neither player is already trading.");
            }
        }
    }

    private void handleConfigCommand(CommandSender sender, String[] args) {
        if (!requireCapability(sender, "admin.config")) return;
        if (args.length != 2 || !("validate".equalsIgnoreCase(args[1])
                || "preview".equalsIgnoreCase(args[1]) || "reload".equalsIgnoreCase(args[1]))) {
            sender.sendMessage(ChatColor.YELLOW + "Usage: /platinum config <validate|preview|reload>");
            return;
        }
        if ("preview".equalsIgnoreCase(args[1])) {
            var preview = plugin.getConfigEngine().previewReload();
            if (!preview.parseable()) {
                sender.sendMessage(ChatColor.RED + preview.message());
                return;
            }
            sender.sendMessage(preview.issues().isEmpty()
                    ? ChatColor.GREEN + "Config preview: " + preview.message()
                    : ChatColor.YELLOW + "Config preview: " + preview.issues().size()
                    + " invalid known value(s) will use safe fallbacks; active settings were not changed.");
            preview.issues().stream().limit(8).forEach(issue -> sender.sendMessage(ChatColor.GRAY
                    + issue.path() + " → " + issue.expected() + " (fallback " + issue.fallback() + ")"));
            return;
        }
        if ("validate".equalsIgnoreCase(args[1])) {
            var issues = plugin.getConfigEngine().validateCurrent();
            sender.sendMessage(issues.isEmpty() ? ChatColor.GREEN + "Configuration validation passed."
                    : ChatColor.YELLOW + "Configuration validation found " + issues.size()
                    + " invalid value(s); safe in-memory fallbacks were applied. The file was not rewritten.");
            return;
        }
        if (plugin.getConfigEngine().reloadValidated()) {
            sender.sendMessage(ChatColor.GREEN + "Configuration parsed and validated. Invalid known values use safe in-memory defaults.");
        } else {
            sender.sendMessage(ChatColor.RED + "Configuration reload failed. Review the diagnostic report before trying again.");
        }
    }

    private boolean requireModerationCapability(CommandSender sender,String capabilityId){
        if(plugin.getCapabilityService().allows(sender,"admin.panel")
                ||plugin.getCapabilityService().allows(sender,capabilityId))return true;
        sender.sendMessage(ChatColor.RED+"You do not have permission for "+capabilityId+".");
        return false;
    }

    private void handleVip(CommandSender sender, String[] args) {
        if (!requireCapability(sender, "vip.manage")) return;
        if (args.length == 2 && "list".equalsIgnoreCase(args[1])) {
            List<String> names = plugin.getConfig().getStringList("core.vip.players");
            sender.sendMessage(ChatColor.GOLD + "Configured Platinum VIP players:");
            sender.sendMessage(names.isEmpty() ? ChatColor.GRAY + "No VIP players configured."
                    : ChatColor.YELLOW + String.join(", ", names));
            return;
        }
        if (args.length != 3 || !(args[1].equalsIgnoreCase("grant")
                || args[1].equalsIgnoreCase("revoke"))) {
            sender.sendMessage(ChatColor.YELLOW + "Usage: /platinum vip grant <player> | revoke <player> | list");
            return;
        }
        String requestedName = args[2].trim();
        if (!requestedName.matches("[A-Za-z0-9_]{1,16}")) {
            sender.sendMessage(ChatColor.RED + "Enter a valid Java/Bedrock player name (1–16 letters, numbers or underscores).");
            return;
        }
        List<String> previousNames = new ArrayList<>(plugin.getConfig().getStringList("core.vip.players"));
        List<String> configured = new ArrayList<>(previousNames);
        boolean grant = args[1].equalsIgnoreCase("grant");
        configured.removeIf(existing -> normaliseVipName(existing).equals(normaliseVipName(requestedName)));
        if (grant) configured.add(requestedName);
        plugin.getConfig().set("core.vip.players", configured.stream().distinct().sorted(String.CASE_INSENSITIVE_ORDER).toList());
        try {
            plugin.saveConfig();
        } catch (RuntimeException failure) {
            plugin.getConfig().set("core.vip.players", previousNames);
            sender.sendMessage(ChatColor.RED + "Could not save VIP access. No live permission was changed.");
            plugin.getLogger().warning("Could not save VIP allow-list: " + failure.getMessage());
            return;
        }
        Player online = Bukkit.getOnlinePlayers().stream()
                .filter(player -> normaliseVipName(player.getName()).equals(normaliseVipName(requestedName)))
                .findFirst().orElse(null);
        if (online != null) {
            if (grant) applyVipPermission(online);
            else removeVipPermission(online);
        }
        sender.sendMessage(grant
                ? ChatColor.GREEN + requestedName + " has been granted VIP. It applies on Java and Bedrock names recognised by this server."
                : ChatColor.YELLOW + requestedName + " has had VIP revoked.");
    }

    private String normaliseVipName(String name) {
        String value = name == null ? "" : name.trim();
        String prefix = plugin.getConfig().getString("core.vip.bedrock-name-prefix", ".");
        if (prefix != null && !prefix.isEmpty() && value.regionMatches(true, 0, prefix, 0, prefix.length())) {
            value = value.substring(prefix.length());
        }
        return value.toLowerCase(java.util.Locale.ROOT);
    }

    private boolean isConfiguredVip(Player player) {
        String name = normaliseVipName(player.getName());
        return plugin.getConfig().getStringList("core.vip.players").stream()
                .anyMatch(configured -> normaliseVipName(configured).equals(name));
    }

    private void applyVipPermission(Player player) {
        if (!isConfiguredVip(player) || vipAttachments.containsKey(player.getUniqueId())) return;
        vipAttachments.put(player.getUniqueId(), player.addAttachment(plugin, "platinum.vip", true));
    }

    private void removeVipPermission(Player player) {
        PermissionAttachment attachment = vipAttachments.remove(player.getUniqueId());
        if (attachment != null) attachment.remove();
    }

    @EventHandler
    public void onVipPlayerJoin(PlayerJoinEvent event) {
        applyVipPermission(event.getPlayer());
    }

    @EventHandler
    public void onVipPlayerQuit(PlayerQuitEvent event) {
        vipAttachments.remove(event.getPlayer().getUniqueId());
    }

    private boolean requireCapability(CommandSender sender, String capabilityId) {
        if (plugin.getCapabilityService().allows(sender, capabilityId)) return true;
        sender.sendMessage(ChatColor.RED + "You do not have permission for " + capabilityId + ".");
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
        if (!requireCapability(sender, "admin.config")) {
            return;
        }
        if (args.length != 2 || !"reload".equalsIgnoreCase(args[1])) {
            sender.sendMessage(ChatColor.YELLOW + "Usage: /platinum shop reload");
            return;
        }
        try {
            if (!plugin.getConfigEngine().reloadValidated()) {
                sender.sendMessage(ChatColor.RED + "Shop reload rejected because config.yml could not be parsed.");
                return;
            }
            plugin.getShopModule().service().reload();
            sender.sendMessage(ChatColor.GREEN + "Native shop catalogue reloaded: "
                    + plugin.getShopModule().service().products().size() + " product(s).");
        } catch (RuntimeException failure) {
            sender.sendMessage(ChatColor.RED + "Shop reload failed. Check the server log.");
            plugin.getLogger().warning("[Shop] Reload failed: " + failure.getMessage());
        }
    }

    private void handleSkills(CommandSender sender, String[] args) {
        if (args.length >= 2 && "give".equalsIgnoreCase(args[1])) {
            if (!requireCapability(sender, "admin.panel")) {
                return;
            }
            if (args.length != 5) {
                sender.sendMessage(ChatColor.YELLOW + "Usage: /platinum skills give <online-player> <skill> <xp>");
                return;
            }
            Player target = Bukkit.getPlayerExact(args[2]);
            if (target == null) {
                sender.sendMessage(ChatColor.RED + "That player must be online.");
                return;
            }
            long amount;
            try {
                amount = Long.parseLong(args[4]);
                if (amount < 1 || amount > 1_000_000_000L) throw new NumberFormatException();
            } catch (NumberFormatException invalid) {
                sender.sendMessage(ChatColor.RED + "XP must be a whole number between 1 and 1,000,000,000.");
                return;
            }
            try {
                var profiles = plugin.getPlayerProfileModule().profiles();
                PlayerProfile profile = profiles.getOrLoad(target.getUniqueId());
                var change = plugin.getSkillProgressionModule().service().addExperience(profile, args[3], amount);
                profiles.save(target.getUniqueId());
                sender.sendMessage(ChatColor.GREEN + "Awarded " + amount + " " + change.after().id()
                        + " XP to " + target.getName() + " (level " + change.after().level() + ").");
                if (change.levelChanged()) {
                    target.sendMessage(ChatColor.GOLD + "Your " + change.after().id()
                            + " skill reached level " + change.after().level() + "!");
                }
            } catch (IllegalArgumentException invalidSkill) {
                sender.sendMessage(ChatColor.RED + invalidSkill.getMessage());
            } catch (Exception failure) {
                sender.sendMessage(ChatColor.RED + "Could not award skill XP. Check the server log.");
                plugin.getLogger().warning("[Skills] XP award failed: " + failure.getMessage());
            }
            return;
        }

        Player target;
        if (args.length == 2) {
            if (!requireCapability(sender, "admin.panel")) {
                return;
            }
            target = Bukkit.getPlayerExact(args[1]);
        } else if (sender instanceof Player player) {
            target = player;
        } else {
            sender.sendMessage(ChatColor.YELLOW + "Usage: /platinum skills <online-player>");
            return;
        }
        if (target == null) {
            sender.sendMessage(ChatColor.RED + "That player must be online.");
            return;
        }
        try {
            PlayerProfile profile = plugin.getPlayerProfileModule().profiles().getOrLoad(target.getUniqueId());
            var service = plugin.getSkillProgressionModule().service();
            sender.sendMessage(ChatColor.GOLD + "Platinum Skills • " + target.getName());
            for (String skill : service.skills()) {
                var snapshot = service.snapshot(profile, skill);
                sender.sendMessage(ChatColor.YELLOW + skill + ChatColor.GRAY + " • Level "
                        + snapshot.level() + " • " + snapshot.experienceIntoLevel() + " XP to next "
                        + "(" + String.format(java.util.Locale.ROOT, "%.1f", snapshot.percentComplete()) + "%)");
            }
            if (sender instanceof Player) {
                sender.sendMessage(ChatColor.DARK_GRAY + "Use /platinum skills to view your own skills.");
            }
        } catch (Exception failure) {
            sender.sendMessage(ChatColor.RED + "Could not load the skill profile.");
            plugin.getLogger().warning("[Skills] Profile lookup failed: " + failure.getMessage());
        }
    }

    private void handleBalance(CommandSender sender, String[] args) {
        if (args.length >= 2 && "history".equalsIgnoreCase(args[1])) {
            if (!(sender instanceof Player player)) {
                sender.sendMessage(ChatColor.YELLOW + "Use /platinum balance history in-game.");
                return;
            }
            int limit = 10;
            if (args.length == 3) {
                try { limit = Integer.parseInt(args[2]); }
                catch (NumberFormatException invalid) {
                    player.sendMessage(ChatColor.RED + "History limit must be a whole number from 1 to 50.");
                    return;
                }
            } else if (args.length > 3) {
                player.sendMessage(ChatColor.YELLOW + "Usage: /platinum balance history [1-50]");
                return;
            }
            if (limit < 1 || limit > 50) {
                player.sendMessage(ChatColor.RED + "History limit must be a whole number from 1 to 50.");
                return;
            }
            var history = plugin.getEconomyModule().service().history(player.getUniqueId(), limit);
            player.sendMessage(ChatColor.GOLD + "Your Platinum transaction history • " + history.size());
            if (history.isEmpty()) player.sendMessage(ChatColor.GRAY + "No journalled transactions yet.");
            for (var receipt : history) {
                String counterparty = receipt.counterparty() == null ? "System" : receipt.counterparty().toString();
                player.sendMessage(ChatColor.YELLOW + receipt.direction().name()
                        + ChatColor.WHITE + " " + receipt.amount().toPlainString()
                        + (receipt.fee().signum() > 0 ? ChatColor.GRAY + " (fee " + receipt.fee().toPlainString() + ")" : "")
                        + ChatColor.DARK_GRAY + " • " + receipt.transactionId()
                        + " • " + counterparty);
            }
            return;
        }
        if (args.length > 2) {
            sender.sendMessage(ChatColor.YELLOW + "Usage: /platinum balance [online-player] | history [1-50]");
            return;
        }
        Player target;
        if (args.length == 2) {
            if (!requireCapability(sender, "admin.panel")) {
                return;
            }
            target = Bukkit.getPlayerExact(args[1]);
        } else if (sender instanceof Player player) {
            target = player;
        } else {
            sender.sendMessage(ChatColor.YELLOW + "Usage: /platinum balance <online-player>");
            return;
        }
        if (target == null) {
            sender.sendMessage(ChatColor.RED + "That player must be online.");
            return;
        }
        try {
            var balance = plugin.getEconomyModule().service().balance(target.getUniqueId());
            if (balance == null) {
                sender.sendMessage(ChatColor.RED + "The native Platinum economy is unavailable.");
                return;
            }
            sender.sendMessage(ChatColor.GOLD + "Platinum Balance • " + target.getName()
                    + ChatColor.WHITE + " " + balance.toPlainString());
        } catch (RuntimeException failure) {
            sender.sendMessage(ChatColor.RED + "Could not read that balance.");
            plugin.getLogger().warning("[Economy] Balance lookup failed: " + failure.getMessage());
        }
    }

    private void handleMoney(CommandSender sender, String[] args) {
        if (!requireCapability(sender, "admin.panel")) {
            return;
        }
        if (args.length != 4 || !("add".equalsIgnoreCase(args[2])
                || "take".equalsIgnoreCase(args[2]))) {
            sender.sendMessage(ChatColor.YELLOW + "Usage: /platinum money <online-player> <add|take> <amount>");
            return;
        }
        Player target = Bukkit.getPlayerExact(args[1]);
        if (target == null) {
            sender.sendMessage(ChatColor.RED + "That player must be online.");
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
            sender.sendMessage(ChatColor.RED + "Enter a positive amount with no more than two decimal places.");
            return;
        }
        try {
            var economy = plugin.getEconomyModule().service();
            String transactionId = "admin:" + java.util.UUID.randomUUID();
            var result = "add".equalsIgnoreCase(args[2])
                    ? economy.deposit(target.getUniqueId(), amount, transactionId, "Admin balance adjustment")
                    : economy.withdraw(target.getUniqueId(), amount, transactionId, "Admin balance adjustment");
            if (!result.successful()) {
                sender.sendMessage(ChatColor.RED + "Balance adjustment failed: " + result.message());
                return;
            }
            sender.sendMessage(ChatColor.GREEN + "Updated " + target.getName() + "'s balance to "
                    + result.balanceAfter().toPlainString() + ".");
            target.sendMessage(ChatColor.GOLD + "Your Platinum balance was updated by an administrator.");
        } catch (RuntimeException failure) {
            sender.sendMessage(ChatColor.RED + "Could not update that balance. Check the server log.");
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

        sender.sendMessage(ChatColor.GOLD + "PlatinumBridge • Server Health");
        sender.sendMessage(ChatColor.GRAY + "Server: " + Bukkit.getServer().getName()
                + " | API: " + Bukkit.getServer().getBukkitVersion());
        sender.sendMessage(ChatColor.GRAY + "Java: " + System.getProperty("java.version")
                + " | Runtime: " + System.getProperty("java.vm.name"));

        sender.sendMessage(ChatColor.GOLD + "Native Platinum modules");
        var modules = plugin.getModuleRegistry();
        if (modules == null) {
            sender.sendMessage(ChatColor.RED + "Module registry: NOT INITIALIZED");
        } else {
            for (var module : modules.snapshots()) {
                ChatColor colour = switch (module.state()) {
                    case ENABLED -> ChatColor.GREEN;
                    case DEGRADED, ENABLING, DISABLING, BLOCKED -> ChatColor.YELLOW;
                    case FAILED -> ChatColor.RED;
                    default -> ChatColor.GRAY;
                };
                sender.sendMessage(colour + module.id() + ChatColor.GRAY + " — " + module.state());
                if (!module.lastError().isBlank()) sender.sendMessage(ChatColor.RED + "  " + module.lastError());
            }
        }


        var rewards = plugin.getRewardsManager();
        if (rewards == null) {
            sender.sendMessage(ChatColor.RED + "RewardsManager: NOT INITIALIZED");
        } else {
            sender.sendMessage(ChatColor.GREEN + "RewardsManager: READY"
                    + ChatColor.GRAY + " | Providers: " + rewards.providerSnapshots().size()
                    + " | Ledger: " + (rewards.ledger().isAvailable() ? "available" : "unavailable"));
        }

        var moduleRegistry = plugin.getModuleRegistry();
        if (moduleRegistry == null) {
            sender.sendMessage(ChatColor.RED + "ModuleRegistry: NOT INITIALIZED");
        } else {
            long failed = moduleRegistry.snapshots().stream()
                    .filter(m -> m.state() == com.platinum.core.module.ModuleState.FAILED).count();
            sender.sendMessage(ChatColor.GRAY + "ModuleRegistry: " + modules.snapshots().size()
                    + " registered, " + failed + " failed");
        }
        sender.sendMessage(ChatColor.DARK_GRAY + "Read-only report • no reload or configuration changes performed.");
    }

    private void handlePlatformDiagnostics(CommandSender sender) {
        if (!requireCapability(sender, "admin.platform")) {
            return;
        }

        sender.sendMessage(ChatColor.GOLD + "PlatinumBridge • Cross-play diagnostics");
        sender.sendMessage(ChatColor.GRAY + "Backend: " + Bukkit.getName()
                + " | Minecraft/API: " + Bukkit.getBukkitVersion());
        sender.sendMessage(ChatColor.GRAY + "Java runtime: " + System.getProperty("java.version"));

        var platformModule = plugin.getPlatformModule();
        if (platformModule == null) {
            sender.sendMessage(ChatColor.RED + "Platform module: NOT INITIALIZED");
            return;
        }

        var service = platformModule.service();
        sender.sendMessage(ChatColor.GRAY + "Identity providers: "
                + (service.providerIds().isEmpty() ? "none registered" : String.join(", ", service.providerIds())));

        if (sender instanceof Player player) {
            var detected = service.resolve(player.getUniqueId());
            ChatColor colour = detected == com.platinum.core.platform.ClientPlatform.UNKNOWN
                    ? ChatColor.YELLOW : ChatColor.GREEN;
            sender.sendMessage(ChatColor.GRAY + "Your client platform: " + colour + detected);
        } else {
            sender.sendMessage(ChatColor.GRAY + "Client platform: console sender (not applicable)");
        }

        boolean geyserBackend = Bukkit.getPluginManager().isPluginEnabled("Geyser-Spigot")
                || Bukkit.getPluginManager().isPluginEnabled("Geyser");
        boolean floodgateBackend = Bukkit.getPluginManager().isPluginEnabled("floodgate")
                || Bukkit.getPluginManager().isPluginEnabled("Floodgate");
        sender.sendMessage(ChatColor.GRAY + "Backend-visible Geyser plugin: "
                + (geyserBackend ? ChatColor.GREEN + "present" : ChatColor.YELLOW + "not detected"));
        sender.sendMessage(ChatColor.GRAY + "Backend-visible Floodgate plugin: "
                + (floodgateBackend ? ChatColor.GREEN + "present" : ChatColor.YELLOW + "not detected"));
        sender.sendMessage(ChatColor.DARK_GRAY
                + "A MineKeep proxy-managed Geyser/Floodgate service may not appear in the backend plugin list.");
        sender.sendMessage(ChatColor.DARK_GRAY
                + "UNKNOWN is intentional when no trusted platform provider is connected; usernames are never guessed.");
        sender.sendMessage(ChatColor.DARK_GRAY
                + "Read-only report • no settings, packs, mappings or server files changed.");
    }

    private void handleModuleDiagnostics(CommandSender sender) {
        if (!requireCapability(sender, "admin.modules")) {
            return;
        }
        var registry = plugin.getModuleRegistry();
        if (registry == null) {
            sender.sendMessage(ChatColor.RED + "Module registry is unavailable.");
            return;
        }
        sender.sendMessage(ChatColor.GOLD + "PlatinumBridge • Module health");
        for (var module : registry.snapshots()) {
            ChatColor colour = switch (module.state()) {
                case ENABLED -> ChatColor.GREEN;
                case DEGRADED, ENABLING, DISABLING, BLOCKED -> ChatColor.YELLOW;
                case FAILED -> ChatColor.RED;
                default -> ChatColor.GRAY;
            };
            sender.sendMessage(colour + module.id() + ChatColor.GRAY + " — " + module.state());
            if (!module.lastError().isBlank()) sender.sendMessage(ChatColor.RED + "  " + module.lastError());
        }
    }

    private void handleDiagnostics(CommandSender sender, String[] args) {
        if (!requireCapability(sender, "developer.diagnostics")) return;
        var diagnostics = plugin.getDiagnosticService();
        if (diagnostics == null) {
            sender.sendMessage(ChatColor.RED + "Diagnostic service is unavailable.");
            return;
        }
        if (args.length > 1 && "report".equalsIgnoreCase(args[1])) {
            if (args.length != 2) {
                sender.sendMessage(ChatColor.YELLOW + "Usage: /platinum diagnostics report");
                return;
            }
            try {
                var report = diagnostics.writeReport();
                sender.sendMessage(ChatColor.GREEN + "Diagnostic report refreshed: "
                        + plugin.getDataFolder().toPath().relativize(report));
            } catch (java.io.IOException failure) {
                sender.sendMessage(ChatColor.RED + "Could not write the diagnostic report. Check the server log.");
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
                sender.sendMessage(ChatColor.YELLOW + "Usage: /platinum diagnostics search <words> [page]");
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
                sender.sendMessage(ChatColor.YELLOW + "Usage: /platinum diagnostics [page|search <words> [page]|report]");
                return;
            }
        } else if (args.length > 1) {
            sender.sendMessage(ChatColor.YELLOW + "Usage: /platinum diagnostics [page|search <words> [page]|report]");
            return;
        }

        int total = diagnostics.searchCount(query, null);
        int pageCount = Math.max(1, (total + 14) / 15);
        if (page >= pageCount) {
            sender.sendMessage(ChatColor.YELLOW + "That page does not exist. There are " + pageCount + " page(s).");
            return;
        }
        var entries = diagnostics.search(query, null, page * 15, 15);
        sender.sendMessage(ChatColor.GOLD + "PlatinumBridge • Diagnostic health • Page "
                + (page + 1) + "/" + pageCount);
        sender.sendMessage(ChatColor.GRAY + "Matching: " + total
                + " | Warnings: " + diagnostics.count(com.platinum.core.diagnostics.DiagnosticSeverity.WARNING)
                + " | Errors: " + diagnostics.count(com.platinum.core.diagnostics.DiagnosticSeverity.ERROR)
                + " | Critical: " + diagnostics.count(com.platinum.core.diagnostics.DiagnosticSeverity.CRITICAL)
                + " | Omitted: " + diagnostics.droppedEntries());
        for (var entry : entries) {
            ChatColor colour = switch (entry.severity()) {
                case INFO -> ChatColor.GRAY;
                case WARNING -> ChatColor.YELLOW;
                case ERROR, CRITICAL -> ChatColor.RED;
            };
            sender.sendMessage(colour + entry.id() + ChatColor.GRAY + " • "
                    + entry.system() + " / " + entry.phase() + " • x" + entry.occurrences());
            sender.sendMessage(ChatColor.WHITE + "  " + entry.message());
            if (entry.recovered()) sender.sendMessage(ChatColor.GREEN + "  Recovered: " + entry.recoveryMessage());
        }
        if (entries.isEmpty()) sender.sendMessage(ChatColor.GREEN + "No matching diagnostics.");
        sender.sendMessage(ChatColor.GRAY + "Use the Nether Star menu for the clickable dashboard.");
        if (sender instanceof Player player) new PlatinumMenu(plugin).showDiagnostics(player, page, query);
    }

    private void handleRewardDiagnostics(CommandSender sender, String[] args) {
        if (!requireCapability(sender, "admin.rewards")) {
            return;
        }
        var rewards = plugin.getRewardsManager();
        if (rewards == null) {
            sender.sendMessage(ChatColor.RED + "Reward manager is unavailable.");
            return;
        }
        var ledger = rewards.ledger();
        sender.sendMessage(ChatColor.GOLD + "PlatinumBridge • Reward diagnostics");
        sender.sendMessage(ChatColor.GRAY + "Ledger: "
                + (ledger.isAvailable() ? ChatColor.GREEN + "available" : ChatColor.RED + "UNAVAILABLE")
                + ChatColor.GRAY + " | Transactions: " + ledger.size());
        var counts = ledger.stateCounts();
        sender.sendMessage(ChatColor.GRAY + "Started: " + counts.get(RewardTransactionLedger.State.STARTED)
                + " | Completed: " + counts.get(RewardTransactionLedger.State.COMPLETED)
                + " | Failed: " + counts.get(RewardTransactionLedger.State.FAILED));
        var providers = rewards.providerSnapshots();
        sender.sendMessage(ChatColor.GRAY + "Registered providers: " + providers.size());
        for (var provider : providers) {
            sender.sendMessage(ChatColor.YELLOW + "• " + provider.id()
                    + ChatColor.DARK_GRAY + " (" + provider.implementation() + ")");
            sender.sendMessage(ChatColor.GRAY + "  Calls " + provider.invocations()
                    + " | Eligible " + provider.eligible() + " | Success " + provider.successes()
                    + " | Failures " + provider.failures() + " | Last: " + provider.lastOutcome());
            if (!provider.lastError().isBlank()) {
                sender.sendMessage(ChatColor.RED + "  Last error: " + provider.lastError());
            }
        }
        if (providers.isEmpty()) sender.sendMessage(ChatColor.RED + "No reward providers registered.");
        sender.sendMessage(ChatColor.GRAY + "STARTED/FAILED entries are not replayed automatically.");
        if (args.length >= 3 && "inspect".equalsIgnoreCase(args[1])) {
            try {
                RewardTransactionLedger.State state = ledger.state(args[2]);
                sender.sendMessage(ChatColor.GOLD + "Transaction " + args[2] + ": "
                        + (state == null ? ChatColor.GRAY + "NOT FOUND" : ChatColor.YELLOW + state.name()));
            } catch (IllegalArgumentException invalid) {
                sender.sendMessage(ChatColor.RED + "Invalid transaction ID.");
            }
        } else if (args.length > 1) {
            sender.sendMessage(ChatColor.YELLOW + "Usage: /platinum rewards [inspect <transaction-id>]");
        }
    }

    private void handleDeveloperSetting(CommandSender sender, String[] args) {
        if (!requireCapability(sender, "developer.settings")) {
            return;
        }
        if (args.length != 3) {
            sender.sendMessage(ChatColor.YELLOW + "Usage: /platinum setting <setting-id> <value>");
            sender.sendMessage(ChatColor.GRAY + "Example: /platinum setting movement.air-dash.multiplier 1.8");
            return;
        }
        double value;
        try {
            value = Double.parseDouble(args[2]);
            if (!Double.isFinite(value)) throw new NumberFormatException();
        } catch (NumberFormatException invalid) {
            sender.sendMessage(ChatColor.RED + "Enter a valid finite number.");
            return;
        }
        try {
            DeveloperSettingsService.ChangeResult result =
                    plugin.getAdminModule().developerSettings().request(sender, args[1], value);
            switch (result) {
                case CONFIRMATION_REQUIRED -> sender.sendMessage(ChatColor.YELLOW
                        + "Change staged for 30 seconds. Run /platinum confirm to apply or /platinum cancel to discard.");
                case APPLIED -> sender.sendMessage(ChatColor.GREEN + "Developer setting applied.");
                case DENIED -> sender.sendMessage(ChatColor.RED + "Permission denied.");
                case INVALID -> sender.sendMessage(ChatColor.RED + "Unknown setting or value outside its allowed range.");
                case FAILED -> sender.sendMessage(ChatColor.RED + "Setting could not be applied; check the server log.");
                case NO_PENDING_CHANGE -> sender.sendMessage(ChatColor.RED + "No pending change.");
            }
        } catch (IllegalStateException unavailable) {
            sender.sendMessage(ChatColor.RED + "Developer settings are currently unavailable.");
        }
    }

    private void handleProgressCommand(CommandSender sender, String[] args) {
        if (args.length > 2) {
            sender.sendMessage(ChatColor.YELLOW + "Usage: /platinum progress [online-player]");
            return;
        }
        Player target;
        if (args.length == 2) {
            if (!requireCapability(sender, "admin.panel")) {
                return;
            }
            target = Bukkit.getPlayerExact(args[1]);
        } else if (sender instanceof Player player) {
            target = player;
        } else {
            sender.sendMessage(ChatColor.YELLOW + "Usage: /platinum progress <online-player>");
            return;
        }
        if (target == null) {
            sender.sendMessage(ChatColor.RED + "That player must be online.");
            return;
        }
        try {
            PlayerProfile profile = plugin.getPlayerProfileModule().profiles()
                    .get(target.getUniqueId()).orElse(null);
            if (profile == null) {
                sender.sendMessage(ChatColor.RED + "The player's Platinum profile is not loaded.");
                return;
            }
            ProgressionService.ProgressSnapshot progress =
                    plugin.getProgressionService().snapshot(profile);
            sender.sendMessage(ChatColor.GOLD + "Platinum Progress • " + target.getName());
            sender.sendMessage(ChatColor.YELLOW + "Level " + progress.level()
                    + ChatColor.GRAY + "  |  Total XP: "
                    + String.format(java.util.Locale.US, "%,d", progress.totalExperience()));
            if (progress.maximumLevelReached()) {
                sender.sendMessage(ChatColor.GREEN + "Maximum Platinum level reached.");
                return;
            }
            long required = progress.nextLevelThreshold() - progress.currentLevelThreshold();
            int filled = (int) Math.round(progress.percentComplete() / 5.0D);
            filled = Math.max(0, Math.min(20, filled));
            String bar = ChatColor.GREEN + "■".repeat(filled)
                    + ChatColor.DARK_GRAY + "■".repeat(20 - filled);
            sender.sendMessage(bar + ChatColor.YELLOW + " "
                    + String.format(java.util.Locale.US, "%.1f%%", progress.percentComplete()));
            sender.sendMessage(ChatColor.GRAY + String.format(java.util.Locale.US, "%,d / %,d XP",
                    progress.experienceIntoLevel(), required)
                    + "  •  " + String.format(java.util.Locale.US, "%,d XP to Level %d",
                    progress.experienceRemaining(), progress.level() + 1));
        } catch (RuntimeException failure) {
            sender.sendMessage(ChatColor.RED + "Could not read Platinum progression right now.");
            plugin.getLogger().warning("Progress display failed: " + failure.getMessage());
        }
    }

    private void handleExperienceCommand(CommandSender sender, String[] args) {
        if (!requireCapability(sender, "admin.panel")) {
            return;
        }
        if (args.length != 4) {
            sender.sendMessage(ChatColor.YELLOW + "Usage: /platinum xp <online-player> <add|set> <amount>");
            return;
        }
        Player target = Bukkit.getPlayerExact(args[1]);
        if (target == null) {
            sender.sendMessage(ChatColor.RED + "That player must be online.");
            return;
        }
        long amount;
        try {
            amount = Long.parseLong(args[3]);
            if (amount < 0 || amount > 1_000_000_000_000L) throw new NumberFormatException();
        } catch (NumberFormatException invalid) {
            sender.sendMessage(ChatColor.RED + "Enter a whole XP amount between 0 and 1,000,000,000,000.");
            return;
        }
        try {
            var profiles = plugin.getPlayerProfileModule().profiles();
            PlayerProfile profile = profiles.get(target.getUniqueId()).orElse(null);
            if (profile == null) {
                sender.sendMessage(ChatColor.RED + "The player's Platinum profile is not loaded.");
                return;
            }
            long before = profile.experience();
            ProgressionService progression = plugin.getProgressionService();
            if ("add".equalsIgnoreCase(args[2])) {
                progression.addExperience(profile, amount);
            } else if ("set".equalsIgnoreCase(args[2])) {
                progression.setExperience(profile, amount);
            } else {
                sender.sendMessage(ChatColor.YELLOW + "Mode must be add or set.");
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
            boolean audited = plugin.getAuditModule().audit().record(sender.getName(),
                    sender instanceof Player actor ? actor.getUniqueId() : null,
                    "admin.profile.xp", target.getUniqueId().toString(), "SUCCESS",
                    "mode=" + args[2].toLowerCase(java.util.Locale.ROOT)
                            + ", before=" + before + ", after=" + after + ", level=" + resultingLevel);
            if (!audited) plugin.getLogger().severe("Audit record rejected for XP change to " + target.getUniqueId());
            sender.sendMessage(ChatColor.GREEN + "Updated " + target.getName()
                    + "'s Platinum XP: " + before + " -> " + after + " (Level " + resultingLevel + ").");
            target.sendMessage(ChatColor.YELLOW + "Your Platinum XP and level were updated by staff.");
        } catch (ArithmeticException overflow) {
            sender.sendMessage(ChatColor.RED + "That XP adjustment would exceed the supported limit.");
        } catch (Exception failure) {
            sender.sendMessage(ChatColor.RED + "Could not save the XP change. Check the server log.");
            plugin.getLogger().severe("XP adjustment failed for " + target.getUniqueId()
                    + ": " + failure.getMessage());
        }
    }

    private void handleLevelCommand(CommandSender sender, String[] args) {
        if (!requireCapability(sender, "admin.panel")) {
            return;
        }
        int maximumLevel = plugin.getProgressionService().maximumLevel();
        if (args.length != 4 || !"set".equalsIgnoreCase(args[2])) {
            sender.sendMessage(ChatColor.YELLOW + "Usage: /platinum level <online-player> set <1-" + maximumLevel + ">");
            return;
        }
        Player target = Bukkit.getPlayerExact(args[1]);
        if (target == null) {
            sender.sendMessage(ChatColor.RED + "That player must be online.");
            return;
        }
        try {
            int level = Integer.parseInt(args[3]);
            if (level < 1 || level > maximumLevel) throw new NumberFormatException();
            var profiles = plugin.getPlayerProfileModule().profiles();
            PlayerProfile profile = profiles.get(target.getUniqueId()).orElse(null);
            if (profile == null) {
                sender.sendMessage(ChatColor.RED + "The player's Platinum profile is not loaded.");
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
            boolean audited = plugin.getAuditModule().audit().record(sender.getName(),
                    sender instanceof Player actor ? actor.getUniqueId() : null,
                    "admin.profile.level", target.getUniqueId().toString(), "SUCCESS",
                    "before_level=" + beforeLevel + ", after_level=" + level
                            + ", resulting_xp=" + profile.experience());
            if (!audited) plugin.getLogger().severe("Audit record rejected for level change to " + target.getUniqueId());
            sender.sendMessage(ChatColor.GREEN + "Set " + target.getName() + "'s Platinum level to "
                    + level + " (XP: " + profile.experience() + ").");
        } catch (NumberFormatException invalid) {
            sender.sendMessage(ChatColor.RED + "Level must be a whole number from 1 to " + maximumLevel + ".");
        } catch (Exception failure) {
            sender.sendMessage(ChatColor.RED + "Could not save the level change. Check the server log.");
            plugin.getLogger().severe("Level adjustment failed: " + failure.getMessage());
        }
    }

    private void handleSleeveCommand(CommandSender sender, String[] args) {
        if (!requireCapability(sender, "developer.tools")) {
            return;
        }
        if (!(sender instanceof Player player)) {
            sender.sendMessage("Sleeve testing is only available in-game.");
            return;
        }
        if (args.length < 2 || args.length > 3) {
            player.sendMessage(ChatColor.YELLOW + "Usage: /platinum sleeves <status|give> [01-05]");
            return;
        }

        var modules = plugin.getModuleRegistry();
        if (modules == null || modules.stateOf("sleeves") != com.platinum.core.module.ModuleState.ENABLED) {
            player.sendMessage(ChatColor.RED + "The Sleeve sandbox is disabled. Enable core.modules.sleeves.enabled on a development server and restart.");
            return;
        }

        if ("status".equalsIgnoreCase(args[1])) {
            try {
                PlayerProfile profile = plugin.getPlayerProfileModule().profiles().getOrLoad(player.getUniqueId());
                String owned = profile.ownedSleeves().isEmpty() ? "none"
                        : profile.ownedSleeves().stream().map(Object::toString)
                        .sorted().collect(java.util.stream.Collectors.joining(", "));
                String equipped = profile.equippedSleeve().map(Object::toString).orElse("none");
                player.sendMessage(ChatColor.LIGHT_PURPLE + "Sleeves owned: " + ChatColor.WHITE + owned);
                player.sendMessage(ChatColor.LIGHT_PURPLE + "Equipped: " + ChatColor.WHITE + equipped);
            } catch (java.io.IOException | RuntimeException failure) {
                player.sendMessage(ChatColor.RED + "Could not load your Sleeve test profile.");
                plugin.getLogger().warning("Sleeve test profile load failed for " + player.getUniqueId()
                        + ": " + failure.getMessage());
            }
            return;
        }

        if (!"give".equalsIgnoreCase(args[1]) || args.length != 3) {
            player.sendMessage(ChatColor.YELLOW + "Usage: /platinum sleeves <status|give> [01-05]");
            return;
        }

        String number = args[2].trim();
        if (!number.matches("0[1-5]")) {
            player.sendMessage(ChatColor.RED + "Choose a prototype number from 01 to 05.");
            return;
        }
        int index = Integer.parseInt(number) - 1;
        var sleeveId = com.platinum.core.sleeve.SleeveIds.all().get(index);
        int emptySlot = player.getInventory().firstEmpty();
        if (emptySlot < 0) {
            player.sendMessage(ChatColor.RED + "Free an inventory slot before requesting a prototype.");
            return;
        }
        try {
            player.getInventory().setItem(emptySlot, plugin.getSleeveModule().items().createPrototype(sleeveId));
            player.sendMessage(ChatColor.GREEN + "Issued developer prototype " + number
                    + " (" + sleeveId + "). Right-click it to equip.");
        } catch (RuntimeException failure) {
            player.sendMessage(ChatColor.RED + "Could not create that Sleeve prototype.");
            plugin.getLogger().warning("Sleeve prototype issue failed for " + player.getUniqueId()
                    + ": " + failure.getMessage());
        }
    }

    private void handleAbilitiesList(CommandSender sender, String[] args) {
        if (args.length > 2) {
            sender.sendMessage(ChatColor.YELLOW + "Usage: /platinum abilities [online-player]");
            return;
        }
        Player target;
        if (args.length == 2) {
            if (!requireCapability(sender, "admin.panel")) {
                return;
            }
            target = Bukkit.getPlayerExact(args[1]);
        } else if (sender instanceof Player player) {
            target = player;
        } else {
            sender.sendMessage(ChatColor.YELLOW + "Usage: /platinum abilities <online-player>");
            return;
        }
        if (target == null) {
            sender.sendMessage(ChatColor.RED + "That player must be online.");
            return;
        }
        try {
            PlayerProfile profile = plugin.getPlayerProfileModule().profiles()
                    .get(target.getUniqueId()).orElse(null);
            if (profile == null) {
                sender.sendMessage(ChatColor.RED + "The player's Platinum profile is not loaded.");
                return;
            }
            var definitions = plugin.getAbilityModule().service().definitions();
            var unlockRules = plugin.getProgressionUnlockService().configuredUnlocks();
            sender.sendMessage(ChatColor.GOLD + "Platinum Abilities • " + target.getName());
            if (definitions.isEmpty()) {
                sender.sendMessage(ChatColor.GRAY + "No abilities are currently registered.");
                return;
            }
            for (String abilityId : definitions.keySet()) {
                Integer requiredLevel = unlockRules.get(abilityId);
                if (requiredLevel != null && !profile.hasAbility(abilityId)) {
                    sender.sendMessage(ChatColor.RED + "LOCKED " + ChatColor.GRAY + abilityId
                            + ChatColor.DARK_GRAY + " • Requires level " + requiredLevel);
                } else if (profile.hasAbility(abilityId) || requiredLevel == null) {
                    sender.sendMessage(ChatColor.GREEN + "AVAILABLE " + ChatColor.GRAY + abilityId);
                } else {
                    sender.sendMessage(ChatColor.GRAY + "UNAVAILABLE " + abilityId);
                }
            }
        } catch (RuntimeException unavailable) {
            sender.sendMessage(ChatColor.RED + "The ability system is currently unavailable.");
            plugin.getLogger().warning("Ability list failed: " + unavailable.getMessage());
        }
    }

    private void handleAbilityCommand(CommandSender sender, String[] args) {
        if (!requireCapability(sender, "admin.panel")) {
            return;
        }
        if (args.length != 4 || !("unlock".equalsIgnoreCase(args[2]) || "revoke".equalsIgnoreCase(args[2]))) {
            sender.sendMessage(ChatColor.YELLOW + "Usage: /platinum ability <online-player> <unlock|revoke> <ability-id>");
            return;
        }
        Player target = Bukkit.getPlayerExact(args[1]);
        if (target == null) {
            sender.sendMessage(ChatColor.RED + "That player must be online.");
            return;
        }
        try {
            String abilityId = args[3].trim().toLowerCase(java.util.Locale.ROOT);
            if (!abilityId.matches("[a-z0-9][a-z0-9._-]{0,63}")) {
                sender.sendMessage(ChatColor.RED + "Use a valid ability ID (letters, numbers, dot, underscore or hyphen).");
                return;
            }
            var profiles = plugin.getPlayerProfileModule().profiles();
            PlayerProfile profile = profiles.get(target.getUniqueId()).orElse(null);
            if (profile == null) {
                sender.sendMessage(ChatColor.RED + "The player's Platinum profile is not loaded.");
                return;
            }
            boolean unlock = "unlock".equalsIgnoreCase(args[2]);
            boolean already = profile.hasAbility(abilityId);
            if (already == unlock) {
                sender.sendMessage(ChatColor.YELLOW + "That ability is already " + (unlock ? "unlocked." : "locked."));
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
            boolean audited = plugin.getAuditModule().audit().record(sender.getName(),
                    sender instanceof Player actor ? actor.getUniqueId() : null,
                    unlock ? "admin.profile.ability_unlock" : "admin.profile.ability_revoke",
                    target.getUniqueId().toString(), "SUCCESS", "ability=" + abilityId);
            if (!audited) plugin.getLogger().severe("Audit record rejected for ability change to " + target.getUniqueId());
            sender.sendMessage(ChatColor.GREEN + (unlock ? "Unlocked " : "Revoked ") + abilityId
                    + (unlock ? " for " : " from ") + target.getName() + ".");
        } catch (Exception failure) {
            sender.sendMessage(ChatColor.RED + "Could not save the ability change. Check the server log.");
            plugin.getLogger().severe("Ability adjustment failed: " + failure.getMessage());
        }
    }

    private void openMain(Player player) {
        Inventory inventory = inventory(27, "PlatinumBridge", "main");
        inventory.setItem(11, item(Material.COMPASS, ChatColor.AQUA + "Admin Mode",
                "Server overview and administration tools."));
        inventory.setItem(15, item(Material.REDSTONE, ChatColor.LIGHT_PURPLE + "Developer Mode",
                "Validated technical settings and diagnostics.",
                player.hasPermission("platinum.developer") ? "Access available" : "Requires platinum.developer"));
        inventory.setItem(22, item(Material.BARRIER, ChatColor.GRAY + "Close", "Close this panel."));
        player.openInventory(inventory);
    }

    private void openAdmin(Player player) {
        Inventory inventory = inventory(27, "PlatinumBridge • Admin", "admin");
        inventory.setItem(10, item(Material.BOOK, ChatColor.AQUA + "Module foundation",
                "Profiles, abilities, combat, items, UI, audit, economy and admin."));
        inventory.setItem(13, item(Material.GOLD_INGOT, ChatColor.GOLD + "Economy gateway",
                "Native Platinum balances are stored in the plugin data folder.",
                "Legacy balances are not imported automatically."));
        inventory.setItem(15, item(Material.PLAYER_HEAD, ChatColor.AQUA + "Online players",
                "Inspect loaded Platinum profiles."));
        inventory.setItem(16, item(Material.SHIELD, ChatColor.GREEN + "Safety",
                "Existing mechanics and external providers remain active.",
                "No live configuration is changed by this panel."));
        inventory.setItem(22, item(Material.ARROW, ChatColor.YELLOW + "Back", "Return to the main panel."));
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
            player.sendMessage(ChatColor.RED + "Developer settings are currently unavailable.");
            return;
        }
        inventory.setItem(4, item(Material.REDSTONE_TORCH, ChatColor.LIGHT_PURPLE + "Developer Mode",
                "Only code-registered settings can be changed.",
                "Sensitive settings require /platinum confirm."));
        int slot = 10;
        for (Map.Entry<String, String> setting : settings.entrySet()) {
            if (slot >= 44) break;
            inventory.setItem(slot++, item(Material.PAPER, ChatColor.WHITE + setting.getKey(),
                    setting.getValue()));
        }
        if (settings.isEmpty()) {
            inventory.setItem(22, item(Material.GRAY_DYE, ChatColor.GRAY + "No settings registered yet",
                    "The validated settings service is ready.",
                    "Gameplay controls will appear here when registered."));
        }
        inventory.setItem(49, item(Material.ARROW, ChatColor.YELLOW + "Back", "Return to the main panel."));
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
                        String playerName = ChatColor.stripColor(clicked.getItemMeta().getDisplayName());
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
                54, "PlatinumBridge • Online Players");
        List<Player> online = new ArrayList<>(Bukkit.getOnlinePlayers());
        online.sort(java.util.Comparator.comparing(Player::getName, String.CASE_INSENSITIVE_ORDER));
        int start = Math.max(0, page) * 36;
        for (int index = start; index < Math.min(online.size(), start + 36); index++) {
            Player target = online.get(index);
            inventory.setItem(index - start, item(Material.PLAYER_HEAD, ChatColor.AQUA + target.getName(),
                    "Click to inspect Platinum profile.", "UUID: " + target.getUniqueId()));
        }
        if (online.isEmpty()) inventory.setItem(22, item(Material.GRAY_DYE, ChatColor.GRAY + "No players online"));
        if (page > 0) inventory.setItem(45, item(Material.ARROW, ChatColor.YELLOW + "Previous page"));
        if (start + 36 < online.size()) inventory.setItem(53, item(Material.ARROW, ChatColor.YELLOW + "Next page"));
        inventory.setItem(49, item(Material.ARROW, ChatColor.YELLOW + "Back", "Return to Admin Mode."));
        viewer.openInventory(inventory);
    }

    private void openPlayerProfile(Player viewer, Player target) {
        Inventory inventory = inventory(54, "PlatinumBridge • " + target.getName(), "profile");
        PlayerProfile profile = null;
        try {
            profile = plugin.getPlayerProfileModule().profiles().get(target.getUniqueId()).orElse(null);
        } catch (IllegalStateException unavailable) {
            viewer.sendMessage(ChatColor.RED + "Player profile service is unavailable.");
            return;
        }
        inventory.setItem(4, item(Material.PLAYER_HEAD, ChatColor.AQUA + target.getName(),
                "UUID: " + target.getUniqueId(), "Online: " + target.isOnline()));
        if (profile == null) {
            inventory.setItem(22, item(Material.BARRIER, ChatColor.RED + "Profile not loaded",
                    "No profile values are displayed until loading succeeds."));
        } else {
            inventory.setItem(20, item(Material.EXPERIENCE_BOTTLE, ChatColor.GREEN + "Platinum XP",
                    "XP: " + profile.experience(), "Level: " + profile.level()));
            inventory.setItem(24, item(Material.ENCHANTED_BOOK, ChatColor.LIGHT_PURPLE + "Unlocked abilities",
                    profile.unlockedAbilities().isEmpty() ? "None unlocked"
                            : String.join(", ", profile.unlockedAbilities())));
            inventory.setItem(31, item(Material.PAPER, ChatColor.YELLOW + "Profile statistics",
                    "Tracked stats: " + profile.statistics().size(),
                    "Values are Platinum-owned only."));
        }
        inventory.setItem(49, item(Material.ARROW, ChatColor.YELLOW + "Back", "Return to online players."));
        viewer.openInventory(inventory);
    }

    private Inventory inventory(int size, String title, String page) {
        return Bukkit.createInventory(new PanelHolder(page, 0), size, title);
    }

    private static ItemStack item(Material material, String name, String... lore) {
        ItemStack stack = new ItemStack(material);
        ItemMeta meta = stack.getItemMeta();
        meta.setDisplayName(name);
        List<String> lines = new ArrayList<>();
        for (String line : lore) lines.add(ChatColor.GRAY + line);
        meta.setLore(lines);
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
