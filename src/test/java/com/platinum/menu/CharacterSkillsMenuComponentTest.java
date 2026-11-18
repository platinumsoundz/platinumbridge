package com.platinum.menu;

import com.platinum.core.profile.PlayerProfile;
import com.platinum.core.profile.SkillDefinition;
import com.platinum.core.profile.SkillProgressionService;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Set;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

class CharacterSkillsMenuComponentTest {

    @Test
    void createsSortedMenuCardsFromConfiguredSkillDefinitions() {
        var service = new SkillProgressionService(List.of(
                SkillDefinition.defaults("mining", 50L, 25L, 100),
                SkillDefinition.defaults("fishing", 40L, 10L, 80)),
                50L, 25L, 100);
        PlayerProfile profile = new PlayerProfile(UUID.randomUUID());
        service.addExperience(profile, "mining", 60L);

        var cards = CharacterSkillsMenuComponent.skills(service, profile);

        assertEquals(List.of("fishing", "mining"), cards.stream()
                .map(CharacterSkillsMenuComponent.SkillCard::id).toList());
        var mining = cards.get(1);
        assertEquals("Mining", mining.displayName());
        assertEquals(2, mining.level());
        assertEquals(60L, mining.totalExperience());
        assertEquals(65L, mining.experienceRemaining());
    }

    @Test
    void detailExposesConfiguredProgressionAndCharacterLinksWithoutMutatingProfile() {
        var service = new SkillProgressionService(List.of(
                new SkillDefinition("mining", "Mining", SkillDefinition.Category.GATHERING,
                        50L, 25L, 100, Set.of("mining_speed"),
                        java.util.Map.of("mining_speed", 0.02D), Set.of("block-break.mining"))),
                50L, 25L, 100);
        PlayerProfile profile = new PlayerProfile(UUID.randomUUID());

        var detail = CharacterSkillsMenuComponent.detail(service, profile, "mining");

        assertEquals("mining", detail.progress().id());
        assertEquals(50L, detail.baseXpPerLevel());
        assertEquals(25L, detail.incrementPerLevel());
        assertEquals(Set.of("mining_speed"), detail.linkedAttributes());
        assertEquals(0.02D, detail.attributeBonusesPerLevel().get("mining_speed"));
        assertEquals(Set.of("block-break.mining"), detail.rewardSourceIds());
        assertEquals(0L, profile.longStatistic("skills.mining.experience"));
    }

    @Test
    void catalogueSlotRoutingMatchesSortedCardsAndRejectsUnusedSlots() {
        var service = new SkillProgressionService(50L, 25L, 100, Set.of("mining", "fishing"));

        assertEquals("fishing", CharacterSkillsMenuComponent.skillAtSlot(service, 10));
        assertEquals("mining", CharacterSkillsMenuComponent.skillAtSlot(service, 11));
        assertNull(CharacterSkillsMenuComponent.skillAtSlot(service, 12));
        assertNull(CharacterSkillsMenuComponent.skillAtSlot(service, 22));
        assertEquals(12, CharacterSkillsMenuComponent.skillSlots().length);

        int[] exposedSlots = CharacterSkillsMenuComponent.skillSlots();
        exposedSlots[0] = 44;
        assertEquals(10, CharacterSkillsMenuComponent.skillSlots()[0]);
    }

    @Test
    void professionCatalogueSlotsAndClickRoutingShareStableOrdering() {
        Set<String> professions = Set.of("miner", "farmer", "fisher");

        assertEquals("farmer", CharacterSkillsMenuComponent.professionAtSlot(professions, 10));
        assertEquals("fisher", CharacterSkillsMenuComponent.professionAtSlot(professions, 11));
        assertEquals("miner", CharacterSkillsMenuComponent.professionAtSlot(professions, 12));
        assertNull(CharacterSkillsMenuComponent.professionAtSlot(professions, 13));
        assertNull(CharacterSkillsMenuComponent.professionAtSlot(professions, 25));
        assertEquals(13, CharacterSkillsMenuComponent.professionSlots().length);

        int[] exposedSlots = CharacterSkillsMenuComponent.professionSlots();
        exposedSlots[0] = 44;
        assertEquals(10, CharacterSkillsMenuComponent.professionSlots()[0]);
    }

    @Test
    void buildNodeSlotsResolveAgainstSortedTreeAndRejectUnusedSlots() {
        var service = new com.platinum.core.profile.CharacterBuildService(100, 5);
        var expected = service.skillTree().values().stream()
                .sorted(java.util.Comparator.comparing(
                        com.platinum.core.profile.CharacterBuildService.Node::id))
                .findFirst().orElseThrow();

        assertEquals(expected.id(),
                CharacterSkillsMenuComponent.buildNodeAtSlot(service, 10).id());
        assertNull(CharacterSkillsMenuComponent.buildNodeAtSlot(service, 18));
        assertEquals(12, CharacterSkillsMenuComponent.buildNodeSlots().length);

        int[] exposedSlots = CharacterSkillsMenuComponent.buildNodeSlots();
        exposedSlots[0] = 44;
        assertEquals(10, CharacterSkillsMenuComponent.buildNodeSlots()[0]);
    }

    @Test
    void specialisationSlotsResolveAgainstSortedChoicesAndRejectUnusedSlots() {
        var service = new com.platinum.core.profile.CharacterBuildService(100, 5);
        var ids = service.specialisations().keySet().stream().sorted().toList();

        assertEquals(ids.get(0), CharacterSkillsMenuComponent.specialisationAtSlot(service, 28));
        assertEquals(ids.get(1), CharacterSkillsMenuComponent.specialisationAtSlot(service, 29));
        assertNull(CharacterSkillsMenuComponent.specialisationAtSlot(service, 27));
        assertNull(CharacterSkillsMenuComponent.specialisationAtSlot(service, 34));
        assertEquals(6, CharacterSkillsMenuComponent.specialisationSlots().length);

        int[] exposedSlots = CharacterSkillsMenuComponent.specialisationSlots();
        exposedSlots[0] = 44;
        assertEquals(28, CharacterSkillsMenuComponent.specialisationSlots()[0]);
    }

    @Test
    void specialisationPresentationIsSortedImmutableAndReadOnly() {
        var service = new com.platinum.core.profile.CharacterBuildService(100, 5);
        PlayerProfile profile = new PlayerProfile(UUID.randomUUID());
        List<String> ids = service.specialisations().keySet().stream().sorted().toList();
        assertTrue(service.selectSpecialisation(profile, ids.get(0)));
        var before = service.snapshot(profile);

        var cards = CharacterSkillsMenuComponent.specialisations(service, profile);

        assertEquals(ids, cards.stream()
                .map(CharacterSkillsMenuComponent.SpecialisationCard::id).toList());
        assertTrue(cards.get(0).selected());
        assertTrue(cards.subList(1, cards.size()).stream()
                .noneMatch(CharacterSkillsMenuComponent.SpecialisationCard::selected));
        assertEquals(service.specialisationBonuses().get(ids.get(0)),
                cards.get(0).attributeBonuses());
        assertEquals(before, service.snapshot(profile));
        assertThrows(UnsupportedOperationException.class,
                () -> cards.get(0).attributeBonuses().put("health", 99.0D));
    }

    @Test
    void professionPresentationIsSortedAndDoesNotMigrateOrChangeActiveJob() {
        var service = new com.platinum.core.profession.ProfessionProgressionService(
                50L, 25L, 100, Set.of("miner", "farmer", "fisher"));
        PlayerProfile profile = new PlayerProfile(UUID.randomUUID());
        profile.setLongStatistic("professions.active-job", 7L);
        long legacySelection = profile.longStatistic("professions.active-job");

        var cards = CharacterSkillsMenuComponent.professions(service, profile);

        assertEquals(List.of("farmer", "fisher", "miner"),
                cards.stream().map(CharacterSkillsMenuComponent.ProfessionCard::id).toList());
        assertEquals(legacySelection, profile.longStatistic("professions.active-job"));
        assertEquals(0L, profile.longStatistic("professions.active-job-id"));
        assertEquals(1, cards.get(0).level());
        assertEquals(0L, cards.get(0).totalExperience());
    }

    @Test
    void buildNodePresentationIsSortedImmutableAndReadOnly() {
        var service = new com.platinum.core.profile.CharacterBuildService(100, 5);
        PlayerProfile profile = new PlayerProfile(UUID.randomUUID());
        var before = service.snapshot(profile);

        var cards = CharacterSkillsMenuComponent.buildNodes(service, profile);

        assertEquals(service.skillTree().keySet().stream().sorted().toList(),
                cards.stream().map(CharacterSkillsMenuComponent.BuildNodeCard::id).toList());
        assertTrue(cards.stream().noneMatch(CharacterSkillsMenuComponent.BuildNodeCard::unlocked));
        assertTrue(cards.stream().allMatch(card -> card.missingPrerequisites().containsAll(
                card.prerequisites()) || card.prerequisites().isEmpty()));
        assertEquals(before, service.snapshot(profile));
        assertThrows(UnsupportedOperationException.class,
                () -> cards.get(0).unlocks().add("unexpected"));
        assertThrows(UnsupportedOperationException.class,
                () -> cards.get(0).attributes().put("health", 99.0D));
    }

    @Test
    void rejectsUnknownSkillDetails() {
        var service = new SkillProgressionService(50L, 25L, 100, Set.of("mining"));
        assertThrows(IllegalArgumentException.class, () ->
                CharacterSkillsMenuComponent.detail(service, new PlayerProfile(UUID.randomUUID()), "alchemy"));
    }
}
