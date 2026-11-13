package com.platinum.core.setup;

import java.util.HashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;

/**
 * Immutable, preview-only setup plan. It records proposed differences but
 * intentionally provides no method that writes configuration or enables modules.
 */
public record ServerSetupPlan(ServerSetupProfile profile, List<ServerSetupChange> changes) {

    public ServerSetupPlan {
        profile = Objects.requireNonNull(profile, "profile");
        changes = List.copyOf(Objects.requireNonNull(changes, "changes"));

        Set<String> paths = new HashSet<>();
        for (ServerSetupChange change : changes) {
            Objects.requireNonNull(change, "changes must not contain null");
            if (!paths.add(change.settingPath())) {
                throw new IllegalArgumentException(
                        "Duplicate setup setting path: " + change.settingPath());
            }
        }
    }

    public boolean isPreviewOnly() {
        return true;
    }

    public boolean hasEffectiveChanges() {
        return changes.stream().anyMatch(ServerSetupChange::isEffectiveChange);
    }

    /** The plan may be applied only after explicit owner approval in a future workflow. */
    public boolean requiresOwnerConfirmation() {
        return hasEffectiveChanges();
    }

    public long effectiveChangeCount() {
        return changes.stream().filter(ServerSetupChange::isEffectiveChange).count();
    }
}
