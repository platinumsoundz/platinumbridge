package com.platinum.core.explorer;

import com.platinum.Platinum;
import com.platinum.core.world.WorldProfileContext;
import org.bukkit.ChatColor;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

import java.util.List;

/** Player-facing read-only Atlas journal for the current world/profile. */
public final class AtlasCommand implements CommandExecutor {
    private final Platinum plugin;

    public AtlasCommand(Platinum plugin) {
        this.plugin = plugin;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!(sender instanceof Player player)) {
            sender.sendMessage("The Atlas journal is available in-game.");
            return true;
        }
        if (!player.hasPermission("platinum.explorer.atlas")) {
            player.sendMessage(ChatColor.RED + "You do not have permission to view the Atlas.");
            return true;
        }

        try {
            ExplorerModule explorer = plugin.getExplorerModule();
            WorldProfileContext context = plugin.getWorldProfileContext(player);
            List<DiscoveryRecord> records = explorer.discoveries().recordsForPlayer(player.getUniqueId())
                    .stream()
                    .filter(record -> record.worldName().equalsIgnoreCase(context.worldName())
                            && record.profileId().equalsIgnoreCase(context.profile().id()))
                    .toList();

            player.sendMessage(ChatColor.GOLD + "World Atlas " + ChatColor.GRAY + "— "
                    + ChatColor.YELLOW + context.profile().id());
            player.sendMessage(ChatColor.GRAY + "Discoveries: " + ChatColor.WHITE + records.size());
            try {
                long points = explorer.rewardLedger().balance(
                        context.worldName(), context.profile().id(), player.getUniqueId());
                player.sendMessage(ChatColor.GRAY + "Atlas points: " + ChatColor.GOLD + points);
            } catch (IllegalStateException unavailable) {
                player.sendMessage(ChatColor.GRAY + "Atlas points: " + ChatColor.DARK_GRAY + "unavailable");
            }
            for (DiscoveryRecord record : records.stream().limit(12).toList()) {
                String name = explorer.landmarkCatalog().landmarks().stream()
                        .filter(item -> item.discoveryId().equalsIgnoreCase(record.discoveryId()))
                        .map(AtlasLandmark::displayName)
                        .findFirst().orElse(record.discoveryId());
                player.sendMessage(ChatColor.YELLOW + " • " + ChatColor.WHITE + name);
            }
            if (records.size() > 12) {
                player.sendMessage(ChatColor.GRAY + "And " + (records.size() - 12) + " more...");
            }
        } catch (IllegalStateException unavailable) {
            player.sendMessage(ChatColor.RED + "The World Atlas is currently unavailable.");
        }
        return true;
    }
}
