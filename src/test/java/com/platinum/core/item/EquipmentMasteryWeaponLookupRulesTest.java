package com.platinum.core.item;

import org.junit.jupiter.api.Test;

import java.util.Arrays;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;

class EquipmentMasteryWeaponLookupRulesTest {
    @Test
    void findsTheOriginalWeaponInItsCurrentStorageSlot() {
        String weapon = UUID.randomUUID().toString();
        assertEquals(2, EquipmentMasteryWeaponLookupRules.storageSlotForInstance(
                Arrays.asList(null, "not-an-id", weapon, UUID.randomUUID().toString()), weapon));
    }

    @Test
    void returnsNotFoundForMissingOrInvalidWeaponIdentity() {
        String weapon = UUID.randomUUID().toString();
        assertEquals(-1, EquipmentMasteryWeaponLookupRules.storageSlotForInstance(
                List.of(UUID.randomUUID().toString()), weapon));
        assertEquals(-1, EquipmentMasteryWeaponLookupRules.storageSlotForInstance(
                List.of(weapon), "invalid"));
        assertEquals(-1, EquipmentMasteryWeaponLookupRules.storageSlotForInstance(null, weapon));
    }

    @Test
    void doesNotMatchMalformedStoredIdentityValues() {
        String weapon = UUID.randomUUID().toString();
        assertEquals(-1, EquipmentMasteryWeaponLookupRules.storageSlotForInstance(
                Arrays.asList("not-a-uuid", null, "00000000-0000-0000-0000-000000000000"), weapon));
    }
}
