package com.platinum.core.population;

import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;

import java.util.Objects;
import java.util.Optional;
import java.util.UUID;
import java.util.function.Predicate;

/** Finds a safe, unoccupied, already-loaded respawn point around an NPC's home. */
public final class PopulationRespawnPlanner {
    private PopulationRespawnPlanner() { }

    public static Optional<Location> findHomeSpawn(World world,
                                                   PopulationNpcIdentity.Home home,
                                                   int searchRadius,
                                                   Predicate<Location> regionAllows) {
        return findHomeSpawn(world, home, searchRadius, regionAllows, null);
    }

    public static Optional<Location> findHomeSpawn(World world,
                                                   PopulationNpcIdentity.Home home,
                                                   int searchRadius,
                                                   Predicate<Location> regionAllows,
                                                   UUID ignoredPlayerId) {
        Objects.requireNonNull(world, "world");
        Objects.requireNonNull(home, "home");
        Objects.requireNonNull(regionAllows, "regionAllows");
        if (searchRadius < 0 || searchRadius > 16
                || !world.getKey().toString().equals(home.worldKey())) return Optional.empty();

        for (int radius = 0; radius <= searchRadius; radius++) {
            for (int dx = -radius; dx <= radius; dx++) {
                for (int dz = -radius; dz <= radius; dz++) {
                    if (radius > 0 && Math.max(Math.abs(dx), Math.abs(dz)) != radius) continue;
                    int x = home.x() + dx;
                    int z = home.z() + dz;
                    Location candidate = new Location(world, x + 0.5D, home.y(), z + 0.5D);
                    if (!PopulationRoamingPlanner.isSafeLoadedLocation(candidate, regionAllows)) continue;
                    if (hasNearbyPlayer(candidate, ignoredPlayerId)
                            || hasCrowdingLivingEntity(candidate)) continue;
                    return Optional.of(candidate);
                }
            }
        }
        return Optional.empty();
    }

    private static boolean hasNearbyPlayer(Location location, UUID ignoredPlayerId) {
        World world = location.getWorld();
        if (!allChunksLoaded(world, location, 8.0D)) return true;
        return !world.getNearbyEntities(location, 8.0D, 4.0D, 8.0D,
                entity -> entity instanceof Player player
                        && (ignoredPlayerId == null || !player.getUniqueId().equals(ignoredPlayerId))).isEmpty();
    }

    private static boolean hasCrowdingLivingEntity(Location location) {
        World world = location.getWorld();
        if (!allChunksLoaded(world, location, 1.5D)) return true;
        return !world.getNearbyEntities(location, 1.5D, 2.0D, 1.5D,
                entity -> entity instanceof LivingEntity).isEmpty();
    }

    public static boolean isSearchAreaLoaded(World world, Location center, int radius) {
        if (world == null || center == null || center.getWorld() != world || radius < 0 || radius > 16) return false;
        return allChunksLoaded(world, center, radius);
    }

    private static boolean allChunksLoaded(World world, Location center, double radius) {
        int minX = (int) Math.floor(center.getX() - radius) >> 4;
        int maxX = (int) Math.floor(center.getX() + radius) >> 4;
        int minZ = (int) Math.floor(center.getZ() - radius) >> 4;
        int maxZ = (int) Math.floor(center.getZ() + radius) >> 4;
        for (int chunkX = minX; chunkX <= maxX; chunkX++) {
            for (int chunkZ = minZ; chunkZ <= maxZ; chunkZ++) {
                if (!world.isChunkLoaded(chunkX, chunkZ)) return false;
            }
        }
        return true;
    }
}
