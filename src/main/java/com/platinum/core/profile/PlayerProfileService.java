package com.platinum.core.profile;

import org.bukkit.plugin.java.JavaPlugin;
import com.platinum.core.diagnostics.DiagnosticPhase;
import com.platinum.core.diagnostics.DiagnosticSeverity;

import java.io.IOException;
import java.nio.file.Path;
import java.util.Collection;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

/**
 * Main-thread profile service with explicit load/save/unload semantics.
 */
public final class PlayerProfileService {

    private final JavaPlugin plugin;
    private final PlayerProfileStore store;
    private final Map<UUID, PlayerProfile> loaded = new LinkedHashMap<>();

    public PlayerProfileService(JavaPlugin plugin) {
        this(plugin, defaultStorageScope(plugin));
    }

    private static com.platinum.core.setup.TestModeStorageScope defaultStorageScope(JavaPlugin plugin) {
        if (plugin instanceof com.platinum.Platinum platinum) return platinum.storageScope();
        return com.platinum.core.setup.TestModeStorageScope.live();
    }

    public PlayerProfileService(JavaPlugin plugin,
                                com.platinum.core.setup.TestModeStorageScope storageScope) {
        this.plugin = java.util.Objects.requireNonNull(plugin, "plugin");
        this.store = new PlayerProfileStore(plugin, storageScope);
    }

    public PlayerProfile load(UUID playerId) throws IOException {
        return loadWithStatus(playerId).profile();
    }

    public ProfileLoadResult loadWithStatus(UUID playerId) throws IOException {
        requirePrimaryThread();
        PlayerProfile existing = loaded.get(playerId);
        if (existing != null) {
            return new ProfileLoadResult(existing, ProfileLoadResult.Origin.ALREADY_LOADED);
        }
        ProfileLoadResult result;
        try {
            result = store.loadWithStatus(playerId);
        } catch (IOException failure) {
            reportStorageFailure("load", playerId, failure);
            throw failure;
        }
        loaded.put(playerId, result.profile());
        return result;
    }

    public Optional<PlayerProfile> get(UUID playerId) {
        requirePrimaryThread();
        return Optional.ofNullable(loaded.get(playerId));
    }

    public PlayerProfile getOrLoad(UUID playerId) throws IOException {
        return get(playerId).orElseGet(() -> {
            try {
                return load(playerId);
            } catch (IOException exception) {
                throw new ProfileStorageException("Could not load profile " + playerId, exception);
            }
        });
    }

    public void save(UUID playerId) throws IOException {
        requirePrimaryThread();
        PlayerProfile profile = loaded.get(playerId);
        if (profile != null) {
            try {
                store.save(profile);
            } catch (IOException failure) {
                reportStorageFailure("save", playerId, failure);
                throw failure;
            }
        }
    }

    public void unload(UUID playerId) throws IOException {
        requirePrimaryThread();
        PlayerProfile profile = loaded.get(playerId);
        if (profile != null) {
            save(playerId);
            loaded.remove(playerId);
        }
    }

    /** Saves a loaded session first, then writes a validated same-UUID export snapshot. */
    public Path exportProfile(UUID playerId) throws IOException {
        requirePrimaryThread();
        boolean alreadyLoaded = loaded.containsKey(playerId);
        if (!alreadyLoaded) {
            if (!store.exists(playerId)) throw new IOException("No saved profile exists for this player.");
            load(playerId);
        }
        try {
            save(playerId);
            return store.exportProfile(playerId);
        } finally {
            if (!alreadyLoaded) loaded.remove(playerId);
        }
    }

    /**
     * Imports a complete export only while the target profile is unloaded.
     * The next normal load will read the newly committed profile snapshot.
     */
    public void importProfile(UUID playerId, Path exportFile) throws IOException {
        requirePrimaryThread();
        org.bukkit.entity.Player online = org.bukkit.Bukkit.getPlayer(playerId);
        if (loaded.containsKey(playerId) || (online != null && online.isOnline())) {
            throw new IllegalStateException("The target player must be offline and their profile unloaded before importing an export.");
        }
        try {
            store.importProfile(playerId, exportFile);
        } catch (IOException failure) {
            reportStorageFailure("import", playerId, failure);
            throw failure;
        }
    }

    public void saveAll() {
        requirePrimaryThread();
        for (PlayerProfile profile : loaded.values()) {
            try {
                save(profile.playerId());
            } catch (IOException ignored) {
                // save() already logged and recorded the failure in diagnostics.
            }
        }
    }

    private void reportStorageFailure(String operation, UUID playerId, IOException failure) {
        String message = "Player profile " + operation + " failed for " + playerId
                + "; the profile remains loaded where applicable and will be retried.";
        plugin.getLogger().severe(message + ": " + failure.getMessage());
        if (plugin instanceof com.platinum.Platinum platinum
                && platinum.getDiagnosticService() != null) {
            platinum.getDiagnosticService().record(DiagnosticSeverity.ERROR, "profiles",
                    DiagnosticPhase.RUNTIME, message, failure);
        }
    }

    public Collection<PlayerProfile> loadedProfiles() {
        requirePrimaryThread();
        return Collections.unmodifiableCollection(loaded.values());
    }

    public int loadedCount() {
        requirePrimaryThread();
        return loaded.size();
    }

    private void requirePrimaryThread() {
        if (!org.bukkit.Bukkit.isPrimaryThread()) {
            throw new IllegalStateException("Player profiles must be accessed on the server thread.");
        }
    }

    public static final class ProfileStorageException extends RuntimeException {
        public ProfileStorageException(String message, Throwable cause) {
            super(message, cause);
        }
    }
}
