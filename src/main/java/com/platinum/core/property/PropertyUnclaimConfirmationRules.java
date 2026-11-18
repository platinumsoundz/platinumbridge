package com.platinum.core.property;

/** Identity checks for destructive property-unclaim confirmation. */
public final class PropertyUnclaimConfirmationRules {

    private PropertyUnclaimConfirmationRules() { }

    public static boolean matches(String expectedClaimKey, PropertyService.Claim currentClaim) {
        return expectedClaimKey != null && !expectedClaimKey.isBlank()
                && currentClaim != null && !currentClaim.unavailable()
                && expectedClaimKey.equals(currentClaim.key());
    }
}
