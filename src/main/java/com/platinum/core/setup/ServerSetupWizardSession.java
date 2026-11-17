package com.platinum.core.setup;

import com.platinum.core.spawn.SpawnMode;
import com.platinum.core.spawn.SpawnRespawnMode;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;

/**
 * Durable owner-scoped setup draft shared by console and in-game interfaces.
 *
 * A session only collects proposed values. It does not persist configuration,
 * approve a setting, grant a role, write a world, or apply a setup transaction.
 */
public record ServerSetupWizardSession(
        UUID ownerId,
        ServerSetupProfile profile,
        SpawnMode spawnMode,
        SpawnRespawnMode respawnMode,
        Step step,
        long createdAtEpochMillis,
        long updatedAtEpochMillis,
        Map<String, String> answers) {

    /** Drafts expire after 30 days; restarting or switching interfaces does not reset the clock. */
    public static final long MAX_AGE_MILLIS = 30L * 24 * 60 * 60 * 1000;

    public enum Step {
        PROFILE,
        SPAWN_MODE,
        RESPAWN_MODE,
        QUESTIONNAIRE,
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
        if (step.ordinal() >= Step.QUESTIONNAIRE.ordinal() && respawnMode == null) {
            throw new IllegalArgumentException("A respawn mode is required before the questionnaire");
        }
        answers = Collections.unmodifiableMap(new LinkedHashMap<>(
                ServerSetupQuestionnaire.validateAnswers(answers == null ? Map.of() : answers)));
        if (step.ordinal() < Step.QUESTIONNAIRE.ordinal() && !answers.isEmpty()) {
            throw new IllegalArgumentException("Questionnaire answers cannot exist before the questionnaire step");
        }
        if (step == Step.QUESTIONNAIRE && ServerSetupQuestionnaire.isComplete(answers)) {
            throw new IllegalArgumentException("A complete questionnaire must be marked ready for preview");
        }
        if (step == Step.READY_FOR_PREVIEW && !ServerSetupQuestionnaire.isComplete(answers)) {
            throw new IllegalArgumentException("The setup questionnaire must be complete before preview");
        }
    }

    /** Compatibility constructor for existing focused callers that have no questionnaire answers yet. */
    public ServerSetupWizardSession(UUID ownerId, ServerSetupProfile profile,
                                    SpawnMode spawnMode, SpawnRespawnMode respawnMode,
                                    Step step, long createdAtEpochMillis, long updatedAtEpochMillis) {
        this(ownerId, profile, spawnMode, respawnMode, step,
                createdAtEpochMillis, updatedAtEpochMillis, Map.of());
    }

    public static ServerSetupWizardSession start(UUID ownerId, long now) {
        return new ServerSetupWizardSession(ownerId, null, null, null,
                Step.PROFILE, now, now, Map.of());
    }

    public ServerSetupWizardSession chooseProfile(ServerSetupProfile value, long now) {
        requireActive(now);
        if (step != Step.PROFILE) throw new IllegalStateException("The wizard is not waiting for a profile.");
        return next(Objects.requireNonNull(value, "profile"), null, null,
                Step.SPAWN_MODE, now, Map.of());
    }

    public ServerSetupWizardSession chooseSpawnMode(SpawnMode value, long now) {
        requireActive(now);
        if (step != Step.SPAWN_MODE) throw new IllegalStateException("The wizard is not waiting for a spawn mode.");
        return next(profile, Objects.requireNonNull(value, "spawnMode"), null,
                Step.RESPAWN_MODE, now, Map.of());
    }

    public ServerSetupWizardSession chooseRespawnMode(SpawnRespawnMode value, long now) {
        requireActive(now);
        if (step != Step.RESPAWN_MODE) throw new IllegalStateException("The wizard is not waiting for a respawn mode.");
        return next(profile, spawnMode, Objects.requireNonNull(value, "respawnMode"),
                Step.QUESTIONNAIRE, now, Map.of());
    }

    public ServerSetupWizardSession answer(String questionId, String option, long now) {
        requireActive(now);
        if (step != Step.QUESTIONNAIRE && step != Step.READY_FOR_PREVIEW) {
            throw new IllegalStateException("The wizard is not waiting for questionnaire answers.");
        }
        Map<String, String> updated = ServerSetupQuestionnaire.withAnswer(answers, questionId, option);
        Step nextStep = ServerSetupQuestionnaire.isComplete(updated)
                ? Step.READY_FOR_PREVIEW : Step.QUESTIONNAIRE;
        return next(profile, spawnMode, respawnMode, nextStep, now, updated);
    }

    public boolean isReadyForPreview() {
        return step == Step.READY_FOR_PREVIEW && ServerSetupQuestionnaire.isComplete(answers);
    }

    public boolean isExpired(long now) {
        return now < createdAtEpochMillis || now - createdAtEpochMillis > MAX_AGE_MILLIS;
    }

    public void requireOwner(UUID actorId) {
        if (!ownerId.equals(Objects.requireNonNull(actorId, "actorId"))) {
            throw new SecurityException("Setup wizard belongs to a different owner.");
        }
    }

    public void requireActive(long now) {
        if (isExpired(now)) throw new IllegalStateException("Setup wizard session expired; cancel it and start a new draft.");
    }

    private ServerSetupWizardSession next(ServerSetupProfile nextProfile, SpawnMode nextSpawn,
                                          SpawnRespawnMode nextRespawn, Step nextStep, long now,
                                          Map<String, String> nextAnswers) {
        if (now < updatedAtEpochMillis || now - createdAtEpochMillis > MAX_AGE_MILLIS) {
            throw new IllegalStateException("Setup wizard session expired or clock moved backwards.");
        }
        return new ServerSetupWizardSession(ownerId, nextProfile, nextSpawn, nextRespawn,
                nextStep, createdAtEpochMillis, now, nextAnswers);
    }
}
