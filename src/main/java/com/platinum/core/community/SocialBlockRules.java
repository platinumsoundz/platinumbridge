package com.platinum.core.community;

/** Pure bilateral block policy for direct player-to-player interactions. */
public final class SocialBlockRules {
    private SocialBlockRules() { }

    public static boolean mayInteract(boolean actorBlocksTarget, boolean targetBlocksActor) {
        return !actorBlocksTarget && !targetBlocksActor;
    }
}
