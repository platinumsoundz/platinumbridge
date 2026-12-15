package com.platinum.core.explorer;

import org.bukkit.entity.Entity;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;

import java.util.Objects;
import java.util.Optional;

/**
 * Server-authoritative, visibility-bounded inspection for Explorer's Scope.
 * Does not track entities, reveal players, load chunks or persist target locations.
 */
public final class ExplorerScopeService {

    public Optional<ScopeObservation> inspect(Player viewer, Entity target, double maximumRange) {
        if (viewer == null || target == null || !Double.isFinite(maximumRange)
                || maximumRange <= 0.0 || target instanceof Player
                || !(target instanceof LivingEntity living)
                || !viewer.isOnline() || !target.isValid() || target.isDead()
                || !viewer.getWorld().equals(target.getWorld())) {
            return Optional.empty();
        }

        double distanceSquared = viewer.getLocation().distanceSquared(target.getLocation());
        if (!Double.isFinite(distanceSquared) || distanceSquared > maximumRange * maximumRange
                || !viewer.hasLineOfSight(target)) {
            return Optional.empty();
        }

        double maximumHealth = living.getAttribute(org.bukkit.attribute.Attribute.MAX_HEALTH) == null
                ? living.getHealth()
                : living.getAttribute(org.bukkit.attribute.Attribute.MAX_HEALTH).getValue();
        return Optional.of(new ScopeObservation(
                target.getType(), Math.sqrt(distanceSquared),
                Math.max(0.0, living.getHealth()), Math.max(0.0, maximumHealth)));
    }
}
