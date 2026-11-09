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
            String skillId = token.substring("skill.".length());
            return Double.toString(profile.statistic("skills." + skillId + ".level"));
        }
        return null;
    }
}
