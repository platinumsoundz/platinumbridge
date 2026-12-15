package com.platinum.core.property;

/** Pure access rules for claim-protected environmental actions. */
public final class ClaimProtectionRules {
    private ClaimProtectionRules() { }

    /** Invalid claim records never grant build access, even if an actor would otherwise be trusted. */
    public static boolean mayBuild(boolean claimDataValid, boolean actorTrusted) {
        return claimDataValid && actorTrusted;
    }

    /** Furniture may only be placed when the target block is claimed and the actor can build there. */
    public static boolean mayPlaceFurniture(boolean targetClaimed, boolean actorCanBuild) {
        return targetClaimed && actorCanBuild;
    }

    /** Unattributed ignition is denied; an identified player must be a claim builder. */
    public static boolean mayIgnite(boolean playerIdentified, boolean trustedBuilder) {
        return playerIdentified && trustedBuilder;
    }
}
