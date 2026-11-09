package com.platinum.core.ability;

import com.platinum.Platinum;
import com.platinum.core.module.ModuleContext;
import com.platinum.core.module.PlatinumModule;
import com.platinum.core.survival.SurvivalModule;
import org.bukkit.GameMode;
import org.bukkit.Sound;
import org.bukkit.block.BlockFace;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerMoveEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.event.player.PlayerToggleFlightEvent;
import org.bukkit.event.player.PlayerToggleSneakEvent;
import org.bukkit.util.Vector;

/**
 * Server-authoritative first phase of Platinum freerunning.
 *
 * Input remains vanilla-compatible: double jump uses the normal jump toggle;
 * sneak while airborne activates wall-jump, combat-roll or air-dash; sneak
 * while sprinting on the ground activates a short slide.
 */
public final class MovementAbilityModule implements PlatinumModule {

    private static final BlockFace[] HORIZONTAL_FACES = {
            BlockFace.NORTH, BlockFace.SOUTH, BlockFace.EAST, BlockFace.WEST
    };

    private Platinum plugin;
    private AbilityService abilities;
    private SurvivalModule survival;
    private boolean freerunningEnabled;
    private boolean doubleJumpEnabled;
    private boolean airDashEnabled;
    private boolean combatRollEnabled;
    private boolean floorSlideEnabled;
    private boolean wallJumpEnabled;

    @Override
    public String id() { return "movement-abilities"; }

    @Override
    public String displayName() { return "Freerunning & Movement Abilities"; }

    @Override
    public java.util.List<String> dependencies() {
        return java.util.List.of("abilities", "survival", "profiles");
    }

    @Override
    public void enable(ModuleContext context) {
        plugin = (Platinum) context.plugin();
        var config = plugin.getConfig();
        if (!config.getBoolean("core.movement.enabled", true)
                || !config.getBoolean("core.movement.freerunning.enabled", false)) {
            plugin.getLogger().info("[Movement] Freerunning is disabled by configuration.");
            return;
        }

        abilities = plugin.getAbilityModule().service();
        survival = plugin.getSurvivalModule();
        doubleJumpEnabled = config.getBoolean("core.movement.freerunning.double-jump", true);
        airDashEnabled = config.getBoolean("core.movement.freerunning.air-dash", true);
        combatRollEnabled = config.getBoolean("core.movement.freerunning.combat-roll", true);
        floorSlideEnabled = config.getBoolean("core.movement.freerunning.sliding", true);
        wallJumpEnabled = config.getBoolean("core.movement.freerunning.wall-jumping", true);

        registerAbility("double_jump", "core.movement.costs.double-jump", 5.0D,
                "core.movement.cooldowns.double-jump-ms", 1100L,
                player -> isSurvivalPlayer(player) && !player.isFlying(),
                this::doubleJump);
        registerAbility("air_dash", "core.movement.costs.air-dash", 12.0D,
                "core.movement.cooldowns.air-dash-ms", 1800L,
                player -> isAirborne(player) && !player.isGliding(),
                this::airDash);
        registerAbility("combat_roll", "core.movement.costs.combat-roll", 8.0D,
                "core.movement.cooldowns.combat-roll-ms", 1400L,
                player -> isAirborne(player) && !player.isGliding(),
                this::combatRoll);
        registerAbility("floor_slide", "core.movement.costs.slide", 6.0D,
                "core.movement.cooldowns.slide-ms", 1600L,
                player -> player.isSprinting() && player.isOnGround() && !player.isInWater(),
                this::floorSlide);
        registerAbility("wall_jump", "core.movement.costs.wall-jump", 10.0D,
                "core.movement.cooldowns.wall-jump-ms", 1600L,
                player -> isAirborne(player) && findWallNormal(player) != null,
                this::wallJump);

        context.registerListener(new MovementInputListener());
        plugin.getLogger().info("[Movement] Freerunning enabled: double-jump=" + doubleJumpEnabled
                + ", air-dash=" + airDashEnabled + ", roll=" + combatRollEnabled
                + ", slide=" + floorSlideEnabled + ", wall-jump=" + wallJumpEnabled + ".");
    }

    private void registerAbility(String id, String costPath, double defaultCost,
                                 String cooldownPath, long defaultCooldown,
                                 java.util.function.Predicate<Player> stateCheck,
                                 java.util.function.Consumer<Player> action) {
        boolean enabled = switch (id) {
            case "double_jump" -> doubleJumpEnabled;
            case "air_dash" -> airDashEnabled;
            case "combat_roll" -> combatRollEnabled;
            case "floor_slide" -> floorSlideEnabled;
            case "wall_jump" -> wallJumpEnabled;
            default -> false;
        };
        if (!enabled) return;
        double cost = Math.max(0.0D, plugin.getConfig().getDouble(costPath, defaultCost));
        long cooldown = Math.max(250L, plugin.getConfig().getLong(cooldownPath, defaultCooldown));
        int requiredAgility = Math.max(1, plugin.getConfig()
                .getInt("core.movement.unlocks." + id.replace('_', '-'), 1));
        abilities.register(new AbilityDefinition(id, cooldown, null,
                player -> stateCheck.test(player)
                        && agility(player, 1.0D) >= requiredAgility
                        && survival.hasStamina(player, cost),
                player -> {
                    if (survival.consumeStamina(player, id.replace('_', ' '), cost)) action.accept(player);
                }));
    }

    private boolean isSurvivalPlayer(Player player) {
        return player.getGameMode() != GameMode.CREATIVE
                && player.getGameMode() != GameMode.SPECTATOR
                && !player.isDead();
    }

    private boolean isAirborne(Player player) {
        return !player.isOnGround()
                && !player.isInsideVehicle()
                && !player.isSwimming()
                && !player.isClimbing();
    }

    private double agility(Player player, double fallback) {
        return plugin.getSkillLevel(player, "agility", fallback);
    }

    private void doubleJump(Player player) {
        double base = plugin.getConfig().getDouble("mechanics.double-jump.base-height", 0.6D);
        double height = Math.min(1.05D, base + agility(player, 1.0D) * 0.006D);
        player.setAllowFlight(false);
        player.setFlying(false);
        Vector velocity = player.getVelocity();
        velocity.setY(Math.max(velocity.getY(), height));
        player.setVelocity(velocity);
        player.getWorld().playSound(player.getLocation(), Sound.ENTITY_PLAYER_ATTACK_SWEEP, 0.65F, 1.6F);
    }

    private void airDash(Player player) {
        double multiplier = plugin.getConfig().getDouble("mechanics.air-dash.multiplier", 1.2D)
                + Math.min(0.6D, agility(player, 1.0D) * 0.012D);
        double downward = plugin.getConfig().getDouble("mechanics.air-dash.downward-force", -0.2D);
        Vector dash = player.getLocation().getDirection().normalize().multiply(multiplier);
        dash.setY(Math.max(-0.35D, Math.min(0.15D, downward)));
        player.setVelocity(dash);
    }

    private void combatRoll(Player player) {
        double multiplier = plugin.getConfig().getDouble("mechanics.combat-roll.multiplier", 1.2D)
                + Math.min(0.5D, agility(player, 1.0D) * 0.01D);
        Vector direction = player.getVelocity().clone().setY(0.0D);
        if (direction.lengthSquared() < 0.01D) {
            direction = player.getLocation().getDirection().setY(0.0D);
        }
        if (direction.lengthSquared() < 0.01D) return;
        player.setVelocity(direction.normalize().multiply(multiplier).setY(-0.05D));
        player.getWorld().playSound(player.getLocation(), Sound.ENTITY_PLAYER_ATTACK_SWEEP, 0.8F, 0.8F);
    }

    private void floorSlide(Player player) {
        double multiplier = plugin.getConfig().getDouble("mechanics.floor-slide.multiplier", 1.5D)
                + Math.min(0.5D, agility(player, 1.0D) * 0.01D);
        Vector direction = player.getLocation().getDirection().setY(0.0D).normalize();
        if (direction.lengthSquared() < 0.01D) return;
        player.setVelocity(direction.multiply(multiplier).setY(0.08D));
        player.getWorld().playSound(player.getLocation(), Sound.ITEM_ARMOR_EQUIP_LEATHER, 0.45F, 1.4F);
    }

    private Vector findWallNormal(Player player) {
        var feet = player.getLocation().getBlock();
        for (BlockFace face : HORIZONTAL_FACES) {
            boolean feetBlocked = feet.getRelative(face).getType().isSolid();
            boolean headBlocked = feet.getRelative(face).getRelative(BlockFace.UP).getType().isSolid();
            if (feetBlocked || headBlocked) {
                return face.getDirection().multiply(-1.0D);
            }
        }
        return null;
    }

    private void wallJump(Player player) {
        Vector normal = findWallNormal(player);
        if (normal == null) return;
        double horizontal = plugin.getConfig().getDouble("core.movement.wall-jump.horizontal-force", 0.72D);
        double vertical = plugin.getConfig().getDouble("core.movement.wall-jump.vertical-force", 0.62D);
        Vector current = player.getVelocity().clone().multiply(0.25D);
        Vector launch = normal.normalize().multiply(horizontal).add(current);
        launch.setY(Math.max(vertical, player.getVelocity().getY()));
        player.setVelocity(launch);
        player.getWorld().playSound(player.getLocation(), Sound.ENTITY_PLAYER_ATTACK_KNOCKBACK, 0.7F, 1.35F);
    }

    private final class MovementInputListener implements Listener {
        @EventHandler(ignoreCancelled = true)
        public void onGroundReset(PlayerMoveEvent event) {
            if (!doubleJumpEnabled) return;
            Player player = event.getPlayer();
            if (!isSurvivalPlayer(player) || player.isGliding() || player.isInsideVehicle()) return;
            if (player.isOnGround() && !player.getAllowFlight()) {
                player.setAllowFlight(true);
            }
        }

        @EventHandler
        public void onDoubleJump(PlayerToggleFlightEvent event) {
            Player player = event.getPlayer();
            if (!doubleJumpEnabled || !isSurvivalPlayer(player)) return;
            event.setCancelled(true);
            AbilityResult result = abilities.activate(player, "double_jump");
            if (result == AbilityResult.LOCKED) {
                player.sendActionBar(net.kyori.adventure.text.Component.text("Double jump unlocks at a higher Platinum level."));
            } else if (result == AbilityResult.REQUIREMENTS_NOT_MET) {
                player.sendActionBar(net.kyori.adventure.text.Component.text("Not enough stamina to double jump."));
            }
        }

        @EventHandler
        public void onSneakMovement(PlayerToggleSneakEvent event) {
            if (!event.isSneaking()) return;
            Player player = event.getPlayer();
            if (!isSurvivalPlayer(player)) return;

            if (isAirborne(player)) {
                if (wallJumpEnabled && findWallNormal(player) != null) {
                    activate(player, "wall_jump");
                } else if (player.isSprinting() && combatRollEnabled) {
                    activate(player, "combat_roll");
                } else if (airDashEnabled) {
                    activate(player, "air_dash");
                }
            } else if (player.isSprinting() && floorSlideEnabled) {
                activate(player, "floor_slide");
            }
        }

        private void activate(Player player, String id) {
            AbilityResult result = abilities.activate(player, id);
            if (result == AbilityResult.LOCKED) {
                player.sendActionBar(net.kyori.adventure.text.Component.text("That movement ability is locked by your Platinum progression."));
            } else if (result == AbilityResult.REQUIREMENTS_NOT_MET) {
                player.sendActionBar(net.kyori.adventure.text.Component.text("Not enough stamina or the movement conditions are not met."));
            } else if (result == AbilityResult.EXECUTION_FAILED) {
                player.sendActionBar(net.kyori.adventure.text.Component.text("That movement ability could not be completed."));
            }
        }
    }
}
