package com.platinum.core.population;

/** Read-only operational snapshot with stored counts clearly separated from live index metrics. */
public record PopulationDiagnosticsSnapshot(
        int npcIdentities,
        int scheduledNpcs,
        int patrolGroups,
        int inventories,
        int respawnPending,
        int recoveryReviewRequired,
        int remainingTickOperations,
        int indexedLoadedEntities,
        int queuedChunks,
        boolean gatheringProvenanceConfigured,
        PopulationFeatureFlags featureFlags
) {
    public PopulationDiagnosticsSnapshot {
        if (npcIdentities < 0 || scheduledNpcs < 0 || patrolGroups < 0 || inventories < 0
                || respawnPending < 0 || recoveryReviewRequired < 0
                || remainingTickOperations < 0 || indexedLoadedEntities < 0
                || queuedChunks < 0 || featureFlags == null) {
            throw new IllegalArgumentException("Invalid population diagnostics snapshot.");
        }
        if (scheduledNpcs > npcIdentities || inventories > npcIdentities
                || respawnPending + recoveryReviewRequired > npcIdentities) {
            throw new IllegalArgumentException("Population diagnostics counts exceed identity totals.");
        }
    }

    /** Compatibility constructor for callers that only have stored-state metrics. */
    public PopulationDiagnosticsSnapshot(int npcIdentities, int scheduledNpcs, int patrolGroups,
                                         int inventories, int respawnPending, int recoveryReviewRequired,
                                         int remainingTickOperations, PopulationFeatureFlags featureFlags) {
        this(npcIdentities, scheduledNpcs, patrolGroups, inventories, respawnPending,
                recoveryReviewRequired, remainingTickOperations, 0, 0, false, featureFlags);
    }
}
