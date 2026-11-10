package com.platinum.core.vehicle;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;

import com.platinum.Platinum;
import com.platinum.core.content.ContentId;
import com.platinum.core.module.ModuleContext;
import com.platinum.core.module.PlatinumModule;
import com.platinum.core.profile.PlayerProfile;
import com.platinum.core.profile.PlayerProfileService;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.block.Block;
import org.bukkit.entity.Entity;
import org.bukkit.entity.EntityType;
import org.bukkit.entity.Minecart;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerMoveEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.event.vehicle.VehicleDamageEvent;
import org.bukkit.event.vehicle.VehicleDestroyEvent;
import org.bukkit.event.vehicle.VehicleEnterEvent;
import org.bukkit.persistence.PersistentDataType;

import java.io.IOException;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * First native garage/vehicle slice. A profile-owned starter minecart is
 * server-spawned only on existing rails. Optional checkpoint racing uses
 * operator-placed marker blocks; no terrain is generated or overwritten.
 */
public final class VehicleModule implements PlatinumModule, Listener {
    private static final ContentId STARTER_VEHICLE = ContentId.parse("platinum:vehicle/starter_minecart");
    private final Map<UUID, RaceState> races = new HashMap<>();
    private final Map<UUID, String> lastMarkers = new HashMap<>();
    private Platinum plugin;
    private NamespacedKey vehicleKey;
    private NamespacedKey ownerKey;

    private record RaceState(long startedAt, RaceCourseRules.Stage stage) { }
    private record MarkerHit(RaceCourseRules.Marker marker, String identity) { }

    @Override public String id() { return "vehicles"; }
    @Override public String displayName() { return "Vehicle Garage and Racing"; }
    @Override public java.util.List<String> dependencies() { return java.util.List.of("profiles"); }

    @Override
    public void enable(ModuleContext context) {
        plugin = (Platinum) context.plugin();
        vehicleKey = new NamespacedKey(plugin, "owned_vehicle");
        ownerKey = new NamespacedKey(plugin, "vehicle_owner");
        context.registerListener(this);
    }

    @Override
    public void disable() {
        races.clear();
        lastMarkers.clear();
    }

    public boolean claimStarterVehicle(Player player) {
        if (!enabled("garage.enabled")) return false;
        PlayerProfile profile = null;
        boolean newlyGranted = false;
        try {
            profile = profile(player);
            if (profile.ownsContent(STARTER_VEHICLE)) {
                player.sendMessage(Component.text("Your starter minecart is already in your garage.", NamedTextColor.YELLOW));
                return true;
            }
            profile.ownContent(STARTER_VEHICLE);
            newlyGranted = true;
            save(player, profile);
            player.sendMessage(Component.text("Starter minecart added to your garage.", NamedTextColor.GREEN));
            return true;
        } catch (RuntimeException failure) {
            if (profile != null && newlyGranted) profile.releaseContent(STARTER_VEHICLE);
            player.sendMessage(Component.text("Your garage could not be saved. No vehicle was granted.", NamedTextColor.RED));
            plugin.getLogger().warning("Starter vehicle ownership could not be saved: " + failure.getMessage());
            return false;
        }
    }

    public boolean spawnStarterVehicle(Player player) {
        if (!enabled("garage.enabled")) return false;
        try {
            PlayerProfile profile = profile(player);
            if (!profile.ownsContent(STARTER_VEHICLE)) {
                player.sendMessage(Component.text("Claim your starter vehicle from the garage first.", NamedTextColor.RED));
                return false;
            }
            if (player.isInsideVehicle()) {
                player.sendMessage(Component.text("Leave your current vehicle before spawning another.", NamedTextColor.YELLOW));
                return false;
            }
            Block rail = player.getLocation().getBlock();
            if (!isRail(rail.getType())) rail = rail.getRelative(0, -1, 0);
            if (!isRail(rail.getType()) || !rail.getRelative(0, 1, 0).isPassable()) {
                player.sendMessage(Component.text("The garage can only deploy a minecart on a clear, existing rail.", NamedTextColor.RED));
                return false;
            }
            for (var world : plugin.getServer().getWorlds()) {
                for (Entity entity : world.getEntities()) {
                    if (!(entity instanceof Minecart cart) || !cart.isValid()) continue;
                    String owner = cart.getPersistentDataContainer().get(ownerKey, PersistentDataType.STRING);
                    if (!player.getUniqueId().toString().equals(owner)) continue;
                    if (world == player.getWorld()) {
                        cart.addPassenger(player);
                        player.sendMessage(Component.text("Your existing minecart has been recalled.", NamedTextColor.GREEN));
                        return true;
                    }
                    cart.remove();
                }
            }
            Location spawn = rail.getLocation().add(0.5D, 0.15D, 0.5D);
            Entity entity = player.getWorld().spawnEntity(spawn, EntityType.MINECART);
            if (!(entity instanceof Minecart cart)) {
                entity.remove();
                player.sendMessage(Component.text("The vehicle could not be deployed.", NamedTextColor.RED));
                return false;
            }
            cart.getPersistentDataContainer().set(vehicleKey, PersistentDataType.STRING, STARTER_VEHICLE.toString());
            cart.getPersistentDataContainer().set(ownerKey, PersistentDataType.STRING, player.getUniqueId().toString());
            cart.customName(Component.text(player.getName() + "'s Platinum Cart", NamedTextColor.GOLD));
            cart.setCustomNameVisible(true);
            if (!cart.addPassenger(player)) {
                cart.remove();
                player.sendMessage(Component.text("The vehicle could not seat you safely.", NamedTextColor.RED));
                return false;
            }
            player.sendMessage(Component.text("Starter minecart deployed. Follow the rails to your destination.", NamedTextColor.GREEN));
            return true;
        } catch (RuntimeException failure) {
            plugin.getLogger().warning("Vehicle deployment failed safely: " + failure.getMessage());
            player.sendMessage(Component.text("The garage could not deploy your vehicle.", NamedTextColor.RED));
            return false;
        }
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent event) {
        races.remove(event.getPlayer().getUniqueId());
        lastMarkers.remove(event.getPlayer().getUniqueId());
    }

    @EventHandler(ignoreCancelled = true)
    public void onVehicleEnter(VehicleEnterEvent event) {
        if (!(event.getVehicle() instanceof Minecart cart) || !(event.getEntered() instanceof Player player)
                || !isOwnedVehicle(cart)) return;
        if (!owns(cart, player)) {
            event.setCancelled(true);
            player.sendMessage(Component.text("This vehicle belongs to another player.", NamedTextColor.RED));
        }
    }

    @EventHandler(ignoreCancelled = true)
    public void onVehicleDamage(VehicleDamageEvent event) {
        if (!(event.getVehicle() instanceof Minecart cart) || !isOwnedVehicle(cart)) return;
        if (event.getAttacker() instanceof Player player && owns(cart, player)) return;
        event.setCancelled(true);
    }

    @EventHandler(ignoreCancelled = true)
    public void onVehicleDestroy(VehicleDestroyEvent event) {
        if (!(event.getVehicle() instanceof Minecart cart) || !isOwnedVehicle(cart)) return;
        if (event.getAttacker() instanceof Player player && owns(cart, player)) return;
        event.setCancelled(true);
    }

    @EventHandler(ignoreCancelled = true)
    public void onRaceMove(PlayerMoveEvent event) {
        if (!enabled("racing.enabled") || event.getTo() == null
                || event.getFrom().getBlockX() == event.getTo().getBlockX()
                && event.getFrom().getBlockY() == event.getTo().getBlockY()
                && event.getFrom().getBlockZ() == event.getTo().getBlockZ()) return;
        Player player = event.getPlayer();
        if (!(player.getVehicle() instanceof Minecart cart) || !isOwnedVehicle(cart) || !owns(cart, player)) {
            races.remove(player.getUniqueId());
            lastMarkers.remove(player.getUniqueId());
            return;
        }
        MarkerHit hit = markerNear(event.getTo());
        if (hit == null) {
            lastMarkers.remove(player.getUniqueId());
            return;
        }
        if (hit.identity().equals(lastMarkers.put(player.getUniqueId(), hit.identity()))) return;
        long now = System.currentTimeMillis();
        switch (hit.marker()) {
            case START -> {
                races.put(player.getUniqueId(), new RaceState(now, RaceCourseRules.Stage.STARTED));
                player.sendMessage(Component.text("Platinum Race started! Pass the emerald checkpoint, then reach the finish.", NamedTextColor.GOLD));
            }
            case CHECKPOINT -> {
                RaceState state = races.get(player.getUniqueId());
                if (state != null && state.stage() == RaceCourseRules.Stage.STARTED) {
                    races.put(player.getUniqueId(), new RaceState(state.startedAt(), RaceCourseRules.advance(state.stage(), RaceCourseRules.Marker.CHECKPOINT)));
                    player.sendMessage(Component.text("Checkpoint reached!", NamedTextColor.AQUA));
                }
            }
            case FINISH -> finishRace(player, now);
        }
    }

    private void finishRace(Player player, long now) {
        RaceState state = races.get(player.getUniqueId());
        if (state == null) return;
        if (!RaceCourseRules.canFinish(state.stage())) {
            player.sendMessage(Component.text("Pass the checkpoint before finishing.", NamedTextColor.RED));
            return;
        }
        long elapsed = Math.max(1L, now - state.startedAt());
        races.remove(player.getUniqueId());
        PlayerProfile profile = null;
        long oldCompleted = 0L, oldBest = 0L;
        try {
            profile = profile(player);
            oldCompleted = profile.longStatistic("adventure.racing.completed");
            oldBest = profile.longStatistic("adventure.racing.best-ms");
            profile.addLongStatistic("adventure.racing.completed", 1L);
            if (oldBest == 0L || elapsed < oldBest) profile.setLongStatistic("adventure.racing.best-ms", elapsed);
            save(player, profile);
            int reward = clamp(plugin.getConfig().getInt("core.vehicles.racing.reward-xp", 25), 1, 250);
            player.giveExp(reward);
            player.sendMessage(Component.text("Race complete in " + formatTime(elapsed) + "! +" + reward + " XP", NamedTextColor.GOLD));
        } catch (RuntimeException failure) {
            if (profile != null) {
                profile.setLongStatistic("adventure.racing.completed", oldCompleted);
                profile.setLongStatistic("adventure.racing.best-ms", oldBest);
            }
            plugin.getLogger().warning("Race result could not be saved: " + failure.getMessage());
            player.sendMessage(Component.text("Race completed, but your result could not be saved. Please tell staff.", NamedTextColor.RED));
        }
    }

    private MarkerHit markerNear(Location location) {
        Material start = material("core.vehicles.racing.start-marker", Material.GOLD_BLOCK);
        Material checkpoint = material("core.vehicles.racing.checkpoint-marker", Material.EMERALD_BLOCK);
        Material finish = material("core.vehicles.racing.finish-marker", Material.DIAMOND_BLOCK);
        int x = location.getBlockX(), y = location.getBlockY(), z = location.getBlockZ();
        for (int dy = -1; dy <= 1; dy++) for (int dx = -1; dx <= 1; dx++) for (int dz = -1; dz <= 1; dz++) {
            Block block = location.getWorld().getBlockAt(x + dx, y + dy, z + dz);
            Material found = block.getType();
            RaceCourseRules.Marker marker = found == start ? RaceCourseRules.Marker.START
                    : found == checkpoint ? RaceCourseRules.Marker.CHECKPOINT
                    : found == finish ? RaceCourseRules.Marker.FINISH : null;
            if (marker != null) return new MarkerHit(marker, marker.name() + ":" + block.getWorld().getUID()
                    + ":" + block.getX() + ":" + block.getY() + ":" + block.getZ());
        }
        return null;
    }

    private Material material(String path, Material fallback) {
        Material configured = Material.matchMaterial(plugin.getConfig().getString(path, fallback.name()));
        return configured == null ? fallback : configured;
    }

    private boolean isOwnedVehicle(Minecart cart) {
        return cart.getPersistentDataContainer().has(vehicleKey, PersistentDataType.STRING);
    }

    private boolean owns(Minecart cart, Player player) {
        String owner = cart.getPersistentDataContainer().get(ownerKey, PersistentDataType.STRING);
        return player.getUniqueId().toString().equals(owner);
    }

    private boolean isRail(Material material) {
        return material == Material.RAIL || material == Material.POWERED_RAIL
                || material == Material.DETECTOR_RAIL || material == Material.ACTIVATOR_RAIL;
    }

    private boolean enabled(String feature) {
        return plugin.getConfig().getBoolean("core.vehicles.enabled", false)
                && plugin.getConfig().getBoolean("core.vehicles." + feature, false);
    }

    private PlayerProfile profile(Player player) {
        try { return plugin.getPlayerProfileModule().profiles().getOrLoad(player.getUniqueId()); }
        catch (IOException failure) {
            throw new PlayerProfileService.ProfileStorageException("Could not load vehicle profile.", failure);
        }
    }

    private void save(Player player, PlayerProfile profile) {
        try { plugin.getPlayerProfileModule().profiles().save(profile.playerId()); }
        catch (IOException failure) {
            throw new PlayerProfileService.ProfileStorageException("Could not save vehicle profile.", failure);
        }
    }

    private static String formatTime(long millis) {
        return String.format(java.util.Locale.ROOT, "%d:%02d.%03d",
                millis / 60_000L, (millis / 1_000L) % 60L, millis % 1_000L);
    }

    private static int clamp(int value, int min, int max) { return Math.max(min, Math.min(max, value)); }
    }
