package com.platinum.core.forge;

import com.platinum.core.item.ItemIdentityService;
import org.bukkit.Material;
import org.bukkit.inventory.ItemStack;

import java.util.Locale;
import java.util.Objects;
import java.util.Set;

/**
 * Gives Forge equipment a stable identity independent of display names and lore.
 * Vanilla base items remain eligible without being modified until an upgrade
 * is actually committed.
 */
public final class ForgeEquipmentIdentityService {

    private static final Set<Material> LEATHER_ARMOUR = Set.of(
            Material.LEATHER_HELMET, Material.LEATHER_CHESTPLATE,
            Material.LEATHER_LEGGINGS, Material.LEATHER_BOOTS);

    private final ItemIdentityService identities;

    public ForgeEquipmentIdentityService(ItemIdentityService identities) {
        this.identities = Objects.requireNonNull(identities, "identities");
    }

    public boolean matchesPath(ItemStack item, String pathId) {
        if (item == null || item.getType().isAir()) return false;
        String expected = identityFor(item.getType(), pathId);
        if (expected == null) return false;
        if ("weapon.platinum_sword".equals(pathId)) return identities.is(item, expected);
        return identities.identity(item).map(expected::equals).orElse(true);
    }

    public void tag(ItemStack item, String pathId) {
        String expected = identityFor(item.getType(), pathId);
        if (expected == null) {
            throw new IllegalArgumentException("Item does not belong to Forge path " + pathId);
        }
        String current = identities.identity(item).orElse(null);
        if ("weapon.platinum_sword".equals(pathId) && !expected.equals(current)) {
            throw new IllegalArgumentException("A Platinum Sword must carry its canonical item identity.");
        }
        if (current != null && !current.equals(expected)) {
            throw new IllegalArgumentException("Item already has a different Platinum identity.");
        }
        identities.tag(item, expected);
    }

    static String identityFor(Material material, String pathId) {
        if ("weapon.platinum_sword".equals(pathId)) {
            return material == Material.DIAMOND_SWORD ? "weapon.platinum_sword" : null;
        }
        if ("armour.leather".equals(pathId)) {
            return LEATHER_ARMOUR.contains(material)
                    ? "forge.base.armour.leather." + material.name().toLowerCase(Locale.ROOT) : null;
        }
        if ("tool.wooden_pickaxe".equals(pathId)) {
            return material == Material.WOODEN_PICKAXE ? "forge.base.tool.wooden_pickaxe" : null;
        }
        return null;
    }
}
