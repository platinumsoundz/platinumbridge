package com.platinum.core.setup;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/**
 * Final read-only preflight for a future setup apply operation.
 *
 * This class verifies the preview against a freshly captured snapshot and
 * checks individual approvals. It does not write configuration or perform
 * the apply operation.
 */
public final class ServerSetupPlanReadiness {
    /** Owner approvals must be re-confirmed after this short review window. */
    public static final long APPROVAL_VALIDITY_MILLIS = 15L * 60L * 1000L;

    private ServerSetupPlanReadiness() {
    }

    public record ReadinessResult(List<String> blockers) {
        public ReadinessResult {
            blockers = List.copyOf(Objects.requireNonNull(blockers, "blockers"));
        }

        public boolean isReady() {
            return blockers.isEmpty();
        }
    }

    public static ReadinessResult check(
            ServerSetupPlan plan,
            ServerSetupSnapshot latestSnapshot,
            ServerSetupApprovalSet approvals,
            String expectedOwnerId) {
        return check(plan, latestSnapshot, approvals, expectedOwnerId,
                System.currentTimeMillis(), APPROVAL_VALIDITY_MILLIS);
    }

    /** Clock-injected overload keeps expiry checks deterministic in source tests. */
    public static ReadinessResult check(
            ServerSetupPlan plan,
            ServerSetupSnapshot latestSnapshot,
            ServerSetupApprovalSet approvals,
            String expectedOwnerId,
            long nowEpochMillis,
            long maximumApprovalAgeMillis) {
        Objects.requireNonNull(plan, "plan");
        Objects.requireNonNull(latestSnapshot, "latestSnapshot");
        Objects.requireNonNull(approvals, "approvals");
        Objects.requireNonNull(expectedOwnerId, "expectedOwnerId");
        if (nowEpochMillis <= 0 || maximumApprovalAgeMillis <= 0) {
            throw new IllegalArgumentException("Approval time and maximum age must be positive");
        }

        List<String> blockers = new ArrayList<>();
        for (ServerSetupChange change : plan.changes()) {
            if (!latestSnapshot.contains(change.settingPath())) {
                blockers.add("Current configuration no longer contains: " + change.settingPath());
            } else if (!change.currentValue().equals(latestSnapshot.valueOf(change.settingPath()))) {
                blockers.add("Current value changed since preview: " + change.settingPath());
            }
        }

        ServerSetupSpawnValidator.ValidationResult spawnValidation =
                ServerSetupSpawnValidator.validate(plan, latestSnapshot);
        blockers.addAll(spawnValidation.errors());

        if (!approvals.fullyApprovesWithin(
                plan, latestSnapshot, expectedOwnerId, nowEpochMillis, maximumApprovalAgeMillis)) {
            blockers.add("Every effective setting change requires a recent individual approval from the expected "
                    + "owner for this exact plan and current configuration snapshot; expired or future-dated "
                    + "approvals do not count.");
        }

        return new ReadinessResult(blockers);
    }
}
