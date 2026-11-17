package com.platinum.core.content;

import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.TreeMap;
import java.util.TreeSet;

/**
 * Versioned, platform-neutral content contract.
 *
 * Attributes hold finite numeric base values (for example health, speed or
 * durability); tags support classification; extension references connect
 * optional behaviour, interaction, progression and reward profiles without
 * coupling the content registry to those engines.
 */
public record ContentDefinition(
        ContentId id,
        ContentKind kind,
        int schemaVersion,
        Map<String, String> assetReferences,
        String displayName,
        Set<String> tags,
        Map<String, Double> attributes,
        Map<String, String> extensionReferences
) {
    public static final int CURRENT_SCHEMA_VERSION = 2;

    /** Backwards-compatible constructor for content that has not yet received full metadata. */
    public ContentDefinition(ContentId id, ContentKind kind, int schemaVersion,
                             Map<String, String> assetReferences) {
        this(id, kind, schemaVersion, assetReferences, "", Set.of(), Map.of(), Map.of());
    }

    public ContentDefinition {
        Objects.requireNonNull(id, "id");
        Objects.requireNonNull(kind, "kind");
        if (schemaVersion < 1 || schemaVersion > CURRENT_SCHEMA_VERSION) {
            throw new IllegalArgumentException("Unsupported content schema version: " + schemaVersion);
        }
        displayName = Objects.requireNonNull(displayName, "displayName").trim();

        assetReferences = Map.copyOf(new TreeMap<>(
                Objects.requireNonNull(assetReferences, "assetReferences")));
        assetReferences.forEach((platform, reference) -> {
            if (platform == null || !platform.matches("[a-z0-9][a-z0-9._-]*")
                    || reference == null || reference.isBlank()) {
                throw new IllegalArgumentException("Invalid platform asset reference");
            }
        });

        TreeSet<String> normalizedTags = new TreeSet<>();
        for (String tag : Objects.requireNonNull(tags, "tags")) {
            if (tag == null || !tag.matches("[a-z0-9][a-z0-9._-]*")) {
                throw new IllegalArgumentException("Invalid content tag: " + tag);
            }
            normalizedTags.add(tag);
        }
        tags = Set.copyOf(normalizedTags);

        attributes = Map.copyOf(new TreeMap<>(Objects.requireNonNull(attributes, "attributes")));
        attributes.forEach((key, value) -> {
            if (key == null || !key.matches("[a-z0-9][a-z0-9._-]*")
                    || value == null || !Double.isFinite(value)) {
                throw new IllegalArgumentException("Invalid content attribute: " + key);
            }
        });

        extensionReferences = Map.copyOf(new TreeMap<>(
                Objects.requireNonNull(extensionReferences, "extensionReferences")));
        extensionReferences.forEach((key, value) -> {
            if (key == null || !key.matches("[a-z0-9][a-z0-9._-]*")
                    || value == null || value.isBlank()) {
                throw new IllegalArgumentException("Invalid content extension reference: " + key);
            }
            try {
                ContentId.parse(value);
            } catch (IllegalArgumentException invalidId) {
                throw new IllegalArgumentException("Extension reference must be a namespaced content ID: " + key,
                        invalidId);
            }
        });
    }
}
