package com.platinum.core.profile;

import org.bukkit.plugin.java.JavaPlugin;

import java.io.IOException;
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
        this.plugin = plugin;
        this.store = new PlayerProfileStore(plugin);
    }

    public PlayerProfile load(UUID playerId) throws IOException {
        requirePrimaryThread();
        PlayerProfile existing = loaded.get(playerId);
        if (existing != null) {
            return existing;
        }
        PlayerProfile profile = store.load(playerId);
        loaded.put(playerId, profile);
        return profile;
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
            store.save(profile);
        }
    }

    public void unload(UUID playerId) throws IOException {
        requirePrimaryThread();
        PlayerProfile profile = loaded.get(playerId);
        if (profile != null) {
            store.save(profile);
            loaded.remove(playerId);
        }
    }

    public void saveAll() {
        requirePrimaryThread();
        for (PlayerProfile profile : loaded.values()) {
            try {
                store.save(profile);
            } catch (IOException exception) {
                plugin.getLogger().severe("Could not save player profile " + profile.playerId()
                        + ": " + exception.getMessage());
            }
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
