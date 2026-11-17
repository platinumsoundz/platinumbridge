package com.platinum.command;

import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class CommandSuggestionRulesTest {

    @Test
    void playerSuggestionsDoNotExposeStaffOrDeveloperRoutes() {
        List<String> suggestions = CommandSuggestionRules.platinumRoots(Set.of());

        assertTrue(suggestions.containsAll(List.of("help", "menu", "balance", "pay", "skills")));
        assertFalse(suggestions.contains("admin"));
        assertFalse(suggestions.contains("debug"));
        assertFalse(suggestions.contains("diagnostics"));
        assertFalse(suggestions.contains("moderate"));
        assertFalse(suggestions.contains("population"));
        assertFalse(suggestions.contains("economy"));
    }

    @Test
    void staffCapabilitiesExposeOnlyTheirMatchingRoutes() {
        List<String> staff = CommandSuggestionRules.platinumRoots(
                Set.of("admin.panel", "admin.config", "admin.events.manage",
                        "admin.health", "admin.modules", "admin.platform"));
        assertTrue(staff.containsAll(List.of("admin", "config", "setup", "event",
                "health", "modules", "platform", "recovery")));
        assertFalse(staff.contains("debug"));
        assertFalse(staff.contains("money"));
        assertFalse(staff.contains("economy"));

        List<String> economy = CommandSuggestionRules.platinumRoots(
                Set.of("admin.economy.manage", "admin.economy.reconcile"));
        assertTrue(economy.containsAll(List.of("money", "economy")));
        assertFalse(economy.contains("admin"));
        assertFalse(economy.contains("shop"));
    }

    @Test
    void developerAndModerationRoutesAreIndependentlyPermissionGated() {
        List<String> developer = CommandSuggestionRules.platinumRoots(
                Set.of("developer.tools", "developer.settings", "developer.diagnostics",
                        "admin.plugins.inspect", "platinum.performance.notify"));
        assertTrue(developer.containsAll(List.of("debug", "setting", "confirm",
                "cancel", "diagnostics", "plugins", "performance")));
        assertFalse(developer.contains("admin"));

        List<String> moderator = CommandSuggestionRules.platinumRoots(
                Set.of("moderator.players.warn"));
        assertTrue(moderator.contains("moderate"));
        assertFalse(moderator.contains("admin"));
        assertFalse(CommandSuggestionRules.platinumRoots(
                Set.of("moderator.reports.review")).contains("moderate"));
        assertEquals(List.of("help", "warn"),
                CommandSuggestionRules.moderationActions(Set.of("moderator.players.warn")));
        assertEquals(List.of("help", "mute", "unmute", "tempban", "unban"),
                CommandSuggestionRules.moderationActions(Set.of(
                        "moderator.players.mute", "moderator.players.tempban")));
        assertEquals(List.of(), CommandSuggestionRules.moderationActions(Set.of()));
    }

    @Test
    void populationRoutesRequirePopulationCapabilities() {
        List<String> population = CommandSuggestionRules.platinumRoots(Set.of("population.spawn"));
        assertTrue(population.contains("population"));
        assertFalse(population.contains("admin"));
    }

    @Test
    void prefixFilteringIsCaseInsensitiveAndPreservesOrder() {
        assertEquals(List.of("balance", "backpack"),
                CommandSuggestionRules.filter("BA", List.of("balance", "menu", "backpack", "debug")));
        assertEquals(List.of(), CommandSuggestionRules.filter("xyz", List.of("balance", "menu")));
    }

    @Test
    void feedbackReviewSuggestionIsShownToAnyAuthorisedReviewer() {
        assertEquals(List.of("good", "bad"),
                CommandSuggestionRules.feedbackActions(false));
        assertEquals(List.of("good", "bad", "review"),
                CommandSuggestionRules.feedbackActions(true));
    }


}
