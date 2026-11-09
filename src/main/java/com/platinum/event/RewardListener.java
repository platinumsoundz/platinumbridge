package com.platinum.event;

import com.platinum.Platinum;
import dev.aurelium.auraskills.api.event.skill.SkillLevelUpEvent;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;

import java.util.HashMap;
import java.util.Locale;
import java.util.Map;

public class RewardListener implements Listener {
    private final Platinum plugin;

    public RewardListener(Platinum plugin) {
        this.plugin = plugin;
    }

    @EventHandler
    public void onAuraSkillsLevelUp(SkillLevelUpEvent event) {
        Map<String, Object> context = new HashMap<>();
        String skillName = event.getSkill().getDisplayName(Locale.ENGLISH);
        // Skill.toString() is already used by the existing integration as its
        // stable identifier; keep display text out of the durable transaction key.
        String skillKey = event.getSkill().toString().toLowerCase(Locale.ROOT)
                .replaceAll("[^a-z0-9._-]+", "-")
                .replaceAll("^-|-$", "");

        context.put("skill", skillName);
        context.put("new_level", event.getLevel());

        // The same player/skill/level transition must never grant twice after
        // a retry, duplicate event, or server restart.
        String transactionId = "auraskills:level-up:"
                + event.getPlayer().getUniqueId()
                + ":" + skillKey
                + ":" + event.getLevel();

        plugin.getRewardsManager().distributeRewards(
                event.getPlayer(),
                "SKILL_LEVEL_UP",
                transactionId,
                context
        );
    }
}
