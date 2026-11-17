package com.platinum.core.ability;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.serializer.legacy.LegacyComponentSerializer;
import com.platinum.Platinum;
import com.platinum.core.module.ModuleContext;
import com.platinum.core.module.PlatinumModule;
import com.platinum.core.survival.SurvivalModule;
import org.bukkit.GameMode;
import org.bukkit.Sound;
import org.bukkit.block.BlockFace;
import org.bukkit.entity.Player;
import org.bukkit.entity.Monster;
import org.bukkit.Location;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerMoveEvent;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.event.player.PlayerToggleFlightEvent;
import org.bukkit.event.player.PlayerToggleSneakEvent;
import org.bukkit.util.Vector;
import org.bukkit.scheduler.BukkitTask;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * Server-authoritative first phase of Platinum freerunning.
 *
 * Input remains vanilla-compatible: double jump uses the normal jump toggle;
 * sneak while airborne activates wall-jump, combat-roll or air-dash; sneak
 * while sprinting on the ground activates a short slide. Wayfinder players
 * can sneak while grounded near a hostile to activate temporary Trail Mark tracking.
 */
public final class MovementAbilityModule implements PlatinumModule {

    private static final BlockFace[] HORIZONTAL_FACES = {
            BlockFace.NORTH, BlockFace.SOUTH, BlockFace.EAST, BlockFace.WEST
    };

    private Platinum plugin;
    private AbilityService abilities;
    private SurvivalModule survival;
    private ModuleContext moduleContext;
    private final Set<UUID> grantedDoubleJumpFlight = new HashSet<>();
    private final Map<UUID, String> traversalStates = new HashMap<>();
    private final Map<UUID, Long> wallRunUpkeep = new HashMap<>();
    private final Set<UUID> wallRunningPlayers = new HashSet<>();
    private final Map<UUID, TrailMarkSession> trailMarks = new HashMap<>();

    private static final class TrailMarkSession {
        private final Monster target;
        private final Location originalCompassTarget;
        private final UUID worldId;
        private Location lastMarked;
        private int remainingTicks;
        private BukkitTask task;

        private TrailMarkSession(Monster target, Location originalCompassTarget,
                                 Location initialMark, int durationTicks) {
            this.target = target;
            this.originalCompassTarget = originalCompassTarget == null
                    ? null : originalCompassTarget.clone();
            this.worldId = initialMark.getWorld().getUID();
            this.lastMarked = initialMark.clone();
            this.remainingTicks = durationTicks;
        }
    }

    @Override
    public String id() { return "movement-abilities"; }

    @Override
    public String displayName() { return "Freerunning & Movement Abilities"; }

    @Override
    public java.util.List<String> dependencies() {
        return java.util.List.of("abilities", "survival", "profiles", "ui");
    }

    @Override
    public java.util.List<com.platinum.core.module.FeatureRegistry.Definition> features() {
        return java.util.List.of(
                new com.platinum.core.module.FeatureRegistry.Definition("movement.core", "core.movement.enabled", java.util.List.of(), true),
                new com.platinum.core.module.FeatureRegistry.Definition("movement.freerunning", "core.movement.freerunning.enabled", java.util.List.of("movement.core"), true),
                new com.platinum.core.module.FeatureRegistry.Definition("movement.double-jump", "core.movement.freerunning.double-jump", java.util.List.of("movement.freerunning"), true),
                new com.platinum.core.module.FeatureRegistry.Definition("movement.air-dash", "core.movement.freerunning.air-dash", java.util.List.of("movement.freerunning"), true),
                new com.platinum.core.module.FeatureRegistry.Definition("movement.combat-roll", "core.movement.freerunning.combat-roll", java.util.List.of("movement.freerunning"), true),
                new com.platinum.core.module.FeatureRegistry.Definition("movement.sliding", "core.movement.freerunning.sliding", java.util.List.of("movement.freerunning"), true),
                new com.platinum.core.module.FeatureRegistry.Definition("movement.wall-jumping", "core.movement.freerunning.wall-jumping", java.util.List.of("movement.freerunning"), true),
                new com.platinum.core.module.FeatureRegistry.Definition("movement.wall-running", "core.movement.freerunning.wall-running", java.util.List.of("movement.freerunning"), false)
        );
    }

    @Override
    public void enable(ModuleContext context) {
        if (context.storageScope().isTest()) {
            context.markBlocked("Movement abilities remain disabled in Test Mode until player movement state, cooldowns and profile unlocks are isolated.");
            return;
        }
        moduleContext = context;
        context.track(this::clearTrailMarks);
        context.registerListener(new TrailMarkLifecycleListener());
        plugin = (Platinum) context.plugin();
        abilities = plugin.getAbilityModule().service();
        survival = plugin.getSurvivalModule();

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
                player -> player.isSprinting() && isGrounded(player) && !player.isInWater(),
                this::floorSlide);
        registerAbility("wall_jump", "core.movement.costs.wall-jump", 10.0D,
                "core.movement.cooldowns.wall-jump-ms", 1600L,
                player -> isAirborne(player) && findWallNormal(player) != null,
                this::wallJump);

        // Wayfinder's Trail Mark is profile-entitlement gated by AbilityService
        // and only becomes usable when Character Build gameplay is enabled.
        abilities.register(new AbilityDefinition("trail_mark", 30_000L, null,
                player -> characterBuildGameplayEnabled() && findTrailMarkTarget(player) != null
                        && survival.hasStamina(player, 8.0D),
                this::trailMark));

        if (java.util.List.of("movement.double-jump", "movement.air-dash", "movement.combat-roll",
                "movement.sliding", "movement.wall-jumping", "movement.wall-running")
                .stream().anyMatch(context::isFeatureEnabled)) {
            context.registerListener(new MovementInputListener());
        }
        plugin.getLogger().info("[Movement] Freerunning ability registry ready; live feature gates are controlled by config.");

    }

    private void registerAbility(String id, String costPath, double defaultCost,
                                 String cooldownPath, long defaultCooldown,
                                 java.util.function.Predicate<Player> stateCheck,
                                 java.util.function.Consumer<Player> action) {
        double cost = Math.max(0.0D, plugin.getConfig().getDouble(costPath, defaultCost));
        long cooldown = Math.max(250L, plugin.getConfig().getLong(cooldownPath, defaultCooldown));
        int requiredAgility = Math.max(1, plugin.getConfig()
                .getInt("core.movement.unlocks." + id.replace('_', '-'), 1));
        abilities.register(new AbilityDefinition(id, cooldown, null,
                player -> isAbilityEnabled(id) && stateCheck.test(player)
                        && agility(player, 1.0D) >= requiredAgility
                        && survival.hasStamina(player, cost),
                player -> {
                    if (survival.consumeStamina(player, id.replace('_', ' '), cost)) action.accept(player);
                }));
    }

    private boolean characterBuildGameplayEnabled() {
        return plugin != null && plugin.getModuleRegistry() != null
                && plugin.getModuleRegistry().isFeatureEnabled("character-build.gameplay");
    }

    private Monster findTrailMarkTarget(Player player) {
        if (player == null || !player.isOnline() || player.isDead()) return null;
        return player.getNearbyEntities(24.0D, 12.0D, 24.0D).stream()
                .filter(Monster.class::isInstance).map(Monster.class::cast)
                .filter(entity -> entity.isValid() && !entity.isDead())
                .filter(entity -> TrailMarkTrackingRules.withinRange(
                        entity.getLocation().distanceSquared(player.getLocation()), 24.0D))
                .min(java.util.Comparator.comparingDouble(entity ->
                        entity.getLocation().distanceSquared(player.getLocation())))
                .orElse(null);
    }

    private void trailMark(Player player) {
        Monster target = findTrailMarkTarget(player);
        if (target == null || !survival.consumeStamina(player, "trail mark", 8.0D)) return;
        // Restore the compass state owned by any previous session before
        // capturing the baseline for this new tracking window.
        stopTrailMark(player, true);
        Location previous = player.getCompassTarget();
        Location marked = target.getLocation().clone();
        TrailMarkSession session = new TrailMarkSession(target, previous, marked, 160);
        player.setCompassTarget(marked);
        trailMarks.put(player.getUniqueId(), session);
        movementCue(player, "✦ TRAIL MARK", "Tracking " + target.getType().name().toLowerCase(java.util.Locale.ROOT));
        try {
            session.task = moduleContext.runTaskTimer(() -> updateTrailMark(player, session), 5L, 5L);
        } catch (RuntimeException schedulingFailure) {
            stopTrailMark(player, true);
            plugin.getLogger().warning("[Movement] Trail Mark tracking could not start: "
                    + schedulingFailure.getMessage());
        }
    }

    private void updateTrailMark(Player player, TrailMarkSession session) {
        if (trailMarks.get(player.getUniqueId()) != session) return;
        try {
            boolean targetValid = session.target.isValid() && !session.target.isDead();
            boolean sameWorld = targetValid && player.getWorld().getUID().equals(session.worldId)
                    && session.target.getWorld().getUID().equals(session.worldId);
            boolean compassOwned = sameBlock(player.getCompassTarget(), session.lastMarked);
            boolean keepTracking = TrailMarkTrackingRules.shouldContinue(
                    player.isOnline(), !player.isDead(), targetValid, sameWorld, compassOwned);
            if (!keepTracking) {
                stopTrailMark(player, true);
                return;
            }
            Location next = session.target.getLocation().clone();
            player.setCompassTarget(next);
            session.lastMarked = next;
            session.remainingTicks = TrailMarkTrackingRules.remainingTicks(session.remainingTicks, 5);
            if (session.remainingTicks == 0) stopTrailMark(player, true);
        } catch (RuntimeException | LinkageError failure) {
            stopTrailMark(player, true);
            if (plugin != null) plugin.getLogger().warning(
                    "[Movement] Trail Mark tracking ended safely: " + failure.getMessage());
        }
    }

    private void stopTrailMark(Player player, boolean restoreCompass) {
        if (player == null) return;
        TrailMarkSession session = trailMarks.remove(player.getUniqueId());
        if (session == null) return;
        if (session.task != null && moduleContext != null) moduleContext.cancelTask(session.task);
        boolean compassOwned = sameBlock(player.getCompassTarget(), session.lastMarked);
        if (restoreCompass && player.isOnline()
                && TrailMarkTrackingRules.shouldRestoreCompass(compassOwned)) {
            Location restore = session.originalCompassTarget;
            if (restore == null) restore = player.getWorld().getSpawnLocation();
            player.setCompassTarget(restore.clone());
        }
    }

    private void clearTrailMarks() {
        for (UUID playerId : Set.copyOf(trailMarks.keySet())) {
            Player player = plugin == null ? null : plugin.getServer().getPlayer(playerId);
            TrailMarkSession session = trailMarks.remove(playerId);
            if (session != null && session.task != null && moduleContext != null) {
                moduleContext.cancelTask(session.task);
            }
            if (player != null && player.isOnline() && session != null
                    && sameBlock(player.getCompassTarget(), session.lastMarked)) {
                Location restore = session.originalCompassTarget;
                player.setCompassTarget(restore == null
                        ? player.getWorld().getSpawnLocation() : restore.clone());
            }
        }
    }

    private static boolean sameBlock(Location first, Location second) {
        return first != null && second != null && first.getWorld() != null && second.getWorld() != null
                && first.getWorld().getUID().equals(second.getWorld().getUID())
                && first.getBlockX() == second.getBlockX()
                && first.getBlockY() == second.getBlockY()
                && first.getBlockZ() == second.getBlockZ();
    }

    private boolean hasTrailMarkEntitlement(Player player) {
        try {
            var profiles = plugin.getPlayerProfileModule().profiles();
            var profile = profiles.get(player.getUniqueId()).orElse(null);
            return profile != null && plugin.getCharacterBuildModule() != null
                    && plugin.getCharacterBuildModule().service()
                    .hasEntitlement(profile, "ability:trail_mark");
        } catch (RuntimeException unavailable) {
            return false;
        }
    }

    private final class TrailMarkLifecycleListener implements Listener {
        @EventHandler(ignoreCancelled = true)
        public void onTrailMarkInput(PlayerToggleSneakEvent event) {
            Player player = event.getPlayer();
            boolean unlocked = hasTrailMarkEntitlement(player);
            boolean targetNearby = findTrailMarkTarget(player) != null;
            if (!TrailMarkTrackingRules.shouldActivate(event.isSneaking(), isSurvivalPlayer(player),
                    isGrounded(player), player.isSprinting(), unlocked,
                    characterBuildGameplayEnabled(), targetNearby)) return;

            AbilityResult result = abilities.activate(player, "trail_mark");
            if (result == AbilityResult.ON_COOLDOWN) {
                long seconds = Math.max(1L, (abilities.remainingCooldownMillis(player, "trail_mark") + 999L) / 1000L);
                movementCue(player, "✦ TRAIL MARK", "Recharging • " + seconds + "s");
            } else if (result == AbilityResult.REQUIREMENTS_NOT_MET) {
                movementCue(player, "✦ TRAIL MARK", "Need at least 8 stamina");
            } else if (result == AbilityResult.LOCKED) {
                movementCue(player, "✦ TRAIL MARK", "Unlock Wayfinder in Character • Skills & Build");
            } else if (result == AbilityResult.EXECUTION_FAILED) {
                movementCue(player, "✦ TRAIL MARK", "Could not establish tracking");
            }
        }

        @EventHandler
        public void onTrailMarkQuit(PlayerQuitEvent event) {
            stopTrailMark(event.getPlayer(), true);
        }
    }

    private boolean isAbilityEnabled(String id) {
        if (moduleContext == null || !moduleContext.isFeatureEnabled("movement.freerunning")) return false;
        String featureId = switch (id) {
            case "double_jump" -> "movement.double-jump";
            case "air_dash" -> "movement.air-dash";
            case "combat_roll" -> "movement.combat-roll";
            case "floor_slide" -> "movement.sliding";
            case "wall_jump" -> "movement.wall-jumping";
            default -> "";
        };
        return !featureId.isEmpty() && moduleContext.isFeatureEnabled(featureId);
    }

    private boolean isSurvivalPlayer(Player player) {
        return player.getGameMode() != GameMode.CREATIVE
                && player.getGameMode() != GameMode.SPECTATOR
                && !player.isDead();
    }

    /**
     * Uses server-side collision geometry rather than the client-controlled
     * Player.isOnGround flag. The small downward probe recognises partial
     * collision shapes without treating a nearby floor as a grounded state.
     */
    private boolean isGrounded(Player player) {
        if (player == null || player.isInsideVehicle() || player.isSwimming()
                || player.isClimbing() || player.isGliding()) return false;
        return player.getWorld().hasCollisionsIn(
                player.getBoundingBox().shift(0.0D, -0.03D, 0.0D));
    }

    private boolean isAirborne(Player player) {
        return !isGrounded(player)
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
        if (grantedDoubleJumpFlight.remove(player.getUniqueId())) {
            player.setFlying(false);
            player.setAllowFlight(false);
        } else {
            player.setFlying(false);
        }
        Vector velocity = player.getVelocity();
        velocity.setY(Math.max(velocity.getY(), height));
        player.setVelocity(velocity);
        player.getWorld().playSound(player.getLocation(), Sound.ENTITY_PLAYER_ATTACK_SWEEP, 0.65F, 1.6F);
        movementCue(player, "✦ DOUBLE JUMP", "Second jump activated");
    }

    private void airDash(Player player) {
        double multiplier = plugin.getConfig().getDouble("mechanics.air-dash.multiplier", 1.2D)
                + Math.min(0.6D, agility(player, 1.0D) * 0.012D);
        double downward = plugin.getConfig().getDouble("mechanics.air-dash.downward-force", -0.2D);
        Vector dash = player.getLocation().getDirection().normalize().multiply(multiplier);
        dash.setY(Math.max(-0.35D, Math.min(0.15D, downward)));
        player.setVelocity(dash);
        movementCue(player, "➤ AIR DASH", "Air dash activated");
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
        movementCue(player, "↻ COMBAT ROLL", "Combat roll activated");
    }

    private void floorSlide(Player player) {
        double multiplier = plugin.getConfig().getDouble("mechanics.floor-slide.multiplier", 1.5D)
                + Math.min(0.5D, agility(player, 1.0D) * 0.01D);
        Vector direction = player.getLocation().getDirection().setY(0.0D).normalize();
        if (direction.lengthSquared() < 0.01D) return;
        player.setVelocity(direction.multiply(multiplier).setY(0.08D));
        player.getWorld().playSound(player.getLocation(), Sound.ITEM_ARMOR_EQUIP_LEATHER, 0.45F, 1.4F);
        movementCue(player, "⇢ SLIDING", "Freerun slide activated");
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
        movementCue(player, "↑ WALL JUMP", "Wall jump activated");
    }

    private void showActionBar(Player player, String ownerId,
                                net.kyori.adventure.text.Component message,
                                int priority, long durationTicks) {
        if (player == null || message == null) return;
        String serialized = net.kyori.adventure.text.serializer.legacy.LegacyComponentSerializer
                .legacySection().serialize(message);
        plugin.getUiModule().service().actionBarOwned(
                player, ownerId, serialized, priority, durationTicks);
    }

    private void movementCue(Player player, String title, String detail) {
        if (!plugin.getConfig().getBoolean("core.hud.enabled", true)
                || !plugin.getConfig().getBoolean("core.hud.combat-feedback.movement-abilities", true)) return;
        plugin.getUiModule().service().actionBarOwned(player, "movement-ability-cue",
                legacy(NamedTextColor.AQUA, "") + title + legacy(NamedTextColor.DARK_GRAY, "") + " • "
                        + legacy(NamedTextColor.GRAY, "") + detail, 25, 24L);
    }

    private void updateWallRun(Player player) {
        UUID id = player.getUniqueId();
        boolean enabled = plugin.getConfig().getBoolean("core.movement.enabled", true)
                && plugin.getConfig().getBoolean("core.movement.freerunning.enabled", false)
                && plugin.getConfig().getBoolean("core.movement.freerunning.wall-running", false)
                && isSurvivalPlayer(player) && player.isSprinting()
                && !isGrounded(player) && !player.isGliding()
                && !player.isSwimming() && !player.isClimbing()
                && !player.isInsideVehicle();
        Vector normal = enabled ? findWallNormal(player) : null;
        if (normal == null) {
            wallRunningPlayers.remove(id);
            wallRunUpkeep.remove(id);
            return;
        }

        Vector facing = player.getLocation().getDirection().setY(0.0D);
        if (facing.lengthSquared() < 0.04D) {
            wallRunningPlayers.remove(id);
            return;
        }
        facing.normalize();
        double intoWall = facing.dot(normal.clone().normalize());
        if (Math.abs(intoWall) > 0.82D) {
            wallRunningPlayers.remove(id);
            return;
        }
        Vector alongWall = facing.clone().subtract(normal.clone().normalize().multiply(intoWall));
        if (alongWall.lengthSquared() < 0.04D) {
            wallRunningPlayers.remove(id);
            return;
        }
        alongWall.normalize();

        long now = System.currentTimeMillis();
        long interval = Math.max(300L, plugin.getConfig().getLong(
                "core.movement.wall-run.stamina-interval-ms", 800L));
        long previous = wallRunUpkeep.getOrDefault(id, 0L);
        if (now - previous >= interval) {
            double cost = Math.max(0.0D, plugin.getConfig().getDouble(
                    "core.movement.wall-run.stamina-cost", 1.5D));
            if (!survival.consumeStamina(player, "wall running", cost)) {
                wallRunningPlayers.remove(id);
                wallRunUpkeep.remove(id);
                plugin.getUiModule().service().actionBarOwned(player, "movement-stamina",
                        "You're too exhausted to keep wall running.", 45, 40L);
                return;
            }
            wallRunUpkeep.put(id, now);
        }

        double speed = Math.max(0.28D, Math.min(0.58D,
                plugin.getConfig().getDouble("core.movement.wall-run.speed", 0.42D)));
        Vector velocity = alongWall.multiply(speed);
        velocity.add(normal.clone().normalize().multiply(0.06D));
        velocity.setY(Math.max(-0.04D, Math.min(0.12D, player.getVelocity().getY())));
        player.setVelocity(velocity);
        wallRunningPlayers.add(id);
    }

    private void updateTraversalIndicator(Player player) {
        if (!plugin.getConfig().getBoolean("core.hud.enabled", true)
                || !plugin.getConfig().getBoolean("core.hud.combat-feedback.traversal-state", true)) return;
        String state = wallRunningPlayers.contains(player.getUniqueId()) ? "wall_running"
                : player.isClimbing() ? "climbing"
                : player.isGliding() ? "gliding"
                : player.isSwimming() ? "swimming" : "";
        UUID id = player.getUniqueId();
        String previous = traversalStates.getOrDefault(id, "");
        if (state.equals(previous)) return;
        if (state.isEmpty()) traversalStates.remove(id);
        else {
            traversalStates.put(id, state);
            String label = switch (state) {
                case "climbing" -> "↑ CLIMBING";
                case "gliding" -> "✈ GLIDING";
                case "swimming" -> "≈ SWIMMING";
                case "wall_running" -> "↗ WALL RUNNING";
                default -> "";
            };
            plugin.getUiModule().service().actionBar(player,
                    legacy(NamedTextColor.GREEN, "") + label, 12, 30L);
        }
    }

    @Override
    public void disable() {
        clearTrailMarks();
        for (UUID id : Set.copyOf(grantedDoubleJumpFlight)) {
            Player player = org.bukkit.Bukkit.getPlayer(id);
            if (player != null && player.isOnline() && !player.isFlying()) {
                player.setAllowFlight(false);
            }
        }
        grantedDoubleJumpFlight.clear();
        traversalStates.clear();
        wallRunUpkeep.clear();
        wallRunningPlayers.clear();
    }

    private static String legacy(NamedTextColor color, String value) {
        String text = value.isEmpty() ? " " : value;
        String serialized = LegacyComponentSerializer.legacySection().serialize(Component.text(text, color));
        return value.isEmpty() ? serialized.substring(0, serialized.length() - 1) : serialized;
    }

    private final class MovementInputListener implements Listener {
        @EventHandler
        public void onJoin(PlayerJoinEvent event) {
            Player player = event.getPlayer();
            syncDoubleJumpFlight(player);
        }

        @EventHandler(ignoreCancelled = true)
        public void onGroundReset(PlayerMoveEvent event) {
            Player player = event.getPlayer();
            updateWallRun(player);
            updateTraversalIndicator(player);
            if (!isSurvivalPlayer(player) || player.isGliding() || player.isInsideVehicle()) return;
            if (isGrounded(player)) syncDoubleJumpFlight(player);
        }

        private void syncDoubleJumpFlight(Player player) {
            UUID id = player.getUniqueId();
            int requiredAgility = Math.max(1,
                    plugin.getConfig().getInt("core.movement.unlocks.double-jump", 1));
            boolean unlocked = agility(player, 1.0D) >= requiredAgility;
            boolean eligible = isAbilityEnabled("double_jump") && unlocked && isSurvivalPlayer(player)
                    && !player.isInsideVehicle() && !player.isGliding();
            if (eligible && isGrounded(player) && !player.getAllowFlight()) {
                player.setAllowFlight(true);
                grantedDoubleJumpFlight.add(id);
            } else if (!eligible && grantedDoubleJumpFlight.remove(id) && !player.isFlying()) {
                player.setAllowFlight(false);
            }
        }

        @EventHandler
        public void onQuit(PlayerQuitEvent event) {
            Player player = event.getPlayer();
            traversalStates.remove(player.getUniqueId());
            wallRunUpkeep.remove(player.getUniqueId());
            wallRunningPlayers.remove(player.getUniqueId());
            if (grantedDoubleJumpFlight.remove(player.getUniqueId()) && !player.isFlying()) {
                player.setAllowFlight(false);
            }
        }

        @EventHandler
        public void onDoubleJump(PlayerToggleFlightEvent event) {
            Player player = event.getPlayer();
            if (!isAbilityEnabled("double_jump") || !isSurvivalPlayer(player)) return;
            event.setCancelled(true);
            AbilityResult result = abilities.activate(player, "double_jump");
            if (result == AbilityResult.LOCKED || result == AbilityResult.REQUIREMENTS_NOT_MET) {
                if (grantedDoubleJumpFlight.remove(player.getUniqueId())) {
                    player.setFlying(false);
                    player.setAllowFlight(false);
                }
                if (result == AbilityResult.LOCKED) {
                    showActionBar(player, "movement-feedback", net.kyori.adventure.text.Component.text("Double jump unlocks at a higher Platinum level."), 45, 40L);
                } else {
                    showActionBar(player, "movement-feedback", net.kyori.adventure.text.Component.text("Not enough stamina to double jump."), 45, 40L);
                }
            }
        }

        @EventHandler
        public void onSneakMovement(PlayerToggleSneakEvent event) {
            if (!event.isSneaking()) return;
            Player player = event.getPlayer();
            if (!isSurvivalPlayer(player)) return;

            if (isAirborne(player)) {
                if (isAbilityEnabled("wall_jump") && findWallNormal(player) != null) {
                    activate(player, "wall_jump");
                } else if (player.isSprinting() && isAbilityEnabled("combat_roll")) {
                    activate(player, "combat_roll");
                } else if (isAbilityEnabled("air_dash")) {
                    activate(player, "air_dash");
                }
            } else if (player.isSprinting() && isAbilityEnabled("floor_slide")) {
                activate(player, "floor_slide");
            }
        }

        private void activate(Player player, String id) {
            AbilityResult result = abilities.activate(player, id);
            if (result == AbilityResult.LOCKED) {
                showActionBar(player, "movement-feedback", net.kyori.adventure.text.Component.text("That movement ability is locked by your Platinum progression."), 45, 40L);
            } else if (result == AbilityResult.REQUIREMENTS_NOT_MET) {
                showActionBar(player, "movement-feedback", net.kyori.adventure.text.Component.text("Not enough stamina or the movement conditions are not met."), 45, 40L);
            } else if (result == AbilityResult.EXECUTION_FAILED) {
                showActionBar(player, "movement-feedback", net.kyori.adventure.text.Component.text("That movement ability could not be completed."), 45, 40L);
            }
        }
    }
}
