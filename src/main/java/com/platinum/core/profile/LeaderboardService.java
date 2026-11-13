package com.platinum.core.profile;

import com.platinum.core.profession.ProfessionProgressionService;

import java.util.Collection;
import java.util.Comparator;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;

/**
 * Shared live-session leaderboards. Only currently loaded profiles are ranked;
 * a player's opt-out preference is stored in their durable Platinum profile.
 */
public final class LeaderboardService {
    public enum Metric {
        OVERALL_XP("Overall Platinum XP"),
        ACHIEVEMENTS("Achievement Points"),
        SKILLS("Combined Skill Levels"),
        PROFESSIONS("Combined Profession Levels");

        private final String displayName;
        Metric(String displayName) { this.displayName = displayName; }
        public String displayName() { return displayName; }
    }

    public record Entry(UUID playerId, long value) { }

    private static final List<String> DEFAULT_SKILLS =
            SkillProgressionService.DEFAULT_SKILLS.stream().sorted().toList();
    private static final List<String> DEFAULT_PROFESSIONS =
            ProfessionProgressionService.DEFAULT_PROFESSIONS.stream().sorted().toList();

    private LeaderboardService() { }

    public static boolean hidden(PlayerProfile profile) {
        return profile.longStatistic("leaderboards.hidden") == 1L;
    }

    public static void setHidden(PlayerProfile profile, boolean hidden) {
        profile.setLongStatistic("leaderboards.hidden", hidden ? 1L : 0L);
    }

    /**
     * Backwards-compatible default-catalogue ranking. The in-game menu should
     * use the overload with the currently active configured catalogues.
     */
    public static List<Entry> top(Collection<PlayerProfile> profiles, Metric metric, int limit) {
        return top(profiles, metric, limit, DEFAULT_SKILLS, DEFAULT_PROFESSIONS);
    }

    /** Ranks against the exact skill and profession catalogues active on this server. */
    public static List<Entry> top(Collection<PlayerProfile> profiles, Metric metric, int limit,
                                  Collection<String> skillIds, Collection<String> professionIds) {
        if (profiles == null || metric == null || limit < 1) return List.of();
        List<String> skills = immutableIds(skillIds, "skillIds");
        List<String> professions = immutableIds(professionIds, "professionIds");
        return profiles.stream()
                .filter(profile -> profile != null && !hidden(profile))
                .map(profile -> new Entry(profile.playerId(), value(profile, metric, skills, professions)))
                .sorted(Comparator.comparingLong(Entry::value).reversed()
                        .thenComparing(entry -> entry.playerId().toString()))
                .limit(Math.min(100, limit))
                .toList();
    }

    private static List<String> immutableIds(Collection<String> ids, String name) {
        Objects.requireNonNull(ids, name);
        LinkedHashSet<String> unique = new LinkedHashSet<>();
        for (String id : ids) {
            if (id == null || !id.matches("[a-z0-9][a-z0-9_-]{0,31}")) {
                throw new IllegalArgumentException("Invalid " + name + " entry: " + id);
            }
            unique.add(id);
        }
        return List.copyOf(unique);
    }

    private static long value(PlayerProfile profile, Metric metric,
                              List<String> skills, List<String> professions) {
        return switch (metric) {
            case OVERALL_XP -> profile.experience();
            case ACHIEVEMENTS -> profile.longStatistic("achievements.points");
            case SKILLS -> total(profile, "skills.", skills);
            case PROFESSIONS -> total(profile, "professions.", professions);
        };
    }

    private static long total(PlayerProfile profile, String prefix, List<String> ids) {
        long total = 0L;
        for (String id : ids) {
            try {
                // Every registered skill/profession starts at level one.
                total = Math.addExact(total, Math.max(1L, profile.longStatistic(prefix + id + ".level")));
            } catch (ArithmeticException overflow) {
                return Long.MAX_VALUE;
            }
        }
        return total;
    }
}
