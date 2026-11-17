package com.platinum.core.combat;

import com.platinum.Platinum;
import com.platinum.core.module.ModuleContext;
import com.platinum.core.module.PlatinumModule;
import com.platinum.core.encounter.EncounterDirector;
import org.bukkit.entity.Damageable;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Projectile;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.entity.EntityDamageEvent;

import java.util.List;

/** Applies registered Platinum modifiers at one controlled event point. */
public final class CombatModule implements PlatinumModule {
    private CombatService service;
    private EncounterDirector encounters;

    @Override public String id() { return "combat"; }
    @Override public List<String> dependencies() { return List.of("profiles", "ui", "community"); }
    @Override public String displayName() { return "Combat Engine"; }

    @Override
    public List<com.platinum.core.module.FeatureRegistry.Definition> features() {
        return List.of(
                new com.platinum.core.module.FeatureRegistry.Definition(
                        "combat.safe-zones", "core.combat.safe-zones.enabled", List.of(), true),
                new com.platinum.core.module.FeatureRegistry.Definition(
                        "combat.boss-phases", "core.combat.boss-phases.enabled", List.of(), true),
                new com.platinum.core.module.FeatureRegistry.Definition(
                        "combat.elemental-affinities", "core.combat.elemental-affinities.enabled", List.of(), true)
        );
    }

    @Override
    public void enable(ModuleContext context) {
        if (context.storageScope().isTest()) {
            context.markBlocked("Combat and encounter listeners remain disabled in Test Mode until player state, world effects, boss encounters and recovery are isolated.");
            return;
        }
        service = new CombatService(context.plugin());
        if (context.plugin() instanceof Platinum platinum) {
            encounters = context.track(new EncounterDirector(platinum));
            context.runTaskTimer(encounters::flush, 20L, 20L);
            service.register(new PlatinumSwordDamageModifier(platinum));
            service.register(new ArmorSetDamageModifier(platinum));
            service.register(new ElementalDamageModifier(platinum));
            service.register(new CharacterBuildDamageModifier(platinum));
            context.registerListener(new CombatRulesListener(platinum));
            context.registerListener(new BossPhaseListener(platinum, encounters));
            context.registerListener(new com.platinum.core.announcement.ImportantDropWatcher(platinum, context));
        }
        context.registerListener(new DamageListener());
    }

    public CombatService service() {
        if (service == null) throw new IllegalStateException("Combat module is not enabled.");
        return service;
    }

    public EncounterDirector encounters() {
        if (encounters == null) throw new IllegalStateException("Encounter Director is not enabled.");
        return encounters;
    }

    private final class DamageListener implements Listener {
        @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
        public void onEnvironmentalDamage(EntityDamageEvent event) {
            if (event instanceof EntityDamageByEntityEvent
                    || !(event.getEntity() instanceof Damageable target)) return;
            CombatContext combatContext = new CombatContext(
                    null, target, event.getCause(), event.getDamage());
            event.setDamage(service.calculate(combatContext));
        }

        @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
        public void onDamage(EntityDamageByEntityEvent event) {
            if (!(event.getEntity() instanceof Damageable target)) return;
            Entity attacker = event.getDamager();
            if (attacker instanceof Projectile projectile
                    && projectile.getShooter() instanceof Entity shooter) attacker = shooter;
            CombatContext combatContext = new CombatContext(
                    attacker, target, event.getCause(), event.getDamage());
            event.setDamage(service.calculate(combatContext));
        }
    }
}
