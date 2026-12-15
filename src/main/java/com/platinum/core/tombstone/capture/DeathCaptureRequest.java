package com.platinum.core.tombstone.capture;

import java.util.Objects;
import java.util.UUID;
import java.util.regex.Pattern;

/**
 * Immutable, pure-Java description of one death whose eligible items may be
 * captured into a tombstone. The Paper death listener (full tree) snapshots
 * armour, offhand and storage into an opaque payload and fills this in; no
 * Bukkit/Paper type crosses this boundary and no inventory is mutated here.
 *
 * <p>Standalone PlatinumBridge model; no 5 Sleeves coupling. Identity is by
 * UUID only: display names are never persistent identity.
 */
public record DeathCaptureRequest(
        UUID operationId,
        UUID tombstoneId,
        UUID ownerId,
        Cause cause,
        boolean emergencyConfirmed,
        boolean keepInventory,
        int eligibleStacks,
        String payloadSha256,
        int payloadBytes,
        String worldKey,
        int blockX,
        int blockY,
        int blockZ,
        long createdAtMillis) {

    /** Mirrors the tombstone record bounds (256 stacks, 2 MiB payload). */
    public static final int MAX_ELIGIBLE_STACKS = 256;
    public static final int MAX_PAYLOAD_BYTES = 2 * 1024 * 1024;
    private static final Pattern SHA_256 = Pattern.compile("[a-f0-9]{64}");
    private static final Pattern WORLD_KEY =
            Pattern.compile("[a-z0-9_.-]+:[a-z0-9_/.-]+");

    public enum Cause {
        /** Ordinary player death. */
        ORDINARY_DEATH,
        /** Menu Emergency Respawn: only valid after explicit confirmation. */
        EMERGENCY_RESPAWN
    }

    public DeathCaptureRequest {
        Objects.requireNonNull(operationId, "operationId");
        Objects.requireNonNull(tombstoneId, "tombstoneId");
        Objects.requireNonNull(ownerId, "ownerId");
        Objects.requireNonNull(cause, "cause");
        if (eligibleStacks < 0 || eligibleStacks > MAX_ELIGIBLE_STACKS) {
            throw new IllegalArgumentException("eligibleStacks out of bounds: " + eligibleStacks);
        }
        if (payloadSha256 == null || !SHA_256.matcher(payloadSha256).matches()) {
            throw new IllegalArgumentException("payloadSha256 must be 64 lowercase hex chars");
        }
        if (payloadBytes < 0 || payloadBytes > MAX_PAYLOAD_BYTES) {
            throw new IllegalArgumentException("payloadBytes out of bounds: " + payloadBytes);
        }
        if ((eligibleStacks == 0) != (payloadBytes == 0)) {
            throw new IllegalArgumentException(
                    "empty capture must have an empty payload and vice versa");
        }
        if (worldKey == null || !WORLD_KEY.matcher(worldKey).matches()) {
            throw new IllegalArgumentException("worldKey must be namespaced: " + worldKey);
        }
        if (createdAtMillis < 0L) {
            throw new IllegalArgumentException("createdAtMillis must be >= 0");
        }
        if (cause == Cause.ORDINARY_DEATH && emergencyConfirmed) {
            throw new IllegalArgumentException(
                    "emergencyConfirmed is meaningless for an ordinary death");
        }
    }

    public boolean isEmergency() {
        return cause == Cause.EMERGENCY_RESPAWN;
    }
}
