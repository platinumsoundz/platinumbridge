package com.platinum.core.adventure;

/** Read-only companion roster entry for menus, inspection and player summaries. */
public record CompanionRosterSummary(
        java.util.UUID instanceId,
        String catalogueId,
        String entityType,
        CompanionRoster.State state,
        CompanionStance stance,
        int level,
        long experience,
        String customName,
        String acquisitionSource
) {
    public CompanionRosterSummary {
        java.util.Objects.requireNonNull(instanceId, "instanceId");
        if (catalogueId == null || catalogueId.isBlank()) catalogueId = "legacy";
        if (entityType == null || entityType.isBlank()) entityType = "unknown";
        java.util.Objects.requireNonNull(state, "state");
        java.util.Objects.requireNonNull(stance, "stance");
        if (level < 1 || experience < 0L) throw new IllegalArgumentException("Invalid companion progression.");
        customName = customName == null ? "" : customName;
        acquisitionSource = acquisitionSource == null || acquisitionSource.isBlank()
                ? "legacy" : acquisitionSource;
    }
}
