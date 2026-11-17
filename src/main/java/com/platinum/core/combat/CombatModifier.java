package com.platinum.core.combat;

/**
 * A composable modifier in the central damage pipeline.
 */
public interface CombatModifier {

    String id();

    /**
     * Lower priorities execute first.
     */
    default int priority() {
        return 0;
    }

    /**
     * Return the next damage value. The service validates the result.
     */
    double modify(CombatContext context, double currentDamage);
}
