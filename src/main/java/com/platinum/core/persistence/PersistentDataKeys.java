package com.platinum.core.persistence;

import org.bukkit.NamespacedKey;

/**
 * Stable persistent-data namespace retained across the plugin descriptor rename.
 *
 * <p>Items, NPCs and other world entities created by the previous
 * {@code platinum-core-v1} plugin identity already store these keys. Changing
 * their namespace would make existing data appear to lose its identity.</p>
 */
public final class PersistentDataKeys {
    public static final String LEGACY_NAMESPACE = "platinum-core-v1";

    private PersistentDataKeys() { }

    public static NamespacedKey key(String value) {
        if (value == null || !value.matches("[a-z0-9._/-]+")
                || value.contains("..") || value.startsWith("/")
                || value.endsWith("/") || value.contains("//")) {
            throw new IllegalArgumentException("Invalid Platinum persistent-data key.");
        }
        return new NamespacedKey(LEGACY_NAMESPACE, value);
    }
}
