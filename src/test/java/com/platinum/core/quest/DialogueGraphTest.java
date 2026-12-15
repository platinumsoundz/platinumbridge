package com.platinum.core.quest;

import org.junit.jupiter.api.Test;
import java.util.List;
import java.util.Set;
import static org.junit.jupiter.api.Assertions.*;

class DialogueGraphTest {
    @Test void choicesCanBranchAndGrantConversationFlags() {
        DialogueGraph graph = new DialogueGraph("intro", List.of(
                new DialogueGraph.Node("intro", "Welcome.", List.of(
                        new DialogueGraph.Choice("ask", "Ask about the ruins", "ruins", null, "heard_ruins"),
                        new DialogueGraph.Choice("leave", "Goodbye", null, null, null))),
                new DialogueGraph.Node("ruins", "The ruins are dangerous.", List.of(
                        new DialogueGraph.Choice("accept", "I will investigate", null, "heard_ruins", "quest_ruins")))));
        var first = graph.choose("intro", "ask", Set.of());
        assertNotNull(first);
        assertEquals("ruins", first.node().id());
        assertTrue(first.flags().contains("heard_ruins"));
        var second = graph.choose("ruins", "accept", first.flags());
        assertNotNull(second);
        assertTrue(second.ended());
        assertTrue(second.flags().contains("quest_ruins"));
    }

    @Test void lockedChoicesAndUnknownTargetsFailClosed() {
        DialogueGraph graph = new DialogueGraph("start", List.of(
                new DialogueGraph.Node("start", "Hello.", List.of(
                        new DialogueGraph.Choice("locked", "Secret", null, "key", null)))));
        assertNull(graph.choose("start", "locked", Set.of()));
        assertNull(graph.choose("missing", "locked", Set.of("key")));
        assertNull(graph.choose("start", "missing", Set.of("key")));
    }

    @Test void duplicateNodesAndDanglingEdgesAreRejected() {
        assertThrows(IllegalArgumentException.class, () -> new DialogueGraph("start", List.of(
                new DialogueGraph.Node("start", "One", List.of()),
                new DialogueGraph.Node("start", "Duplicate", List.of()))));
        assertThrows(IllegalArgumentException.class, () -> new DialogueGraph("start", List.of(
                new DialogueGraph.Node("start", "One", List.of(
                        new DialogueGraph.Choice("go", "Go", "missing", null, null))))));
    }
}
