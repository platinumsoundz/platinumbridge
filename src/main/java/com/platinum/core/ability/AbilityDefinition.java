package com.platinum.core.ability;

import org.bukkit.entity.Player;

import java.util.Objects;
import java.util.Locale;
import java.util.function.Consumer;
import java.util.function.Predicate;

/**
 * Runtime definition for a Platinum-owned player ability.
 */
public final class AbilityDefinition {

    private final String id;
    private final long cooldownMillis;
    private final String permission;
    private final Predicate<Player> requirements;
    private final Consumer<Player> action;

    public AbilityDefinition(String id, long cooldownMillis, String permission,
                             Predicate<Player> requirements, Consumer<Player> action) {
        this.id = normalizeId(id);
        if (cooldownMillis < 0 || cooldownMillis > AbilityCooldownMath.MAX_COOLDOWN_MILLIS) {
            throw new IllegalArgumentException("Cooldown is outside the supported monotonic-time range.");
        }
        this.cooldownMillis = cooldownMillis;
        this.permission = permission == null || permission.isBlank() ? null : permission.trim();
        this.requirements = Objects.requireNonNull(requirements, "requirements");
        this.action = Objects.requireNonNull(action, "action");
    }

    public String id() {
        return id;
    }

    public long cooldownMillis() {
        return cooldownMillis;
    }

    public String permission() {
        return permission;
    }

    public boolean canUse(Player player) {
        return requirements.test(player);
    }

    public void execute(Player player) {
        action.accept(player);
    }

    private static String normalizeId(String id) {
        String normalized = Objects.requireNonNull(id, "id").trim().toLowerCase(Locale.ROOT);
        if (!normalized.matches("[a-z0-9][a-z0-9._-]*")) {
            throw new IllegalArgumentException("Invalid ability id: " + id);
        }
        return normalized;
    }
}
