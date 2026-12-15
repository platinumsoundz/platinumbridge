package com.platinum.config;

import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class ConfigurationEngineContractTest {

    @Test
    void changeImpactDefensivelyCopiesPathLists() {
        List<String> changed = new ArrayList<>(List.of("core.hud.enabled"));
        List<String> restart = new ArrayList<>(List.of("core.hud.enabled"));
        ConfigurationEngine.ChangeImpact impact = new ConfigurationEngine.ChangeImpact(
                true, changed, restart, "restart required");
        changed.add("core.economy.enabled");
        restart.clear();
        assertEquals(List.of("core.hud.enabled"), impact.changedPaths());
        assertEquals(List.of("core.hud.enabled"), impact.restartRequiredPaths());
        assertThrows(UnsupportedOperationException.class,
                () -> impact.changedPaths().add("core.economy.enabled"));
    }

    @Test
    void invalidPreviewCannotAdvertiseChangesAsSafe() {
        ConfigurationEngine.ChangeImpact impact = new ConfigurationEngine.ChangeImpact(
                false, List.of(), List.of(), "invalid yaml");
        assertFalse(impact.parseable());
        assertTrue(impact.changedPaths().isEmpty());
        assertTrue(impact.restartRequiredPaths().isEmpty());
    }
}
