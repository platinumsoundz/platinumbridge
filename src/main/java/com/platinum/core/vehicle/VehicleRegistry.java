package com.platinum.core.vehicle;

import com.platinum.core.content.ContentId;

import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;

/** Immutable allow-list of vehicle definitions the garage is permitted to spawn. */
public final class VehicleRegistry {
    private final Map<ContentId, VehicleDefinition> definitions;

    public VehicleRegistry(Collection<VehicleDefinition> definitions) {
        Objects.requireNonNull(definitions, "definitions");
        Map<ContentId, VehicleDefinition> indexed = new LinkedHashMap<>();
        for (VehicleDefinition definition : definitions) {
            Objects.requireNonNull(definition, "definition");
            if (indexed.putIfAbsent(definition.contentId(), definition) != null) {
                throw new IllegalArgumentException("Duplicate vehicle content ID: " + definition.contentId());
            }
        }
        if (indexed.isEmpty()) throw new IllegalArgumentException("Vehicle registry cannot be empty.");
        this.definitions = Map.copyOf(indexed);
    }

    public static VehicleRegistry builtIn() {
        return new VehicleRegistry(java.util.List.of(new VehicleDefinition(
                ContentId.parse("platinum:vehicle/starter_minecart"),
                "MINECART", true, 1, "Starter Minecart")));
    }

    public Optional<VehicleDefinition> find(ContentId id) {
        return Optional.ofNullable(definitions.get(Objects.requireNonNull(id, "id")));
    }

    public VehicleDefinition require(ContentId id) {
        return find(id).orElseThrow(() -> new IllegalArgumentException(
                "Vehicle type is not registered: " + id));
    }

    public Collection<VehicleDefinition> all() {
        return definitions.values();
    }
}
