package com.platinum.command;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class CommandSuggestionRulesTest {

    @Test
    void playerSuggestionsDoNotExposeStaffOrDeveloperRoutes() {
        List<String> suggestions = CommandSuggestionRules.platinumRoots(
                false, false, false, false, false, false, false);

        assertTrue(suggestions.containsAll(List.of("help", "menu", "balance", "pay", "skills")));
        assertFalse(suggestions.contains("admin"));
        assertFalse(suggestions.contains("debug"));
        assertFalse(suggestions.contains("diagnostics"));
        assertFalse(suggestions.contains("moderate"));
        assertFalse(suggestions.contains("population"));
    }

    @Test
    void staffAndDeveloperSuggestionsAreGrantedIndependently() {
        List<String> staff = CommandSuggestionRules.platinumRoots(
                true, false, false, false, true, false, false);
        assertTrue(staff.containsAll(List.of("admin", "config", "setup", "event")));
        assertFalse(staff.contains("debug"));
        assertFalse(staff.contains("diagnostics"));

        List<String> developer = CommandSuggestionRules.platinumRoots(
                false, true, true, false, false, false, false);
        assertTrue(developer.containsAll(List.of("debug", "plugins", "diagnostics", "performance")));
        assertFalse(developer.contains("admin"));
    }

    @Test
    void moderatorAndPopulationRoutesRequireTheirOwnCapabilities() {
        List<String> moderator = CommandSuggestionRules.platinumRoots(
                false, false, false, true, false, false, false);
        assertTrue(moderator.contains("moderate"));
        assertFalse(moderator.contains("admin"));

        List<String> population = CommandSuggestionRules.platinumRoots(
                false, false, false, false, false, false, true);
        assertTrue(population.contains("population"));
    }

    @Test
    void prefixFilteringIsCaseInsensitiveAndPreservesOrder() {
        assertEquals(List.of("balance", "backpack"),
                CommandSuggestionRules.filter("BA", List.of("balance", "menu", "backpack", "debug")));
        assertEquals(List.of(), CommandSuggestionRules.filter("xyz", List.of("balance", "menu")));
    }
}
