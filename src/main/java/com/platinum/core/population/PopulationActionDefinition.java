package com.platinum.core.population;

import java.util.Objects;
import java.util.Set;

/** Immutable permission and role contract for a safe NPC interaction action. */
public record PopulationActionDefinition(
        String actionId,
        String permission,
        Set<PopulationNpcIdentity.Role> allowedRoles,
        boolean requiresOwner,
        boolean mutatesWorld,
        PopulationActionHandler handler
) {
    public PopulationActionDefinition {
        if (actionId == null || !actionId.matches("[a-z0-9][a-z0-9._/-]{0,63}")
                || actionId.contains("..") || actionId.endsWith("/")) {
            throw new IllegalArgumentException("Invalid population action ID.");
        }
        if (permission == null || !permission.matches("platinum\\.population\\.action\\.[a-z0-9][a-z0-9._/-]{0,63}")) {
            throw new IllegalArgumentException("Invalid population action permission.");
        }
        if (!("platinum.population.action." + actionId).equals(permission)) {
            throw new IllegalArgumentException("Population action permission must match its stable action ID.");
        }
        allowedRoles = Set.copyOf(Objects.requireNonNull(allowedRoles, "allowedRoles"));
        if (allowedRoles.isEmpty()) throw new IllegalArgumentException("At least one NPC role must be allowed.");
        Objects.requireNonNull(handler, "handler");
    }
}
