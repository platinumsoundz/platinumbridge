package com.platinum.core.forge;

import org.bukkit.Material;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

@org.junit.jupiter.api.extension.ExtendWith(org.mockbukkit.mockbukkit.MockBukkitExtension.class)
class ForgeEquipmentIdentityServiceTest {

    @Test
    void mapsPlatinumSwordOnlyToItsCanonicalItemId() {
        assertEquals("weapon.platinum_sword",
                ForgeEquipmentIdentityService.identityFor(Material.DIAMOND_SWORD, "weapon.platinum_sword"));
        assertNull(ForgeEquipmentIdentityService.identityFor(Material.IRON_SWORD, "weapon.platinum_sword"));
    }

    @Test
    void givesEachLeatherArmourPieceItsOwnStableIdentity() {
        assertEquals("forge.base.armour.leather.leather_helmet",
                ForgeEquipmentIdentityService.identityFor(Material.LEATHER_HELMET, "armour.leather"));
        assertEquals("forge.base.armour.leather.leather_chestplate",
                ForgeEquipmentIdentityService.identityFor(Material.LEATHER_CHESTPLATE, "armour.leather"));
        assertNull(ForgeEquipmentIdentityService.identityFor(Material.IRON_HELMET, "armour.leather"));
    }

    @Test
    void mapsOnlyTheWoodenPickaxeToItsToolPath() {
        assertEquals("forge.base.tool.wooden_pickaxe",
                ForgeEquipmentIdentityService.identityFor(Material.WOODEN_PICKAXE, "tool.wooden_pickaxe"));
        assertNull(ForgeEquipmentIdentityService.identityFor(Material.STONE_PICKAXE, "tool.wooden_pickaxe"));
    }

    @Test
    void unknownPathsNeverReceiveAnInferredIdentity() {
        assertNull(ForgeEquipmentIdentityService.identityFor(Material.DIAMOND_SWORD, "weapon.unknown"));
    }
}
