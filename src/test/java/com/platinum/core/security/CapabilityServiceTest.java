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
    void moderatorReportAccessDoesNotImplyAdministratorOrDeveloperAccess() {
        CapabilityService service = CapabilityService.standard();
        assertEquals("platinum.moderator.reports", service.find("moderator.reports.review").permission());
        assertTrue(service.allows("moderator.reports.review", "platinum.moderator.reports"::equals));
        assertFalse(service.allows("admin.panel", "platinum.moderator.reports"::equals));
        assertFalse(service.allows("developer.spawn.edit", "platinum.moderator.reports"::equals));
        assertEquals("platinum.moderator.warn", service.find("moderator.players.warn").permission());
        assertEquals("platinum.moderator.mute", service.find("moderator.players.mute").permission());
        assertEquals("platinum.moderator.kick", service.find("moderator.players.kick").permission());
        assertEquals("platinum.moderator.tempban", service.find("moderator.players.tempban").permission());
        assertFalse(service.allows("admin.panel", "platinum.moderator.warn"::equals));
    }

    @Test
    void ordinaryPlayerPermissionsDoNotGrantStaffCapabilities() {
        CapabilityService service = CapabilityService.standard();
        assertFalse(service.allows("admin.panel", permission -> false));
        assertFalse(service.allows("admin.config", permission -> false));
        assertFalse(service.allows("developer.tools", permission -> false));
        assertFalse(service.allows("moderator.reports.review", permission -> false));
        assertFalse(service.allows("moderator.players.kick", permission -> false));
    }

    @Test
    void vipPermissionDoesNotGrantStaffCapabilities() {
        CapabilityService service = CapabilityService.standard();
        assertFalse(service.allows("admin.panel", "platinum.vip"::equals));
        assertFalse(service.allows("admin.config", "platinum.vip"::equals));
        assertFalse(service.allows("developer.tools", "platinum.vip"::equals));
        assertFalse(service.allows("moderator.players.kick", "platinum.vip"::equals));
        assertFalse(service.capabilities().containsKey("vip.admin"));
    }

    @Test
    void unknownCapabilitiesFailClosed() {
        CapabilityService service = CapabilityService.standard();
        assertFalse(service.allows("admin.unknown", permission -> true));
        assertNull(service.find("admin.unknown"));
    }

    @Test
    void malformedCapabilityIdsFailClosed() {
        CapabilityService service = CapabilityService.standard();
        assertFalse(service.allows("not a valid capability", permission -> true));
        assertNull(service.find("not a valid capability"));
        assertFalse(service.allows(null, permission -> true));
    }

    @Test
    void duplicateCapabilitiesAreRejected() {
        CapabilityService service = new CapabilityService();
        service.register(new CapabilityService.Capability("test.read", "platinum.admin", "Read."));
        assertThrows(IllegalArgumentException.class, () -> service.register(
                new CapabilityService.Capability("test.read", "platinum.developer", "Duplicate.")));
    }
}
