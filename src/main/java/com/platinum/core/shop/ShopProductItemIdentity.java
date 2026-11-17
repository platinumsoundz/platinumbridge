package com.platinum.core.shop;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.serializer.legacy.LegacyComponentSerializer;
import com.platinum.core.persistence.PersistentDataKeys;
import org.bukkit.inventory.ItemStack;
import org.bukkit.persistence.PersistentDataType;

import java.util.List;
import java.util.Objects;

/** Creates and compares the canonical stack identity used by shop purchase and sale paths. */
public final class ShopProductItemIdentity {
    private ShopProductItemIdentity() { }

    public static ItemStack create(ShopService.ShopProduct product) {
        Objects.requireNonNull(product, "product");
        ItemStack item = product.createItem();
        if (!product.spawnerType().isBlank()) {
            var meta = item.getItemMeta();
            if (meta == null) {
                throw new IllegalStateException("Spawner product has no item metadata support.");
            }
            meta.customName(legacyComponent("§6" + product.name()));
            meta.lore(List.of(
                    legacyComponent("§7Native Platinum mob spawner"),
                    legacyComponent("§7Mob: §f" + product.spawnerType()),
                    legacyComponent("§8Place to configure the spawner")));
            meta.getPersistentDataContainer().set(
                    PersistentDataKeys.key("spawner_type"),
                    PersistentDataType.STRING, product.spawnerType());
            item.setItemMeta(meta);
        }
        return item;
    }

    public static boolean matches(ItemStack candidate, ShopService.ShopProduct product) {
        return candidate != null && !candidate.getType().isAir()
                && candidate.isSimilar(create(product));
    }

    private static Component legacyComponent(String text) {
        return LegacyComponentSerializer.legacySection().deserialize(text == null ? "" : text);
    }
}
