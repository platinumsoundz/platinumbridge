package com.platinum.core.setup;

import com.platinum.core.spawn.SpawnMode;
import com.platinum.core.spawn.SpawnRespawnMode;

import java.util.Objects;
import java.util.UUID;

/**
 * Short-lived, owner-scoped server setup wizard draft.
 *
 * A session only collects proposed values. It does not persist configuration,
 * approve a setting, write a world, or apply a setup transaction.
 */
public record ServerSetupWizardSession(
        UUID ownerId,
        ServerSetupProfile profile,
        SpawnMode spawnMode,
        SpawnRespawnMode respawnMode,
        Step step,
        long createdAtEpochMillis,
        long updatedAtEpochMillis) {

    public static final long MAX_AGE_MILLIS = 15 * 60 * 1000L;

    public enum Step {
        PROFILE,
        SPAWN_MODE,
        RESPAWN_MODE,
        READY_FOR_PREVIEW
    }

    public ServerSetupWizardSession {
        ownerId = Objects.requireNonNull(ownerId, "ownerId");
        step = Objects.requireNonNull(step, "step");
        if (createdAtEpochMillis < 0 || updatedAtEpochMillis < createdAtEpochMillis) {
            throw new IllegalArgumentException("Invalid setup wizard timestamps");
        }
        if (updatedAtEpochMillis - createdAtEpochMillis > MAX_AGE_MILLIS) {
            throw new IllegalArgumentException("Setup wizard session has expired");
        }
        if (step.ordinal() >= Step.SPAWN_MODE.ordinal() && profile == null) {
            throw new IllegalArgumentException("A server profile is required before spawn mode");
        }
        if (step.ordinal() >= Step.RESPAWN_MODE.ordinal() && spawnMode == null) {
            throw new IllegalArgumentException("A spawn mode is required before respawn mode");
        }
        if (step == Step.READY_FOR_PREVIEW && respawnMode == null) {
            throw new IllegalArgumentException("A respawn mode is required before preview");
        }
    }

    public static ServerSetupWizardSession start(UUID ownerId, long now) {
        return new ServerSetupWizardSession(ownerId, null, null, null, Step.PROFILE, now, now);
    }

    public ServerSetupWizardSession chooseProfile(ServerSetupProfile value, long now) {
        requireActive(now);
        if (step != Step.PROFILE) throw new IllegalStateException("The wizard is not waiting for a profile.");
        return next(Objects.requireNonNull(value, "profile"), null, null, Step.SPAWN_MODE, now);
    }

    public ServerSetupWizardSession chooseSpawnMode(SpawnMode value, long now) {
        requireActive(now);
        if (step != Step.SPAWN_MODE) throw new IllegalStateException("The wizard is not waiting for a spawn mode.");
        return next(profile, Objects.requireNonNull(value, "spawnMode"), null, Step.RESPAWN_MODE, now);
    }

    public ServerSetupWizardSession chooseRespawnMode(SpawnRespawnMode value, long now) {
        requireActive(now);
        if (step != Step.RESPAWN_MODE) throw new IllegalStateException("The wizard is not waiting for a respawn mode.");
        return next(profile, spawnMode, Objects.requireNonNull(value, "respawnMode"), Step.READY_FOR_PREVIEW, now);
    }

    public boolean isReadyForPreview() {
        return step == Step.READY_FOR_PREVIEW;
    }

    public boolean isExpired(long now) {
        return now < createdAtEpochMillis || now - updatedAtEpochMillis > MAX_AGE_MILLIS;
    }

    public void requireOwner(UUID actorId) {
        if (!ownerId.equals(Objects.requireNonNull(actorId, "actorId"))) {
            throw new SecurityException("Setup wizard belongs to a different owner.");
        }
    }

    public void requireActive(long now) {
        if (isExpired(now)) throw new IllegalStateException("Setup wizard session expired; start it again.");
    }

    private ServerSetupWizardSession next(ServerSetupProfile nextProfile, SpawnMode nextSpawn,
                                          SpawnRespawnMode nextRespawn, Step nextStep, long now) {
        if (now < updatedAtEpochMillis || now - createdAtEpochMillis > MAX_AGE_MILLIS) {
            throw new IllegalStateException("Setup wizard session expired or clock moved backwards.");
        }
        return new ServerSetupWizardSession(ownerId, nextProfile, nextSpawn, nextRespawn,
                nextStep, createdAtEpochMillis, now);
    }
}
