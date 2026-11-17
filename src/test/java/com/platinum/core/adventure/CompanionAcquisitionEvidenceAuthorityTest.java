package com.platinum.core.adventure;

import com.platinum.core.profile.PlayerProfile;
import org.junit.jupiter.api.Test;

import java.util.UUID;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.*;

class CompanionAcquisitionEvidenceAuthorityTest {
    @Test
    void recordsDurableRescueProofOnlyOnce() {
        PlayerProfile profile = new PlayerProfile(UUID.randomUUID());
        AtomicInteger saves = new AtomicInteger();
        CompanionAcquisitionEvidenceAuthority authority =
                new CompanionAcquisitionEvidenceAuthority(ignored -> saves.incrementAndGet());
        var evidence = new CompanionAcquisitionEvidence(
                CompanionAcquisitionSource.RESCUE, "opaque-encounter-token", "rescue:r:encounter-42:wolf", 1_800_000_000_000L);

        assertTrue(authority.issue(profile, evidence));
        assertTrue(authority.issue(profile, evidence));
        assertTrue(authority.verify(profile, CompanionCatalogue.find("wolf").orElseThrow(), evidence));
        assertFalse(authority.verify(profile, CompanionCatalogue.find("cat").orElseThrow(), evidence));
        assertEquals(1, saves.get());
    }

    @Test
    void failedEvidenceSaveRollsBackTheGrant() {
        PlayerProfile profile = new PlayerProfile(UUID.randomUUID());
        CompanionAcquisitionEvidenceAuthority authority =
                new CompanionAcquisitionEvidenceAuthority(ignored -> {
                    throw new IllegalStateException("save unavailable");
                });
        var evidence = new CompanionAcquisitionEvidence(
                CompanionAcquisitionSource.RECRUITMENT, "npc-recruit:guide-4:wolf", "guild-guide-1", 1_800_000_000_000L);

        assertFalse(authority.issue(profile, evidence));
        assertFalse(authority.verify(profile, CompanionCatalogue.find("wolf").orElseThrow(), evidence));
    }

    @Test
    void recruitmentProofCannotBeReplayedAcrossFamilies() {
        PlayerProfile profile = new PlayerProfile(UUID.randomUUID());
        CompanionAcquisitionEvidenceAuthority authority =
                new CompanionAcquisitionEvidenceAuthority(ignored -> { });
        var evidence = new CompanionAcquisitionEvidence(
                CompanionAcquisitionSource.RECRUITMENT,
                "npc-recruit:guide-4:wolf", "guide-4", 1_800_000_000_000L);

        assertTrue(authority.issue(profile, evidence));
        assertTrue(authority.verify(profile, CompanionCatalogue.find("wolf").orElseThrow(), evidence));
        assertFalse(authority.verify(profile, CompanionCatalogue.find("cat").orElseThrow(), evidence));
    }

    @Test
    void refusesNonRecruitmentAndNonRescueSources() {
        PlayerProfile profile = new PlayerProfile(UUID.randomUUID());
        CompanionAcquisitionEvidenceAuthority authority =
                new CompanionAcquisitionEvidenceAuthority(ignored -> { });
        var evidence = new CompanionAcquisitionEvidence(
                CompanionAcquisitionSource.QUEST, "quest-1", "gather_wood", 1_800_000_000_000L);

        assertFalse(authority.issue(profile, evidence));
    }
}
