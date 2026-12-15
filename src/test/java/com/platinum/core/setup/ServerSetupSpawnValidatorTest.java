package com.platinum.core.setup;

import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

class ServerSetupSpawnValidatorTest {
    private ServerSetupSnapshot snapshot(String mode, String respawn) {
        return new ServerSetupSnapshot(Map.of(
                "core.spawn-village.mode", mode,
                "core.spawn-village.respawn-mode", respawn,
                "core.spawn-village.spawn-location.world", "world",
                "core.spawn-village.spawn-location.x", "10.5",
                "core.spawn-village.spawn-location.y", "80",
                "core.spawn-village.spawn-location.z", "-4",
                "core.spawn-village.spawn-location.yaw", "90",
                "core.spawn-village.spawn-location.pitch", "0"));
    }

    @Test
    void vanillaSpawnAndRespawnModesDoNotRequireConfiguredLocation() {
        ServerSetupSnapshot snapshot = new ServerSetupSnapshot(Map.of(
                "core.spawn-village.mode", "WORLD_SPAWN",
                "core.spawn-village.respawn-mode", "WORLD_DEFAULT"));
        ServerSetupPlan plan = new ServerSetupPlan(ServerSetupProfile.SURVIVAL, List.of());

        assertTrue(ServerSetupSpawnValidator.validate(plan, snapshot).isValid());
    }

    @Test
    void customSpawnModeRequiresCompleteConfiguredLocation() {
        ServerSetupSnapshot snapshot = snapshot("CUSTOM", "WORLD_DEFAULT");
        ServerSetupPlan plan = new ServerSetupPlan(ServerSetupProfile.CUSTOM, List.of());

        assertTrue(ServerSetupSpawnValidator.validate(plan, snapshot).isValid());
    }

    @Test
    void serverRespawnAlsoRequiresConfiguredLocation() {
        ServerSetupSnapshot snapshot = snapshot("WORLD_SPAWN", "SERVER_SPAWN");
        ServerSetupPlan plan = new ServerSetupPlan(ServerSetupProfile.CUSTOM, List.of());

        assertTrue(ServerSetupSpawnValidator.validate(plan, snapshot).isValid());
    }

    @Test
    void invalidModesAreRejectedRatherThanSilentlyFallingBack() {
        ServerSetupSnapshot snapshot = snapshot("NOT_A_MODE", "SOMEWHERE");
        ServerSetupPlan plan = new ServerSetupPlan(ServerSetupProfile.CUSTOM, List.of());

        ServerSetupSpawnValidator.ValidationResult result =
                ServerSetupSpawnValidator.validate(plan, snapshot);

        assertFalse(result.isValid());
        assertEquals(2, result.errors().size());
    }

    @Test
    void incompleteOrNonNumericConfiguredLocationIsRejected() {
        ServerSetupSnapshot snapshot = new ServerSetupSnapshot(Map.of(
                "core.spawn-village.mode", "CUSTOM",
                "core.spawn-village.respawn-mode", "WORLD_DEFAULT",
                "core.spawn-village.spawn-location.world", "",
                "core.spawn-village.spawn-location.x", "NaN",
                "core.spawn-village.spawn-location.y", "not-a-number",
                "core.spawn-village.spawn-location.z", "0",
                "core.spawn-village.spawn-location.yaw", "0",
                "core.spawn-village.spawn-location.pitch", "0"));
        ServerSetupPlan plan = new ServerSetupPlan(ServerSetupProfile.CUSTOM, List.of());

        ServerSetupSpawnValidator.ValidationResult result =
                ServerSetupSpawnValidator.validate(plan, snapshot);

        assertFalse(result.isValid());
        assertTrue(result.errors().stream().anyMatch(message -> message.contains("world")));
        assertTrue(result.errors().stream().anyMatch(message -> message.contains("finite")));
        assertTrue(result.errors().stream().anyMatch(message -> message.contains("numeric")));
    }

    @Test
    void proposedValuesAreValidatedInsteadOfCurrentValues() {
        ServerSetupSnapshot snapshot = snapshot("WORLD_SPAWN", "WORLD_DEFAULT");
        ServerSetupPlan plan = new ServerSetupPlan(ServerSetupProfile.CUSTOM, List.of(
                new ServerSetupChange("core.spawn-village.mode", "WORLD_SPAWN", "CUSTOM",
                        "Use a custom arrival."),
                new ServerSetupChange("core.spawn-village.spawn-location.world", "world", "",
                        "Deliberately invalid proposed world.")));

        assertFalse(ServerSetupSpawnValidator.validate(plan, snapshot).isValid());
    }

    @Test
    void validationErrorsAreImmutable() {
        ServerSetupSpawnValidator.ValidationResult result =
                new ServerSetupSpawnValidator.ValidationResult(List.of("problem"));
        assertThrows(UnsupportedOperationException.class, () -> result.errors().add("another"));
    }
}
