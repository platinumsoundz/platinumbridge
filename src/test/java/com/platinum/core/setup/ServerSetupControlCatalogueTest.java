package com.platinum.core.setup;

import com.platinum.core.module.FeatureRegistry;
import com.platinum.core.module.ModuleRegistry;
import com.platinum.core.module.ModuleState;
import com.platinum.core.security.CapabilityService;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

class ServerSetupControlCatalogueTest {
    @Test
    void catalogueCombinesCapabilitiesModulesAndFeatureStatesWithoutPermissionNodes() {
        CapabilityService capabilities = new CapabilityService();
        capabilities.register(new CapabilityService.Capability(
                "admin.economy.manage", "platinum.admin", "Adjust player balances."));
        capabilities.register(new CapabilityService.Capability(
                "moderator.players.warn", "platinum.moderator.warn", "Issue warnings."));
        ModuleRegistry.ModuleSnapshot module = new ModuleRegistry.ModuleSnapshot(
                "economy", "Economy", ModuleState.ENABLED, "sensitive exception text");
        FeatureRegistry.Snapshot feature = new FeatureRegistry.Snapshot(
                "market.auctions", "marketplace", FeatureRegistry.State.DISABLED,
                "internal diagnostic detail", List.of());

        List<ServerSetupControlCatalogue.Entry> entries = ServerSetupControlCatalogue.build(
                capabilities.capabilities(), List.of(module), Map.of(feature.id(), feature));

        assertEquals(5, entries.size());
        assertTrue(entries.stream().anyMatch(entry -> entry.id().equals("admin.economy.manage")
                && entry.category().equals("admin") && entry.risk().equals("HIGH")));
        assertTrue(entries.stream().anyMatch(entry -> entry.id().equals("moderator.players.warn")
                && entry.category().equals("moderator") && entry.controllingRole().equals("Moderator")));
        assertTrue(entries.stream().anyMatch(entry -> entry.id().equals("module.economy")
                && entry.status().equals("ENABLED")));
        ServerSetupControlCatalogue.Entry featureEntry = entries.stream()
                .filter(entry -> entry.id().equals("feature.market.auctions")).findFirst().orElseThrow();
        assertEquals("DISABLED", featureEntry.status());
        assertFalse(featureEntry.description().contains("internal diagnostic detail"));
        assertFalse(featureEntry.description().contains("sensitive exception text"));
        assertFalse(featureEntry.safePreviewSupported());
        assertFalse(entries.stream().anyMatch(entry -> entry.description().contains("platinum.admin")));
        ServerSetupControlCatalogue.Entry testMode = entries.stream()
                .filter(entry -> entry.id().equals("testmode.isolation")).findFirst().orElseThrow();
        assertEquals("diagnostics", testMode.category());
        assertTrue(testMode.status().startsWith("BLOCKED"));
        assertEquals("CRITICAL", testMode.risk());
        assertFalse(testMode.safePreviewSupported());
        assertTrue(testMode.description().contains("durable owner-reviewed assessment"));
        assertFalse(testMode.description().contains("permission-node"));
    }

    @Test
    void categoriesAreValidatedAndFiltered() {
        List<ServerSetupControlCatalogue.Entry> entries = List.of(
                new ServerSetupControlCatalogue.Entry("a", "CAPABILITY", "admin", "Admin control",
                        "Administrator", "Registered", "HIGH", false),
                new ServerSetupControlCatalogue.Entry("b", "CAPABILITY", "player", "Player control",
                        "Player", "Registered", "LOW", false));

        assertEquals(1, ServerSetupControlCatalogue.inCategory(entries, "ADMIN").size());
        assertEquals(2, ServerSetupControlCatalogue.inCategory(entries, "all").size());
        assertFalse(ServerSetupControlCatalogue.isKnownCategory("secrets"));
        assertThrows(IllegalArgumentException.class,
                () -> ServerSetupControlCatalogue.inCategory(entries, "secrets"));
    }
}
