package com.platinum.core.combat;

import com.platinum.core.module.ModuleContext;
import com.platinum.Platinum;
import com.platinum.core.module.PlatinumModule;
import org.bukkit.entity.Damageable;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Projectile;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityDamageByEntityEvent;

/**
 * Applies registered Platinum modifiers at a single controlled event point.
 */
public final class CombatModule implements PlatinumModule {

    private CombatService service;
    private CombatRulesListener rules;

    @Override
    public String id() {
        return "combat";
    }

    @Override
    public java.util.List<String> dependencies() {
        return java.util.List.of("profiles");
    }

    @Override
    public String displayName() {
        return "Combat Engine";
    }

    @Override
    public void enable(ModuleContext context) {
        service = new CombatService(context.plugin());
        if (context.plugin() instanceof Platinum platinum) {
            service.register(new PlatinumSwordDamageModifier(platinum));\n            service.register(new ArmorSetDamageModifier(platinum));\n            rules = new CombatRulesListener(platinum);\n            context.registerListener(rules);
        }
        context.registerListener(new DamageListener());
    }

    public CombatService service() {
        if (service == null) {
            throw new IllegalStateException("Combat module is not enabled.");
        }
        return service;
    }

    private final class DamageListener implements Listener {

        @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
        public void onDamage(EntityDamageByEntityEvent event) {
            if (!(event.getEntity() instanceof Damageable target)) {
                return;
            }
            Entity attacker = event.getDamager();
            if (attacker instanceof Projectile projectile && projectile.getShooter() instanceof Entity shooter) {
                attacker = shooter;
            }

            CombatContext combatContext = new CombatContext(
                    attacker, target, event.getCause(), event.getDamage());
            event.setDamage(service.calculate(combatContext));
        }
    }
}
