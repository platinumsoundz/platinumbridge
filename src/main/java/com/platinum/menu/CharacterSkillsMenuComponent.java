package com.platinum.menu;

import com.platinum.core.profile.CharacterBuildService;
import com.platinum.core.profile.PlayerProfile;
import com.platinum.core.profile.SkillDefinition;
import com.platinum.core.profile.SkillProgressionService;
import com.platinum.core.profession.ProfessionProgressionService;

import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

/**
 * Presentation model boundary for the combined Character & Skills experience.
 *
 * <p>This component translates authoritative progression services into immutable
 * menu-ready snapshots. It does not mutate profiles, award XP, or decide unlocks;
 * progression and persistence remain owned by the core services.</p>
 */
public final class CharacterSkillsMenuComponent {

    private static final int[] SKILL_SLOTS = {10, 11, 12, 13, 14, 15, 16, 19, 20, 21, 23, 24};
    private static final int[] PROFESSION_SLOTS = {10, 11, 12, 13, 14, 15, 16, 19, 20, 21, 23, 24, 26};
    private static final int[] BUILD_NODE_SLOTS = {10, 11, 12, 13, 14, 15, 16, 17, 19, 20, 21, 22};
    private static final int[] SPECIALISATION_SLOTS = {28, 29, 30, 31, 32, 33};

    private CharacterSkillsMenuComponent() { }

    /** Returns a defensive copy of the inventory slots used by the skill catalogue. */
    public static int[] skillSlots() {
        return SKILL_SLOTS.clone();
    }

    /** Resolves a clicked catalogue slot using the same stable ordering as the rendered cards. */
    public static String skillAtSlot(SkillProgressionService service, int slot) {
        Objects.requireNonNull(service, "service");
        for (int index = 0; index < SKILL_SLOTS.length; index++) {
            if (SKILL_SLOTS[index] != slot) continue;
            List<String> ids = service.skills().stream().sorted().toList();
            return index < ids.size() ? ids.get(index) : null;
        }
        return null;
    }

    /** Returns a defensive copy of the profession catalogue slots. */
    public static int[] professionSlots() {
        return PROFESSION_SLOTS.clone();
    }

    /** Resolves a profession click using the same stable ordering as the rendered cards. */
    public static String professionAtSlot(Set<String> professions, int slot) {
        Objects.requireNonNull(professions, "professions");
        for (int index = 0; index < PROFESSION_SLOTS.length; index++) {
            if (PROFESSION_SLOTS[index] != slot) continue;
            List<String> ids = professions.stream().sorted().toList();
            return index < ids.size() ? ids.get(index) : null;
        }
        return null;
    }

    /** Returns a defensive copy of the character-build node slots. */
    public static int[] buildNodeSlots() {
        return BUILD_NODE_SLOTS.clone();
    }

    /** Resolves a build-node click using the same stable ordering as the rendered tree. */
    public static CharacterBuildService.Node buildNodeAtSlot(CharacterBuildService service, int slot) {
        Objects.requireNonNull(service, "service");
        for (int index = 0; index < BUILD_NODE_SLOTS.length; index++) {
            if (BUILD_NODE_SLOTS[index] != slot) continue;
            List<CharacterBuildService.Node> nodes = service.skillTree().values().stream()
                    .sorted(java.util.Comparator.comparing(CharacterBuildService.Node::id)).toList();
            return index < nodes.size() ? nodes.get(index) : null;
        }
        return null;
    }

    /** Returns a defensive copy of the character specialisation slots. */
    public static int[] specialisationSlots() {
        return SPECIALISATION_SLOTS.clone();
    }

    /** Resolves a specialisation click using the same stable ordering as the rendered choices. */
    public static String specialisationAtSlot(CharacterBuildService service, int slot) {
        Objects.requireNonNull(service, "service");
        for (int index = 0; index < SPECIALISATION_SLOTS.length; index++) {
            if (SPECIALISATION_SLOTS[index] != slot) continue;
            List<String> ids = service.specialisations().keySet().stream().sorted().toList();
            return index < ids.size() ? ids.get(index) : null;
        }
        return null;
    }

    /**
     * Creates immutable, sorted build-node presentation snapshots.
     * This read-only projection never unlocks nodes or changes profile state.
     */
    public static List<BuildNodeCard> buildNodes(CharacterBuildService service, PlayerProfile profile) {
        Objects.requireNonNull(service, "service");
        Objects.requireNonNull(profile, "profile");
        return service.skillTree().values().stream()
                .sorted(java.util.Comparator.comparing(CharacterBuildService.Node::id))
                .map(node -> new BuildNodeCard(node.id(), node.cost(), node.prerequisites(),
                        service.missingPrerequisites(profile, node.id()), node.attributes(),
                        node.unlocks(), service.isUnlocked(profile, node.id()),
                        service.canUnlock(profile, node.id())))
                .toList();
    }

    /** Creates immutable, sorted specialisation cards without changing the selected build. */
    public static List<SpecialisationCard> specialisations(CharacterBuildService service, PlayerProfile profile) {
        Objects.requireNonNull(service, "service");
        Objects.requireNonNull(profile, "profile");
        String selected = service.specialisation(profile);
        return service.specialisations().keySet().stream().sorted().map(id ->
                new SpecialisationCard(id, selected.equals(id),
                        service.specialisationBonuses().getOrDefault(id, Map.of()))).toList();
    }

    /** Creates immutable, sorted profession progression cards without changing the active-job selection. */
    public static List<ProfessionCard> professions(ProfessionProgressionService service, PlayerProfile profile) {
        Objects.requireNonNull(service, "service");
        Objects.requireNonNull(profile, "profile");
        return service.professions().stream().sorted().map(id -> {
            ProfessionProgressionService.Snapshot progress = service.snapshot(profile, id);
            return new ProfessionCard(id, progress.level(), progress.totalExperience(),
                    progress.percentComplete(), progress.experienceRemaining(),
                    progress.maximumLevelReached());
        }).toList();
    }

    public static List<SkillCard> skills(SkillProgressionService service, PlayerProfile profile) {
        Objects.requireNonNull(service, "service");
        Objects.requireNonNull(profile, "profile");
        return service.skills().stream().sorted().map(id -> card(service, profile, id)).toList();
    }

    public static SkillDetail detail(SkillProgressionService service, PlayerProfile profile, String skillId) {
        Objects.requireNonNull(service, "service");
        Objects.requireNonNull(profile, "profile");
        if (!service.contains(skillId)) throw new IllegalArgumentException("Unknown skill: " + skillId);
        SkillDefinition definition = service.definition(skillId);
        return new SkillDetail(card(service, profile, definition.id()),
                definition.baseXpPerLevel(), definition.incrementPerLevel(), definition.maximumLevel(),
                definition.linkedAttributes(), definition.attributeBonusesPerLevel(), definition.rewardSourceIds());
    }

    private static SkillCard card(SkillProgressionService service, PlayerProfile profile, String skillId) {
        SkillDefinition definition = service.definition(skillId);
        SkillProgressionService.SkillSnapshot progress = service.snapshot(profile, skillId);
        return new SkillCard(definition.id(), definition.displayName(), definition.category(),
                progress.level(), progress.totalExperience(), progress.percentComplete(),
                progress.experienceRemaining(), progress.maximumLevelReached());
    }

    public record SpecialisationCard(String id, boolean selected, Map<String, Double> attributeBonuses) {
        public SpecialisationCard {
            Objects.requireNonNull(id, "id");
            attributeBonuses = Map.copyOf(attributeBonuses);
        }
    }

    public record ProfessionCard(String id, int level, long totalExperience, double percentComplete,
                                 long experienceRemaining, boolean maximumLevelReached) { }

    public record BuildNodeCard(String id, int cost, Set<String> prerequisites,
                                Set<String> missingPrerequisites, Map<String, Double> attributes,
                                Set<String> unlocks, boolean unlocked, boolean canUnlock) {
        public BuildNodeCard {
            Objects.requireNonNull(id, "id");
            prerequisites = Set.copyOf(prerequisites);
            missingPrerequisites = Set.copyOf(missingPrerequisites);
            attributes = Map.copyOf(attributes);
            unlocks = Set.copyOf(unlocks);
        }
    }

    public record SkillCard(String id, String displayName, SkillDefinition.Category category,
                            int level, long totalExperience, double percentComplete,
                            long experienceRemaining, boolean maximumLevelReached) { }

    public record SkillDetail(SkillCard progress, long baseXpPerLevel, long incrementPerLevel,
                              int maximumLevel, Set<String> linkedAttributes,
                              Map<String, Double> attributeBonusesPerLevel, Set<String> rewardSourceIds) {
        public SkillDetail {
            Objects.requireNonNull(progress, "progress");
            linkedAttributes = Set.copyOf(linkedAttributes);
            attributeBonusesPerLevel = Map.copyOf(attributeBonusesPerLevel);
            rewardSourceIds = Set.copyOf(rewardSourceIds);
        }
    }
}
