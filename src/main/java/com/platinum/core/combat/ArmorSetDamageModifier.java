package com.platinum.core.combat;

import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

/**
 * Optional full matching armour-set bonus. Disabled by default because vanilla
 * armour already has its own mitigation and balance must be explicitly tuned.
 */
public final class ArmorSetDamageModifier implements CombatModifier {
    private final org.bukkit.plugin.java.JavaPlugin plugin;

    public ArmorSetDamageModifier(org.bukkit.plugin.java.JavaPlugin plugin) {
        this.plugin = plugin;
    }

    @Override public String id() { return "matching_armor_set"; }
    @Override public int priority() { return 200; }

    @Override
    public double modify(CombatContext context, double currentDamage) {
        if (!(context.target() instanceof Player player)
                || !featureEnabled("equipment.armor-set-bonuses")) {
            return currentDamage;
        }
        ItemStack[] armor = player.getInventory().getArmorContents();
        if (armor.length != 4) return currentDamage;
        String family = null;
        for (ItemStack piece : armor) {
            if (piece == null || piece.getType().isAir()) return currentDamage;
            String name = piece.getType().name();
            String current = name.replace("_HELMET", "").replace("_CHESTPLATE", "")
                    .replace("_LEGGINGS", "").replace("_BOOTS", "");
            if (current.equals(name) || (family != null && !family.equals(current))) return currentDamage;
            family = current;
        }
        double reduction = plugin.getConfig().getDouble(
                "core.equipment.armor-set-bonuses.full-set-damage-reduction", 0.0D);
        if (!Double.isFinite(reduction) || reduction < 0.0D || reduction > 0.25D) return currentDamage;
        return currentDamage * (1.0D - reduction);
    }
    private boolean featureEnabled(String featureId) {
        if (!(plugin instanceof com.platinum.Platinum platinum)) return false;
        var registry = platinum.getModuleRegistry();
        return registry != null && registry.isFeatureEnabled(featureId);
    }

}
