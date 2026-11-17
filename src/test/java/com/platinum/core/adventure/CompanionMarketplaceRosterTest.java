package com.platinum.core.adventure;

import com.platinum.core.profile.PlayerProfile;
import org.junit.jupiter.api.Test;

import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

class CompanionMarketplaceRosterTest {
    @Test
    void storesPurchaseIdentityAndStableOwnershipWithoutSpawningAnEntity() {
        PlayerProfile profile = new PlayerProfile(UUID.randomUUID());
        CompanionCatalogueEntry entry = CompanionCatalogue.find("wolf").orElseThrow().withMarketplacePrice(250L);
        UUID purchaseId = UUID.randomUUID();

        var owned = CompanionRoster.registerMarketplaceOwned(profile, entry, purchaseId);

        assertEquals("marketplace", owned.metadata().get(CompanionRoster.ACQUISITION_SOURCE));
        assertEquals(purchaseId.toString(), owned.metadata().get("purchase-id"));
        assertEquals("stabled", owned.metadata().get(CompanionRoster.STATE));
        assertTrue(CompanionRoster.findByCatalogueId(profile, "wolf").isPresent());
        assertFalse(owned.metadata().containsKey(CompanionRoster.ENTITY_UUID));
    }

    @Test
    void refusesUnpricedAndDuplicateMarketplaceGrants() {
        PlayerProfile profile = new PlayerProfile(UUID.randomUUID());
        CompanionCatalogueEntry unpriced = CompanionCatalogue.find("cat").orElseThrow();
        assertThrows(IllegalStateException.class, () ->
                CompanionRoster.registerMarketplaceOwned(profile, unpriced, UUID.randomUUID()));

        CompanionCatalogueEntry priced = unpriced.withMarketplacePrice(100L);
        UUID purchase = UUID.randomUUID();
        CompanionRoster.registerMarketplaceOwned(profile, priced, purchase);
        assertThrows(IllegalStateException.class, () ->
                CompanionRoster.registerMarketplaceOwned(profile, priced, purchase));
    }
}
