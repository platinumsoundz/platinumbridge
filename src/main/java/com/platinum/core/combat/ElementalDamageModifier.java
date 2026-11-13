package com.platinum.core.combat;

/** Config-driven damage affinity layer for elemental and environmental causes. */
public final class ElementalDamageModifier implements CombatModifier {
    private final org.bukkit.plugin.java.JavaPlugin plugin;

    public ElementalDamageModifier(org.bukkit.plugin.java.JavaPlugin plugin) {
        this.plugin = plugin;
    }

    @Override public String id() { return "elemental_affinity"; }
    @Override public int priority() { return 150; }

    @Override
    public double modify(CombatContext context, double currentDamage) {
        if (!featureEnabled("combat.elemental-affinities")) return currentDamage;
        String affinity = switch (context.cause()) {
            case FIRE, FIRE_TICK, LAVA, HOT_FLOOR -> "fire";
            case FREEZE -> "ice";
            case LIGHTNING -> "lightning";
            case POISON -> "poison";
            case WITHER -> "wither";
            case DROWNING -> "water";
            case MAGIC, DRAGON_BREATH -> "arcane";
            case ENTITY_ATTACK, ENTITY_SWEEP_ATTACK, PROJECTILE, CONTACT, THORNS, SONIC_BOOM -> "physical";
            default -> null;
        };
        if (affinity == null) return currentDamage;
        double multiplier = plugin.getConfig().getDouble(
                "core.combat.elemental-multipliers." + affinity, 1.0D);
        if (!Double.isFinite(multiplier) || multiplier < 0.0D || multiplier > 5.0D) {
            plugin.getLogger().warning("[Combat] Ignoring invalid elemental multiplier for " + affinity + ".");
            return currentDamage;
        }
        return currentDamage * multiplier;
    }
    private boolean featureEnabled(String featureId) {
        var registry = plugin.getModuleRegistry();
        return registry != null && registry.isFeatureEnabled(featureId);
    }

}
