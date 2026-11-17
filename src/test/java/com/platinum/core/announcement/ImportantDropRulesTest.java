package com.platinum.core.announcement;

import org.bukkit.Material;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class ImportantDropRulesTest {

    @Test
    void matchesOnlyExplicitlyConfiguredMaterials() {
        assertTrue(ImportantDropRules.isConfigured(Material.NETHERITE_INGOT,
                List.of("DIAMOND", "netherite_ingot")));
        assertFalse(ImportantDropRules.isConfigured(Material.DIAMOND, List.of("NETHERITE_INGOT")));
        assertFalse(ImportantDropRules.isConfigured(Material.DIAMOND, List.of()));
        assertFalse(ImportantDropRules.isConfigured(null, List.of("DIAMOND")));
    }

    @Test
    void clampsInvalidWatchDelaysToTheSafeDefault() {
        assertEquals(1_800L, ImportantDropRules.delayTicks(90L));
        assertEquals(300L, ImportantDropRules.delayTicks(15L));
        assertEquals(12_000L, ImportantDropRules.delayTicks(600L));
        assertEquals(1_800L, ImportantDropRules.delayTicks(0L));
        assertEquals(1_800L, ImportantDropRules.delayTicks(601L));
    }
}
