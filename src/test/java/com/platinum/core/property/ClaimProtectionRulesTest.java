package com.platinum.core.property;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class ClaimProtectionRulesTest {
    @Test void onlyAnIdentifiedTrustedPlayerMayIgniteInsideAClaim() {
        assertTrue(ClaimProtectionRules.mayIgnite(true, true));
        assertFalse(ClaimProtectionRules.mayIgnite(true, false));
        assertFalse(ClaimProtectionRules.mayIgnite(false, true));
        assertFalse(ClaimProtectionRules.mayIgnite(false, false));
    }
}
