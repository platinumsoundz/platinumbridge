package com.platinum.core.community;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class ModerationTargetRulesTest {
    @Test void moderatorsCannotTargetPeersOrHigherStaff() {
        assertTrue(ModerationTargetRules.isProtectedStaff(false, false, false, true));
        assertTrue(ModerationTargetRules.isProtectedStaff(true, false, false, false));
        assertTrue(ModerationTargetRules.isProtectedStaff(false, true, false, false));
        assertTrue(ModerationTargetRules.isProtectedStaff(false, false, true, false));
        assertFalse(ModerationTargetRules.mayAct(false, true));
        assertTrue(ModerationTargetRules.mayAct(false, false));
    }

    @Test void adminOverrideCanHandleProtectedTargets() {
        assertTrue(ModerationTargetRules.mayAct(true, true));
    }
}
