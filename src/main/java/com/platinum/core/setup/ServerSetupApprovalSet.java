package com.platinum.core.setup;

import java.util.HashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;

/**
 * Immutable collection of individual owner approvals. Approval is valid only
 * for the exact plan, exact captured configuration snapshot and expected owner.
 */
public record ServerSetupApprovalSet(List<ServerSetupApproval> approvals) {
    public ServerSetupApprovalSet {
        approvals = List.copyOf(Objects.requireNonNull(approvals, "approvals"));
        Set<ApprovalKey> keys = new HashSet<>();
        for (ServerSetupApproval approval : approvals) {
            Objects.requireNonNull(approval, "approvals must not contain null");
            ApprovalKey key = new ApprovalKey(approval.ownerId(), approval.planFingerprint(),
                    approval.snapshotFingerprint(), approval.settingPath());
            if (!keys.add(key)) {
                throw new IllegalArgumentException(
                        "Duplicate approval for setting: " + approval.settingPath());
            }
        }
    }

    /**
     * Identity-only matching helper retained for preview diagnostics and
     * compatibility. It does not check approval age and MUST NOT authorize
     * an apply operation. Apply readiness must use fullyApprovesWithin.
     *
     * @deprecated use fullyApprovesWithin when checking apply readiness
     */
    @Deprecated
    public boolean fullyApproves(
            ServerSetupPlan plan, ServerSetupSnapshot snapshot, String expectedOwnerId) {
        Objects.requireNonNull(plan, "plan");
        Objects.requireNonNull(snapshot, "snapshot");
        String ownerId = requireOwnerId(expectedOwnerId);
        String planFingerprint = plan.previewFingerprint();
        String snapshotFingerprint = snapshot.snapshotFingerprint();

        for (ServerSetupChange change : plan.changes()) {
            if (!change.isEffectiveChange()) {
                continue;
            }
            boolean approved = approvals.stream().anyMatch(approval ->
                    approval.ownerId().equals(ownerId)
                            && approval.settingPath().equals(change.settingPath())
                            && approval.planFingerprint().equals(planFingerprint)
                            && approval.snapshotFingerprint().equals(snapshotFingerprint));
            if (!approved) {
                return false;
            }
        }
        return true;
    }

    /**
     * Time-bounded variant used by the final readiness gate. Future-dated
     * approvals are rejected so a clock mismatch cannot make them valid early.
     */
    public boolean fullyApprovesWithin(
            ServerSetupPlan plan,
            ServerSetupSnapshot snapshot,
            String expectedOwnerId,
            long nowEpochMillis,
            long maximumAgeMillis) {
        Objects.requireNonNull(plan, "plan");
        Objects.requireNonNull(snapshot, "snapshot");
        String ownerId = requireOwnerId(expectedOwnerId);
        if (nowEpochMillis <= 0 || maximumAgeMillis <= 0) {
            throw new IllegalArgumentException("Approval time and maximum age must be positive");
        }
        String planFingerprint = plan.previewFingerprint();
        String snapshotFingerprint = snapshot.snapshotFingerprint();

        for (ServerSetupChange change : plan.changes()) {
            if (!change.isEffectiveChange()) continue;
            boolean approved = approvals.stream().anyMatch(approval -> {
                long approvedAt = approval.approvedAtEpochMillis();
                return approval.ownerId().equals(ownerId)
                        && approval.settingPath().equals(change.settingPath())
                        && approval.planFingerprint().equals(planFingerprint)
                        && approval.snapshotFingerprint().equals(snapshotFingerprint)
                        && approvedAt <= nowEpochMillis
                        && nowEpochMillis - approvedAt <= maximumAgeMillis;
            });
            if (!approved) return false;
        }
        return true;
    }
    public long matchingApprovalCount(
            ServerSetupPlan plan, ServerSetupSnapshot snapshot, String expectedOwnerId) {
        Objects.requireNonNull(plan, "plan");
        Objects.requireNonNull(snapshot, "snapshot");
        String ownerId = requireOwnerId(expectedOwnerId);
        String planFingerprint = plan.previewFingerprint();
        String snapshotFingerprint = snapshot.snapshotFingerprint();
        return approvals.stream().filter(approval ->
                approval.ownerId().equals(ownerId)
                        && plan.changes().stream().anyMatch(change ->
                                change.isEffectiveChange()
                                        && change.settingPath().equals(approval.settingPath()))
                        && approval.planFingerprint().equals(planFingerprint)
                        && approval.snapshotFingerprint().equals(snapshotFingerprint))
                .count();
    }

    private record ApprovalKey(
            String ownerId, String planFingerprint, String snapshotFingerprint, String settingPath) {
    }

    private static String requireOwnerId(String ownerId) {
        Objects.requireNonNull(ownerId, "expectedOwnerId");
        if (ownerId.isBlank()) {
            throw new IllegalArgumentException("expectedOwnerId must not be blank");
        }
        return ownerId.trim();
    }
}
