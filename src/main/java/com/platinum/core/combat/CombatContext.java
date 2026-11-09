package com.platinum.core.combat;

import org.bukkit.entity.Damageable;
import org.bukkit.entity.Entity;
import org.bukkit.event.entity.EntityDamageEvent;

import java.util.Objects;

/**
 * Immutable information supplied to combat modifiers.
 */
public record CombatContext(
        Entity attacker,
        Damageable target,
        EntityDamageEvent.DamageCause cause,
        double originalDamage
) {
    public CombatContext {
        Objects.requireNonNull(target, "target");
        Objects.requireNonNull(cause, "cause");
        if (!Double.isFinite(originalDamage) || originalDamage < 0.0D) {
            throw new IllegalArgumentException("Original damage must be finite and non-negative.");
        }
    }
}
