package com.platinum.core.profile;

import org.bukkit.configuration.file.YamlConfiguration;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class CharacterBuildCatalogTest {
    @Test
    void customNodesAndSpecialisationsAreAdditiveAndPreserveBuiltInStorageCodes() {
        YamlConfiguration yaml = new YamlConfiguration();
        yaml.set("core.progression.build.nodes.warden.cost", 1);
        yaml.set("core.progression.build.nodes.warden.prerequisite", "endurance");
        yaml.set("core.progression.build.nodes.warden.attributes.health", 3.0D);
        yaml.set("core.progression.build.specialisations.guardian.attributes.defence", 0.05D);

        CharacterBuildCatalog first = CharacterBuildCatalog.fromConfig(
                yaml.getConfigurationSection("core.progression.build"));
        CharacterBuildCatalog second = CharacterBuildCatalog.fromConfig(
                yaml.getConfigurationSection("core.progression.build"));

        assertTrue(first.nodes().containsKey("endurance"));
        assertTrue(first.nodes().containsKey("warden"));
        assertEquals("endurance", first.nodes().get("warden").prerequisite());
        assertEquals(1, first.specialisations().get("vanguard").storageCode());
        assertEquals(first.specialisations().get("guardian").storageCode(),
                second.specialisations().get("guardian").storageCode());
        assertEquals(0.05D, first.specialisations().get("guardian").attributes().get("defence"));
    }

    @Test
    void rejectsMissingPrerequisitesAndCycles() {
        YamlConfiguration missing = new YamlConfiguration();
        missing.set("core.progression.build.nodes.warden.prerequisite", "missing");
        assertThrows(IllegalArgumentException.class, () -> CharacterBuildCatalog.fromConfig(
                missing.getConfigurationSection("core.progression.build")));

        YamlConfiguration cycle = new YamlConfiguration();
        cycle.set("core.progression.build.nodes.endurance.prerequisite", "fortitude");
        assertThrows(IllegalArgumentException.class, () -> CharacterBuildCatalog.fromConfig(
                cycle.getConfigurationSection("core.progression.build")));
    }

    @Test
    void rejectsUnknownOrUnboundedAttributesAndMenuOverflow() {
        YamlConfiguration invalid = new YamlConfiguration();
        invalid.set("core.progression.build.nodes.warden.attributes.teleport", 1.0D);
        assertThrows(IllegalArgumentException.class, () -> CharacterBuildCatalog.fromConfig(
                invalid.getConfigurationSection("core.progression.build")));

        YamlConfiguration overflow = new YamlConfiguration();
        for (int i = 0; i < 7; i++) {
            overflow.set("core.progression.build.nodes.custom_" + i + ".cost", 1);
        }
        assertThrows(IllegalArgumentException.class, () -> CharacterBuildCatalog.fromConfig(
                overflow.getConfigurationSection("core.progression.build")));
    }
}
