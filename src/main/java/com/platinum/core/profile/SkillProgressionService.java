package com.platinum.core.profile;

import java.math.BigInteger;
import java.util.Collection;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

/**
 * Native per-skill progression stored in Platinum player profiles.
 * Each skill has independent cumulative XP and a validated per-skill curve.
 */
public final class SkillProgressionService {

    public static final Set<String> DEFAULT_SKILLS = Set.of(
            "archery", "fighting", "defense", "farming", "foraging",
            "mining", "fishing", "excavation", "agility", "alchemy", "enchanting");

    private final long baseXp;
    private final long incrementXp;
    private final int maximumLevel;
    private final Map<String, SkillDefinition> definitions;

    /** Compatibility constructor: all supplied IDs receive the same curve. */
    public SkillProgressionService(long baseXp, long incrementXp, int maximumLevel, Set<String> skills) {
        this(definitionsFromIds(baseXp, incrementXp, maximumLevel, skills),
                baseXp, incrementXp, maximumLevel);
    }

    public SkillProgressionService(Collection<SkillDefinition> definitions,
                                   long fallbackBaseXp, long fallbackIncrementXp, int fallbackMaximumLevel) {
        if (fallbackBaseXp < 1 || fallbackIncrementXp < 0 || fallbackMaximumLevel < 1) {
            throw new IllegalArgumentException("Invalid fallback skill progression configuration.");
        }
        this.baseXp = fallbackBaseXp;
        this.incrementXp = fallbackIncrementXp;
        this.maximumLevel = fallbackMaximumLevel;
        Objects.requireNonNull(definitions, "definitions");
        Map<String, SkillDefinition> copied = new LinkedHashMap<>();
        for (SkillDefinition definition : definitions) {
            Objects.requireNonNull(definition, "skill definition");
            if (copied.putIfAbsent(definition.id(), definition) != null) {
                throw new IllegalArgumentException("Duplicate skill definition: " + definition.id());
            }
        }
        if (copied.isEmpty()) throw new IllegalArgumentException("At least one skill is required.");
        this.definitions = Collections.unmodifiableMap(copied);
    }

    private static Collection<SkillDefinition> definitionsFromIds(
            long baseXp, long incrementXp, int maximumLevel, Set<String> skills) {
        if (baseXp < 1 || incrementXp < 0 || maximumLevel < 1) {
            throw new IllegalArgumentException("Invalid skill progression configuration.");
        }
        Objects.requireNonNull(skills, "skills");
        LinkedHashMap<String, SkillDefinition> definitions = new LinkedHashMap<>();
        for (String raw : skills) {
            SkillDefinition definition = SkillDefinition.defaults(raw, baseXp, incrementXp, maximumLevel);
            if (definitions.putIfAbsent(definition.id(), definition) != null) {
                throw new IllegalArgumentException("Duplicate skill ID: " + definition.id());
            }
        }
        return definitions.values();
    }

    public Set<String> skills() {
        return Collections.unmodifiableSet(new LinkedHashSet<>(definitions.keySet()));
    }

    public Map<String, SkillDefinition> definitions() {
        return definitions;
    }

    public SkillDefinition definition(String skillId) {
        return requireSkill(skillId);
    }

    public boolean contains(String skillId) {
        try {
            return definitions.containsKey(SkillDefinition.normalizeId(skillId));
        } catch (RuntimeException invalid) {
            return false;
        }
    }

    public SkillSnapshot snapshot(PlayerProfile profile, String skillId) {
        Objects.requireNonNull(profile, "profile");
        SkillDefinition definition = requireSkill(skillId);
        long xp = profile.longStatistic("skills." + definition.id() + ".experience");
        int level = levelForExperience(definition, xp);
        long current = xpRequiredForLevel(definition, level);
        long next = level >= definition.maximumLevel()
                ? Long.MAX_VALUE : xpRequiredForLevel(definition, level + 1);
        long into = Math.max(0L, xp - current);
        long remaining = level >= definition.maximumLevel() ? 0L : Math.max(0L, next - xp);
        double percent = level >= definition.maximumLevel() ? 100.0D
                : Math.max(0.0D, Math.min(100.0D, into * 100.0D / Math.max(1L, next - current)));
        return new SkillSnapshot(definition.id(), level, xp, into, remaining, percent,
                level >= definition.maximumLevel());
    }

    public SkillChange addExperience(PlayerProfile profile, String skillId, long amount) {
        Objects.requireNonNull(profile, "profile");
        if (amount < 0L) throw new IllegalArgumentException("Skill XP cannot be negative.");
        SkillSnapshot before = snapshot(profile, skillId);
        long updated = Math.addExact(before.totalExperience(), amount);
        profile.setLongStatistic("skills." + before.id() + ".experience", updated);
        SkillSnapshot after = snapshot(profile, before.id());
        profile.setLongStatistic("skills." + before.id() + ".level", after.level());
        return new SkillChange(before, after, amount);
    }

    /** Legacy shared-curve helper retained for callers that do not specify a skill. */
    public int levelForExperience(long xp) {
        return levelForExperience(xp, baseXp, incrementXp, maximumLevel);
    }

    public int levelForExperience(String skillId, long xp) {
        SkillDefinition definition = requireSkill(skillId);
        return levelForExperience(definition, xp);
    }

    public static int levelForExperience(SkillDefinition definition, long xp) {
        Objects.requireNonNull(definition, "definition");
        return levelForExperience(xp, definition.baseXpPerLevel(),
                definition.incrementPerLevel(), definition.maximumLevel());
    }

    private static int levelForExperience(long xp, long base, long increment, int maximum) {
        if (xp < 0) throw new IllegalArgumentException("Skill XP cannot be negative.");
        int low = 1, high = maximum;
        BigInteger value = BigInteger.valueOf(xp);
        while (low < high) {
            int middle = low + (high - low + 1) / 2;
            if (BigInteger.valueOf(xpRequiredForLevel(middle, base, increment, maximum)).compareTo(value) <= 0) low = middle;
            else high = middle - 1;
        }
        return low;
    }

    /** Legacy shared-curve helper retained for callers that do not specify a skill. */
    public long xpRequiredForLevel(int level) {
        return xpRequiredForLevel(level, baseXp, incrementXp, maximumLevel);
    }

    public long xpRequiredForLevel(String skillId, int level) {
        SkillDefinition definition = requireSkill(skillId);
        return xpRequiredForLevel(definition, level);
    }

    private static long xpRequiredForLevel(SkillDefinition definition, int level) {
        return xpRequiredForLevel(level, definition.baseXpPerLevel(),
                definition.incrementPerLevel(), definition.maximumLevel());
    }

    private static long xpRequiredForLevel(int level, long baseXp, long incrementXp, int maximumLevel) {
        if (level < 1 || level > maximumLevel) throw new IllegalArgumentException("Invalid skill level.");
        BigInteger completed = BigInteger.valueOf(level - 1L);
        BigInteger base = completed.multiply(BigInteger.valueOf(baseXp));
        BigInteger growth = completed.multiply(completed.subtract(BigInteger.ONE))
                .divide(BigInteger.TWO).multiply(BigInteger.valueOf(incrementXp));
        return base.add(growth).min(BigInteger.valueOf(Long.MAX_VALUE)).longValue();
    }

    private SkillDefinition requireSkill(String id) {
        String normalized = SkillDefinition.normalizeId(id);
        SkillDefinition definition = definitions.get(normalized);
        if (definition == null) throw new IllegalArgumentException("Unknown skill: " + id);
        return definition;
    }

    public record SkillSnapshot(String id, int level, long totalExperience, long experienceIntoLevel,
                                long experienceRemaining, double percentComplete, boolean maximumLevelReached) { }
    public record SkillChange(SkillSnapshot before, SkillSnapshot after, long awardedExperience) {
        public boolean levelChanged() { return before.level() != after.level(); }
    }
}
