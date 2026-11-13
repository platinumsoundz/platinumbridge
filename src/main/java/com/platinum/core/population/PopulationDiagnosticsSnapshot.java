package com.platinum.core.population;

/** Read-only operational snapshot; identity counts are not presented as live entity counts. */
public record PopulationDiagnosticsSnapshot(
        int npcIdentities,
        int scheduledNpcs,
        int patrolGroups,
        int inventories,
        int respawnPending,
        int recoveryReviewRequired,
        int remainingTickOperations,
        PopulationFeatureFlags featureFlags
) {
    public PopulationDiagnosticsSnapshot {
        if (npcIdentities < 0 || scheduledNpcs < 0 || patrolGroups < 0 || inventories < 0
                || respawnPending < 0 || recoveryReviewRequired < 0
                || remainingTickOperations < 0 || featureFlags == null) {
            throw new IllegalArgumentException("Invalid population diagnostics snapshot.");
        }
        if (scheduledNpcs > npcIdentities || inventories > npcIdentities
                || respawnPending + recoveryReviewRequired > npcIdentities) {
            throw new IllegalArgumentException("Population diagnostics counts exceed identity totals.");
        }
    }
}
