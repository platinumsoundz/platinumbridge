package com.platinum.core.profile;

import org.junit.jupiter.api.Test;
import java.util.UUID;
import static org.junit.jupiter.api.Assertions.*;

class CharacterBuildServiceTest {
    private final CharacterBuildService builds = new CharacterBuildService(100, 5);

    @Test void pointsAreEarnedAtPredictableLevelMilestones() {
        PlayerProfile profile = new PlayerProfile(UUID.randomUUID());
        profile.setLevel(11);
        assertEquals(2, builds.availablePoints(profile));
    }

    @Test void nodesRequirePrerequisitesAndSpendOnlyEarnedPoints() {
        PlayerProfile profile = new PlayerProfile(UUID.randomUUID());
        profile.setLevel(11);
        assertEquals(CharacterBuildService.PurchaseResult.PREREQUISITE_REQUIRED,
                builds.unlock(profile, "fortitude"));
        assertEquals(CharacterBuildService.PurchaseResult.UNLOCKED, builds.unlock(profile, "endurance"));
        assertEquals(CharacterBuildService.PurchaseResult.UNLOCKED, builds.unlock(profile, "fortitude"));
        assertEquals(0, builds.availablePoints(profile));
    }

    @Test void specialisationIsChosenOnceUntilConfirmedRespec() {
        PlayerProfile profile = new PlayerProfile(UUID.randomUUID());
        assertTrue(builds.selectSpecialisation(profile, "vanguard"));
        assertFalse(builds.selectSpecialisation(profile, "scout"));
        assertEquals(CharacterBuildService.RespecResult.CONFIRMATION_REQUIRED, builds.respec(profile, false));
        assertEquals("vanguard", builds.specialisation(profile));
        assertEquals(CharacterBuildService.RespecResult.RESET, builds.respec(profile, true));
        assertTrue(builds.specialisation(profile).isEmpty());
        assertEquals(1L, profile.longStatistic("build.respec-count"));
    }

    @Test void derivedAttributesCombineSkillTreeAndSpecialisationWithoutChangingBaseProfileStats() {
        PlayerProfile profile = new PlayerProfile(UUID.randomUUID());
        profile.setLevel(6);
        profile.setLongStatistic("skills.defense.level", 11L);
        builds.unlock(profile, "endurance");
        builds.selectSpecialisation(profile, "vanguard");
        var derived = builds.derivedAttributes(profile);
        assertEquals(26.0D, derived.value("health"), 0.0001D);
        assertEquals(0.13D, derived.value("defence"), 0.0001D);
        assertEquals(105.0D, derived.value("stamina"), 0.0001D);
    }

    @Test void prestigeRequiresMaximumLevelAndDoesNotResetExperience() {
        PlayerProfile profile = new PlayerProfile(UUID.randomUUID());
        profile.setLevel(99);
        assertFalse(builds.awardPrestige(profile));
        profile.setLevel(100);
        profile.setExperience(123456L);
        assertTrue(builds.awardPrestige(profile));
        assertFalse(builds.awardPrestige(profile));
        assertEquals(1L, profile.longStatistic("build.prestige"));
        assertEquals(123456L, profile.experience());
    }

    @Test void unknownNodesAreRejected() {
        PlayerProfile profile = new PlayerProfile(UUID.randomUUID());
        assertThrows(IllegalArgumentException.class, () -> builds.unlock(profile, "not-real"));
    }
    @Test void failedSaveSnapshotCanRestoreOnlyBuildOwnedChoices() {
        PlayerProfile profile = new PlayerProfile(UUID.randomUUID());
        profile.setLevel(11);
        profile.setLongStatistic("manual.ability.unlock", 1L);
        var before = builds.snapshot(profile);
        builds.unlock(profile, "endurance");
        builds.selectSpecialisation(profile, "scout");
        builds.respec(profile, true);
        builds.restore(profile, before);
        assertFalse(builds.isUnlocked(profile, "endurance"));
        assertTrue(builds.specialisation(profile).isEmpty());
        assertEquals(1L, profile.longStatistic("manual.ability.unlock"));
    }

    @Test void configuredNodesExtendTheTreeAndContributeToDerivedAttributes() {
        org.bukkit.configuration.file.YamlConfiguration yaml =
                new org.bukkit.configuration.file.YamlConfiguration();
        yaml.set("build.nodes.warden.cost", 1);
        yaml.set("build.nodes.warden.prerequisite", "fortitude");
        yaml.set("build.nodes.warden.attributes.defence", 0.07D);
        CharacterBuildService configured = new CharacterBuildService(100, 5,
                CharacterBuildCatalog.fromConfig(yaml.getConfigurationSection("build")));

        assertTrue(configured.skillTree().containsKey("warden"));
        PlayerProfile profile = new PlayerProfile(UUID.randomUUID());
        profile.setLevel(16);
        assertEquals(CharacterBuildService.PurchaseResult.PREREQUISITE_REQUIRED,
                configured.unlock(profile, "warden"));
        configured.unlock(profile, "endurance");
        configured.unlock(profile, "fortitude");
        assertEquals(CharacterBuildService.PurchaseResult.UNLOCKED, configured.unlock(profile, "warden"));
        assertEquals(0.09D, configured.derivedAttributes(profile).value("defence"), 0.0001D);
    }

    @Test void configuredSpecialisationsAreSelectableWithTheirOwnBonuses() {
        org.bukkit.configuration.file.YamlConfiguration yaml =
                new org.bukkit.configuration.file.YamlConfiguration();
        yaml.set("build.specialisations.guardian.attributes.defence", 0.05D);
        CharacterBuildService configured = new CharacterBuildService(100, 5,
                CharacterBuildCatalog.fromConfig(yaml.getConfigurationSection("build")));

        PlayerProfile profile = new PlayerProfile(UUID.randomUUID());
        assertTrue(configured.selectSpecialisation(profile, "guardian"));
        assertEquals("guardian", configured.specialisation(profile));
        assertEquals(0.05D, configured.derivedAttributes(profile).value("defence"), 0.0001D);
        assertThrows(IllegalArgumentException.class,
                () -> configured.selectSpecialisation(profile, "not-real"));
    }

}
