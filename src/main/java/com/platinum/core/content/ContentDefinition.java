package com.platinum.core.content;

import java.util.Map;
import java.util.Objects;

/**
 * Minimal canonical content record. Gameplay rules remain server-owned;
 * asset references identify platform-specific presentation outputs.
 */
public record ContentDefinition(
        ContentId id,
        ContentKind kind,
        int schemaVersion,
        Map<String, String> assetReferences
) {
    public ContentDefinition {
        Objects.requireNonNull(id, "id");
        Objects.requireNonNull(kind, "kind");
        if (schemaVersion < 1) {
            throw new IllegalArgumentException("schemaVersion must be positive");
        }
        assetReferences = Map.copyOf(Objects.requireNonNull(assetReferences, "assetReferences"));
        assetReferences.forEach((platform, reference) -> {
            if (platform == null || platform.isBlank()
                    || reference == null || reference.isBlank()) {
                throw new IllegalArgumentException("Asset platform and reference must be non-blank");
            }
        });
    }
}
