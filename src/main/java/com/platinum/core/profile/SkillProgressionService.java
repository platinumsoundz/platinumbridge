package com.platinum.core.profile;

import java.math.BigInteger;
import java.util.LinkedHashSet;
import java.util.Locale;
import java.util.Set;
import java.util.UUID;

/**
 * Native per-skill progression stored in Platinum player profiles.
 * Each skill has independent cumulative XP and a deterministic level curve.
 */
public final class SkillProgressionService {

    public static final Set<String> DEFAULT_SKILLS = Set.of(
            "archery", "fighting", "defense", "farming", "foraging",
            "mining", "fishing", "excavation", "agility", "alchemy", "enchanting");

    private final long baseXp;
    private final long incrementXp;
    private final int maximumLevel;
    private final Set<String> skills;

    public SkillProgressionService(long baseXp, long incrementXp, int maximumLevel, Set<String> skills) {
        if (baseXp < 1 || incrementXp < 0 || maximumLevel < 1) {
            throw new IllegalArgumentException("Invalid skill progression configuration.");
        }
        this.baseXp = baseXp;
        this.incrementXp = incrementXp;
        this.maximumLevel = maximumLevel;
        this.skills = new LinkedHashSet<>();
        for (String skill : skills) this.skills.add(normalize(skill));
    }

    public Set<String> skills() {
        return java.util.Collections.unmodifiableSet(new LinkedHashSet<>(skills));
    }

    public boolean contains(String skillId) {
        return skills.contains(normalize(skillId));
    }

    public SkillSnapshot snapshot(PlayerProfile profile, String skillId) {
        String id = requireSkill(skillId);
        long xp = profile.longStatistic("skills." + id + ".experience");
        int level = levelForExperience(xp);
        long current = xpRequiredForLevel(level);
        long next = level >= maximumLevel ? Long.MAX_VALUE : xpRequiredForLevel(level + 1);
        long into = Math.max(0L, xp - current);
        long remaining = level >= maximumLevel ? 0L : Math.max(0L, next - xp);
        double percent = level >= maximumLevel ? 100.0D
                : Math.max(0.0D, Math.min(100.0D, into * 100.0D / Math.max(1L, next - current)));
        return new SkillSnapshot(id, level, xp, into, remaining, percent, level >= maximumLevel);
    }

    public SkillChange addExperience(PlayerProfile profile, String skillId, long amount) {
        if (amount < 0L) throw new IllegalArgumentException("Skill XP cannot be negative.");
        SkillSnapshot before = snapshot(profile, skillId);
        long updated = Math.addExact(before.totalExperience(), amount);
        profile.setLongStatistic("skills." + before.id() + ".experience", updated);
        SkillSnapshot after = snapshot(profile, before.id());
        profile.setLongStatistic("skills." + before.id() + ".level", after.level());
        return new SkillChange(before, after, amount);
    }

    public int levelForExperience(long xp) {
        if (xp < 0) throw new IllegalArgumentException("XP cannot be negative.");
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
        if (level < 1 || level > maximumLevel) throw new IllegalArgumentException("Invalid skill level.");
        BigInteger completed = BigInteger.valueOf(level - 1L);
        BigInteger base = completed.multiply(BigInteger.valueOf(baseXp));
        BigInteger growth = completed.multiply(completed.subtract(BigInteger.ONE))
                .divide(BigInteger.TWO).multiply(BigInteger.valueOf(incrementXp));
        return base.add(growth).min(BigInteger.valueOf(Long.MAX_VALUE)).longValue();
    }

    private String requireSkill(String id) {
        String normalized = normalize(id);
        if (!skills.contains(normalized)) throw new IllegalArgumentException("Unknown skill: " + id);
        return normalized;
    }

    private static String normalize(String id) {
        if (id == null) throw new IllegalArgumentException("Skill ID is required.");
        String normalized = id.trim().toLowerCase(Locale.ROOT);
        if (!normalized.matches("[a-z0-9][a-z0-9_-]{0,31}")) {
            throw new IllegalArgumentException("Invalid skill ID: " + id);
        }
        return normalized;
    }

    public record SkillSnapshot(String id, int level, long totalExperience, long experienceIntoLevel,
                                long experienceRemaining, double percentComplete, boolean maximumLevelReached) { }
    public record SkillChange(SkillSnapshot before, SkillSnapshot after, long awardedExperience) {
        public boolean levelChanged() { return before.level() != after.level(); }
    }
}
