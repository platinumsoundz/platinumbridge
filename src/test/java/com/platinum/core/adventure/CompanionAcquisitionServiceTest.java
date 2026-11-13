package com.platinum.core.adventure;

import com.platinum.core.profile.PlayerProfile;
import org.junit.jupiter.api.Test;

import java.util.UUID;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.*;

class CompanionAcquisitionServiceTest {
    private static CompanionAcquisitionEvidence evidence(String id) {
        return new CompanionAcquisitionEvidence(
                CompanionAcquisitionSource.RESCUE, id, "rescue-npc-01", 1_800_000_000_000L);
    }

    @Test
    void requiresAuthoritativeEvidenceAndGrantsOnlyOnce() {
        PlayerProfile profile = new PlayerProfile(UUID.randomUUID());
        CompanionCatalogueEntry wolf = CompanionCatalogue.find("wolf").orElseThrow();
        AtomicInteger saves = new AtomicInteger();
        CompanionAcquisitionService service = new CompanionAcquisitionService(
                (owner, entry, proof) -> "rescue-claim-42".equals(proof.evidenceId()),
                ignored -> saves.incrementAndGet());

        assertEquals(CompanionAcquisitionService.Result.INVALID_EVIDENCE,
                service.grant(profile, wolf, evidence("forged-claim")));
        assertTrue(profile.contentInstances().isEmpty());

        assertEquals(CompanionAcquisitionService.Result.GRANTED,
                service.grant(profile, wolf, evidence("rescue-claim-42")));
        assertEquals(CompanionAcquisitionService.Result.ALREADY_GRANTED,
                service.grant(profile, wolf, evidence("rescue-claim-42")));
        assertEquals(1, saves.get());
        assertEquals(1, CompanionRoster.list(profile).size());
    }

    @Test
    void rollsBackOwnershipWhenProfileSaveFails() {
        PlayerProfile profile = new PlayerProfile(UUID.randomUUID());
        CompanionCatalogueEntry cat = CompanionCatalogue.find("cat").orElseThrow();
        CompanionAcquisitionService service = new CompanionAcquisitionService(
                (owner, entry, proof) -> true,
                ignored -> { throw new IllegalStateException("storage unavailable"); });

        assertEquals(CompanionAcquisitionService.Result.SAVE_FAILED,
                service.grant(profile, cat, evidence("quest-reward-7")));
        assertTrue(profile.contentInstances().isEmpty());
        assertEquals(0L, profile.longStatistic(
                "adventure.companions.claim." + claimHash("RESCUE:quest-reward-7")));
    }

    @Test
    void rejectsMarketplaceEvidenceAtConstruction() {
        assertThrows(IllegalArgumentException.class, () -> new CompanionAcquisitionEvidence(
                CompanionAcquisitionSource.MARKETPLACE, "purchase-1", "order-1", 1L));
    }

    private static String claimHash(String value) {
        try {
            byte[] digest = java.security.MessageDigest.getInstance("SHA-256")
                    .digest(value.getBytes(java.nio.charset.StandardCharsets.UTF_8));
            return java.util.HexFormat.of().formatHex(digest, 0, 16);
        } catch (java.security.NoSuchAlgorithmException impossible) {
            throw new AssertionError(impossible);
        }
    }
}
