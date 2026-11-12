package com.platinum.core.ability;

/**
 * Result of an ability activation attempt.
 */
public enum AbilityResult {
    ACTIVATED,
    UNKNOWN_ABILITY,
    PLAYER_UNAVAILABLE,
    NO_PERMISSION,
    LOCKED,
    REQUIREMENTS_NOT_MET,
    CANCELLED,
    ON_COOLDOWN,
    EXECUTION_FAILED
}
