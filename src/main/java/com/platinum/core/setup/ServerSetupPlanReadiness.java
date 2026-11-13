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
        Objects.requireNonNull(plan, "plan");
        Objects.requireNonNull(latestSnapshot, "latestSnapshot");
        Objects.requireNonNull(approvals, "approvals");
        Objects.requireNonNull(expectedOwnerId, "expectedOwnerId");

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

        if (!approvals.fullyApproves(plan, latestSnapshot, expectedOwnerId)) {
            blockers.add("Every effective setting change requires an individual approval from the expected owner "
                    + "for this exact plan and current configuration snapshot.");
        }

        return new ReadinessResult(blockers);
    }
}
