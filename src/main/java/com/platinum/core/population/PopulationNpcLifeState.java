package com.platinum.core.population;

import java.util.Objects;
import java.util.UUID;

/** Durable defeat/respawn state, separate from the NPC's permanent identity. */
public record PopulationNpcLifeState(
        UUID npcId,
        Status status,
        long changedAtEpochMillis,
        long respawnAtEpochMillis,
        String deathWorldKey,
        int deathX,
        int deathY,
        int deathZ,
        String deathCause
) {
    public enum Status { ACTIVE, RESPAWN_PENDING, RECOVERY_REVIEW }

    public PopulationNpcLifeState {
        Objects.requireNonNull(npcId, "npcId");
        Objects.requireNonNull(status, "status");
        if (changedAtEpochMillis <= 0L) throw new IllegalArgumentException("Invalid life-state timestamp.");
        if (status == Status.ACTIVE && respawnAtEpochMillis != 0L) {
            throw new IllegalArgumentException("Active NPCs cannot have a pending respawn time.");
        }
        if (status == Status.RESPAWN_PENDING && respawnAtEpochMillis < changedAtEpochMillis) {
            throw new IllegalArgumentException("Pending NPC respawn time cannot precede its defeat time.");
        }
        if (status == Status.RECOVERY_REVIEW && respawnAtEpochMillis <= 0L) {
            throw new IllegalArgumentException("Recovery review must retain the original respawn deadline.");
        }
        if (deathWorldKey == null || !deathWorldKey.matches("[a-z0-9._-]+:[a-z0-9/._-]+")) {
            throw new IllegalArgumentException("Invalid death world key.");
        }
        if (deathCause == null || deathCause.isBlank() || deathCause.length() > 128
                || deathCause.chars().anyMatch(Character::isISOControl)) {
            throw new IllegalArgumentException("Invalid NPC death cause.");
        }
    }

    /** Durable intent marker written before an initial NPC entity is created. */
    public static PopulationNpcLifeState spawnReview(UUID npcId, long nowEpochMillis,
                                                      String homeWorldKey, int x, int y, int z) {
        return new PopulationNpcLifeState(npcId, Status.RECOVERY_REVIEW, nowEpochMillis,
                nowEpochMillis, homeWorldKey, x, y, z, "Initial spawn attempt");
    }

    public static PopulationNpcLifeState defeated(UUID npcId, long nowEpochMillis,
                                                   long delayMillis, String worldKey,
                                                   int x, int y, int z, String cause) {
        if (delayMillis < 0L) throw new IllegalArgumentException("Respawn delay cannot be negative.");
        long respawnAt = Math.addExact(nowEpochMillis, delayMillis);
        return new PopulationNpcLifeState(npcId, Status.RESPAWN_PENDING, nowEpochMillis,
                respawnAt, worldKey, x, y, z, cause);
    }

    public PopulationNpcLifeState markActive(long nowEpochMillis) {
        if (status == Status.ACTIVE) return this;
        if (nowEpochMillis < changedAtEpochMillis) {
            throw new IllegalArgumentException("Life-state clock cannot move backwards.");
        }
        return new PopulationNpcLifeState(npcId, Status.ACTIVE, nowEpochMillis,
                0L, deathWorldKey, deathX, deathY, deathZ, deathCause);
    }

    public PopulationNpcLifeState requireReview(long nowEpochMillis) {
        if (status == Status.ACTIVE) throw new IllegalStateException("Active NPC cannot require respawn review.");
        if (nowEpochMillis < changedAtEpochMillis) {
            throw new IllegalArgumentException("Life-state clock cannot move backwards.");
        }
        return new PopulationNpcLifeState(npcId, Status.RECOVERY_REVIEW, nowEpochMillis,
                respawnAtEpochMillis, deathWorldKey, deathX, deathY, deathZ, deathCause);
    }

    public boolean respawnDue(long nowEpochMillis) {
        return status == Status.RESPAWN_PENDING && nowEpochMillis >= respawnAtEpochMillis;
    }
}
