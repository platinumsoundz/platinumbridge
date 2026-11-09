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
            new Rule("core.modules.trade.enabled", Kind.BOOLEAN, 0, 1, false)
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
