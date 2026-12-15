package com.platinum.core.profile;

import java.math.BigInteger;
import java.util.Objects;

/**
 * Owns the canonical relationship between cumulative Platinum XP and level.
 *
 * XP is cumulative. The XP threshold for each next level grows linearly:
 * base XP + (current level - 1) * per-level increment.
 */
public final class ProgressionService {

    private final long baseXpPerLevel;
    private final long incrementPerLevel;
    private final int maximumLevel;

    public ProgressionService(long baseXpPerLevel, long incrementPerLevel, int maximumLevel) {
        if (baseXpPerLevel < 1L) throw new IllegalArgumentException("baseXpPerLevel must be positive.");
        if (incrementPerLevel < 0L) throw new IllegalArgumentException("incrementPerLevel cannot be negative.");
        if (maximumLevel < 1) throw new IllegalArgumentException("maximumLevel must be positive.");
        this.baseXpPerLevel = baseXpPerLevel;
        this.incrementPerLevel = incrementPerLevel;
        this.maximumLevel = maximumLevel;
    }

    public ProgressionChange addExperience(PlayerProfile profile, long amount) {
        Objects.requireNonNull(profile, "profile");
        if (amount < 0L) throw new IllegalArgumentException("XP amount cannot be negative.");
        long updated = Math.addExact(profile.experience(), amount);
        return setExperience(profile, updated);
    }

    public ProgressionChange setExperience(PlayerProfile profile, long totalExperience) {
        Objects.requireNonNull(profile, "profile");
        if (totalExperience < 0L) throw new IllegalArgumentException("XP cannot be negative.");
        int previousLevel = profile.level();
        long previousExperience = profile.experience();
        int updatedLevel = levelForExperience(totalExperience);
        profile.setExperience(totalExperience);
        profile.setLevel(updatedLevel);
        return new ProgressionChange(previousExperience, totalExperience, previousLevel, updatedLevel);
    }

    public ProgressionChange setLevel(PlayerProfile profile, int level) {
        Objects.requireNonNull(profile, "profile");
        if (level < 1 || level > maximumLevel) {
            throw new IllegalArgumentException("Level must be between 1 and " + maximumLevel + ".");
        }
        return setExperience(profile, experienceRequiredForLevel(level));
    }

    public int levelForExperience(long totalExperience) {
        if (totalExperience < 0L) throw new IllegalArgumentException("XP cannot be negative.");
        int low = 1;
        int high = maximumLevel;
        BigInteger xp = BigInteger.valueOf(totalExperience);
        while (low < high) {
            int middle = low + (high - low + 1) / 2;
            if (BigInteger.valueOf(experienceRequiredForLevel(middle)).compareTo(xp) <= 0) {
                low = middle;
            } else {
                high = middle - 1;
            }
        }
        return low;
    }

    public long experienceRequiredForLevel(int level) {
        if (level < 1 || level > maximumLevel) {
            throw new IllegalArgumentException("Level must be between 1 and " + maximumLevel + ".");
        }
        BigInteger completedLevels = BigInteger.valueOf(level - 1L);
        BigInteger base = completedLevels.multiply(BigInteger.valueOf(baseXpPerLevel));
        BigInteger growth = completedLevels.multiply(completedLevels.subtract(BigInteger.ONE))
                .divide(BigInteger.TWO).multiply(BigInteger.valueOf(incrementPerLevel));
        BigInteger total = base.add(growth);
        return total.min(BigInteger.valueOf(Long.MAX_VALUE)).longValue();
    }


    public ProgressSnapshot snapshot(PlayerProfile profile) {
        Objects.requireNonNull(profile, "profile");
        long totalExperience = profile.experience();
        int currentLevel = levelForExperience(totalExperience);
        long currentThreshold = experienceRequiredForLevel(currentLevel);
        if (currentLevel >= maximumLevel) {
            return new ProgressSnapshot(currentLevel, totalExperience, currentThreshold,
                    Long.MAX_VALUE, Math.max(0L, totalExperience - currentThreshold),
                    0L, 100.0D, true);
        }
        long nextThreshold = experienceRequiredForLevel(currentLevel + 1);
        long required = Math.max(1L, nextThreshold - currentThreshold);
        long earned = Math.max(0L, Math.min(required, totalExperience - currentThreshold));
        double percent = Math.max(0.0D, Math.min(100.0D, earned * 100.0D / required));
        return new ProgressSnapshot(currentLevel, totalExperience, currentThreshold,
                nextThreshold, earned, Math.max(0L, nextThreshold - totalExperience),
                percent, false);
    }

    public record ProgressSnapshot(int level, long totalExperience, long currentLevelThreshold,
                                   long nextLevelThreshold, long experienceIntoLevel,
                                   long experienceRemaining, double percentComplete,
                                   boolean maximumLevelReached) { }

    public int maximumLevel() {
        return maximumLevel;
    }

    public record ProgressionChange(long previousExperience, long experience,
                                    int previousLevel, int level) {
        public boolean levelChanged() {
            return previousLevel != level;
        }
    }
}
