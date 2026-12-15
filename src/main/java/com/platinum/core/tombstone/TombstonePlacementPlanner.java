package com.platinum.core.tombstone;

import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.block.Block;

import java.util.Objects;
import java.util.Optional;
import java.util.function.BiPredicate;

/**
 * Finds a safe physical tombstone footprint without loading chunks or changing blocks.
 *
 * <p>The caller supplies a protection predicate for the chest and sign blocks.
 * This class is a planner only; it never places blocks or changes inventories.</p>
 */
public final class TombstonePlacementPlanner {
    private static final int[][] SIGN_OFFSETS = {
            {1, 0}, {-1, 0}, {0, 1}, {0, -1}
    };

    private final BiPredicate<Location, Location> mayUseRegion;

    public TombstonePlacementPlanner(BiPredicate<Location, Location> mayUseRegion) {
        this.mayUseRegion = Objects.requireNonNull(mayUseRegion, "mayUseRegion");
    }

    public Optional<TombstonePlacementPlan> findPlan(Location deathLocation) {
        if (deathLocation == null || deathLocation.getWorld() == null) return Optional.empty();
        World world = deathLocation.getWorld();
        int baseX = deathLocation.getBlockX();
        int baseY = deathLocation.getBlockY();
        int baseZ = deathLocation.getBlockZ();

        for (int[] offset : SIGN_OFFSETS) {
            int signX = baseX + offset[0];
            int signZ = baseZ + offset[1];
            if (!validFootprint(world, baseX, baseY, baseZ)
                    || !validFootprint(world, signX, baseY, signZ)) continue;

            Location chest = new Location(world, baseX, baseY, baseZ);
            Location sign = new Location(world, signX, baseY, signZ);
            if (!world.getWorldBorder().isInside(chest) || !world.getWorldBorder().isInside(sign)) continue;
            if (!mayUseRegion.test(chest, sign)) continue;

            return Optional.of(new TombstonePlacementPlan(world.getUID(), world.getKey().toString(),
                    baseX, baseY, baseZ, signX, baseY, signZ));
        }
        return Optional.empty();
    }

    private static boolean validFootprint(World world, int x, int y, int z) {
        if (y <= world.getMinHeight() || y >= world.getMaxHeight() - 1) return false;
        if (!world.isChunkLoaded(x >> 4, z >> 4)) return false;

        Block target = world.getBlockAt(x, y, z);
        Block support = world.getBlockAt(x, y - 1, z);
        Block above = world.getBlockAt(x, y + 1, z);
        if (!target.getType().isAir() || !support.getType().isSolid() || !above.getType().isAir()) {
            return false;
        }
        // Keep the new chest independent; double-chest holders complicate
        // ownership and hopper protection boundaries. Do not inspect an
        // adjacent block unless its chunk is already loaded.
        if (!world.isChunkLoaded((x + 1) >> 4, z >> 4)
                || !world.isChunkLoaded((x - 1) >> 4, z >> 4)
                || !world.isChunkLoaded(x >> 4, (z + 1) >> 4)
                || !world.isChunkLoaded(x >> 4, (z - 1) >> 4)) return false;
        return target.getRelative(1, 0, 0).getType() != Material.CHEST
                && target.getRelative(-1, 0, 0).getType() != Material.CHEST
                && target.getRelative(0, 0, 1).getType() != Material.CHEST
                && target.getRelative(0, 0, -1).getType() != Material.CHEST;
    }
}
