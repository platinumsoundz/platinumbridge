package com.platinum.core.text;

import com.platinum.Platinum;
import com.platinum.core.profile.PlayerProfile;
import org.bukkit.entity.Player;

import java.math.BigDecimal;
import java.util.Locale;
import java.util.Objects;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * First-party token resolver for Platinum menus, scoreboards and text.
 * It deliberately has no PlaceholderAPI dependency.
 */
public final class PlaceholderService {

    private static final Pattern TOKEN = Pattern.compile("%platinum_([a-z0-9_.-]+)%");
    private final Platinum plugin;

    public PlaceholderService(Platinum plugin) {
        this.plugin = Objects.requireNonNull(plugin, "plugin");
    }

    public String resolve(Player player, String input) {
        if (input == null || input.isEmpty()) return input;
        Matcher matcher = TOKEN.matcher(input);
        StringBuffer output = new StringBuffer();
        while (matcher.find()) {
            String value = resolveToken(player, matcher.group(1));
            if (value == null) {
                matcher.appendReplacement(output, Matcher.quoteReplacement(matcher.group()));
            } else {
                matcher.appendReplacement(output, Matcher.quoteReplacement(value));
            }
        }
        matcher.appendTail(output);
        return output.toString();
    }

    private String resolveToken(Player player, String token) {
        if (player == null) return null;
        try {
            PlayerProfile profile = plugin.getPlayerProfileModule().profiles()
                    .get(player.getUniqueId()).orElse(null);
            if (profile == null) return null;
            return switch (token) {
                case "name" -> player.getName();
                case "level" -> Integer.toString(profile.level());
                case "xp", "experience" -> Long.toString(profile.experience());
                case "balance" -> {
                    BigDecimal balance = plugin.getEconomyModule().service().balance(player.getUniqueId());
                    yield balance == null ? "0.00" : balance.toPlainString();
                }
                case "rank" -> "Player";
                case "jobs" -> "None";
                case "combat_status" -> "Not tracked";
                case "skill_points" -> Integer.toString(totalSkillPoints(profile));
                case "thirst" -> Integer.toString((int) Math.round(profile.statistic("survival.thirst")));
                case "temperature" -> String.format(Locale.ROOT, "%.1f", profile.statistic("survival.temperature"));
                case "stamina" -> Integer.toString((int) Math.round(profile.statistic("survival.stamina")));
                case "food_poisoning" -> profile.statistic("survival.food_poisoning") > 0 ? "Yes" : "No";
                case "bleeding" -> profile.statistic("survival.bleeding") > 0 ? "Yes" : "No";
                case "fracture" -> profile.statistic("survival.fracture") > 0 ? "Yes" : "No";
                case "infection" -> profile.statistic("survival.infection") > 0 ? "Yes" : "No";
                case "survival_status" -> survivalStatus(profile);
                default -> resolveProfileValue(profile, token);
            };
        } catch (RuntimeException unavailable) {
            return null;
        }
    }

    private String resolveProfileValue(PlayerProfile profile, String token) {
        if (token.startsWith("stat.")) {
            return Double.toString(profile.statistic(token.substring("stat.".length())));
        }
        if (token.startsWith("skill.")) {
            String skillToken = token.substring("skill.".length());
            boolean progress = skillToken.endsWith("_progress");
            String skillId = progress
                    ? skillToken.substring(0, skillToken.length() - "_progress".length())
                    : skillToken;
            try {
                var skills = plugin.getSkillProgressionModule().service();
                if (!skills.contains(skillId)) return null;
                var snapshot = skills.snapshot(profile, skillId);
                return progress ? String.format(Locale.ROOT, "%.1f", snapshot.percentComplete())
                        : Integer.toString(snapshot.level());
            } catch (RuntimeException unavailable) {
                return progress ? "0.0"
                        : Double.toString(Math.max(1.0D, profile.statistic("skills." + skillId + ".level")));
            }
        }
        return null;
    }

    private String survivalStatus(PlayerProfile profile) {
        if (profile.statistic("survival.infection") > 0) return "Infected";
        if (profile.statistic("survival.food_poisoning") > 0) return "Sick";
        if (profile.statistic("survival.bleeding") > 0) return "Bleeding";
        if (profile.statistic("survival.fracture") > 0) return "Injured";
        if (profile.statistic("survival.thirst") <= 20) return "Dehydrated";
        return "Healthy";
    }

    private int totalSkillPoints(PlayerProfile profile) {
        try {
            long total = 0L;
            var skills = plugin.getSkillProgressionModule().service();
            for (String skill : skills.skills()) {
                total += skills.snapshot(profile, skill).level();
                if (total >= Integer.MAX_VALUE) return Integer.MAX_VALUE;
            }
            return (int) total;
        } catch (RuntimeException unavailable) {
            return 0;
        }
    }
}
