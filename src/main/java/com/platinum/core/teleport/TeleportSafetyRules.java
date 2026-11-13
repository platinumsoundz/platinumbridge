package com.platinum.core.teleport;

import java.util.function.BooleanSupplier;

/** Fail-closed evaluation of destination checks supplied by teleport owners. */
public final class TeleportSafetyRules {
    private TeleportSafetyRules() { }

    public static boolean destinationIsSafe(BooleanSupplier check) {
        if (check == null) return false;
        try {
            return check.getAsBoolean();
        } catch (RuntimeException failure) {
            return false;
        }
    }
}
