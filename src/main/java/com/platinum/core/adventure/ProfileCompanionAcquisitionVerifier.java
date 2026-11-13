package com.platinum.core.adventure;

import com.platinum.core.profile.PlayerProfile;

import java.util.Objects;
import java.util.Set;

/**
 * Verifies acquisition routes against the existing authoritative profile flags.
 * Recruitment, rescue and event grants require a separately trusted evidence adapter.
 */
public final class ProfileCompanionAcquisitionVerifier implements CompanionAcquisitionVerifier {
    @FunctionalInterface
    public interface SpecialEvidenceVerifier {
        boolean verify(PlayerProfile owner, CompanionCatalogueEntry entry,
                       CompanionAcquisitionEvidence evidence);
    }

    private static final Set<String> ACHIEVEMENTS = Set.of(
            "first_quest", "first_friend", "party_founder", "guild_founder",
            "property_owner", "decorator", "challenge_first");
    private static final Set<String> QUESTS = Set.of(
            "gather_wood", "monster_hunter", "angler", "mine_ore", "craft_item",
            "explore_biome", "complete_dungeon", "event_participant", "interact_npc",
            "survive_night", "archaeology", "treasure_hunter", "deliver_item");

    private final SpecialEvidenceVerifier specialEvidence;

    public ProfileCompanionAcquisitionVerifier(SpecialEvidenceVerifier specialEvidence) {
        this.specialEvidence = Objects.requireNonNull(specialEvidence, "specialEvidence");
    }

    @Override
    public boolean verify(PlayerProfile owner, CompanionCatalogueEntry entry,
                          CompanionAcquisitionEvidence evidence) {
        Objects.requireNonNull(owner, "owner");
        Objects.requireNonNull(entry, "entry");
        Objects.requireNonNull(evidence, "evidence");
        String reference = evidence.referenceId();
        return switch (evidence.source()) {
            case ACHIEVEMENT -> ACHIEVEMENTS.contains(reference)
                    && evidence.evidenceId().equals(reference)
                    && owner.longStatistic("achievements." + reference) == 1L;
            case QUEST -> QUESTS.contains(reference)
                    && evidence.evidenceId().equals(reference)
                    && owner.longStatistic("quests." + reference + ".completed") == 1L;
            case EXPLORATION -> reference.matches("[a-z0-9_]{1,48}")
                    && evidence.evidenceId().equals(reference)
                    && owner.longStatistic("adventure.biomes." + reference) == 1L;
            case EVENT -> "event_participant".equals(reference)
                    && evidence.evidenceId().equals(reference)
                    && (owner.longStatistic("quests.event_participant.completed") == 1L
                    || owner.longStatistic("challenges.weekly_event.completed") == 1L);
            case RECRUITMENT, RESCUE -> specialEvidence.verify(owner, entry, evidence);
            case MARKETPLACE -> false;
        };
    }
}
