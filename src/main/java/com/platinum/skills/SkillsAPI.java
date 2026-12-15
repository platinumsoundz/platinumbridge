package com.platinum.skills;

import com.platinum.Platinum;
import com.platinum.core.profile.PlayerProfile;
import org.bukkit.entity.Player;

/**
 * Native skill-point compatibility facade.
 *
 * Skill modules store their levels as statistics named skills.<skill-id>.level.
 * The sum is calculated from Platinum-owned profile data only.
 */
public final class SkillsAPI {

    private SkillsAPI() { }

    public static int getTotalSkillPoints(Player player) {
        if (player == null || Platinum.getInstance() == null) return 0;
        try {
            PlayerProfile profile = Platinum.getInstance().getPlayerProfileModule()
                    .profiles().get(player.getUniqueId()).orElse(null);
            if (profile == null) return 0;
            long total = 0;
            for (var entry : profile.statistics().entrySet()) {
                if (entry.getKey().startsWith("skills.") && entry.getKey().endsWith(".level")) {
                    double value = entry.getValue();
                    if (Double.isFinite(value) && value > 0) {
                        total += (long) Math.floor(value);
                        if (total >= Integer.MAX_VALUE) return Integer.MAX_VALUE;
                    }
                }
            }
            return (int) total;
        } catch (RuntimeException unavailable) {
            return 0;
        }
    }
}
