package com.platinum.core.profile;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;

/**
 * Profile-backed character build rules shared by menus, abilities and HUD.
 * Unlocks are deliberately stored in dedicated statistic keys so respec never
 * removes manually granted ability permissions or legacy unlocks.
 */
public final class CharacterBuildService {
    private static final String NODE_PREFIX = "build.tree.";
    private static final Map<String, Node> NODES = nodes();
    private static final Map<String, Integer> SPECIALISATIONS = Map.of(
            "vanguard", 1, "scout", 2, "artisan", 3);
    private static final Map<String, Map<String, Double>> SPECIALISATION_BONUSES = bonuses();

    private final int maximumLevel;
    private final int levelsPerPoint;

    public CharacterBuildService(int maximumLevel, int levelsPerPoint) {
        if (maximumLevel < 1 || levelsPerPoint < 1) {
            throw new IllegalArgumentException("Build progression bounds must be positive.");
        }
        this.maximumLevel = maximumLevel;
        this.levelsPerPoint = levelsPerPoint;
    }

    public int availablePoints(PlayerProfile profile) {
        Objects.requireNonNull(profile, "profile");
        int earned = Math.max(0, (profile.level() - 1) / levelsPerPoint);
        return Math.max(0, earned - spentPoints(profile));
    }

    public int spentPoints(PlayerProfile profile) {
        int spent = 0;
        for (Node node : NODES.values()) {
            if (isUnlocked(profile, node.id())) spent = Math.addExact(spent, node.cost());
        }
        return spent;
    }

    public Map<String, Node> skillTree() {
        return Map.copyOf(NODES);
    }

    public boolean isUnlocked(PlayerProfile profile, String nodeId) {
        Node node = requireNode(nodeId);
        return profile.longStatistic(NODE_PREFIX + node.id()) == 1L;
    }

    public boolean canUnlock(PlayerProfile profile, String nodeId) {
        Node node = requireNode(nodeId);
        if (isUnlocked(profile, node.id()) || availablePoints(profile) < node.cost()) return false;
        return node.prerequisite() == null || isUnlocked(profile, node.prerequisite());
    }

    public PurchaseResult unlock(PlayerProfile profile, String nodeId) {
        Objects.requireNonNull(profile, "profile");
        Node node = requireNode(nodeId);
        if (isUnlocked(profile, node.id())) return PurchaseResult.ALREADY_UNLOCKED;
        if (node.prerequisite() != null && !isUnlocked(profile, node.prerequisite())) {
            return PurchaseResult.PREREQUISITE_REQUIRED;
        }
        if (availablePoints(profile) < node.cost()) return PurchaseResult.INSUFFICIENT_POINTS;
        profile.setLongStatistic(NODE_PREFIX + node.id(), 1L);
        return PurchaseResult.UNLOCKED;
    }

    public String specialisation(PlayerProfile profile) {
        long value = profile.longStatistic("build.specialisation");
        return SPECIALISATIONS.entrySet().stream()
                .filter(entry -> entry.getValue() == value)
                .map(Map.Entry::getKey).findFirst().orElse("");
    }

    public boolean selectSpecialisation(PlayerProfile profile, String id) {
        Objects.requireNonNull(profile, "profile");
        Integer value = SPECIALISATIONS.get(normalize(id));
        if (value == null) throw new IllegalArgumentException("Unknown specialisation: " + id);
        long current = profile.longStatistic("build.specialisation");
        if (current != 0L && current != value) return false;
        profile.setLongStatistic("build.specialisation", value.longValue());
        return true;
    }

    public BuildSnapshot snapshot(PlayerProfile profile) {
        Map<String, Long> nodes = new LinkedHashMap<>();
        for (Node node : NODES.values()) nodes.put(node.id(), profile.longStatistic(NODE_PREFIX + node.id()));
        return new BuildSnapshot(Map.copyOf(nodes), profile.longStatistic("build.specialisation"),
                profile.longStatistic("build.respec-count"));
    }

    /** Restores only character-build-owned keys after a failed durable save. */
    public void restore(PlayerProfile profile, BuildSnapshot snapshot) {
        Objects.requireNonNull(profile, "profile");
        Objects.requireNonNull(snapshot, "snapshot");
        snapshot.nodes().forEach((id, value) -> profile.setLongStatistic(NODE_PREFIX + id, value));
        profile.setLongStatistic("build.specialisation", snapshot.specialisation());
        profile.setLongStatistic("build.respec-count", snapshot.respecCount());
    }

    /** Clears only this service's build choices; caller must obtain explicit confirmation. */
    public RespecResult respec(PlayerProfile profile, boolean confirmed) {
        Objects.requireNonNull(profile, "profile");
        if (!confirmed) return RespecResult.CONFIRMATION_REQUIRED;
        for (Node node : NODES.values()) profile.setLongStatistic(NODE_PREFIX + node.id(), 0L);
        profile.setLongStatistic("build.specialisation", 0L);
        profile.addLongStatistic("build.respec-count", 1L);
        return RespecResult.RESET;
    }

    /** Prestige is a milestone, not a destructive reset of the player's XP or inventory. */
    public boolean awardPrestige(PlayerProfile profile) {
        Objects.requireNonNull(profile, "profile");
        if (profile.level() < maximumLevel) return false;
        long lastAwardedAtLevel = profile.longStatistic("build.prestige-last-level");
        if (lastAwardedAtLevel >= maximumLevel) return false;
        long current = profile.longStatistic("build.prestige");
        if (current >= Integer.MAX_VALUE) return false;
        profile.setLongStatistic("build.prestige", current + 1L);
        profile.setLongStatistic("build.prestige-last-level", maximumLevel);
        return true;
    }

    public DerivedAttributes derivedAttributes(PlayerProfile profile) {
        Objects.requireNonNull(profile, "profile");
        Map<String, Double> values = new LinkedHashMap<>();
        values.put("health", 20.0D);
        values.put("stamina", 100.0D);
        values.put("mining_speed", 1.0D);
        values.put("gathering_yield", 1.0D);
        values.put("damage", 1.0D);
        values.put("defence", 0.0D);

        addSkill(values, profile, "defense", "defence", 0.01D);
        addSkill(values, profile, "agility", "stamina", 0.5D);
        addSkill(values, profile, "mining", "mining_speed", 0.01D);
        addSkill(values, profile, "farming", "gathering_yield", 0.01D);
        addSkill(values, profile, "foraging", "gathering_yield", 0.005D);
        for (Node node : NODES.values()) {
            if (isUnlocked(profile, node.id())) {
                node.attributes().forEach((key, amount) -> values.merge(key, amount, Double::sum));
            }
        }
        Map<String, Double> specialisation = SPECIALISATION_BONUSES.get(specialisation(profile));
        if (specialisation != null) specialisation.forEach((key, amount) -> values.merge(key, amount, Double::sum));
        return new DerivedAttributes(Map.copyOf(values), (int) Math.min(Integer.MAX_VALUE,
                profile.longStatistic("build.prestige")));
    }

    private static void addSkill(Map<String, Double> values, PlayerProfile profile,
                                 String skill, String attribute, double perLevel) {
        long level = Math.max(1L, profile.longStatistic("skills." + skill + ".level"));
        values.merge(attribute, (level - 1L) * perLevel, Double::sum);
    }

    private static Node requireNode(String id) {
        Node node = NODES.get(normalize(id));
        if (node == null) throw new IllegalArgumentException("Unknown skill-tree node: " + id);
        return node;
    }

    private static String normalize(String id) {
        if (id == null) throw new IllegalArgumentException("ID is required.");
        String value = id.trim().toLowerCase(java.util.Locale.ROOT);
        if (!value.matches("[a-z0-9][a-z0-9_-]{0,31}")) throw new IllegalArgumentException("Invalid ID: " + id);
        return value;
    }

    private static Map<String, Node> nodes() {
        Map<String, Node> result = new LinkedHashMap<>();
        add(result, new Node("endurance", 1, null, Map.of("health", 2.0D, "stamina", 5.0D)));
        add(result, new Node("fortitude", 1, "endurance", Map.of("health", 2.0D, "defence", 0.02D)));
        add(result, new Node("precision", 1, null, Map.of("damage", 0.03D)));
        add(result, new Node("efficient_miner", 1, null, Map.of("mining_speed", 0.05D)));
        add(result, new Node("resourcefulness", 1, null, Map.of("gathering_yield", 0.03D)));
        add(result, new Node("trailblazer", 1, "precision", Map.of("stamina", 10.0D, "damage", 0.02D)));
        return Map.copyOf(result);
    }

    private static void add(Map<String, Node> target, Node node) { target.put(node.id(), node); }

    private static Map<String, Map<String, Double>> bonuses() {
        return Map.of(
                "vanguard", Map.of("health", 4.0D, "defence", 0.03D),
                "scout", Map.of("stamina", 15.0D, "damage", 0.02D),
                "artisan", Map.of("gathering_yield", 0.05D, "mining_speed", 0.03D));
    }

    public enum PurchaseResult { UNLOCKED, ALREADY_UNLOCKED, PREREQUISITE_REQUIRED, INSUFFICIENT_POINTS }
    public enum RespecResult { RESET, CONFIRMATION_REQUIRED }
    public record Node(String id, int cost, String prerequisite, Map<String, Double> attributes) {
        public Node {
            Objects.requireNonNull(id, "id");
            if (cost < 1) throw new IllegalArgumentException("Node cost must be positive.");
            attributes = Map.copyOf(attributes);
        }
    }
    public record BuildSnapshot(Map<String, Long> nodes, long specialisation, long respecCount) {
        public BuildSnapshot { nodes = Map.copyOf(nodes); }
    }
    public record DerivedAttributes(Map<String, Double> values, int prestige) {
        public double value(String attribute) { return values.getOrDefault(attribute, 0.0D); }
    }
}
