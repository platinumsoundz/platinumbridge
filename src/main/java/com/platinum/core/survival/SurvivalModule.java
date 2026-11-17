package com.platinum.core.survival;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.serializer.legacy.LegacyComponentSerializer;
import net.kyori.adventure.title.Title;

import com.platinum.core.module.ModuleContext;
import com.platinum.core.module.PlatinumModule;
import com.platinum.core.profile.PlayerProfile;
import com.platinum.core.profile.PlayerProfileModule;
import com.platinum.core.item.ItemIdentityService;
import com.platinum.core.item.ItemModule;
import com.platinum.core.diagnostics.DiagnosticPhase;
import com.platinum.core.diagnostics.DiagnosticSeverity;
import org.bukkit.Bukkit;
import org.bukkit.GameMode;
import org.bukkit.World;
import org.bukkit.entity.Monster;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.CreatureSpawnEvent;
import org.bukkit.event.entity.EntityDeathEvent;
import org.bukkit.event.entity.EntityTargetLivingEntityEvent;
import org.bukkit.event.entity.EntityPickupItemEvent;
import org.bukkit.entity.Item;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerAnimationEvent;
import org.bukkit.event.player.PlayerMoveEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.event.player.PlayerItemConsumeEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.event.block.Action;
import org.bukkit.event.block.BlockPlaceEvent;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.scheduler.BukkitTask;
import org.bukkit.event.world.ChunkLoadEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.ShapedRecipe;
import org.bukkit.NamespacedKey;
import org.bukkit.Material;
import org.bukkit.inventory.meta.PotionMeta;
import org.bukkit.potion.PotionType;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;

import java.io.IOException;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.List;
import java.util.ArrayList;
import java.util.Random;
import java.util.UUID;
import java.time.Duration;

/** First-party hydration, injury, condition and world-event system. */
public final class SurvivalModule implements PlatinumModule {
    private static final String THIRST = "survival.thirst";
    private static final String BLEEDING = "survival.bleeding";
    private static final String FRACTURE = "survival.fracture";
    private static final String INFECTION = "survival.infection";
    private static final String INFECTION_MINUTES = "survival.infection.minutes";
    private static final String TEMPERATURE = "survival.temperature";
    private static final String INITIALISED = "survival.initialised";
    private static final String STAMINA = "survival.stamina";
    private static final String STAMINA_INITIALISED = "survival.stamina.initialised";
    private static final String STAMINA_CAPACITY = "survival.stamina.capacity";
    private static final String FOOD_POISONING = "survival.food_poisoning";
    private static final String BROKEN_ARM = "survival.broken_arm";
    private static final String SPRAIN = "survival.sprain";
    private static final String CONCUSSION = "survival.concussion";
    private final PlayerProfileModule profiles;
    private final ItemModule itemModule;
    private ItemIdentityService identities;
    private MedicalItemFactory medicalItems;
    private final Random random = new Random();
    private final EventDirectorService eventDirector = new EventDirectorService();
    private EventDirectorStore eventDirectorStore;
    private NamespacedKey eventMobKey;
    private NamespacedKey eventDropKey;
    private NamespacedKey eventDropExpiryKey;
    private NamespacedKey contaminatedWaterKey;
    private NamespacedKey medicalStationOwnerKey;
    private final Map<UUID, BukkitTask> medicalStationTasks = new HashMap<>();
    private final Set<UUID> supplyDropSpawnAttempted = new HashSet<>();
    private static final long SUPPLY_DROP_LIFETIME_MILLIS = 600_000L;
    private static final int MAX_SUPPLY_DROP_ITEMS = 3;
    private final Map<UUID, Long> lastHordeWave = new HashMap<>();
    private final Map<UUID, EventDirectorService.Status> announcedEventStatuses = new HashMap<>();
    private static final int MAX_HORDE_MOBS_PER_EVENT = 20;
    private static final int MAX_HORDE_MOBS_GLOBAL = 50;
    private static final int HORDE_MOBS_PER_WAVE = 3;
    private final Map<UUID, Long> bloodMoons = new HashMap<>();
    private final Map<UUID, Long> acidStorms = new HashMap<>();
    private final Map<UUID, Long> bloodMoonStarts = new HashMap<>();
    private final Map<UUID, Long> acidStormStarts = new HashMap<>();
    private final Map<UUID, Long> lastDamage = new HashMap<>();
    private final Map<UUID, Long> lastAcidExposure = new HashMap<>();
    private final Map<UUID, Long> lastJumpStaminaCost = new HashMap<>();
    private final Map<UUID, Long> lastSwingStaminaCost = new HashMap<>();
    private final List<NamespacedKey> registeredRecipes = new ArrayList<>();
    private ModuleContext moduleContext;
    private long simulationTickSeconds = 10L;

    public SurvivalModule(PlayerProfileModule profiles, ItemModule itemModule) {
        this.profiles = profiles;
        this.itemModule = itemModule;
    }
    @Override public String id() { return "survival"; }
    @Override public java.util.List<String> dependencies() { return java.util.List.of("profiles", "items", "ui"); }
    @Override public String displayName() { return "Platinum Survival, Health & Events"; }

    @Override
    public java.util.List<com.platinum.core.module.FeatureRegistry.Definition> features() {
        return java.util.List.of(
                new com.platinum.core.module.FeatureRegistry.Definition(
                        "survival.thirst", "core.survival.features.thirst", java.util.List.of(), true),
                new com.platinum.core.module.FeatureRegistry.Definition(
                        "survival.stamina", "core.survival.features.stamina", java.util.List.of(), true),
                new com.platinum.core.module.FeatureRegistry.Definition(
                        "survival.temperature", "core.survival.features.temperature", java.util.List.of(), true),
                new com.platinum.core.module.FeatureRegistry.Definition(
                        "survival.injuries", "core.survival.features.injuries", java.util.List.of(), true),
                new com.platinum.core.module.FeatureRegistry.Definition(
                        "survival.food-illness", "core.survival.features.food-illness", java.util.List.of(), true),
                new com.platinum.core.module.FeatureRegistry.Definition(
                        "survival.world-events", "core.survival.features.world-events", java.util.List.of(), true),
                new com.platinum.core.module.FeatureRegistry.Definition(
                        "survival.medical-recipes", "core.survival.medical-recipes.enabled",
                        java.util.List.of("survival.injuries"), true),
                new com.platinum.core.module.FeatureRegistry.Definition(
                        "survival.event-director", "core.survival.event-director.enabled",
                        java.util.List.of("survival.world-events"), false)
        );
    }

    public EventDirectorService eventDirector() {
        return eventDirector;
    }

    /** Records objective progress from an event adapter using configured anti-AFK limits. */
    public boolean recordEventContribution(UUID eventId, Player player, String actionId, double amount) {
        long cooldown = moduleContext == null ? 2_000L : moduleContext.plugin().getConfig().getLong(
                "core.survival.event-director.action-cooldown-ms", 2_000L);
        return recordEventContribution(eventId, player, actionId, amount, cooldown);
    }

    public boolean recordEventContribution(UUID eventId, Player player, String actionId,
                                           double amount, long actionCooldownMillis) {
        if (moduleContext == null || player == null || !player.isOnline()
                || !isFeatureEnabled("world-events")
                || !eventDirectorEnabled()) {
            return false;
        }
        try {
            EventDirectorService.Snapshot event = eventDirector.get(eventId);
            EventDirectorService.Region region = event.plan().region();
            var location = player.getLocation();
            if (location.getWorld() == null || !location.getWorld().getUID().equals(region.worldId())
                    || location.getBlockX() < region.minX() || location.getBlockX() > region.maxX()
                    || location.getBlockY() < region.minY() || location.getBlockY() > region.maxY()
                    || location.getBlockZ() < region.minZ() || location.getBlockZ() > region.maxZ()) {
                return false;
            }
            String typeKey = event.plan().kind().name().toLowerCase(java.util.Locale.ROOT).replace('_', '-');
            if (!moduleContext.plugin().getConfig().getBoolean("core.survival.event-types." + typeKey, false)) {
                return false;
            }
            return eventDirector.recordContribution(eventId, player.getUniqueId(), actionId, amount,
                    System.currentTimeMillis(), actionCooldownMillis);
        } catch (RuntimeException failure) {
            reportFailure("event participation", player, failure);
            return false;
        }
    }

    private boolean recordActiveEventObjective(Player player, EventDirectorService.Kind kind,
                                                String actionId, double amount, long cooldownMillis) {
        for (EventDirectorService.Snapshot event : eventDirector.snapshots()) {
            if (event.status() != EventDirectorService.Status.ACTIVE || event.plan().kind() != kind) continue;
            EventDirectorService.Region region = event.plan().region();
            var location = player.getLocation();
            boolean inside = location.getWorld() != null
                    && location.getWorld().getUID().equals(region.worldId())
                    && location.getBlockX() >= region.minX() && location.getBlockX() <= region.maxX()
                    && location.getBlockY() >= region.minY() && location.getBlockY() <= region.maxY()
                    && location.getBlockZ() >= region.minZ() && location.getBlockZ() <= region.maxZ();
            if (inside) {
                boolean recorded = recordEventContribution(event.plan().id(), player,
                        actionId, amount, cooldownMillis);
                if (recorded) {
                    try {
                        ((com.platinum.Platinum) moduleContext.plugin()).getQuestModule()
                                .service().recordEventParticipation(player, event.plan().id().toString().replace("-", ""));
                    } catch (RuntimeException ignored) { }
                }
                return recorded;
            }
        }
        return false;
    }

    /** Pays an eligible event reward through the same atomic profile claim transaction as quests. */
    public boolean claimEventReward(Player player, UUID eventId) {
        if (moduleContext == null || player == null || !player.isOnline()) return false;
        try {
            double minimum = moduleContext.plugin().getConfig().getDouble(
                    "core.survival.event-director.minimum-reward-contribution", 10.0D);
            if (!eventDirector.canClaimReward(eventId, player.getUniqueId(), minimum)) return false;
            PlayerProfile profile = profiles.profiles().getOrLoad(player.getUniqueId());
            long rewardXp = moduleContext.plugin().getConfig().getLong(
                    "core.survival.event-director.reward-xp", 50L);
            String claimKey = "survival.event.reward." + eventId.toString().replace("-", "");
            long previousEventsSurvived = profile.longStatistic(SurvivalStatistics.EVENTS_SURVIVED);
            var result = com.platinum.core.quest.ProfileRewardTransaction.commit(
                    profile, claimKey, rewardXp,
                    ((com.platinum.Platinum) moduleContext.plugin()).getProgressionService(),
                    () -> {
                        SurvivalStatistics.recordEventSurvived(profile);
                        return Boolean.TRUE;
                    }, ignored -> profile.setLongStatistic(
                            SurvivalStatistics.EVENTS_SURVIVED, previousEventsSurvived), () -> {
                        try {
                            profiles.profiles().save(player.getUniqueId());
                            return true;
                        } catch (IOException | RuntimeException saveFailure) {
                            reportFailure("event reward profile save", player, saveFailure);
                            return false;
                        }
                    });
            if (!result.committed()) return false;
            // The profile claim marker is authoritative if a crash occurs before the event ledger save.
            if (!eventDirector.claimReward(eventId, player.getUniqueId(), minimum)) {
                reportFailure("event reward ledger claim", player,
                        new IllegalStateException("Profile reward committed but event claim marker was already present."));
            }
            saveEventDirectorState();
            return true;
        } catch (IOException | RuntimeException failure) {
            reportFailure("event reward claim", player, failure);
            return false;
        }
    }

    /** Forces the event schedule and reward-claim history to durable storage. */
    public void saveEventDirectorState() {
        if (eventDirectorStore == null) return;
        try {
            eventDirectorStore.save(eventDirector);
        } catch (IOException | RuntimeException failure) {
            reportFailure("event director save", null, failure);
        }
    }

    public boolean isFeatureEnabled(String feature) {
        if (moduleContext == null || feature == null) return false;
        return switch (feature) {
            case "thirst", "stamina", "temperature", "injuries", "food-illness", "world-events" ->
                    moduleContext.isFeatureEnabled("survival." + feature);
            default -> false;
        };
    }

    private boolean eventDirectorEnabled() {
        return moduleContext != null && moduleContext.isFeatureEnabled("survival.event-director");
    }

    @Override public void enable(ModuleContext context) {
        if (context.storageScope().isTest()) {
            context.markBlocked("Survival, medical stations and world events remain disabled in Test Mode until player state, item effects, world mutations, event rewards and scheduled recovery are isolated.");
            return;
        }
        this.moduleContext = context;
        this.identities = itemModule.identities();
        this.eventDirectorStore = new EventDirectorStore(context.plugin().getDataFolder().toPath(), context.storageScope());
        this.eventMobKey = com.platinum.core.persistence.PersistentDataKeys.key("event-mob-id");
        this.eventDropKey = com.platinum.core.persistence.PersistentDataKeys.key("event-drop-id");
        this.eventDropExpiryKey = com.platinum.core.persistence.PersistentDataKeys.key("event-drop-expiry");
        this.contaminatedWaterKey = com.platinum.core.persistence.PersistentDataKeys.key("contaminated-water");
        this.medicalStationOwnerKey = com.platinum.core.persistence.PersistentDataKeys.key("medical-station-owner");
        for (EventDirectorService.Snapshot snapshot : eventDirector.snapshots()) {
            if (snapshot.plan().kind() == EventDirectorService.Kind.SUPPLY_DROP
                    && snapshot.status() != EventDirectorService.Status.WARNING
                    && snapshot.status() != EventDirectorService.Status.SCHEDULED) supplyDropSpawnAttempted.add(snapshot.plan().id());
        }
        try {
            if (eventDirectorStore.loadInto(eventDirector)) {
                context.plugin().getLogger().info("[Survival] Restored event director schedule and participation history.");
            }
        } catch (IOException | RuntimeException failure) {
            reportFailure("event director recovery", null, failure);
        }
        this.medicalItems = new MedicalItemFactory(identities);
        if (!context.plugin().getConfig().getBoolean("core.modules.survival.enabled", true)) return;
        if (isFeatureEnabled("injuries")
                && context.isFeatureEnabled("survival.medical-recipes")) {
            registerMedicalRecipes(context);
        }
        context.registerListener(new SurvivalListener(context));
        simulationTickSeconds = Math.max(5L, Math.min(300L,
                context.plugin().getConfig().getLong("core.survival.tick-seconds", 10L)));
        long simulationTicks = simulationTickSeconds * 20L;
        context.runTaskTimer(() -> tickPlayers(context), simulationTicks, simulationTicks);
        context.runTaskTimer(() -> tickBleeding(context), 20L, 20L);
        context.runTaskTimer(() -> tickStamina(context), 20L, 20L);
        context.runTaskTimer(() -> tickEvents(context), 200L, 200L);
        context.runTaskTimer(this::saveEventDirectorState, 1_200L, 1_200L);
        Bukkit.getOnlinePlayers().forEach(this::initialise);
        context.plugin().getLogger().info("[Survival] Native thirst, injuries and world events enabled.");
    }

    /** Reconciles medical crafting recipes after an administrator changes the live settings. */
    public void refreshMedicalRecipes() {
        if (moduleContext == null || !moduleContext.plugin().getConfig()
                .getBoolean("core.modules.survival.enabled", true)) return;
        var registry = com.platinum.Platinum.getInstance().getModuleRegistry();
        if (registry == null || registry.stateOf("survival") != com.platinum.core.module.ModuleState.ENABLED) return;
        for (NamespacedKey key : registeredRecipes) Bukkit.removeRecipe(key);
        registeredRecipes.clear();
        if (isFeatureEnabled("injuries")
                && moduleContext.isFeatureEnabled("survival.medical-recipes")) {
            registerMedicalRecipes(moduleContext);
        }
    }

    private void registerMedicalRecipes(ModuleContext context) {
        var plugin = context.plugin();
        registerMedicalRecipe(plugin, "bandage", MedicalItemFactory.BANDAGE,
                new String[]{"WWW", " P "}, Map.of('W', Material.WHITE_WOOL, 'P', Material.PAPER));
        registerMedicalRecipe(plugin, "splint", MedicalItemFactory.SPLINT,
                new String[]{"SPS", "SPS"}, Map.of('S', Material.STICK, 'P', Material.PAPER));
        registerMedicalRecipe(plugin, "antiseptic", MedicalItemFactory.ANTISEPTIC,
                new String[]{" G ", "HBH", "   "},
                Map.of('G', Material.GHAST_TEAR, 'H', Material.HONEY_BOTTLE, 'B', Material.GLASS_BOTTLE));
        registerMedicalRecipe(plugin, "antibiotics", MedicalItemFactory.ANTIBIOTICS,
                new String[]{" N ", "HGC", "   "},
                Map.of('N', Material.NETHER_WART, 'H', Material.HONEY_BOTTLE,
                        'G', Material.GOLDEN_CARROT, 'C', Material.GLASS_BOTTLE));
        registerMedicalRecipe(plugin, "medical_kit", MedicalItemFactory.MEDICAL_KIT,
                new String[]{"ISI", "BHB", " P "},
                Map.of('I', Material.IRON_INGOT, 'S', Material.SHEARS,
                        'B', Material.WHITE_WOOL, 'H', Material.HONEY_BOTTLE, 'P', Material.PAPER));
        registerMedicalRecipe(plugin, "activated_charcoal", MedicalItemFactory.ACTIVATED_CHARCOAL,
                new String[]{" C ", "CBC", "   "},
                Map.of('C', Material.CHARCOAL, 'B', Material.GLASS_BOTTLE));
        registerMedicalRecipe(plugin, "station", MedicalItemFactory.MEDICAL_STATION,
                new String[]{"IFI", "SCS", "IFI"},
                Map.of('I', Material.IRON_INGOT, 'F', Material.IRON_BARS,
                        'S', Material.SMOOTH_STONE, 'C', Material.CHEST));
    }

    private void registerMedicalRecipe(org.bukkit.plugin.java.JavaPlugin plugin, String keyName, String itemId,
                                       String[] shape, Map<Character, Material> ingredients) {
        NamespacedKey key = com.platinum.core.persistence.PersistentDataKeys.key("medical_" + keyName);
        Bukkit.removeRecipe(key);
        ShapedRecipe recipe = new ShapedRecipe(key, medicalItems.create(itemId));
        recipe.shape(shape);
        ingredients.forEach(recipe::setIngredient);
        Bukkit.addRecipe(recipe);
        registeredRecipes.add(key);
    }

    @Override
    public void disable() {
        saveEventDirectorState();
        cleanupAllEventMobs();
        cleanupAllSupplyDrops(true);
        clearAllEventDirectorBars();
        medicalStationTasks.values().forEach(BukkitTask::cancel);
        medicalStationTasks.clear();
        lastHordeWave.clear();
        announcedEventStatuses.clear();
        if (moduleContext != null) {
            for (Player player : Bukkit.getOnlinePlayers()) {
                try {
                    clearEventBar(player, "event:blood-moon");
                    clearEventBar(player, "event:acid-rain");
                } catch (RuntimeException failure) {
                    reportFailure("event HUD cleanup", player, failure);
                }
            }
        }
        for (NamespacedKey key : registeredRecipes) Bukkit.removeRecipe(key);
        registeredRecipes.clear();
        bloodMoons.clear();
        acidStorms.clear();
        bloodMoonStarts.clear();
        acidStormStarts.clear();
        lastDamage.clear();
        lastAcidExposure.clear();
        lastJumpStaminaCost.clear();
        lastSwingStaminaCost.clear();
    }

    private void initialise(Player player) {
        try {
            PlayerProfile p = profiles.profiles().getOrLoad(player.getUniqueId());
            if (p.statistic(INITIALISED) < 1) {
                p.setStatistic(THIRST, 100);
                p.setStatistic(TEMPERATURE, 37);
                p.setStatistic(STAMINA, 100);
                p.setStatistic(INITIALISED, 1);
            }
            if (p.statistic(STAMINA_INITIALISED) < 1) {
                p.setStatistic(STAMINA, StaminaCapacityRules.BASE_CAPACITY);
                p.setStatistic(STAMINA_INITIALISED, 1);
            }
            reconcileStamina(p);
        } catch (IOException | RuntimeException ex) {
            reportFailure("profile initialisation", player, ex);
            player.sendMessage("§cYour survival profile could not be loaded.");
        }
    }

    public WaterSafety.Assessment assessNearbyWater(Player player) {
        if (player == null || !player.isOnline()) {
            throw new IllegalArgumentException("An online player is required.");
        }
        World world = player.getWorld();
        org.bukkit.Location location = player.getLocation();
        int x = location.getBlockX(), y = location.getBlockY(), z = location.getBlockZ();
        for (int radius = 1; radius <= 6; radius++) {
            for (int dx = -radius; dx <= radius; dx++) {
                for (int dy = -3; dy <= 3; dy++) {
                    for (int dz = -radius; dz <= radius; dz++) {
                        if (Math.max(Math.abs(dx), Math.abs(dz)) != radius) continue;
                        int bx = x + dx, by = y + dy, bz = z + dz;
                        if (!world.isChunkLoaded(bx >> 4, bz >> 4)) continue;
                        org.bukkit.block.Block block = world.getBlockAt(bx, by, bz);
                        if (block.getType() != Material.WATER) continue;
                        if (block.getBlockData() instanceof org.bukkit.block.data.Levelled levelled
                                && levelled.getLevel() != 0) continue;
                        return WaterSafety.assess(world.getBiome(bx, by, bz));
                    }
                }
            }
        }
        return new WaterSafety.Assessment(false, false, "none nearby");
    }

    public ShelterQuality.Assessment assessShelter(Player player) {
        if (player == null || !player.isOnline()) {
            throw new IllegalArgumentException("An online player is required.");
        }
        World world = player.getWorld();
        org.bukkit.Location feet = player.getLocation();
        int x = feet.getBlockX();
        int y = feet.getBlockY();
        int z = feet.getBlockZ();
        int roof = 0, walls = 0, insulation = 0, heat = 0;
        boolean water = false;
        int roofTotal = 9, wallTotal = 8;
        for (int dx = -1; dx <= 1; dx++) {
            for (int dz = -1; dz <= 1; dz++) {
                int bx = x + dx, bz = z + dz;
                if (!world.isChunkLoaded(bx >> 4, bz >> 4)) continue;
                if (y + 2 >= world.getMaxHeight()) continue;
                org.bukkit.block.Block roofBlock = world.getBlockAt(bx, y + 2, bz);
                if (roofBlock.getType().isSolid()) {
                    roof++;
                    if (isShelterInsulation(roofBlock.getType())) insulation++;
                }
                if (Math.abs(dx) + Math.abs(dz) == 1 || Math.abs(dx) == 1 && Math.abs(dz) == 1) {
                    if (dx != 0 || dz != 0) {
                        if (y + 1 >= world.getMaxHeight()) continue;
                        org.bukkit.block.Block wall = world.getBlockAt(bx, y + 1, bz);
                        if (wall.getType().isSolid()) {
                            walls++;
                            if (isShelterInsulation(wall.getType())) insulation++;
                        }
                    }
                }
            }
        }
        org.bukkit.block.Block overhead = world.isChunkLoaded(x >> 4, z >> 4)
                && y + 2 < world.getMaxHeight() ? world.getBlockAt(x, y + 2, z) : null;
        boolean directRoof = overhead != null && overhead.getType().isSolid();
        for (int dx = -4; dx <= 4; dx++) {
            for (int dy = -2; dy <= 2; dy++) {
                for (int dz = -4; dz <= 4; dz++) {
                    int bx = x + dx, by = y + dy, bz = z + dz;
                    if (by < world.getMinHeight() || by >= world.getMaxHeight()
                            || !world.isChunkLoaded(bx >> 4, bz >> 4)) continue;
                    Material type = world.getBlockAt(bx, by, bz).getType();
                    if (type == Material.WATER) water = true;
                    if (type == Material.CAMPFIRE || type == Material.SOUL_CAMPFIRE
                            || type == Material.FURNACE || type == Material.SMOKER || type == Material.BLAST_FURNACE) {
                        org.bukkit.block.Block candidate = world.getBlockAt(bx, by, bz);
                        if (candidate.getBlockData() instanceof org.bukkit.block.data.Lightable lightable
                                && lightable.isLit()) heat++;
                    }
                }
            }
        }
        return ShelterQuality.assess(roof, roofTotal, walls, wallTotal, directRoof,
                Math.min(256, insulation), Math.min(16, heat), water);
    }

    private boolean isShelterInsulation(Material material) {
        return material.name().endsWith("_WOOL") || material == Material.HAY_BLOCK
                || material == Material.MOSS_BLOCK || material == Material.MOSS_CARPET
                || material == Material.SNOW_BLOCK;
    }

    private double staminaCapacity(PlayerProfile profile) {
        if (moduleContext == null || !(moduleContext.plugin() instanceof com.platinum.Platinum platinum)) {
            return StaminaCapacityRules.BASE_CAPACITY;
        }
        try {
            var registry = platinum.getModuleRegistry();
            if (registry == null
                    || registry.stateOf("character-build") != com.platinum.core.module.ModuleState.ENABLED
                    || !registry.isFeatureEnabled("character-build.gameplay")
                    || platinum.getCharacterBuildModule() == null) {
                return StaminaCapacityRules.BASE_CAPACITY;
            }
            return StaminaCapacityRules.capacity(platinum.getCharacterBuildModule()
                    .statProvider().snapshot(profile, true).valueOrBase("stamina"));
        } catch (RuntimeException unavailable) {
            return StaminaCapacityRules.BASE_CAPACITY;
        }
    }

    /** Reconciles saved stamina as a percentage when the character build changes its capacity. */
    private double reconcileStamina(PlayerProfile profile) {
        double nextCapacity = staminaCapacity(profile);
        double previousCapacity = profile.statistic(STAMINA_CAPACITY);
        if (!Double.isFinite(previousCapacity) || previousCapacity < StaminaCapacityRules.BASE_CAPACITY) {
            previousCapacity = StaminaCapacityRules.BASE_CAPACITY;
        }
        double current = StaminaCapacityRules.reconcile(
                profile.statistic(STAMINA), previousCapacity, nextCapacity);
        profile.setStatistic(STAMINA, current);
        profile.setStatistic(STAMINA_CAPACITY, nextCapacity);
        return current;
    }

    /** Percentage for the native Survival menu, preserving the familiar 0–100 display. */
    public int staminaPercent(PlayerProfile profile) {
        if (profile == null) return 0;
        double current = reconcileStamina(profile);
        return StaminaCapacityRules.percent(current, profile.statistic(STAMINA_CAPACITY));
    }

    public boolean hasStamina(Player player, double required) {
        if (!isFeatureEnabled("stamina")) return true;
        if (player == null || !player.isOnline() || !Double.isFinite(required) || required < 0.0D) return false;
        if (required == 0.0D) return true;
        try {
            PlayerProfile profile = profiles.profiles().getOrLoad(player.getUniqueId());
            double current = reconcileStamina(profile);
            return StaminaActionCosts.hasEnough(current, required, profile.statistic(STAMINA_CAPACITY));
        } catch (IOException | RuntimeException ex) {
            return false;
        }
    }

    public boolean consumeStamina(Player player, String action, double cost) {
        if (!isFeatureEnabled("stamina")) return true;
        if (player == null || !player.isOnline() || !Double.isFinite(cost) || cost < 0.0D) return false;
        if (cost == 0.0D) return true;
        try {
            PlayerProfile profile = profiles.profiles().getOrLoad(player.getUniqueId());
            double before = reconcileStamina(profile);
            double capacity = profile.statistic(STAMINA_CAPACITY);
            if (!StaminaActionCosts.hasEnough(before, cost, capacity)) {
                showActionBar(player, "survival-feedback", net.kyori.adventure.text.Component.text("Too exhausted to " + action.toLowerCase() + "."), 45, 40L);
                return false;
            }
            double after = StaminaActionCosts.afterCost(before, cost, capacity);
            profile.setStatistic(STAMINA, after);
            if (after <= 0.0D) player.setSprinting(false);
            showActionBar(player, "survival-feedback", net.kyori.adventure.text.Component.text(
                    action + " • Stamina " + StaminaCapacityRules.percent(after, capacity) + "%"), 45, 40L);
            return true;
        } catch (IOException | RuntimeException ex) {
            com.platinum.Platinum.getInstance().getLogger().warning(
                    "[Survival] Could not charge movement stamina: " + ex.getMessage());
            return false;
        }
    }

    private void drainActionStamina(Player player, String action, double configuredCost) {
        if (!isFeatureEnabled("stamina") || configuredCost <= 0.0D || !Double.isFinite(configuredCost)) return;
        try {
            PlayerProfile profile = profiles.profiles().getOrLoad(player.getUniqueId());
            double before = reconcileStamina(profile);
            double capacity = profile.statistic(STAMINA_CAPACITY);
            double after = StaminaActionCosts.afterCost(before, configuredCost, capacity);
            profile.setStatistic(STAMINA, after);
            if (after <= 0.0D && before > 0.0D) {
                player.setSprinting(false);
                showActionBar(player, "survival-feedback", net.kyori.adventure.text.Component.text("Exhausted! Rest to recover stamina."), 45, 40L);
            } else if (StaminaCapacityRules.percent(after, capacity) <= 20) {
                showActionBar(player, "survival-feedback", net.kyori.adventure.text.Component.text(
                        action + " stamina: " + StaminaCapacityRules.percent(after, capacity) + "%"), 45, 40L);
            }
        } catch (IOException | RuntimeException ex) {
            com.platinum.Platinum.getInstance().getLogger().warning(
                    "[Survival] " + action + " stamina cost failed: " + ex.getMessage());
        }
    }

    private void tickStamina(ModuleContext context) {
        if (!isFeatureEnabled("stamina")) return;
        for (Player player : Bukkit.getOnlinePlayers()) {
            if (player.getGameMode() == GameMode.CREATIVE || player.getGameMode() == GameMode.SPECTATOR) continue;
            try {
                PlayerProfile profile = profiles.profiles().getOrLoad(player.getUniqueId());
                reconcileStamina(profile);
                double capacity = profile.statistic(STAMINA_CAPACITY);
                double stamina = SurvivalTickMath.staminaAfter(
                        profile.statistic(STAMINA), player.isSprinting(),
                        context.plugin().getConfig().getDouble("core.survival.stamina.sprint-drain-per-second", 1.0D),
                        context.plugin().getConfig().getDouble("core.survival.stamina.recovery-per-second", 2.0D),
                        1.0D, capacity);
                profile.setStatistic(STAMINA, stamina);
                if (stamina <= 0.0D && player.isSprinting()) {
                    player.setSprinting(false);
                    showActionBar(player, "survival-feedback", net.kyori.adventure.text.Component.text("Exhausted! Recover your stamina."), 45, 40L);
                } else if (StaminaCapacityRules.percent(stamina, capacity) <= 20) {
                    showActionBar(player, "survival-feedback", net.kyori.adventure.text.Component.text("Stamina: " + StaminaCapacityRules.percent(stamina, capacity) + "%"), 45, 40L);
                }
            } catch (IOException | RuntimeException ex) {
                reportFailure("stamina update", player, ex);
            }
        }
    }

    private void tickPlayers(ModuleContext context) {
        var config = context.plugin().getConfig();
        for (Player player : Bukkit.getOnlinePlayers()) {
            if (player.getGameMode() == GameMode.CREATIVE || player.getGameMode() == GameMode.SPECTATOR) continue;
            try {
                PlayerProfile p = profiles.profiles().getOrLoad(player.getUniqueId());
                int conditionEffectTicks = (int) Math.min(12_000L, simulationTickSeconds * 20L + 40L);
                if (isFeatureEnabled("thirst")) {
                double drainPerMinute = Math.max(0.0D, config.getDouble("core.survival.thirst.drain-per-minute", 0.8D));
                if (player.isSprinting()) drainPerMinute *= config.getDouble("core.survival.thirst.sprint-multiplier", 1.8D);
                if (isHot(player)) drainPerMinute *= config.getDouble("core.survival.thirst.heat-multiplier", 1.5D);
                double drain = SurvivalTickMath.scalePerMinute(drainPerMinute, simulationTickSeconds);
                double thirst = Math.max(0.0D, Math.min(100.0D, p.statistic(THIRST) - drain));
                p.setStatistic(THIRST, thirst);
                if (thirst <= 0 && player.getHealth() > 1) {
                    player.damage(SurvivalTickMath.scalePerMinute(
                            config.getDouble("core.survival.thirst.dehydration-damage", 1.0D), simulationTickSeconds));
                    showActionBar(player, "survival-feedback", net.kyori.adventure.text.Component.text("Dehydrated! Find safe drinking water."), 45, 40L);
                } else if (thirst <= 20) {
                    showActionBar(player, "survival-feedback", net.kyori.adventure.text.Component.text("Thirst: " + Math.round(thirst) + "%"), 45, 40L);
                }
                }
                if (isFeatureEnabled("temperature")) {
                double temperature = Math.max(20.0D, Math.min(50.0D, p.statistic(TEMPERATURE)));
                boolean hotEnvironment = isHot(player);
                boolean coldEnvironment = isCold(player);
                double target = hotEnvironment
                        ? config.getDouble("core.survival.temperature.hot-target", 39.0D)
                        : coldEnvironment ? config.getDouble("core.survival.temperature.cold-target", 34.0D)
                        : config.getDouble("core.survival.temperature.normal-target", 37.0D);
                double insulation = temperatureProtection(player, hotEnvironment, coldEnvironment, config);
                double temperatureChange = SurvivalTickMath.scalePerMinute(
                        config.getDouble("core.survival.temperature.change-per-minute", 0.25D), simulationTickSeconds)
                        * (1.0D - insulation);
                double nextTemperature = SurvivalTickMath.moveTowards(temperature, target, temperatureChange);
                p.setStatistic(TEMPERATURE, nextTemperature);
                if (nextTemperature <= config.getDouble("core.survival.temperature.hypothermia-threshold", 35.0)) {
                    player.addPotionEffect(new PotionEffect(PotionEffectType.SLOWNESS, conditionEffectTicks, 0, true, false, true));
                    showActionBar(player, "survival-feedback", net.kyori.adventure.text.Component.text("Hypothermia: find warmth!"), 45, 40L);
                } else if (nextTemperature >= config.getDouble("core.survival.temperature.heatstroke-threshold", 39.0)) {
                    player.addPotionEffect(new PotionEffect(PotionEffectType.WEAKNESS, conditionEffectTicks, 0, true, false, true));
                    showActionBar(player, "survival-feedback", net.kyori.adventure.text.Component.text("Heatstroke: cool down and hydrate!"), 45, 40L);
                }
                }
                if (isFeatureEnabled("food-illness") && p.statistic(FOOD_POISONING) > 0) {
                    player.addPotionEffect(new PotionEffect(PotionEffectType.NAUSEA, conditionEffectTicks, 0, true, false, true));
                    p.setStatistic(FOOD_POISONING, SurvivalTickMath.recover(p.statistic(FOOD_POISONING),
                            config.getDouble("core.survival.recovery.food-poisoning-per-minute", 0.1D),
                            simulationTickSeconds));
                }
                if (isFeatureEnabled("injuries")) {
                // Serious injuries recover slowly only while the player is genuinely at rest.
                if (!player.isSprinting() && player.getVelocity().lengthSquared() < 0.0025D) {
                    double sprainRecovery = Math.max(0.0D,
                            config.getDouble("core.survival.recovery.sprain-per-minute", 0.05D));
                    double fractureRecovery = Math.max(0.0D,
                            config.getDouble("core.survival.recovery.fracture-per-minute", 0.002D));
                    double armRecovery = Math.max(0.0D,
                            config.getDouble("core.survival.recovery.broken-arm-per-minute", 0.002D));
                    double concussionRecovery = Math.max(0.0D,
                            config.getDouble("core.survival.recovery.concussion-per-minute", 0.03D));
                    p.setStatistic(SPRAIN, SurvivalTickMath.recover(p.statistic(SPRAIN), sprainRecovery, simulationTickSeconds));
                    p.setStatistic(FRACTURE, SurvivalTickMath.recover(p.statistic(FRACTURE), fractureRecovery, simulationTickSeconds));
                    p.setStatistic(BROKEN_ARM, SurvivalTickMath.recover(p.statistic(BROKEN_ARM), armRecovery, simulationTickSeconds));
                    p.setStatistic(CONCUSSION, SurvivalTickMath.recover(p.statistic(CONCUSSION), concussionRecovery, simulationTickSeconds));
                }
                if (p.statistic(FRACTURE) > 0 || p.statistic(SPRAIN) > 0) {
                    player.addPotionEffect(new PotionEffect(PotionEffectType.SLOWNESS, conditionEffectTicks, p.statistic(FRACTURE) > 0 ? 1 : 0, true, false, true));
                }
                if (p.statistic(BROKEN_ARM) > 0) player.addPotionEffect(new PotionEffect(PotionEffectType.WEAKNESS, conditionEffectTicks, 0, true, false, true));
                if (p.statistic(CONCUSSION) > 0) player.addPotionEffect(new PotionEffect(PotionEffectType.NAUSEA, conditionEffectTicks, 0, true, false, true));
                if (p.statistic(INFECTION) > 0) {
                    double previousInfectionMinutes = Math.max(0.0D, p.statistic(INFECTION_MINUTES));
                    double infectionMinutes = previousInfectionMinutes + simulationTickSeconds / 60.0D;
                    p.setStatistic(INFECTION_MINUTES, infectionMinutes);
                    showActionBar(player, "survival-feedback", net.kyori.adventure.text.Component.text("Infection: medical treatment required"), 45, 40L);
                    if (SurvivalTickMath.crossedInterval(previousInfectionMinutes, infectionMinutes, 5.0D)) {
                        player.damage(config.getDouble("core.survival.injuries.infection-damage-per-stage", 0.5D)
                                * Math.max(1.0D, p.statistic(INFECTION)));
                    }
                    double stageMinutes = config.getDouble("core.survival.injuries.infection-stage-minutes", 15.0D);
                    while (infectionMinutes >= stageMinutes && p.statistic(INFECTION) < 3.0D) {
                        p.setStatistic(INFECTION, p.statistic(INFECTION) + 1.0D);
                        infectionMinutes -= stageMinutes;
                        player.sendMessage("§4Your infection has worsened. Find antibiotics immediately.");
                    }
                    p.setStatistic(INFECTION_MINUTES,
                            p.statistic(INFECTION) >= 3.0D ? 0.0D : infectionMinutes);
                }
                }
                SurvivalStatistics.recordTick(p, simulationTickSeconds,
                        isFeatureEnabled("thirst") && p.statistic(THIRST) <= 0.0D,
                        isFeatureEnabled("temperature")
                                && (p.statistic(TEMPERATURE) <= config.getDouble(
                                        "core.survival.temperature.hypothermia-threshold", 35.0D)
                                || p.statistic(TEMPERATURE) >= config.getDouble(
                                        "core.survival.temperature.heatstroke-threshold", 39.0D)),
                        isFeatureEnabled("injuries") && p.statistic(INFECTION) > 0.0D,
                        isFeatureEnabled("injuries") && (p.statistic(BLEEDING) > 0.0D
                                || p.statistic(FRACTURE) > 0.0D || p.statistic(BROKEN_ARM) > 0.0D
                                || p.statistic(SPRAIN) > 0.0D || p.statistic(CONCUSSION) > 0.0D));
            } catch (IOException | RuntimeException ex) {
                reportFailure("player survival update", player, ex);
            }
        }
    }

    /** Bleeding is scheduled independently so its damage interval is not tied to the slower simulation cadence. */
    private void tickBleeding(ModuleContext context) {
        if (!isFeatureEnabled("injuries")) return;
        var config = context.plugin().getConfig();
        long intervalMillis = Math.max(5L, Math.min(600L,
                config.getLong("core.survival.injuries.bleeding-damage-interval-seconds", 60L))) * 1_000L;
        for (Player player : Bukkit.getOnlinePlayers()) {
            if (player.getGameMode() == GameMode.CREATIVE || player.getGameMode() == GameMode.SPECTATOR) continue;
            try {
                PlayerProfile profile = profiles.profiles().getOrLoad(player.getUniqueId());
                UUID id = player.getUniqueId();
                if (profile.statistic(BLEEDING) <= 0.0D) {
                    lastDamage.remove(id);
                    continue;
                }
                long now = System.currentTimeMillis();
                if (now - lastDamage.getOrDefault(id, 0L) < intervalMillis) continue;
                double damage = config.getDouble("core.survival.injuries.bleeding-damage", 1.0D);
                if (damage > 0.0D) player.damage(damage);
                profile.setStatistic(BLEEDING, Math.max(0.0D, profile.statistic(BLEEDING) - 1.0D));
                lastDamage.put(id, now);
            } catch (IOException | RuntimeException failure) {
                reportFailure("bleeding update", player, failure);
            }
        }
    }

    private void processEventDirector(ModuleContext context, long now) {
        eventDirector.tick(now);
        List<EventDirectorService.Snapshot> snapshots = eventDirector.snapshots();
        boolean hasActiveHorde = snapshots.stream().anyMatch(snapshot ->
                snapshot.status() == EventDirectorService.Status.ACTIVE
                        && snapshot.plan().kind() == EventDirectorService.Kind.ZOMBIE_HORDE);
        Map<UUID, Integer> hordeCounts = hasActiveHorde ? countHordeMobsByEvent() : new HashMap<>();
        int globalHordeCount = hordeCounts.values().stream().mapToInt(Integer::intValue).sum();
        Set<UUID> currentIds = new HashSet<>();
        for (EventDirectorService.Snapshot snapshot : snapshots) {
            UUID id = snapshot.plan().id();
            currentIds.add(id);
            EventDirectorService.Status previous = announcedEventStatuses.put(id, snapshot.status());
            if (previous != snapshot.status()) announceEvent(snapshot, context);
            String typeKey = snapshot.plan().kind().name().toLowerCase(java.util.Locale.ROOT).replace('_', '-');
            if (snapshot.status() != EventDirectorService.Status.COMPLETED
                    && snapshot.status() != EventDirectorService.Status.CANCELLED
                    && !context.plugin().getConfig().getBoolean("core.survival.event-types." + typeKey, false)) {
                eventDirector.cancel(id);
                cleanupHordeMobs(id);
                cleanupSupplyDrops(id);
                updateEventDirectorHud(snapshot, now);
                continue;
            }
            if (snapshot.status() == EventDirectorService.Status.PAUSED
                    || snapshot.status() == EventDirectorService.Status.RESOLUTION
                    || snapshot.status() == EventDirectorService.Status.COMPLETED
                    || snapshot.status() == EventDirectorService.Status.CANCELLED) {
                // Also clean restored entities when the first observed state is already terminal/paused.
                cleanupHordeMobs(id);
                cleanupSupplyDrops(id);
                lastHordeWave.remove(id);
                try {
                    var terminal = snapshot.status() == EventDirectorService.Status.CANCELLED
                            ? com.platinum.core.encounter.EncounterDirector.State.CANCELLED
                            : com.platinum.core.encounter.EncounterDirector.State.COMPLETED;
                    ((com.platinum.Platinum) context.plugin()).getCombatModule().encounters()
                            .complete("horde:" + id, terminal);
                } catch (RuntimeException ignored) { }
                updateEventDirectorHud(snapshot, now);
                continue;
            }
            if (snapshot.status() == EventDirectorService.Status.ACTIVE) {
                switch (snapshot.plan().kind()) {
                    case ZOMBIE_HORDE -> {
                        int spawned = spawnHordeWave(snapshot, now, context,
                                hordeCounts.getOrDefault(id, 0), globalHordeCount);
                        if (spawned > 0) {
                            hordeCounts.merge(id, spawned, Integer::sum);
                            globalHordeCount += spawned;
                        }
                    }
                    case BLIZZARD -> applyBlizzard(snapshot);
                    case HEATWAVE -> applyHeatwave(snapshot);
                    case TOXIC_FOG -> applyToxicFog(snapshot);
                    case SUPPLY_DROP -> spawnSupplyDrop(snapshot);
                    default -> { }
                }
            }
            updateEventDirectorHud(snapshot, now);
        }
        announcedEventStatuses.keySet().retainAll(currentIds);
        lastHordeWave.keySet().retainAll(currentIds);
        supplyDropSpawnAttempted.retainAll(currentIds);
    }


    private void clearAllEventDirectorBars() {
        for (EventDirectorService.Snapshot snapshot : eventDirector.snapshots()) {
            String ownerKey = "event:director:" + snapshot.plan().id().toString().replace("-", "");
            for (Player player : Bukkit.getOnlinePlayers()) clearEventBar(player, ownerKey);
        }
    }

    private void updateEventDirectorHud(EventDirectorService.Snapshot snapshot, long now) {
        UUID eventId = snapshot.plan().id();
        EventDirectorService.Region region = snapshot.plan().region();
        World world = Bukkit.getWorld(region.worldId());
        boolean visible = snapshot.status() == EventDirectorService.Status.WARNING
                || snapshot.status() == EventDirectorService.Status.ACTIVE
                || snapshot.status() == EventDirectorService.Status.PAUSED
                || snapshot.status() == EventDirectorService.Status.RESOLUTION;
        String ownerKey = "event:director:" + eventId.toString().replace("-", "");
        double progress = 1.0D;
        if (snapshot.status() == EventDirectorService.Status.ACTIVE) {
            long elapsed = Math.max(0L, now - snapshot.phaseStartedAtMillis());
            progress = Math.max(0.0D, Math.min(1.0D,
                    1.0D - ((double) elapsed / Math.max(1L, snapshot.plan().activeMillis()))));
        } else if (snapshot.status() == EventDirectorService.Status.RESOLUTION) {
            progress = 0.25D;
        } else if (snapshot.status() == EventDirectorService.Status.PAUSED) {
            progress = 0.5D;
        }
        String phase = snapshot.status().name().toLowerCase(java.util.Locale.ROOT);
        String kind = snapshot.plan().kind().name().replace('_', ' ');
        org.bukkit.boss.BarColor color = switch (snapshot.plan().kind()) {
            case BLIZZARD -> org.bukkit.boss.BarColor.BLUE;
            case HEATWAVE -> org.bukkit.boss.BarColor.YELLOW;
            case TOXIC_FOG -> org.bukkit.boss.BarColor.GREEN;
            case SUPPLY_DROP -> org.bukkit.boss.BarColor.WHITE;
            default -> org.bukkit.boss.BarColor.RED;
        };
        for (Player player : Bukkit.getOnlinePlayers()) {
            boolean inside = visible && world != null && player.getWorld().getUID().equals(region.worldId())
                    && player.getLocation().getBlockX() >= region.minX()
                    && player.getLocation().getBlockX() <= region.maxX()
                    && player.getLocation().getBlockY() >= region.minY()
                    && player.getLocation().getBlockY() <= region.maxY()
                    && player.getLocation().getBlockZ() >= region.minZ()
                    && player.getLocation().getBlockZ() <= region.maxZ();
            if (!inside) {
                clearEventBar(player, ownerKey);
                continue;
            }
            double contribution = eventDirector.contribution(eventId, player.getUniqueId());
            String title = "§e" + kind + " §7| §f" + phase + " §7| §aContribution: "
                    + String.format(java.util.Locale.ROOT, "%.1f", contribution);
            showEventBar(player, ownerKey, title, progress, color,
                    org.bukkit.boss.BarStyle.SOLID, 70, 240L);
        }
    }

    private void announceEvent(EventDirectorService.Snapshot snapshot, ModuleContext context) {
        World world = Bukkit.getWorld(snapshot.plan().region().worldId());
        if (world == null) return;
        String title;
        String subtitle;
        String message;
        switch (snapshot.status()) {
            case WARNING -> {
                switch (snapshot.plan().kind()) {
                    case BLIZZARD -> {
                        title = "§bBlizzard warning";
                        subtitle = "§fFind a lit campfire and shelter";
                        message = "§bA blizzard is approaching. Use a lit campfire in the event area to earn contribution.";
                    }
                    case HEATWAVE -> {
                        title = "§6Heatwave warning";
                        subtitle = "§eCarry water and watch your thirst";
                        message = "§6A heatwave is approaching. Water bottles help you endure it and earn contribution.";
                    }
                    case TOXIC_FOG -> {
                        title = "§2Toxic fog warning";
                        subtitle = "§aGet under a solid roof; carry milk";
                        message = "§2Toxic fog is approaching. Solid roofs reduce exposure; milk is a countermeasure.";
                    }
                    case SUPPLY_DROP -> {
                        title = "§eSupply drop incoming";
                        subtitle = "§fSearch the event zone for marked supplies";
                        message = "§eA supply drop is arriving. Recover the tagged supplies inside the event area to earn contribution.";
                    }
                    default -> {
                        title = "§cIncoming event";
                        subtitle = "§ePrepare your defences";
                        message = "§cA " + snapshot.plan().kind().name().replace('_', ' ')
                                + " is approaching your area.";
                    }
                }
            }
            case ACTIVE -> {
                title = "§4EVENT ACTIVE";
                switch (snapshot.plan().kind()) {
                    case BLIZZARD -> {
                        subtitle = "§bStay warm";
                        message = "§bThe blizzard is active. Lit campfires slow your temperature loss.";
                    }
                    case HEATWAVE -> {
                        subtitle = "§6Stay hydrated";
                        message = "§6The heatwave is active. Your body temperature and thirst will rise.";
                    }
                    case TOXIC_FOG -> {
                        subtitle = "§2Avoid exposure";
                        message = "§2Toxic fog is active. A solid roof reduces infection pressure; drinking milk earns contribution.";
                    }
                    case SUPPLY_DROP -> {
                        subtitle = "§eRecover supplies";
                        message = "§eRecover the marked supply items inside this event area before they expire.";
                    }
                    default -> {
                        subtitle = "§c" + snapshot.plan().kind().name().replace('_', ' ');
                        message = "§cThe event has begun. Work together to survive.";
                    }
                }
            }
            case PAUSED -> {
                title = "§7Event paused";
                subtitle = "§fAwaiting staff resume";
                message = "§7The event has been paused by staff.";
            }
            case RESOLUTION -> {
                title = "§6Event resolving";
                subtitle = "§eSecure the area";
                message = "§6The main event phase has ended. Clear remaining threats.";
            }
            case COMPLETED -> {
                title = "§aEvent complete";
                subtitle = "§fThank you for participating";
                message = "§aThe event has ended. Eligible players can claim with /platinum event claim "
                        + snapshot.plan().id() + ".";
            }
            case CANCELLED -> {
                title = "§7Event cancelled";
                subtitle = "§fThe area is being cleared";
                message = "§7The event was cancelled by staff.";
            }
            default -> { return; }
        }
        Set<UUID> participants = eventDirector.participantIds(snapshot.plan().id());
        Set<UUID> regionPlayers = new HashSet<>();
        for (Player player : playersInEventRegion(world, snapshot.plan().region())) {
            regionPlayers.add(player.getUniqueId());
        }
        String announcementCategory = switch (snapshot.plan().kind()) {
            case SUPPLY_DROP -> "supply-drops";
            case BLIZZARD, HEATWAVE, TOXIC_FOG -> "weather";
            default -> "world-events";
        };
        var importance = snapshot.status() == EventDirectorService.Status.WARNING
                || snapshot.status() == EventDirectorService.Status.ACTIVE
                ? com.platinum.core.announcement.WorldAnnouncementService.Importance.HIGH
                : com.platinum.core.announcement.WorldAnnouncementService.Importance.NORMAL;
        String announcementKey = snapshot.plan().kind().name().toLowerCase(java.util.Locale.ROOT)
                + ":" + snapshot.status().name().toLowerCase(java.util.Locale.ROOT);
        boolean sentWorldAnnouncement = ((com.platinum.Platinum) context.plugin()).getAnnouncementService()
                .announceWorld(announcementCategory, announcementKey, importance, message, world);
        for (Player player : world.getPlayers()) {
            if (!participants.contains(player.getUniqueId())
                    && !regionPlayers.contains(player.getUniqueId())) continue;
            showTitle(player, "survival-event-status", title, subtitle, 60, 80L);
            if (!sentWorldAnnouncement) player.sendMessage(message);
        }
    }

    private void applyBlizzard(EventDirectorService.Snapshot snapshot) {
        World world = Bukkit.getWorld(snapshot.plan().region().worldId());
        if (world == null) return;
        double intensity = snapshot.plan().intensity();
        for (Player player : playersInEventRegion(world, snapshot.plan().region())) {
            try {
                PlayerProfile profile = profiles.profiles().getOrLoad(player.getUniqueId());
                double cooling = isNearLitCampfire(player) ? 0.01D : 0.05D;
                profile.setStatistic(TEMPERATURE,
                        Math.max(0.0D, profile.statistic(TEMPERATURE) - (cooling * intensity)));
            } catch (IOException | RuntimeException failure) {
                reportFailure("blizzard temperature effect", player, failure);
            }
        }
    }

    private void applyHeatwave(EventDirectorService.Snapshot snapshot) {
        World world = Bukkit.getWorld(snapshot.plan().region().worldId());
        if (world == null) return;
        double intensity = snapshot.plan().intensity();
        for (Player player : playersInEventRegion(world, snapshot.plan().region())) {
            try {
                PlayerProfile profile = profiles.profiles().getOrLoad(player.getUniqueId());
                profile.setStatistic(TEMPERATURE,
                        Math.min(100.0D, profile.statistic(TEMPERATURE) + (0.05D * intensity)));
                profile.setStatistic(THIRST,
                        Math.max(0.0D, profile.statistic(THIRST) - (0.05D * intensity)));
            } catch (IOException | RuntimeException failure) {
                reportFailure("heatwave survival effect", player, failure);
            }
        }
    }

    private void applyToxicFog(EventDirectorService.Snapshot snapshot) {
        World world = Bukkit.getWorld(snapshot.plan().region().worldId());
        if (world == null) return;
        double intensity = snapshot.plan().intensity();
        for (Player player : playersInEventRegion(world, snapshot.plan().region())) {
            try {
                PlayerProfile profile = profiles.profiles().getOrLoad(player.getUniqueId());
                boolean sheltered = isUnderSolidRoof(player);
                double exposure = toxicFogInfectionPerPulse(snapshot.plan().intensity(), sheltered);
                profile.setStatistic(INFECTION,
                        Math.max(0.0D, Math.min(100.0D, profile.statistic(INFECTION) + exposure)));
                if (!sheltered) {
                    profile.setStatistic(THIRST,
                            Math.max(0.0D, profile.statistic(THIRST) - (0.01D * intensity)));
                }
            } catch (IOException | RuntimeException failure) {
                reportFailure("toxic fog survival effect", player, failure);
            }
        }
    }

    static double toxicFogInfectionPerPulse(int intensity, boolean sheltered) {
        if (intensity < 1 || intensity > 5) throw new IllegalArgumentException("Intensity must be 1–5.");
        return sheltered ? 0.002D : 0.025D * intensity;
    }

    private boolean isUnderSolidRoof(Player player) {
        var location = player.getLocation();
        int x = location.getBlockX();
        int y = location.getBlockY();
        int z = location.getBlockZ();
        if (!player.getWorld().isChunkLoaded(x >> 4, z >> 4)
                || y + 2 >= player.getWorld().getMaxHeight()) return false;
        var roof = player.getWorld().getBlockAt(x, y + 2, z);
        return roof.getType().isSolid() && !roof.isLiquid();
    }

    private boolean isNearLitCampfire(Player player) {
        var location = player.getLocation().getBlock();
        World world = player.getWorld();
        for (int dx = -3; dx <= 3; dx++) {
            for (int dy = -1; dy <= 2; dy++) {
                for (int dz = -3; dz <= 3; dz++) {
                    int x = location.getX() + dx;
                    int z = location.getZ() + dz;
                    if (!world.isChunkLoaded(x >> 4, z >> 4)) continue;
                    var block = world.getBlockAt(x, location.getY() + dy, z);
                    if (block.getBlockData() instanceof org.bukkit.block.data.type.Campfire campfire
                            && campfire.isLit()) return true;
                }
            }
        }
        return false;
    }

    private List<Player> playersInEventRegion(World world, EventDirectorService.Region region) {
        return world.getPlayers().stream().filter(player -> {
            var location = player.getLocation();
            return location.getBlockX() >= region.minX() && location.getBlockX() <= region.maxX()
                    && location.getBlockY() >= region.minY() && location.getBlockY() <= region.maxY()
                    && location.getBlockZ() >= region.minZ() && location.getBlockZ() <= region.maxZ();
        }).toList();
    }


    private void spawnSupplyDrop(EventDirectorService.Snapshot snapshot) {
        UUID eventId = snapshot.plan().id();
        if (supplyDropSpawnAttempted.contains(eventId)) return;
        EventDirectorService.Region region = snapshot.plan().region();
        World world = Bukkit.getWorld(region.worldId());
        if (world == null) return;
        int x = region.minX() + (region.maxX() - region.minX()) / 2;
        int z = region.minZ() + (region.maxZ() - region.minZ()) / 2;
        if (!world.isChunkLoaded(x >> 4, z >> 4)) return;
        int y = world.getHighestBlockYAt(x, z) + 1;
        if (y < region.minY() || y > region.maxY() || y <= world.getMinHeight() || y >= world.getMaxHeight()) return;
        if (!world.getBlockAt(x, y - 1, z).getType().isSolid()
                || !world.getBlockAt(x, y, z).isPassable()) return;
        org.bukkit.Location location = new org.bukkit.Location(world, x + 0.5D, y, z + 0.5D);
        Material[] supplies = {Material.CHEST, Material.WATER_BUCKET, Material.GOLDEN_APPLE};
        int spawned = 0;
        for (int i = 0; i < boundedSupplyDropItemCount(supplies.length); i++) {
            Item dropped = null;
            try {
                dropped = world.dropItem(location, new ItemStack(supplies[i], 1));
                dropped.setPickupDelay(20);
                dropped.getPersistentDataContainer().set(eventDropKey,
                        org.bukkit.persistence.PersistentDataType.STRING, eventId.toString());
                dropped.getPersistentDataContainer().set(eventDropExpiryKey,
                        org.bukkit.persistence.PersistentDataType.LONG,
                        System.currentTimeMillis() + SUPPLY_DROP_LIFETIME_MILLIS);
                spawned++;
            } catch (RuntimeException failure) {
                if (dropped != null) dropped.remove();
                reportFailure("supply drop spawn", null, failure);
                break;
            }
        }
        if (shouldMarkSupplyDropAttempt(spawned)) supplyDropSpawnAttempted.add(eventId);
    }
    private void cleanupSupplyDrops(UUID eventId) {
        if (eventDropKey == null) return;
        String id = eventId.toString();
        for (World world : Bukkit.getWorlds()) for (Item item : world.getEntitiesByClass(Item.class)) {
            if (id.equals(item.getPersistentDataContainer().get(eventDropKey, org.bukkit.persistence.PersistentDataType.STRING))) item.remove();
        }
    }
    private void cleanupAllSupplyDrops() {
        cleanupAllSupplyDrops(false);
    }

    private void cleanupAllSupplyDrops(boolean preserveActiveEvents) {
        if (eventDropKey == null) return;
        Set<String> retainedEventIds = preserveActiveEvents
                ? eventDirector.snapshots().stream()
                    .filter(snapshot -> snapshot.plan().kind() == EventDirectorService.Kind.SUPPLY_DROP)
                    .filter(snapshot -> snapshot.status() == EventDirectorService.Status.WARNING
                            || snapshot.status() == EventDirectorService.Status.ACTIVE)
                    .map(snapshot -> snapshot.plan().id().toString())
                    .collect(java.util.stream.Collectors.toSet())
                : Set.of();
        for (World world : Bukkit.getWorlds()) for (Item item : world.getEntitiesByClass(Item.class)) {
            String eventId = item.getPersistentDataContainer().get(
                    eventDropKey, org.bukkit.persistence.PersistentDataType.STRING);
            if (eventId != null && !retainedEventIds.contains(eventId)) item.remove();
        }
    }
    static boolean shouldMarkSupplyDropAttempt(int successfullySpawned) {
        return successfullySpawned > 0;
    }

    static int boundedSupplyDropItemCount(int requested) {
        return Math.max(0, Math.min(MAX_SUPPLY_DROP_ITEMS, requested));
    }

    static boolean isSupplyDropExpired(long expiresAtMillis, long nowMillis) {
        return expiresAtMillis <= nowMillis;
    }

    private void expireSupplyDrop(Item item) {
        Long expires = item.getPersistentDataContainer().get(eventDropExpiryKey, org.bukkit.persistence.PersistentDataType.LONG);
        if (expires != null && isSupplyDropExpired(expires, System.currentTimeMillis())) item.remove();
    }

    private int spawnHordeWave(EventDirectorService.Snapshot snapshot, long now, ModuleContext context,
                               int current, int global) {
        UUID eventId = snapshot.plan().id();
        if (now - lastHordeWave.getOrDefault(eventId, 0L) < 10_000L) return 0;
        World world = Bukkit.getWorld(snapshot.plan().region().worldId());
        if (world == null) return 0;
        List<Player> participants = playersInEventRegion(world, snapshot.plan().region());
        for (org.bukkit.entity.Zombie existing : world.getEntitiesByClass(org.bukkit.entity.Zombie.class)) {
            String owner = existing.getPersistentDataContainer().get(eventMobKey,
                    org.bukkit.persistence.PersistentDataType.STRING);
            if (!eventId.toString().equals(owner)) continue;
            EventDirectorService.Region activeRegion = snapshot.plan().region();
            var mobLocation = existing.getLocation();
            boolean mobInside = mobLocation.getBlockX() >= activeRegion.minX()
                    && mobLocation.getBlockX() <= activeRegion.maxX()
                    && mobLocation.getBlockY() >= activeRegion.minY()
                    && mobLocation.getBlockY() <= activeRegion.maxY()
                    && mobLocation.getBlockZ() >= activeRegion.minZ()
                    && mobLocation.getBlockZ() <= activeRegion.maxZ();
            if (!mobInside) {
                existing.remove();
                continue;
            }
            if (!(existing.getTarget() instanceof Player target)) continue;
            var targetLocation = target.getLocation();
            boolean targetInside = targetLocation.getBlockX() >= activeRegion.minX()
                    && targetLocation.getBlockX() <= activeRegion.maxX()
                    && targetLocation.getBlockY() >= activeRegion.minY()
                    && targetLocation.getBlockY() <= activeRegion.maxY()
                    && targetLocation.getBlockZ() >= activeRegion.minZ()
                    && targetLocation.getBlockZ() <= activeRegion.maxZ();
            if (!targetInside) existing.setTarget(null);
        }
        if (participants.isEmpty()) return 0;
        int requested = Math.max(0, Math.min(64,
                HORDE_MOBS_PER_WAVE * snapshot.plan().intensity()));
        int eventBudget = com.platinum.core.mob.MobSpawnBudget.allowedWaveSize(
                requested, current, MAX_HORDE_MOBS_PER_EVENT, requested);
        int amount = com.platinum.core.mob.MobSpawnBudget.allowedWaveSize(
                eventBudget, global, MAX_HORDE_MOBS_GLOBAL, eventBudget);
        if (amount <= 0) return 0;
        EventDirectorService.Region region = snapshot.plan().region();
        int spawned = 0;
        for (int attempt = 0; attempt < amount * 8 && spawned < amount; attempt++) {
            int x = region.minX() + random.nextInt(region.maxX() - region.minX() + 1);
            int z = region.minZ() + random.nextInt(region.maxZ() - region.minZ() + 1);
            if (!world.isChunkLoaded(x >> 4, z >> 4)) continue;
            int y = world.getHighestBlockYAt(x, z) + 1;
            if (y < region.minY() || y + 1 > region.maxY()) continue;
            var ground = world.getBlockAt(x, y - 1, z);
            var feet = world.getBlockAt(x, y, z);
            var head = world.getBlockAt(x, y + 1, z);
            if (!ground.getType().isSolid() || !feet.isPassable() || !head.isPassable()) continue;
            org.bukkit.Location spawn = new org.bukkit.Location(world, x + 0.5D, y, z + 0.5D);
            if (participants.stream().anyMatch(player -> player.getLocation().distanceSquared(spawn) < 100.0D)) {
                continue;
            }
            try {
                org.bukkit.entity.Zombie zombie = (org.bukkit.entity.Zombie) world.spawnEntity(
                        spawn, org.bukkit.entity.EntityType.ZOMBIE);
                zombie.getPersistentDataContainer().set(eventMobKey,
                        org.bukkit.persistence.PersistentDataType.STRING, eventId.toString());
                try {
                    ((com.platinum.Platinum) context.plugin()).getCombatModule().encounters()
                            .begin("horde:" + eventId, zombie,
                                    com.platinum.core.encounter.EncounterDirector.Type.HORDE);
                } catch (RuntimeException unavailable) {
                    reportFailure("shared horde encounter registration", null, unavailable);
                }
                zombie.setRemoveWhenFarAway(true);
                zombie.customName(legacyComponent("§cHorde Zombie"));
                zombie.setCustomNameVisible(false);
                spawned++;
            } catch (RuntimeException spawnFailure) {
                reportFailure("zombie horde spawn", null, spawnFailure);
                break;
            }
        }
        lastHordeWave.put(eventId, now);
        return spawned;
    }

    private Map<UUID, Integer> countHordeMobsByEvent() {
        Map<UUID, Integer> counts = new HashMap<>();
        if (eventMobKey == null) return counts;
        for (World world : Bukkit.getWorlds()) {
            for (org.bukkit.entity.Zombie zombie : world.getEntitiesByClass(org.bukkit.entity.Zombie.class)) {
                String owner = zombie.getPersistentDataContainer().get(eventMobKey,
                        org.bukkit.persistence.PersistentDataType.STRING);
                if (owner == null) continue;
                try {
                    UUID eventId = UUID.fromString(owner);
                    EventDirectorService.Snapshot event = eventDirector.get(eventId);
                    if (event.status() != EventDirectorService.Status.ACTIVE
                            || event.plan().kind() != EventDirectorService.Kind.ZOMBIE_HORDE) {
                        zombie.remove();
                        continue;
                    }
                    try {
                        ((com.platinum.Platinum) moduleContext.plugin()).getCombatModule().encounters()
                                .begin("horde:" + eventId, zombie,
                                        com.platinum.core.encounter.EncounterDirector.Type.HORDE);
                    } catch (RuntimeException ignored) { }
                    counts.merge(eventId, 1, Integer::sum);
                } catch (IllegalArgumentException invalidOwner) {
                    zombie.remove();
                }
            }
        }
        return counts;
    }

    private void cleanupHordeMobs(UUID eventId) {
        if (eventMobKey == null) return;
        String id = eventId.toString();
        for (World world : Bukkit.getWorlds()) {
            for (org.bukkit.entity.Zombie zombie : world.getEntitiesByClass(org.bukkit.entity.Zombie.class)) {
                String owner = zombie.getPersistentDataContainer().get(eventMobKey,
                        org.bukkit.persistence.PersistentDataType.STRING);
                if (id.equals(owner)) zombie.remove();
            }
        }
    }

    private void cleanupAllEventMobs() {
        if (eventMobKey == null) return;
        for (World world : Bukkit.getWorlds()) {
            for (org.bukkit.entity.Zombie zombie : world.getEntitiesByClass(org.bukkit.entity.Zombie.class)) {
                if (zombie.getPersistentDataContainer().has(eventMobKey,
                        org.bukkit.persistence.PersistentDataType.STRING)) zombie.remove();
            }
        }
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onThunderstormChange(org.bukkit.event.weather.ThunderChangeEvent event) {
        World world = event.getWorld();
        if (event.toThunderState()) {
            ((com.platinum.Platinum) moduleContext.plugin()).getAnnouncementService().announceWorld(
                    "weather", "thunderstorm-started",
                    com.platinum.core.announcement.WorldAnnouncementService.Importance.NORMAL,
                    "A thunderstorm is building over " + world.getName() + ".", world);
        } else {
            ((com.platinum.Platinum) moduleContext.plugin()).getAnnouncementService().announceWorld(
                    "weather", "thunderstorm-ended",
                    com.platinum.core.announcement.WorldAnnouncementService.Importance.LOW,
                    "The thunderstorm has passed over " + world.getName() + ".", world);
        }
    }

    private void tickEvents(ModuleContext context) {
        if (!isFeatureEnabled("world-events")) {
            cleanupAllEventMobs();
            cleanupAllSupplyDrops();
            supplyDropSpawnAttempted.clear();
            clearAllEventDirectorBars();
            for (Player player : Bukkit.getOnlinePlayers()) {
                clearEventBar(player, "event:blood-moon");
                clearEventBar(player, "event:acid-rain");
            }
            bloodMoons.clear(); acidStorms.clear(); bloodMoonStarts.clear(); acidStormStarts.clear();
            return;
        }
        long now = System.currentTimeMillis();
        if (eventDropKey != null) {
            for (World world : Bukkit.getWorlds()) {
                for (Item item : world.getEntitiesByClass(Item.class)) {
                    if (item.getPersistentDataContainer().has(eventDropKey,
                            org.bukkit.persistence.PersistentDataType.STRING)) expireSupplyDrop(item);
                }
            }
        }
        if (eventDirectorEnabled()) {
            processEventDirector(context, now);
        } else {
            cleanupAllEventMobs();
            cleanupAllSupplyDrops();
            supplyDropSpawnAttempted.clear();
            clearAllEventDirectorBars();
        }
        if (!context.plugin().getConfig().getBoolean("core.survival.events.blood-moon-enabled", true)) {
            bloodMoons.clear();
            bloodMoonStarts.clear();
            for (World world : Bukkit.getWorlds()) {
                for (Player player : world.getPlayers()) {
                    clearEventBar(player, "event:blood-moon");
                }
            }
        }
        if (!context.plugin().getConfig().getBoolean("core.survival.events.acid-rain-enabled", true)) {
            acidStorms.clear();
            acidStormStarts.clear();
            lastAcidExposure.clear();
            for (World world : Bukkit.getWorlds()) {
                for (Player player : world.getPlayers()) {
                    clearEventBar(player, "event:acid-rain");
                }
            }
        }
        for (World world : Bukkit.getWorlds()) {
            try {
            Long acidEnd = acidStorms.get(world.getUID());
            if (acidEnd != null && now >= acidEnd) {
                acidStorms.remove(world.getUID());
                acidStormStarts.remove(world.getUID());
                boolean announced = ((com.platinum.Platinum) context.plugin()).getAnnouncementService()
                        .announceWorld("weather", "acid-rain-ended",
                                com.platinum.core.announcement.WorldAnnouncementService.Importance.NORMAL,
                                "The acid rain has passed.", world);
                world.getPlayers().forEach(p -> {
                    if (!announced) p.sendMessage("§7The acid rain has passed.");
                    clearEventBar(p, "event:acid-rain");
                });
            }
            Long end = bloodMoons.get(world.getUID());
            if (end != null && now >= end) {
                bloodMoons.remove(world.getUID());
                bloodMoonStarts.remove(world.getUID());
                boolean announced = ((com.platinum.Platinum) context.plugin()).getAnnouncementService()
                        .announceWorld("world-events", "blood-moon-ended",
                                com.platinum.core.announcement.WorldAnnouncementService.Importance.NORMAL,
                                "The Blood Moon has ended.", world);
                world.getPlayers().forEach(p -> {
                    if (!announced) p.sendMessage("§7The blood moon fades.");
                    clearEventBar(p, "event:blood-moon");
                });
            }
            if (context.plugin().getConfig().getBoolean("core.survival.events.blood-moon-enabled", true)
                    && world.getTime() >= 13_000 && world.getTime() <= 23_000 && !bloodMoons.containsKey(world.getUID())
                    && random.nextDouble() < SurvivalTickMath.chance(context.plugin().getConfig()
                    .getDouble("core.survival.events.blood-moon-chance-per-check", 0.002D))) {
                long duration = Math.max(1, context.plugin().getConfig().getLong("core.survival.events.blood-moon-duration-minutes", 5));
                bloodMoons.put(world.getUID(), now + duration * 60_000L);
                bloodMoonStarts.put(world.getUID(), now);
                ((com.platinum.Platinum) context.plugin()).getAnnouncementService().announceWorld(
                        "world-events", "blood-moon-started",
                        com.platinum.core.announcement.WorldAnnouncementService.Importance.HIGH,
                        "A Blood Moon has begun. Hostiles are empowered; prepare for a dangerous night.", world);
                world.getPlayers().forEach(p -> showTitle(p, "world-event", "§4§lBLOOD MOON", "§cThe night grows dangerous...", 70, 100L));
            }
            if (context.plugin().getConfig().getBoolean("core.survival.events.acid-rain-enabled", true)
                    && world.hasStorm() && !world.isThundering() && !acidStorms.containsKey(world.getUID())
                    && random.nextDouble() < SurvivalTickMath.chance(context.plugin().getConfig()
                    .getDouble("core.survival.events.acid-rain-chance-per-check", 0.02D))) {
                long duration = Math.max(1, context.plugin().getConfig().getLong("core.survival.events.acid-rain-duration-minutes", 3));
                acidStorms.put(world.getUID(), now + duration * 60_000L);
                acidStormStarts.put(world.getUID(), now);
                ((com.platinum.Platinum) context.plugin()).getAnnouncementService().announceWorld(
                        "weather", "acid-rain-started",
                        com.platinum.core.announcement.WorldAnnouncementService.Importance.HIGH,
                        "Acid rain has begun. Seek shelter immediately.", world);
                world.getPlayers().forEach(p -> showTitle(p, "world-event", "§2§lACID RAIN", "§aSeek shelter immediately!", 70, 100L));
            }
            } catch (RuntimeException failure) {
                reportFailure("world event processing", null, failure);
            }
        }
        tickAcidRainPlayers(context, now);
        if (context.plugin().getConfig().getBoolean("core.hud.boss-bars.show-events", true)) {
            for (World world : Bukkit.getWorlds()) {
                Long bloodEnd = bloodMoons.get(world.getUID());
                Long bloodStart = bloodMoonStarts.get(world.getUID());
                if (bloodEnd != null && bloodStart != null && bloodEnd > now) {
                    double progress = (double) (bloodEnd - now) / Math.max(1L, bloodEnd - bloodStart);
                    for (Player player : world.getPlayers()) {
                        showEventBar(player, "event:blood-moon", "§4☾ BLOOD MOON §c• §fHostiles empowered",
                                progress, org.bukkit.boss.BarColor.RED, org.bukkit.boss.BarStyle.SEGMENTED_10,
                                55, 240L);
                    }
                }
                Long acidEnd = acidStorms.get(world.getUID());
                Long acidStart = acidStormStarts.get(world.getUID());
                if (acidEnd != null && acidStart != null && acidEnd > now
                        && world.hasStorm() && !world.isThundering()) {
                    double progress = (double) (acidEnd - now) / Math.max(1L, acidEnd - acidStart);
                    for (Player player : world.getPlayers()) {
                        showEventBar(player, "event:acid-rain", "§2☣ ACID RAIN §a• §fFind shelter",
                                progress, org.bukkit.boss.BarColor.GREEN, org.bukkit.boss.BarStyle.SEGMENTED_10,
                                60, 240L);
                    }
                }
            }
        } else {
            for (Player player : Bukkit.getOnlinePlayers()) {
                clearEventBar(player, "event:blood-moon");
                clearEventBar(player, "event:acid-rain");
            }
        }
    }

    /** Applies exposure on the event heartbeat, including to stationary players. */
    private void tickAcidRainPlayers(ModuleContext context, long now) {
        var config = context.plugin().getConfig();
        if (!isFeatureEnabled("world-events") || !config.getBoolean("core.survival.events.acid-rain-enabled", true)) return;
        long intervalMillis = Math.max(1L, config.getLong(
                "core.survival.events.acid-rain-damage-interval-seconds", 10L)) * 1_000L;
        double damage = Math.max(0.0D, config.getDouble("core.survival.events.acid-rain-damage", 1.0D));
        if (damage <= 0.0D) return;

        for (Player player : Bukkit.getOnlinePlayers()) {
            try {
                if (player.getGameMode() == GameMode.CREATIVE || player.getGameMode() == GameMode.SPECTATOR) continue;
                Long end = acidStorms.get(player.getWorld().getUID());
                if (end == null || now >= end || !isExposedToAcidRain(player)) continue;
                UUID id = player.getUniqueId();
                if (now - lastAcidExposure.getOrDefault(id, 0L) < intervalMillis) continue;
                double protectionPerPiece = Math.max(0.0D, Math.min(0.25D,
                        config.getDouble("core.survival.events.acid-rain-leather-protection-per-piece", 0.15D)));
                int leatherPieces = 0;
                for (ItemStack armour : player.getInventory().getArmorContents()) {
                    if (armour != null && switch (armour.getType()) {
                        case LEATHER_HELMET, LEATHER_CHESTPLATE, LEATHER_LEGGINGS, LEATHER_BOOTS -> true;
                        default -> false;
                    }) leatherPieces++;
                }
                double protectedDamage = damage * Math.max(0.0D, 1.0D - protectionPerPiece * leatherPieces);
                if (protectedDamage <= 0.0D) continue;
                player.damage(protectedDamage);
                lastAcidExposure.put(id, now);
                showActionBar(player, "survival-feedback", net.kyori.adventure.text.Component.text(
                        "Acid rain is burning your skin! Find shelter."), 45, 40L);
            } catch (RuntimeException failure) {
                reportFailure("acid rain exposure", player, failure);
            }
        }
    }

    private boolean isExposedToAcidRain(Player player) {
        World world = player.getWorld();
        if (!world.hasStorm() || world.isThundering()) return false;
        var feet = player.getLocation().getBlock();
        var head = feet.getRelative(org.bukkit.block.BlockFace.UP);
        if (!feet.isPassable() || !head.isPassable()) return false;

        int x = feet.getX();
        int y = feet.getY();
        int z = feet.getZ();
        int roofBlocks = 0;
        int wallBlocks = 0;
        for (int dx = -1; dx <= 1; dx++) {
            for (int dz = -1; dz <= 1; dz++) {
                if (!world.isChunkLoaded((x + dx) >> 4, (z + dz) >> 4)) return false;
                if (!world.getBlockAt(x + dx, y + 2, z + dz).isPassable()) roofBlocks++;
            }
        }
        int[][] directions = {{1, 0}, {-1, 0}, {0, 1}, {0, -1}};
        for (int[] direction : directions) {
            for (int dy = 1; dy <= 2; dy++) {
                int wallX = x + direction[0];
                int wallZ = z + direction[1];
                if (!world.isChunkLoaded(wallX >> 4, wallZ >> 4)) return false;
                if (!world.getBlockAt(wallX, y + dy, wallZ).isPassable()) wallBlocks++;
            }
        }
        boolean roofAbovePlayer = !world.getBlockAt(x, y + 2, z).isPassable();
        ShelterQuality.Assessment shelter = ShelterQuality.assess(roofBlocks, 9, wallBlocks, 8,
                roofAbovePlayer);
        return !shelter.protectedFromRain();
    }

    public org.bukkit.inventory.ItemStack createMedicalItem(String id) {
        if (medicalItems == null) throw new IllegalStateException("Survival module is not enabled.");
        return medicalItems.create(id);
    }

    public boolean isBloodMoonActive(World world) {
        if (!isFeatureEnabled("world-events") || !moduleContext.plugin().getConfig()
                .getBoolean("core.survival.events.blood-moon-enabled", true)) return false;
        Long end = bloodMoons.get(world.getUID());
        return end != null && System.currentTimeMillis() < end;
    }

    public boolean isAcidRainActive(World world) {
        if (!isFeatureEnabled("world-events") || !moduleContext.plugin().getConfig()
                .getBoolean("core.survival.events.acid-rain-enabled", true)) return false;
        Long end = acidStorms.get(world.getUID());
        return end != null && System.currentTimeMillis() < end && world.hasStorm() && !world.isThundering();
    }

    private void showActionBar(Player player, String ownerId, Component message,
                                int priority, long durationTicks) {
        if (player == null || message == null) return;
        try {
            String serialized = LegacyComponentSerializer.legacySection().serialize(message);
            com.platinum.Platinum.getInstance().getUiModule().service()
                    .actionBarOwned(player, ownerId, serialized, priority, durationTicks);
        } catch (RuntimeException ignored) {
            // HUD feedback is optional; survival mechanics must continue without it.
        }
    }

    private void showTitle(Player player, String ownerId, String title, String subtitle,
                           int priority, long durationTicks) {
        if (player == null) return;
        try {
            com.platinum.Platinum.getInstance().getUiModule().service()
                    .titleOwned(player, ownerId, title, subtitle, priority, durationTicks);
        } catch (RuntimeException ignored) {
            // Event progression must not depend on the transient display service.
        }
    }

    private void clearEventBar(Player player, String eventId) {
        try {
            if (moduleContext != null) {
                com.platinum.Platinum.getInstance().getUiModule().service().clearBossBar(player, eventId);
            }
        } catch (RuntimeException failure) {
            reportFailure("event HUD cleanup", player, failure);
        }
    }

    private void showEventBar(Player player, String eventId, String title, double progress,
                              org.bukkit.boss.BarColor color, org.bukkit.boss.BarStyle style,
                              int priority, long refreshTicks) {
        try {
            if (moduleContext != null) {
                com.platinum.Platinum.getInstance().getUiModule().service().bossBarOwned(player, eventId, title,
                        progress, color, style, priority, refreshTicks);
            }
        } catch (RuntimeException failure) {
            reportFailure("event HUD update", player, failure);
        }
    }

    private void reportFailure(String operation, Player player, Throwable failure) {
        String playerId = player == null ? "unknown" : player.getUniqueId().toString();
        String message = "Survival " + operation + " failed for player " + playerId + ".";
        if (moduleContext != null) {
            moduleContext.plugin().getLogger().warning(message + " " + failure.getMessage());
            if (moduleContext.diagnostics() != null) {
                moduleContext.diagnostics().record(DiagnosticSeverity.WARNING, "survival",
                        DiagnosticPhase.RUNTIME, message, failure);
            }
        }
    }

    private boolean isBloodMoon(World world) {
        return isBloodMoonActive(world);
    }
    /**
     * Armour slows dangerous environmental temperature changes. Leather is
     * deliberately useful in cold regions; metal and Netherite favour heat
     * protection, giving otherwise overlooked armour sets a situational role.
     */
    private double temperatureProtection(Player player, boolean hot, boolean cold,
                                         org.bukkit.configuration.file.FileConfiguration config) {
        if (!hot && !cold) return 0.0D;
        double leatherCold = clampProtection(config.getDouble(
                "core.survival.temperature.leather-cold-protection-per-piece", 0.15D));
        double leatherHeat = clampProtection(config.getDouble(
                "core.survival.temperature.leather-heat-protection-per-piece", 0.05D));
        double metalHeat = clampProtection(config.getDouble(
                "core.survival.temperature.metal-heat-protection-per-piece", 0.10D));
        double netheriteHeat = clampProtection(config.getDouble(
                "core.survival.temperature.netherite-heat-protection-per-piece", 0.18D));
        double protection = 0.0D;
        for (ItemStack piece : player.getInventory().getArmorContents()) {
            if (piece == null || piece.getType().isAir()) continue;
            Material material = piece.getType();
            if (cold && switch (material) {
                case LEATHER_HELMET, LEATHER_CHESTPLATE, LEATHER_LEGGINGS, LEATHER_BOOTS -> true;
                default -> false;
            }) {
                protection += leatherCold;
            } else if (hot) {
                protection += switch (material) {
                    case NETHERITE_HELMET, NETHERITE_CHESTPLATE, NETHERITE_LEGGINGS, NETHERITE_BOOTS ->
                            netheriteHeat;
                    case IRON_HELMET, IRON_CHESTPLATE, IRON_LEGGINGS, IRON_BOOTS,
                         GOLDEN_HELMET, GOLDEN_CHESTPLATE, GOLDEN_LEGGINGS, GOLDEN_BOOTS,
                         CHAINMAIL_HELMET, CHAINMAIL_CHESTPLATE, CHAINMAIL_LEGGINGS, CHAINMAIL_BOOTS ->
                            metalHeat;
                    case LEATHER_HELMET, LEATHER_CHESTPLATE, LEATHER_LEGGINGS, LEATHER_BOOTS ->
                            leatherHeat;
                    default -> 0.0D;
                };
            }
        }
        return Math.min(0.75D, protection);
    }

    private static double clampProtection(double value) {
        return Double.isFinite(value) ? Math.max(0.0D, Math.min(0.25D, value)) : 0.0D;
    }

    private static Component legacyComponent(String text) {
        return LegacyComponentSerializer.legacySection().deserialize(text == null ? "" : text);
    }

    private static Title adventureTitle(String title, String subtitle,
                                        int fadeInTicks, int stayTicks, int fadeOutTicks) {
        return Title.title(legacyComponent(title), legacyComponent(subtitle),
                Title.Times.times(Duration.ofMillis(Math.max(0, fadeInTicks) * 50L),
                        Duration.ofMillis(Math.max(0, stayTicks) * 50L),
                        Duration.ofMillis(Math.max(0, fadeOutTicks) * 50L)));
    }

    private boolean isHot(Player player) {
        String biome = player.getLocation().getBlock().getBiome().getKey().getKey().toUpperCase(java.util.Locale.ROOT);
        return biome.contains("DESERT") || biome.contains("BADLANDS") || biome.contains("SAVANNA")
                || biome.contains("NETHER") || biome.contains("BASALT")
                || biome.contains("CRIMSON_FOREST") || biome.contains("WARPED_FOREST");
    }

    private boolean isCold(Player player) {
        String biome = player.getLocation().getBlock().getBiome().getKey().getKey().toUpperCase(java.util.Locale.ROOT);
        return biome.contains("SNOW") || biome.contains("FROZEN") || biome.contains("GROVE")
                || biome.contains("PEAK") || biome.contains("ICE") || biome.contains("TAIGA")
                || biome.contains("COLD_OCEAN");
    }

    private boolean applyMedicalTreatment(Player player, ItemStack held) throws IOException {
        String id = identities.identity(held).orElse("");
        if (!id.startsWith("medical.") || id.equals(MedicalItemFactory.MEDICAL_STATION)) return false;
        PlayerProfile profile = profiles.profiles().getOrLoad(player.getUniqueId());
        long previousTreatmentCount = profile.longStatistic(SurvivalStatistics.MEDICAL_TREATMENTS);
        Map<String, Double> before = Map.of(
                BLEEDING, profile.statistic(BLEEDING),
                FRACTURE, profile.statistic(FRACTURE),
                BROKEN_ARM, profile.statistic(BROKEN_ARM),
                SPRAIN, profile.statistic(SPRAIN),
                CONCUSSION, profile.statistic(CONCUSSION),
                INFECTION, profile.statistic(INFECTION),
                INFECTION_MINUTES, profile.statistic(INFECTION_MINUTES),
                FOOD_POISONING, profile.statistic(FOOD_POISONING));
        boolean treated = switch (id) {
            case MedicalItemFactory.ACTIVATED_CHARCOAL -> {
                if (profile.statistic(FOOD_POISONING) <= 0) yield false;
                profile.setStatistic(FOOD_POISONING, 0);
                yield true;
            }
            case MedicalItemFactory.BANDAGE -> {
                if (profile.statistic(BLEEDING) <= 0) yield false;
                profile.setStatistic(BLEEDING, 0);
                yield true;
            }
            case MedicalItemFactory.SPLINT -> {
                if (profile.statistic(FRACTURE) <= 0 && profile.statistic(BROKEN_ARM) <= 0
                        && profile.statistic(SPRAIN) <= 0) yield false;
                profile.setStatistic(FRACTURE, 0);
                profile.setStatistic(BROKEN_ARM, 0);
                profile.setStatistic(SPRAIN, 0);
                yield true;
            }
            case MedicalItemFactory.ANTISEPTIC, MedicalItemFactory.ANTIBIOTICS -> {
                if (profile.statistic(INFECTION) <= 0) yield false;
                profile.setStatistic(INFECTION, id.equals(MedicalItemFactory.ANTIBIOTICS)
                        ? 0 : Math.max(0, profile.statistic(INFECTION) - 1));
                profile.setStatistic(INFECTION_MINUTES, 0);
                yield true;
            }
            case MedicalItemFactory.MEDICAL_KIT -> {
                boolean any = profile.statistic(BLEEDING) > 0 || profile.statistic(FRACTURE) > 0
                        || profile.statistic(BROKEN_ARM) > 0 || profile.statistic(SPRAIN) > 0
                        || profile.statistic(CONCUSSION) > 0;
                if (!any) yield false;
                profile.setStatistic(BLEEDING, 0);
                profile.setStatistic(FRACTURE, Math.max(0, profile.statistic(FRACTURE) - 1));
                profile.setStatistic(BROKEN_ARM, Math.max(0, profile.statistic(BROKEN_ARM) - 1));
                profile.setStatistic(SPRAIN, 0);
                profile.setStatistic(CONCUSSION, 0);
                yield true;
            }
            default -> false;
        };
        if (!treated) return false;
        SurvivalStatistics.recordMedicalTreatment(profile);
        try {
            profiles.profiles().save(player.getUniqueId());
        } catch (IOException | RuntimeException saveFailure) {
            before.forEach(profile::setStatistic);
            profile.setLongStatistic(SurvivalStatistics.MEDICAL_TREATMENTS, previousTreatmentCount);
            throw saveFailure;
        }
        if (held.getAmount() <= 1) player.getInventory().setItemInMainHand(null);
        else held.setAmount(held.getAmount() - 1);
        player.sendMessage("§aTreatment successful. Your condition has improved.");
        player.playSound(player.getLocation(), org.bukkit.Sound.ITEM_ARMOR_EQUIP_LEATHER, 0.7f, 1.2f);
        return true;
    }

    private void beginMedicalStationTreatment(Player player, org.bukkit.block.Block station, ItemStack held) {
        UUID playerId = player.getUniqueId();
        if (medicalStationTasks.containsKey(playerId)) {
            player.sendMessage("§eYou already have a treatment in progress.");
            return;
        }
        if (!identities.identity(held).orElse("").startsWith("medical.")
                || MedicalItemFactory.MEDICAL_STATION.equals(identities.identity(held).orElse(""))) {
            player.sendMessage("§eHold a medical supply to begin treatment.");
            return;
        }
        int heldSlot = player.getInventory().getHeldItemSlot();
        UUID stationWorld = station.getWorld().getUID();
        int sx = station.getX(), sy = station.getY(), sz = station.getZ();
        String owner = playerId.toString();
        long[] elapsed = {0L};
        BukkitTask[] taskRef = new BukkitTask[1];
        taskRef[0] = moduleContext.runTaskTimer(() -> {
            if (!player.isOnline() || !player.getWorld().getUID().equals(stationWorld)
                    || player.getLocation().distanceSquared(station.getLocation().add(0.5, 0.5, 0.5)) > 4.0D) {
                cancelMedicalStationTreatment(playerId, "Treatment cancelled because you moved away.");
                return;
            }
            org.bukkit.block.Block current = player.getWorld().getBlockAt(sx, sy, sz);
            if (current.getType() != Material.SMOKER || !(current.getState() instanceof org.bukkit.block.TileState tile)
                    || !owner.equals(tile.getPersistentDataContainer().get(medicalStationOwnerKey,
                    org.bukkit.persistence.PersistentDataType.STRING))) {
                cancelMedicalStationTreatment(playerId, "Treatment cancelled because the station is unavailable.");
                return;
            }
            ItemStack currentHeld = player.getInventory().getItem(heldSlot);
            if (currentHeld == null || !identities.identity(currentHeld).orElse("").equals(
                    identities.identity(held).orElse(""))) {
                cancelMedicalStationTreatment(playerId, "Treatment cancelled because you changed supplies.");
                return;
            }
            elapsed[0] += 5L;
            if (elapsed[0] < 100L) {
                showActionBar(player, "survival-feedback", net.kyori.adventure.text.Component.text("Medical treatment: "
                        + Math.min(100, elapsed[0]) + "% — stay beside the station."), 45, 40L);
                return;
            }
            medicalStationTasks.remove(playerId);
            moduleContext.cancelTask(taskRef[0]);
            try {
                if (!applyMedicalTreatment(player, currentHeld)) {
                    player.sendMessage("§eThe station could not treat any current condition. Your supply was returned.");
                }
            } catch (IOException | RuntimeException failure) {
                reportFailure("medical station treatment", player, failure);
                player.sendMessage("§cTreatment failed. Your supply was not consumed.");
            }
        }, 5L, 5L);
        medicalStationTasks.put(playerId, taskRef[0]);
        player.sendMessage("§bTreatment started. Stay beside the station for five seconds; moving cancels it.");
    }

    private void cancelMedicalStationTreatment(UUID playerId, String message) {
        BukkitTask task = medicalStationTasks.remove(playerId);
        if (task != null) moduleContext.cancelTask(task);
        Player player = Bukkit.getPlayer(playerId);
        if (player != null && message != null && !message.isBlank()) player.sendMessage("§e" + message);
    }

    private final class SurvivalListener implements Listener {
        private final ModuleContext context;
        private SurvivalListener(ModuleContext context) { this.context = context; }
        @EventHandler public void onJoin(PlayerJoinEvent e) { initialise(e.getPlayer()); }
        @EventHandler public void onQuit(PlayerQuitEvent e) {
            UUID id = e.getPlayer().getUniqueId();
            cancelMedicalStationTreatment(id, "Treatment cancelled because you left the server.");
            lastDamage.remove(id);
            lastAcidExposure.remove(id);
            lastJumpStaminaCost.remove(id);
            lastSwingStaminaCost.remove(id);
        }

        @EventHandler(ignoreCancelled = true)
        public void onJumpMove(PlayerMoveEvent event) {
            Player player = event.getPlayer();
            if (player.getGameMode() == GameMode.CREATIVE || player.getGameMode() == GameMode.SPECTATOR
                    || event.getTo() == null || !event.getFrom().getWorld().equals(event.getTo().getWorld())) return;
            double verticalChange = event.getTo().getY() - event.getFrom().getY();
            if (verticalChange < 0.35D || player.getVelocity().getY() < 0.18D) return;
            long now = System.currentTimeMillis();
            UUID id = player.getUniqueId();
            long cooldown = Math.max(150L, context.plugin().getConfig()
                    .getLong("core.survival.stamina.jump-cooldown-ms", 450L));
            if (now - lastJumpStaminaCost.getOrDefault(id, 0L) < cooldown) return;
            lastJumpStaminaCost.put(id, now);
            drainActionStamina(player, "Jump", context.plugin().getConfig()
                    .getDouble("core.survival.stamina.jump-cost", 3.0D));
        }

        @EventHandler(ignoreCancelled = true)
        public void onSwing(PlayerAnimationEvent event) {
            Player player = event.getPlayer();
            if (player.getGameMode() == GameMode.CREATIVE || player.getGameMode() == GameMode.SPECTATOR) return;
            long now = System.currentTimeMillis();
            UUID id = player.getUniqueId();
            long cooldown = Math.max(150L, context.plugin().getConfig()
                    .getLong("core.survival.stamina.swing-cooldown-ms", 400L));
            if (now - lastSwingStaminaCost.getOrDefault(id, 0L) < cooldown) return;
            lastSwingStaminaCost.put(id, now);
            drainActionStamina(player, "Swing", context.plugin().getConfig()
                    .getDouble("core.survival.stamina.swing-cost", 1.5D));
        }

        @EventHandler(ignoreCancelled = true) public void onFood(PlayerItemConsumeEvent e) {
            if (!isFeatureEnabled("food-illness")) return;
            Material food = e.getItem().getType();
            double chance = switch (food) {
                case ROTTEN_FLESH -> 0.40D;
                case POISONOUS_POTATO -> 0.25D;
                case PUFFERFISH -> 0.60D;
                case SPIDER_EYE -> 0.20D;
                default -> 0.0D;
            };
            if (chance <= 0 || random.nextDouble() >= chance) return;
            try {
                PlayerProfile p = profiles.profiles().getOrLoad(e.getPlayer().getUniqueId());
                p.setStatistic(FOOD_POISONING, Math.min(1.0D, p.statistic(FOOD_POISONING) + 0.5D));
                SurvivalStatistics.recordFoodIllness(p);
                e.getPlayer().sendMessage("§cYou feel sick after eating that. Find treatment and rest.");
            } catch (IOException | RuntimeException ex) {
                context.plugin().getLogger().warning("[Survival] Food illness update failed: " + ex.getMessage());
            }
        }

        @EventHandler(ignoreCancelled = true) public void onToxicFogCountermeasure(PlayerItemConsumeEvent e) {
            if (e.getItem().getType() != Material.MILK_BUCKET) return;
            Player player = e.getPlayer();
            for (EventDirectorService.Snapshot event : eventDirector.snapshots()) {
                if (event.status() != EventDirectorService.Status.ACTIVE
                        || event.plan().kind() != EventDirectorService.Kind.TOXIC_FOG) continue;
                EventDirectorService.Region region = event.plan().region();
                var location = player.getLocation();
                boolean inside = location.getWorld() != null
                        && location.getWorld().getUID().equals(region.worldId())
                        && location.getBlockX() >= region.minX() && location.getBlockX() <= region.maxX()
                        && location.getBlockY() >= region.minY() && location.getBlockY() <= region.maxY()
                        && location.getBlockZ() >= region.minZ() && location.getBlockZ() <= region.maxZ();
                if (!inside) continue;
                try {
                    PlayerProfile profile = profiles.profiles().getOrLoad(player.getUniqueId());
                    profile.setStatistic(INFECTION, Math.max(0.0D, profile.statistic(INFECTION) - 10.0D));
                    recordEventContribution(event.plan().id(), player,
                            "toxic-fog.milk-countermeasure", 5.0D, 60_000L);
                    player.sendMessage("§aThe milk helps clear some toxic-fog exposure.");
                } catch (IOException | RuntimeException failure) {
                    reportFailure("toxic fog countermeasure", player, failure);
                }
            }
        }

        @EventHandler(ignoreCancelled = true, priority = EventPriority.HIGH)
        public void onPurifyWater(PlayerInteractEvent event) {
            if (event.getAction() != Action.RIGHT_CLICK_BLOCK || event.getHand() != EquipmentSlot.HAND
                    || event.getClickedBlock() == null || event.getItem() == null
                    || !(event.getItem().getItemMeta() instanceof PotionMeta meta)
                    || meta.getBasePotionType() != PotionType.WATER
                    || !meta.getPersistentDataContainer().has(contaminatedWaterKey,
                    org.bukkit.persistence.PersistentDataType.BYTE)) return;
            if (!(event.getClickedBlock().getBlockData() instanceof org.bukkit.block.data.type.Campfire campfire)
                    || !campfire.isLit()) return;
            event.setCancelled(true);
            meta.getPersistentDataContainer().remove(contaminatedWaterKey);
            meta.customName(legacyComponent("§bBoiled Water"));
            meta.lore(List.of(legacyComponent("§7Boiled over a lit campfire"),
                    legacyComponent("§8Platinum Survival Water")));
            ItemStack purified = event.getItem().clone();
            purified.setItemMeta(meta);
            event.getPlayer().getInventory().setItemInMainHand(purified);
            event.getPlayer().sendMessage("§aYou boiled the water. It is now safe to drink.");
        }

        @EventHandler(ignoreCancelled = true, priority = EventPriority.HIGH)
        public void onCollectWater(PlayerInteractEvent event) {
            if (event.getAction() != Action.RIGHT_CLICK_BLOCK || event.getHand() == null
                    || event.getClickedBlock() == null || event.getItem() == null
                    || event.getItem().getType() != Material.GLASS_BOTTLE
                    || event.getClickedBlock().getType() != Material.WATER) return;
            if (event.getClickedBlock().getBlockData() instanceof org.bukkit.block.data.Levelled levelled
                    && levelled.getLevel() != 0) return;
            event.setCancelled(true);
            Player player = event.getPlayer();
            Material handMaterial = event.getHand() == EquipmentSlot.OFF_HAND
                    ? player.getInventory().getItemInOffHand().getType()
                    : player.getInventory().getItemInMainHand().getType();
            if (handMaterial != Material.GLASS_BOTTLE) return;
            ItemStack bottle = new ItemStack(Material.POTION);
            PotionMeta meta = (PotionMeta) bottle.getItemMeta();
            meta.setBasePotionType(PotionType.WATER);
            org.bukkit.block.Block source = event.getClickedBlock();
            boolean contaminated = WaterSafety.isPotentiallyContaminated(
                    source.getWorld().getBiome(source.getX(), source.getY(), source.getZ()));
            if (contaminated) {
                meta.getPersistentDataContainer().set(contaminatedWaterKey,
                        org.bukkit.persistence.PersistentDataType.BYTE, (byte) 1);
                meta.customName(legacyComponent("§cUnfiltered Water"));
                meta.lore(List.of(legacyComponent("§7Collected from a potentially contaminated source"),
                        legacyComponent("§8Boil or filter before drinking")));
            } else {
                meta.customName(legacyComponent("§bFresh Water"));
                meta.lore(List.of(legacyComponent("§7Collected from a low-risk natural source")));
            }
            bottle.setItemMeta(meta);
            ItemStack held = event.getHand() == EquipmentSlot.OFF_HAND
                    ? player.getInventory().getItemInOffHand() : player.getInventory().getItemInMainHand();
            if (held.getAmount() <= 1) {
                if (event.getHand() == EquipmentSlot.OFF_HAND) player.getInventory().setItemInOffHand(null);
                else player.getInventory().setItemInMainHand(null);
            } else held.setAmount(held.getAmount() - 1);
            Map<Integer, ItemStack> leftovers = player.getInventory().addItem(bottle);
            leftovers.values().forEach(item -> player.getWorld().dropItemNaturally(player.getLocation(), item));
            player.sendMessage(contaminated
                    ? "§cYou collected unfiltered water. Drinking it may cause illness."
                    : "§aYou collected water from a lower-risk source.");
        }

        @EventHandler(ignoreCancelled = true)
        public void onDrink(PlayerItemConsumeEvent event) {
            if (event.getItem().getType() != Material.POTION
                    || !(event.getItem().getItemMeta() instanceof PotionMeta meta)
                    || meta.getBasePotionType() != PotionType.WATER) return;
            Player player = event.getPlayer();
            try {
                PlayerProfile profile = profiles.profiles().getOrLoad(player.getUniqueId());
                if (isFeatureEnabled("thirst")) {
                    double hydration = context.plugin().getConfig().getDouble(
                            "core.survival.thirst.water-bottle-hydration", 30.0D);
                    double thirstBefore = Math.max(0.0D, Math.min(100.0D, profile.statistic(THIRST)));
                    double thirstAfter = Math.min(100.0D, thirstBefore + Math.max(0.0D, hydration));
                    profile.setStatistic(THIRST, thirstAfter);
                    SurvivalStatistics.recordHydration(profile, Math.round(thirstAfter - thirstBefore));
                    player.sendMessage("§bYou drink water. Hydration restored.");
                }
                boolean contaminated = meta.getPersistentDataContainer().has(contaminatedWaterKey,
                        org.bukkit.persistence.PersistentDataType.BYTE);
                if (contaminated && isFeatureEnabled("food-illness")) {
                    profile.setStatistic(FOOD_POISONING, Math.min(1.0D, profile.statistic(FOOD_POISONING) + 0.5D));
                    SurvivalStatistics.recordFoodIllness(profile);
                    player.sendMessage("§cThe unfiltered water has made you ill. Use activated charcoal and rest.");
                }
                if (recordActiveEventObjective(player, EventDirectorService.Kind.HEATWAVE,
                        "heatwave.water", 5.0D, 60_000L)) {
                    player.sendMessage("§eYour water supplies help you endure the heatwave (+5 contribution).");
                }
            } catch (IOException | RuntimeException failure) {
                reportFailure("water consumption", player, failure);
            }
        }

        @EventHandler(ignoreCancelled = true, priority = EventPriority.MONITOR)
        public void onBlizzardCampfireUse(PlayerInteractEvent event) {
            if (event.getAction() != Action.RIGHT_CLICK_BLOCK || event.getHand() != EquipmentSlot.HAND
                    || event.getClickedBlock() == null) return;
            if (!(event.getClickedBlock().getBlockData()
                    instanceof org.bukkit.block.data.type.Campfire campfire) || !campfire.isLit()) return;
            if (recordActiveEventObjective(event.getPlayer(), EventDirectorService.Kind.BLIZZARD,
                    "blizzard.campfire", 5.0D, 60_000L)) {
                event.getPlayer().sendMessage("§bYou maintain a warm shelter during the blizzard (+5 contribution).");
            }
        }

        @EventHandler(ignoreCancelled = true)
        public void onMedicalUse(PlayerInteractEvent event) {
            if (!isFeatureEnabled("injuries") || event.getHand() != EquipmentSlot.HAND
                    || (event.getAction() != Action.RIGHT_CLICK_AIR && event.getAction() != Action.RIGHT_CLICK_BLOCK)) return;
            Player player = event.getPlayer();
            org.bukkit.block.Block clicked = event.getClickedBlock();
            if (clicked != null && clicked.getType() == Material.SMOKER
                    && clicked.getState() instanceof org.bukkit.block.TileState tile
                    && tile.getPersistentDataContainer().has(medicalStationOwnerKey,
                    org.bukkit.persistence.PersistentDataType.STRING)) {
                event.setCancelled(true);
                String owner = tile.getPersistentDataContainer().get(medicalStationOwnerKey,
                        org.bukkit.persistence.PersistentDataType.STRING);
                if (!player.getUniqueId().toString().equals(owner)) {
                    player.sendMessage("§cThis medical station belongs to another player.");
                    return;
                }
                ItemStack held = event.getItem();
                if (held == null) {
                    player.sendMessage("§eHold a medical supply to begin treatment.");
                    return;
                }
                beginMedicalStationTreatment(player, clicked, held);
                return;
            }
            ItemStack held = event.getItem();
            if (held == null || !identities.identity(held).orElse("").startsWith("medical.")
                    || MedicalItemFactory.MEDICAL_STATION.equals(identities.identity(held).orElse(""))) return;
            event.setCancelled(true);
            try {
                if (!applyMedicalTreatment(player, held)) {
                    player.sendMessage("§7This medical supply cannot treat any current condition.");
                }
            } catch (IOException | RuntimeException failure) {
                reportFailure("medical treatment", player, failure);
                player.sendMessage("§cTreatment failed. Your supply has not been consumed.");
            }
        }

        @EventHandler(ignoreCancelled = true)
        public void onMedicalStationPlace(BlockPlaceEvent event) {
            if (!MedicalItemFactory.MEDICAL_STATION.equals(identities.identity(event.getItemInHand()).orElse(""))) return;
            if (!(event.getBlockPlaced().getState() instanceof org.bukkit.block.TileState tile)) {
                event.setCancelled(true);
                event.getPlayer().sendMessage("§cThis block cannot be used as a medical station.");
                return;
            }
            tile.getPersistentDataContainer().set(medicalStationOwnerKey,
                    org.bukkit.persistence.PersistentDataType.STRING, event.getPlayer().getUniqueId().toString());
            tile.update(true, false);
            event.getPlayer().sendMessage("§bMedical station placed. Only you can use or remove it.");
        }

        @EventHandler(ignoreCancelled = true)
        public void onMedicalStationBreak(BlockBreakEvent event) {
            if (!(event.getBlock().getState() instanceof org.bukkit.block.TileState tile)
                    || !tile.getPersistentDataContainer().has(medicalStationOwnerKey,
                    org.bukkit.persistence.PersistentDataType.STRING)) return;
            String owner = tile.getPersistentDataContainer().get(medicalStationOwnerKey,
                    org.bukkit.persistence.PersistentDataType.STRING);
            if (!event.getPlayer().getUniqueId().toString().equals(owner)) {
                event.setCancelled(true);
                event.getPlayer().sendMessage("§cOnly the station owner can remove this station.");
                return;
            }
            event.setDropItems(false);
            event.getBlock().getWorld().dropItemNaturally(event.getBlock().getLocation(),
                    medicalItems.create(MedicalItemFactory.MEDICAL_STATION));
        }

        @EventHandler(priority = EventPriority.MONITOR)
        public void onDamage(EntityDamageEvent e) {
            if (!(e.getEntity() instanceof Player player)) return;
            if (e.getFinalDamage() > 0.0D
                    && context.plugin().getConfig().getBoolean("core.survival.medical-station.cancel-on-damage", true)) {
                UUID playerId = player.getUniqueId();
                if (medicalStationTasks.containsKey(playerId)) {
                    cancelMedicalStationTreatment(playerId, null);
                    showActionBar(player, "survival-feedback", net.kyori.adventure.text.Component.text(
                            "Treatment interrupted by damage. Return to the medical station and try again."), 45, 40L);
                }
            }
            if (!isFeatureEnabled("injuries") || player.getGameMode() == GameMode.CREATIVE
                    || player.getGameMode() == GameMode.SPECTATOR) return;
            try {
                PlayerProfile p = profiles.profiles().getOrLoad(player.getUniqueId());
                double damage = e.getFinalDamage();
                if (damage >= context.plugin().getConfig().getDouble("core.survival.injuries.bleeding-threshold", 7)
                        && random.nextDouble() < context.plugin().getConfig().getDouble("core.survival.injuries.bleeding-chance", 0.15)) {
                    double previousBleeding = p.statistic(BLEEDING);
                    p.setStatistic(BLEEDING, Math.min(5, previousBleeding + 3));
                    if (previousBleeding <= 0.0D) lastDamage.put(player.getUniqueId(), System.currentTimeMillis());
                    player.sendMessage("§cYou are bleeding! A bandage is needed.");
                }
                if (e.getCause() == EntityDamageEvent.DamageCause.FALL
                        && damage >= context.plugin().getConfig().getDouble("core.survival.injuries.fracture-fall-damage", 12)
                        && random.nextDouble() < context.plugin().getConfig().getDouble("core.survival.injuries.fracture-chance", 0.25)) {
                    p.setStatistic(FRACTURE, Math.min(2, p.statistic(FRACTURE) + 1));
                    player.sendMessage("§cYou have fractured a limb. A splint is needed.");
                }
                if (e.getCause() == EntityDamageEvent.DamageCause.FALL
                        && damage >= context.plugin().getConfig().getDouble("core.survival.injuries.sprain-fall-damage", 6.0)
                        && p.statistic(FRACTURE) <= 0 && random.nextDouble()
                        < context.plugin().getConfig().getDouble("core.survival.injuries.sprain-chance", 0.20)) {
                    p.setStatistic(SPRAIN, 1);
                    player.sendMessage("§eYou have sprained an ankle. Rest or use a splint.");
                }
                if (e.getCause() == EntityDamageEvent.DamageCause.ENTITY_ATTACK
                        && damage >= context.plugin().getConfig().getDouble("core.survival.injuries.arm-fracture-damage", 9.0)
                        && random.nextDouble() < context.plugin().getConfig().getDouble("core.survival.injuries.arm-fracture-chance", 0.08)) {
                    p.setStatistic(BROKEN_ARM, 1);
                    player.sendMessage("§cYour arm is fractured. A splint is needed.");
                }
                if (damage >= context.plugin().getConfig().getDouble("core.survival.injuries.concussion-damage", 14.0)
                        && random.nextDouble() < context.plugin().getConfig().getDouble("core.survival.injuries.concussion-chance", 0.08)) {
                    p.setStatistic(CONCUSSION, 1);
                    player.sendMessage("§cYou have suffered a concussion. Seek medical attention.");
                }
                if (p.statistic(BLEEDING) > 0 && random.nextDouble()
                        < context.plugin().getConfig().getDouble("core.survival.injuries.infection-chance-on-wound", 0.02)) {
                    p.setStatistic(INFECTION, Math.min(3, p.statistic(INFECTION) + 1));
                    p.setStatistic(INFECTION_MINUTES, 0);
                    player.sendMessage("§4Your untreated wound has become infected.");
                }
            } catch (IOException | RuntimeException failure) {
                reportFailure("injury update", player, failure);
            }
        }

        @EventHandler(priority = EventPriority.MONITOR)
        public void onEventMobDeath(EntityDeathEvent event) {
            if (!(event.getEntity() instanceof org.bukkit.entity.Zombie zombie) || eventMobKey == null) return;
            String eventIdText = zombie.getPersistentDataContainer().get(eventMobKey,
                    org.bukkit.persistence.PersistentDataType.STRING);
            Player killer = zombie.getKiller();
            if (eventIdText == null || killer == null) return;
            try {
                UUID eventId = UUID.fromString(eventIdText);
                String actionId = "horde.kill." + zombie.getUniqueId().toString().replace("-", "");
                if (recordEventContribution(eventId, killer, actionId, 1.0D)) {
                    killer.sendMessage("§a+1 event contribution for defeating a horde zombie.");
                }
                try {
                    ((com.platinum.Platinum) moduleContext.plugin()).getCombatModule().encounters()
                            .contribute("horde:" + eventId, killer.getUniqueId(), 1.0D);
                } catch (RuntimeException unavailable) {
                    reportFailure("shared horde contribution", killer, unavailable);
                }
            } catch (IllegalArgumentException invalidEventId) {
                context.plugin().getLogger().warning("[Survival] Ignored horde mob with invalid event ID.");
            }
        }

        @EventHandler(ignoreCancelled = true, priority = EventPriority.HIGH)
        public void onEventMobTarget(EntityTargetLivingEntityEvent event) {
            if (!(event.getEntity() instanceof org.bukkit.entity.Zombie zombie) || eventMobKey == null) return;
            String eventIdText = zombie.getPersistentDataContainer().get(eventMobKey,
                    org.bukkit.persistence.PersistentDataType.STRING);
            if (eventIdText == null) return;
            if (!(event.getTarget() instanceof Player target) || !isFeatureEnabled("world-events")) {
                event.setCancelled(true);
                return;
            }
            try {
                EventDirectorService.Snapshot owner = eventDirector.get(UUID.fromString(eventIdText));
                EventDirectorService.Region region = owner.plan().region();
                var location = target.getLocation();
                boolean inside = location.getBlockX() >= region.minX() && location.getBlockX() <= region.maxX()
                        && location.getBlockY() >= region.minY() && location.getBlockY() <= region.maxY()
                        && location.getBlockZ() >= region.minZ() && location.getBlockZ() <= region.maxZ();
                if (owner.status() != EventDirectorService.Status.ACTIVE || !inside) event.setCancelled(true);
            } catch (IllegalArgumentException unknownEvent) {
                event.setCancelled(true);
            }
        }


        @EventHandler(ignoreCancelled = true, priority = EventPriority.HIGH)
        public void onSupplyDropPickup(EntityPickupItemEvent event) {
            Item item = event.getItem();
            if (eventDropKey == null) return;
            String ownerText = item.getPersistentDataContainer().get(eventDropKey, org.bukkit.persistence.PersistentDataType.STRING);
            if (ownerText == null) return;
            expireSupplyDrop(item);
            if (!item.isValid()) { event.setCancelled(true); return; }
            try {
                UUID eventId = UUID.fromString(ownerText);
                EventDirectorService.Snapshot owner = eventDirector.get(eventId);
                if (owner.status() != EventDirectorService.Status.ACTIVE || owner.plan().kind() != EventDirectorService.Kind.SUPPLY_DROP) {
                    event.setCancelled(true); item.remove(); return;
                }
                if (!(event.getEntity() instanceof Player player)) { event.setCancelled(true); return; }
                EventDirectorService.Region region = owner.plan().region();
                var location = player.getLocation();
                boolean inside = location.getWorld() != null
                        && location.getWorld().getUID().equals(region.worldId())
                        && location.getBlockX() >= region.minX() && location.getBlockX() <= region.maxX()
                        && location.getBlockY() >= region.minY() && location.getBlockY() <= region.maxY()
                        && location.getBlockZ() >= region.minZ() && location.getBlockZ() <= region.maxZ();
                if (!inside) { event.setCancelled(true); return; }
                if (recordEventContribution(eventId, player, "supply.pickup." + item.getUniqueId().toString().replace("-", ""), 1.0D, 60_000L)) {
                    player.sendMessage("§aSupply recovered: +1 event contribution.");
                }
            } catch (IllegalArgumentException invalidId) { event.setCancelled(true); item.remove(); }
        }

        @EventHandler
        public void onChunkLoad(ChunkLoadEvent event) {
            if (eventDropKey != null) {
                for (org.bukkit.entity.Entity entity : event.getChunk().getEntities()) {
                    if (!(entity instanceof Item item)) continue;
                    String ownerText = item.getPersistentDataContainer().get(eventDropKey, org.bukkit.persistence.PersistentDataType.STRING);
                    if (ownerText == null) continue;
                    expireSupplyDrop(item);
                    if (!item.isValid()) continue;
                    boolean keep = false;
                    try {
                        EventDirectorService.Snapshot owner = eventDirector.get(UUID.fromString(ownerText));
                        keep = owner.status() == EventDirectorService.Status.ACTIVE
                                && owner.plan().kind() == EventDirectorService.Kind.SUPPLY_DROP
                                && eventDirectorEnabled()
                                && isFeatureEnabled("world-events")
                                && moduleContext.plugin().getConfig().getBoolean("core.survival.event-types.supply-drop", false);
                    } catch (IllegalArgumentException ignored) { }
                    if (!keep) item.remove();
                }
            }
            if (eventMobKey == null) return;
            for (org.bukkit.entity.Entity entity : event.getChunk().getEntities()) {
                if (!(entity instanceof org.bukkit.entity.Zombie zombie)) continue;
                String eventIdText = zombie.getPersistentDataContainer().get(eventMobKey,
                        org.bukkit.persistence.PersistentDataType.STRING);
                if (eventIdText == null) continue;
                boolean keep = false;
                try {
                    EventDirectorService.Snapshot owner = eventDirector.get(UUID.fromString(eventIdText));
                    String typeKey = owner.plan().kind().name().toLowerCase(java.util.Locale.ROOT).replace('_', '-');
                    var mobLocation = zombie.getLocation();
                    EventDirectorService.Region region = owner.plan().region();
                    boolean insideRegion = mobLocation.getBlockX() >= region.minX()
                            && mobLocation.getBlockX() <= region.maxX()
                            && mobLocation.getBlockY() >= region.minY()
                            && mobLocation.getBlockY() <= region.maxY()
                            && mobLocation.getBlockZ() >= region.minZ()
                            && mobLocation.getBlockZ() <= region.maxZ();
                    keep = insideRegion && owner.status() == EventDirectorService.Status.ACTIVE
                            && owner.plan().kind() == EventDirectorService.Kind.ZOMBIE_HORDE
                            && eventDirectorEnabled()
                            && isFeatureEnabled("world-events")
                            && moduleContext.plugin().getConfig().getBoolean(
                                    "core.survival.event-types." + typeKey, false);
                } catch (IllegalArgumentException unknownEvent) {
                    keep = false;
                }
                if (!keep) zombie.remove();
            }
        }

        @EventHandler(ignoreCancelled = true) public void onSpawn(CreatureSpawnEvent e) {
            if (!isFeatureEnabled("world-events")) return;
            if (!(e.getEntity() instanceof Monster mob) || !isBloodMoon(mob.getWorld())) return;
            mob.addPotionEffect(new PotionEffect(PotionEffectType.STRENGTH, 6000, 0, true, false, true));
            mob.addPotionEffect(new PotionEffect(PotionEffectType.SPEED, 6000, 0, true, false, true));
        }
    }
}