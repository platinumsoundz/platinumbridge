package com.platinum.core.vehicle;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;

import com.platinum.Platinum;
import com.platinum.core.content.ContentId;
import com.platinum.core.content.ContentInstance;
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
import org.bukkit.event.world.ChunkLoadEvent;
import org.bukkit.persistence.PersistentDataType;

import java.io.IOException;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;

/**
 * First native garage/vehicle slice. A profile-owned starter minecart is
 * server-spawned only on existing rails. Optional checkpoint racing uses
 * operator-placed marker blocks; no terrain is generated or overwritten.
 */
public final class VehicleModule implements PlatinumModule, Listener {
    private static final VehicleRegistry VEHICLES = VehicleRegistry.builtIn();
    private static final ContentId STARTER_VEHICLE = ContentId.parse("platinum:vehicle/starter_minecart");
    private static final VehicleDefinition STARTER_DEFINITION = VEHICLES.require(STARTER_VEHICLE);
    private final Map<UUID, RaceState> races = new HashMap<>();
    private final Map<UUID, String> lastMarkers = new HashMap<>();
    private Platinum plugin;
    private ModuleContext moduleContext;
    private NamespacedKey vehicleKey;
    private NamespacedKey ownerKey;

    private record RaceState(long startedAt, RaceCourseRules.Stage stage) { }
    private record MarkerHit(RaceCourseRules.Marker marker, String identity) { }

    @Override public String id() { return "vehicles"; }
    @Override public String displayName() { return "Vehicle Garage and Racing"; }
    @Override public java.util.List<String> dependencies() { return java.util.List.of("profiles"); }

    @Override
    public java.util.List<com.platinum.core.module.FeatureRegistry.Definition> features() {
        return java.util.List.of(
                new com.platinum.core.module.FeatureRegistry.Definition(
                        "vehicles.core", "core.vehicles.enabled", java.util.List.of(), false),
                new com.platinum.core.module.FeatureRegistry.Definition(
                        "vehicles.garage", "core.vehicles.garage.enabled", java.util.List.of("vehicles.core"), false),
                new com.platinum.core.module.FeatureRegistry.Definition(
                        "vehicles.racing", "core.vehicles.racing.enabled", java.util.List.of("vehicles.core"), false)
        );
    }

    @Override
    public void enable(ModuleContext context) {
        if (context.storageScope().isTest()) {
            context.markBlocked("Vehicles remain disabled in Test Mode until vehicle entities, profile persistence, world state and inventory interactions are isolated.");
            return;
        }
        moduleContext = context;
        plugin = (Platinum) context.plugin();
        vehicleKey = com.platinum.core.persistence.PersistentDataKeys.key("owned_vehicle");
        ownerKey = com.platinum.core.persistence.PersistentDataKeys.key("vehicle_owner");
        if (context.isFeatureEnabled("vehicles.garage") || context.isFeatureEnabled("vehicles.racing")) {
            context.registerListener(this);
        }
    }

    @Override
    public void disable() {
        races.clear();
        lastMarkers.clear();
        moduleContext = null;
    }

    /** Saved player-facing race record for the native checkpoint course. */
    public java.util.List<String> racingSummary(Player player) {
        if (player == null || !enabled("racing.enabled")) {
            return java.util.List.of("Checkpoint racing is disabled.");
        }
        try {
            PlayerProfile profile = profile(player);
            long completed = Math.max(0L, profile.longStatistic("adventure.racing.completed"));
            long best = Math.max(0L, profile.longStatistic("adventure.racing.best-ms"));
            String start = material("core.vehicles.racing.start-marker", Material.GOLD_BLOCK).name();
            String checkpoint = material("core.vehicles.racing.checkpoint-marker", Material.EMERALD_BLOCK).name();
            String finish = material("core.vehicles.racing.finish-marker", Material.DIAMOND_BLOCK).name();
            RaceState current = races.get(player.getUniqueId());
            String currentStatus = current == null ? "No race currently in progress"
                    : current.stage() == RaceCourseRules.Stage.STARTED
                    ? "Race started — reach the checkpoint"
                    : "Checkpoint reached — reach the finish";
            if (current != null) currentStatus += " (" + formatTime(Math.max(0L,
                    System.currentTimeMillis() - current.startedAt())) + " elapsed)";
            return java.util.List.of(
                    "Completed races: " + completed,
                    "Personal best: " + (best > 0L ? formatTime(best) : "No recorded time yet"),
                    "Current race: " + currentStatus,
                    "Course order: " + start + " → " + checkpoint + " → " + finish,
                    "Race using your own deployed starter minecart.");
        } catch (RuntimeException unavailable) {
            return java.util.List.of("Your saved racing record is temporarily unavailable.",
                    "Please try again shortly.");
        }
    }

    public boolean claimStarterVehicle(Player player) {
        if (!enabled("garage.enabled")) return false;
        PlayerProfile profile = null;
        boolean newlyGranted = false;
        ContentInstance createdInstance = null;
        try {
            profile = profile(player);
            if (profile.ownsContent(STARTER_VEHICLE)) {
                player.sendMessage(Component.text("Your starter minecart is already in your garage.", NamedTextColor.YELLOW));
                return true;
            }
            profile.ownContent(STARTER_VEHICLE);
            newlyGranted = true;
            createdInstance = createStarterInstance();
            profile.addContentInstance(createdInstance);
            save(player, profile);
            player.sendMessage(Component.text("Starter minecart added to your garage.", NamedTextColor.GREEN));
            return true;
        } catch (RuntimeException failure) {
            if (profile != null) {
                if (createdInstance != null) profile.removeContentInstance(createdInstance.instanceId());
                if (newlyGranted && profile.contentInstances().values().stream()
                        .noneMatch(instance -> instance.contentId().equals(STARTER_VEHICLE))) {
                    profile.releaseContent(STARTER_VEHICLE);
                }
            }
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
            boolean onRail = isRail(rail.getType());
            boolean clearSpace = onRail && rail.getRelative(0, 1, 0).isPassable();
            if (!VehicleGarageRules.mayDeploy(enabled("garage.enabled"), true,
                    player.isInsideVehicle(), onRail, clearSpace)) {
                player.sendMessage(Component.text("The garage can only deploy a minecart on a clear, existing rail.", NamedTextColor.RED));
                return false;
            }
            Location spawn = rail.getLocation().add(0.5D, 0.15D, 0.5D);
            if (!maySpawnOwnedVehicle(player, spawn)) {
                player.sendMessage(Component.text("The garage cannot deploy a vehicle inside a property where you lack build access.", NamedTextColor.RED));
                return false;
            }
            ContentInstance instance = profile.contentInstances().values().stream()
                    .filter(candidate -> candidate.contentId().equals(STARTER_VEHICLE))
                    .findFirst().orElse(null);

            if (instance != null && instance.metadata().containsKey("entity-uuid")) {
                UUID entityId = UUID.fromString(instance.metadata().get("entity-uuid"));
                Entity existing = plugin.getServer().getEntity(entityId);
                if (!(existing instanceof Minecart cart) || !cart.isValid()
                        || !isOwnedVehicle(cart) || !owns(cart, player)) {
                    player.sendMessage(Component.text("Your saved minecart is not currently loaded. Return to its last area before deploying another; the garage will not create a duplicate.", NamedTextColor.YELLOW));
                    return false;
                }
                if (cart.getWorld() != player.getWorld()) {
                    player.sendMessage(Component.text("Your minecart is deployed in another world. Return to that world before using it.", NamedTextColor.YELLOW));
                    return false;
                }
                Location cartLocation = cart.getLocation();
                boolean cartOnRail = isRail(cartLocation.getBlock().getType())
                        || isRail(cartLocation.getBlock().getRelative(0, -1, 0).getType());
                boolean cartNearby = cartLocation.distanceSquared(spawn) <= 16.0D;
                if (!VehicleGarageRules.mayRecall(player.isOnline(), true,
                        rail.getChunk().isLoaded(), clearSpace)
                        || !cartOnRail || !cartNearby
                        || !cart.getPassengers().isEmpty()) {
                    player.sendMessage(Component.text("Your minecart must be empty and on a nearby rail. Long-distance or cross-region vehicle teleporting is disabled.", NamedTextColor.RED));
                    return false;
                }
                if (!cart.addPassenger(player)) {
                    player.sendMessage(Component.text("Your existing minecart could not seat you safely.", NamedTextColor.RED));
                    return false;
                }
                player.sendMessage(Component.text("You boarded your nearby garage minecart.", NamedTextColor.GREEN));
                return true;
            }

            if (instance == null) {
                // Persist ownership before creating a world entity. If the
                // server stops between these steps, the garage still owns a
                // stored vehicle and can safely retry without an orphan cart.
                instance = createStarterInstance();
                profile.addContentInstance(instance);
                try {
                    save(player, profile);
                } catch (RuntimeException saveFailure) {
                    profile.removeContentInstance(instance.instanceId());
                    throw saveFailure;
                }
            }
            Entity entity = player.getWorld().spawnEntity(spawn, EntityType.valueOf(STARTER_DEFINITION.entityType()));
            if (!(entity instanceof Minecart cart)) {
                entity.remove();
                player.sendMessage(Component.text("The vehicle could not be deployed. Your garage ownership is safe; try again later.", NamedTextColor.RED));
                return false;
            }
            cart.getPersistentDataContainer().set(vehicleKey, PersistentDataType.STRING, STARTER_VEHICLE.toString());
            cart.getPersistentDataContainer().set(ownerKey, PersistentDataType.STRING, player.getUniqueId().toString());
            cart.customName(Component.text(player.getName() + "'s Platinum Cart", NamedTextColor.GOLD));
            cart.setCustomNameVisible(true);
            if (!cart.addPassenger(player)) {
                cart.remove();
                player.sendMessage(Component.text("The vehicle could not seat you safely. Your garage ownership is safe; try again later.", NamedTextColor.RED));
                return false;
            }

            Map<String, String> metadata = new LinkedHashMap<>(instance.metadata());
            metadata.put("entity-uuid", cart.getUniqueId().toString());
            metadata.put("world-uuid", player.getWorld().getUID().toString());
            metadata.put("state", "deployed");
            ContentInstance updated = new ContentInstance(instance.instanceId(), instance.contentId(),
                    instance.level(), instance.experience(), instance.customName(),
                    instance.attributes(), metadata);
            profile.updateContentInstance(updated);
            try {
                save(player, profile);
            } catch (RuntimeException saveFailure) {
                profile.updateContentInstance(instance);
                cart.remove();
                throw saveFailure;
            }
            player.sendMessage(Component.text("Starter minecart deployed. Follow the rails to your destination.", NamedTextColor.GREEN));
            return true;
        } catch (RuntimeException failure) {
            plugin.getLogger().warning("Vehicle deployment failed safely: " + failure.getMessage());
            player.sendMessage(Component.text("The garage could not deploy your vehicle.", NamedTextColor.RED));
            return false;
        }
    }

    /**
     * Stores the owner's nearby starter cart without teleporting it or loading
     * its chunk. Ownership is persisted before the world entity is removed.
     */
    public boolean recallStarterVehicle(Player player) {
        if (player == null || !enabled("garage.enabled")) return false;
        PlayerProfile profile = null;
        ContentInstance original = null;
        boolean storedCommitted = false;
        try {
            profile = profile(player);
            original = profile.contentInstances().values().stream()
                    .filter(candidate -> candidate.contentId().equals(STARTER_VEHICLE))
                    .findFirst().orElse(null);
            if (original == null || !"deployed".equalsIgnoreCase(
                    original.metadata().getOrDefault("state", "stored"))) {
                player.sendMessage(Component.text("Your starter vehicle is already stored.", NamedTextColor.GRAY));
                return false;
            }
            String rawEntityId = original.metadata().get("entity-uuid");
            if (rawEntityId == null) {
                player.sendMessage(Component.text("The saved vehicle location is unavailable. Return to its area; the garage will not create a duplicate.", NamedTextColor.YELLOW));
                return false;
            }
            UUID entityId = UUID.fromString(rawEntityId);
            Entity entity = plugin.getServer().getEntity(entityId);
            boolean found = entity instanceof Minecart cart && cart.isValid()
                    && isOwnedVehicle(cart) && owns(cart, player);
            boolean sameWorld = found && entity.getWorld().equals(player.getWorld());
            boolean nearby = sameWorld && entity.getLocation().distanceSquared(player.getLocation()) <= 64.0D;
            boolean empty = found && entity.getPassengers().isEmpty();
            boolean loaded = found && entity.getWorld().isChunkLoaded(
                    entity.getLocation().getBlockX() >> 4, entity.getLocation().getBlockZ() >> 4);
            if (!VehicleGarageRules.mayStore(enabled("garage.enabled"), found, found,
                    empty, sameWorld, nearby, loaded)) {
                player.sendMessage(Component.text("To store your cart, stand within 8 blocks of your own empty cart in the same loaded world.", NamedTextColor.YELLOW));
                return false;
            }
            Map<String, String> metadata = new LinkedHashMap<>(original.metadata());
            metadata.remove("entity-uuid");
            metadata.remove("world-uuid");
            metadata.put("state", "stored");
            ContentInstance stored = new ContentInstance(original.instanceId(), original.contentId(),
                    original.level(), original.experience(), original.customName(),
                    original.attributes(), metadata);
            profile.updateContentInstance(stored);
            try {
                save(player, profile);
                storedCommitted = true;
            } catch (RuntimeException saveFailure) {
                profile.updateContentInstance(original);
                throw saveFailure;
            }
            entity.remove();
            player.sendMessage(Component.text("Your starter cart has been stored safely in the garage.", NamedTextColor.GREEN));
            return true;
        } catch (RuntimeException failure) {
            if (!storedCommitted && profile != null && original != null) {
                profile.updateContentInstance(original);
            }
            plugin.getLogger().warning("Starter vehicle recall failed safely: " + failure.getMessage());
            player.sendMessage(Component.text("The garage could not store your vehicle. Its saved ownership was preserved.", NamedTextColor.RED));
            return false;
        }
    }

    private boolean maySpawnOwnedVehicle(Player actor, Location location) {
        if (!plugin.getConfig().getBoolean("core.properties.enabled", true)) return true;
        try {
            return plugin.getPropertyModule().service()
                    .maySpawnOwnedEntity(actor.getUniqueId(), location);
        } catch (RuntimeException unavailable) {
            plugin.getLogger().warning("Vehicle deployment blocked because property protection is unavailable: "
                    + unavailable.getMessage());
            return false;
        }
    }

    private ContentInstance createStarterInstance() {
        return new ContentInstance(UUID.randomUUID(), STARTER_VEHICLE, 1, 0L, "",
                Map.of(), Map.of("state", "stored"));
    }
    @EventHandler
    public void onVehicleChunkLoad(ChunkLoadEvent event) {
        for (Entity entity : event.getChunk().getEntities()) {
            if (!(entity instanceof Minecart cart) || !isOwnedVehicle(cart)) continue;
            var data = cart.getPersistentDataContainer();
            String rawOwner = data.get(ownerKey, PersistentDataType.STRING);
            if (rawOwner == null) {
                cart.remove();
                continue;
            }
            try {
                UUID ownerId = UUID.fromString(rawOwner);
                PlayerProfile ownerProfile = profile(ownerId);
                ContentInstance record = ownerProfile.contentInstances().values().stream()
                        .filter(instance -> instance.contentId().equals(STARTER_VEHICLE))
                        .findFirst().orElse(null);
                UUID storedEntityId = null;
                if (record != null) {
                    String storedId = record.metadata().get("entity-uuid");
                    try { storedEntityId = storedId == null ? null : UUID.fromString(storedId); }
                    catch (IllegalArgumentException invalidId) { storedEntityId = null; }
                }
                String state = record == null ? "stored" : record.metadata().getOrDefault("state", "stored");
                if (VehicleGarageRules.shouldRemoveLoadedEntity(state, storedEntityId, cart.getUniqueId())) {
                    // Removes orphaned/duplicate carts left by interrupted
                    // spawn, recall or destroy operations. No chunk is loaded
                    // by this reconciliation pass.
                    cart.remove();
                }
            } catch (IllegalArgumentException invalidOwner) {
                cart.remove();
            } catch (RuntimeException failure) {
                // If the profile store is unavailable, preserve the entity;
                // deleting it without authoritative ownership data is unsafe.
                plugin.getLogger().warning("Could not reconcile a loaded garage vehicle safely: " + failure.getMessage());
            }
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

    @EventHandler(priority = org.bukkit.event.EventPriority.MONITOR, ignoreCancelled = true)
    public void onOwnedVehicleDestroyed(VehicleDestroyEvent event) {
        if (!(event.getVehicle() instanceof Minecart cart)
                || !isOwnedVehicle(cart)
                || !(event.getAttacker() instanceof Player player)
                || !owns(cart, player)) return;
        UUID ownerId = player.getUniqueId();
        UUID entityId = cart.getUniqueId();
        moduleContext.runTaskLater(() -> {
            if (cart.isValid()) return;
            try {
                PlayerProfile profile = profile(ownerId);
                for (ContentInstance instance : profile.contentInstances().values()) {
                    if (!entityId.toString().equals(instance.metadata().get("entity-uuid"))) continue;
                    Map<String, String> metadata = new LinkedHashMap<>(instance.metadata());
                    metadata.remove("entity-uuid");
                    metadata.remove("world-uuid");
                    metadata.put("state", "stored");
                    ContentInstance stored = new ContentInstance(instance.instanceId(),
                            instance.contentId(), instance.level(), instance.experience(),
                            instance.customName(), instance.attributes(), metadata);
                    profile.updateContentInstance(stored);
                    try {
                        save(profile);
                    } catch (RuntimeException saveFailure) {
                        profile.updateContentInstance(instance);
                        throw saveFailure;
                    }
                    break;
                }
            } catch (RuntimeException failure) {
                plugin.getLogger().warning("Destroyed vehicle could not be returned to its garage record: " + failure.getMessage());
            }
        }, 0L);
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
            try {
                plugin.getQuestModule().service().recordActivity(player, "complete_race");
            } catch (RuntimeException unavailable) {
                plugin.getLogger().warning("Race challenge progress could not be recorded: " + unavailable.getMessage());
            }
            int reward = clamp(plugin.getConfig().getInt("core.vehicles.racing.reward-xp", 25), 1, 250);
            player.giveExp(reward);
            player.sendMessage(Component.text("Race complete in " + formatTime(elapsed) + "! +" + reward + " vanilla Minecraft XP", NamedTextColor.GOLD));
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
        String rawOwner = cart.getPersistentDataContainer().get(ownerKey, PersistentDataType.STRING);
        UUID owner;
        try { owner = rawOwner == null ? null : UUID.fromString(rawOwner); }
        catch (IllegalArgumentException invalidOwner) { return false; }
        return VehicleGarageRules.mayUse(owner, player.getUniqueId(), isOwnedVehicle(cart));
    }

    private boolean isRail(Material material) {
        return material == Material.RAIL || material == Material.POWERED_RAIL
                || material == Material.DETECTOR_RAIL || material == Material.ACTIVATOR_RAIL;
    }

    private boolean enabled(String feature) {
        if (moduleContext == null) return false;
        return switch (feature) {
            case "garage.enabled" -> moduleContext.isFeatureEnabled("vehicles.garage");
            case "racing.enabled" -> moduleContext.isFeatureEnabled("vehicles.racing");
            default -> false;
        };
    }

    private PlayerProfile profile(Player player) { return profile(player.getUniqueId()); }

    private PlayerProfile profile(UUID playerId) {
        try { return plugin.getPlayerProfileModule().profiles().getOrLoad(playerId); }
        catch (IOException failure) {
            throw new PlayerProfileService.ProfileStorageException("Could not load vehicle profile.", failure);
        }
    }

    private void save(Player player, PlayerProfile profile) { save(profile); }

    private void save(PlayerProfile profile) {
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
