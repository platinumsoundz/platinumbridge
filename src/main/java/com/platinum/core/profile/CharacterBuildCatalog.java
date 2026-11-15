package com.platinum.core.profile;

import org.bukkit.configuration.ConfigurationSection;

import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

/**
 * Validated, additive character-build definitions.
 *
 * Existing node IDs and specialisation storage codes are preserved. Config
 * may override their definitions and add new entries, but cannot silently
 * remove built-in progression records.
 */
public final class CharacterBuildCatalog {
    private static final Set<String> ATTRIBUTES = Set.of(
            "health", "stamina", "mining_speed", "gathering_yield", "damage", "defence");

    public record NodeDefinition(String id, int cost, String prerequisite,
                                 Map<String, Double> attributes) {
        public NodeDefinition {
            id = normalizeId(id);
            if (cost < 1 || cost > 100) throw new IllegalArgumentException("Build node cost must be 1..100.");
            if (prerequisite != null && !prerequisite.isBlank()) prerequisite = normalizeId(prerequisite);
            else prerequisite = null;
            attributes = immutableAttributes(attributes);
        }
    }

    public record SpecialisationDefinition(String id, int storageCode,
                                           Map<String, Double> attributes) {
        public SpecialisationDefinition {
            id = normalizeId(id);
            if (storageCode < 1) throw new IllegalArgumentException("Specialisation storage code must be positive.");
            attributes = immutableAttributes(attributes);
        }
    }

    private final Map<String, NodeDefinition> nodes;
    private final Map<String, SpecialisationDefinition> specialisations;

    private CharacterBuildCatalog(Map<String, NodeDefinition> nodes,
                                  Map<String, SpecialisationDefinition> specialisations) {
        this.nodes = Map.copyOf(nodes);
        this.specialisations = Map.copyOf(specialisations);
    }

    public static CharacterBuildCatalog defaults() {
        return fromConfig(null);
    }

    public static CharacterBuildCatalog fromConfig(ConfigurationSection config) {
        Map<String, NodeDefinition> nodes = defaultNodes();
        Map<String, SpecialisationDefinition> specialisations = defaultSpecialisations();

        if (config != null) {
            ConfigurationSection nodeSection = config.getConfigurationSection("nodes");
            if (nodeSection != null) {
                for (String rawId : nodeSection.getKeys(false)) {
                    String id = normalizeId(rawId);
                    ConfigurationSection definition = nodeSection.getConfigurationSection(rawId);
                    if (definition == null) throw new IllegalArgumentException("Build node must be a section: " + id);
                    NodeDefinition previous = nodes.get(id);
                    rejectUnknownKeys(definition, Set.of("cost", "prerequisite", "attributes"),
                            "build node " + id);
                    Object rawCost = definition.get("cost");
                    if (rawCost != null && (!(rawCost instanceof Number number)
                            || !Double.isFinite(number.doubleValue())
                            || number.doubleValue() != Math.rint(number.doubleValue()))) {
                        throw new IllegalArgumentException("Build node cost must be an integer: " + id);
                    }
                    int cost = definition.getInt("cost", previous == null ? 1 : previous.cost());
                    Object rawPrerequisite = definition.get("prerequisite");
                    if (rawPrerequisite != null && !(rawPrerequisite instanceof String)) {
                        throw new IllegalArgumentException("Build node prerequisite must be a string: " + id);
                    }
                    String prerequisite = definition.getString("prerequisite",
                            previous == null || previous.prerequisite() == null ? "" : previous.prerequisite());
                    Map<String, Double> attributes = previous == null
                            ? new LinkedHashMap<>() : new LinkedHashMap<>(previous.attributes());
                    ConfigurationSection configuredAttributes = definition.getConfigurationSection("attributes");
                    if (definition.contains("attributes") && configuredAttributes == null) {
                        throw new IllegalArgumentException("Build node attributes must be a section: " + id);
                    }
                    if (configuredAttributes != null) {
                        attributes.clear();
                        for (String key : configuredAttributes.getKeys(false)) {
                            Object raw = configuredAttributes.get(key);
                            if (!(raw instanceof Number number)) {
                                throw new IllegalArgumentException("Build node attribute must be numeric: " + id + "." + key);
                            }
                            attributes.put(key, number.doubleValue());
                        }
                    }
                    nodes.put(id, new NodeDefinition(id, cost, prerequisite, attributes));
                }
            }

            ConfigurationSection specSection = config.getConfigurationSection("specialisations");
            if (specSection != null) {
                for (String rawId : specSection.getKeys(false)) {
                    String id = normalizeId(rawId);
                    ConfigurationSection definition = specSection.getConfigurationSection(rawId);
                    if (definition == null) throw new IllegalArgumentException("Specialisation must be a section: " + id);
                    SpecialisationDefinition previous = specialisations.get(id);
                    rejectUnknownKeys(definition, Set.of("attributes"), "specialisation " + id);
                    int code = previous == null ? stableCode(id) : previous.storageCode();
                    Map<String, Double> attributes = previous == null
                            ? new LinkedHashMap<>() : new LinkedHashMap<>(previous.attributes());
                    ConfigurationSection configuredAttributes = definition.getConfigurationSection("attributes");
                    if (definition.contains("attributes") && configuredAttributes == null) {
                        throw new IllegalArgumentException("Specialisation attributes must be a section: " + id);
                    }
                    if (configuredAttributes != null) {
                        attributes.clear();
                        for (String key : configuredAttributes.getKeys(false)) {
                            Object raw = configuredAttributes.get(key);
                            if (!(raw instanceof Number number)) {
                                throw new IllegalArgumentException("Specialisation attribute must be numeric: " + id + "." + key);
                            }
                            attributes.put(key, number.doubleValue());
                        }
                    }
                    specialisations.put(id, new SpecialisationDefinition(id, code, attributes));
                }
            }
        }

        if (nodes.size() > 12) throw new IllegalArgumentException("The current character-build menu supports at most 12 nodes; add pagination before expanding it.");
        if (specialisations.isEmpty() || specialisations.size() > 6) {
            throw new IllegalArgumentException("The current character-build menu requires 1..6 specialisations.");
        }
        for (NodeDefinition node : nodes.values()) {
            if (node.prerequisite() != null && !nodes.containsKey(node.prerequisite())) {
                throw new IllegalArgumentException("Unknown prerequisite for build node " + node.id());
            }
        }
        ensureAcyclic(nodes);
        Set<Integer> codes = new LinkedHashSet<>();
        for (SpecialisationDefinition definition : specialisations.values()) {
            if (!codes.add(definition.storageCode())) {
                throw new IllegalArgumentException("Character specialisation storage-code collision.");
            }
        }
        return new CharacterBuildCatalog(nodes, specialisations);
    }

    public Map<String, NodeDefinition> nodes() { return nodes; }
    public Map<String, SpecialisationDefinition> specialisations() { return specialisations; }

    private static Map<String, NodeDefinition> defaultNodes() {
        Map<String, NodeDefinition> result = new LinkedHashMap<>();
        add(result, new NodeDefinition("endurance", 1, null, Map.of("health", 2.0D, "stamina", 5.0D)));
        add(result, new NodeDefinition("fortitude", 1, "endurance", Map.of("health", 2.0D, "defence", 0.02D)));
        add(result, new NodeDefinition("precision", 1, null, Map.of("damage", 0.03D)));
        add(result, new NodeDefinition("efficient_miner", 1, null, Map.of("mining_speed", 0.05D)));
        add(result, new NodeDefinition("resourcefulness", 1, null, Map.of("gathering_yield", 0.03D)));
        add(result, new NodeDefinition("trailblazer", 1, "precision", Map.of("stamina", 10.0D, "damage", 0.02D)));
        return result;
    }

    private static Map<String, SpecialisationDefinition> defaultSpecialisations() {
        Map<String, SpecialisationDefinition> result = new LinkedHashMap<>();
        result.put("vanguard", new SpecialisationDefinition("vanguard", 1, Map.of("health", 4.0D, "defence", 0.03D)));
        result.put("scout", new SpecialisationDefinition("scout", 2, Map.of("stamina", 15.0D, "damage", 0.02D)));
        result.put("artisan", new SpecialisationDefinition("artisan", 3, Map.of("gathering_yield", 0.05D, "mining_speed", 0.03D)));
        return result;
    }

    private static void ensureAcyclic(Map<String, NodeDefinition> nodes) {
        Set<String> visiting = new LinkedHashSet<>();
        Set<String> visited = new LinkedHashSet<>();
        for (String id : nodes.keySet()) visit(id, nodes, visiting, visited);
    }

    private static void visit(String id, Map<String, NodeDefinition> nodes,
                              Set<String> visiting, Set<String> visited) {
        if (visited.contains(id)) return;
        if (!visiting.add(id)) throw new IllegalArgumentException("Character build prerequisite cycle at " + id);
        String prerequisite = nodes.get(id).prerequisite();
        if (prerequisite != null) visit(prerequisite, nodes, visiting, visited);
        visiting.remove(id);
        visited.add(id);
    }

    private static void rejectUnknownKeys(ConfigurationSection section, Set<String> allowed, String owner) {
        for (String key : section.getKeys(false)) {
            if (!allowed.contains(key)) {
                throw new IllegalArgumentException("Unknown setting '" + key + "' in " + owner + ".");
            }
        }
    }

    private static Map<String, Double> immutableAttributes(Map<String, Double> attributes) {
        Objects.requireNonNull(attributes, "attributes");
        Map<String, Double> copy = new LinkedHashMap<>();
        attributes.forEach((key, value) -> {
            String id = Objects.requireNonNull(key, "attribute").trim().toLowerCase(java.util.Locale.ROOT);
            if (!ATTRIBUTES.contains(id) || value == null || !Double.isFinite(value)
                    || value < 0.0D || value > 100.0D) {
                throw new IllegalArgumentException("Invalid character build attribute: " + key);
            }
            copy.put(id, value);
        });
        return Map.copyOf(copy);
    }

    private static int stableCode(String id) {
        // Preserve the three shipped codes; custom IDs receive deterministic positive FNV-1a codes.
        int hash = 0x811c9dc5;
        for (int i = 0; i < id.length(); i++) {
            hash ^= id.charAt(i);
            hash *= 0x01000193;
        }
        return (hash & 0x3fffffff) + 4;
    }

    private static String normalizeId(String raw) {
        Objects.requireNonNull(raw, "id");
        String id = raw.trim().toLowerCase(java.util.Locale.ROOT);
        if (!id.matches("[a-z0-9][a-z0-9_-]{0,31}")) {
            throw new IllegalArgumentException("Invalid character build ID: " + raw);
        }
        return id;
    }

    private static void add(Map<String, NodeDefinition> target, NodeDefinition definition) {
        target.put(definition.id(), definition);
    }
}
