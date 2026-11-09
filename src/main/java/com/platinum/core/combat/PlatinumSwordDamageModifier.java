package com.platinum.core.combat;

import com.platinum.Platinum;
import com.platinum.core.item.PlatinumItemFactory;
import net.kyori.adventure.text.serializer.legacy.LegacyComponentSerializer;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;

/** Applies the configured native Platinum Sword damage scaling. */
public final class PlatinumSwordDamageModifier implements CombatModifier {

    private static final LegacyComponentSerializer LEGACY = LegacyComponentSerializer.legacySection();
    private final Platinum plugin;

    public PlatinumSwordDamageModifier(Platinum plugin) {
        this.plugin = plugin;
    }

    @Override public String id() { return "platinum_sword"; }
    @Override public int priority() { return 100; }

    @Override
    public double modify(CombatContext context, double currentDamage) {
        if (!(context.attacker() instanceof Player player)) return currentDamage;
        ItemStack held = player.getInventory().getItemInMainHand();
        boolean platinumSword = false;
        try {
            if (plugin.getItemModule() != null
                    && plugin.getModuleRegistry().stateOf("items") == com.platinum.core.module.ModuleState.ENABLED) {
                platinumSword = plugin.getItemModule().identities()
                        .is(held, PlatinumItemFactory.PLATINUM_SWORD_ID);
            }
        } catch (RuntimeException ignored) {
            // Legacy item-name recognition below remains available during migration.
        }
        if (!platinumSword && held != null && held.hasItemMeta()) {
            ItemMeta meta = held.getItemMeta();
            platinumSword = meta.hasDisplayName()
                    && "§6Platinum Sword".equals(LEGACY.serialize(meta.displayName()));
        }
        if (!platinumSword) return currentDamage;

        double fightingLevel = plugin.getSkillLevel(player, "fighting", 1.0D);
        double baseMultiplier = plugin.getConfig().getDouble("mechanics.attack.sword-multiplier", 1.5D);
        double maximumMultiplier = plugin.getConfig().getDouble("mechanics.attack.max-sword-multiplier", 2.5D);
        if (!Double.isFinite(baseMultiplier) || baseMultiplier <= 0.0D
                || !Double.isFinite(maximumMultiplier) || maximumMultiplier < baseMultiplier) {
            return currentDamage;
        }
        double multiplier = Math.min(maximumMultiplier,
                baseMultiplier + Math.max(1.0D, fightingLevel) * 0.01D);
        if (!Double.isFinite(multiplier) || multiplier <= 0.0D) return currentDamage;
        return currentDamage * multiplier;
    }
}
