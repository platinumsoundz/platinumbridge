package com.platinum.core.profile;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;

/**
 * Canonical read-only projection of character-build derived statistics.
 *
 * This provider does not modify Bukkit attributes, health, stamina, combat,
 * movement, drops or inventory. Gameplay modules must opt in through explicit
 * adapters and retain their own caps and vanilla/protection checks.
 */
public final class CharacterStatProvider {
    public enum Unit {
        HEALTH_POINTS,
        STAMINA_POINTS,
        MULTIPLIER,
        DAMAGE_REDUCTION_RATIO
    }

    public record Definition(String id, String displayName, Unit unit,
                             double baseValue, String interpretation) {
        public Definition {
            id = requireId(id);
            displayName = requireText(displayName, "displayName");
            unit = Objects.requireNonNull(unit, "unit");
            if (!Double.isFinite(baseValue)) throw new IllegalArgumentException("Stat base must be finite.");
            interpretation = requireText(interpretation, "interpretation");
        }
    }

    public record Value(Definition definition, double value, double bonus,
                        Map<String, Double> sources) {
        public Value {
            definition = Objects.requireNonNull(definition, "definition");
            if (!Double.isFinite(value) || !Double.isFinite(bonus)) {
                throw new IllegalArgumentException("Character stat values must be finite.");
            }
            Map<String, Double> copiedSources = new LinkedHashMap<>();
            double sourceTotal = 0.0D;
            for (Map.Entry<String, Double> entry : Objects.requireNonNull(sources, "sources").entrySet()) {
                String sourceId = requireSourceId(entry.getKey());
                Double amount = entry.getValue();
                if (amount == null || !Double.isFinite(amount)) {
                    throw new IllegalArgumentException("Character stat source values must be finite.");
                }
                if (copiedSources.putIfAbsent(sourceId, amount) != null) {
                    throw new IllegalArgumentException("Duplicate character stat source ID: " + sourceId);
                }
                sourceTotal += amount;
            }
            if (!Double.isFinite(sourceTotal) || !approximatelyEqual(sourceTotal, bonus)
                    || !approximatelyEqual(definition.baseValue() + bonus, value)) {
                throw new IllegalArgumentException("Character stat value, bonus and source breakdown must reconcile.");
            }
            sources = Collections.unmodifiableMap(copiedSources);
        }

        public Value(Definition definition, double value, double bonus) {
            this(definition, value, bonus, Map.of());
        }
    }

    public record Snapshot(boolean enabled, Map<String, Value> values, int prestige) {
        public Snapshot {
            Map<String, Value> copiedValues = new LinkedHashMap<>();
            Objects.requireNonNull(values, "values").forEach((rawId, value) -> {
                String id = requireId(rawId);
                if (!DEFINITIONS.containsKey(id)) {
                    throw new IllegalArgumentException("Unknown character stat in snapshot: " + id);
                }
                Objects.requireNonNull(value, "stat value");
                if (!id.equals(value.definition().id())) {
                    throw new IllegalArgumentException("Character stat map key does not match its definition: " + id);
                }
                copiedValues.put(id, value);
            });
            if (enabled && !copiedValues.keySet().equals(DEFINITIONS.keySet())) {
                throw new IllegalArgumentException("Enabled character stat snapshots must contain every canonical stat.");
            }
            values = Collections.unmodifiableMap(copiedValues);
            if (!enabled && !values.isEmpty()) {
                throw new IllegalArgumentException("Disabled character stats cannot expose active values.");
            }
            if (prestige < 0) throw new IllegalArgumentException("Prestige cannot be negative.");
        }

        public Optional<Value> find(String statId) {
            return Optional.ofNullable(values.get(requireId(statId)));
        }

        public double valueOrBase(String statId) {
            Definition definition = DEFINITIONS.get(requireId(statId));
            if (definition == null) throw new IllegalArgumentException("Unknown character stat: " + statId);
            return find(statId).map(Value::value).orElse(definition.baseValue());
        }
    }

    private static final Map<String, Definition> DEFINITIONS = createDefinitions();
    private final CharacterBuildService builds;

    public CharacterStatProvider(CharacterBuildService builds) {
        this.builds = Objects.requireNonNull(builds, "builds");
    }

    public Map<String, Definition> definitions() {
        return DEFINITIONS;
    }

    /**
     * When the Character Builds module/feature is unavailable, the snapshot
     * exposes no active bonuses and consumers can retain their native defaults.
     */
    public Snapshot snapshot(PlayerProfile profile, boolean enabled) {
        Objects.requireNonNull(profile, "profile");
        if (!enabled) return new Snapshot(false, Map.of(), 0);

        CharacterBuildService.DerivedAttributes derived = builds.derivedAttributes(profile);
        Map<String, Value> values = new LinkedHashMap<>();
        for (Definition definition : DEFINITIONS.values()) {
            double value = derived.value(definition.id());
            values.put(definition.id(), new Value(definition, value, value - definition.baseValue(),
                    derived.sourcesFor(definition.id())));
        }
        return new Snapshot(true, values, derived.prestige());
    }

    private static Map<String, Definition> createDefinitions() {
        Map<String, Definition> values = new LinkedHashMap<>();
        add(values, new Definition("health", "Maximum Health", Unit.HEALTH_POINTS, 20.0D,
                "Health points (20 points = 10 hearts); Character Build applies a bounded native maximum-health bonus without healing the player."));
        add(values, new Definition("stamina", "Stamina", Unit.STAMINA_POINTS, 100.0D,
                "A derived stamina capacity; Survival applies it through the shared stamina owner with a 100–200 point cap."));
        add(values, new Definition("mining_speed", "Mining Speed", Unit.MULTIPLIER, 1.0D,
                "A multiplier recommendation; consumers must preserve tool, block, region and anti-farm rules."));
        add(values, new Definition("gathering_yield", "Gathering Yield", Unit.MULTIPLIER, 1.0D,
                "A multiplier recommendation; consumers must preserve natural-resource and drop transaction rules."));
        add(values, new Definition("damage", "Outgoing Damage", Unit.MULTIPLIER, 1.0D,
                "A multiplier recommendation; combat consumers must enforce PvP, boss and weapon limits."));
        add(values, new Definition("defence", "Damage Defence", Unit.DAMAGE_REDUCTION_RATIO, 0.0D,
                "A reduction ratio recommendation; combat consumers must define a bounded policy before applying it."));
        return Collections.unmodifiableMap(values);
    }

    private static boolean approximatelyEqual(double left, double right) {
        double tolerance = Math.max(1.0E-9D, Math.max(Math.abs(left), Math.abs(right)) * 1.0E-9D);
        return Math.abs(left - right) <= tolerance;
    }

    private static void add(Map<String, Definition> values, Definition definition) {
        if (values.putIfAbsent(definition.id(), definition) != null) {
            throw new IllegalStateException("Duplicate character stat definition: " + definition.id());
        }
    }

    private static String requireSourceId(String value) {
        String id = requireText(value, "sourceId").toLowerCase(java.util.Locale.ROOT);
        if (id.length() > 96 || !id.matches("[a-z0-9][a-z0-9._:-]{0,95}")) {
            throw new IllegalArgumentException("Invalid character stat source ID.");
        }
        return id;
    }

    private static String requireId(String value) {
        String id = requireText(value, "statId").toLowerCase(java.util.Locale.ROOT);
        if (!id.matches("[a-z][a-z0-9_]{0,31}")) throw new IllegalArgumentException("Invalid character stat ID.");
        return id;
    }

    private static String requireText(String value, String name) {
        Objects.requireNonNull(value, name);
        if (value.isBlank()) throw new IllegalArgumentException(name + " must not be blank.");
        return value.trim();
    }
}
