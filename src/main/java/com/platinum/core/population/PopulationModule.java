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
        directory = loadedDirectory;
        entityAdapter = new MannequinPopulationEntityAdapter(plugin);
    }

    @Override
    public void disable() {
        directory = null;
        entityAdapter = null;
    }

    public PopulationNpcDirectory directory() {
        if (directory == null) {
            throw new IllegalStateException("Living Population directory is not initialized.");
        }
        return directory;
    }

    public MannequinPopulationEntityAdapter entityAdapter() {
        if (entityAdapter == null) {
            throw new IllegalStateException("Living Population entity adapter is not initialized.");
        }
        return entityAdapter;
    }
}
