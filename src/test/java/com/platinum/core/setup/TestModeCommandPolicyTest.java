package com.platinum.core.setup;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class TestModeCommandPolicyTest {

    @Test
    void permitsOnlyReadOnlyDiagnosticsWithoutArguments() {
        for (String root : new String[]{"diagnostics", "health", "modules", "platform", "plugins"}) {
            assertTrue(TestModeCommandPolicy.isAllowed(root, new String[0]), root);
            assertTrue(TestModeCommandPolicy.isAllowed("platinum", new String[]{root}), root);
            assertFalse(TestModeCommandPolicy.isAllowed(root, new String[]{"reload"}), root);
        }
    }

    @Test
    void permitsSetupSessionAndCatalogueActions() {
        for (String action : new String[]{"start", "resume", "status", "answer", "preview", "cancel", "catalogue"}) {
            assertTrue(TestModeCommandPolicy.isAllowed("setup", new String[]{action}), action);
            assertTrue(TestModeCommandPolicy.isAllowed("platinum", new String[]{"setup", action}), action);
        }
    }

    @Test
    void rejectsGameplayEconomyAndAdministrativeMutationRoutes() {
        for (String root : new String[]{"balance", "pay", "market", "trade", "economy",
                "admin", "moderate", "world", "tester", "menu", "feedback", "rewards"}) {
            assertFalse(TestModeCommandPolicy.isAllowed("platinum", new String[]{root}), root);
            assertFalse(TestModeCommandPolicy.isAllowed(root, new String[0]), root);
        }
    }

    @Test
    void rejectsUnknownCommandsAndMalformedInputs() {
        assertFalse(TestModeCommandPolicy.isAllowed(null, new String[0]));
        assertFalse(TestModeCommandPolicy.isAllowed("platinum", null));
        assertFalse(TestModeCommandPolicy.isAllowed("unknown", new String[0]));
        assertFalse(TestModeCommandPolicy.isAllowed("setup", new String[0]));
        assertFalse(TestModeCommandPolicy.isAllowed("platinum", new String[]{"setup", "apply"}));
        assertFalse(TestModeCommandPolicy.isAllowed("platinum", new String[]{"diagnostics", "reset"}));
    }
}
