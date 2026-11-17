package com.platinum.core.combat;

import org.bukkit.Bukkit;
import org.bukkit.plugin.java.JavaPlugin;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * Ordered, validated damage modifier pipeline.
 */
public final class CombatService {

    private final JavaPlugin plugin;
    private final Map<String, CombatModifier> modifiers = new LinkedHashMap<>();
    private List<CombatModifier> orderedModifiers = List.of();

    public CombatService(JavaPlugin plugin) {
        this.plugin = Objects.requireNonNull(plugin, "plugin");
    }

    public void register(CombatModifier modifier) {
        requirePrimaryThread();
        Objects.requireNonNull(modifier, "modifier");
        String id = normalize(modifier.id());
        if (modifiers.putIfAbsent(id, modifier) != null) {
            throw new IllegalArgumentException("Combat modifier already registered: " + id);
        }
        rebuildOrder();
    }

    public boolean unregister(String id) {
        requirePrimaryThread();
        boolean removed = modifiers.remove(normalize(id)) != null;
        if (removed) rebuildOrder();
        return removed;
    }

    public double calculate(CombatContext context) {
        requirePrimaryThread();
        Objects.requireNonNull(context, "context");
        double damage = CombatDamageRules.normalize(context.originalDamage(), 0.0D);

        // The immutable priority order is rebuilt only when registration changes,
        // not for every high-frequency damage event.
        for (CombatModifier modifier : orderedModifiers) {
            try {
                double modified = modifier.modify(context, damage);
                if (!Double.isFinite(modified) || modified < 0.0D) {
                    plugin.getLogger().warning("Ignoring invalid damage result from modifier "
                            + modifier.id() + ".");
                    continue;
                }
                damage = CombatDamageRules.normalize(modified, damage);
            } catch (RuntimeException exception) {
                plugin.getLogger().severe("Combat modifier '" + modifier.id()
                        + "' failed: " + exception.getMessage());
            }
        }
        return damage;
    }

    private void rebuildOrder() {
        orderedModifiers = modifiers.values().stream()
                .sorted(Comparator.comparingInt(CombatModifier::priority)
                        .thenComparing(modifier -> normalize(modifier.id())))
                .toList();
    }

    public Map<String, CombatModifier> modifiers() {
        requirePrimaryThread();
        return Map.copyOf(modifiers);
    }

    private void requirePrimaryThread() {
        if (!Bukkit.isPrimaryThread()) {
            throw new IllegalStateException("Combat service must be accessed on the server thread.");
        }
    }

    private static String normalize(String id) {
        String normalized = Objects.requireNonNull(id, "id").trim().toLowerCase(java.util.Locale.ROOT);
        if (!normalized.matches("[a-z0-9][a-z0-9._-]*")) {
            throw new IllegalArgumentException("Invalid combat modifier ID: " + id);
        }
        return normalized;
    }
}
