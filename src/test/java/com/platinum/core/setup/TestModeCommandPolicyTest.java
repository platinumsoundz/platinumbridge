package com.platinum.core.setup;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class TestModeCommandPolicyTest {

    @Test
    void rejectsSeparateDiagnosticRootsBecauseTheirOutputIsNotRedacted() {
        for (String root : new String[]{"diagnostics", "health", "modules", "platform", "plugins"}) {
            assertFalse(TestModeCommandPolicy.isAllowed(root, new String[0]), root);
            assertFalse(TestModeCommandPolicy.isAllowed("platinum", new String[]{root}), root);
        }
    }

    @Test
    void permitsOnlyTheDocumentedOwnerWizardAndCatalogueGrammar() {
        for (String action : new String[]{"start", "resume", "status", "preview", "cancel"}) {
            assertTrue(TestModeCommandPolicy.isAllowed("setup", new String[]{"wizard", action}), action);
            assertTrue(TestModeCommandPolicy.isAllowed("platinum",
                    new String[]{"setup", "wizard", action}), action);
        }
        for (String action : new String[]{"profile", "spawn", "respawn"}) {
            assertTrue(TestModeCommandPolicy.isAllowed("setup", new String[]{"wizard", action, "value"}), action);
            assertTrue(TestModeCommandPolicy.isAllowed("platinum",
                    new String[]{"setup", "wizard", action, "value"}), action);
        }
        assertTrue(TestModeCommandPolicy.isAllowed("setup",
                new String[]{"wizard", "answer", "audience", "friends"}));
        assertTrue(TestModeCommandPolicy.isAllowed("platinum",
                new String[]{"setup", "wizard", "answer", "audience", "friends"}));
        assertTrue(TestModeCommandPolicy.isAllowed("setup", new String[]{"catalogue"}));
        assertTrue(TestModeCommandPolicy.isAllowed("platinum",
                new String[]{"setup", "catalogue", "owner", "2"}));
    }

    @Test
    void rejectsWizardHelpMutationAndMalformedArgumentCounts() {
        assertFalse(TestModeCommandPolicy.isAllowed("setup", new String[]{"wizard"}));
        assertFalse(TestModeCommandPolicy.isAllowed("setup", new String[]{"wizard", "help"}));
        assertFalse(TestModeCommandPolicy.isAllowed("setup", new String[]{"wizard", "apply"}));
        assertFalse(TestModeCommandPolicy.isAllowed("setup", new String[]{"wizard", "start", "extra"}));
        assertFalse(TestModeCommandPolicy.isAllowed("setup", new String[]{"wizard", "profile"}));
        assertFalse(TestModeCommandPolicy.isAllowed("setup", new String[]{"wizard", "answer", "audience"}));
        assertFalse(TestModeCommandPolicy.isAllowed("setup", new String[]{"catalogue", "owner", "2", "extra"}));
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
