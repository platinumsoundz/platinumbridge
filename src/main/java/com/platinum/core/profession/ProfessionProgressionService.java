package com.platinum.core.profession;

import com.platinum.core.profile.PlayerProfile;

import java.math.BigInteger;
import java.util.LinkedHashSet;
import java.util.Locale;
import java.util.Set;

/** Deterministic, profile-backed progression for the native profession catalogue. */
public final class ProfessionProgressionService {
    public static final Set<String> DEFAULT_PROFESSIONS = Set.of(
            "blacksmith", "engineer", "chef", "alchemist", "hunter",
            "farmer", "miner", "fisher", "merchant", "explorer", "forager");

    private final long baseXp;
    private final long incrementXp;
    private final int maximumLevel;
    private final Set<String> professions;

    public ProfessionProgressionService(long baseXp, long incrementXp, int maximumLevel, Set<String> professions) {
        if (baseXp < 1 || incrementXp < 0 || maximumLevel < 1) {
            throw new IllegalArgumentException("Invalid profession progression configuration.");
        }
        this.baseXp = baseXp;
        this.incrementXp = incrementXp;
        this.maximumLevel = maximumLevel;
        this.professions = new LinkedHashSet<>();
        for (String id : professions) this.professions.add(normalize(id));
        if (this.professions.isEmpty()) throw new IllegalArgumentException("At least one profession is required.");
    }

    public Set<String> professions() {
        return java.util.Collections.unmodifiableSet(new LinkedHashSet<>(professions));
    }

    public Snapshot snapshot(PlayerProfile profile, String professionId) {
        String id = require(professionId);
        long xp = profile.longStatistic("professions." + id + ".experience");
        int level = levelForExperience(xp);
        long current = xpRequiredForLevel(level);
        long next = level >= maximumLevel ? Long.MAX_VALUE : xpRequiredForLevel(level + 1);
        long into = Math.max(0L, xp - current);
        long remaining = level >= maximumLevel ? 0L : Math.max(0L, next - xp);
        double percent = level >= maximumLevel ? 100.0D
                : Math.max(0.0D, Math.min(100.0D, into * 100.0D / Math.max(1L, next - current)));
        return new Snapshot(id, level, xp, into, remaining, percent, level >= maximumLevel);
    }

    public Change award(PlayerProfile profile, String professionId, long amount) {
        if (amount < 0L) throw new IllegalArgumentException("Profession XP cannot be negative.");
        Snapshot before = snapshot(profile, professionId);
        long updated = Math.addExact(before.totalExperience(), amount);
        profile.setLongStatistic("professions." + before.id() + ".experience", updated);
        Snapshot after = snapshot(profile, before.id());
        profile.setLongStatistic("professions." + before.id() + ".level", after.level());
        return new Change(before, after, amount);
    }

    public int levelForExperience(long xp) {
        if (xp < 0L) throw new IllegalArgumentException("XP cannot be negative.");
        int low = 1, high = maximumLevel;
        BigInteger value = BigInteger.valueOf(xp);
        while (low < high) {
            int middle = low + (high - low + 1) / 2;
            if (BigInteger.valueOf(xpRequiredForLevel(middle)).compareTo(value) <= 0) low = middle;
            else high = middle - 1;
        }
        return low;
    }

    public long xpRequiredForLevel(int level) {
        if (level < 1 || level > maximumLevel) throw new IllegalArgumentException("Invalid profession level.");
        BigInteger completed = BigInteger.valueOf(level - 1L);
        BigInteger base = completed.multiply(BigInteger.valueOf(baseXp));
        BigInteger growth = completed.multiply(completed.subtract(BigInteger.ONE))
                .divide(BigInteger.TWO).multiply(BigInteger.valueOf(incrementXp));
        return base.add(growth).min(BigInteger.valueOf(Long.MAX_VALUE)).longValue();
    }

    private String require(String id) {
        String normalized = normalize(id);
        if (!professions.contains(normalized)) throw new IllegalArgumentException("Unknown profession: " + id);
        return normalized;
    }

    private static String normalize(String id) {
        if (id == null) throw new IllegalArgumentException("Profession ID is required.");
        String normalized = id.trim().toLowerCase(Locale.ROOT);
        if (!normalized.matches("[a-z0-9][a-z0-9_-]{0,31}")) {
            throw new IllegalArgumentException("Invalid profession ID: " + id);
        }
        return normalized;
    }

    public record Snapshot(String id, int level, long totalExperience, long experienceIntoLevel,
                           long experienceRemaining, double percentComplete, boolean maximumLevelReached) { }
    public record Change(Snapshot before, Snapshot after, long awardedExperience) {
        public boolean levelChanged() { return before.level() != after.level(); }
    }
}
