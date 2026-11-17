package com.platinum.core.profile;

import org.bukkit.configuration.ConfigurationSection;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

/** Loads and validates the configured skill definitions while preserving legacy IDs. */
public final class SkillDefinitionCatalog {
    public static final int MAX_SKILLS_WITH_CURRENT_MENU = 12;
    private final Map<String, SkillDefinition> definitions;

    private SkillDefinitionCatalog(Map<String, SkillDefinition> definitions) {
        this.definitions = Collections.unmodifiableMap(new LinkedHashMap<>(definitions));
    }

    public static SkillDefinitionCatalog fromConfig(ConfigurationSection config) {
        Objects.requireNonNull(config, "config");
        List<String> configuredIds = config.getStringList("core.skills.catalogue");
        if (configuredIds.isEmpty()) configuredIds = SkillProgressionService.DEFAULT_SKILLS.stream().sorted().toList();

        long sharedBase = Math.max(1L, config.getLong("core.skills.base-xp-per-level", 50L));
        long sharedIncrement = Math.max(0L, config.getLong("core.skills.increment-per-level", 25L));
        int sharedMaximum = Math.max(1, config.getInt("core.skills.maximum-level", 10_000));

        Map<String, SkillDefinition> definitions = new LinkedHashMap<>();
        for (String rawId : configuredIds) {
            String id = SkillDefinition.normalizeId(rawId);
            if (definitions.containsKey(id)) {
                throw new IllegalArgumentException("Duplicate configured skill ID: " + id);
            }
            SkillDefinition defaults = SkillDefinition.defaults(id, sharedBase, sharedIncrement, sharedMaximum);
            String basePath = "core.skills.definitions." + id;
            ConfigurationSection section = config.getConfigurationSection(basePath);
            String displayName = section == null ? defaults.displayName()
                    : section.getString("display-name", defaults.displayName());
            SkillDefinition.Category category = defaults.category();
            if (section != null && section.contains("category")) {
                try {
                    category = SkillDefinition.Category.valueOf(
                            section.getString("category", "").trim().toUpperCase(Locale.ROOT));
                } catch (IllegalArgumentException invalid) {
                    throw new IllegalArgumentException("Invalid skill category for " + id + ".", invalid);
                }
            }
            long base = section == null ? sharedBase : section.getLong("base-xp-per-level", sharedBase);
            long increment = section == null ? sharedIncrement : section.getLong("increment-per-level", sharedIncrement);
            int maximum = section == null ? sharedMaximum : section.getInt("maximum-level", sharedMaximum);
            Set<String> attributes = section == null || !section.contains("linked-attributes")
                    ? defaults.linkedAttributes()
                    : new LinkedHashSet<>(section.getStringList("linked-attributes"));
            Map<String, Double> attributeBonuses = new LinkedHashMap<>(defaults.attributeBonusesPerLevel());
            if (section != null && section.contains("attribute-bonuses-per-level")) {
                ConfigurationSection bonusSection = section.getConfigurationSection("attribute-bonuses-per-level");
                if (bonusSection == null) {
                    throw new IllegalArgumentException("Skill attribute-bonuses-per-level must be a section for " + id + ".");
                }
                attributeBonuses = new LinkedHashMap<>();
                for (String attribute : bonusSection.getKeys(false)) {
                    Object raw = bonusSection.get(attribute);
                    if (!(raw instanceof Number number)) {
                        throw new IllegalArgumentException("Skill attribute bonus must be numeric: " + id + "." + attribute);
                    }
                    attributeBonuses.put(attribute, number.doubleValue());
                }
            } else {
                // Preserve the shipped balance while allowing an owner to narrow
                // linked attributes without leaving stale default bonuses behind.
                attributeBonuses.entrySet().removeIf(entry -> !attributes.contains(entry.getKey()));
            }
            Set<String> rewardSources = section == null || !section.contains("reward-sources")
                    ? defaults.rewardSourceIds()
                    : new LinkedHashSet<>(section.getStringList("reward-sources"));

            SkillDefinition definition = new SkillDefinition(
                    id, displayName, category, base, increment, maximum,
                    attributes, attributeBonuses, rewardSources);
            definitions.put(id, definition);
        }
        if (definitions.isEmpty()) throw new IllegalArgumentException("The skill catalogue must not be empty.");
        if (definitions.size() > MAX_SKILLS_WITH_CURRENT_MENU) {
            throw new IllegalArgumentException("The current skill menu supports at most "
                    + MAX_SKILLS_WITH_CURRENT_MENU + " skills; add menu pagination before expanding the catalogue.");
        }
        ConfigurationSection configuredDefinitions = config.getConfigurationSection("core.skills.definitions");
        if (configuredDefinitions != null) {
            for (String configuredId : configuredDefinitions.getKeys(false)) {
                String id = SkillDefinition.normalizeId(configuredId);
                if (!definitions.containsKey(id)) {
                    throw new IllegalArgumentException("Skill definition is not present in core.skills.catalogue: " + id);
                }
            }
        }
        return new SkillDefinitionCatalog(definitions);
    }

    public Map<String, SkillDefinition> definitions() {
        return definitions;
    }

    public List<SkillDefinition> ordered() {
        return definitions.values().stream().sorted(java.util.Comparator.comparing(SkillDefinition::id)).toList();
    }

    public Set<String> ids() {
        return definitions.keySet();
    }

    public SkillDefinition require(String id) {
        String normalized = SkillDefinition.normalizeId(id);
        SkillDefinition definition = definitions.get(normalized);
        if (definition == null) throw new IllegalArgumentException("Unknown skill: " + id);
        return definition;
    }
}
