package com.platinum.core.content;

import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Bridges stable canonical content IDs to pre-existing server item IDs.
 *
 * Legacy IDs are deliberately retained: existing saved items and gameplay
 * checks must continue to recognise the identifiers already in circulation.
 */
public final class LegacyContentIdentityRegistry {

    private final Map<String, ContentId> byLegacyId = new ConcurrentHashMap<>();
    private final Map<ContentId, String> byContentId = new ConcurrentHashMap<>();

    public void register(ContentId contentId, String legacyId) {
        if (contentId == null) {
            throw new IllegalArgumentException("contentId cannot be null");
        }
        if (legacyId == null || !legacyId.matches("[a-z0-9][a-z0-9._-]*")) {
            throw new IllegalArgumentException("Invalid legacy content ID: " + legacyId);
        }
        ContentId existingContent = byLegacyId.putIfAbsent(legacyId, contentId);
        if (existingContent != null && !existingContent.equals(contentId)) {
            throw new IllegalArgumentException("Legacy ID is already mapped: " + legacyId);
        }
        String existingLegacy = byContentId.putIfAbsent(contentId, legacyId);
        if (existingLegacy != null && !existingLegacy.equals(legacyId)) {
            byLegacyId.remove(legacyId, contentId);
            throw new IllegalArgumentException("Content ID already has a legacy identity: " + contentId);
        }
    }

    public Optional<ContentId> resolve(String legacyId) {
        return Optional.ofNullable(byLegacyId.get(legacyId));
    }

    public Optional<String> legacyIdentity(ContentId contentId) {
        return Optional.ofNullable(byContentId.get(contentId));
    }

    public Map<String, ContentId> mappings() {
        return Map.copyOf(byLegacyId);
    }
}
