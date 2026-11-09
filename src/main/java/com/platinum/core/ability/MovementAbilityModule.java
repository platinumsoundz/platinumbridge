package com.platinum.core.ability;

import com.platinum.Platinum;
import com.platinum.core.module.ModuleContext;
import com.platinum.core.module.PlatinumModule;
import org.bukkit.GameMode;
import org.bukkit.Sound;
import org.bukkit.block.BlockFace;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerToggleFlightEvent;
import org.bukkit.event.player.PlayerToggleSneakEvent;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;
import org.bukkit.util.Vector;

/**
 * Opt-in migration of the legacy double-jump, air-dash and combat-roll
 * mechanics onto the shared AbilityService. The legacy listeners remain the
 * default until operators deliberately enable this module's migration flag.
 */
public final class MovementAbilityModule implements PlatinumModule {

    private AbilityService abilities;
    private Platinum plugin;
    private boolean doubleJumpEnabled;
    private boolean airDashEnabled;
    private boolean combatRollEnabled;
    private boolean floorSlideEnabled;

    @Override
    public String id() {
        return "movement-abilities";
    }

    @Override
    public String displayName() {
        return "Movement Abilities";
    }

    @Override
    public void enable(ModuleContext context) {
        plugin = (Platinum) context.plugin();
        if (!plugin.getConfig().getBoolean("mechanics.ability-engine-movement.enabled", false)) {
            plugin.getLogger().info("[Platinum] Ability-engine movement migration is disabled; legacy movement handlers remain active.");
            return;
        }

        abilities = plugin.getAbilityModule().service();
        doubleJumpEnabled = plugin.getConfig().getBoolean("mechanics.double-jump.enabled", true);
        airDashEnabled = plugin.getConfig().getBoolean("mechanics.air-dash.enabled", true);
        combatRollEnabled = plugin.getConfig().getBoolean("mechanics.combat-roll.enabled", true);
        floorSlideEnabled = plugin.getConfig().getBoolean("mechanics.floor-slide.enabled", true);

        if (doubleJumpEnabled) {
            abilities.register(new AbilityDefinition("double_jump", 500L, null,
                    player -> player.getGameMode() != GameMode.CREATIVE
                            && player.getGameMode() != GameMode.SPECTATOR,
                    this::doubleJump));
        }
        if (airDashEnabled) {
            abilities.register(new AbilityDefinition("air_dash", 500L, null,
                    this::isAirborne, this::airDash));
        }
        if (combatRollEnabled) {
            abilities.register(new AbilityDefinition("combat_roll", 500L, null,
                    this::isAirborne, this::combatRoll));
        }
        if (floorSlideEnabled) {
            abilities.register(new AbilityDefinition("floor_slide", 500L, null,
                    player -> player.isSprinting() && !isAirborne(player), this::floorSlide));
        }

        if (doubleJumpEnabled || airDashEnabled || combatRollEnabled || floorSlideEnabled) {
            context.registerListener(new MovementInputListener());
        }
        plugin.getLogger().info("[Platinum] Ability-engine movement migration enabled (double jump, air dash, combat roll, floor slide).");
    }

    private boolean isAirborne(Player player) {
        return player.getLocation().getBlock().getRelative(BlockFace.DOWN).getType().isAir();
    }

    private double agility(Player player, double fallback) {
        try {
            String raw = plugin.getPlaceholderModule().service().resolve(player, "%platinum_skill.agility%");
            double value = Double.parseDouble(raw);
            return Double.isFinite(value) ? value : fallback;
        } catch (RuntimeException exception) {
            return fallback;
        }
    }

    private void doubleJump(Player player) {
        double base = plugin.getConfig().getDouble("mechanics.double-jump.base-height", 0.6);
        double height = base + agility(player, 1.0) * 0.01;
        player.setFlying(false);
        player.setAllowFlight(false);
        player.setVelocity(player.getVelocity().setY(height));
    }

    private void airDash(Player player) {
        double multiplier = plugin.getConfig().getDouble("mechanics.air-dash.multiplier", 1.2)
                + agility(player, 1.0) * 0.03;
        double downward = plugin.getConfig().getDouble("mechanics.air-dash.downward-force", -0.2);
        Vector dash = player.getLocation().getDirection().normalize().multiply(multiplier);
        dash.setY(downward);
        player.setVelocity(dash);
    }

    private void combatRoll(Player player) {
        double multiplier = plugin.getConfig().getDouble("mechanics.combat-roll.multiplier", 1.2)
                + agility(player, 1.0) * 0.02;
        Vector direction = player.getVelocity().length() > 0.1
                ? player.getVelocity().setY(0).normalize()
                : player.getLocation().getDirection().setY(0).normalize();
        if (direction.lengthSquared() < 0.0001) {
            direction = player.getLocation().getDirection().setY(0).normalize();
        }
        player.setVelocity(direction.multiply(multiplier));
        player.playSound(player.getLocation(), Sound.ENTITY_PLAYER_ATTACK_SWEEP, 1.0f, 1.0f);
        player.addPotionEffect(new PotionEffect(PotionEffectType.SPEED, 20, 1));
    }

    private void floorSlide(Player player) {
        double multiplier = plugin.getConfig().getDouble("mechanics.floor-slide.multiplier", 1.5)
                + agility(player, 1.0) * 0.02;
        double upward = plugin.getConfig().getDouble("mechanics.floor-slide.upward-force", 0.1);
        Vector slide = player.getLocation().getDirection().normalize().multiply(multiplier);
        slide.setY(upward);
        player.setVelocity(slide);
    }

    private final class MovementInputListener implements Listener {
        @EventHandler
        public void onDoubleJump(PlayerToggleFlightEvent event) {
            Player player = event.getPlayer();
            if (!doubleJumpEnabled || player.getGameMode() == GameMode.CREATIVE
                    || player.getGameMode() == GameMode.SPECTATOR) {
                return;
            }
            AbilityResult result = abilities.activate(player, "double_jump");
            if (result == AbilityResult.ACTIVATED || result == AbilityResult.LOCKED) {
                event.setCancelled(true);
            }
            if (result == AbilityResult.LOCKED) {
                player.sendMessage("§cThat movement ability is locked by your Platinum progression.");
            }
        }

        @EventHandler
        public void onSneakMovement(PlayerToggleSneakEvent event) {
            if (!event.isSneaking()) return;
            Player player = event.getPlayer();
            if (!isAirborne(player)) return;

            // A sprinting player receives the roll when enabled; otherwise
            // air-dash is the fallback. The two legacy sneak listeners no
            // longer race to apply different velocities.
            AbilityResult result;
            if (player.isSprinting() && combatRollEnabled) {
                result = abilities.activate(player, "combat_roll");
            } else if (airDashEnabled) {
                result = abilities.activate(player, "air_dash");
            } else {
                return;
            }
            if (result == AbilityResult.LOCKED) {
                player.sendMessage("§cThat movement ability is locked by your Platinum progression.");
            }
        }
    }
}
