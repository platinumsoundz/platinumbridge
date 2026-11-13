package com.platinum.core.adventure;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class CompanionAcquisitionRulesTest {
    @Test
    void initialCatalogueContainsOnlyTheFourApprovedFamilies() {
        assertEquals(4, CompanionCatalogue.entries().size());
        assertEquals(CompanionCatalogueEntry.Family.PROTECTOR,
                CompanionCatalogue.find("wolf").orElseThrow().family());
        assertEquals(CompanionCatalogueEntry.Family.PET,
                CompanionCatalogue.find("cat").orElseThrow().family());
        assertEquals(CompanionCatalogueEntry.Family.MOUNT,
                CompanionCatalogue.find("horse").orElseThrow().family());
        assertEquals(CompanionCatalogueEntry.Family.SCOUT,
                CompanionCatalogue.find("parrot").orElseThrow().family());
        assertFalse(CompanionAcquisitionRules.mayAcquireByCreatureCapture());
    }

    @Test
    void nonMarketplaceAcquisitionRequiresApprovedSourceAndFreeOfPaymentSideEffects() {
        CompanionCatalogueEntry wolf = CompanionCatalogue.find("wolf").orElseThrow();
        assertEquals(CompanionAcquisitionRules.Decision.ALLOW,
                CompanionAcquisitionRules.evaluate(wolf, CompanionAcquisitionSource.RESCUE,
                        0, false, 3, 0L, false));
        assertEquals(CompanionAcquisitionRules.Decision.SOURCE_NOT_ALLOWED,
                CompanionAcquisitionRules.evaluate(wolf, CompanionAcquisitionSource.EXPLORATION,
                        0, false, 3, 0L, false));
        assertEquals(CompanionAcquisitionRules.Decision.INVALID_PAYMENT_STATE,
                CompanionAcquisitionRules.evaluate(wolf, CompanionAcquisitionSource.RESCUE,
                        0, false, 3, 0L, true));
    }

    @Test
    void marketplaceIsBlockedUntilPriceAndPaymentAreExplicitlyConfigured() {
        CompanionCatalogueEntry wolf = CompanionCatalogue.find("wolf").orElseThrow();
        assertEquals(CompanionAcquisitionRules.Decision.MARKETPLACE_PRICE_UNSET,
                CompanionAcquisitionRules.evaluate(wolf, CompanionAcquisitionSource.MARKETPLACE,
                        0, false, 3, 10_000L, false));
        assertEquals(CompanionAcquisitionRules.Decision.ROSTER_FULL,
                CompanionAcquisitionRules.evaluate(wolf, CompanionAcquisitionSource.RESCUE,
                        3, false, 3, 0L, false));
        assertEquals(CompanionAcquisitionRules.Decision.ALREADY_OWNED,
                CompanionAcquisitionRules.evaluate(wolf, CompanionAcquisitionSource.RESCUE,
                        0, true, 3, 0L, false));
    }
}
