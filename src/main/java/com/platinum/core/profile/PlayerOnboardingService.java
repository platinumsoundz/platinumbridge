package com.platinum.core.profile;

import java.util.List;
import java.util.Objects;
import java.util.Optional;

/**
 * Optional, player-led onboarding progress. The service never forces a screen
 * open and never grants gameplay permissions or rewards.
 */
public final class PlayerOnboardingService {
    public static final int CURRENT_VERSION = 1;

    public record Step(String id, String titleKey, String descriptionKey) {
        public Step {
            id = Objects.requireNonNull(id, "id");
            titleKey = Objects.requireNonNull(titleKey, "titleKey");
            descriptionKey = Objects.requireNonNull(descriptionKey, "descriptionKey");
            if (!id.matches("[a-z0-9][a-z0-9._-]{0,63}")) {
                throw new IllegalArgumentException("Invalid onboarding step ID.");
            }
        }
    }

    public record Progress(Step step, boolean complete, long completedAtMillis) { }

    private static final List<Step> STEPS = List.of(
            new Step("profile.review", "onboarding.profile.title", "onboarding.profile.description"),
            new Step("controls.review", "onboarding.controls.title", "onboarding.controls.description"),
            new Step("world.review", "onboarding.world.title", "onboarding.world.description"),
            new Step("community.review", "onboarding.community.title", "onboarding.community.description"),
            new Step("progression.review", "onboarding.progression.title", "onboarding.progression.description"),
            new Step("safety.review", "onboarding.safety.title", "onboarding.safety.description")
    );

    public List<Step> steps() {
        return STEPS;
    }

    public Optional<Step> findStep(String stepId) {
        if (stepId == null) return Optional.empty();
        return STEPS.stream().filter(step -> step.id().equals(stepId.trim().toLowerCase(java.util.Locale.ROOT)))
                .findFirst();
    }

    /** Captures only onboarding-owned profile state before a durable save attempt. */
    public Snapshot snapshot(PlayerProfile profile) {
        Objects.requireNonNull(profile, "profile");
        return new Snapshot(profile.onboardingVersion(), profile.completedOnboardingSteps());
    }

    /** Restores onboarding-owned state after a failed profile save. */
    public void restore(PlayerProfile profile, Snapshot snapshot) {
        Objects.requireNonNull(profile, "profile");
        Objects.requireNonNull(snapshot, "snapshot");
        profile.restoreOnboardingState(snapshot.version(), snapshot.completedSteps());
    }

    public record Snapshot(int version, java.util.Map<String, Long> completedSteps) {
        public Snapshot {
            if (version < 0) throw new IllegalArgumentException("Onboarding version cannot be negative.");
            completedSteps = java.util.Map.copyOf(completedSteps);
        }
    }

    public List<Progress> progress(PlayerProfile profile) {
        Objects.requireNonNull(profile, "profile");
        return STEPS.stream().map(step -> {
            String storedId = storedId(step);
            Long completedAt = profile.completedOnboardingSteps().get(storedId);
            return new Progress(step, completedAt != null, completedAt == null ? 0L : completedAt);
        }).toList();
    }

    public boolean complete(PlayerProfile profile, String stepId, long completedAtMillis) {
        Objects.requireNonNull(profile, "profile");
        Step step = findStep(stepId).orElseThrow(
                () -> new IllegalArgumentException("Unknown onboarding step: " + stepId));
        if (completedAtMillis <= 0) throw new IllegalArgumentException("Completion time must be positive.");
        profile.clearOnboardingStep("guide.skipped");
        profile.setOnboardingVersion(CURRENT_VERSION);
        return profile.completeOnboardingStep(storedId(step), completedAtMillis);
    }

    /** Skip is an explicit, persisted choice; no step is silently marked complete. */
    public boolean skip(PlayerProfile profile, long skippedAtMillis) {
        Objects.requireNonNull(profile, "profile");
        if (skippedAtMillis <= 0) throw new IllegalArgumentException("Skip time must be positive.");
        profile.setOnboardingVersion(CURRENT_VERSION);
        return profile.completeOnboardingStep("guide.skipped", skippedAtMillis);
    }

    public boolean isSkipped(PlayerProfile profile) {
        return Objects.requireNonNull(profile, "profile").isOnboardingStepComplete("guide.skipped");
    }

    /** Reopens the optional guide after an explicit skip. */
    public boolean resume(PlayerProfile profile) {
        Objects.requireNonNull(profile, "profile");
        return profile.clearOnboardingStep("guide.skipped");
    }

    public boolean isComplete(PlayerProfile profile) {
        Objects.requireNonNull(profile, "profile");
        return isSkipped(profile) || STEPS.stream()
                .allMatch(step -> profile.isOnboardingStepComplete(storedId(step)));
    }

    public Optional<Step> nextStep(PlayerProfile profile) {
        Objects.requireNonNull(profile, "profile");
        if (isSkipped(profile)) return Optional.empty();
        return STEPS.stream().filter(step -> !profile.isOnboardingStepComplete(storedId(step))).findFirst();
    }

    private static String storedId(Step step) {
        return "guide." + step.id();
    }
}
