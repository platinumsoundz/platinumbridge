package com.platinum.core.property;

import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class PropertyUnclaimConfirmationRulesTest {

    private static PropertyService.Claim claim(String key, boolean unavailable) {
        return new PropertyService.Claim(key, UUID.randomUUID(), null, null, null, null,
                "world", 2, -3, List.of(), "Home", unavailable);
    }

    @Test
    void onlyTheExactAvailableClaimCanBeConfirmed() {
        var current = claim("world_2_-3", false);

        assertTrue(PropertyUnclaimConfirmationRules.matches("world_2_-3", current));
        assertFalse(PropertyUnclaimConfirmationRules.matches("world_2_-4", current));
        assertFalse(PropertyUnclaimConfirmationRules.matches(" ", current));
        assertFalse(PropertyUnclaimConfirmationRules.matches(null, current));
    }

    @Test
    void missingOrUnavailableClaimsCannotBeConfirmed() {
        assertFalse(PropertyUnclaimConfirmationRules.matches("world_2_-3", null));
        assertFalse(PropertyUnclaimConfirmationRules.matches("world_2_-3", claim("world_2_-3", true)));
    }
}
