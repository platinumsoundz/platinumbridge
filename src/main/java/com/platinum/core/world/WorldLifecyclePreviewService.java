package com.platinum.core.world;

import java.nio.file.Path;
import java.util.Objects;

/**
 * Composes managed-path validation with live-state supplied by the owning
 * server adapter. This service is strictly read-only: it never loads,
 * unloads, creates, copies, resets or deletes a world.
 */
public final class WorldLifecyclePreviewService {
    @FunctionalInterface
    public interface SnapshotProvider {
        WorldLifecycleRules.Snapshot capture(WorldLifecycleRules.Operation operation, String normalizedWorldName, Path resolvedWorldPath);
    }

    public record Result(ManagedWorldPathRules.Resolution path,
                         WorldLifecycleRules.Preview preview) {
        public Result {
            Objects.requireNonNull(path, "path");
            Objects.requireNonNull(preview, "preview");
        }

        public boolean permittedForOwnerReview() {
            return path.permitted() && preview.permitted();
        }
    }

    private final Path managedRoot;
    private final SnapshotProvider snapshots;

    public WorldLifecyclePreviewService(Path managedRoot, SnapshotProvider snapshots) {
        this.managedRoot = Objects.requireNonNull(managedRoot, "managedRoot");
        this.snapshots = Objects.requireNonNull(snapshots, "snapshots");
    }

    public Result preview(WorldLifecycleRules.Operation operation, String worldName) {
        ManagedWorldPathRules.Resolution resolution =
                ManagedWorldPathRules.resolve(managedRoot, worldName);
        if (!resolution.permitted()) {
            WorldLifecycleRules.Preview denied = WorldLifecycleRules.preview(
                    operation, worldName, null);
            return new Result(resolution, denied);
        }
        WorldLifecycleRules.Snapshot snapshot;
        try {
            snapshot = snapshots.capture(operation, resolution.worldName(), resolution.path());
            if (snapshot != null && snapshot.targetExists() != resolution.targetExists()) {
                snapshot = new WorldLifecycleRules.Snapshot(
                        resolution.targetExists(), snapshot.targetLoaded(), snapshot.onlinePlayers(),
                        snapshot.activeClaims(), snapshot.activeEvents(), snapshot.unresolvedTransactions(),
                        snapshot.protectedWorld(), snapshot.backupVerified(),
                        snapshot.sourceWithinManagedRoot(), snapshot.sourceReadable());
            }
        } catch (RuntimeException unavailable) {
            snapshot = null;
        }
        WorldLifecycleRules.Preview preview =
                WorldLifecycleRules.preview(operation, resolution.worldName(), snapshot);
        return new Result(resolution, preview);
    }
}
