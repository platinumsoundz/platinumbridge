package com.platinum.config;

import org.bukkit.configuration.ConfigurationSection;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/**
 * Small typed allowlist for safety-critical configuration values. Invalid
 * values are replaced in memory with documented safe defaults and reported;
 * the user's config file is never silently overwritten.
 */
public final class ConfigSchema {
    public record ValidationIssue(String path, String expected, Object fallback) { }
    private enum Kind { BOOLEAN, INTEGER, LONG, DECIMAL }
    private record Rule(String path, Kind kind, double minimum, double maximum, Object fallback) { }

    private static final List<Rule> RULES = List.of(
            new Rule("core.progression.base-xp-per-level", Kind.LONG, 1, 1_000_000_000L, 100L),
            new Rule("core.progression.increment-per-level", Kind.LONG, 0, 1_000_000_000L, 50L),
            new Rule("core.progression.maximum-level", Kind.INTEGER, 1, 1_000_000, 1_000_000),
            new Rule("core.hud.update-interval-ticks", Kind.INTEGER, 1, 1_200, 20),
            new Rule("core.movement.costs.double-jump", Kind.DECIMAL, 0, 10_000, 5.0D),
            new Rule("core.movement.costs.air-dash", Kind.DECIMAL, 0, 10_000, 12.0D),
            new Rule("core.movement.costs.combat-roll", Kind.DECIMAL, 0, 10_000, 8.0D),
            new Rule("core.movement.cooldowns.double-jump-ms", Kind.LONG, 0, 600_000, 1_100L),
            new Rule("core.movement.cooldowns.air-dash-ms", Kind.LONG, 0, 600_000, 1_800L),
            new Rule("core.movement.cooldowns.combat-roll-ms", Kind.LONG, 0, 600_000, 1_400L),
            new Rule("mechanics.double-jump.base-height", Kind.DECIMAL, 0.1, 3.0, 0.6D),
            new Rule("mechanics.air-dash.multiplier", Kind.DECIMAL, 0.1, 5.0, 1.2D),
            new Rule("mechanics.combat-roll.multiplier", Kind.DECIMAL, 0.1, 5.0, 1.2D),
            new Rule("core.modules.profiles.enabled", Kind.BOOLEAN, 0, 1, true),
            new Rule("core.modules.items.enabled", Kind.BOOLEAN, 0, 1, true),
            new Rule("core.modules.audit.enabled", Kind.BOOLEAN, 0, 1, true),
            new Rule("core.modules.economy.enabled", Kind.BOOLEAN, 0, 1, true),
            new Rule("core.modules.admin.enabled", Kind.BOOLEAN, 0, 1, true),
            new Rule("core.modules.sleeves.enabled", Kind.BOOLEAN, 0, 1, false),
            new Rule("core.modules.trade.enabled", Kind.BOOLEAN, 0, 1, false),
            new Rule("core.modules.abilities.enabled", Kind.BOOLEAN, 0, 1, true),
            new Rule("core.modules.movement-abilities.enabled", Kind.BOOLEAN, 0, 1, true),
            new Rule("core.modules.aerial-traversal.enabled", Kind.BOOLEAN, 0, 1, true),
            new Rule("core.modules.mob-profiles.enabled", Kind.BOOLEAN, 0, 1, true),
            new Rule("core.modules.mob-behaviours.enabled", Kind.BOOLEAN, 0, 1, true),
            new Rule("core.modules.combat.enabled", Kind.BOOLEAN, 0, 1, true),
            new Rule("core.modules.content.enabled", Kind.BOOLEAN, 0, 1, true),
            new Rule("core.modules.platform.enabled", Kind.BOOLEAN, 0, 1, true),
            new Rule("core.modules.ui.enabled", Kind.BOOLEAN, 0, 1, true),
            new Rule("core.modules.shop.enabled", Kind.BOOLEAN, 0, 1, true),
            new Rule("core.modules.skills.enabled", Kind.BOOLEAN, 0, 1, true),
            new Rule("core.modules.placeholders.enabled", Kind.BOOLEAN, 0, 1, true),
            new Rule("core.modules.progression-gameplay.enabled", Kind.BOOLEAN, 0, 1, true),
            new Rule("core.modules.survival.enabled", Kind.BOOLEAN, 0, 1, true),
            new Rule("core.modules.forge.enabled", Kind.BOOLEAN, 0, 1, true),
            new Rule("core.hud.enabled", Kind.BOOLEAN, 0, 1, true),
            new Rule("core.hud.sidebar.enabled", Kind.BOOLEAN, 0, 1, true),
            new Rule("core.hud.sidebar.rotate-seconds", Kind.INTEGER, 5, 300, 10),
            new Rule("core.hud.nameplates.players", Kind.BOOLEAN, 0, 1, true),
            new Rule("core.hud.nameplates.mobs", Kind.BOOLEAN, 0, 1, true),
            new Rule("core.movement.enabled", Kind.BOOLEAN, 0, 1, true),
            new Rule("core.movement.freerunning.enabled", Kind.BOOLEAN, 0, 1, true),
            new Rule("core.movement.freerunning.double-jump", Kind.BOOLEAN, 0, 1, true),
            new Rule("core.movement.freerunning.air-dash", Kind.BOOLEAN, 0, 1, true),
            new Rule("core.movement.freerunning.combat-roll", Kind.BOOLEAN, 0, 1, true),
            new Rule("core.flight.enabled", Kind.BOOLEAN, 0, 1, false),
            new Rule("core.flight.elytra.enhanced-control", Kind.BOOLEAN, 0, 1, false),
            new Rule("core.flight.elytra.stamina-cost", Kind.DECIMAL, 0, 100, 2.0D),
            new Rule("core.flight.elytra.stamina-interval-ms", Kind.LONG, 0, 600_000, 1_000L),
            new Rule("core.movement.costs.slide", Kind.DECIMAL, 0, 10_000, 6.0D),
            new Rule("core.movement.costs.wall-jump", Kind.DECIMAL, 0, 10_000, 10.0D),
            new Rule("core.movement.cooldowns.slide-ms", Kind.LONG, 0, 600_000, 1_600L),
            new Rule("core.movement.cooldowns.wall-jump-ms", Kind.LONG, 0, 600_000, 1_600L),
            new Rule("core.movement.wall-jump.horizontal-force", Kind.DECIMAL, 0, 5, 0.72D),
            new Rule("core.movement.wall-jump.vertical-force", Kind.DECIMAL, 0, 5, 0.62D),
            new Rule("core.movement.wall-run.speed", Kind.DECIMAL, 0, 3, 0.42D),
            new Rule("core.movement.wall-run.stamina-cost", Kind.DECIMAL, 0, 1000, 1.5D),
            new Rule("core.movement.wall-run.stamina-interval-ms", Kind.LONG, 0, 600_000, 800L),
            new Rule("core.progression.rewards.mob-kill-xp", Kind.LONG, 0, 100_000, 5L),
            new Rule("core.progression.rewards.mob-kill-cooldown-seconds", Kind.LONG, 0, 86_400, 3L),
            new Rule("core.progression.rewards.movement-xp-per-milestone", Kind.LONG, 0, 100_000, 10L),
            new Rule("core.progression.rewards.movement-distance-per-milestone", Kind.DECIMAL, 1, 100_000, 250.0D),
            new Rule("core.skills.base-xp-per-level", Kind.LONG, 1, 1_000_000_000L, 50L),
            new Rule("core.skills.increment-per-level", Kind.LONG, 0, 1_000_000_000L, 25L),
            new Rule("core.skills.maximum-level", Kind.INTEGER, 1, 1_000_000, 10_000),
            new Rule("mechanics.ability-engine-movement.enabled", Kind.BOOLEAN, 0, 1, true),
            new Rule("mechanics.double-jump.enabled", Kind.BOOLEAN, 0, 1, true),
            new Rule("mechanics.air-dash.enabled", Kind.BOOLEAN, 0, 1, true),
            new Rule("mechanics.floor-slide.enabled", Kind.BOOLEAN, 0, 1, true),
            new Rule("mechanics.grapple.enabled", Kind.BOOLEAN, 0, 1, true),
            new Rule("mechanics.combat-roll.enabled", Kind.BOOLEAN, 0, 1, true),
            new Rule("mechanics.attack.enabled", Kind.BOOLEAN, 0, 1, true),
            new Rule("mechanics.double-jump.base-height", Kind.DECIMAL, 0.1, 3.0, 0.6D),
            new Rule("mechanics.air-dash.downward-force", Kind.DECIMAL, -3, 3, -0.2D),
            new Rule("mechanics.floor-slide.multiplier", Kind.DECIMAL, 0.1, 5, 1.5D),
            new Rule("mechanics.grapple.multiplier", Kind.DECIMAL, 0.1, 5, 1.5D),
            new Rule("mechanics.attack.sword-multiplier", Kind.DECIMAL, 0.1, 10, 1.5D)
    );

    private ConfigSchema() { }

    public static List<ValidationIssue> validate(ConfigurationSection configuration) {
        Objects.requireNonNull(configuration, "configuration");
        List<ValidationIssue> issues = new ArrayList<>();
        for (Rule rule : RULES) {
            Object value = configuration.get(rule.path());
            if (value == null || valid(rule, value)) continue;
            configuration.set(rule.path(), rule.fallback());
            issues.add(new ValidationIssue(rule.path(), expected(rule), rule.fallback()));
        }
        return List.copyOf(issues);
    }

    private static boolean valid(Rule rule, Object value) {
        if (rule.kind() == Kind.BOOLEAN) return value instanceof Boolean;
        if (!(value instanceof Number number)) return false;
        double numeric = number.doubleValue();
        if (!Double.isFinite(numeric) || numeric < rule.minimum() || numeric > rule.maximum()) return false;
        if (rule.kind() == Kind.INTEGER || rule.kind() == Kind.LONG) {
            return numeric == Math.rint(numeric);
        }
        return true;
    }

    private static String expected(Rule rule) {
        return switch (rule.kind()) {
            case BOOLEAN -> "boolean";
            case INTEGER -> "whole number " + (long) rule.minimum() + "–" + (long) rule.maximum();
            case LONG -> "whole number " + (long) rule.minimum() + "–" + (long) rule.maximum();
            case DECIMAL -> "number " + rule.minimum() + "–" + rule.maximum();
        };
    }
}
