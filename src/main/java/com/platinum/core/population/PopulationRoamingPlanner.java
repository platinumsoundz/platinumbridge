package com.platinum.core.population;

import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.Material;

import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.function.Predicate;

/**
 * Selects safe, already-loaded patrol/roaming destinations. It deliberately
 * does not move entities or load chunks; a movement adapter owns that work.
 */
public final class PopulationRoamingPlanner {
    private PopulationRoamingPlanner() { }

    public static Optional<Location> nextWaypoint(World world, Location current,
                                                   List<PopulationPatrolGroup.Waypoint> route,
                                                   int currentRouteIndex, int searchRadius,
                                                   Predicate<Location> regionAllows) {
        Objects.requireNonNull(world, "world");
        Objects.requireNonNull(current, "current");
        Objects.requireNonNull(route, "route");
        Objects.requireNonNull(regionAllows, "regionAllows");
        if (route.isEmpty() || currentRouteIndex < 0 || currentRouteIndex >= route.size()
                || searchRadius < 0 || searchRadius > 8
                || current.getWorld() == null || !current.getWorld().equals(world)) {
            return Optional.empty();
        }

        PopulationPatrolGroup.Waypoint waypoint = route.get(currentRouteIndex);
        if (!world.getKey().toString().equals(waypoint.worldKey())) return Optional.empty();

        int baseX = waypoint.x();
        int baseY = waypoint.y();
        int baseZ = waypoint.z();
        for (int radius = 0; radius <= searchRadius; radius++) {
            for (int dx = -radius; dx <= radius; dx++) {
                for (int dz = -radius; dz <= radius; dz++) {
                    if (radius > 0 && Math.max(Math.abs(dx), Math.abs(dz)) != radius) continue;
                    Location candidate = new Location(world, baseX + dx + 0.5D, baseY, baseZ + dz + 0.5D);
                    // Return the target even when nearby; the movement adapter owns arrival detection.
                    if (isSafeLoadedLocation(candidate, regionAllows)) return Optional.of(candidate);
                }
            }
        }
        return Optional.empty();
    }

    public static boolean isSafeLoadedLocation(Location location,
                                               Predicate<Location> regionAllows) {
        Objects.requireNonNull(location, "location");
        Objects.requireNonNull(regionAllows, "regionAllows");
        World world = location.getWorld();
        if (world == null || !world.isChunkLoaded(location.getBlockX() >> 4,
                location.getBlockZ() >> 4) || !world.getWorldBorder().isInside(location)) return false;
        try {
            if (!regionAllows.test(location.clone())) return false;
        } catch (RuntimeException unavailable) {
            return false;
        }

        Block feet = world.getBlockAt(location.getBlockX(), location.getBlockY(), location.getBlockZ());
        Block head = world.getBlockAt(location.getBlockX(), location.getBlockY() + 1, location.getBlockZ());
        Block floor = world.getBlockAt(location.getBlockX(), location.getBlockY() - 1, location.getBlockZ());
        Material floorType = floor.getType();
        return feet.isPassable() && head.isPassable()
                && !feet.isLiquid() && !head.isLiquid()
                && floorType.isSolid() && !floor.isLiquid();
    }
}
