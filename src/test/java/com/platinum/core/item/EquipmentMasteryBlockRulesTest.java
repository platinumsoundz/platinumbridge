package com.platinum.core.item;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class EquipmentMasteryBlockRulesTest {
    @Test
    void allowsOnlyEnabledNaturalResourceBreaksOutsideCreativeAndSpectator() {
        assertTrue(EquipmentMasteryBlockRules.canAward(true, false, false, true));
        assertFalse(EquipmentMasteryBlockRules.canAward(false, false, false, true));
        assertFalse(EquipmentMasteryBlockRules.canAward(true, true, false, true));
        assertFalse(EquipmentMasteryBlockRules.canAward(true, false, true, true));
        assertFalse(EquipmentMasteryBlockRules.canAward(true, false, false, false));
    }
}
