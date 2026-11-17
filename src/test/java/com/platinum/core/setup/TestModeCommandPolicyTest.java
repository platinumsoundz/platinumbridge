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
    void catalogueAcceptsOnlyKnownCategoriesAndPositivePageNumbers() {
        for (String category : new String[]{"all", "player", "moderator", "admin",
                "owner", "roles", "world", "diagnostics"}) {
            assertTrue(TestModeCommandPolicy.isAllowed("setup",
                    new String[]{"catalogue", category}), category);
            assertTrue(TestModeCommandPolicy.isAllowed("platinum",
                    new String[]{"setup", "catalogue", category, "2"}), category);
        }
        assertFalse(TestModeCommandPolicy.isAllowed("setup",
                new String[]{"catalogue", "secrets"}));
        assertFalse(TestModeCommandPolicy.isAllowed("setup",
                new String[]{"catalogue", "all", "0"}));
        assertFalse(TestModeCommandPolicy.isAllowed("setup",
                new String[]{"catalogue", "all", "-1"}));
        assertFalse(TestModeCommandPolicy.isAllowed("setup",
                new String[]{"catalogue", "all", "next"}));
        assertFalse(TestModeCommandPolicy.isAllowed("setup",
                new String[]{"catalogue", "all", "1", "extra"}));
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
    void tabSuggestionsExposeOnlyTheSafeSetupSurface() {
        assertEquals(java.util.List.of("setup"),
                TestModeCommandPolicy.suggestions("platinum", new String[]{""}));
        assertEquals(java.util.List.of("catalogue", "wizard"),
                TestModeCommandPolicy.suggestions("platinum", new String[]{"setup", ""}));
        assertTrue(TestModeCommandPolicy.suggestions("platinum",
                new String[]{"setup", "wizard", ""}).containsAll(
                java.util.List.of("start", "resume", "profile", "spawn", "respawn",
                        "answer", "preview", "cancel")));
        assertEquals(java.util.List.of("survival", "skyblock"),
                TestModeCommandPolicy.suggestions("setup",
                        new String[]{"wizard", "profile", "s"}));
        assertEquals(java.util.List.of("friends-only"),
                TestModeCommandPolicy.suggestions("setup",
                        new String[]{"wizard", "answer", "audience", "f"}));
        assertTrue(TestModeCommandPolicy.suggestions("balance", new String[]{""}).isEmpty());
        assertTrue(TestModeCommandPolicy.suggestions("platinum",
                new String[]{"diagnostics", ""}).isEmpty());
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
