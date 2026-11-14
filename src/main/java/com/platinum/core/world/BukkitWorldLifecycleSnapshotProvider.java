package com.platinum.core.world;

import com.platinum.core.property.PropertyService;
import com.platinum.core.encounter.EncounterDirector;
import com.platinum.core.survival.EventDirectorService;
import org.bukkit.Server;
import org.bukkit.World;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Objects;

/**
 * Read-only Paper snapshot adapter for world lifecycle previews.
 *
 * Unknown transaction coverage and unverified backups deliberately block
 * export/reset/delete. This adapter never assumes that an absent integration
 * means there are no pending transactions or that a backup is safe.
 */
public final class BukkitWorldLifecycleSnapshotProvider
        implements WorldLifecyclePreviewService.SnapshotProvider {

    private final Server server;
    private final PropertyService properties;
    private final EventDirectorService events;
    private final EncounterDirector encounters;
    private final java.util.function.Predicate<String> protectedWorld;
    private final java.util.function.Predicate<String> verifiedBackup;

    public BukkitWorldLifecycleSnapshotProvider(Server server, PropertyService properties,
                                                EventDirectorService events, EncounterDirector encounters,
                                                java.util.function.Predicate<String> protectedWorld,
                                                java.util.function.Predicate<String> verifiedBackup) {
        this.server = Objects.requireNonNull(server, "server");
        this.properties = Objects.requireNonNull(properties, "properties");
        this.events = Objects.requireNonNull(events, "events");
        this.encounters = Objects.requireNonNull(encounters, "encounters");
        this.protectedWorld = Objects.requireNonNull(protectedWorld, "protectedWorld");
        this.verifiedBackup = Objects.requireNonNull(verifiedBackup, "verifiedBackup");
    }

    @Override
    public WorldLifecycleRules.Snapshot capture(WorldLifecycleRules.Operation operation,
                                                String worldName, Path resolvedWorldPath) {
        Objects.requireNonNull(operation, "operation");
        Objects.requireNonNull(resolvedWorldPath, "resolvedWorldPath");
        boolean exists = Files.isDirectory(resolvedWorldPath) && Files.isReadable(resolvedWorldPath);
        World loaded = server.getWorld(worldName);
        int onlinePlayers = loaded == null ? 0 : loaded.getPlayers().size();
        int claims = properties.countClaimsInWorld(worldName);
        int activeEvents = loaded == null ? Integer.MAX_VALUE : (int) events.snapshots().stream()
                .filter(snapshot -> snapshot.status() == EventDirectorService.Status.SCHEDULED
                        || snapshot.status() == EventDirectorService.Status.WARNING
                        || snapshot.status() == EventDirectorService.Status.ACTIVE
                        || snapshot.status() == EventDirectorService.Status.PAUSED
                        || snapshot.status() == EventDirectorService.Status.RESOLUTION)
                .filter(snapshot -> snapshot.plan().region().worldId().equals(loaded.getUID()))
                .count() + encounters.activeCount();

        // The current source does not expose one complete world-scoped recovery index.
        // A positive sentinel intentionally blocks unsafe operations until it does.
        int unresolvedTransactions = Integer.MAX_VALUE;
        boolean isProtected = protectedWorld.test(worldName);
        boolean backupIsVerified = verifiedBackup.test(worldName);

        // Import source evidence is not the destination path and must be supplied by
        // a future dedicated import-source resolver; do not infer it here.
        boolean sourceWithinManagedRoot = operation != WorldLifecycleRules.Operation.IMPORT;
        boolean sourceReadable = operation == WorldLifecycleRules.Operation.IMPORT
                ? false : exists;
        return new WorldLifecycleRules.Snapshot(exists, loaded != null, onlinePlayers,
                claims, activeEvents, unresolvedTransactions, isProtected, backupIsVerified,
                sourceWithinManagedRoot, sourceReadable);
    }

}
