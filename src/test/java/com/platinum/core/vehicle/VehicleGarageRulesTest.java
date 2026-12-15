package com.platinum.core.vehicle;

import org.junit.jupiter.api.Test;

import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

class VehicleGarageRulesTest {
    @Test
    void deploymentRequiresOwnershipRailAndClearSpace() {
        assertTrue(VehicleGarageRules.mayDeploy(true, true, false, true, true));
        assertFalse(VehicleGarageRules.mayDeploy(false, true, false, true, true));
        assertFalse(VehicleGarageRules.mayDeploy(true, false, false, true, true));
        assertFalse(VehicleGarageRules.mayDeploy(true, true, true, true, true));
        assertFalse(VehicleGarageRules.mayDeploy(true, true, false, false, true));
        assertFalse(VehicleGarageRules.mayDeploy(true, true, false, true, false));
    }

    @Test
    void onlyRecordedOwnerCanUseOwnedVehicle() {
        UUID owner = UUID.randomUUID();
        assertTrue(VehicleGarageRules.mayUse(owner, owner, true));
        assertFalse(VehicleGarageRules.mayUse(owner, UUID.randomUUID(), true));
        assertFalse(VehicleGarageRules.mayUse(owner, owner, false));
        assertFalse(VehicleGarageRules.mayUse(null, owner, true));
    }

    @Test
    void recallRequiresSafeLoadedDestinationAndOnlineOwner() {
        assertTrue(VehicleGarageRules.mayRecall(true, true, true, true));
        assertFalse(VehicleGarageRules.mayRecall(false, true, true, true));
        assertFalse(VehicleGarageRules.mayRecall(true, false, true, true));
        assertFalse(VehicleGarageRules.mayRecall(true, true, false, true));
        assertFalse(VehicleGarageRules.mayRecall(true, true, true, false));
    }
    @Test
    void storageRequiresOwnedEmptyNearbyLoadedVehicleInSameWorld() {
        assertTrue(VehicleGarageRules.mayStore(true, true, true, true, true, true, true));
        assertFalse(VehicleGarageRules.mayStore(false, true, true, true, true, true, true));
        assertFalse(VehicleGarageRules.mayStore(true, false, true, true, true, true, true));
        assertFalse(VehicleGarageRules.mayStore(true, true, false, true, true, true, true));
        assertFalse(VehicleGarageRules.mayStore(true, true, true, false, true, true, true));
        assertFalse(VehicleGarageRules.mayStore(true, true, true, true, false, true, true));
        assertFalse(VehicleGarageRules.mayStore(true, true, true, true, true, false, true));
        assertFalse(VehicleGarageRules.mayStore(true, true, true, true, true, true, false));
    }

    @Test
    void chunkReconciliationKeepsOnlyTheExactDeployedVehicle() {
        UUID stored = UUID.randomUUID();
        assertFalse(VehicleGarageRules.shouldRemoveLoadedEntity("deployed", stored, stored));
        assertTrue(VehicleGarageRules.shouldRemoveLoadedEntity("stored", stored, stored));
        assertTrue(VehicleGarageRules.shouldRemoveLoadedEntity("deployed", stored, UUID.randomUUID()));
        assertTrue(VehicleGarageRules.shouldRemoveLoadedEntity("deployed", null, stored));
    }

}
