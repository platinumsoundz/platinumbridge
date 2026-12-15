package com.platinum.core.setup;

import com.platinum.core.spawn.SpawnMode;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Objects;

/**
 * Validates the proposed spawn configuration values in a setup preview.
 * World loading, border, chunk, floor, clearance and hazard checks remain the
 * responsibility of the existing runtime safe-spawn service.
 */
public final class ServerSetupSpawnValidator {
    private static final String SPAWN_MODE = "core.spawn-village.mode";
    private static final String RESPAWN_MODE = "core.spawn-village.respawn-mode";
    private static final String WORLD = "core.spawn-village.spawn-location.world";
    private static final List<String> COORDINATES = List.of(
            "core.spawn-village.spawn-location.x",
            "core.spawn-village.spawn-location.y",
            "core.spawn-village.spawn-location.z",
            "core.spawn-village.spawn-location.yaw",
            "core.spawn-village.spawn-location.pitch");

    private ServerSetupSpawnValidator() {
    }

    public record ValidationResult(List<String> errors) {
        public ValidationResult {
            errors = List.copyOf(Objects.requireNonNull(errors, "errors"));
        }

        public boolean isValid() {
            return errors.isEmpty();
        }
    }

    public static ValidationResult validate(ServerSetupPlan plan, ServerSetupSnapshot snapshot) {
        Objects.requireNonNull(plan, "plan");
        Objects.requireNonNull(snapshot, "snapshot");
        List<String> errors = new ArrayList<>();

        String spawnMode = proposedValue(plan, snapshot, SPAWN_MODE, errors);
        String respawnMode = proposedValue(plan, snapshot, RESPAWN_MODE, errors);
        boolean configuredLocationRequired = false;

        if (spawnMode != null) {
            try {
                SpawnMode parsed = SpawnMode.valueOf(spawnMode.trim().toUpperCase(Locale.ROOT));
                configuredLocationRequired |= parsed.usesConfiguredLocation();
            } catch (IllegalArgumentException invalid) {
                errors.add("Unsupported spawn mode: " + spawnMode);
            }
        }

        if (respawnMode != null) {
            String normalized = respawnMode.trim().toUpperCase(Locale.ROOT);
            if (!normalized.equals("WORLD_DEFAULT") && !normalized.equals("SERVER_SPAWN")) {
                errors.add("Unsupported respawn mode: " + respawnMode);
            } else if (normalized.equals("SERVER_SPAWN")) {
                configuredLocationRequired = true;
            }
        }

        if (configuredLocationRequired) {
            String world = proposedValue(plan, snapshot, WORLD, errors);
            if (world != null && world.isBlank()) {
                errors.add("A non-empty spawn-location world is required for the selected spawn mode.");
            }
            for (String path : COORDINATES) {
                String value = proposedValue(plan, snapshot, path, errors);
                if (value != null) {
                    try {
                        double parsed = Double.parseDouble(value.trim());
                        if (!Double.isFinite(parsed)) {
                            errors.add("Spawn location value must be finite: " + path);
                        }
                    } catch (NumberFormatException invalid) {
                        errors.add("Spawn location value must be numeric: " + path);
                    }
                }
            }
        }

        return new ValidationResult(errors);
    }

    private static String proposedValue(
            ServerSetupPlan plan, ServerSetupSnapshot snapshot, String path, List<String> errors) {
        for (ServerSetupChange change : plan.changes()) {
            if (change.settingPath().equals(path)) {
                return change.proposedValue();
            }
        }
        if (!snapshot.contains(path)) {
            errors.add("Setup snapshot is missing required setting: " + path);
            return null;
        }
        return snapshot.valueOf(path);
    }
}
