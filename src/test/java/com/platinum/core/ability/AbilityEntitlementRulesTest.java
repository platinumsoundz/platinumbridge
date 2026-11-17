package com.platinum.core.ability;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class AbilityEntitlementRulesTest {
    @Test
    void registeredSnakeCaseAbilityMapsToKebabCaseBuildEntitlement() {
        assertEquals("ability:trail-mark",
                AbilityEntitlementRules.characterBuildEntitlementId("trail_mark"));
        assertEquals("ability:trail-mark",
                AbilityEntitlementRules.characterBuildEntitlementId(" TRAIL_MARK "));
    }

    @Test
    void existingKebabCaseIdsRemainStableAndInvalidIdsAreRejected() {
        assertEquals("ability:trail-mark",
                AbilityEntitlementRules.characterBuildEntitlementId("trail-mark"));
        assertThrows(NullPointerException.class,
                () -> AbilityEntitlementRules.characterBuildEntitlementId(null));
        assertThrows(IllegalArgumentException.class,
                () -> AbilityEntitlementRules.characterBuildEntitlementId("../trail_mark"));
    }
}
