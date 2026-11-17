package com.platinum.core.item;

/** Shared eligibility policy for block-based equipment mastery rewards. */
public final class EquipmentMasteryBlockRules {
    private EquipmentMasteryBlockRules() { }

    public static boolean canAward(boolean enabled, boolean creative,
                                   boolean spectator, boolean naturalResource) {
        return enabled && !creative && !spectator && naturalResource;
    }
}
