package com.platinum.core.setup;

import java.util.Objects;

/**
 * One proposed configuration difference in a setup preview.
 *
 * This value object deliberately has no configuration or Bukkit dependencies
 * and cannot apply the proposed value.
 */
public record ServerSetupChange(
        String settingPath,
        String currentValue,
        String proposedValue,
        String reason) {

    public ServerSetupChange {
        settingPath = requireText(settingPath, "settingPath");
        currentValue = Objects.requireNonNull(currentValue, "currentValue");
        proposedValue = Objects.requireNonNull(proposedValue, "proposedValue");
        reason = requireText(reason, "reason");
    }

    public boolean isEffectiveChange() {
        return !currentValue.equals(proposedValue);
    }

    /** Every effective setup change requires a separate owner approval. */
    public boolean requiresOwnerConfirmation() {
        return isEffectiveChange();
    }

    private static String requireText(String value, String name) {
        Objects.requireNonNull(value, name);
        if (value.isBlank()) {
            throw new IllegalArgumentException(name + " must not be blank");
        }
        return value.trim();
    }
}
