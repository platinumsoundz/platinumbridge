package com.platinum.core.community;

/** Pure bounded guild XP curve shared by gameplay and UI. XP is cumulative across levels. */
public final class GuildProgression {
    public static final int MAX_LEVEL = 10;
    public static final long XP_PER_LEVEL = 100L;
    public static final long MAX_XP = 1_000_000_000L;

    private GuildProgression() { }

    public static long addXp(long currentXp,long amount) {
        long current=Math.max(0L,Math.min(MAX_XP,currentXp));
        long addition=Math.max(0L,Math.min(1_000L,amount));
        return current>MAX_XP-addition?MAX_XP:current+addition;
    }

    public static int levelFor(long totalXp) {
        long xp=Math.max(0L,Math.min(MAX_XP,totalXp));
        int level=1;
        while(level<MAX_LEVEL&&xp>=level*XP_PER_LEVEL)level++;
        return level;
    }

    /** Number of guild levels crossed by a cumulative XP change. */
    public static int levelsGained(long previousXp, long currentXp) {
        return Math.max(0, levelFor(currentXp) - levelFor(previousXp));
    }

    public static long nextLevelThreshold(int currentLevel) {
        int level=Math.max(1,Math.min(MAX_LEVEL,currentLevel));
        return level==MAX_LEVEL?MAX_LEVEL*XP_PER_LEVEL:(long)level*XP_PER_LEVEL;
    }
}
