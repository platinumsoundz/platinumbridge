package com.platinum.core.content;

import com.platinum.core.identity.IdentityKey;

import java.util.Map;
import java.util.Objects;
import java.util.TreeMap;
import java.util.UUID;

/**
 * One player-owned instance of a canonical content definition.
 *
 * Multiple creatures of the same species or multiple vehicles of the same
 * model have distinct instance IDs and independent progression/state.
 */
public record ContentInstance(
        UUID instanceId,
        ContentId contentId,
        int level,
        long experience,
        String customName,
        Map<String, Double> attributes,
        Map<String, String> metadata
) {
    public ContentInstance {
        Objects.requireNonNull(instanceId, "instanceId");
        Objects.requireNonNull(contentId, "contentId");
        if (level < 1) throw new IllegalArgumentException("Content instance level must be at least one.");
        if (experience < 0L) throw new IllegalArgumentException("Content instance XP cannot be negative.");
        customName = Objects.requireNonNull(customName, "customName").trim();
        if (customName.length() > 64) throw new IllegalArgumentException("Content instance name exceeds 64 characters.");

        attributes = Map.copyOf(new TreeMap<>(Objects.requireNonNull(attributes, "attributes")));
        if (attributes.size() > 64) throw new IllegalArgumentException("Too many content instance attributes.");
        attributes.forEach((key, value) -> {
            if (key == null || !key.matches("[a-z0-9][a-z0-9._-]*")
                    || value == null || !Double.isFinite(value)) {
                throw new IllegalArgumentException("Invalid content instance attribute: " + key);
            }
        });

        metadata = Map.copyOf(new TreeMap<>(Objects.requireNonNull(metadata, "metadata")));
        if (metadata.size() > 64) throw new IllegalArgumentException("Too many content instance metadata fields.");
        metadata.forEach((key, value) -> {
            if (key == null || !key.matches("[a-z0-9][a-z0-9._-]*")
                    || value == null || value.length() > 512) {
                throw new IllegalArgumentException("Invalid content instance metadata: " + key);
            }
        });
    }

    /** Stable identity for this individual instance, distinct from its content definition. */
    public IdentityKey identityKey() {
        return IdentityKey.contentInstance(instanceId);
    }

    public static ContentInstance create(ContentId contentId) {
        return new ContentInstance(UUID.randomUUID(), contentId, 1, 0L, "", Map.of(), Map.of());
    }
}
