package com.platinum.core.world;

import org.bukkit.configuration.file.YamlConfiguration;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class WorldProfileConfigurationTest {

    @Test
    void loadsProfilesAssignmentsAndExplicitProviderOwnership() throws Exception {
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
                      old_world: legacy
                      platinum_world: platinum
                  feature-ownership:
                    skills:
                      profiles:
                        legacy: LEGACY
                        platinum: PLATINUM
                    world-atlas:
                      server: DISABLED
                """);

        WorldProfileConfiguration config = WorldProfileConfiguration.load(yaml);

        assertEquals(WorldProfile.Kind.LEGACY,
                config.worldProfiles().profileForWorld("old_world").kind());
        assertEquals(WorldProfile.Kind.PLATINUM,
                config.worldProfiles().profileForWorld("platinum_world").kind());
        assertEquals(WorldProfile.Kind.LEGACY,
                config.worldProfiles().profileForWorld("unlisted").kind());
        assertEquals(FeatureProvider.LEGACY,
                config.featureOwnership().resolve("skills", "old_world", "legacy").orElseThrow().provider());
        assertEquals(FeatureProvider.PLATINUM,
                config.featureOwnership().resolve("skills", "platinum_world", "platinum").orElseThrow().provider());
        assertEquals(FeatureProvider.DISABLED,
                config.featureOwnership().resolve("world-atlas", "old_world", "legacy").orElseThrow().provider());
    }

    @Test
    void usesSafeDefaultsWhenProfileDefinitionsAreMissing() throws Exception {
        YamlConfiguration yaml = new YamlConfiguration();
        yaml.loadFromString("""
                core:
                  world-profiles:
                    fallback: legacy
                    profiles: {}
                  feature-ownership:
                    skills:
                      server: LEGACY
                """);

        WorldProfileConfiguration config = WorldProfileConfiguration.load(yaml);

        assertEquals(WorldProfile.Kind.LEGACY,
                config.worldProfiles().profileForWorld("existing_world").kind());
        assertEquals(FeatureProvider.LEGACY,
                config.featureOwnership().resolve("skills", "existing_world", "legacy")
                        .orElseThrow().provider());
    }

    @Test
    void rejectsUnknownProfileKinds() throws Exception {
        YamlConfiguration yaml = new YamlConfiguration();
        yaml.loadFromString("""
                core:
                  world-profiles:
                    fallback: legacy
                    profiles:
                      legacy:
                        kind: UNKNOWN
                """);

        assertThrows(IllegalArgumentException.class, () -> WorldProfileConfiguration.load(yaml));
    }

    @Test
    void rejectsUnknownAssignedProfiles() throws Exception {
        YamlConfiguration yaml = new YamlConfiguration();
        yaml.loadFromString("""
                core:
                  world-profiles:
                    fallback: legacy
                    profiles:
                      legacy:
                        kind: LEGACY
                    assignments:
                      old_world: missing
                """);

        assertThrows(IllegalArgumentException.class, () -> WorldProfileConfiguration.load(yaml));
    }

    @Test
    void rejectsUnknownProviderNames() throws Exception {
        YamlConfiguration yaml = new YamlConfiguration();
        yaml.loadFromString("""
                core:
                  world-profiles:
                    fallback: legacy
                    profiles:
                      legacy:
                        kind: LEGACY
                  feature-ownership:
                    skills:
                      server: AUTOMATIC
                """);

        assertThrows(IllegalArgumentException.class, () -> WorldProfileConfiguration.load(yaml));
    }
}
