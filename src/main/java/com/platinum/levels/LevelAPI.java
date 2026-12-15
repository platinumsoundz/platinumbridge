package com.platinum.levels;

import com.platinum.Platinum;
import com.platinum.core.profile.PlayerProfile;
import org.bukkit.entity.Player;

/** Native Platinum level lookup; no AuraSkills API is required. */
public final class LevelAPI {

    private LevelAPI() { }

    public static int getPlayerLevel(Player player) {
        if (player == null || Platinum.getInstance() == null) return 1;
        try {
            PlayerProfile profile = Platinum.getInstance().getPlayerProfileModule()
                    .profiles().get(player.getUniqueId()).orElse(null);
            return profile == null ? 1 : profile.level();
        } catch (RuntimeException unavailable) {
            return 1;
        }
    }
}
