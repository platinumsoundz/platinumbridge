package com.platinum.core.population;

import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.entity.Mannequin;
import org.bukkit.util.Vector;

import java.util.Objects;
import java.util.function.Predicate;

/**
 * Conservative, physics-based short-range steering for Paper Mannequins.
 *
 * <p>This is not a general pathfinder. It never teleports or loads chunks,
 * stops at unsafe gaps/blocked two-block walls, and only attempts a small
 * grounded step-up when the next head space is clear.</p>
 */
public final class PopulationMannequinMovementAdapter {
    public enum Result { MOVING, ARRIVED, BLOCKED, UNSAFE }

    private static final double ARRIVAL_DISTANCE_SQUARED = 0.75D * 0.75D;
    private static final double STEP_AHEAD = 0.65D;
    private static final double JUMP_VELOCITY = 0.42D;

    public Result tick(Mannequin entity, Location destination, double speed,
                       Predicate<Location> regionAllows) {
        Objects.requireNonNull(entity, "entity");
        Objects.requireNonNull(destination, "destination");
        Objects.requireNonNull(regionAllows, "regionAllows");
        if (!entity.isValid() || entity.isDead() || destination.getWorld() == null
                || entity.getWorld() != destination.getWorld()
                || !Double.isFinite(speed) || speed < 0.01D || speed > 0.35D) {
            return Result.UNSAFE;
        }

        Location current = entity.getLocation();
        World world = current.getWorld();
        if (world == null || !PopulationRoamingPlanner.isSafeLoadedLocation(
                destination, regionAllows)) return Result.UNSAFE;
        if (current.distanceSquared(destination) <= ARRIVAL_DISTANCE_SQUARED) {
            preserveVerticalVelocity(entity, 0.0D);
            return Result.ARRIVED;
        }

        double dx = destination.getX() - current.getX();
        double dz = destination.getZ() - current.getZ();
        double horizontalLength = Math.sqrt(dx * dx + dz * dz);
        if (horizontalLength < 0.001D) {
            preserveVerticalVelocity(entity, 0.0D);
            return Result.BLOCKED;
        }
        dx /= horizontalLength;
        dz /= horizontalLength;

        double nextX = current.getX() + dx * STEP_AHEAD;
        double nextZ = current.getZ() + dz * STEP_AHEAD;
        int blockX = Location.locToBlock(nextX);
        int blockY = current.getBlockY();
        int blockZ = Location.locToBlock(nextZ);
        if (!world.isChunkLoaded(blockX >> 4, blockZ >> 4)) {
            preserveVerticalVelocity(entity, 0.0D);
            return Result.UNSAFE;
        }

        Location next = new Location(world, nextX, blockY, nextZ);
        boolean regionAllowed;
        try {
            regionAllowed = regionAllows.test(next.clone());
        } catch (RuntimeException unavailable) {
            regionAllowed = false;
        }
        if (!world.getWorldBorder().isInside(next) || !regionAllowed) {
            preserveVerticalVelocity(entity, 0.0D);
            return Result.UNSAFE;
        }

        Block feet = world.getBlockAt(blockX, blockY, blockZ);
        Block head = world.getBlockAt(blockX, blockY + 1, blockZ);
        Block aboveHead = world.getBlockAt(blockX, blockY + 2, blockZ);
        Block floor = world.getBlockAt(blockX, blockY - 1, blockZ);

        if (!floor.getType().isSolid() || floor.isLiquid()) {
            preserveVerticalVelocity(entity, 0.0D);
            return Result.BLOCKED;
        }

        double verticalImpulse = 0.0D;
        if (!feet.isPassable() || feet.isLiquid()) {
            if (!entity.isOnGround() || !head.isPassable() || head.isLiquid()
                    || !aboveHead.isPassable() || aboveHead.isLiquid()) {
                preserveVerticalVelocity(entity, 0.0D);
                return Result.BLOCKED;
            }
            verticalImpulse = JUMP_VELOCITY;
        } else if (!head.isPassable() || head.isLiquid()) {
            preserveVerticalVelocity(entity, 0.0D);
            return Result.BLOCKED;
        }

        entity.setImmovable(false);
        Vector velocity = entity.getVelocity();
        entity.setVelocity(new Vector(dx * speed,
                verticalImpulse > 0.0D ? verticalImpulse : velocity.getY(),
                dz * speed));
        return Result.MOVING;
    }

    public void stop(Mannequin entity) {
        Objects.requireNonNull(entity, "entity");
        if (!entity.isValid() || entity.isDead()) return;
        preserveVerticalVelocity(entity, 0.0D);
    }

    private static void preserveVerticalVelocity(Mannequin entity, double y) {
        Vector velocity = entity.getVelocity();
        entity.setVelocity(new Vector(0.0D, y == 0.0D ? velocity.getY() : y, 0.0D));
    }
}
