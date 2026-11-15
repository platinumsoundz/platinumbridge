package com.platinum.core.adventure;

import com.platinum.core.profile.PlayerProfile;
import org.junit.jupiter.api.Test;

import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

class ProfileCompanionAcquisitionVerifierTest {
    @Test
    void verifiesOnlyCompletedAchievementQuestAndExplorationEvidence() {
        PlayerProfile profile = new PlayerProfile(UUID.randomUUID());
        var verifier = new ProfileCompanionAcquisitionVerifier((owner, entry, evidence) -> false);
        var wolf = CompanionCatalogue.find("wolf").orElseThrow();

        profile.setLongStatistic("achievements.first_quest", 1L);
        assertTrue(verifier.verify(profile, wolf, evidence(CompanionAcquisitionSource.ACHIEVEMENT,
                "first_quest", "first_quest")));
        assertFalse(verifier.verify(profile, wolf, evidence(CompanionAcquisitionSource.ACHIEVEMENT,
                "guild_founder", "guild_founder")));

        profile.setLongStatistic("quests.complete_dungeon.completed", 1L);
        assertTrue(verifier.verify(profile, wolf, evidence(CompanionAcquisitionSource.QUEST,
                "complete_dungeon", "complete_dungeon")));

        profile.setLongStatistic("adventure.biomes.deep_dark", 1L);
        assertTrue(verifier.verify(profile, wolf, evidence(CompanionAcquisitionSource.EXPLORATION,
                "deep_dark", "deep_dark")));
        assertThrows(IllegalArgumentException.class, () -> evidence(
                CompanionAcquisitionSource.EXPLORATION, "../deep_dark", "../deep_dark"));
    }

    @Test
    void verifiesEventParticipationAndDelegatesRescueProof() {
        PlayerProfile profile = new PlayerProfile(UUID.randomUUID());
        var wolf = CompanionCatalogue.find("wolf").orElseThrow();
        var authority = new CompanionAcquisitionEvidenceAuthority(ignored -> { });
        var verifier = new ProfileCompanionAcquisitionVerifier(authority::verify);
        var event = evidence(CompanionAcquisitionSource.EVENT, "event_participant", "event_participant");

        assertFalse(verifier.verify(profile, wolf, event));
        profile.setLongStatistic("quests.event_participant.completed", 1L);
        assertTrue(verifier.verify(profile, wolf, event));

        var rescue = evidence(CompanionAcquisitionSource.RESCUE, "rescue-9", "npc-9:wolf");
        assertFalse(verifier.verify(profile, wolf, rescue));
        assertTrue(authority.issue(profile, rescue));
        assertTrue(verifier.verify(profile, wolf, rescue));
    }

    private static CompanionAcquisitionEvidence evidence(
            CompanionAcquisitionSource source, String evidenceId, String referenceId) {
        return new CompanionAcquisitionEvidence(source, evidenceId, referenceId, 1_800_000_000_000L);
    }
}
