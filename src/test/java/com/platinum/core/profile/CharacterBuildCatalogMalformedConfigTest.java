package com.platinum.core.profile;

import org.bukkit.configuration.file.YamlConfiguration;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertThrows;

class CharacterBuildCatalogMalformedConfigTest {
    @Test
    void rejectsMisspelledKeysAndWrongConfigurationTypes() {
        YamlConfiguration typo = new YamlConfiguration();
        typo.set("core.progression.build.nodes.warden.cost", 1);
        typo.set("core.progression.build.nodes.warden.prerequsite", "endurance");
        assertThrows(IllegalArgumentException.class, () -> CharacterBuildCatalog.fromConfig(
                typo.getConfigurationSection("core.progression.build")));

        YamlConfiguration wrongCost = new YamlConfiguration();
        wrongCost.set("core.progression.build.nodes.warden.cost", "one");
        assertThrows(IllegalArgumentException.class, () -> CharacterBuildCatalog.fromConfig(
                wrongCost.getConfigurationSection("core.progression.build")));

        YamlConfiguration wrongAttributes = new YamlConfiguration();
        wrongAttributes.set("core.progression.build.nodes.warden.attributes", "health: 2");
        assertThrows(IllegalArgumentException.class, () -> CharacterBuildCatalog.fromConfig(
                wrongAttributes.getConfigurationSection("core.progression.build")));
    }
}
