package com.platinum.core.content;

import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

/** In-memory registry for validated, stable PlatinumBridge content definitions. */
public final class ContentRegistry {

    private final Map<ContentId, ContentDefinition> definitions = new ConcurrentHashMap<>();
    private volatile boolean frozen;

    public synchronized void register(ContentDefinition definition) {
        if (frozen) throw new IllegalStateException("Content registry is frozen.");
        if (definition == null) {
            throw new IllegalArgumentException("definition cannot be null");
        }
        ContentDefinition existing = definitions.putIfAbsent(definition.id(), definition);
        if (existing != null) {
            throw new IllegalArgumentException("Content ID is already registered: " + definition.id());
        }
    }

    /** Prevents late registrations after built-in and local definitions are loaded. */
    public synchronized void freeze() {
        frozen = true;
    }

    public boolean isFrozen() {
        return frozen;
    }

    public Optional<ContentDefinition> find(ContentId id) {
        return Optional.ofNullable(definitions.get(id));
    }

    public Collection<ContentDefinition> definitions() {
        return definitions.values().stream()
                .sorted(java.util.Comparator.comparing(definition -> definition.id().toString()))
                .toList();
    }
}
