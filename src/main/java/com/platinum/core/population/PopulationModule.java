package com.platinum.core.population;

import com.platinum.core.module.ModuleContext;
import com.platinum.core.module.PlatinumModule;

import java.io.IOException;
import java.util.List;

/**
 * Owns the durable Living Population identity directory.
 *
 * <p>This foundation module intentionally does not spawn entities or schedule
 * AI. Runtime inhabitants remain dormant until their entity adapter and
 * world-safety policies are implemented in later batches.</p>
 */
public final class PopulationModule implements PlatinumModule {
    private PopulationNpcDirectory directory;
    private MannequinPopulationEntityAdapter entityAdapter;
    private PopulationBehaviourDirectory behaviourDirectory;
    private PopulationMannequinMovementAdapter movementAdapter;
    private PopulationNpcLifeDirectory lifeDirectory;
    private PopulationNpcInventoryDirectory inventoryDirectory;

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
        entityAdapter = new MannequinPopulationEntityAdapter(plugin);
        movementAdapter = new PopulationMannequinMovementAdapter();
        if (plugin.getConfig().getBoolean("core.population.enabled", false)) {
            context.registerListener(new PopulationNpcDefeatListener(plugin, entityAdapter, lifeDirectory));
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
