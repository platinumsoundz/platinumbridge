package com.platinum.menu;

import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

/**
 * Safe command entry point for the existing external Platinum shop menu.
 *
 * The previous join/respawn listener forcibly placed a Nether Star in hotbar
 * slot 8, which could overwrite a player's item. Menu access is now explicit
 * through /menu and never modifies player inventory.
 */
public final class PlatinumMenu implements CommandExecutor {

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!(sender instanceof Player player)) {
            sender.sendMessage("The Platinum menu can only be opened in-game.");
            return true;
        }

        if (Bukkit.getPluginCommand("shop_menu") == null) {
            player.sendMessage(ChatColor.RED
                    + "The Platinum menu is currently unavailable because its menu provider is not installed.");
            return true;
        }

        if (!player.performCommand("shop_menu")) {
            player.sendMessage(ChatColor.RED + "The Platinum menu could not be opened.");
        }
        return true;
    }
}
