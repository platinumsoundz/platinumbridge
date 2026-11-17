package com.platinum.core.profile;

import org.bukkit.configuration.file.YamlConfiguration;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Set;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

class SkillDefinitionCatalogTest {
    @Test
    void defaultDefenceSkillUsesBritishPlayerFacingSpelling() {
        SkillDefinition definition = SkillDefinition.defaults("defense", 50L, 25L, 100);
        assertEquals("Defence", definition.displayName());
    }

    @Test
    void defaultCataloguePreservesExistingIdsAndAddsValidatedMetadata() {
        YamlConfiguration config = new YamlConfiguration();
        var catalogue = SkillDefinitionCatalog.fromConfig(config);
        assertEquals(SkillProgressionService.DEFAULT_SKILLS, catalogue.ids());
        assertEquals("Mining", catalogue.require("mining").displayName());
        assertEquals(SkillDefinition.Category.GATHERING, catalogue.require("mining").category());
        assertEquals(Set.of("mining_speed"), catalogue.require("mining").linkedAttributes());
        assertEquals(0.01D, catalogue.require("mining").attributeBonusesPerLevel().get("mining_speed"));
        assertEquals(Set.of("block-break.mining"), catalogue.require("mining").rewardSourceIds());
    }

    @Test
    void perSkillCurveAndMetadataOverridesAreAppliedByProgressionService() {
        YamlConfiguration config = new YamlConfiguration();
        config.set("core.skills.catalogue", List.of("mining", "alchemy"));
        config.set("core.skills.base-xp-per-level", 50L);
        config.set("core.skills.increment-per-level", 25L);
        config.set("core.skills.maximum-level", 100);
        config.set("core.skills.definitions.mining.display-name", "Deep Miner");
        config.set("core.skills.definitions.mining.category", "GATHERING");
        config.set("core.skills.definitions.mining.base-xp-per-level", 10L);
        config.set("core.skills.definitions.mining.increment-per-level", 5L);
        config.set("core.skills.definitions.mining.maximum-level", 3);
        config.set("core.skills.definitions.mining.linked-attributes", List.of("mining_speed"));
        config.set("core.skills.definitions.mining.reward-sources", List.of("block-break.mining"));

        var catalogue = SkillDefinitionCatalog.fromConfig(config);
        var service = new SkillProgressionService(catalogue.ordered(), 50L, 25L, 100);
        var profile = new PlayerProfile(UUID.randomUUID());
        var change = service.addExperience(profile, "mining", 25L);

        assertEquals("Deep Miner", service.definition("mining").displayName());
        assertEquals(3, change.after().level());
        assertTrue(change.after().maximumLevelReached());
        assertEquals(25L, service.xpRequiredForLevel("mining", 3));
        assertEquals(50L, service.xpRequiredForLevel("alchemy", 2));
        assertEquals(1, service.snapshot(profile, "alchemy").level());
    }

    @Test
    void configuredSkillBonusesFeedTheSharedCharacterStatCalculation() {
        YamlConfiguration config = new YamlConfiguration();
        config.set("core.skills.catalogue", List.of("alchemy"));
        config.set("core.skills.definitions.alchemy.linked-attributes", List.of("damage"));
        config.set("core.skills.definitions.alchemy.attribute-bonuses-per-level.damage", 0.02D);

        var catalogue = SkillDefinitionCatalog.fromConfig(config);
        var builds = new CharacterBuildService(100, 5,
                CharacterBuildCatalog.defaults(), catalogue.ordered());
        var profile = new PlayerProfile(UUID.randomUUID());
        profile.setLongStatistic("skills.alchemy.experience", 500L);

        var derived = builds.derivedAttributes(profile);
        assertEquals(1.10D, derived.value("damage"), 0.0001D);
        assertEquals(0.10D, derived.sourcesFor("damage").get("skill:alchemy"), 0.0001D);
    }

    @Test
    void invalidSkillAttributeBonusDefinitionsAreRejected() {
        YamlConfiguration unlinked = new YamlConfiguration();
        unlinked.set("core.skills.catalogue", List.of("alchemy"));
        unlinked.set("core.skills.definitions.alchemy.linked-attributes", List.of("damage"));
        unlinked.set("core.skills.definitions.alchemy.attribute-bonuses-per-level.health", 0.1D);
        assertThrows(IllegalArgumentException.class, () -> SkillDefinitionCatalog.fromConfig(unlinked));

        YamlConfiguration negative = new YamlConfiguration();
        negative.set("core.skills.catalogue", List.of("alchemy"));
        negative.set("core.skills.definitions.alchemy.linked-attributes", List.of("damage"));
        negative.set("core.skills.definitions.alchemy.attribute-bonuses-per-level.damage", -0.1D);
        assertThrows(IllegalArgumentException.class, () -> SkillDefinitionCatalog.fromConfig(negative));
    }

    @Test
    void invalidDuplicateOrOrphanDefinitionsAreRejected() {
        YamlConfiguration duplicate = new YamlConfiguration();
        duplicate.set("core.skills.catalogue", List.of("mining", "Mining"));
        assertThrows(IllegalArgumentException.class, () -> SkillDefinitionCatalog.fromConfig(duplicate));

        YamlConfiguration orphan = new YamlConfiguration();
        orphan.set("core.skills.catalogue", List.of("mining"));
        orphan.set("core.skills.definitions.alchemy.display-name", "Alchemy");
        assertThrows(IllegalArgumentException.class, () -> SkillDefinitionCatalog.fromConfig(orphan));

        YamlConfiguration invalidCategory = new YamlConfiguration();
        invalidCategory.set("core.skills.catalogue", List.of("mining"));
        invalidCategory.set("core.skills.definitions.mining.category", "UNKNOWN");
        assertThrows(IllegalArgumentException.class, () -> SkillDefinitionCatalog.fromConfig(invalidCategory));
    }

    @Test
    void skillRewardSourcesAreAnExplicitAllowList() {
        SkillDefinition mining = SkillDefinition.defaults("mining", 50L, 25L, 100);
        assertTrue(mining.acceptsRewardSource("block-break.mining"));
        assertFalse(mining.acceptsRewardSource("block-break.farming"));
        assertFalse(mining.acceptsRewardSource("unknown.source"));
        assertFalse(mining.acceptsRewardSource(null));
        SkillDefinition fighting = SkillDefinition.defaults("fighting", 50L, 25L, 100);
        assertTrue(fighting.acceptsRewardSource("mob-kill.hostile"));
        assertTrue(fighting.acceptsRewardSource("boss.contribution"));
        SkillDefinition alchemy = SkillDefinition.defaults("alchemy", 50L, 25L, 100);
        assertTrue(alchemy.acceptsRewardSource("potion.brew"));
        assertTrue(alchemy.acceptsRewardSource("potion.throw"));
        assertTrue(alchemy.acceptsRewardSource("potion.consume"));
        assertFalse(alchemy.acceptsRewardSource("potion.splash"));

        YamlConfiguration disabled = new YamlConfiguration();
        disabled.set("core.skills.catalogue", List.of("mining"));
        disabled.set("core.skills.definitions.mining.reward-sources", List.of());
        SkillDefinition configured = SkillDefinitionCatalog.fromConfig(disabled).require("mining");
        assertFalse(configured.acceptsRewardSource("block-break.mining"));
    }

    @Test
    void invalidAttributeAndRewardSourceReferencesAreRejected() {
        assertThrows(IllegalArgumentException.class, () -> new SkillDefinition(
                "mining", "Mining", SkillDefinition.Category.GATHERING, 10, 0, 10,
                Set.of("unregistered_stat"), Set.of()));
        assertThrows(IllegalArgumentException.class, () -> new SkillDefinition(
                "mining", "Mining", SkillDefinition.Category.GATHERING, 10, 0, 10,
                Set.of(), Set.of("unregistered.event")));
    }
}
