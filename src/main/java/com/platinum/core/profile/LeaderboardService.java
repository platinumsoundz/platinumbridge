package com.platinum.core.profile;

import java.util.Collection;
import java.util.Comparator;
import java.util.List;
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

    private static final List<String> SKILLS = List.of(
            "mining", "farming", "fishing", "fighting", "foraging", "excavation",
            "archery", "defense", "alchemy", "enchanting", "agility");
    private static final List<String> PROFESSIONS = List.of(
            "blacksmith", "engineer", "chef", "alchemist", "hunter", "farmer",
            "miner", "fisher", "merchant", "explorer", "forager", "enchanting");

    private LeaderboardService() { }

    public static boolean hidden(PlayerProfile profile) {
        return profile.longStatistic("leaderboards.hidden") == 1L;
    }

    public static void setHidden(PlayerProfile profile, boolean hidden) {
        profile.setLongStatistic("leaderboards.hidden", hidden ? 1L : 0L);
    }

    public static List<Entry> top(Collection<PlayerProfile> profiles, Metric metric, int limit) {
        if (profiles == null || metric == null || limit < 1) return List.of();
        return profiles.stream()
                .filter(profile -> profile != null && !hidden(profile))
                .map(profile -> new Entry(profile.playerId(), value(profile, metric)))
                .sorted(Comparator.comparingLong(Entry::value).reversed()
                        .thenComparing(entry -> entry.playerId().toString()))
                .limit(Math.min(100, limit))
                .toList();
    }

    private static long value(PlayerProfile profile, Metric metric) {
        return switch (metric) {
            case OVERALL_XP -> profile.experience();
            case ACHIEVEMENTS -> profile.longStatistic("achievements.points");
            case SKILLS -> total(profile, "skills.", SKILLS);
            case PROFESSIONS -> total(profile, "professions.", PROFESSIONS);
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
