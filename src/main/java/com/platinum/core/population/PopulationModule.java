package com.platinum.core.population;

import com.platinum.core.module.ModuleContext;
import com.platinum.core.module.PlatinumModule;

import java.io.IOException;
import java.util.List;

/**
 * Owns the durable Living Population identity directory.
 *
 * <p>Runtime inhabitants remain opt-in. The module never spawns NPCs; when
 * roaming is explicitly enabled, it indexes only loaded entities and schedules
 * bounded movement under the shared world-safety and tick-budget policies.</p>
 */
public final class PopulationModule implements PlatinumModule {
    private PopulationNpcDirectory directory;
    private MannequinPopulationEntityAdapter entityAdapter;
    private PopulationBehaviourDirectory behaviourDirectory;
    private PopulationMannequinMovementAdapter movementAdapter;
    private PopulationNpcLifeDirectory lifeDirectory;
    private PopulationNpcInventoryDirectory inventoryDirectory;
    private PopulationRuntimeLimits runtimeLimits;
    private PopulationTickBudget tickBudget;
    private PopulationFeatureFlags featureFlags;
    private PopulationActionRegistry actionRegistry;
    private PopulationPatrolMovementCoordinator patrolMovementCoordinator;
    private PopulationSoloRoamCoordinator soloRoamCoordinator;
    private PopulationNpcCombatCoordinator combatCoordinator;
    private PopulationLoadedEntityIndex loadedEntityIndex;
    private com.platinum.Platinum pluginHost;
    private boolean soloFirstPass;
    private PopulationInteractionMenu interactionMenu;
    private PopulationExtractionJournal extractionJournal;
    private PopulationResourceExtractionService extractionService;
    private PopulationGatheringCoordinator gatheringCoordinator;
    private java.util.function.Predicate<org.bukkit.block.Block> naturalResourceClassifier;
    private PopulationExtractionRecoveryListener extractionRecoveryListener;
    private final java.util.ArrayDeque<org.bukkit.Chunk> extractionRecoveryQueue = new java.util.ArrayDeque<>();
    private final java.util.Map<java.util.UUID, Long> lastGatherTick = new java.util.HashMap<>();
    private PopulationNpcRespawnCoordinator respawnCoordinator;

    @Override
    public String id() {
        return "population";
    }

    @Override
    public String displayName() {
        return "Living Population";
    }

    @Override
    public List<String> dependencies() {
        return List.of();
    }

    @Override
    public void enable(ModuleContext context) throws IOException {
        if (!(context.plugin() instanceof com.platinum.Platinum plugin)) {
            throw new IllegalStateException("Living Population requires the PlatinumBridge plugin host.");
        }
        pluginHost = plugin;
        PopulationNpcRepository repository = new PopulationNpcRepository(plugin);
        PopulationNpcDirectory loadedDirectory = new PopulationNpcDirectory(repository);
        loadedDirectory.load();
        PopulationBehaviourDirectory loadedBehaviourDirectory = new PopulationBehaviourDirectory(
                new PopulationBehaviourRepository(plugin), loadedDirectory);
        loadedBehaviourDirectory.load();
        PopulationNpcLifeDirectory loadedLifeDirectory = new PopulationNpcLifeDirectory(
                new PopulationNpcLifeRepository(plugin), loadedDirectory);
        loadedLifeDirectory.load();
        PopulationNpcInventoryDirectory loadedInventoryDirectory = new PopulationNpcInventoryDirectory(
                new PopulationNpcInventoryRepository(plugin), loadedDirectory);
        loadedInventoryDirectory.load();
        directory = loadedDirectory;
        behaviourDirectory = loadedBehaviourDirectory;
        lifeDirectory = loadedLifeDirectory;
        inventoryDirectory = loadedInventoryDirectory;
        extractionJournal = new PopulationExtractionJournal(plugin);
        entityAdapter = new MannequinPopulationEntityAdapter(plugin);
        extractionService = new PopulationResourceExtractionService(loadedDirectory, loadedBehaviourDirectory,
                loadedInventoryDirectory, extractionJournal, entityAdapter);
        movementAdapter = new PopulationMannequinMovementAdapter();
        var populationConfig = plugin.getConfig().getConfigurationSection("core.population");
        if (populationConfig == null) throw new IllegalStateException("core.population configuration is missing.");
        featureFlags = PopulationFeatureFlags.from(populationConfig);
        runtimeLimits = PopulationRuntimeLimits.from(populationConfig, plugin.getLogger()::warning);
        tickBudget = new PopulationTickBudget(runtimeLimits.maximumUpdatesPerTick());
        gatheringCoordinator = new PopulationGatheringCoordinator(loadedDirectory, loadedBehaviourDirectory,
                entityAdapter, tickBudget, PopulationGatheringCoordinator.MAX_CANDIDATES_PER_NPC);
        actionRegistry = new PopulationActionRegistry();
        PopulationBuiltInActions.registerGuideActions(actionRegistry);
        PopulationBuiltInActions.registerQuestActions(actionRegistry, plugin);
        PopulationBuiltInActions.registerEconomyActions(actionRegistry, plugin);
        if (featureFlags.isFeatureEnabled("companions")) {
            PopulationBuiltInActions.registerRecruitmentActions(actionRegistry, plugin);
            PopulationBuiltInActions.registerRescueActions(actionRegistry, plugin);
        }
        actionRegistry.freeze();
        if (featureFlags.isFeatureEnabled("interactions")) {
            interactionMenu = new PopulationInteractionMenu(plugin, this, directory, entityAdapter, actionRegistry);
            context.registerListener(interactionMenu);
        }
        patrolMovementCoordinator = new PopulationPatrolMovementCoordinator(directory, behaviourDirectory,
                entityAdapter, movementAdapter, tickBudget, runtimeLimits);
        soloRoamCoordinator = new PopulationSoloRoamCoordinator(directory, behaviourDirectory,
                entityAdapter, movementAdapter, tickBudget, runtimeLimits);
        combatCoordinator = new PopulationNpcCombatCoordinator(directory, entityAdapter,
                movementAdapter, tickBudget, runtimeLimits);
        respawnCoordinator = new PopulationNpcRespawnCoordinator(plugin, directory, lifeDirectory,
                entityAdapter, tickBudget, runtimeLimits);
        if (featureFlags.isFeatureEnabled("gathering") || !extractionJournal.unresolved().isEmpty()) {
            extractionRecoveryListener = new PopulationExtractionRecoveryListener(plugin, extractionService);
            context.registerListener(extractionRecoveryListener);
            queuePendingExtractionChunks(plugin);
            if (!extractionRecoveryQueue.isEmpty()) context.runTaskTimer(this::tickExtractionRecovery, 1L, 1L);
        }
        if (featureFlags.isFeatureEnabled("roaming") || featureFlags.isFeatureEnabled("gathering")
                || featureFlags.isFeatureEnabled("combat") || featureFlags.isFeatureEnabled("respawning")) {
            loadedEntityIndex = new PopulationLoadedEntityIndex(entityAdapter,
                    runtimeLimits.maximumNpcsPerWorld(), runtimeLimits.maximumNpcsPerChunk());
            loadedEntityIndex.queueAlreadyLoadedChunks(org.bukkit.Bukkit.getWorlds());
            context.registerListener(loadedEntityIndex);
            if (respawnCoordinator != null) respawnCoordinator.setLoadedEntityIndex(loadedEntityIndex);
            context.runTaskTimer(this::tickRoaming, 1L, 5L);
        }
        if (featureFlags.isFeatureEnabled("combat")) {
            context.registerListener(new PopulationNpcCombatListener(entityAdapter, directory, this::mayRoamTo));
            context.registerListener(new PopulationNpcDefeatListener(
                    plugin, entityAdapter, lifeDirectory, inventoryDirectory));
        }
        if (featureFlags.isFeatureEnabled("respawning")) {
            // Respawn work is opt-in and runs on the primary server thread.
            // The coordinator only examines due records and already-loaded home areas.
            context.runTaskTimer(() -> tickRespawns(System.currentTimeMillis(),
                    org.bukkit.Bukkit.getCurrentTick(), this::mayRoamTo), 20L, 20L);
        }
    }

    @Override
    public void disable() {
        directory = null;
        behaviourDirectory = null;
        entityAdapter = null;
        movementAdapter = null;
        lifeDirectory = null;
        inventoryDirectory = null;
        runtimeLimits = null;
        tickBudget = null;
        featureFlags = null;
        actionRegistry = null;
        if (patrolMovementCoordinator != null) patrolMovementCoordinator.clear();
        patrolMovementCoordinator = null;
        if (soloRoamCoordinator != null) soloRoamCoordinator.clear();
        soloRoamCoordinator = null;
        if (combatCoordinator != null) combatCoordinator.clear();
        combatCoordinator = null;
        respawnCoordinator = null;
        if (loadedEntityIndex != null) loadedEntityIndex.clear();
        loadedEntityIndex = null;
        pluginHost = null;
        soloFirstPass = false;
        interactionMenu = null;
        extractionRecoveryQueue.clear();
        lastGatherTick.clear();
        extractionRecoveryListener = null;
        extractionService = null;
        if (gatheringCoordinator != null) gatheringCoordinator.reset();
        gatheringCoordinator = null;
        naturalResourceClassifier = null;
        extractionJournal = null;
    }






    /** Invokes one scheduled gather action through the durable extraction journal. */
    public PopulationResourceExtractionService.Result extractResource(
            java.util.UUID npcId, org.bukkit.entity.Mannequin mannequin, org.bukkit.block.Block block,
            java.util.function.Predicate<org.bukkit.block.Block> naturalResourceClassifier,
            long currentTick, long nowEpochMillis) {
        if (extractionService == null || featureFlags == null
                || !featureFlags.isFeatureEnabled("gathering") || runtimeLimits == null
                || naturalResourceClassifier == null || block == null || npcId == null
                || mannequin == null || currentTick < 0L) {
            return PopulationResourceExtractionService.Result.NOT_ALLOWED;
        }
        Long previous = lastGatherTick.get(npcId);
        if (previous != null && currentTick >= previous
                && currentTick - previous < runtimeLimits.gatheringCooldownTicks()) {
            return PopulationResourceExtractionService.Result.NOT_ALLOWED;
        }
        boolean natural;
        try {
            natural = naturalResourceClassifier.test(block);
        } catch (RuntimeException unavailable) {
            natural = false;
        }
        if (!natural) return PopulationResourceExtractionService.Result.NOT_ALLOWED;
        boolean safeZone = isInSpawnVillage(block.getLocation());
        boolean protectedRegion = isInProtectedClaim(block.getLocation());
        PopulationResourceExtractionService.Result result = extractionService.extract(
                npcId, mannequin, block, true, safeZone, protectedRegion, true,
                nowEpochMillis, this::mayRoamTo);
        if (result == PopulationResourceExtractionService.Result.EXTRACTED) {
            lastGatherTick.put(npcId, currentTick);
        }
        return result;
    }

    /**
     * Runs one bounded gathering slice. Candidate discovery and the natural-resource
     * classifier must be supplied by trusted server code; no chunks are scanned or loaded.
     * Gathering remains dormant until a caller provides those two authoritative inputs.
     */
    public PopulationGatheringCoordinator.TickResult tickGathering(
            java.util.Collection<org.bukkit.entity.Mannequin> alreadyLoadedNpcs,
            long currentTick, long nowEpochMillis,
            PopulationGatheringCoordinator.CandidateProvider candidates,
            java.util.function.Predicate<org.bukkit.block.Block> naturalResourceClassifier) {
        if (gatheringCoordinator == null || featureFlags == null
                || !featureFlags.isFeatureEnabled("gathering")
                || candidates == null || naturalResourceClassifier == null) {
            return new PopulationGatheringCoordinator.TickResult(0, 0, 0, 0, false);
        }
        return gatheringCoordinator.tick(alreadyLoadedNpcs, currentTick, nowEpochMillis,
                candidates, naturalResourceClassifier, this::extractResource);
    }

    public PopulationExtractionJournal extractionJournal() {
        if (extractionJournal == null) throw new IllegalStateException("Population extraction journal is unavailable.");
        return extractionJournal;
    }

    private void queuePendingExtractionChunks(com.platinum.Platinum plugin) {
        java.util.Set<String> queued = new java.util.HashSet<>();
        for (PopulationExtractionRecord record : extractionJournal.unresolved()) {
            org.bukkit.World world = org.bukkit.Bukkit.getWorlds().stream()
                    .filter(candidate -> candidate.getKey().toString().equals(record.worldKey()))
                    .findFirst().orElse(null);
            if (world == null) continue;
            int chunkX = record.x() >> 4, chunkZ = record.z() >> 4;
            if (!world.isChunkLoaded(chunkX, chunkZ)) continue;
            String key = record.worldKey() + ":" + chunkX + ":" + chunkZ;
            if (queued.add(key)) extractionRecoveryQueue.addLast(world.getChunkAt(chunkX, chunkZ));
        }
    }

    private void tickExtractionRecovery() {
        if (extractionService == null) {
            extractionRecoveryQueue.clear();
            return;
        }
        for (int i = 0; i < 4 && !extractionRecoveryQueue.isEmpty(); i++) {
            org.bukkit.Chunk chunk = extractionRecoveryQueue.removeFirst();
            if (chunk.isLoaded()) extractionService.reconcileChunk(chunk, System.currentTimeMillis());
        }
    }

    private boolean isInSpawnVillage(org.bukkit.Location location) {
        if (pluginHost == null || location == null
                || !pluginHost.getConfig().getBoolean("core.modules.spawn-village.enabled", true)
                || !pluginHost.getConfig().getBoolean("core.spawn-village.enabled", true)) return false;
        try {
            if (pluginHost.getSpawnVillageModule() == null) return true;
            var bounds = pluginHost.getSpawnVillageModule().service().bounds();
            return bounds != null && bounds.contains(location);
        } catch (RuntimeException unavailable) {
            return true;
        }
    }

    private boolean isInProtectedClaim(org.bukkit.Location location) {
        if (pluginHost == null || location == null
                || !pluginHost.getConfig().getBoolean("core.properties.enabled", true)) return false;
        try {
            return pluginHost.getPropertyModule() == null
                    || pluginHost.getPropertyModule().service().claimAt(location) != null;
        } catch (RuntimeException unavailable) {
            return true;
        }
    }

    /** Registers a newly spawned tagged NPC without scanning its world or loading its chunk. */
    public void registerSpawnedNpc(org.bukkit.entity.Mannequin mannequin) {
        if (loadedEntityIndex != null) loadedEntityIndex.registerSpawned(mannequin);
    }

    public int indexedLoadedNpcCount() {
        return loadedEntityIndex == null ? 0 : loadedEntityIndex.size();
    }

    private void tickRoaming() {
        if (loadedEntityIndex == null || featureFlags == null
                || (!featureFlags.isFeatureEnabled("roaming")
                && !featureFlags.isFeatureEnabled("gathering")
                && !featureFlags.isFeatureEnabled("combat")
                && !featureFlags.isFeatureEnabled("respawning"))) return;
        loadedEntityIndex.indexQueuedChunks(4);
        java.util.List<org.bukkit.entity.Mannequin> loaded = loadedEntityIndex.snapshot();
        long tick = org.bukkit.Bukkit.getCurrentTick();
        if (featureFlags.isFeatureEnabled("roaming")) {
            if (soloFirstPass) {
                tickSoloRoaming(loaded, tick, this::mayRoamTo);
                tickPatrolMovement(loaded, tick, this::mayRoamTo);
            } else {
                tickPatrolMovement(loaded, tick, this::mayRoamTo);
                tickSoloRoaming(loaded, tick, this::mayRoamTo);
            }
            soloFirstPass = !soloFirstPass;
        }
        if (featureFlags.isFeatureEnabled("gathering") && naturalResourceClassifier != null) {
            tickGathering(loaded, tick, System.currentTimeMillis(),
                    this::nearbyGatherCandidates, naturalResourceClassifier);
        }
        if (featureFlags.isFeatureEnabled("combat") && combatCoordinator != null) {
            combatCoordinator.tick(loaded, tick, this::mayRoamTo);
        }
    }

    /** Installs a trusted provenance check; without it NPC gathering stays inactive. */
    public boolean configureNaturalResourceClassifier(
            java.util.function.Predicate<org.bukkit.block.Block> classifier) {
        if (featureFlags == null || !featureFlags.isFeatureEnabled("gathering")) return false;
        naturalResourceClassifier = classifier;
        return classifier != null;
    }

    private java.util.List<org.bukkit.block.Block> nearbyGatherCandidates(
            org.bukkit.entity.Mannequin mannequin, int maximumCandidates) {
        if (mannequin == null || !mannequin.isValid() || mannequin.isDead()
                || maximumCandidates < 1
                || maximumCandidates > PopulationGatheringCoordinator.MAX_CANDIDATES_PER_NPC) {
            return java.util.List.of();
        }
        org.bukkit.World world = mannequin.getWorld();
        org.bukkit.Location location = mannequin.getLocation();
        int centerX = location.getBlockX(), centerY = location.getBlockY(), centerZ = location.getBlockZ();
        java.util.List<org.bukkit.block.Block> candidates = new java.util.ArrayList<>(maximumCandidates);
        for (int dy = -1; dy <= 1 && candidates.size() < maximumCandidates; dy++) {
            for (int dx = -2; dx <= 2 && candidates.size() < maximumCandidates; dx++) {
                for (int dz = -2; dz <= 2 && candidates.size() < maximumCandidates; dz++) {
                    int x = centerX + dx, z = centerZ + dz;
                    if (!world.isChunkLoaded(x >> 4, z >> 4)) continue;
                    org.bukkit.block.Block block = world.getBlockAt(x, centerY + dy, z);
                    if (PopulationGatheringRules.isEligibleResource(block.getType())) {
                        candidates.add(block);
                    }
                }
            }
        }
        return java.util.List.copyOf(candidates);
    }

    private boolean mayRoamTo(org.bukkit.Location location) {
        if (pluginHost == null || location == null || location.getWorld() == null) return false;
        if (pluginHost.getConfig().getBoolean("core.modules.spawn-village.enabled", true)
                && pluginHost.getConfig().getBoolean("core.spawn-village.enabled", true)) {
            try {
                if (pluginHost.getSpawnVillageModule() == null) return false;
                var bounds = pluginHost.getSpawnVillageModule().service().bounds();
                if (bounds != null && bounds.contains(location)) return false;
            } catch (RuntimeException unavailable) {
                return false;
            }
        }
        if (pluginHost.getConfig().getBoolean("core.properties.enabled", true)) {
            try {
                if (pluginHost.getPropertyModule() == null
                        || pluginHost.getPropertyModule().service().claimAt(location) != null) return false;
            } catch (RuntimeException unavailable) {
                return false;
            }
        }
        return true;
    }

    public PopulationRespawnTickResult tickRespawns(
            long nowEpochMillis, long currentTick,
            java.util.function.Predicate<org.bukkit.Location> regionAllows) {
        if (respawnCoordinator == null || featureFlags == null
                || !featureFlags.isFeatureEnabled("respawning")) {
            return new PopulationRespawnTickResult(0, 0, 0, 0, 0, false);
        }
        // Do not spawn until the incremental scan of chunks that were already
        // loaded at startup has completed; otherwise the world/chunk caps would
        // be calculated from an incomplete index.
        if (loadedEntityIndex == null || loadedEntityIndex.queuedChunkCount() > 0) {
            return new PopulationRespawnTickResult(0, 0, 0, 1, 0, false);
        }
        return respawnCoordinator.tick(nowEpochMillis, currentTick, regionAllows);
    }

    public PopulationNpcRespawnCoordinator respawnCoordinator() {
        if (respawnCoordinator == null) {
            throw new IllegalStateException("Population respawn coordinator is not initialized.");
        }
        return respawnCoordinator;
    }

    public PopulationMovementTickResult tickPatrolMovement(
            java.util.Collection<org.bukkit.entity.Mannequin> alreadyLoadedNpcs,
            long currentTick,
            java.util.function.Predicate<org.bukkit.Location> regionAllows) {
        if (patrolMovementCoordinator == null || featureFlags == null
                || !featureFlags.isFeatureEnabled("roaming")) {
            return new PopulationMovementTickResult(0, 0, 0, 0, 0, 0);
        }
        return patrolMovementCoordinator.tick(alreadyLoadedNpcs, currentTick, regionAllows);
    }


    public PopulationMovementTickResult tickSoloRoaming(
            java.util.Collection<org.bukkit.entity.Mannequin> alreadyLoadedNpcs,
            long currentTick,
            java.util.function.Predicate<org.bukkit.Location> regionAllows) {
        if (soloRoamCoordinator == null || featureFlags == null
                || !featureFlags.isFeatureEnabled("roaming")) {
            return new PopulationMovementTickResult(0, 0, 0, 0, 0, 0);
        }
        return soloRoamCoordinator.tick(alreadyLoadedNpcs, currentTick, regionAllows);
    }

    public PopulationSoloRoamCoordinator soloRoamCoordinator() {
        if (soloRoamCoordinator == null) {
            throw new IllegalStateException("Solo roaming coordinator is not initialized.");
        }
        return soloRoamCoordinator;
    }

    public PopulationPatrolMovementCoordinator patrolMovementCoordinator() {
        if (patrolMovementCoordinator == null) {
            throw new IllegalStateException("Patrol movement coordinator is not initialized.");
        }
        return patrolMovementCoordinator;
    }

    public PopulationActionResult executeAction(String actionId, PopulationActionContext context,
                                                java.util.function.BiPredicate<java.util.UUID, String> hasPermission) {
        if (actionRegistry == null || directory == null || featureFlags == null
                || !featureFlags.isFeatureEnabled("interactions")) {
            return PopulationActionResult.denied("NPC interactions are currently disabled.");
        }
        if (context == null || actionId == null || actionId.isBlank() || hasPermission == null
                || !directory.find(context.npc().npcId())
                .filter(context.npc()::equals).isPresent()) {
            return PopulationActionResult.denied("That NPC identity is not registered.");
        }
        if (actionId != null && actionId.startsWith("companion.recruit.")
                && context.runtimeEntityId() == null) {
            return PopulationActionResult.denied("Recruitment requires a verified live inhabitant.");
        }
        if (context.runtimeEntityId() != null) {
            org.bukkit.entity.Entity live = pluginHost == null ? null
                    : pluginHost.getServer().getEntity(context.runtimeEntityId());
            org.bukkit.entity.Player actor = org.bukkit.Bukkit.getPlayer(context.actorId());
            if (!(live instanceof org.bukkit.entity.Mannequin mannequin)
                    || actor == null || !actor.getWorld().equals(mannequin.getWorld())
                    || actor.getLocation().distanceSquared(mannequin.getLocation()) > 64.0D
                    || entityAdapter == null || !entityAdapter.isPopulationNpc(mannequin)
                    || entityAdapter.identityId(mannequin).filter(context.npc().npcId()::equals).isEmpty()
                    || entityAdapter.role(mannequin).filter(context.npc().role()::equals).isEmpty()
                    || !context.npc().factionId().equals(entityAdapter.factionId(mannequin).orElse(""))) {
                return PopulationActionResult.denied("The live inhabitant identity could not be verified.");
            }
        }
        try {
            if (!hasPermission.test(context.actorId(), PopulationPermissions.INTERACT)) {
                return PopulationActionResult.denied("You do not have permission to interact with inhabitants.");
            }
        } catch (RuntimeException permissionFailure) {
            return PopulationActionResult.denied("NPC interaction permission could not be verified.");
        }
        return actionRegistry.execute(actionId, context, hasPermission);
    }

    public PopulationActionRegistry actionRegistry() {
        if (actionRegistry == null) throw new IllegalStateException("Population action registry is not initialized.");
        return actionRegistry;
    }

    public PopulationNpcDirectory directory() {
        if (directory == null) {
            throw new IllegalStateException("Living Population directory is not initialized.");
        }
        return directory;
    }


    public PopulationBehaviourDirectory behaviourDirectory() {
        if (behaviourDirectory == null) {
            throw new IllegalStateException("Living Population behaviour directory is not initialized.");
        }
        return behaviourDirectory;
    }







    public PopulationDiagnosticsSnapshot diagnosticsSnapshot(long currentTick) {
        if (directory == null || behaviourDirectory == null || lifeDirectory == null
                || inventoryDirectory == null || tickBudget == null || featureFlags == null) {
            throw new IllegalStateException("Population diagnostics are not initialized.");
        }
        var lifeSnapshot = lifeDirectory.snapshot();
        long pending = lifeSnapshot.values().stream()
                .filter(state -> state.status() == PopulationNpcLifeState.Status.RESPAWN_PENDING).count();
        long review = lifeSnapshot.values().stream()
                .filter(state -> state.status() == PopulationNpcLifeState.Status.RECOVERY_REVIEW).count();
        return new PopulationDiagnosticsSnapshot(directory.size(),
                behaviourDirectory.schedules().size(), behaviourDirectory.patrolGroups().size(),
                inventoryDirectory.snapshot().size(), Math.toIntExact(pending), Math.toIntExact(review),
                tickBudget.remaining(currentTick), loadedEntityIndex == null ? 0 : loadedEntityIndex.size(),
                loadedEntityIndex == null ? 0 : loadedEntityIndex.queuedChunkCount(),
                naturalResourceClassifier != null, featureFlags);
    }

    public PopulationFeatureFlags featureFlags() {
        if (featureFlags == null) throw new IllegalStateException("Population feature flags are not initialized.");
        return featureFlags;
    }

    public PopulationRuntimeLimits runtimeLimits() {
        if (runtimeLimits == null) throw new IllegalStateException("Population runtime limits are not initialized.");
        return runtimeLimits;
    }

    public PopulationTickBudget tickBudget() {
        if (tickBudget == null) throw new IllegalStateException("Population tick budget is not initialized.");
        return tickBudget;
    }

    public PopulationNpcInventoryDirectory inventoryDirectory() {
        if (inventoryDirectory == null) {
            throw new IllegalStateException("Living Population inventory directory is not initialized.");
        }
        return inventoryDirectory;
    }

    public PopulationNpcLifeDirectory lifeDirectory() {
        if (lifeDirectory == null) {
            throw new IllegalStateException("Living Population life-state directory is not initialized.");
        }
        return lifeDirectory;
    }

    public PopulationMannequinMovementAdapter movementAdapter() {
        if (movementAdapter == null) {
            throw new IllegalStateException("Living Population movement adapter is not initialized.");
        }
        return movementAdapter;
    }

    public MannequinPopulationEntityAdapter entityAdapter() {
        if (entityAdapter == null) {
            throw new IllegalStateException("Living Population entity adapter is not initialized.");
        }
        return entityAdapter;
    }
}
