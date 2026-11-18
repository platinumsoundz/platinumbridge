package com.platinum.menu;

import java.util.UUID;

/** Guards settlement confirmations against membership changing while a menu is open. */
final class CommunitySettlementConfirmationRules {
    private CommunitySettlementConfirmationRules() { }

    static boolean matches(String type, UUID expectedId, UUID currentTownId, UUID currentNationId) {
        if (expectedId == null) return false;
        return switch (type == null ? "" : type) {
            case "town" -> expectedId.equals(currentTownId);
            case "nation" -> expectedId.equals(currentNationId);
            default -> false;
        };
    }
}
