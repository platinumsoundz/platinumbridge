package com.platinum.core.population;

/** Bounded summary of one due-respawn pass. */
public record PopulationRespawnTickResult(
        int inspected,
        int spawned,
        int reconciled,
        int deferred,
        int reviewRequired,
        boolean budgetStopped
) {
    public PopulationRespawnTickResult {
        if (inspected < 0 || spawned < 0 || reconciled < 0
                || deferred < 0 || reviewRequired < 0) {
            throw new IllegalArgumentException("Respawn counters cannot be negative.");
        }
    }
}
