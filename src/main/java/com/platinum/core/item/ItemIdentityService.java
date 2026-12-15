package com.platinum.core.item;

import com.platinum.core.content.ContentId;
import com.platinum.core.identity.IdentityKey;
import com.platinum.core.content.LegacyContentIdentityRegistry;
import org.bukkit.NamespacedKey;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.plugin.java.JavaPlugin;

import java.util.Locale;
import java.util.Objects;
import java.util.Optional;

/**
 * Assigns stable namespaced IDs to Platinum items using persistent metadata.
 * Display names and lore remain presentation only and are never identity keys.
 */
public final class ItemIdentityService {

    private final NamespacedKey identityKey;
    private final NamespacedKey contentIdentityKey;
    private final LegacyContentIdentityRegistry legacyIdentities;

    public ItemIdentityService(JavaPlugin plugin) {
        this(plugin, null);
    }

    public ItemIdentityService(JavaPlugin plugin, LegacyContentIdentityRegistry legacyIdentities) {
        this.identityKey = new NamespacedKey(plugin, "item_id");
        this.contentIdentityKey = new NamespacedKey(plugin, "content_id");
        this.legacyIdentities = legacyIdentities;
    }

    public ItemStack tag(ItemStack item, String itemId) {
        Objects.requireNonNull(item, "item");
        String normalized = normalize(itemId);
        ItemMeta meta = item.getItemMeta();
        if (meta == null) {
            throw new IllegalArgumentException("Item type does not support metadata: " + item.getType());
        }
        meta.getPersistentDataContainer().set(identityKey, PersistentDataType.STRING, normalized);
        item.setItemMeta(meta);
        return item;
    }

    public ItemStack tagContent(ItemStack item, ContentId contentId) {
        Objects.requireNonNull(item, "item");
        Objects.requireNonNull(contentId, "contentId");
        ItemMeta meta = item.getItemMeta();
        if (meta == null) throw new IllegalArgumentException("Item type does not support metadata: " + item.getType());
        meta.getPersistentDataContainer().set(contentIdentityKey, PersistentDataType.STRING, contentId.toString());
        item.setItemMeta(meta);
        return item;
    }

    private Optional<ContentId> storedContentIdentity(ItemStack item) {
        if (item == null || !item.hasItemMeta()) return Optional.empty();
        String value = item.getItemMeta().getPersistentDataContainer()
                .get(contentIdentityKey, PersistentDataType.STRING);
        if (value == null) return Optional.empty();
        try {
            return Optional.of(ContentId.parse(value));
        } catch (IllegalArgumentException invalid) {
            return Optional.empty();
        }
    }

    /** Resolves canonical metadata, then the built-in legacy map when one is connected. */
    public Optional<ContentId> contentIdentity(ItemStack item) {
        if (legacyIdentities == null) return storedContentIdentity(item);
        return contentIdentity(item, legacyIdentities);
    }

    /** Resolves modern metadata first, then maps a preserved legacy item ID when available. */
    public Optional<ContentId> contentIdentity(ItemStack item, LegacyContentIdentityRegistry legacyIdentities) {
        Objects.requireNonNull(legacyIdentities, "legacyIdentities");
        return storedContentIdentity(item).or(() -> identity(item).flatMap(legacyIdentities::resolve));
    }

    /** Typed canonical identity for a Platinum item ID stored in persistent metadata. */
    public Optional<IdentityKey> identityKey(ItemStack item) {
        return identity(item).map(IdentityKey::item);
    }

    /** Typed canonical identity for the content definition represented by an item. */
    public Optional<IdentityKey> contentIdentityKey(ItemStack item) {
        return contentIdentity(item).map(IdentityKey::content);
    }

    public Optional<String> identity(ItemStack item) {
        if (item == null || !item.hasItemMeta()) {
            return Optional.empty();
        }
        String value = item.getItemMeta().getPersistentDataContainer()
                .get(identityKey, PersistentDataType.STRING);
        return canonicalIdentityValue(value);
    }

    /**
     * Validates an identity read from item metadata. Malformed external or
     * legacy values are treated as absent rather than becoming trusted IDs.
     */
    static Optional<String> canonicalIdentityValue(String value) {
        if (value == null) return Optional.empty();
        try {
            return Optional.of(normalize(value));
        } catch (IllegalArgumentException invalid) {
            return Optional.empty();
        }
    }

    public boolean is(ItemStack item, String itemId) {
        String normalized = normalize(itemId);
        return identity(item).filter(normalized::equals).isPresent();
    }

    private static String normalize(String itemId) {
        String normalized = Objects.requireNonNull(itemId, "itemId").trim().toLowerCase(Locale.ROOT);
        if (!normalized.matches("[a-z0-9][a-z0-9._-]*")) {
            throw new IllegalArgumentException("Invalid Platinum item ID: " + itemId);
        }
        return normalized;
    }
}
