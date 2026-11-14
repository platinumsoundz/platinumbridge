package com.platinum.core.world;

import java.util.ArrayList;
import java.util.List;

/**
 * Read-only preflight rules for future world lifecycle operations.
 * This class never creates, unloads, resets, imports, exports or deletes a world.
 */
public final class WorldLifecycleRules {
    public enum Operation { CREATE, IMPORT, EXPORT, RESET, DELETE }

    public record Snapshot(boolean targetExists, boolean targetLoaded, int onlinePlayers,
                           int activeClaims, int activeEvents, int unresolvedTransactions,
                           boolean protectedWorld, boolean backupVerified,
                           boolean sourceWithinManagedRoot, boolean sourceReadable) { }

    public record Preview(Operation operation, String worldName, boolean destructive,
                          boolean requiresOwnerConfirmation, List<String> blockers) {
        public Preview { blockers = List.copyOf(blockers); }
        public boolean permitted() { return blockers.isEmpty(); }
    }

    private WorldLifecycleRules() { }

    public static Preview preview(Operation operation, String worldName, Snapshot snapshot) {
        List<String> blockers = new ArrayList<>();
        String normalizedName = null;
        if (worldName == null) {
            blockers.add("World name is invalid.");
        } else {
            String candidate = worldName.trim();
            if (!candidate.matches("[A-Za-z0-9][A-Za-z0-9._-]{0,63}")) {
                blockers.add("World name must be a safe 1–64 character path segment.");
            } else {
                normalizedName = candidate;
            }
        }
        if (operation == null) blockers.add("Operation is missing.");
        if (snapshot == null) blockers.add("World state snapshot is unavailable.");

        if (snapshot != null && (snapshot.onlinePlayers() < 0 || snapshot.activeClaims() < 0
                || snapshot.activeEvents() < 0 || snapshot.unresolvedTransactions() < 0)) {
            blockers.add("World state snapshot contains invalid counts.");
        }
        if (snapshot != null && snapshot.targetLoaded() && !snapshot.targetExists()) {
            blockers.add("World state snapshot is inconsistent: a missing world cannot be loaded.");
        }
        if (operation != null && snapshot != null) {
            switch (operation) {
                case CREATE -> {
                    if (snapshot.targetExists()) blockers.add("Target world already exists.");
                }
                case IMPORT -> {
                    if (snapshot.targetExists()) blockers.add("Import target already exists.");
                    requireManagedReadableSource(snapshot, blockers);
                }
                case EXPORT -> {
                    if (!snapshot.targetExists()) blockers.add("Export source world does not exist.");
                    requireManagedReadableSource(snapshot, blockers);
                    if (snapshot.targetLoaded()) blockers.add("World must be safely unloaded before export.");
                    if (snapshot.onlinePlayers() > 0) blockers.add("Players are still present in the world.");
                    if (snapshot.activeClaims() > 0) blockers.add("World still contains active property claims.");
                    if (snapshot.activeEvents() > 0) blockers.add("World still has active events or encounters.");
                    if (snapshot.unresolvedTransactions() > 0) blockers.add("World has unresolved transactions.");
                }
                case RESET, DELETE -> {
                    if (!snapshot.targetExists()) blockers.add("Target world does not exist.");
                    requireManagedReadableSource(snapshot, blockers);
                    if (snapshot.targetLoaded()) blockers.add("World must be safely unloaded before a destructive operation.");
                    if (snapshot.onlinePlayers() > 0) blockers.add("Players are still present in the world.");
                    if (snapshot.activeClaims() > 0) blockers.add("World still contains active property claims.");
                    if (snapshot.activeEvents() > 0) blockers.add("World still has active events or encounters.");
                    if (snapshot.unresolvedTransactions() > 0) blockers.add("World has unresolved transactions.");
                    if (snapshot.protectedWorld()) blockers.add("World is protected from destructive lifecycle operations.");
                    if (!snapshot.backupVerified()) blockers.add("A verified recoverable backup is required.");
                }
            }
        }
        boolean destructive = operation == Operation.RESET || operation == Operation.DELETE;
        return new Preview(operation, normalizedName, destructive, destructive, blockers);
    }

    private static void requireManagedReadableSource(Snapshot snapshot, List<String> blockers) {
        if (!snapshot.sourceWithinManagedRoot()) {
            blockers.add("World source is outside the approved managed root.");
        }
        if (!snapshot.sourceReadable()) {
            blockers.add("World source is not readable.");
        }
    }
}
