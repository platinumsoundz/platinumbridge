package com.platinum.core.forge;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;

/**
 * Validated registry of equipment upgrade steps.
 * A path can have only one next step from any given tier, preventing ambiguous
 * upgrades and accidental branching until branching paths are explicitly designed.
 */
public final class ForgeUpgradeRegistry {

    private final Map<String, ForgeUpgradeDefinition> byId = new LinkedHashMap<>();
    private final Map<String, ForgeUpgradeDefinition> byPathAndTier = new LinkedHashMap<>();

    public synchronized void register(ForgeUpgradeDefinition definition) {
        Objects.requireNonNull(definition, "definition");
        String transition = transitionKey(definition.pathId(), definition.fromTier());
        if (byId.containsKey(definition.id())) {
            throw new IllegalArgumentException("Duplicate forge upgrade ID: " + definition.id());
        }
        if (byPathAndTier.containsKey(transition)) {
            throw new IllegalArgumentException("Duplicate next upgrade for " + transition);
        }
        byId.put(definition.id(), definition);
        byPathAndTier.put(transition, definition);
    }

    public synchronized Optional<ForgeUpgradeDefinition> find(String id) {
        return Optional.ofNullable(byId.get(id));
    }

    public synchronized Optional<ForgeUpgradeDefinition> next(String pathId, int currentTier) {
        if (currentTier < 0) {
            return Optional.empty();
        }
        return Optional.ofNullable(byPathAndTier.get(transitionKey(pathId, currentTier)));
    }

    public synchronized List<ForgeUpgradeDefinition> enabledUpgrades() {
        return byId.values().stream()
                .filter(ForgeUpgradeDefinition::enabled)
                .sorted(Comparator.comparing(ForgeUpgradeDefinition::pathId)
                        .thenComparingInt(ForgeUpgradeDefinition::fromTier))
                .toList();
    }

    public synchronized Collection<ForgeUpgradeDefinition> all() {
        return List.copyOf(new ArrayList<>(byId.values()));
    }

    public synchronized int size() {
        return byId.size();
    }

    private static String transitionKey(String pathId, int tier) {
        Objects.requireNonNull(pathId, "pathId");
        if (tier < 0) {
            throw new IllegalArgumentException("Tier cannot be negative.");
        }
        return pathId.trim().toLowerCase(java.util.Locale.ROOT) + ":" + tier;
    }
}
