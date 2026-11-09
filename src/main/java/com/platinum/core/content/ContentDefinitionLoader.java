package com.platinum.core.content;

import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.InvalidConfigurationException;
import org.bukkit.configuration.file.YamlConfiguration;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Set;
import java.util.logging.Logger;
import java.util.stream.Stream;

/** Loads optional content YAML files; one invalid file cannot block later definitions. */
public final class ContentDefinitionLoader {
    public record LoadSummary(int loaded, int rejected) { }
    private ContentDefinitionLoader() { }

    public static LoadSummary loadDirectory(Path directory, ContentRegistry registry, Logger logger)
            throws IOException {
        Files.createDirectories(directory);
        int loaded = 0;
        int rejected = 0;
        try (Stream<Path> files = Files.list(directory)) {
            for (Path file : files.filter(Files::isRegularFile)
                    .filter(path -> path.getFileName().toString().toLowerCase(java.util.Locale.ROOT).endsWith(".yml"))
                    .sorted().toList()) {
                try {
                    YamlConfiguration yaml = new YamlConfiguration();
                    try {
                        yaml.load(file.toFile());
                    } catch (InvalidConfigurationException invalidYaml) {
                        throw new IOException("Invalid YAML", invalidYaml);
                    }
                    registry.register(parse(yaml));
                    loaded++;
                } catch (Exception invalidDefinition) {
                    rejected++;
                    logger.warning("Skipped content definition " + file.getFileName()
                            + ": " + safeMessage(invalidDefinition));
                }
            }
        }
        return new LoadSummary(loaded, rejected);
    }

    static ContentDefinition parse(YamlConfiguration yaml) {
        if (yaml == null) throw new IllegalArgumentException("Content YAML is required.");
        String rawId = yaml.getString("id");
        String rawKind = yaml.getString("kind");
        if (rawId == null || rawKind == null) {
            throw new IllegalArgumentException("Content definition requires id and kind.");
        }
        ContentId id = ContentId.parse(rawId);
        ContentKind kind;
        try {
            kind = ContentKind.valueOf(rawKind.trim().toUpperCase(java.util.Locale.ROOT));
        } catch (IllegalArgumentException invalidKind) {
            throw new IllegalArgumentException("Unknown content kind: " + rawKind, invalidKind);
        }
        int schema = yaml.getInt("schema-version", 0);
        String displayName = yaml.getString("display-name", "");
        Set<String> tags = new LinkedHashSet<>(yaml.getStringList("tags"));
        Map<String, String> assets = stringMap(yaml.getConfigurationSection("assets"));
        Map<String, Double> attributes = numericMap(yaml.getConfigurationSection("attributes"));
        Map<String, String> references = stringMap(yaml.getConfigurationSection("references"));
        return new ContentDefinition(id, kind, schema, assets, displayName, tags, attributes, references);
    }

    private static Map<String, String> stringMap(ConfigurationSection section) {
        Map<String, String> values = new LinkedHashMap<>();
        if (section == null) return values;
        for (String key : section.getKeys(false)) {
            if (section.isConfigurationSection(key)) {
                throw new IllegalArgumentException("Nested values are not supported in this content map: " + key);
            }
            String value = section.getString(key);
            if (value == null) throw new IllegalArgumentException("Content map value must be text: " + key);
            values.put(key, value);
        }
        return values;
    }

    private static Map<String, Double> numericMap(ConfigurationSection section) {
        Map<String, Double> values = new LinkedHashMap<>();
        if (section != null) flattenNumbers(section, "", values);
        return values;
    }

    private static void flattenNumbers(ConfigurationSection section, String prefix,
                                       Map<String, Double> values) {
        for (String key : section.getKeys(false)) {
            String fullKey = prefix.isEmpty() ? key : prefix + "." + key;
            if (section.isConfigurationSection(key)) {
                flattenNumbers(section.getConfigurationSection(key), fullKey, values);
                continue;
            }
            Object raw = section.get(key);
            if (!(raw instanceof Number number) || !Double.isFinite(number.doubleValue())) {
                throw new IllegalArgumentException("Content attribute must be a finite number: " + fullKey);
            }
            values.put(fullKey, number.doubleValue());
        }
    }

    private static String safeMessage(Exception failure) {
        String message = failure.getMessage();
        if (message == null || message.isBlank()) message = failure.getClass().getSimpleName();
        return message.length() > 200 ? message.substring(0, 200) : message;
    }
}
