package com.platinum.core.vehicle;

import com.platinum.core.content.ContentId;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class VehicleRegistryTest {
    @Test
    void builtInRegistryExposesOnlyTheSupportedStarterVehicle() {
        VehicleRegistry registry = VehicleRegistry.builtIn();
        VehicleDefinition starter = registry.require(ContentId.parse("platinum:vehicle/starter_minecart"));

        assertEquals("MINECART", starter.entityType());
        assertTrue(starter.railBound());
        assertEquals(1, starter.passengerLimit());
        assertEquals(1, registry.all().size());
    }

    @Test
    void registryRejectsDuplicateContentIds() {
        VehicleDefinition first = new VehicleDefinition(
                ContentId.parse("platinum:vehicle/test"), "MINECART", true, 1, "Test Cart");
        VehicleDefinition duplicate = new VehicleDefinition(
                ContentId.parse("platinum:vehicle/test"), "BOAT", false, 2, "Test Boat");

        assertThrows(IllegalArgumentException.class,
                () -> new VehicleRegistry(List.of(first, duplicate)));
    }

    @Test
    void definitionRejectsUnsafeEntityTypesAndPassengerLimits() {
        ContentId id = ContentId.parse("platinum:vehicle/test");
        assertThrows(IllegalArgumentException.class,
                () -> new VehicleDefinition(id, "MINECART;COMMAND", true, 1, "Test Cart"));
        assertThrows(IllegalArgumentException.class,
                () -> new VehicleDefinition(id, "MINECART", true, 0, "Test Cart"));
    }

    @Test
    void definitionRejectsContentIdsOutsideTheVehicleNamespace() {
        assertThrows(IllegalArgumentException.class,
                () -> new VehicleDefinition(ContentId.parse("platinum:item/test"),
                        "MINECART", true, 1, "Test Cart"));
    }

    @Test
    void unknownVehicleTypesCannotBeSpawned() {
        assertThrows(IllegalArgumentException.class,
                () -> VehicleRegistry.builtIn().require(ContentId.parse("platinum:vehicle/unknown")));
    }
}
