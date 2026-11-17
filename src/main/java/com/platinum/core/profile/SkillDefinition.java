package com.platinum.core.profile;

import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

/** Immutable, versionable metadata and progression rules for one native skill. */
public record SkillDefinition(
        String id,
        String displayName,
        Category category,
        long baseXpPerLevel,
        long incrementPerLevel,
        int maximumLevel,
        Set<String> linkedAttributes,
        Map<String, Double> attributeBonusesPerLevel,
        Set<String> rewardSourceIds) {

    /** Declares supported stat links and their explicit per-level contribution values. */
    public enum Category { COMBAT, GATHERING, CRAFTING, MOVEMENT, GENERAL }

    private static final Set<String> SUPPORTED_ATTRIBUTES = Set.of(
            "health", "stamina", "mining_speed", "gathering_yield", "damage", "defence");
    private static final Set<String> SUPPORTED_REWARD_SOURCES = Set.of(
            "projectile.hit", "mob-kill.hostile", "boss.contribution", "damage.defended", "block-break.farming",
            "block-break.foraging", "block-break.mining", "fishing.catch",
            "block-break.excavation", "movement.milestone", "potion.brew", "potion.throw",
            "potion.consume", "item.enchant");

    /** Compatibility constructor for existing definitions using Platinum's default per-level effects. */
    public SkillDefinition(String id, String displayName, Category category,
                           long baseXpPerLevel, long incrementPerLevel, int maximumLevel,
                           Set<String> linkedAttributes, Set<String> rewardSourceIds) {
        this(id, displayName, category, baseXpPerLevel, incrementPerLevel, maximumLevel,
                linkedAttributes, defaultBonuses(id, linkedAttributes), rewardSourceIds);
    }

    public SkillDefinition {
        id = normalizeId(id);
        displayName = requireText(displayName, "displayName");
        if (displayName.length() > 64) throw new IllegalArgumentException("Skill display name exceeds 64 characters.");
        category = Objects.requireNonNull(category, "category");
        if (baseXpPerLevel < 1 || incrementPerLevel < 0 || maximumLevel < 1) {
            throw new IllegalArgumentException("Invalid per-skill XP curve.");
        }
        linkedAttributes = immutableIds(linkedAttributes, "linkedAttributes");
        attributeBonusesPerLevel = immutableBonuses(attributeBonusesPerLevel);
        if (!linkedAttributes.containsAll(attributeBonusesPerLevel.keySet())) {
            throw new IllegalArgumentException("Skill stat bonuses must use declared linked attributes: " + id);
        }
        rewardSourceIds = immutableIds(rewardSourceIds, "rewardSourceIds");
        if (!SUPPORTED_ATTRIBUTES.containsAll(linkedAttributes)) {
            throw new IllegalArgumentException("Skill links to an unknown character attribute: " + linkedAttributes);
        }
        if (!SUPPORTED_REWARD_SOURCES.containsAll(rewardSourceIds)) {
            throw new IllegalArgumentException("Skill declares an unsupported reward source: " + rewardSourceIds);
        }
    }

    public static SkillDefinition defaults(String rawId, long baseXp, long increment, int maximumLevel) {
        String id = normalizeId(rawId);
        Category category = switch (id) {
            case "archery", "fighting", "defense" -> Category.COMBAT;
            case "farming", "foraging", "mining", "fishing", "excavation" -> Category.GATHERING;
            case "alchemy", "enchanting" -> Category.CRAFTING;
            case "agility" -> Category.MOVEMENT;
            default -> Category.GENERAL;
        };
        Set<String> attributes = switch (id) {
            case "defense" -> Set.of("defence");
            case "farming", "foraging" -> Set.of("gathering_yield");
            case "mining" -> Set.of("mining_speed");
            case "agility" -> Set.of("stamina");
            default -> Set.of();
        };
        Set<String> rewards = switch (id) {
            case "archery" -> Set.of("projectile.hit");
            case "fighting" -> Set.of("mob-kill.hostile", "boss.contribution");
            case "defense" -> Set.of("damage.defended");
            case "farming" -> Set.of("block-break.farming");
            case "foraging" -> Set.of("block-break.foraging");
            case "mining" -> Set.of("block-break.mining");
            case "fishing" -> Set.of("fishing.catch");
            case "excavation" -> Set.of("block-break.excavation");
            case "agility" -> Set.of("movement.milestone");
            case "alchemy" -> Set.of("potion.brew", "potion.throw", "potion.consume");
            case "enchanting" -> Set.of("item.enchant");
            default -> Set.of();
        };
        return new SkillDefinition(id, titleCase(id), category, baseXp, increment, maximumLevel,
                attributes, defaultBonuses(id, attributes), rewards);
    }

    /** True only when this definition explicitly permits the supplied gameplay reward source. */
    public boolean acceptsRewardSource(String sourceId) {
        if (sourceId == null || sourceId.isBlank()) return false;
        return rewardSourceIds.contains(sourceId.trim().toLowerCase(Locale.ROOT));
    }

    private static Map<String, Double> defaultBonuses(String rawId, Set<String> linkedAttributes) {
        String id = normalizeId(rawId);
        Map<String, Double> defaults = switch (id) {
            case "defense" -> Map.of("defence", 0.01D);
            case "agility" -> Map.of("stamina", 0.5D);
            case "mining" -> Map.of("mining_speed", 0.01D);
            case "farming" -> Map.of("gathering_yield", 0.01D);
            case "foraging" -> Map.of("gathering_yield", 0.005D);
            default -> Map.of();
        };
        Map<String, Double> selected = new LinkedHashMap<>();
        defaults.forEach((attribute, amount) -> {
            if (linkedAttributes.contains(attribute)) selected.put(attribute, amount);
        });
        return Map.copyOf(selected);
    }

    private static Map<String, Double> immutableBonuses(Map<String, Double> values) {
        Objects.requireNonNull(values, "attributeBonusesPerLevel");
        Map<String, Double> copy = new LinkedHashMap<>();
        values.forEach((rawId, amount) -> {
            String id = requireText(rawId, "attribute bonus ID").toLowerCase(Locale.ROOT);
            if (!SUPPORTED_ATTRIBUTES.contains(id) || amount == null
                    || !Double.isFinite(amount) || amount < 0.0D || amount > 10.0D) {
                throw new IllegalArgumentException("Invalid per-level skill attribute bonus: " + rawId);
            }
            copy.put(id, amount);
        });
        return Map.copyOf(copy);
    }

    public static String normalizeId(String raw) {
        String id = requireText(raw, "id").toLowerCase(Locale.ROOT);
        if (!id.matches("[a-z0-9][a-z0-9_-]{0,31}")) {
            throw new IllegalArgumentException("Invalid skill ID: " + raw);
        }
        return id;
    }

    private static Set<String> immutableIds(Set<String> values, String name) {
        Objects.requireNonNull(values, name);
        LinkedHashSet<String> copy = new LinkedHashSet<>();
        for (String value : values) {
            String id = requireText(value, name + " entry").toLowerCase(Locale.ROOT);
            if (!id.matches("[a-z0-9][a-z0-9._-]{0,63}")) {
                throw new IllegalArgumentException("Invalid " + name + " entry: " + value);
            }
            copy.add(id);
        }
        return Set.copyOf(copy);
    }

    private static String titleCase(String id) {
        if ("defense".equals(id)) return "Defence";
        String[] parts = id.split("[-_]");
        StringBuilder result = new StringBuilder();
        for (String part : parts) {
            if (result.length() > 0) result.append(' ');
            if (!part.isEmpty()) result.append(Character.toUpperCase(part.charAt(0))).append(part.substring(1));
        }
        return result.toString();
    }

    private static String requireText(String value, String name) {
        Objects.requireNonNull(value, name);
        if (value.isBlank()) throw new IllegalArgumentException(name + " must not be blank.");
        return value.trim();
    }
}
