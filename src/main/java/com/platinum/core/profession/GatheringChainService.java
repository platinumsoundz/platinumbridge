package com.platinum.core.profession;

import com.platinum.core.module.ModuleContext;
import org.bukkit.GameMode;
import org.bukkit.Material;
import org.bukkit.block.Block;
import org.bukkit.block.data.type.Leaves;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.BlockBreakEvent;

import java.util.ArrayDeque;
import java.util.HashSet;
import java.util.Queue;
import java.util.Set;
import java.util.UUID;

/**
 * Optional bounded chain gathering. Every extra block is broken through
 * Player.breakBlock so ordinary BlockBreakEvent protection plugins still see
 * and may cancel each individual block.
 */
public final class GatheringChainService implements Listener {
    private final ModuleContext context;
    private final org.bukkit.plugin.java.JavaPlugin plugin;
    private final Set<UUID> processing = new HashSet<>();

    public GatheringChainService(ModuleContext context) {
        this.context = context;
        this.plugin = context.plugin();
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onBlockBreak(BlockBreakEvent event) {
        Player player = event.getPlayer();
        var config = plugin.getConfig();
        boolean requireSneak = config.getBoolean("core.gathering.require-sneak", true);
        boolean veinEnabled = config.getBoolean("core.gathering.safe-vein-mining.enabled", false);
        boolean treeEnabled = config.getBoolean("core.gathering.tree-felling.enabled", false);
        if (processing.contains(player.getUniqueId()) || (requireSneak && !player.isSneaking())) return;
        Material material = event.getBlock().getType();
        boolean vein = veinEnabled && isOre(material);
        boolean tree = treeEnabled && (material.name().endsWith("_LOG")
                || material.name().endsWith("_WOOD")
                || material.name().endsWith("_STEM")
                || material.name().endsWith("_HYPHAE"));
        if (!vein && !tree) return;
        var origin = event.getBlock().getLocation().clone();
        context.runTaskLater(() -> chain(player, origin, material), 1L);
    }

    private void chain(Player player, org.bukkit.Location origin, Material material) {
        if (!player.isOnline() || (player.getGameMode() != GameMode.SURVIVAL
                && player.getGameMode() != GameMode.ADVENTURE)
                || player.getWorld() != origin.getWorld()
                || player.getLocation().distanceSquared(origin) > 64.0D) return;
        UUID playerId = player.getUniqueId();
        if (!processing.add(playerId)) return;
        try {
            int maximumBlocks = Math.max(1, Math.min(16, plugin.getConfig().getInt("core.gathering.maximum-chain-blocks", 8)));
            int radius = Math.max(1, Math.min(6, plugin.getConfig().getInt("core.gathering.maximum-radius", 4)));
            Queue<Block> queue = new ArrayDeque<>();
            Set<Long> visited = new HashSet<>();
            enqueueNeighbours(queue, visited, origin);
            int broken = 0;
            while (!queue.isEmpty() && broken < maximumBlocks && player.isOnline()) {
                Block block = queue.remove();
                if (block.getType() != material || !withinRadius(block, origin, radius)
                        || !block.isPreferredTool(player.getInventory().getItemInMainHand())) continue;
                if (!block.getWorld().isChunkLoaded(block.getX() >> 4, block.getZ() >> 4)) continue;
                if (player.breakBlock(block)) {
                    broken++;
                    enqueueNeighbours(queue, visited, block.getLocation());
                }
            }
            if (isTreeMaterial(material)) decayUnsupportedLeaves(origin, Math.min(6, radius + 2));
        } finally {
            processing.remove(playerId);
        }
    }

    private void enqueueNeighbours(Queue<Block> queue, Set<Long> visited, org.bukkit.Location centre) {
        var world = centre.getWorld();
        if (world == null) return;
        int x = centre.getBlockX(), y = centre.getBlockY(), z = centre.getBlockZ();
        for (int dx = -1; dx <= 1; dx++) {
            for (int dy = -1; dy <= 1; dy++) {
                for (int dz = -1; dz <= 1; dz++) {
                    if (dx == 0 && dy == 0 && dz == 0) continue;
                    int bx = x + dx, by = y + dy, bz = z + dz;
                    long key = (((long) bx & 0x3ffffffL) << 38)
                            | (((long) bz & 0x3ffffffL) << 12)
                            | ((long) by & 0xfffL);
                    if (!visited.add(key)) continue;
                    if (!world.isChunkLoaded(bx >> 4, bz >> 4)) continue;
                    queue.add(world.getBlockAt(bx, by, bz));
                }
            }
        }
    }

    /**
     * Encourage natural leaf decay after a tree has been felled. Player-placed
     * persistent leaves are preserved, and foliage still supported by nearby
     * logs is left alone (including when a chain limit stops part-way through).
     */
    private void decayUnsupportedLeaves(org.bukkit.Location origin, int radius) {
        var world = origin.getWorld();
        if (world == null) return;
        int minX = origin.getBlockX() - radius;
        int maxX = origin.getBlockX() + radius;
        int minY = Math.max(world.getMinHeight(), origin.getBlockY() - radius);
        int maxY = Math.min(world.getMaxHeight() - 1, origin.getBlockY() + radius);
        int minZ = origin.getBlockZ() - radius;
        int maxZ = origin.getBlockZ() + radius;

        // Gather remaining nearby logs once instead of rescanning a large cube
        // for every leaf block.
        java.util.List<org.bukkit.Location> remainingLogs = new java.util.ArrayList<>();
        int supportRadius = 6;
        int supportMinY = Math.max(world.getMinHeight(), minY - supportRadius);
        int supportMaxY = Math.min(world.getMaxHeight() - 1, maxY + supportRadius);
        for (int x = minX - supportRadius; x <= maxX + supportRadius; x++) {
            for (int y = supportMinY; y <= supportMaxY; y++) {
                for (int z = minZ - supportRadius; z <= maxZ + supportRadius; z++) {
                    if (!world.isChunkLoaded(x >> 4, z >> 4)) continue;
                    if (isTreeMaterial(world.getBlockAt(x, y, z).getType())) {
                        remainingLogs.add(new org.bukkit.Location(world, x, y, z));
                    }
                }
            }
        }

        for (int x = minX; x <= maxX; x++) {
            for (int y = minY; y <= maxY; y++) {
                for (int z = minZ; z <= maxZ; z++) {
                    if (!world.isChunkLoaded(x >> 4, z >> 4)) continue;
                    Block block = world.getBlockAt(x, y, z);
                    if (!(block.getBlockData() instanceof Leaves leaves) || leaves.isPersistent()) continue;
                    boolean supported = false;
                    for (org.bukkit.Location log : remainingLogs) {
                        if (Math.abs(log.getBlockX() - x) <= supportRadius
                                && Math.abs(log.getBlockY() - y) <= supportRadius
                                && Math.abs(log.getBlockZ() - z) <= supportRadius) {
                            supported = true;
                            break;
                        }
                    }
                    if (supported) continue;
                    leaves.setDistance(7);
                    block.setBlockData(leaves, true);
                }
            }
        }
    }

    private static boolean isTreeMaterial(Material material) {
        String name = material.name();
        return name.endsWith("_LOG") || name.endsWith("_WOOD")
                || name.endsWith("_STEM") || name.endsWith("_HYPHAE");
    }

    private boolean withinRadius(Block block, org.bukkit.Location origin, int radius) {
        return Math.abs(block.getX() - origin.getBlockX()) <= radius
                && Math.abs(block.getY() - origin.getBlockY()) <= radius
                && Math.abs(block.getZ() - origin.getBlockZ()) <= radius;
    }

    private static boolean isOre(Material material) {
        String name = material.name();
        return name.endsWith("_ORE") || name.equals("ANCIENT_DEBRIS");
    }
}
