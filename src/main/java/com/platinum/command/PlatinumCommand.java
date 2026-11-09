package com.platinum.command;

import com.platinum.Platinum;
import com.platinum.core.admin.DeveloperSettingsService;
import com.platinum.core.profile.PlayerProfile;
import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.Material;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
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
 * First usable in-game entry point for Platinum's control surfaces.
 * This initial panel is intentionally read-only: it exposes only services
 * that are actually wired, rather than presenting unfinished controls.
 */
public final class PlatinumCommand implements CommandExecutor, Listener {

    private final Platinum plugin;

    public PlatinumCommand(Platinum plugin) {
        this.plugin = plugin;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (args.length > 0 && "xp".equalsIgnoreCase(args[0])) {
            handleExperienceCommand(sender, args);
            return true;
        }
        if (args.length > 0 && ("confirm".equalsIgnoreCase(args[0]) || "cancel".equalsIgnoreCase(args[0]))) {
            if (!sender.hasPermission("platinum.developer")) {
                sender.sendMessage(ChatColor.RED + "Developer Mode requires platinum.developer.");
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
            sender.sendMessage("Use /platinum in-game to open the control panel.");
            return true;
        }
        if (!player.hasPermission("platinum.admin")) {
            player.sendMessage(ChatColor.RED + "You do not have permission to use Platinum administration.");
            return true;
        }
        openMain(player);
        return true;
    }


    private void handleExperienceCommand(CommandSender sender, String[] args) {
        if (!sender.hasPermission("platinum.admin")) {
            sender.sendMessage(ChatColor.RED + "You do not have permission to adjust Platinum XP.");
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
            long after;
            if ("add".equalsIgnoreCase(args[2])) {
                after = Math.addExact(before, amount);
            } else if ("set".equalsIgnoreCase(args[2])) {
                after = amount;
            } else {
                sender.sendMessage(ChatColor.YELLOW + "Mode must be add or set.");
                return;
            }
            profile.setExperience(after);
            profiles.save(target.getUniqueId());
            plugin.getAuditModule().audit().record(sender.getName(),
                    sender instanceof Player actor ? actor.getUniqueId() : null,
                    "admin.profile.xp", target.getUniqueId().toString(), "SUCCESS",
                    "mode=" + args[2].toLowerCase(java.util.Locale.ROOT)
                            + ", before=" + before + ", after=" + after);
            sender.sendMessage(ChatColor.GREEN + "Updated " + target.getName()
                    + "'s Platinum XP: " + before + " → " + after + ".");
            target.sendMessage(ChatColor.YELLOW + "Your Platinum XP was updated by staff.");
        } catch (ArithmeticException overflow) {
            sender.sendMessage(ChatColor.RED + "That XP adjustment would exceed the supported limit.");
        } catch (Exception failure) {
            sender.sendMessage(ChatColor.RED + "Could not save the XP change. Check the server log.");
            plugin.getLogger().severe("XP adjustment failed for " + target.getUniqueId()
                    + ": " + failure.getMessage());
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
                "Vault provider gateway is available when Vault is installed.",
                "Legacy balances have not been migrated."));
        inventory.setItem(15, item(Material.PLAYER_HEAD, ChatColor.AQUA + "Online players",
                "Inspect loaded Platinum profiles."));
        inventory.setItem(16, item(Material.SHIELD, ChatColor.GREEN + "Safety",
                "Existing mechanics and external providers remain active.",
                "No live configuration is changed by this panel."));
        inventory.setItem(22, item(Material.ARROW, ChatColor.YELLOW + "Back", "Return to the main panel."));
        player.openInventory(inventory);
    }

    private void openDeveloper(Player player) {
        if (!player.hasPermission("platinum.developer")) {
            player.sendMessage(ChatColor.RED + "Developer Mode requires platinum.developer.");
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
        Inventory inventory = inventory(54, "PlatinumBridge • Online Players", "players");
        List<Player> online = new ArrayList<>(Bukkit.getOnlinePlayers());
        online.sort(java.util.Comparator.comparing(Player::getName, String.CASE_INSENSITIVE_ORDER));
        int start = Math.max(0, page) * 36;
        for (int index = start; index < Math.min(online.size(), start + 36); index++) {
            Player target = online.get(index);
            inventory.setItem(index - start, item(Material.PLAYER_HEAD, ChatColor.AQUA + target.getName(),
                    "Click to inspect Platinum profile.", "UUID: " + target.getUniqueId()));
        }
        if (online.isEmpty()) inventory.setItem(22, item(Material.GRAY_DYE, ChatColor.GRAY + "No players online"));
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
        return Bukkit.createInventory(new PanelHolder(page), size, title);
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
        private PanelHolder(String page) { this.page = page; }
        @Override public Inventory getInventory() { return null; }
    }
}
