package com.platinum.config;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class ConfigReloadPolicyRulesTest {
    @Test void onlyExplicitLivePathsMayReload() {
        assertTrue(ConfigReloadPolicyRules.mayReloadLive(List.of()));
        assertTrue(ConfigReloadPolicyRules.mayReloadLive(
                List.of("core.community.diplomacy.war-damage-multiplier")));
        assertFalse(ConfigReloadPolicyRules.mayReloadLive(List.of(
                "core.community.diplomacy.war-damage-multiplier",
                "core.combat.tag-duration-ms")));
    }

    @Test void unknownAndServiceOwnedPathsRemainBlocked() {
        assertEquals(List.of("unknown.setting"),
                ConfigReloadPolicyRules.unsupportedLivePaths(List.of("unknown.setting")));
        assertEquals(List.of("core.combat.tag-duration-ms"),
                ConfigReloadPolicyRules.unsupportedLivePaths(List.of("core.combat.tag-duration-ms")));
    }

    @Test void unsupportedPathListIsImmutableAndSorted() {
        var paths = ConfigReloadPolicyRules.unsupportedLivePaths(
                List.of("unknown.z", "core.combat.tag-duration-ms", "unknown.a", "unknown.z"));
        assertEquals(List.of("core.combat.tag-duration-ms", "unknown.a", "unknown.z"), paths);
        assertThrows(UnsupportedOperationException.class, () -> paths.add("other"));
    }
}
