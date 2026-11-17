package com.platinum.core.profession;

import com.platinum.core.module.ModuleState;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ProfessionModuleTest {

    @Test
    void optionalMoneyRewardsRequireAnEnabledEconomyModule() {
        assertTrue(ProfessionModule.isEconomyEnabled(ModuleState.ENABLED));
        assertFalse(ProfessionModule.isEconomyEnabled(ModuleState.DISABLED));
        assertFalse(ProfessionModule.isEconomyEnabled(ModuleState.FAILED));
        assertFalse(ProfessionModule.isEconomyEnabled(ModuleState.BLOCKED));
        assertFalse(ProfessionModule.isEconomyEnabled(null));
    }
}
