package com.platinum.core.setup;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.HexFormat;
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

    /**
     * Stable SHA-256 identity for this exact preview. Change ordering does not
     * affect the result; any profile, path, value or reason change does.
     */
    public String previewFingerprint() {
        StringBuilder canonical = new StringBuilder();
        appendField(canonical, profile.name());

        List<ServerSetupChange> ordered = new ArrayList<>(changes);
        ordered.sort(Comparator.comparing(ServerSetupChange::settingPath));
        for (ServerSetupChange change : ordered) {
            appendField(canonical, change.settingPath());
            appendField(canonical, change.currentValue());
            appendField(canonical, change.proposedValue());
            appendField(canonical, change.reason());
        }

        try {
            byte[] digest = MessageDigest.getInstance("SHA-256")
                    .digest(canonical.toString().getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(digest);
        } catch (NoSuchAlgorithmException impossible) {
            throw new IllegalStateException("SHA-256 is unavailable", impossible);
        }
    }

    private static void appendField(StringBuilder target, String value) {
        target.append(value.length()).append(':').append(value);
    }
}
