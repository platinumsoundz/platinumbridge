package com.platinum.core.profession;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class ProfessionRewardPolicyTest {
    @Test
    void hostileProfessionRewardRequiresPlayerKillAndRejectsSpawnerMobs() {
        assertTrue(ProfessionRewardPolicy.shouldAwardHostileKill(true, true, false));
        assertFalse(ProfessionRewardPolicy.shouldAwardHostileKill(false, true, false));
        assertFalse(ProfessionRewardPolicy.shouldAwardHostileKill(true, false, false));
        assertFalse(ProfessionRewardPolicy.shouldAwardHostileKill(true, true, true));
    }

    @Test
    void placedOrOtherwiseMarkedBlocksDoNotGrantProfessionRewards() {
        assertTrue(ProfessionRewardPolicy.shouldAwardBlockBreak(false));
        assertFalse(ProfessionRewardPolicy.shouldAwardBlockBreak(true));
    }
}
