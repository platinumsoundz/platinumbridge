package com.platinum.core.explorer;

import com.platinum.Platinum;
import com.platinum.core.world.WorldProfileContext;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.serializer.legacy.LegacyComponentSerializer;
import org.bukkit.Location;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.TabCompleter;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

import java.io.IOException;
import java.time.Instant;
import java.util.List;

/** Player Atlas journal and personal waypoint commands. */
public final class AtlasCommand implements CommandExecutor, TabCompleter {
    private static String legacyColor(NamedTextColor color) {
        String serialized = LegacyComponentSerializer.legacySection()
                .serialize(Component.text(" ", color));
        return serialized.substring(0, 2);
    }

    private final Platinum plugin;

    public AtlasCommand(Platinum plugin) {
        this.plugin = java.util.Objects.requireNonNull(plugin, "plugin");
        if (this.plugin.storageScope().isTest()) {
            throw new IllegalStateException("The World Atlas command is unavailable in Test Mode.");
        }
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!(sender instanceof Player player)) {
            sender.sendMessage("The World Atlas is available in-game.");
            return true;
        }
        if (!plugin.getCapabilityService().allows(player, "explorer.atlas")) {
            player.sendMessage(legacyColor(NamedTextColor.RED) + "You do not have permission to use the Atlas.");
            return true;
        }

        try {
            ExplorerModule explorer = plugin.getExplorerModule();
            WorldProfileContext context = plugin.getWorldProfileContext(player);
            if (args.length > 0 && args[0].equalsIgnoreCase("waypoint")) {
                return handleWaypoints(player, explorer, context, args);
            }
            if (args.length > 0 && !args[0].equalsIgnoreCase("list")) {
                player.sendMessage(legacyColor(NamedTextColor.YELLOW) + "Usage: /atlas [list] or /atlas waypoint <add|list|remove> [name]");
                return true;
            }
            showJournal(player, explorer, context);
        } catch (IllegalStateException unavailable) {
            player.sendMessage(legacyColor(NamedTextColor.RED) + "The World Atlas is currently unavailable.");
        }
        return true;
    }

    @Override
    public List<String> onTabComplete(CommandSender sender, Command command, String alias, String[] args) {
        if (!(sender instanceof Player player) || plugin.getCapabilityService() == null
                || !plugin.getCapabilityService().allows(player, "explorer.atlas")) {
            return List.of();
        }
        if (args.length == 1) {
            return AtlasCommandSuggestions.filter(args[0], AtlasCommandSuggestions.rootActions());
        }
        if (args.length == 2 && "waypoint".equalsIgnoreCase(args[0])) {
            return AtlasCommandSuggestions.filter(args[1], AtlasCommandSuggestions.waypointActions());
        }
        if (args.length == 3 && "waypoint".equalsIgnoreCase(args[0])
                && ("remove".equalsIgnoreCase(args[1]) || "compass".equalsIgnoreCase(args[1]))) {
            try {
                ExplorerModule explorer = plugin.getExplorerModule();
                if (explorer == null) return List.of();
                WorldProfileContext context = plugin.getWorldProfileContext(player);
                List<String> names = explorer.waypointStore().list(
                        context.worldName(), context.profile().id(), player.getUniqueId())
                        .stream().map(AtlasWaypoint::name).toList();
                return AtlasCommandSuggestions.filter(args[2], names);
            } catch (RuntimeException unavailable) {
                return List.of();
            }
        }
        return List.of();
    }

    private void showJournal(Player player, ExplorerModule explorer, WorldProfileContext context) {
        List<DiscoveryRecord> records = explorer.discoveries().recordsForPlayer(player.getUniqueId())
                .stream()
                .filter(record -> record.worldName().equalsIgnoreCase(context.worldName())
                        && record.profileId().equalsIgnoreCase(context.profile().id()))
                .toList();

        player.sendMessage(legacyColor(NamedTextColor.GOLD) + "World Atlas " + legacyColor(NamedTextColor.GRAY) + "— "
                + legacyColor(NamedTextColor.YELLOW) + context.profile().id());
        player.sendMessage(legacyColor(NamedTextColor.GRAY) + "Discoveries: " + legacyColor(NamedTextColor.WHITE) + records.size());
        try {
            long points = explorer.rewardLedger().balance(
                    context.worldName(), context.profile().id(), player.getUniqueId());
            player.sendMessage(legacyColor(NamedTextColor.GRAY) + "Atlas points: " + legacyColor(NamedTextColor.GOLD) + points);
        } catch (IllegalStateException unavailable) {
            player.sendMessage(legacyColor(NamedTextColor.GRAY) + "Atlas points: " + legacyColor(NamedTextColor.DARK_GRAY) + "unavailable");
        }
        try {
            int waypoints = explorer.waypointStore().list(
                    context.worldName(), context.profile().id(), player.getUniqueId()).size();
            player.sendMessage(legacyColor(NamedTextColor.GRAY) + "Waypoints: " + legacyColor(NamedTextColor.WHITE) + waypoints
                    + "/" + AtlasWaypointStore.MAXIMUM_PER_PLAYER_SCOPE);
        } catch (IllegalStateException unavailable) {
            player.sendMessage(legacyColor(NamedTextColor.GRAY) + "Waypoints: " + legacyColor(NamedTextColor.DARK_GRAY) + "unavailable");
        }
        for (DiscoveryRecord record : records.stream().limit(12).toList()) {
            String name = explorer.landmarkCatalog().landmarks().stream()
                    .filter(item -> item.discoveryId().equalsIgnoreCase(record.discoveryId()))
                    .map(AtlasLandmark::displayName)
                    .findFirst().orElse(record.discoveryId());
            player.sendMessage(legacyColor(NamedTextColor.YELLOW) + " • " + legacyColor(NamedTextColor.WHITE) + name);
        }
        if (records.size() > 12) {
            player.sendMessage(legacyColor(NamedTextColor.GRAY) + "And " + (records.size() - 12) + " more...");
        }
    }

    private boolean handleWaypoints(Player player, ExplorerModule explorer,
                                    WorldProfileContext context, String[] args) {
        if (args.length < 2) {
            player.sendMessage(legacyColor(NamedTextColor.YELLOW) + "Usage: /atlas waypoint <add|list|remove|compass> [name]");
            return true;
        }
        AtlasWaypointStore store;
        try {
            store = explorer.waypointStore();
        } catch (IllegalStateException unavailable) {
            player.sendMessage(legacyColor(NamedTextColor.RED) + "Atlas waypoint storage is unavailable.");
            return true;
        }

        String action = args[1].toLowerCase(java.util.Locale.ROOT);
        if (action.equals("list")) {
            List<AtlasWaypoint> waypoints = store.list(
                    context.worldName(), context.profile().id(), player.getUniqueId());
            player.sendMessage(legacyColor(NamedTextColor.GOLD) + "Your Atlas waypoints (" + waypoints.size() + "):");
            if (waypoints.isEmpty()) player.sendMessage(legacyColor(NamedTextColor.GRAY) + "No saved waypoints in this world.");
            for (AtlasWaypoint waypoint : waypoints) {
                player.sendMessage(legacyColor(NamedTextColor.YELLOW) + waypoint.name() + legacyColor(NamedTextColor.GRAY) + " — "
                        + legacyColor(NamedTextColor.WHITE) + String.format(java.util.Locale.ROOT, "%.1f, %.1f, %.1f",
                        waypoint.x(), waypoint.y(), waypoint.z()));
            }
            return true;
        }

        if (args.length != 3) {
            player.sendMessage(legacyColor(NamedTextColor.YELLOW) + "Usage: /atlas waypoint " + action + " <name>");
            return true;
        }
        try {
            String name = AtlasWaypoint.normalizeName(args[2]);
            if (action.equals("add")) {
                Location location = player.getLocation();
                boolean added = store.add(new AtlasWaypoint(context.worldName(), context.profile().id(),
                        player.getUniqueId(), name, location.getX(), location.getY(), location.getZ(),
                        location.getYaw(), location.getPitch(), Instant.now()));
                player.sendMessage(added
                        ? legacyColor(NamedTextColor.GREEN) + "Saved Atlas waypoint '" + name + "' in this world."
                        : legacyColor(NamedTextColor.YELLOW) + "You already have a waypoint with that name here.");
            } else if (action.equals("remove")) {
                boolean removed = store.remove(context.worldName(), context.profile().id(),
                        player.getUniqueId(), name);
                player.sendMessage(removed
                        ? legacyColor(NamedTextColor.GREEN) + "Removed Atlas waypoint '" + name + "'."
                        : legacyColor(NamedTextColor.YELLOW) + "No waypoint with that name exists in this world.");
            } else if (action.equals("compass")) {
                AtlasWaypoint waypoint = store.find(context.worldName(), context.profile().id(),
                        player.getUniqueId(), name).orElse(null);
                if (waypoint == null) {
                    player.sendMessage(legacyColor(NamedTextColor.YELLOW) + "No waypoint with that name exists in this world.");
                } else {
                    player.setCompassTarget(new Location(player.getWorld(), waypoint.x(), waypoint.y(),
                            waypoint.z(), waypoint.yaw(), waypoint.pitch()));
                    player.sendMessage(legacyColor(NamedTextColor.GREEN) + "Compass now points to '" + name + "'.");
                }
            } else {
                player.sendMessage(legacyColor(NamedTextColor.YELLOW) + "Usage: /atlas waypoint <add|list|remove|compass> [name]");
            }
        } catch (IOException failure) {
            player.sendMessage(legacyColor(NamedTextColor.RED) + "Waypoint storage failed; your existing Atlas data was preserved.");
        } catch (IllegalArgumentException | IllegalStateException invalid) {
            player.sendMessage(legacyColor(NamedTextColor.RED) + invalid.getMessage());
        }
        return true;
    }
}
