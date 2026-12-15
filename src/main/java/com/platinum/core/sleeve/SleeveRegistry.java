package com.platinum.core.sleeve;

import com.platinum.core.content.ContentId;

import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Registry for the five canon-approved Sleeve definitions.
 *
 * The five IDs are reserved from day one, but no invented definitions are
 * registered automatically. Each definition must be supplied deliberately.
 */
public final class SleeveRegistry {

    private final Map<ContentId, SleeveDefinition> definitions = new ConcurrentHashMap<>();

    public void register(SleeveDefinition definition) {
        if (definition == null) {
            throw new IllegalArgumentException("definition cannot be null");
        }
        SleeveDefinition existing = definitions.putIfAbsent(definition.id(), definition);
        if (existing != null) {
            throw new IllegalArgumentException("Sleeve is already registered: " + definition.id());
        }
    }

    /** Replaces a prototype or older definition with an explicitly supplied approved definition. */
    public void replace(SleeveDefinition definition) {
        if (definition == null) {
            throw new IllegalArgumentException("definition cannot be null");
        }
        if (definitions.replace(definition.id(), definition) == null) {
            throw new IllegalArgumentException("Sleeve is not registered: " + definition.id());
        }
    }

    public Optional<SleeveDefinition> find(ContentId id) {
        return Optional.ofNullable(definitions.get(id));
    }

    public Collection<SleeveDefinition> definitions() {
        return List.copyOf(definitions.values());
    }

    public List<ContentId> reservedIds() {
        return SleeveIds.all();
    }

    public boolean isRegistered(ContentId id) {
        return definitions.containsKey(id);
    }
}
