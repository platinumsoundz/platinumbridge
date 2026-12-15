package com.platinum.core.setup;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * Builds a read-only preview from an already captured snapshot and explicit
 * proposed values. It does not infer profile defaults or apply changes.
 */
public final class ServerSetupPlanBuilder {
    private ServerSetupPlanBuilder() {
    }

    public record Proposal(String proposedValue, String reason) {
        public Proposal {
            proposedValue = Objects.requireNonNull(proposedValue, "proposedValue");
            reason = Objects.requireNonNull(reason, "reason");
            if (reason.isBlank()) {
                throw new IllegalArgumentException("reason must not be blank");
            }
        }
    }

    public static ServerSetupPlan build(
            ServerSetupProfile profile,
            ServerSetupSnapshot snapshot,
            Map<String, Proposal> proposals) {
        Objects.requireNonNull(profile, "profile");
        Objects.requireNonNull(snapshot, "snapshot");
        Objects.requireNonNull(proposals, "proposals");

        List<Map.Entry<String, Proposal>> ordered = new ArrayList<>(proposals.entrySet());
        ordered.sort(Map.Entry.comparingByKey(Comparator.naturalOrder()));

        List<ServerSetupChange> changes = new ArrayList<>();
        for (Map.Entry<String, Proposal> entry : ordered) {
            String path = Objects.requireNonNull(entry.getKey(), "proposal path");
            Proposal proposal = Objects.requireNonNull(entry.getValue(), "proposal for " + path);
            if (!ServerSetupSnapshot.supportedPaths().contains(path)) {
                throw new IllegalArgumentException("Unsupported setup proposal path: " + path);
            }
            if (!snapshot.contains(path)) {
                throw new IllegalArgumentException("Snapshot is missing setup setting: " + path);
            }
            changes.add(new ServerSetupChange(
                    path, snapshot.valueOf(path), proposal.proposedValue(), proposal.reason()));
        }
        return new ServerSetupPlan(profile, changes);
    }
}
