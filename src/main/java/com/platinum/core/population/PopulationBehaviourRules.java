package com.platinum.core.population;

import java.util.Objects;

/**
 * Central role and safety policy for population inhabitants. Future NPC
 * services, faction guards, companions and settlement residents can call the
 * same rules instead of implementing their own hostility checks.
 */
public final class PopulationBehaviourRules {
    private PopulationBehaviourRules() { }

    public static boolean mayJoinPatrol(PopulationNpcIdentity.Role role) {
        return role == PopulationNpcIdentity.Role.HOSTILE;
    }

    public static boolean shouldRoamAlone(PopulationNpcIdentity.Role role) {
        return role == PopulationNpcIdentity.Role.FRIENDLY
                || role == PopulationNpcIdentity.Role.NEUTRAL;
    }

    public static boolean mayRunRoutine(PopulationNpcIdentity.Role role,
                                        PopulationSchedule.Action action) {
        Objects.requireNonNull(role, "role");
        Objects.requireNonNull(action, "action");
        return switch (action) {
            case PATROL, GUARD -> role == PopulationNpcIdentity.Role.HOSTILE;
            case TRADE, ASSIST -> role == PopulationNpcIdentity.Role.FRIENDLY;
            case IDLE, ROAM, GATHER, REST, RETURN_HOME -> true;
        };
    }

    /**
     * Combat is allowed only for hostile NPCs with an explicitly hostile
     * faction relationship, outside safe zones and protected targets.
     */
    public static boolean mayAttack(PopulationNpcIdentity.Role attackerRole,
                                    String attackerFaction, String targetFaction,
                                    PopulationFactionRelations relations,
                                    boolean inSafeZone, boolean targetProtected) {
        Objects.requireNonNull(attackerRole, "attackerRole");
        Objects.requireNonNull(relations, "relations");
        return attackerRole == PopulationNpcIdentity.Role.HOSTILE
                && !inSafeZone && !targetProtected
                && relations.mayAttack(attackerFaction, targetFaction);
    }

    public static boolean mayAssist(PopulationNpcIdentity.Role helperRole,
                                    String helperFaction, String targetFaction,
                                    PopulationFactionRelations relations,
                                    boolean inSafeZone, boolean targetProtected) {
        Objects.requireNonNull(helperRole, "helperRole");
        Objects.requireNonNull(relations, "relations");
        return helperRole == PopulationNpcIdentity.Role.FRIENDLY
                && !inSafeZone && !targetProtected
                && relations.shouldAssist(helperFaction, targetFaction);
    }
}
