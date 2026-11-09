package com.platinum.core.content;

import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

/** In-memory registry for validated, stable PlatinumBridge content definitions. */
public final class ContentRegistry {

    private final Map<ContentId, ContentDefinition> definitions = new ConcurrentHashMap<>();

    public void register(ContentDefinition definition) {
        if (definition == null) {
            throw new IllegalArgumentException("definition cannot be null");
        }
        ContentDefinition existing = definitions.putIfAbsent(definition.id(), definition);
        if (existing != null) {
            throw new IllegalArgumentException("Content ID is already registered: " + definition.id());
        }
    }

    public Optional<ContentDefinition> find(ContentId id) {
        return Optional.ofNullable(definitions.get(id));
    }

    public Collection<ContentDefinition> definitions() {
        return List.copyOf(definitions.values());
    }
}
