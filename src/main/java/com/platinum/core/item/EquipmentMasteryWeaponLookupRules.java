package com.platinum.core.item;

import java.util.List;
import java.util.UUID;

/** Safe lookup policy for the original ranged weapon after it leaves the player's hands. */
public final class EquipmentMasteryWeaponLookupRules {
    private EquipmentMasteryWeaponLookupRules() { }

    public static int storageSlotForInstance(List<String> instanceIds, String requestedInstanceId) {
        if (instanceIds == null || !isUuid(requestedInstanceId)) return -1;
        for (int slot = 0; slot < instanceIds.size(); slot++) {
            if (requestedInstanceId.equals(instanceIds.get(slot))) return slot;
        }
        return -1;
    }

    private static boolean isUuid(String value) {
        if (value == null || value.length() != 36) return false;
        try {
            return UUID.fromString(value).toString().equalsIgnoreCase(value);
        } catch (IllegalArgumentException invalid) {
            return false;
        }
    }
}
