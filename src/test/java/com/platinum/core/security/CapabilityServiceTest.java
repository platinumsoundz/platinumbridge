package com.platinum.core.security;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class CapabilityServiceTest {
    @Test
    void standardCapabilitiesMapToExistingPermissionNodes() {
        CapabilityService service = CapabilityService.standard();
        assertEquals("platinum.admin", service.find("admin.modules").permission());
        assertEquals("platinum.developer", service.find("developer.diagnostics").permission());
        assertTrue(service.allows("admin.config", "platinum.admin"::equals));
        assertFalse(service.allows("admin.config", "platinum.developer"::equals));
    }

    @Test
    void unknownCapabilitiesFailClosed() {
        CapabilityService service = CapabilityService.standard();
        assertFalse(service.allows("admin.unknown", permission -> true));
        assertNull(service.find("admin.unknown"));
    }

    @Test
    void duplicateCapabilitiesAreRejected() {
        CapabilityService service = new CapabilityService();
        service.register(new CapabilityService.Capability("test.read", "platinum.admin", "Read."));
        assertThrows(IllegalArgumentException.class, () -> service.register(
                new CapabilityService.Capability("test.read", "platinum.developer", "Duplicate.")));
    }
}
