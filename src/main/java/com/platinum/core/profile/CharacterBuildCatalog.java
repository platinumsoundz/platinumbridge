package com.platinum.core.profile;

import org.bukkit.configuration.ConfigurationSection;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/**
 * Configuration-driven character-build catalogue.
 *
 * <p>Custom nodes and specialisations are additive: they extend the built-in
 * set, while the built-in specialisation storage codes stay fixed so profile
 * statistics written before a configuration change keep resolving. Unknown
 * attributes, dangling prerequisites, prerequisite cycles and menu overflow are
 * rejected at load time rather than corrupting stored unlocks.</p>
 */
public final class CharacterBuildCatalog {
    /** Custom nodes allowed beyond the built-in set before the menu would overflow. */
    public static final int MAXIMUM_CUSTOM_NODES = 6;
    public static final int MAXIMUM_CUSTOM_SPECIALISATIONS = 21;
    private static final double MAXIMUM_ATTRIBUTE_BONUS = 100.0D;
    private static final Set<String> ALLOWED_ATTRIBUTES = Set.of(
            "health", "stamina", "mining_speed", "gathering_yield", "damage", "defence");

    private static final Map<String, CharacterBuildService.Node> BUILT_IN_NODES = builtInNodes();
    private static final Map<String, Specialisation> BUILT_IN_SPECIALISATIONS = builtInSpecialisations();

    private final Map<String, CharacterBuildService.Node> nodes;
    private final Map<String, Specialisation> specialisations;

    private CharacterBuildCatalog(Map<String, CharacterBuildService.Node> nodes,
                                  Map<String, Specialisation> specialisations) {
        this.nodes = Map.copyOf(nodes);
        this.specialisations = Map.copyOf(specialisations);
    }

    public static CharacterBuildCatalog fromConfig(ConfigurationSection section) {
        Map<String, CharacterBuildService.Node> nodes = new LinkedHashMap<>(BUILT_IN_NODES);
        Map<String, Specialisation> specialisations = new LinkedHashMap<>(BUILT_IN_SPECIALISATIONS);
        if (section != null) {
            loadNodes(section.getConfigurationSection("nodes"), nodes);
            loadSpecialisations(section.getConfigurationSection("specialisations"), specialisations);
        }
        validatePrerequisites(nodes);
        return new CharacterBuildCatalog(nodes, specialisations);
    }

    public Map<String, CharacterBuildService.Node> nodes() { return nodes; }

    public Map<String, Specialisation> specialisations() { return specialisations; }

    /** The configured build node for the given identifier, or null when unknown. */
    public CharacterBuildService.Node node(String id) {
        return id == null ? null : nodes.get(normalize(id));
    }

    private static void loadNodes(ConfigurationSection section, Map<String, CharacterBuildService.Node> nodes) {
        if (section == null) return;
        int custom = 0;
        for (String rawId : section.getKeys(false)) {
            String id = normalize(rawId);
            CharacterBuildService.Node existing = nodes.get(id);
            if (existing == null && ++custom > MAXIMUM_CUSTOM_NODES) {
                throw new IllegalArgumentException("Character build tree exceeds " + MAXIMUM_CUSTOM_NODES + " custom nodes.");
            }
            ConfigurationSection entry = section.getConfigurationSection(rawId);
            if (entry == null) throw new IllegalArgumentException("Build node '" + rawId + "' must be a section.");
            int cost = entry.contains("cost") ? entry.getInt("cost") : (existing != null ? existing.cost() : 1);
            if (cost < 1) throw new IllegalArgumentException("Build node '" + id + "' must cost at least one point.");
            String prerequisite = entry.contains("prerequisite")
                    ? normalize(entry.getString("prerequisite"))
                    : (existing != null ? existing.prerequisite() : null);
            Map<String, Double> attributes = entry.contains("attributes")
                    ? readAttributes(entry.getConfigurationSection("attributes"), id)
                    : (existing != null ? existing.attributes() : Map.of());
            nodes.put(id, new CharacterBuildService.Node(id, cost, prerequisite, attributes));
        }
    }

    private static void loadSpecialisations(ConfigurationSection section, Map<String, Specialisation> specialisations) {
        if (section == null) return;
        List<String> custom = new ArrayList<>();
        for (String rawId : section.getKeys(false)) {
            String id = normalize(rawId);
            if (!BUILT_IN_SPECIALISATIONS.containsKey(id)) custom.add(id);
        }
        if (custom.size() > MAXIMUM_CUSTOM_SPECIALISATIONS) {
            throw new IllegalArgumentException("Character build menu exceeds " + MAXIMUM_CUSTOM_SPECIALISATIONS + " custom specialisations.");
        }
        Collections.sort(custom);
        int nextCode = BUILT_IN_SPECIALISATIONS.values().stream()
                .mapToInt(Specialisation::storageCode).max().orElse(0);
        for (String id : custom) {
            ConfigurationSection entry = section.getConfigurationSection(id);
            if (entry == null) throw new IllegalArgumentException("Specialisation '" + id + "' must be a section.");
            specialisations.put(id, new Specialisation(id, ++nextCode,
                    readAttributes(entry.getConfigurationSection("attributes"), id)));
        }
        for (Map.Entry<String, Specialisation> builtIn : BUILT_IN_SPECIALISATIONS.entrySet()) {
            ConfigurationSection entry = section.getConfigurationSection(builtIn.getKey());
            if (entry != null && entry.contains("attributes")) {
                specialisations.put(builtIn.getKey(), new Specialisation(builtIn.getKey(),
                        builtIn.getValue().storageCode(),
                        readAttributes(entry.getConfigurationSection("attributes"), builtIn.getKey())));
            }
        }
    }

    private static Map<String, Double> readAttributes(ConfigurationSection section, String owner) {
        if (section == null) return Map.of();
        Map<String, Double> attributes = new LinkedHashMap<>();
        for (String key : section.getKeys(false)) {
            String attribute = normalize(key);
            if (!ALLOWED_ATTRIBUTES.contains(attribute)) {
                throw new IllegalArgumentException("Unknown build attribute '" + key + "' on '" + owner + "'.");
            }
            double value = section.getDouble(key);
            if (!Double.isFinite(value) || Math.abs(value) > MAXIMUM_ATTRIBUTE_BONUS) {
                throw new IllegalArgumentException("Build attribute '" + key + "' on '" + owner + "' is out of bounds.");
            }
            attributes.put(attribute, value);
        }
        return attributes;
    }

    private static void validatePrerequisites(Map<String, CharacterBuildService.Node> nodes) {
        for (String id : nodes.keySet()) {
            Set<String> seen = new LinkedHashSet<>();
            String current = id;
            while (current != null) {
                if (!seen.add(current)) {
                    throw new IllegalArgumentException("Character build tree contains a prerequisite cycle at: " + current);
                }
                CharacterBuildService.Node node = nodes.get(current);
                if (node == null) {
                    throw new IllegalArgumentException("Build node '" + id + "' references unknown prerequisite: " + current);
                }
                current = node.prerequisite();
            }
        }
    }

    private static String normalize(String id) {
        if (id == null) throw new IllegalArgumentException("Build identifier is required.");
        String value = id.trim().toLowerCase(Locale.ROOT);
        if (!value.matches("[a-z0-9][a-z0-9_-]{0,31}")) {
            throw new IllegalArgumentException("Invalid build identifier: " + id);
        }
        return value;
    }

    private static Map<String, CharacterBuildService.Node> builtInNodes() {
        Map<String, CharacterBuildService.Node> result = new LinkedHashMap<>();
        add(result, new CharacterBuildService.Node("endurance", 1, null, Map.of("health", 2.0D, "stamina", 5.0D)));
        add(result, new CharacterBuildService.Node("fortitude", 1, "endurance", Map.of("health", 2.0D, "defence", 0.02D)));
        add(result, new CharacterBuildService.Node("precision", 1, null, Map.of("damage", 0.03D)));
        add(result, new CharacterBuildService.Node("efficient_miner", 1, null, Map.of("mining_speed", 0.05D)));
        add(result, new CharacterBuildService.Node("resourcefulness", 1, null, Map.of("gathering_yield", 0.03D)));
        add(result, new CharacterBuildService.Node("trailblazer", 1, "precision", Map.of("stamina", 10.0D, "damage", 0.02D)));
        return result;
    }

    private static void add(Map<String, CharacterBuildService.Node> target, CharacterBuildService.Node node) {
        target.put(node.id(), node);
    }

    private static Map<String, Specialisation> builtInSpecialisations() {
        Map<String, Specialisation> result = new LinkedHashMap<>();
        result.put("vanguard", new Specialisation("vanguard", 1, Map.of("health", 4.0D, "defence", 0.03D)));
        result.put("scout", new Specialisation("scout", 2, Map.of("stamina", 15.0D, "damage", 0.02D)));
        result.put("artisan", new Specialisation("artisan", 3, Map.of("gathering_yield", 0.05D, "mining_speed", 0.03D)));
        return result;
    }

    /** A named build specialisation with a fixed profile storage code. */
    public record Specialisation(String id, int storageCode, Map<String, Double> attributes) {
        public Specialisation {
            if (id == null || id.isBlank()) throw new IllegalArgumentException("Specialisation id is required.");
            if (storageCode < 1) throw new IllegalArgumentException("Specialisation storage code must be positive.");
            attributes = Map.copyOf(attributes);
        }
    }
}
