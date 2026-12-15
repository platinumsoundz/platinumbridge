package com.platinum.core.world;

import org.bukkit.configuration.file.YamlConfiguration;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

class FeatureOwnershipPlayerScopeTest {

    private static final UUID PLAYER_ID =
            UUID.fromString("123e4567-e89b-12d3-a456-426614174000");

    @Test
    void canonicalUuidMatchesPlayerOwnershipRule() {
        FeatureOwnershipRegistry registry = new FeatureOwnershipRegistry(List.of(
                new FeatureOwnership("cosmetics", FeatureScope.PLAYER,
                        PLAYER_ID.toString(), FeatureProvider.PLATINUM),
                FeatureOwnership.profile("cosmetics", "platinum", FeatureProvider.LEGACY)));

        FeatureOwnership resolved = registry.resolveForPlayer(
                "cosmetics", "new_world", PLAYER_ID.toString(), "platinum").orElseThrow();

        assertEquals(FeatureProvider.PLATINUM, resolved.provider());
        assertEquals(PLAYER_ID.toString(), resolved.scopeId());
    }

    @Test
    void worldRuleTakesPrecedenceOverPlayerRuleAndProfileRule() {
        FeatureOwnershipRegistry registry = new FeatureOwnershipRegistry(List.of(
                FeatureOwnership.world("rewards", "new_world", FeatureProvider.DISABLED),
                new FeatureOwnership("rewards", FeatureScope.PLAYER,
                        PLAYER_ID.toString(), FeatureProvider.PLATINUM),
                FeatureOwnership.profile("rewards", "platinum", FeatureProvider.LEGACY)));

        assertEquals(FeatureProvider.DISABLED, registry.resolveForPlayer(
                "rewards", "new_world", PLAYER_ID.toString(), "platinum").orElseThrow().provider());
    }

    @Test
    void parsesUuidKeysFromYamlPlayerOwnership() throws Exception {
        YamlConfiguration yaml = new YamlConfiguration();
        yaml.loadFromString("""
                core:
                  world-profiles:
                    fallback: legacy
                    profiles:
                      legacy:
                        kind: LEGACY
                      platinum:
                        kind: PLATINUM
                    assignments:
                      new_world: platinum
                  feature-ownership:
                    cosmetics:
                      players:
                        123e4567-e89b-12d3-a456-426614174000: PLATINUM
                """);

        WorldProfileConfiguration config = WorldProfileConfiguration.load(yaml);
        assertEquals(FeatureProvider.PLATINUM, config.featureOwnership()
                .resolveForPlayer("cosmetics", "new_world", PLAYER_ID.toString(), "platinum")
                .orElseThrow().provider());
    }
}
