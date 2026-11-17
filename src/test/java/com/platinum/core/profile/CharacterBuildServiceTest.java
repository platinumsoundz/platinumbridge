package com.platinum.core.profile;

import org.junit.jupiter.api.Test;
import java.util.UUID;
import java.util.Set;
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
        profile.setLongStatistic("skills.defense.experience", 1625L);
        builds.unlock(profile, "endurance");
        builds.selectSpecialisation(profile, "vanguard");
        var derived = builds.derivedAttributes(profile);
        assertEquals(26.0D, derived.value("health"), 0.0001D);
        assertEquals(0.13D, derived.value("defence"), 0.0001D);
        assertEquals(105.0D, derived.value("stamina"), 0.0001D);
    }

    @Test void derivedAttributesRetainExactSkillNodeAndSpecialisationSources() {
        PlayerProfile profile = new PlayerProfile(UUID.randomUUID());
        profile.setLevel(11);
        profile.setLongStatistic("skills.defense.experience", 1625L);
        assertEquals(CharacterBuildService.PurchaseResult.UNLOCKED, builds.unlock(profile, "endurance"));
        assertEquals(CharacterBuildService.PurchaseResult.UNLOCKED, builds.unlock(profile, "fortitude"));
        builds.selectSpecialisation(profile, "vanguard");

        var derived = builds.derivedAttributes(profile);

        assertEquals(0.10D, derived.sourcesFor("defence").get("skill:defense"), 0.0001D);
        assertEquals(0.02D, derived.sourcesFor("defence").get("build:fortitude"), 0.0001D);
        assertEquals(0.03D, derived.sourcesFor("defence").get("specialisation:vanguard"), 0.0001D);
        assertEquals(2.0D, derived.sourcesFor("health").get("build:endurance"), 0.0001D);
        assertEquals(2.0D, derived.sourcesFor("health").get("build:fortitude"), 0.0001D);
        assertEquals(4.0D, derived.sourcesFor("health").get("specialisation:vanguard"), 0.0001D);
        assertThrows(UnsupportedOperationException.class,
                () -> derived.sourcesFor("health").put("manual", 1.0D));
    }

    @Test void customCatalogNodesAndSpecialisationsFlowThroughTheSharedBuildService() {
        org.bukkit.configuration.file.YamlConfiguration yaml =
                new org.bukkit.configuration.file.YamlConfiguration();
        yaml.set("core.progression.build.nodes.warden.cost", 1);
        yaml.set("core.progression.build.nodes.warden.prerequisite", "endurance");
        yaml.set("core.progression.build.nodes.warden.attributes.health", 3.0D);
        yaml.set("core.progression.build.specialisations.guardian.attributes.health", 1.0D);
        var catalog = CharacterBuildCatalog.fromConfig(
                yaml.getConfigurationSection("core.progression.build"));
        CharacterBuildService configured = new CharacterBuildService(100, 5, catalog);
        PlayerProfile profile = new PlayerProfile(UUID.randomUUID());
        profile.setLevel(11);

        assertEquals(CharacterBuildService.PurchaseResult.UNLOCKED,
                configured.unlock(profile, "endurance"));
        assertEquals(CharacterBuildService.PurchaseResult.UNLOCKED,
                configured.unlock(profile, "warden"));
        assertTrue(configured.selectSpecialisation(profile, "guardian"));
        assertEquals(26.0D, configured.derivedAttributes(profile).value("health"), 0.0001D);
        assertEquals("guardian", configured.specialisation(profile));
    }

    @Test void branchingNodesRequireEveryParentAndExposeUnlockEntitlements() {
        PlayerProfile profile = new PlayerProfile(UUID.randomUUID());
        profile.setLevel(31);
        assertEquals(CharacterBuildService.PurchaseResult.UNLOCKED, builds.unlock(profile, "endurance"));
        assertEquals(CharacterBuildService.PurchaseResult.UNLOCKED, builds.unlock(profile, "fortitude"));

        assertEquals(Set.of("precision", "trailblazer"), builds.missingPrerequisites(profile, "duelist"));
        assertFalse(builds.canUnlock(profile, "duelist"));
        assertEquals(CharacterBuildService.PurchaseResult.PREREQUISITE_REQUIRED,
                builds.unlock(profile, "duelist"));

        assertEquals(CharacterBuildService.PurchaseResult.UNLOCKED, builds.unlock(profile, "precision"));
        assertEquals(CharacterBuildService.PurchaseResult.UNLOCKED, builds.unlock(profile, "trailblazer"));
        assertTrue(builds.canUnlock(profile, "duelist"));
        assertEquals(CharacterBuildService.PurchaseResult.UNLOCKED, builds.unlock(profile, "duelist"));
        assertTrue(builds.declaresEntitlement("passive:measured-strike"));
        assertTrue(builds.declaresEntitlement("ability:trail-mark"));
        assertTrue(builds.declaresEntitlement(
                com.platinum.core.ability.AbilityEntitlementRules.characterBuildEntitlementId("trail_mark")));
        assertTrue(builds.hasEntitlement(profile, "passive:measured-strike"));
        assertFalse(builds.hasEntitlement(profile, "ability:trail-mark"));
    }

    @Test void builtInCombatPassivesContributeToTheSharedDerivedStatBreakdown() {
        PlayerProfile defender = new PlayerProfile(UUID.randomUUID());
        defender.setLevel(31);
        assertEquals(CharacterBuildService.PurchaseResult.UNLOCKED, builds.unlock(defender, "endurance"));
        assertEquals(CharacterBuildService.PurchaseResult.UNLOCKED, builds.unlock(defender, "fortitude"));
        assertEquals(CharacterBuildService.PurchaseResult.UNLOCKED, builds.unlock(defender, "bulwark"));
        var defensiveStats = builds.derivedAttributes(defender);
        assertEquals(0.08D, defensiveStats.value("defence"), 0.0001D);
        assertEquals(0.02D, defensiveStats.sourcesFor("defence").get("passive:unyielding"), 0.0001D);

        PlayerProfile attacker = new PlayerProfile(UUID.randomUUID());
        attacker.setLevel(31);
        assertEquals(CharacterBuildService.PurchaseResult.UNLOCKED, builds.unlock(attacker, "precision"));
        assertEquals(CharacterBuildService.PurchaseResult.UNLOCKED, builds.unlock(attacker, "trailblazer"));
        assertEquals(CharacterBuildService.PurchaseResult.UNLOCKED, builds.unlock(attacker, "duelist"));
        var offensiveStats = builds.derivedAttributes(attacker);
        assertEquals(1.11D, offensiveStats.value("damage"), 0.0001D);
        assertEquals(0.02D, offensiveStats.sourcesFor("damage").get("passive:measured-strike"), 0.0001D);
    }

    @Test void configuredTreeCanDeclareMultiplePrerequisitesAndEntitlements() {
        org.bukkit.configuration.file.YamlConfiguration yaml =
                new org.bukkit.configuration.file.YamlConfiguration();
        yaml.set("core.progression.build.nodes.pathfinder.prerequisites", java.util.List.of("endurance", "precision"));
        yaml.set("core.progression.build.nodes.pathfinder.cost", 1);
        yaml.set("core.progression.build.nodes.pathfinder.attributes.stamina", 2.0D);
        yaml.set("core.progression.build.nodes.pathfinder.unlocks", java.util.List.of("ability:pathfinder-mark"));
        var catalog = CharacterBuildCatalog.fromConfig(
                yaml.getConfigurationSection("core.progression.build"));
        var configured = new CharacterBuildService(100, 5, catalog);
        PlayerProfile profile = new PlayerProfile(UUID.randomUUID());
        profile.setLevel(16);
        assertEquals(Set.of("endurance", "precision"), configured.missingPrerequisites(profile, "pathfinder"));
        assertEquals(CharacterBuildService.PurchaseResult.UNLOCKED, configured.unlock(profile, "endurance"));
        assertEquals(CharacterBuildService.PurchaseResult.UNLOCKED, configured.unlock(profile, "precision"));
        assertTrue(configured.canUnlock(profile, "pathfinder"));
        assertEquals(CharacterBuildService.PurchaseResult.UNLOCKED, configured.unlock(profile, "pathfinder"));
        assertTrue(configured.hasEntitlement(profile, "ability:pathfinder-mark"));
    }

    @Test void branchingTreeRejectsUnknownPrerequisitesCyclesAndMalformedUnlocks() {
        org.bukkit.configuration.file.YamlConfiguration unknown =
                new org.bukkit.configuration.file.YamlConfiguration();
        unknown.set("core.progression.build.nodes.pathfinder.prerequisites", java.util.List.of("missing_node"));
        assertThrows(IllegalArgumentException.class, () -> CharacterBuildCatalog.fromConfig(
                unknown.getConfigurationSection("core.progression.build")));

        org.bukkit.configuration.file.YamlConfiguration cycle =
                new org.bukkit.configuration.file.YamlConfiguration();
        cycle.set("core.progression.build.nodes.endurance.prerequisite", "fortitude");
        assertThrows(IllegalArgumentException.class, () -> CharacterBuildCatalog.fromConfig(
                cycle.getConfigurationSection("core.progression.build")));

        org.bukkit.configuration.file.YamlConfiguration invalidUnlock =
                new org.bukkit.configuration.file.YamlConfiguration();
        invalidUnlock.set("core.progression.build.nodes.pathfinder.unlocks",
                java.util.List.of("permission:operator"));
        assertThrows(IllegalArgumentException.class, () -> CharacterBuildCatalog.fromConfig(
                invalidUnlock.getConfigurationSection("core.progression.build")));
    }

    @Test void respecRemovesOnlyTreeEntitlementsAndPreservesUnrelatedProgression() {
        PlayerProfile profile = new PlayerProfile(UUID.randomUUID());
        profile.setLevel(21);
        profile.setLongStatistic("skills.mining.experience", 500L);
        profile.setLongStatistic("manual.ability.unlock", 1L);
        builds.unlock(profile, "endurance");
        builds.unlock(profile, "fortitude");
        builds.unlock(profile, "bulwark");
        assertTrue(builds.hasEntitlement(profile, "passive:unyielding"));

        assertEquals(CharacterBuildService.RespecResult.RESET, builds.respec(profile, true));
        assertFalse(builds.hasEntitlement(profile, "passive:unyielding"));
        assertEquals(500L, profile.longStatistic("skills.mining.experience"));
        assertEquals(1L, profile.longStatistic("manual.ability.unlock"));
    }

    @Test void emptyRespecDoesNotIncrementRespecHistory() {
        PlayerProfile profile = new PlayerProfile(UUID.randomUUID());
        assertEquals(CharacterBuildService.RespecResult.CONFIRMATION_REQUIRED,
                builds.respec(profile, false));
        assertEquals(CharacterBuildService.RespecResult.NO_CHANGES, builds.respec(profile, true));
        assertEquals(0L, profile.longStatistic("build.respec-count"));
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

}
