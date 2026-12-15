package com.platinum.core.quest;

import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/** Validated, data-driven branching conversation graph for NPC and story content. */
public final class DialogueGraph {
    public static final int MAXIMUM_NODES = 128;
    public static final int MAXIMUM_CHOICES_PER_NODE = 6;

    public record Choice(String id, String label, String nextNode, String requiredFlag, String grantFlag) { }
    public record Node(String id, String text, List<Choice> choices) {
        public Node { choices = List.copyOf(choices); }
    }
    public record Transition(Node node, Set<String> flags, boolean ended) {
        public Transition { flags = Set.copyOf(flags); }
    }

    private final String startNode;
    private final Map<String, Node> nodes;

    public DialogueGraph(String startNode, List<Node> nodes) {
        this.startNode = requireId(startNode);
        if (nodes == null || nodes.isEmpty() || nodes.size() > MAXIMUM_NODES) {
            throw new IllegalArgumentException("Dialogue graph must contain 1–128 nodes.");
        }
        Map<String, Node> indexed = new LinkedHashMap<>();
        for (Node node : nodes) {
            if (node == null || node.text() == null || node.text().isBlank() || node.text().length() > 512
                    || node.choices().size() > MAXIMUM_CHOICES_PER_NODE) {
                throw new IllegalArgumentException("Invalid dialogue node.");
            }
            String id = requireId(node.id());
            if (indexed.putIfAbsent(id, node) != null) throw new IllegalArgumentException("Duplicate dialogue node.");
            Set<String> choiceIds = new LinkedHashSet<>();
            for (Choice choice : node.choices()) {
                if (choice == null || choice.label() == null || choice.label().isBlank()
                        || choice.label().length() > 96 || !choiceIds.add(requireId(choice.id()))) {
                    throw new IllegalArgumentException("Invalid or duplicate dialogue choice.");
                }
                if (choice.nextNode() != null && !choice.nextNode().isBlank()
                        && !containsId(nodes, choice.nextNode())) {
                    throw new IllegalArgumentException("Dialogue choice points to an unknown node.");
                }
                if (choice.requiredFlag() != null) requireId(choice.requiredFlag());
                if (choice.grantFlag() != null) requireId(choice.grantFlag());
            }
        }
        if (!indexed.containsKey(this.startNode)) throw new IllegalArgumentException("Dialogue start node is missing.");
        this.nodes = Map.copyOf(indexed);
    }

    public Node start() { return nodes.get(startNode); }

    public Transition choose(String nodeId, String choiceId, Set<String> currentFlags) {
        Node node = nodes.get(requireId(nodeId));
        if (node == null) return null;
        Choice choice = node.choices().stream()
                .filter(item -> item.id().equals(requireId(choiceId))).findFirst().orElse(null);
        if (choice == null) return null;
        Set<String> flags = new LinkedHashSet<>(currentFlags == null ? Set.of() : currentFlags);
        if (choice.requiredFlag() != null && !flags.contains(choice.requiredFlag())) return null;
        if (choice.grantFlag() != null) flags.add(choice.grantFlag());
        if (choice.nextNode() == null || choice.nextNode().isBlank()) {
            return new Transition(null, flags, true);
        }
        Node next = nodes.get(choice.nextNode());
        return next == null ? null : new Transition(next, flags, false);
    }

    public int size() { return nodes.size(); }

    private static boolean containsId(List<Node> nodes, String id) {
        return nodes.stream().anyMatch(node -> node != null && id.equals(node.id()));
    }

    private static String requireId(String value) {
        if (value == null) throw new IllegalArgumentException("Dialogue ID is required.");
        String id = value.trim().toLowerCase(java.util.Locale.ROOT);
        if (!id.matches("[a-z0-9][a-z0-9._-]{0,63}")) throw new IllegalArgumentException("Invalid dialogue ID.");
        return id;
    }
}
