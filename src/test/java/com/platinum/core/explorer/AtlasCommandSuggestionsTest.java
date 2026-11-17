package com.platinum.core.explorer;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

class AtlasCommandSuggestionsTest {
    @Test
    void exposesOnlySupportedRootAndWaypointActions() {
        assertEquals(List.of("list", "waypoint"), AtlasCommandSuggestions.rootActions());
        assertEquals(List.of("add", "list", "remove", "compass"), AtlasCommandSuggestions.waypointActions());
    }

    @Test
    void filtersActionsAndPlayerWaypointNamesWithoutCaseSensitivity() {
        assertEquals(List.of("waypoint"), AtlasCommandSuggestions.filter("WAY", AtlasCommandSuggestions.rootActions()));
        assertEquals(List.of("remove"), AtlasCommandSuggestions.filter("REM", AtlasCommandSuggestions.waypointActions()));
        assertEquals(List.of("Home", "home-base"),
                AtlasCommandSuggestions.filter("ho", List.of("Home", "Mine", "home-base")));
    }
}
