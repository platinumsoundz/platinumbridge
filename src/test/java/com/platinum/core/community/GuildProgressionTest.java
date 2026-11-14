package com.platinum.core.community;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.assertEquals;

class GuildProgressionTest {
    @Test void levelsAdvanceAtCumulativeThresholds() {
        assertEquals(1,GuildProgression.levelFor(0));
        assertEquals(1,GuildProgression.levelFor(99));
        assertEquals(2,GuildProgression.levelFor(100));
        assertEquals(3,GuildProgression.levelFor(200));
        assertEquals(10,GuildProgression.levelFor(900));
        assertEquals(10,GuildProgression.levelFor(Long.MAX_VALUE));
    }

    @Test void xpAdditionIsBoundedAndNeverNegative() {
        assertEquals(15,GuildProgression.addXp(10,5));
        assertEquals(10,GuildProgression.addXp(10,-5));
        assertEquals(GuildProgression.MAX_XP,GuildProgression.addXp(GuildProgression.MAX_XP-2,100));
    }

    @Test void levelGainCountsCrossedLevelsAndIgnoresLosses() {
        assertEquals(0, GuildProgression.levelsGained(0, 99));
        assertEquals(1, GuildProgression.levelsGained(99, 100));
        assertEquals(3, GuildProgression.levelsGained(99, 400));
        assertEquals(0, GuildProgression.levelsGained(400, 100));
    }

    @Test void nextLevelThresholdMatchesCumulativeCurve() {
        assertEquals(100,GuildProgression.nextLevelThreshold(1));
        assertEquals(500,GuildProgression.nextLevelThreshold(5));
        assertEquals(1000,GuildProgression.nextLevelThreshold(10));
    }
}
