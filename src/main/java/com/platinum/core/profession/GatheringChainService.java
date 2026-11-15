package com.platinum.core.profession;

import com.platinum.core.module.ModuleContext;
import org.bukkit.GameMode;
import org.bukkit.Material;
import org.bukkit.Sound;
import org.bukkit.Tag;
import org.bukkit.block.Block;
import org.bukkit.block.data.BlockData;
import org.bukkit.entity.BlockDisplay;
import org.bukkit.scheduler.BukkitTask;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.event.block.BlockPlaceEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.ItemStack;
import org.bukkit.block.BlockFace;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Queue;
import java.util.Set;
import java.util.UUID;

/**
 * Bounded native tree-felling and connected-ore gathering.
 *
 * Every additional block is broken through Player.breakBlock so ordinary
 * BlockBreakEvent protection plugins still see and may cancel each block.
 * Tree felling requires an axe and nearby leaf evidence; vein mining requires
 * a pickaxe. Tree and ore activation rules are independently configurable.
 */
public final class GatheringChainService implements Listener {
    private record FallingLog(org.bukkit.Location location, BlockData data) { }

    private enum GatheringType { TREE, ORE }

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
        if (processing.contains(player.getUniqueId())
                || (player.getGameMode() != GameMode.SURVIVAL && player.getGameMode() != GameMode.ADVENTURE)) return;

        Material material = event.getBlock().getType();
        var config = plugin.getConfig();
        GatheringType type;
        if (context.isFeatureEnabled("gathering.tree-felling") && isLog(material)) {
            if (!isAxe(player.getInventory().getItemInMainHand().getType())) return;
            boolean requireSneak = config.getBoolean("core.gathering.tree-felling.require-sneak", false);
            if (requireSneak && !player.isSneaking()) return;
            type = GatheringType.TREE;
        } else if (context.isFeatureEnabled("gathering.safe-vein-mining") && isOre(material)) {
            if (!isPickaxe(player.getInventory().getItemInMainHand().getType())) return;
            boolean requireSneak = config.getBoolean("core.gathering.safe-vein-mining.require-sneak",
                    config.getBoolean("core.gathering.require-sneak", true));
            if (requireSneak && !player.isSneaking()) return;
            type = GatheringType.ORE;
        } else {
            return;
        }

        var origin = event.getBlock().getLocation().clone();
        Material originMaterial = material;
        context.runTaskLater(() -> chain(player, origin, originMaterial, type), 1L);
    }

    private void chain(Player player, org.bukkit.Location origin, Material originMaterial, GatheringType type) {
        if (!player.isOnline() || (player.getGameMode() != GameMode.SURVIVAL
                && player.getGameMode() != GameMode.ADVENTURE)
                || player.getWorld() != origin.getWorld()
                || player.getLocation().distanceSquared(origin) > 256.0D) return;

        Material toolType = player.getInventory().getItemInMainHand().getType();
        if (type == GatheringType.TREE ? !isAxe(toolType) : !isPickaxe(toolType)) return;

        UUID playerId = player.getUniqueId();
        if (!processing.add(playerId)) return;
        try {
            String prefix = type == GatheringType.TREE
                    ? "core.gathering.tree-felling." : "core.gathering.safe-vein-mining.";
            int defaultMaximum = type == GatheringType.TREE ? 256 : 64;
            int maximumBlocks = Math.max(1, Math.min(512,
                    plugin.getConfig().getInt(prefix + "maximum-blocks", defaultMaximum)));
            int defaultRadius = type == GatheringType.TREE ? 12 : 8;
            int radius = Math.max(1, Math.min(24,
                    plugin.getConfig().getInt(prefix + "maximum-radius", defaultRadius)));

            Queue<Block> queue = new ArrayDeque<>();
            Set<Long> visited = new HashSet<>();
            enqueueNeighbours(queue, visited, origin);
            List<Block> candidates = new ArrayList<>();
            while (!queue.isEmpty() && candidates.size() < maximumBlocks && player.isOnline()) {
                Block block = queue.remove();
                if (!withinRadius(block, origin, radius, type == GatheringType.TREE ? 32 : radius)
                        || !matches(type, originMaterial, block.getType())
                        || !block.getWorld().isChunkLoaded(block.getX() >> 4, block.getZ() >> 4)
                        || !block.isPreferredTool(player.getInventory().getItemInMainHand())) continue;
                candidates.add(block);
                enqueueNeighbours(queue, visited, block.getLocation());
            }

            // A connected log structure is not automatically a tree. Require
            // several nearby leaf contacts before felling to avoid log buildings.
            if (type == GatheringType.TREE && !hasNaturalTreeLeafEvidence(candidates)) return;

            if (type == GatheringType.TREE) {
                candidates.sort(Comparator.comparingInt(Block::getY).reversed());
            }
            int broken = 0;
            List<FallingLog> fallingLogs = new ArrayList<>();
            if (type == GatheringType.TREE && origin.getWorld() != null) {
                fallingLogs.add(new FallingLog(origin.clone(), org.bukkit.Bukkit.createBlockData(originMaterial)));
            }
            for (Block block : candidates) {
                if (!player.isOnline() || broken >= maximumBlocks) break;
                if (matches(type, originMaterial, block.getType())
                        && block.isPreferredTool(player.getInventory().getItemInMainHand())) {
                    BlockData visualData = type == GatheringType.TREE ? block.getBlockData().clone() : null;
                    org.bukkit.Location visualLocation = type == GatheringType.TREE
                            ? block.getLocation().clone() : null;
                    if (player.breakBlock(block)) {
                        broken++;
                        if (type == GatheringType.TREE) {
                            fallingLogs.add(new FallingLog(visualLocation, visualData));
                        }
                    }
                }
            }
            if (broken > 0) {
                if (type == GatheringType.TREE) {
                    animateFallenLogs(fallingLogs);
                    if (plugin.getConfig().getBoolean("core.gathering.tree-felling.auto-replant", true)) {
                        replantTree(player, candidates, origin, originMaterial);
                    }
                }
                player.playSound(origin, type == GatheringType.TREE
                        ? Sound.BLOCK_WOOD_BREAK : Sound.BLOCK_STONE_BREAK, 0.8F, 0.85F);
            }
        } finally {
            processing.remove(playerId);
        }
    }

    /**
     * Creates a short, non-colliding falling-log visual after the real blocks
     * have been broken and their normal drops have been awarded. Block displays
     * are removed at ground contact, so this effect never creates replacement logs.
     */
    private void animateFallenLogs(List<FallingLog> logs) {
        if (logs.isEmpty()) return;
        int maximum = Math.max(1, Math.min(64,
                plugin.getConfig().getInt("core.gathering.tree-felling.maximum-falling-visuals", 32)));
        int stride = Math.max(1, (logs.size() + maximum - 1) / maximum);
        List<BlockDisplay> displays = new ArrayList<>();
        for (int index = 0; index < logs.size(); index += stride) {
            FallingLog log = logs.get(index);
            if (log.location().getWorld() == null) continue;
            try {
                BlockDisplay display = log.location().getWorld().spawn(
                        log.location(), BlockDisplay.class, entity -> entity.setBlock(log.data()));
                displays.add(display);
            } catch (IllegalArgumentException | IllegalStateException failure) {
                plugin.getLogger().fine("[Gathering] Could not create one falling-log visual: "
                        + failure.getMessage());
            }
        }
        if (displays.isEmpty()) return;
        int maximumTicks = 40;
        int[] age = {0};
        BukkitTask[] task = new BukkitTask[1];
        AutoCloseable visualCleanup = context.track(() -> removeFallingVisuals(displays));
        task[0] = context.runTaskTimer(() -> {
            try {
                age[0]++;
                for (BlockDisplay display : displays) {
                    if (!display.isValid()) continue;
                    org.bukkit.Location location = display.getLocation();
                    if (age[0] >= maximumTicks || location.getWorld() == null
                            || !location.getWorld().isChunkLoaded(location.getBlockX() >> 4,
                                    location.getBlockZ() >> 4)) {
                        display.remove();
                        continue;
                    }
                    Block below = location.getWorld().getBlockAt(
                            location.getBlockX(), location.getBlockY() - 1, location.getBlockZ());
                    if (below.getType().isSolid()) {
                        display.remove();
                    } else {
                        display.teleport(location.subtract(0.0D, 0.25D, 0.0D));
                    }
                }
                if (age[0] >= maximumTicks || displays.stream().noneMatch(BlockDisplay::isValid)) {
                    finishFallingVisuals(visualCleanup, task[0]);
                }
            } catch (RuntimeException | LinkageError failure) {
                finishFallingVisuals(visualCleanup, task[0]);
                throw failure;
            }
        }, 1L, 1L);
    }

    private void finishFallingVisuals(AutoCloseable cleanup, BukkitTask task) {
        try {
            cleanup.close();
        } catch (Exception failure) {
            plugin.getLogger().fine("[Gathering] Could not remove every falling-log visual: "
                    + failure.getMessage());
        } finally {
            context.untrack(cleanup);
            context.cancelTask(task);
        }
    }

    private void removeFallingVisuals(List<BlockDisplay> displays) {
        for (BlockDisplay display : displays) {
            try {
                if (display.isValid()) display.remove();
            } catch (RuntimeException failure) {
                plugin.getLogger().fine("[Gathering] Falling-log visual cleanup was incomplete: "
                        + failure.getMessage());
            }
        }
    }

    /**
     * Replants the felled tree at its original trunk base. Dark oak requires
     * the normal 2x2 sapling arrangement; other supported overworld species
     * receive one sapling/propagule. Nether fungi and giant mushrooms do not
     * have a vanilla sapling equivalent and are intentionally left alone.
     */
    private void replantTree(Player player, List<Block> logs,
                             org.bukkit.Location origin, Material originMaterial) {
        Material sapling = saplingForLog(originMaterial);
        if (sapling == null || logs.isEmpty() || !player.isOnline() || origin.getWorld() == null) return;

        // Include the first log: it was broken by the original player action
        // before this delayed connected-block pass started.
        List<org.bukkit.Location> rootPositions = new ArrayList<>();
        rootPositions.add(origin.getBlock().getLocation());
        for (Block log : logs) rootPositions.add(log.getLocation());
        int lowestY = rootPositions.stream().mapToInt(location -> location.getBlockY())
                .min().orElse(Integer.MAX_VALUE);
        Set<Long> lowestRoots = new HashSet<>();
        for (org.bukkit.Location location : rootPositions) {
            if (location.getBlockY() == lowestY) {
                lowestRoots.add(pack(location.getBlockX(), lowestY, location.getBlockZ()));
            }
        }
        if (lowestRoots.isEmpty()) return;

        List<Block> plantingSpots = new ArrayList<>();
        if (sapling == Material.DARK_OAK_SAPLING) {
            boolean foundSquare = false;
            for (org.bukkit.Location location : rootPositions) {
                int x = location.getBlockX(), z = location.getBlockZ();
                if (location.getBlockY() != lowestY) continue;
                for (int dx : new int[]{-1, 0}) {
                    for (int dz : new int[]{-1, 0}) {
                        int cornerX = x + dx, cornerZ = z + dz;
                        List<Block> square = new ArrayList<>();
                        for (int ox = 0; ox <= 1; ox++) {
                            for (int oz = 0; oz <= 1; oz++) {
                                long key = pack(cornerX + ox, lowestY, cornerZ + oz);
                                if (!lowestRoots.contains(key)) {
                                    square.clear();
                                    break;
                                }
                                square.add(origin.getWorld().getBlockAt(cornerX + ox, lowestY, cornerZ + oz));
                            }
                            if (square.isEmpty()) break;
                        }
                        if (square.size() == 4) {
                            plantingSpots = square;
                            foundSquare = true;
                            break;
                        }
                    }
                    if (foundSquare) break;
                }
                if (foundSquare) break;
            }
            if (!foundSquare) return;
        } else {
            org.bukkit.Location root = rootPositions.stream()
                    .filter(location -> location.getBlockY() == lowestY)
                    .min(Comparator.comparingInt((org.bukkit.Location location) -> location.getBlockX())
                            .thenComparingInt(location -> location.getBlockZ())).orElse(null);
            if (root == null) return;
            plantingSpots.add(root.getBlock());
        }

        for (Block spot : plantingSpots) {
            if (!spot.getType().isAir()) return;
            Block support = spot.getRelative(BlockFace.DOWN);
            if (!isSaplingSoil(support.getType())) return;
        }
        for (Block spot : plantingSpots) {
            if (!player.isOnline() || !spot.getType().isAir()) continue;
            Block support = spot.getRelative(BlockFace.DOWN);
            ItemStack item = new ItemStack(sapling);
            BlockPlaceEvent placeEvent = new BlockPlaceEvent(spot, spot.getState(), support,
                    item, player, true, EquipmentSlot.HAND);
            plugin.getServer().getPluginManager().callEvent(placeEvent);
            if (!placeEvent.isCancelled() && placeEvent.canBuild() && spot.getType().isAir()) {
                spot.setType(sapling, false);
            }
        }
    }

    static Material saplingForLog(Material log) {
        String family = logFamily(log);
        return switch (family) {
            case "OAK" -> Material.OAK_SAPLING;
            case "SPRUCE" -> Material.SPRUCE_SAPLING;
            case "BIRCH" -> Material.BIRCH_SAPLING;
            case "JUNGLE" -> Material.JUNGLE_SAPLING;
            case "ACACIA" -> Material.ACACIA_SAPLING;
            case "DARK_OAK" -> Material.DARK_OAK_SAPLING;
            case "CHERRY" -> Material.CHERRY_SAPLING;
            case "MANGROVE" -> Material.MANGROVE_PROPAGULE;
            default -> null;
        };
    }

    private static boolean isSaplingSoil(Material material) {
        return switch (material) {
            case DIRT, GRASS_BLOCK, COARSE_DIRT, PODZOL, ROOTED_DIRT, MOSS_BLOCK,
                    MUD, MUDDY_MANGROVE_ROOTS -> true;
            default -> false;
        };
    }

    private boolean hasNaturalTreeLeafEvidence(List<Block> logs) {
        Set<Long> leaves = new HashSet<>();
        for (Block log : logs) {
            int x = log.getX(), y = log.getY(), z = log.getZ();
            for (int dx = -1; dx <= 1; dx++) {
                for (int dy = -1; dy <= 1; dy++) {
                    for (int dz = -1; dz <= 1; dz++) {
                        if (dx == 0 && dy == 0 && dz == 0) continue;
                        int bx = x + dx, by = y + dy, bz = z + dz;
                        if (!log.getWorld().isChunkLoaded(bx >> 4, bz >> 4)) continue;
                        Block nearby = log.getWorld().getBlockAt(bx, by, bz);
                        if (isTreeFoliage(nearby)) {
                            leaves.add(pack(bx, by, bz));
                        }
                    }
                }
            }
        }
        return leaves.size() >= Math.max(3,
                plugin.getConfig().getInt("core.gathering.tree-felling.minimum-leaf-contacts", 5));
    }

    private static boolean isTreeFoliage(Block block) {
        Material material = block.getType();
        String name = material.name();
        if (Tag.LEAVES.isTagged(material)) {
            return block.getBlockData() instanceof org.bukkit.block.data.type.Leaves leaves
                    && !leaves.isPersistent();
        }
        return name.equals("NETHER_WART_BLOCK") || name.equals("WARPED_WART_BLOCK")
                || name.equals("SHROOMLIGHT");
    }

    private static boolean matches(GatheringType type, Material origin, Material candidate) {
        if (type == GatheringType.TREE) return isLog(candidate) && logFamily(origin).equals(logFamily(candidate));
        return isOre(candidate) && oreFamily(origin).equals(oreFamily(candidate));
    }

    private static boolean isLog(Material material) {
        String name = material.name();
        return Tag.LOGS.isTagged(material) || name.endsWith("_LOG") || name.endsWith("_WOOD")
                || name.endsWith("_STEM") || name.endsWith("_HYPHAE");
    }

    private static boolean isOre(Material material) {
        String name = material.name();
        return name.endsWith("_ORE") || name.equals("ANCIENT_DEBRIS");
    }

    static boolean isAxe(Material material) {
        return material.name().endsWith("_AXE");
    }

    static boolean isPickaxe(Material material) {
        return material.name().endsWith("_PICKAXE");
    }

    static String logFamily(Material material) {
        String name = material.name();
        if (name.startsWith("STRIPPED_")) name = name.substring("STRIPPED_".length());
        for (String suffix : new String[]{"_LOG", "_WOOD", "_STEM", "_HYPHAE"}) {
            if (name.endsWith(suffix)) return name.substring(0, name.length() - suffix.length());
        }
        return name;
    }

    static String oreFamily(Material material) {
        String name = material.name();
        return name.startsWith("DEEPSLATE_") ? name.substring("DEEPSLATE_".length()) : name;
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
                    if (!world.isChunkLoaded(bx >> 4, bz >> 4)) continue;
                    if (visited.add(pack(bx, by, bz))) queue.add(world.getBlockAt(bx, by, bz));
                }
            }
        }
    }

    private static long pack(int x, int y, int z) {
        return (((long) x & 0x3ffffffL) << 38)
                | (((long) z & 0x3ffffffL) << 12)
                | ((long) y & 0xfffL);
    }

    private static boolean withinRadius(Block block, org.bukkit.Location origin, int horizontal, int vertical) {
        return Math.abs(block.getX() - origin.getBlockX()) <= horizontal
                && Math.abs(block.getY() - origin.getBlockY()) <= vertical
                && Math.abs(block.getZ() - origin.getBlockZ()) <= horizontal;
    }
}
