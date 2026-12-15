package com.platinum.core.setup;

import java.io.IOException;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/**
 * Issues one owner approval for one effective setting in one exact preview.
 * Approval persistence is completed before success is returned.
 */
public final class ServerSetupApprovalWorkflow {
    private final ServerSetupApprovalStore store;

    public ServerSetupApprovalWorkflow(Path approvalFile) {
        this(new ServerSetupApprovalStore(approvalFile));
    }

    public ServerSetupApprovalWorkflow(ServerSetupApprovalStore store) {
        this.store = Objects.requireNonNull(store, "store");
    }

    public ServerSetupApproval approveOne(
            ServerSetupOwnerIdentity owner,
            ServerSetupPlan plan,
            ServerSetupSnapshot latestSnapshot,
            String settingPath,
            long approvedAtEpochMillis) throws IOException {
        Objects.requireNonNull(owner, "owner");
        Objects.requireNonNull(plan, "plan");
        Objects.requireNonNull(latestSnapshot, "latestSnapshot");
        if (settingPath == null || settingPath.isBlank()) {
            throw new IllegalArgumentException("A setting path is required");
        }
        if (approvedAtEpochMillis <= 0) {
            throw new IllegalArgumentException("Approval timestamp must be positive");
        }

        List<String> blockers = new ArrayList<>();
        for (ServerSetupChange change : plan.changes()) {
            if (!latestSnapshot.contains(change.settingPath())
                    || !change.currentValue().equals(latestSnapshot.valueOf(change.settingPath()))) {
                blockers.add("Configuration changed since the preview: " + change.settingPath());
            }
        }
        ServerSetupSpawnValidator.ValidationResult validation =
                ServerSetupSpawnValidator.validate(plan, latestSnapshot);
        blockers.addAll(validation.errors());
        if (!blockers.isEmpty()) {
            throw new IllegalStateException("Approval refused: " + String.join("; ", blockers));
        }

        ServerSetupChange selected = plan.changes().stream()
                .filter(change -> change.settingPath().equals(settingPath.trim()))
                .findFirst()
                .orElseThrow(() -> new IllegalArgumentException(
                        "The selected setting is not part of this preview"));
        if (!selected.isEffectiveChange()) {
            throw new IllegalArgumentException("The selected setting has no effective change to approve");
        }

        ServerSetupApproval approval = new ServerSetupApproval(
                selected.settingPath(), plan.previewFingerprint(),
                latestSnapshot.snapshotFingerprint(), owner.ownerId(), approvedAtEpochMillis);
        ServerSetupApprovalSet current = store.load();
        List<ServerSetupApproval> updated = new ArrayList<>(current.approvals());
        updated.add(approval);
        store.save(new ServerSetupApprovalSet(updated));
        return approval;
    }

    public ServerSetupApprovalSet load() throws IOException {
        return store.load();
    }
}
