package com.platinum.core.sleeve;

import com.platinum.core.content.ContentId;

import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * In-memory owner of player Sleeve loadouts.
 *
 * Persistence is intentionally a separate adapter milestone; this service
 * does not pretend a loadout is saved until a durable store is connected.
 */
public final class SleeveLoadoutService {

    private final SleeveRegistry registry;
    private final Map<UUID, SleeveLoadout> loadouts = new ConcurrentHashMap<>();

    public SleeveLoadoutService(SleeveRegistry registry) {
        if (registry == null) {
            throw new IllegalArgumentException("registry cannot be null");
        }
        this.registry = registry;
    }

    public SleeveLoadout loadout(UUID playerId) {
        if (playerId == null) {
            throw new IllegalArgumentException("playerId cannot be null");
        }
        return loadouts.computeIfAbsent(playerId, SleeveLoadout::new);
    }

    public void equip(UUID playerId, ContentId sleeveId) {
        loadout(playerId).equip(sleeveId, registry);
    }

    public Optional<ContentId> unequip(UUID playerId) {
        return loadout(playerId).unequip();
    }

    public Optional<SleeveDefinition> equippedDefinition(UUID playerId) {
        return loadout(playerId).equippedSleeve().flatMap(registry::find);
    }

    public Map<String, Double> activePassiveModifiers(UUID playerId) {
        Optional<SleeveDefinition> equipped = equippedDefinition(playerId);
        return equipped.map(SleeveDefinition::passiveModifiers).orElseGet(Map::of);
    }

    public boolean mayActivate(UUID playerId, String abilityId) {
        if (abilityId == null || abilityId.isBlank()) {
            return false;
        }
        return equippedDefinition(playerId)
                .map(definition -> definition.activeAbilityIds().contains(abilityId))
                .orElse(false);
    }

    public void clear(UUID playerId) {
        if (playerId != null) {
            loadouts.remove(playerId);
        }
    }
}
