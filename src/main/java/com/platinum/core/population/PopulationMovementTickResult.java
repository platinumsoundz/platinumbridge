package com.platinum.core.population;

/** Counts one bounded patrol movement pass; it does not claim server-wide entity totals. */
public record PopulationMovementTickResult(
        int inspected,
        int moving,
        int arrived,
        int blocked,
        int unsafe,
        int budgetSkipped
) {
    public PopulationMovementTickResult {
        if (inspected < 0 || moving < 0 || arrived < 0 || blocked < 0
                || unsafe < 0 || budgetSkipped < 0) {
            throw new IllegalArgumentException("Movement counters cannot be negative.");
        }
    }
}
