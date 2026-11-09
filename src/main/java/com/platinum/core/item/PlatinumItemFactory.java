package com.platinum.core.item;

import org.bukkit.Material;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;

import java.util.List;
import java.util.Objects;

/**
 * Creates canonical first-party Platinum items.
 *
 * These items retain their legacy display names while gaining persistent IDs,
 * allowing mechanics to migrate away from display-name checks safely.
 */
public final class PlatinumItemFactory {

    public static final String GRAPPLING_HOOK_ID = "utility.grappling_hook";
    public static final String PLATINUM_SWORD_ID = "weapon.platinum_sword";

    private final ItemIdentityService identities;

    public PlatinumItemFactory(ItemIdentityService identities) {
        this.identities = Objects.requireNonNull(identities, "identities");
    }

    public ItemStack createGrapplingHook() {
        return create(
                Material.FISHING_ROD,
                GRAPPLING_HOOK_ID,
                "§bGrappling Hook",
                List.of("§7A Platinum utility item.", "§8Identity: " + GRAPPLING_HOOK_ID)
        );
    }

    public ItemStack createPlatinumSword() {
        return create(
                Material.DIAMOND_SWORD,
                PLATINUM_SWORD_ID,
                "§bPlatinum Sword",
                List.of("§7A weapon forged for Platinum adventurers.", "§8Identity: " + PLATINUM_SWORD_ID)
        );
    }

    private ItemStack create(Material material, String id, String displayName, List<String> lore) {
        ItemStack item = new ItemStack(material);
        ItemMeta meta = item.getItemMeta();
        if (meta == null) {
            throw new IllegalStateException("Unable to create metadata for " + material);
        }
        meta.setDisplayName(displayName);
        meta.setLore(lore);
        item.setItemMeta(meta);
        return identities.tag(item, id);
    }
}
