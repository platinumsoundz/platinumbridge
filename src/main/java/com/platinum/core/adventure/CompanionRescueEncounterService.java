package com.platinum.core.adventure;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

/**
 * Short-lived, owner-bound rescue claim windows. Only trusted gameplay handlers
 * may open a window; players can only complete a token already issued to them.
 * The in-memory claim window is intentionally not restored after a restart.
 */
public final class CompanionRescueEncounterService {
    public static final int MAX_ACTIVE_ENCOUNTERS = 256;
    public static final long MAX_LIFETIME_MILLIS = 30L * 60L * 1_000L;

    public record Encounter(UUID token, UUID ownerId, String encounterId,
                            String catalogueId, long expiresAtMillis) {
        public Encounter {
            Objects.requireNonNull(token, "token");
            Objects.requireNonNull(ownerId, "ownerId");
            if (encounterId == null || !encounterId.matches("[A-Za-z0-9._:-]{1,48}")) {
                throw new IllegalArgumentException("Invalid rescue encounter ID.");
            }
            if (catalogueId == null || !catalogueId.matches("[a-z]{1,24}")) {
                throw new IllegalArgumentException("Invalid companion catalogue ID.");
            }
            if (expiresAtMillis < 1L) throw new IllegalArgumentException("Rescue expiry must be positive.");
        }

        public boolean expired(long nowEpochMillis) {
            return nowEpochMillis >= expiresAtMillis;
        }
    }

    private final Map<UUID, Encounter> active = new LinkedHashMap<>();

    public synchronized Optional<Encounter> begin(UUID ownerId, String encounterId,
                                                   String catalogueId, long nowEpochMillis,
                                                   long lifetimeMillis) {
        Objects.requireNonNull(ownerId, "ownerId");
        if (encounterId == null || !encounterId.matches("[A-Za-z0-9._:-]{1,48}")
                || catalogueId == null || nowEpochMillis < 1L
                || lifetimeMillis < 1L || lifetimeMillis > MAX_LIFETIME_MILLIS) {
            return Optional.empty();
        }
        CompanionCatalogueEntry entry = CompanionCatalogue.find(catalogueId).orElse(null);
        if (entry == null || !entry.acquisitionSources().contains(CompanionAcquisitionSource.RESCUE)) {
            return Optional.empty();
        }
        pruneExpired(nowEpochMillis);
        boolean duplicate = active.values().stream().anyMatch(existing ->
                existing.ownerId().equals(ownerId)
                        && existing.encounterId().equals(encounterId)
                        && existing.catalogueId().equals(catalogueId));
        if (duplicate || active.size() >= MAX_ACTIVE_ENCOUNTERS) return Optional.empty();
        long expiry;
        try {
            expiry = Math.addExact(nowEpochMillis, lifetimeMillis);
        } catch (ArithmeticException overflow) {
            return Optional.empty();
        }
        Encounter encounter;
        try {
            encounter = new Encounter(UUID.randomUUID(), ownerId, encounterId, catalogueId, expiry);
        } catch (RuntimeException invalid) {
            return Optional.empty();
        }
        active.put(encounter.token(), encounter);
        return Optional.of(encounter);
    }

    public synchronized Optional<Encounter> find(UUID ownerId, UUID token, long nowEpochMillis) {
        if (ownerId == null || token == null || nowEpochMillis < 1L) return Optional.empty();
        Encounter encounter = active.get(token);
        if (encounter == null) return Optional.empty();
        if (encounter.expired(nowEpochMillis)) {
            active.remove(token);
            return Optional.empty();
        }
        return encounter.ownerId().equals(ownerId) ? Optional.of(encounter) : Optional.empty();
    }

    public synchronized Optional<Encounter> find(UUID ownerId, String encounterId,
                                                       String catalogueId, long nowEpochMillis) {
        if (ownerId == null || encounterId == null || catalogueId == null || nowEpochMillis < 1L) {
            return Optional.empty();
        }
        pruneExpired(nowEpochMillis);
        return active.values().stream().filter(encounter -> encounter.ownerId().equals(ownerId)
                && encounter.encounterId().equals(encounterId)
                && encounter.catalogueId().equals(catalogueId)).findFirst();
    }

    public synchronized boolean complete(UUID ownerId, UUID token, long nowEpochMillis) {
        Encounter encounter = find(ownerId, token, nowEpochMillis).orElse(null);
        return encounter != null && active.remove(token, encounter);
    }

    public synchronized int activeCount() { return active.size(); }

    public synchronized void clear() { active.clear(); }

    private void pruneExpired(long nowEpochMillis) {
        active.values().removeIf(encounter -> encounter.expired(nowEpochMillis));
    }
}
