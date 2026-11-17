package com.platinum.core.population;

import java.util.Objects;

/** Central combat permission decisions for Living Population inhabitants. */
public final class PopulationNpcCombatPolicy {
    public enum Decision {
        ALLOW,
        ROLE_BLOCKED,
        RELATION_BLOCKED,
        SAFE_ZONE_BLOCKED,
        PROTECTED_TARGET_BLOCKED
    }

    private PopulationNpcCombatPolicy() { }

    public static Decision mayAttackPlayer(PopulationNpcIdentity attacker,
                                           boolean inSafeZone,
                                           boolean playerProtected) {
        Objects.requireNonNull(attacker, "attacker");
        if (inSafeZone) return Decision.SAFE_ZONE_BLOCKED;
        if (playerProtected) return Decision.PROTECTED_TARGET_BLOCKED;
        return attacker.role() == PopulationNpcIdentity.Role.HOSTILE
                ? Decision.ALLOW : Decision.ROLE_BLOCKED;
    }

    public static Decision mayAttackNpc(PopulationNpcIdentity attacker,
                                        PopulationNpcIdentity target,
                                        PopulationFactionRelations relations,
                                        boolean inSafeZone,
                                        boolean targetProtected) {
        Objects.requireNonNull(attacker, "attacker");
        Objects.requireNonNull(target, "target");
        Objects.requireNonNull(relations, "relations");
        if (inSafeZone) return Decision.SAFE_ZONE_BLOCKED;
        if (targetProtected) return Decision.PROTECTED_TARGET_BLOCKED;
        if (attacker.role() != PopulationNpcIdentity.Role.HOSTILE) return Decision.ROLE_BLOCKED;
        return relations.mayAttack(attacker.factionId(), target.factionId())
                ? Decision.ALLOW : Decision.RELATION_BLOCKED;
    }

    public static Decision mayAssistPlayer(PopulationNpcIdentity helper,
                                            boolean inSafeZone,
                                            boolean playerProtected) {
        Objects.requireNonNull(helper, "helper");
        if (inSafeZone) return Decision.SAFE_ZONE_BLOCKED;
        if (playerProtected) return Decision.PROTECTED_TARGET_BLOCKED;
        return helper.role() == PopulationNpcIdentity.Role.FRIENDLY
                ? Decision.ALLOW : Decision.ROLE_BLOCKED;
    }

    /** Every population NPC remains a legitimate living target for vanilla mobs outside protected areas. */
    public static Decision mayBeAttackedByMob(boolean inSafeZone, boolean npcProtected) {
        if (inSafeZone) return Decision.SAFE_ZONE_BLOCKED;
        return npcProtected ? Decision.PROTECTED_TARGET_BLOCKED : Decision.ALLOW;
    }

    /** No NPC death may generate player XP, quest or currency rewards by default. */
    public static boolean mayGrantPlayerKillReward() {
        return false;
    }

    /** Carried inventory is never automatically dropped; hostile death loot uses LP-05's durable receipt path. */
    public static boolean mayDropCarriedInventory(PopulationNpcIdentity.Role role) {
        Objects.requireNonNull(role, "role");
        return false;
    }
}
