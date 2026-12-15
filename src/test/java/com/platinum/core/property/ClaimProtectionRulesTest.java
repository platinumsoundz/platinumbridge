package com.platinum.core.property;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class ClaimProtectionRulesTest {
    @Test void malformedOrUnavailableClaimDataNeverGrantsBuildAccess() {
        assertTrue(ClaimProtectionRules.mayBuild(true, true));
        assertFalse(ClaimProtectionRules.mayBuild(false, true));
        assertFalse(ClaimProtectionRules.mayBuild(false, false));
        assertFalse(ClaimProtectionRules.mayBuild(true, false));
    }

    @Test void furniturePlacementUsesTargetClaimRatherThanRequiringPlayerToStandInsideIt() {
        assertTrue(ClaimProtectionRules.mayPlaceFurniture(true, true));
        assertFalse(ClaimProtectionRules.mayPlaceFurniture(true, false));
        assertFalse(ClaimProtectionRules.mayPlaceFurniture(false, false));
        assertFalse(ClaimProtectionRules.mayPlaceFurniture(false, true));
    }

    @Test void onlyAnIdentifiedTrustedPlayerMayIgniteInsideAClaim() {
        assertTrue(ClaimProtectionRules.mayIgnite(true, true));
        assertFalse(ClaimProtectionRules.mayIgnite(true, false));
        assertFalse(ClaimProtectionRules.mayIgnite(false, true));
        assertFalse(ClaimProtectionRules.mayIgnite(false, false));
    }
}
