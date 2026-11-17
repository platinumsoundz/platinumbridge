package com.platinum.core.content;

import com.platinum.core.pack.PackVersion;

import java.util.Objects;

/** Validated, versioned manifest for an independently namespaced content pack. */
public record ContentPackManifest(String id, String name, String description,
                                  PackVersion version, int schemaVersion,
                                  String contentDirectory) {
    public static final int CURRENT_SCHEMA_VERSION = 1;

    public ContentPackManifest {
        id = required(id, "id");
        if (!id.equals(id.toLowerCase(java.util.Locale.ROOT))
                || !id.matches("[a-z0-9][a-z0-9._-]{0,63}")) {
            throw new IllegalArgumentException("Pack ID must be a safe lowercase namespace.");
        }
        name = required(name, "name");
        if (name.length() > 128 || name.chars().anyMatch(Character::isISOControl))
            throw new IllegalArgumentException("Pack name is too long or contains control characters.");
        description = description == null ? "" : description.trim();
        if (description.length() > 512 || description.chars().anyMatch(Character::isISOControl))
            throw new IllegalArgumentException("Pack description is too long or contains control characters.");
        Objects.requireNonNull(version, "version");
        if (schemaVersion != CURRENT_SCHEMA_VERSION) {
            throw new IllegalArgumentException("Unsupported content-pack manifest schema: " + schemaVersion);
        }
        contentDirectory = contentDirectory == null || contentDirectory.isBlank()
                ? "content" : contentDirectory.trim();
        if (!contentDirectory.matches("[a-zA-Z0-9._-]{1,64}")
                || contentDirectory.equals(".") || contentDirectory.equals("..")) {
            throw new IllegalArgumentException("Content directory must be one safe relative path segment.");
        }
    }

    private static String required(String value, String label) {
        Objects.requireNonNull(value, label);
        String clean = value.trim();
        if (clean.isBlank()) throw new IllegalArgumentException(label + " is required.");
        return clean;
    }
}
