package com.platinum.core.ability;

/** Pure lifecycle decisions for the temporary compass tracking session. */
public final class TrailMarkTrackingRules {
    private TrailMarkTrackingRules() { }

    public static boolean shouldActivate(boolean sneaking, boolean survivalPlayer, boolean grounded,
                                          boolean sprinting, boolean unlocked, boolean featureEnabled,
                                          boolean hostileTargetNearby) {
        return sneaking && survivalPlayer && grounded && !sprinting
                && unlocked && featureEnabled && hostileTargetNearby;
    }

    public static boolean withinRange(double distanceSquared, double maximumRange) {
        if (!Double.isFinite(distanceSquared) || !Double.isFinite(maximumRange)
                || distanceSquared < 0.0D || maximumRange < 0.0D) return false;
        return distanceSquared <= maximumRange * maximumRange;
    }

    public static boolean shouldContinue(boolean playerOnline, boolean playerAlive,
                                         boolean targetValid, boolean sameWorld,
                                         boolean compassStillOwned) {
        return playerOnline && playerAlive && targetValid && sameWorld && compassStillOwned;
    }

    public static boolean shouldRestoreCompass(boolean compassStillOwned) {
        return compassStillOwned;
    }

    public static int remainingTicks(int remainingTicks, int elapsedTicks) {
        if (remainingTicks <= 0 || elapsedTicks <= 0) return Math.max(0, remainingTicks);
        return Math.max(0, remainingTicks - elapsedTicks);
    }
}
