package com.platinum.core.profile;

import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

/**
 * Profile-backed character build rules shared by menus, abilities and HUD.
 * Unlocks are stored in dedicated statistic keys so respec never removes
 * manually granted ability permissions or legacy unlocks.
 */
public final class CharacterBuildService {
    private static final String NODE_PREFIX = "build.tree.";

    private final int maximumLevel;
    private final int levelsPerPoint;
    private final Map<String, Node> nodes;
    private final Map<String, SkillDefinition> skillDefinitions;
    private final Map<String, Integer> specialisations;
    private final Map<String, Map<String, Double>> specialisationBonuses;

    public CharacterBuildService(int maximumLevel, int levelsPerPoint) {
        this(maximumLevel, levelsPerPoint, CharacterBuildCatalog.defaults(), defaultSkillDefinitions());
    }

    public CharacterBuildService(int maximumLevel, int levelsPerPoint, CharacterBuildCatalog catalog) {
        this(maximumLevel, levelsPerPoint, catalog, defaultSkillDefinitions());
    }

    public CharacterBuildService(int maximumLevel, int levelsPerPoint, CharacterBuildCatalog catalog,
                                 Collection<SkillDefinition> skillDefinitions) {
        if (maximumLevel < 1 || levelsPerPoint < 1) {
            throw new IllegalArgumentException("Build progression bounds must be positive.");
        }
        Objects.requireNonNull(catalog, "catalog");
        Objects.requireNonNull(skillDefinitions, "skillDefinitions");
        Map<String, SkillDefinition> configuredSkills = new LinkedHashMap<>();
        for (SkillDefinition definition : skillDefinitions) {
            Objects.requireNonNull(definition, "skill definition");
            if (configuredSkills.putIfAbsent(definition.id(), definition) != null) {
                throw new IllegalArgumentException("Duplicate skill definition: " + definition.id());
            }
        }
        this.skillDefinitions = Map.copyOf(configuredSkills);
        this.maximumLevel = maximumLevel;
        this.levelsPerPoint = levelsPerPoint;
        Map<String, Node> configuredNodes = new LinkedHashMap<>();
        catalog.nodes().forEach((id, definition) -> configuredNodes.put(id,
                new Node(definition.id(), definition.cost(), definition.prerequisite(),
                        definition.additionalPrerequisites(), definition.attributes(), definition.unlocks())));
        this.nodes = Map.copyOf(configuredNodes);
        Map<String, Integer> configuredSpecialisations = new LinkedHashMap<>();
        Map<String, Map<String, Double>> configuredBonuses = new LinkedHashMap<>();
        catalog.specialisations().forEach((id, definition) -> {
            configuredSpecialisations.put(id, definition.storageCode());
            configuredBonuses.put(id, definition.attributes());
        });
        this.specialisations = Map.copyOf(configuredSpecialisations);
        this.specialisationBonuses = Map.copyOf(configuredBonuses);
    }

    public int availablePoints(PlayerProfile profile) {
        Objects.requireNonNull(profile, "profile");
        int earned = Math.max(0, (profile.level() - 1) / levelsPerPoint);
        return Math.max(0, earned - spentPoints(profile));
    }

    public int spentPoints(PlayerProfile profile) {
        int spent = 0;
        for (Node node : nodes.values()) {
            if (isUnlocked(profile, node.id())) spent = Math.addExact(spent, node.cost());
        }
        return spent;
    }

    public Map<String, Node> skillTree() {
        return nodes;
    }

    public Map<String, Map<String, Double>> specialisationBonuses() {
        return specialisationBonuses;
    }

    public Map<String, Integer> specialisations() {
        return specialisations;
    }

    public boolean isUnlocked(PlayerProfile profile, String nodeId) {
        Node node = requireNode(nodeId);
        return profile.longStatistic(NODE_PREFIX + node.id()) == 1L;
    }

    public boolean canUnlock(PlayerProfile profile, String nodeId) {
        Node node = requireNode(nodeId);
        if (isUnlocked(profile, node.id()) || availablePoints(profile) < node.cost()) return false;
        return prerequisitesMet(profile, node);
    }

    public PurchaseResult unlock(PlayerProfile profile, String nodeId) {
        Objects.requireNonNull(profile, "profile");
        Node node = requireNode(nodeId);
        if (isUnlocked(profile, node.id())) return PurchaseResult.ALREADY_UNLOCKED;
        if (!prerequisitesMet(profile, node)) return PurchaseResult.PREREQUISITE_REQUIRED;
        if (availablePoints(profile) < node.cost()) return PurchaseResult.INSUFFICIENT_POINTS;
        profile.setLongStatistic(NODE_PREFIX + node.id(), 1L);
        return PurchaseResult.UNLOCKED;
    }

    public Set<String> missingPrerequisites(PlayerProfile profile, String nodeId) {
        Objects.requireNonNull(profile, "profile");
        Node node = requireNode(nodeId);
        return node.prerequisites().stream().filter(id -> !isUnlocked(profile, id))
                .collect(java.util.stream.Collectors.toUnmodifiableSet());
    }

    private boolean prerequisitesMet(PlayerProfile profile, Node node) {
        return node.prerequisites().stream().allMatch(id -> isUnlocked(profile, id));
    }

    /** Returns build-tree unlock entitlements; consumers must still implement their gameplay effect. */
    public Set<String> unlockedEntitlements(PlayerProfile profile) {
        Objects.requireNonNull(profile, "profile");
        Set<String> result = new java.util.LinkedHashSet<>();
        for (Node node : nodes.values()) {
            if (isUnlocked(profile, node.id())) result.addAll(node.unlocks());
        }
        return Set.copyOf(result);
    }

    public boolean declaresEntitlement(String entitlementId) {
        Objects.requireNonNull(entitlementId, "entitlementId");
        String normalized = entitlementId.trim().toLowerCase(java.util.Locale.ROOT);
        return nodes.values().stream().anyMatch(node -> node.unlocks().contains(normalized));
    }

    public boolean hasEntitlement(PlayerProfile profile, String entitlementId) {
        Objects.requireNonNull(entitlementId, "entitlementId");
        return unlockedEntitlements(profile).contains(entitlementId.trim().toLowerCase(java.util.Locale.ROOT));
    }

    public String specialisation(PlayerProfile profile) {
        long value = profile.longStatistic("build.specialisation");
        return specialisations.entrySet().stream()
                .filter(entry -> entry.getValue().longValue() == value)
                .map(Map.Entry::getKey).findFirst().orElse("");
    }

    public boolean selectSpecialisation(PlayerProfile profile, String id) {
        Objects.requireNonNull(profile, "profile");
        Integer value = specialisations.get(normalize(id));
        if (value == null) throw new IllegalArgumentException("Unknown specialisation: " + id);
        long current = profile.longStatistic("build.specialisation");
        if (current != 0L && current != value.longValue()) return false;
        profile.setLongStatistic("build.specialisation", value.longValue());
        return true;
    }

    public BuildSnapshot snapshot(PlayerProfile profile) {
        Map<String, Long> values = new LinkedHashMap<>();
        for (Node node : nodes.values()) values.put(node.id(), profile.longStatistic(NODE_PREFIX + node.id()));
        return new BuildSnapshot(Map.copyOf(values), profile.longStatistic("build.specialisation"),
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
        boolean hasChoices = profile.longStatistic("build.specialisation") != 0L
                || nodes.values().stream().anyMatch(node -> isUnlocked(profile, node.id()));
        if (!hasChoices) return RespecResult.NO_CHANGES;
        for (Node node : nodes.values()) profile.setLongStatistic(NODE_PREFIX + node.id(), 0L);
        profile.setLongStatistic("build.specialisation", 0L);
        profile.addLongStatistic("build.respec-count", 1L);
        return RespecResult.RESET;
    }

    /** Prestige is a milestone, not a destructive reset of XP or inventory. */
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

        Map<String, Map<String, Double>> sources = new LinkedHashMap<>();
        skillDefinitions.values().forEach(definition -> addSkill(values, sources, profile, definition));
        for (Node node : nodes.values()) {
            if (isUnlocked(profile, node.id())) {
                node.attributes().forEach((key, amount) -> addContribution(
                        values, sources, key, "build:" + node.id(), amount));
            }
        }
        // These two built-in passives have live consumers in the bounded PvE
        // damage adapter. Keep them in the shared stat projection so the HUD,
        // Character breakdown and combat calculation agree on their source.
        Set<String> entitlements = unlockedEntitlements(profile);
        if (entitlements.contains("passive:unyielding")) {
            addContribution(values, sources, "defence", "passive:unyielding", 0.02D);
        }
        if (entitlements.contains("passive:measured-strike")) {
            addContribution(values, sources, "damage", "passive:measured-strike", 0.02D);
        }
        String selectedSpecialisation = specialisation(profile);
        Map<String, Double> specialisation = specialisationBonuses.get(selectedSpecialisation);
        if (specialisation != null) {
            specialisation.forEach((key, amount) -> addContribution(
                    values, sources, key, "specialisation:" + selectedSpecialisation, amount));
        }
        return new DerivedAttributes(Map.copyOf(values), sources, (int) Math.min(Integer.MAX_VALUE,
                profile.longStatistic("build.prestige")));
    }

    private static void addSkill(Map<String, Double> values, Map<String, Map<String, Double>> sources,
                                 PlayerProfile profile, SkillDefinition definition) {
        long experience = profile.longStatistic("skills." + definition.id() + ".experience");
        long level = SkillProgressionService.levelForExperience(definition, experience);
        long levelsEarned = level - 1L;
        definition.attributeBonusesPerLevel().forEach((attribute, perLevel) -> {
            double amount = levelsEarned * perLevel;
            if (Double.isFinite(amount) && amount > 0.0D) {
                addContribution(values, sources, attribute, "skill:" + definition.id(), amount);
            }
        });
    }

    private static Collection<SkillDefinition> defaultSkillDefinitions() {
        return SkillProgressionService.DEFAULT_SKILLS.stream().sorted()
                .map(id -> SkillDefinition.defaults(id, 50L, 25L, 10_000)).toList();
    }

    private static void addContribution(Map<String, Double> values,
                                         Map<String, Map<String, Double>> sources,
                                         String attribute, String source, double amount) {
        values.merge(attribute, amount, Double::sum);
        sources.computeIfAbsent(attribute, ignored -> new LinkedHashMap<>())
                .merge(source, amount, Double::sum);
    }

    private Node requireNode(String id) {
        Node node = nodes.get(normalize(id));
        if (node == null) throw new IllegalArgumentException("Unknown skill-tree node: " + id);
        return node;
    }

    private static String normalize(String id) {
        if (id == null) throw new IllegalArgumentException("ID is required.");
        String value = id.trim().toLowerCase(java.util.Locale.ROOT);
        if (!value.matches("[a-z0-9][a-z0-9_-]{0,31}")) throw new IllegalArgumentException("Invalid ID: " + id);
        return value;
    }

    public enum PurchaseResult { UNLOCKED, ALREADY_UNLOCKED, PREREQUISITE_REQUIRED, INSUFFICIENT_POINTS }
    public enum RespecResult { RESET, CONFIRMATION_REQUIRED, NO_CHANGES }
    public record Node(String id, int cost, String prerequisite, Set<String> additionalPrerequisites,
                       Map<String, Double> attributes, Set<String> unlocks) {
        public Node(String id, int cost, String prerequisite, Map<String, Double> attributes) {
            this(id, cost, prerequisite, Set.of(), attributes, Set.of());
        }
        public Node {
            Objects.requireNonNull(id, "id");
            if (cost < 1) throw new IllegalArgumentException("Node cost must be positive.");
            additionalPrerequisites = Set.copyOf(additionalPrerequisites);
            attributes = Map.copyOf(attributes);
            unlocks = Set.copyOf(unlocks);
        }
        public Set<String> prerequisites() {
            Set<String> result = new java.util.LinkedHashSet<>();
            if (prerequisite != null) result.add(prerequisite);
            result.addAll(additionalPrerequisites);
            return Set.copyOf(result);
        }
    }
    public record BuildSnapshot(Map<String, Long> nodes, long specialisation, long respecCount) {
        public BuildSnapshot { nodes = Map.copyOf(nodes); }
    }
    public record DerivedAttributes(Map<String, Double> values,
                                     Map<String, Map<String, Double>> sources,
                                     int prestige) {
        public DerivedAttributes {
            values = Map.copyOf(values);
            Map<String, Map<String, Double>> copiedSources = new LinkedHashMap<>();
            sources.forEach((attribute, contributions) ->
                    copiedSources.put(attribute, Map.copyOf(contributions)));
            sources = Map.copyOf(copiedSources);
        }
        public double value(String attribute) { return values.getOrDefault(attribute, 0.0D); }
        public Map<String, Double> sourcesFor(String attribute) {
            return sources.getOrDefault(attribute, Map.of());
        }
    }
}
