package com.platinum.core.security;

import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.HashSet;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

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
    void remainingLegacyCommandPermissionNodesHaveNamedCapabilities() {
        CapabilityService service = CapabilityService.standard();
        assertEquals("platinum.performance.notify", service.find("performance.notify").permission());
        assertEquals("platinum.feedback.review", service.find("feedback.review").permission());
        assertEquals("platinum.admin", service.find("admin.panel").permission());
        assertEquals("platinum.developer", service.find("developer.tools").permission());
    }

    @Test
    void everyStandardCapabilityUsesPermissionDeclaredInPluginDescriptor() throws IOException {
        String descriptor;
        try (InputStream input = getClass().getResourceAsStream("/plugin.yml")) {
            assertNotNull(input, "plugin.yml must be available on the test classpath");
            descriptor = new String(input.readAllBytes(), StandardCharsets.UTF_8);
        }

        Pattern permissionDeclaration = Pattern.compile(
                "(?m)^  (platinum\\.[A-Za-z0-9._-]+):\\s*$");
        Matcher matcher = permissionDeclaration.matcher(descriptor);
        Set<String> declaredPermissions = new HashSet<>();
        while (matcher.find()) declaredPermissions.add(matcher.group(1));

        CapabilityService.standard().capabilities().values().forEach(capability ->
                assertTrue(declaredPermissions.contains(capability.permission()),
                        capability.id() + " maps to undeclared permission " + capability.permission()));
    }

    @Test
    void recoveryReconciliationUsesTheExistingAdminPermissionNode() {
        CapabilityService service = CapabilityService.standard();
        assertEquals("platinum.admin", service.find("admin.recovery.reconcile").permission());
        assertTrue(service.allows("admin.recovery.reconcile", "platinum.admin"::equals));
        assertFalse(service.allows("admin.recovery.reconcile", "platinum.developer"::equals));
        assertFalse(service.allows("admin.recovery.reconcile", "platinum.moderator.reports"::equals));
    }

    @Test
    void domainAdminCapabilitiesRetainTheExistingAdminPermissionNode() {
        CapabilityService service = CapabilityService.standard();
        for (String id : java.util.List.of(
                "admin.survival.manage", "admin.events.manage", "admin.economy.reconcile",
                "admin.economy.inspect", "admin.economy.manage", "admin.marketplace.manage",
                "admin.shop.manage", "admin.skills.manage", "admin.progression.inspect",
                "admin.progression.manage", "admin.abilities.inspect", "admin.abilities.manage",
                "admin.plugins.inspect")) {
            assertEquals("platinum.admin", service.find(id).permission(), id);
            assertTrue(service.allows(id, "platinum.admin"::equals), id);
            assertFalse(service.allows(id, "platinum.developer"::equals), id);
            assertFalse(service.allows(id, "platinum.moderator.reports"::equals), id);
        }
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
    void populationCapabilitiesUseTheirDedicatedPermissionNodes() {
        CapabilityService service = CapabilityService.standard();
        assertEquals("platinum.population.spawn", service.find("population.spawn").permission());
        assertEquals("platinum.population.debug", service.find("population.debug").permission());
        assertTrue(service.allows("population.spawn", "platinum.population.spawn"::equals));
        assertFalse(service.allows("population.spawn", "platinum.admin"::equals));
        assertFalse(service.allows("population.spawn", "platinum.moderator.reports"::equals));
    }

    @Test
    void tombstoneRecoveryReviewUsesItsDedicatedPermission() {
        CapabilityService service = CapabilityService.standard();
        assertEquals("platinum.tombstone.admin",
                service.find("admin.tombstones.review").permission());
        assertTrue(service.allows("admin.tombstones.review",
                "platinum.tombstone.admin"::equals));
        assertFalse(service.allows("admin.tombstones.review",
                "platinum.moderator.reports"::equals));
    }

    @Test
    void explorerScopeCapabilityUsesItsExistingPermissionNode() {
        CapabilityService service = CapabilityService.standard();
        assertEquals("platinum.explorer.scope", service.find("explorer.scope").permission());
        assertTrue(service.allows("explorer.scope", "platinum.explorer.scope"::equals));
        assertFalse(service.allows("explorer.scope", "platinum.admin"::equals));
        assertFalse(service.allows("explorer.scope", "platinum.moderator.reports"::equals));
    }

    @Test
    void vipAndAtlasCapabilitiesUseTheirDedicatedPermissionNodes() {
        CapabilityService service = CapabilityService.standard();
        assertEquals("platinum.vip", service.find("vip.ender-chest").permission());
        assertEquals("platinum.explorer.atlas", service.find("explorer.atlas").permission());
        assertTrue(service.allows("vip.ender-chest", "platinum.vip"::equals));
        assertTrue(service.allows("explorer.atlas", "platinum.explorer.atlas"::equals));
        assertFalse(service.allows("admin.panel", "platinum.vip"::equals));
        assertFalse(service.allows("developer.tools", "platinum.explorer.atlas"::equals));
    }

    @Test
    void builtInNpcActionsUseTheirDedicatedPermissionNodes() {
        CapabilityService service = CapabilityService.standard();
        assertEquals("platinum.population.action.companion.recruit.wolf",
                service.find("population.action.companion.recruit.wolf").permission());
        assertEquals("platinum.population.action.quest.accept.monster_hunter",
                service.find("population.action.quest.accept.monster_hunter").permission());
        assertEquals("platinum.population.action.companion.rescue.claim.parrot",
                service.find("population.action.companion.rescue.claim.parrot").permission());
        assertTrue(service.allows("population.action.quest.board",
                "platinum.population.action.quest.board"::equals));
        assertFalse(service.allows("population.action.quest.board",
                "platinum.population.action.companion.recruit.wolf"::equals));
        assertFalse(service.allows("population.action.unregistered",
                permission -> true));
    }

    @Test
    void duplicateCapabilitiesAreRejected() {
        CapabilityService service = new CapabilityService();
        service.register(new CapabilityService.Capability("test.read", "platinum.admin", "Read."));
        assertThrows(IllegalArgumentException.class, () -> service.register(
                new CapabilityService.Capability("test.read", "platinum.developer", "Duplicate.")));
    }
}
