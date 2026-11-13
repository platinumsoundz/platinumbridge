package com.platinum.core.adventure;

import com.platinum.core.profile.PlayerProfile;
import org.junit.jupiter.api.Test;

import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

class CompanionRosterAcquisitionTest {
    @Test
    void rescueAcquisitionCreatesOwnedStabledRecordWithoutCapturingAnEntity() {
        PlayerProfile profile = new PlayerProfile(UUID.randomUUID());
        CompanionCatalogueEntry wolf = CompanionCatalogue.find("wolf").orElseThrow();

        var instance = CompanionRoster.registerOwned(profile, wolf, CompanionAcquisitionSource.RESCUE);

        assertEquals("stabled", instance.metadata().get(CompanionRoster.STATE));
        assertEquals("wolf", instance.metadata().get(CompanionRoster.CATALOGUE_ID));
        assertEquals("rescue", instance.metadata().get(CompanionRoster.ACQUISITION_SOURCE));
        assertFalse(instance.metadata().containsKey(CompanionRoster.ENTITY_UUID));
        assertTrue(CompanionRoster.findByCatalogueId(profile, "wolf").isPresent());
        assertEquals(0, CompanionRoster.activeCount(profile));
    }

    @Test
    void rejectsDuplicateCatalogueOwnershipAndMarketplaceWithoutPurchaseCoordinator() {
        PlayerProfile profile = new PlayerProfile(UUID.randomUUID());
        CompanionCatalogueEntry cat = CompanionCatalogue.find("cat").orElseThrow();
        CompanionRoster.registerOwned(profile, cat, CompanionAcquisitionSource.RESCUE);

        assertThrows(IllegalStateException.class, () ->
                CompanionRoster.registerOwned(profile, cat, CompanionAcquisitionSource.EXPLORATION));
        assertThrows(IllegalStateException.class, () ->
                CompanionRoster.registerOwned(profile, CompanionCatalogue.find("wolf").orElseThrow(),
                        CompanionAcquisitionSource.MARKETPLACE));
    }
}
