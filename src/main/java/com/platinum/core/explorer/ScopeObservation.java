package com.platinum.core.explorer;

import org.bukkit.entity.EntityType;

/** Safe, short-lived description of a visible non-player living target. */
public record ScopeObservation(EntityType entityType, double distance, double health, double maximumHealth) {
}
