package com.platinum.core.profile;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Objects;
import java.util.Locale;
import java.util.Set;
import java.util.UUID;

/**
 * Platinum-owned player progression data.
 *
 * Balances, permissions and third-party skill levels deliberately do not live
 * here until their authoritative owner has been selected.
 */
public final class PlayerProfile {

    public static final int CURRENT_SCHEMA_VERSION = 1;

    private final UUID playerId;
    private long experience;
    private int level;
    private final Set<String> unlockedAbilities;
    private final Map<String, Double> statistics;

    public PlayerProfile(UUID playerId) {
        this(playerId, 0L, 1, new LinkedHashSet<>(), new LinkedHashMap<>());
    }

    public PlayerProfile(UUID playerId, long experience, int level,
                         Set<String> unlockedAbilities, Map<String, Double> statistics) {
        this.playerId = Objects.requireNonNull(playerId, "playerId");
        this.experience = Math.max(0L, experience);
        this.level = Math.max(1, level);
        this.unlockedAbilities = new LinkedHashSet<>(unlockedAbilities);
        this.statistics = new LinkedHashMap<>(statistics);
    }

    public UUID playerId() {
        return playerId;
    }

    public long experience() {
        return experience;
    }

    public void setExperience(long experience) {
        this.experience = Math.max(0L, experience);
    }

    public int level() {
        return level;
    }

    public void setLevel(int level) {
        this.level = Math.max(1, level);
    }

    public boolean hasAbility(String abilityId) {
        return unlockedAbilities.contains(normalizeId(abilityId));
    }

    public void unlockAbility(String abilityId) {
        unlockedAbilities.add(normalizeId(abilityId));
    }

    public void lockAbility(String abilityId) {
        unlockedAbilities.remove(normalizeId(abilityId));
    }

    public Set<String> unlockedAbilities() {
        return Collections.unmodifiableSet(unlockedAbilities);
    }

    public double statistic(String key) {
        return statistics.getOrDefault(normalizeId(key), 0.0D);
    }

    public void setStatistic(String key, double value) {
        if (!Double.isFinite(value)) {
            throw new IllegalArgumentException("Statistic values must be finite.");
        }
        statistics.put(normalizeId(key), value);
    }

    public void addStatistic(String key, double amount) {
        if (!Double.isFinite(amount)) {
            throw new IllegalArgumentException("Statistic increments must be finite.");
        }
        setStatistic(key, statistic(key) + amount);
    }

    public Map<String, Double> statistics() {
        return Collections.unmodifiableMap(statistics);
    }

    private static String normalizeId(String value) {
        String normalized = Objects.requireNonNull(value, "id").trim().toLowerCase(Locale.ROOT);
        if (!normalized.matches("[a-z0-9][a-z0-9._-]*")) {
            throw new IllegalArgumentException("Invalid profile key: " + value);
        }
        return normalized;
    }
}
