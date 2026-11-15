package com.platinum.core.adventure;

import org.junit.jupiter.api.Test;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

class CompanionRecoverySnapshotMetadataTest {
    @Test
    void legacyMetadataUsesSafeDefaultHealthAndEmptyItemPayloads() {
        CompanionRecoverySnapshot snapshot = CompanionRecoverySnapshot.fromMetadata(Map.of());
        assertEquals(0.5D, snapshot.healthFraction());
        assertEquals("", snapshot.equipmentData());
        assertEquals("", snapshot.inventoryData());
    }

    @Test
    void rejectsMalformedOrOutOfRangeStoredHealth() {
        assertThrows(IllegalArgumentException.class, () -> CompanionRecoverySnapshot.fromMetadata(
                Map.of(CompanionRecoverySnapshot.HEALTH_KEY, "not-a-number")));
        assertThrows(IllegalArgumentException.class, () -> CompanionRecoverySnapshot.fromMetadata(
                Map.of(CompanionRecoverySnapshot.HEALTH_KEY, "NaN")));
        assertThrows(IllegalArgumentException.class, () -> CompanionRecoverySnapshot.fromMetadata(
                Map.of(CompanionRecoverySnapshot.HEALTH_KEY, "1.01")));
        assertThrows(IllegalArgumentException.class, () -> CompanionRecoverySnapshot.fromMetadata(
                Map.of(CompanionRecoverySnapshot.HEALTH_KEY, "0.0")));
    }

    @Test
    void rejectsOversizedEncodedItemPayloadsBeforeDecode() {
        String oversized = "A".repeat(100_001);
        assertThrows(IllegalArgumentException.class, () -> CompanionRecoverySnapshot.fromMetadata(
                Map.of(CompanionRecoverySnapshot.EQUIPMENT_KEY, oversized)));
    }
}
