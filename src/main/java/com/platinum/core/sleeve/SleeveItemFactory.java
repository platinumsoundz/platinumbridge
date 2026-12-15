package com.platinum.core.sleeve;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.serializer.legacy.LegacyComponentSerializer;

import com.platinum.core.content.ContentId;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.plugin.java.JavaPlugin;

import java.util.List;
import java.util.Objects;
import java.util.Optional;

/**
 * Creates identifiable Sleeve prototype items.
 *
 * Until canon-approved models and textures are available, the visual is a
 * deliberately neutral paper placeholder. The canonical identity is stored
 * in persistent item data, never inferred from display text or material.
 */
public final class SleeveItemFactory {

    private final NamespacedKey contentIdKey;

    public SleeveItemFactory(JavaPlugin plugin) {
        Objects.requireNonNull(plugin, "plugin");
        this.contentIdKey = new NamespacedKey(plugin, "sleeve_content_id");
    }

    private static Component legacyComponent(String text) {
        return LegacyComponentSerializer.legacySection().deserialize(text == null ? "" : text);
    }

    public ItemStack createPrototype(ContentId sleeveId) {
        Objects.requireNonNull(sleeveId, "sleeveId");
        if (!SleeveIds.isCanonicalSleeve(sleeveId)) {
            throw new IllegalArgumentException("Not one of the five canonical Sleeve IDs: " + sleeveId);
        }

        ItemStack item = new ItemStack(Material.PAPER);
        ItemMeta meta = item.getItemMeta();
        if (meta == null) {
            throw new IllegalStateException("Unable to create Sleeve prototype metadata.");
        }

        String number = sleeveId.value().substring("sleeve_".length());
        meta.customName(legacyComponent("§dSleeve Relic §7(Prototype " + number + ")"));
        meta.lore(List.of(
                legacyComponent("§7A prototype item from The 5 Sleeves."),
                legacyComponent("§8Canonical name, appearance and powers pending."),
                legacyComponent("§8ID: " + sleeveId)
        ));
        meta.getPersistentDataContainer().set(
                contentIdKey, PersistentDataType.STRING, sleeveId.toString());
        item.setItemMeta(meta);
        return item;
    }

    public Optional<ContentId> identity(ItemStack item) {
        if (item == null || !item.hasItemMeta()) {
            return Optional.empty();
        }
        String stored = item.getItemMeta().getPersistentDataContainer()
                .get(contentIdKey, PersistentDataType.STRING);
        if (stored == null) {
            return Optional.empty();
        }
        try {
            ContentId parsed = ContentId.parse(stored);
            return SleeveIds.isCanonicalSleeve(parsed) ? Optional.of(parsed) : Optional.empty();
        } catch (IllegalArgumentException invalidId) {
            return Optional.empty();
        }
    }

    public boolean isSleeve(ItemStack item) {
        return identity(item).isPresent();
    }
}
