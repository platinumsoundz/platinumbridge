package com.platinum.core.property;

/** Pure access rules for claim-protected environmental actions. */
public final class ClaimProtectionRules {
    private ClaimProtectionRules() { }

    /** Unattributed ignition is denied; an identified player must be a claim builder. */
    public static boolean mayIgnite(boolean playerIdentified, boolean trustedBuilder) {
        return playerIdentified && trustedBuilder;
    }
}
